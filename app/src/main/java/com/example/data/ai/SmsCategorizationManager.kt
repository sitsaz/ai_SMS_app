package com.example.data.ai

import android.util.Log
import com.example.core.localization.resolveIsPersian
import com.example.data.local.CategoryWithCount
import com.example.data.local.CategorizedSmsRow
import com.example.data.local.SmsCategoryAssignmentEntity
import com.example.data.local.SmsCategoryDao
import com.example.data.local.SmsCategoryEntity
import com.example.data.local.SmsMessage
import com.example.data.preferences.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class CategorizationBatchState(
    val isRunning: Boolean = false,
    val totalCount: Int = 0,
    val processedCount: Int = 0,
    val assignedCount: Int = 0,
    val skippedCount: Int = 0,
    val errorCount: Int = 0,
    val lastMessage: String? = null
) {
    val progress: Float
        get() = if (totalCount <= 0) 0f else (processedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

data class ParsedCategoryDecision(
    val categoryName: String?,
    val reason: String
)

class SmsCategorizationManager(
    private val smsCategoryDao: SmsCategoryDao,
    private val settingsRepository: SettingsRepository,
    private val aiSearchClient: AiSearchClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var batchJob: Job? = null

    private val _batchState = MutableStateFlow(CategorizationBatchState())
    val batchState: StateFlow<CategorizationBatchState> = _batchState.asStateFlow()

    fun observeCategoriesWithCounts(): Flow<List<CategoryWithCount>> =
        smsCategoryDao.observeCategoriesWithCounts()

    fun observeCategorizedMessages(categoryId: Long? = null, limit: Int = 500): Flow<List<CategorizedSmsRow>> =
        smsCategoryDao.observeCategorizedMessages(categoryId, limit)

    fun observeThreadCategorizedMessages(threadId: Long): Flow<List<CategorizedSmsRow>> =
        smsCategoryDao.observeThreadCategorizedMessages(threadId)

    suspend fun getCategoriesWithCounts(): List<CategoryWithCount> =
        smsCategoryDao.getCategoriesWithCounts()

    suspend fun getCategorizedMessages(categoryId: Long? = null, limit: Int = 500): List<CategorizedSmsRow> =
        smsCategoryDao.getCategorizedMessages(categoryId, limit)

    suspend fun createCategory(name: String, description: String = "", isAiCreated: Boolean = false): Long {
        val cleanName = name.trim().take(48)
        if (cleanName.isEmpty()) return -1L
        val existing = smsCategoryDao.findCategoryByName(cleanName)
        if (existing != null) return existing.id
        val insertedId = smsCategoryDao.insertCategory(
            SmsCategoryEntity(
                name = cleanName,
                description = description.trim().take(200),
                isAiCreated = isAiCreated,
                createdAt = System.currentTimeMillis()
            )
        )
        return if (insertedId > 0L) {
            insertedId
        } else {
            smsCategoryDao.findCategoryByName(cleanName)?.id ?: -1L
        }
    }

    suspend fun renameCategory(categoryId: Long, newName: String, newDescription: String? = null): Boolean {
        val cleanName = newName.trim().take(48)
        if (cleanName.isEmpty()) return false
        val current = smsCategoryDao.getCategoryById(categoryId) ?: return false
        smsCategoryDao.updateCategory(
            id = categoryId,
            name = cleanName,
            description = (newDescription ?: current.description).trim().take(200)
        )
        return true
    }

    suspend fun deleteCategory(categoryId: Long) {
        smsCategoryDao.deleteCategoryById(categoryId)
    }

    suspend fun assignMessageToCategory(
        smsId: Long,
        categoryId: Long,
        isAiAssigned: Boolean = false,
        reason: String = ""
    ) {
        if (smsId <= 0L || categoryId <= 0L) return
        smsCategoryDao.upsertAssignment(
            SmsCategoryAssignmentEntity(
                smsId = smsId,
                categoryId = categoryId,
                isAiAssigned = isAiAssigned,
                reason = reason.trim().take(240),
                assignedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeAssignment(smsId: Long) {
        smsCategoryDao.deleteAssignmentBySmsId(smsId)
    }

    fun categorizeIncomingAsync(message: SmsMessage) {
        if (message.id <= 0L || message.body.isBlank()) return
        scope.launch {
            runCatching {
                val settings = settingsRepository.getCurrentSettings()
                if (!settings.aiAutoCategorizeEnabled || !settings.aiAutoCategorizeOnIncoming) return@launch
                if (!settings.isAiConfigured) return@launch
                categorizeSingleMessage(message)
            }.onFailure { err ->
                Log.w("SmsCategorization", "Incoming categorization skipped: ${err.message}")
            }
        }
    }

    suspend fun categorizeSingleMessage(message: SmsMessage): Result<ParsedCategoryDecision> {
        if (message.id <= 0L || message.body.isBlank()) {
            return Result.success(ParsedCategoryDecision(null, ""))
        }
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.isAiConfigured) {
            return Result.failure(IllegalStateException("AI is not configured"))
        }
        val isPersian = settings.language.resolveIsPersian()
        val existingCategories = smsCategoryDao.getAllCategories().map { it.name }
        val systemPrompt = settings.aiCategorizePrompt.ifBlank { SettingsRepository.DEFAULT_CATEGORIZE_PROMPT }
        val userPrompt = buildString {
            appendLine(
                if (existingCategories.isEmpty()) {
                    "Existing categories: (none yet)"
                } else {
                    "Existing categories: ${existingCategories.joinToString(", ")}"
                }
            )
            appendLine("Sender: ${message.contactName?.takeIf { it.isNotBlank() } ?: message.address}")
            appendLine("Direction: ${if (message.isOutgoing) "Outgoing" else "Incoming"}")
            appendLine("SMS Body:")
            append(message.body.take(1200))
        }

        val aiRes = aiSearchClient.classifyRawPrompt(
            settings = settings,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            isPersian = isPersian
        )
        return aiRes.map { raw ->
            val decision = parseCategoryDecision(raw)
            val catName = decision.categoryName
            if (!catName.isNullOrBlank()) {
                val existing = smsCategoryDao.findCategoryByName(catName)
                val catId = existing?.id ?: createCategory(
                    name = catName,
                    description = "",
                    isAiCreated = true
                )
                if (catId > 0L) {
                    assignMessageToCategory(
                        smsId = message.id,
                        categoryId = catId,
                        isAiAssigned = true,
                        reason = decision.reason
                    )
                }
            }
            decision
        }
    }

    fun startBatchCategorization(
        startMs: Long,
        endMs: Long,
        reclassifyExisting: Boolean = false,
        maxMessages: Int = 200
    ) {
        if (_batchState.value.isRunning) return
        batchJob = scope.launch {
            val settings = settingsRepository.getCurrentSettings()
            val isPersian = settings.language.resolveIsPersian()
            if (!settings.isAiConfigured) {
                _batchState.value = CategorizationBatchState(
                    isRunning = false,
                    lastMessage = if (isPersian) {
                        "ابتدا API یا مدل لوکال هوش مصنوعی را تنظیم کنید."
                    } else {
                        "Configure an AI API or local model first."
                    }
                )
                return@launch
            }

            val allInRange = smsCategoryDao.getSmsInRangeForCategorization(
                startMs = startMs,
                endMs = endMs,
                limit = maxMessages.coerceIn(1, 500)
            )
            val alreadyAssigned = if (reclassifyExisting) {
                emptySet()
            } else {
                smsCategoryDao.getAllAssignedSmsIds().toSet()
            }
            val queue = allInRange.filter { it.body.isNotBlank() && it.id !in alreadyAssigned }

            if (queue.isEmpty()) {
                _batchState.value = CategorizationBatchState(
                    isRunning = false,
                    lastMessage = if (isPersian) {
                        "پیامک جدیدی برای دسته‌بندی در این بازه یافت نشد."
                    } else {
                        "No uncategorized SMS messages found in this range."
                    }
                )
                return@launch
            }

            _batchState.value = CategorizationBatchState(
                isRunning = true,
                totalCount = queue.size,
                processedCount = 0,
                assignedCount = 0,
                skippedCount = 0,
                errorCount = 0,
                lastMessage = null
            )

            var assigned = 0
            var skipped = 0
            var errors = 0
            try {
                queue.forEachIndexed { index, msg ->
                    val res = categorizeSingleMessage(msg)
                    res.fold(
                        onSuccess = { decision ->
                            if (!decision.categoryName.isNullOrBlank()) assigned++ else skipped++
                        },
                        onFailure = {
                            errors++
                        }
                    )
                    _batchState.update {
                        it.copy(
                            processedCount = index + 1,
                            assignedCount = assigned,
                            skippedCount = skipped,
                            errorCount = errors
                        )
                    }
                }
                _batchState.update {
                    it.copy(
                        isRunning = false,
                        lastMessage = if (isPersian) {
                            "بررسی پایان یافت: $assigned دسته‌بندی شد، $skipped بدون دسته، $errors خطا."
                        } else {
                            "Scan complete: $assigned categorized, $skipped skipped, $errors errors."
                        }
                    )
                }
            } catch (_: CancellationException) {
                _batchState.update {
                    it.copy(
                        isRunning = false,
                        lastMessage = if (isPersian) {
                            "بررسی خودکار توسط کاربر متوقف شد."
                        } else {
                            "Batch categorization stopped."
                        }
                    )
                }
            } finally {
                batchJob = null
            }
        }
    }

    fun cancelBatchCategorization() {
        aiSearchClient.cancelLocalGeneration()
        batchJob?.cancel()
        batchJob = null
        _batchState.update { it.copy(isRunning = false) }
    }

    companion object {
        fun parseCategoryDecision(rawOutput: String): ParsedCategoryDecision {
            val cleaned = rawOutput
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            // Try extracting the first JSON object
            val start = cleaned.indexOf('{')
            val end = cleaned.lastIndexOf('}')
            if (start >= 0 && end > start) {
                val jsonSlice = cleaned.substring(start, end + 1)
                val parsed = runCatching { JSONObject(jsonSlice) }.getOrNull()
                if (parsed != null) {
                    val rawCat = if (parsed.isNull("category")) {
                        null
                    } else {
                        parsed.optString("category", "").trim()
                    }
                    val normalizedCat = normalizeCategoryName(rawCat)
                    val reason = parsed.optString("reason", "").trim().take(220)
                    return ParsedCategoryDecision(normalizedCat, reason)
                }
            }

            // Tolerant fallback: check for NONE/null
            val firstLine = cleaned.lines().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            return ParsedCategoryDecision(
                categoryName = normalizeCategoryName(firstLine),
                reason = ""
            )
        }

        private fun normalizeCategoryName(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim().trim('"', '\'', '`', '.', '،')
            val lower = trimmed.lowercase()
            if (lower == "null" || lower == "none" || lower == "n/a" || lower == "ندارد" || lower == "هیچ") {
                return null
            }
            return trimmed.take(40)
        }
    }
}
