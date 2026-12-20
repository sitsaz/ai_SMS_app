package com.example.data.ai.local

import android.content.Context
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LogSeverity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface LocalLlmRunner {
    suspend fun generate(
        model: InstalledLocalModel,
        systemPrompt: String,
        userPrompt: String
    ): Result<String>

    fun cancelActiveGeneration() {}

    suspend fun release()
}

/**
 * Runs on-device .litertlm models using Google AI Edge LiteRT-LM on CPU.
 * Caches the active Engine in memory so subsequent offline requests respond quickly.
 * Supports immediate stop/cancellation of active token generation.
 */
class LiteRtLmRunner(
    private val context: Context,
    private val storageManager: LocalModelStorageManager
) : LocalLlmRunner {

    private val mutex = Mutex()
    private var loadedModelId: String? = null
    private var loadedModelPath: String? = null
    private var engine: Engine? = null

    @Volatile
    private var activeConversation: Conversation? = null

    @Volatile
    private var cancelRequested: Boolean = false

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
            try {
                val resolvedPath = storageManager.resolveRunnableModelPath(model).getOrThrow()
                val activeEngine = ensureEngineLoaded(model, resolvedPath)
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
                val text = output.toString().trim()
                if (text.isEmpty()) {
                    error("Local model returned an empty response.")
                }
                Result.success(text)
            } catch (ce: CancellationException) {
                Log.i("LiteRtLmRunner", "Local inference cancelled for ${model.displayName}")
                throw ce
            } catch (err: Throwable) {
                if (cancelRequested) {
                    throw CancellationException("Local AI generation stopped by user.")
                }
                Log.e("LiteRtLmRunner", "Local inference failed for ${model.displayName}", err)
                Result.failure(err)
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

    private fun ensureEngineLoaded(model: InstalledLocalModel, modelPath: String): Engine {
        val current = engine
        if (current != null && loadedModelId == model.modelId && loadedModelPath == modelPath) {
            return current
        }
        releaseLocked()
        runCatching { Engine.setNativeMinLogSeverity(LogSeverity.ERROR) }
        val config = EngineConfig(
            modelPath = modelPath,
            backend = Backend.CPU(),
            maxNumTokens = model.contextTokens.coerceIn(512, 4096)
        )
        val created = Engine(config)
        created.initialize()
        engine = created
        loadedModelId = model.modelId
        loadedModelPath = modelPath
        return created
    }

    override suspend fun release() = withContext(Dispatchers.IO) {
        cancelActiveGeneration()
        mutex.withLock {
            releaseLocked()
        }
    }

    private fun releaseLocked() {
        activeConversation = null
        runCatching { engine?.close() }
        engine = null
        loadedModelId = null
        loadedModelPath = null
    }
}
