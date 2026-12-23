package com.example.data.ai.local

import android.content.Context
import android.util.Log
import com.example.core.localization.BiDiUtils
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LogSeverity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class LocalEngineRuntimeState(
    val isLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val isGenerating: Boolean = false,
    val loadedModelId: String? = null,
    val loadedModelName: String? = null,
    val lastUsedAtMs: Long = 0L,
    val idleOffloadMinutes: Int = 5,
    val scheduledOffloadAtMs: Long = 0L,
    val lastOffloadedAtMs: Long = 0L
) {
    companion object {
        fun computeRemainingOffloadMs(
            lastUsedAtMs: Long,
            idleOffloadMinutes: Int,
            nowMs: Long
        ): Long {
            if (idleOffloadMinutes <= 0 || lastUsedAtMs <= 0L) return 0L
            val targetMs = lastUsedAtMs + idleOffloadMinutes.toLong() * 60_000L
            return (targetMs - nowMs).coerceAtLeast(0L)
        }
    }
}

interface LocalLlmRunner {
    val runtimeState: StateFlow<LocalEngineRuntimeState>
        get() = MutableStateFlow(LocalEngineRuntimeState())

    suspend fun generate(
        model: InstalledLocalModel,
        systemPrompt: String,
        userPrompt: String
    ): Result<String>

    fun setIdleOffloadMinutes(minutes: Int) {}

    fun cancelActiveGeneration() {}

    suspend fun release()
}

/**
 * Runs on-device .litertlm models using Google AI Edge LiteRT-LM on CPU.
 * Caches the active Engine in memory for quick responses, automatically offloads it
 * after a configurable idle period to free RAM, and seamlessly reloads it on demand.
 * Supports immediate stop/cancellation of active token generation.
 */
class LiteRtLmRunner(
    private val context: Context,
    private val storageManager: LocalModelStorageManager,
    initialIdleOffloadMinutes: Int = 5
) : LocalLlmRunner {

    private val mutex = Mutex()
    private val timerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var loadedModelId: String? = null
    private var loadedModelName: String? = null
    private var loadedModelPath: String? = null
    private var engine: Engine? = null
    private var lastUsedAtMs: Long = 0L
    private var lastOffloadedAtMs: Long = 0L
    private var idleOffloadMinutes: Int = initialIdleOffloadMinutes.coerceIn(0, 120)
    private var offloadTimerJob: Job? = null

    @Volatile
    private var activeConversation: Conversation? = null

    @Volatile
    private var cancelRequested: Boolean = false

    @Volatile
    private var isGeneratingNow: Boolean = false

    private val _runtimeState = MutableStateFlow(
        LocalEngineRuntimeState(idleOffloadMinutes = idleOffloadMinutes)
    )
    override val runtimeState: StateFlow<LocalEngineRuntimeState> = _runtimeState.asStateFlow()

    override fun setIdleOffloadMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(0, 120)
        timerScope.launch {
            mutex.withLock {
                idleOffloadMinutes = clamped
                rescheduleIdleOffloadLocked()
                publishStateLocked()
            }
        }
    }

    override suspend fun generate(
        model: InstalledLocalModel,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        cancelRequested = false
        mutex.withLock {
            if (cancelRequested) {
                throw CancellationException("Local AI generation stopped by user.")
            }
            cancelIdleTimerLocked()
            isGeneratingNow = true
            publishStateLocked()
            try {
                val resolvedPath = storageManager.resolveRunnableModelPath(model).getOrThrow()
                val activeEngine = ensureEngineLoadedLocked(model, resolvedPath)
                currentCoroutineContext().ensureActive()
                if (cancelRequested) {
                    throw CancellationException("Local AI generation stopped by user.")
                }

                val conversationConfig = ConversationConfig(
                    systemInstruction = Contents.of(systemPrompt)
                )

                val output = StringBuilder()
                activeEngine.createConversation(conversationConfig).use { conversation ->
                    activeConversation = conversation
                    try {
                        conversation.sendMessageAsync(userPrompt).collect { chunk ->
                            currentCoroutineContext().ensureActive()
                            if (cancelRequested) {
                                throw CancellationException("Local AI generation stopped by user.")
                            }
                            output.append(chunk.toString())
                        }
                    } finally {
                        activeConversation = null
                    }
                }
                if (cancelRequested) {
                    throw CancellationException("Local AI generation stopped by user.")
                }
                val rawText = output.toString().trim()
                if (rawText.isEmpty()) {
                    error("Local model returned an empty response.")
                }
                val (cleaned, wasTruncatedInThink) = BiDiUtils.stripThinkingBlocks(rawText)
                val finalText = cleaned.ifBlank { rawText }
                val annotated = if (wasTruncatedInThink) {
                    "$finalText\n\n*(پاسخ به دلیل محدودیت حافظه کانتکس مدل در میانه فکر کردن متوقف شد؛ برای پاسخ کامل‌تر بازه یا تعداد پیام‌ها را کمتر کنید یا از مدل بزرگ‌تر استفاده کنید.)*"
                } else {
                    finalText
                }
                Result.success(annotated)
            } catch (ce: CancellationException) {
                Log.i("LiteRtLmRunner", "Local inference cancelled for ${model.displayName}")
                throw ce
            } catch (err: Throwable) {
                if (cancelRequested) {
                    throw CancellationException("Local AI generation stopped by user.")
                }
                Log.e("LiteRtLmRunner", "Local inference failed for ${model.displayName}", err)
                Result.failure(err)
            } finally {
                isGeneratingNow = false
                if (engine != null) {
                    lastUsedAtMs = System.currentTimeMillis()
                    rescheduleIdleOffloadLocked()
                }
                publishStateLocked()
            }
        }
    }

    override fun cancelActiveGeneration() {
        cancelRequested = true
        val conv = activeConversation
        if (conv != null) {
            runCatching { conv.cancelProcess() }
                .onFailure { err ->
                    Log.w("LiteRtLmRunner", "Native cancelProcess failed: ${err.message}")
                }
        }
    }

    private fun ensureEngineLoadedLocked(model: InstalledLocalModel, modelPath: String): Engine {
        val current = engine
        if (current != null && loadedModelId == model.modelId && loadedModelPath == modelPath) {
            lastUsedAtMs = System.currentTimeMillis()
            return current
        }
        releaseLocked(markOffloaded = false)
        publishStateLocked(isLoading = true)
        runCatching { Engine.setNativeMinLogSeverity(LogSeverity.ERROR) }
        val config = EngineConfig(
            modelPath = modelPath,
            backend = Backend.CPU(),
            maxNumTokens = model.contextTokens.coerceIn(1024, 4096)
        )
        val created = try {
            Engine(config).also { it.initialize() }
        } catch (err: Throwable) {
            publishStateLocked(isLoading = false)
            throw err
        }
        engine = created
        loadedModelId = model.modelId
        loadedModelName = model.displayName
        loadedModelPath = modelPath
        lastUsedAtMs = System.currentTimeMillis()
        publishStateLocked(isLoading = false)
        Log.i("LiteRtLmRunner", "Loaded local model into RAM: ${model.displayName}")
        return created
    }

    private fun rescheduleIdleOffloadLocked() {
        cancelIdleTimerLocked()
        val minutes = idleOffloadMinutes
        if (minutes <= 0 || engine == null || isGeneratingNow) return
        val now = System.currentTimeMillis()
        val baseline = if (lastUsedAtMs > 0L) lastUsedAtMs else now
        val remainingMs = LocalEngineRuntimeState.computeRemainingOffloadMs(baseline, minutes, now)
        offloadTimerJob = timerScope.launch {
            if (remainingMs > 0L) {
                delay(remainingMs)
            }
            mutex.withLock {
                if (engine == null || isGeneratingNow || idleOffloadMinutes <= 0) return@withLock
                val checkRemaining = LocalEngineRuntimeState.computeRemainingOffloadMs(
                    lastUsedAtMs = lastUsedAtMs,
                    idleOffloadMinutes = idleOffloadMinutes,
                    nowMs = System.currentTimeMillis()
                )
                if (checkRemaining <= 500L) {
                    Log.i("LiteRtLmRunner", "Auto-offloading idle local model after $idleOffloadMinutes min")
                    releaseLocked(markOffloaded = true)
                    publishStateLocked()
                } else {
                    rescheduleIdleOffloadLocked()
                    publishStateLocked()
                }
            }
        }
    }

    private fun cancelIdleTimerLocked() {
        offloadTimerJob?.cancel()
        offloadTimerJob = null
    }

    private fun publishStateLocked(isLoading: Boolean = false) {
        val loaded = engine != null
        val scheduledAt = if (loaded && !isGeneratingNow && idleOffloadMinutes > 0 && lastUsedAtMs > 0L) {
            lastUsedAtMs + idleOffloadMinutes.toLong() * 60_000L
        } else {
            0L
        }
        _runtimeState.value = LocalEngineRuntimeState(
            isLoaded = loaded,
            isLoading = isLoading,
            isGenerating = isGeneratingNow,
            loadedModelId = loadedModelId,
            loadedModelName = loadedModelName,
            lastUsedAtMs = lastUsedAtMs,
            idleOffloadMinutes = idleOffloadMinutes,
            scheduledOffloadAtMs = scheduledAt,
            lastOffloadedAtMs = lastOffloadedAtMs
        )
    }

    override suspend fun release() = withContext(Dispatchers.IO) {
        cancelActiveGeneration()
        mutex.withLock {
            releaseLocked(markOffloaded = engine != null)
            publishStateLocked()
        }
    }

    private fun releaseLocked(markOffloaded: Boolean) {
        cancelIdleTimerLocked()
        activeConversation = null
        val hadEngine = engine != null
        runCatching { engine?.close() }
        engine = null
        loadedModelId = null
        loadedModelName = null
        loadedModelPath = null
        if (markOffloaded && hadEngine) {
            lastOffloadedAtMs = System.currentTimeMillis()
        }
    }
}
