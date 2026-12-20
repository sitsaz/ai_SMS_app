package com.example.data.ai.local

import org.json.JSONArray
import org.json.JSONObject

enum class LocalAiMode {
    CLOUD_WITH_LOCAL_FALLBACK,
    LOCAL_ONLY,
    CLOUD_ONLY
}

enum class PersianQualityLevel {
    BASIC,
    GOOD,
    HIGH
}

data class LocalModelSpec(
    val id: String,
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val approxSizeMb: Int,
    val minRamGb: Int,
    val persianQuality: PersianQualityLevel,
    val contextTokens: Int,
    val descriptionEn: String,
    val descriptionFa: String,
    val repoUrl: String
)

data class InstalledLocalModel(
    val modelId: String,
    val displayName: String,
    val fileName: String,
    val contentUri: String = "",
    val filePath: String = "",
    val storageLabel: String = "",
    val sizeBytes: Long = 0L,
    val contextTokens: Int = 2048,
    val persistsAfterUninstall: Boolean = true,
    val isImported: Boolean = false
)

sealed interface LocalModelDownloadState {
    data object Idle : LocalModelDownloadState
    data class Downloading(
        val modelId: String,
        val bytesRead: Long,
        val totalBytes: Long
    ) : LocalModelDownloadState {
        val progress: Float
            get() = if (totalBytes > 0L) (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
        val percent: Int get() = (progress * 100f).toInt().coerceIn(0, 100)
    }
    data class Completed(val model: InstalledLocalModel) : LocalModelDownloadState
    data class Error(val modelId: String, val message: String) : LocalModelDownloadState
}

object LocalModelCatalog {
    const val DOWNLOADS_SUBFOLDER = "AiSmsModels"

    val models: List<LocalModelSpec> = listOf(
        LocalModelSpec(
            id = "qwen3_0_6b_int4",
            displayName = "Qwen3 0.6B (INT4 Ultra-Light)",
            fileName = "Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
            approxSizeMb = 328,
            minRamGb = 3,
            persianQuality = PersianQualityLevel.GOOD,
            contextTokens = 2048,
            descriptionEn = "Smallest and fastest mobile model with multilingual Persian understanding.",
            descriptionFa = "کم‌حجم‌ترین و سریع‌ترین مدل موبایلی با قابلیت درک و پاسخ فارسی.",
            repoUrl = "https://huggingface.co/litert-community/Qwen3-0.6B"
        ),
        LocalModelSpec(
            id = "qwen3_0_6b_int8",
            displayName = "Qwen3 0.6B (INT8 Stable)",
            fileName = "Qwen3-0.6B.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm",
            approxSizeMb = 586,
            minRamGb = 4,
            persianQuality = PersianQualityLevel.GOOD,
            contextTokens = 2048,
            descriptionEn = "Dynamic INT8 quantization with broad CPU compatibility across Android phones.",
            descriptionFa = "نسخه INT8 با پایداری و سازگاری بالاتر روی پردازنده اکثر گوشی‌ها.",
            repoUrl = "https://huggingface.co/litert-community/Qwen3-0.6B"
        ),
        LocalModelSpec(
            id = "qwen2_5_0_5b_q8",
            displayName = "Qwen2.5 0.5B Instruct (INT8)",
            fileName = "Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/resolve/main/Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.litertlm",
            approxSizeMb = 500,
            minRamGb = 3,
            persianQuality = PersianQualityLevel.BASIC,
            contextTokens = 1280,
            descriptionEn = "Tiny instruction-tuned model for quick offline summaries and short Persian SMS Q&A.",
            descriptionFa = "مدل بسیار سبک برای خلاصه‌سازی سریع آفلاین و پرسش‌های کوتاه فارسی.",
            repoUrl = "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct"
        ),
        LocalModelSpec(
            id = "qwen2_5_1_5b_q8",
            displayName = "Qwen2.5 1.5B Instruct (INT8)",
            fileName = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            approxSizeMb = 1540,
            minRamGb = 6,
            persianQuality = PersianQualityLevel.HIGH,
            contextTokens = 4096,
            descriptionEn = "Best offline Persian comprehension and 4K context window for 6GB+ RAM devices.",
            descriptionFa = "بهترین درک فارسی و پنجره کانتکس بزرگ‌تر؛ مناسب گوشی‌های ۶ گیگابایت رم به بالا.",
            repoUrl = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct"
        )
    )

    fun findById(id: String): LocalModelSpec? = models.firstOrNull { it.id == id }
}

object InstalledLocalModelCodec {
    fun encode(models: List<InstalledLocalModel>): String {
        val arr = JSONArray()
        for (m in models) {
            arr.put(
                JSONObject().apply {
                    put("modelId", m.modelId)
                    put("displayName", m.displayName)
                    put("fileName", m.fileName)
                    put("contentUri", m.contentUri)
                    put("filePath", m.filePath)
                    put("storageLabel", m.storageLabel)
                    put("sizeBytes", m.sizeBytes)
                    put("contextTokens", m.contextTokens)
                    put("persistsAfterUninstall", m.persistsAfterUninstall)
                    put("isImported", m.isImported)
                }
            )
        }
        return arr.toString()
    }

    fun decode(rawJson: String): List<InstalledLocalModel> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("modelId").trim()
                    val fileName = obj.optString("fileName").trim()
                    if (id.isEmpty() || fileName.isEmpty()) continue
                    add(
                        InstalledLocalModel(
                            modelId = id,
                            displayName = obj.optString("displayName").trim().ifBlank { fileName },
                            fileName = fileName,
                            contentUri = obj.optString("contentUri").trim(),
                            filePath = obj.optString("filePath").trim(),
                            storageLabel = obj.optString("storageLabel").trim(),
                            sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                            contextTokens = obj.optInt("contextTokens", 2048).coerceIn(512, 8192),
                            persistsAfterUninstall = obj.optBoolean("persistsAfterUninstall", true),
                            isImported = obj.optBoolean("isImported", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

object LocalModelPromptBudget {
    /**
     * Compactly trims context text so small mobile models (0.5B-1.5B, 1.2K-4K KV cache)
     * keep the newest/most relevant lines without overflowing token limits.
     */
    fun trimContextForLocalModel(rawContext: String, contextTokens: Int): String {
        val maxChars = (contextTokens.coerceIn(512, 4096) * 1.4f).toInt().coerceIn(900, 5200)
        val trimmed = rawContext.trim()
        if (trimmed.length <= maxChars) return trimmed
        val lines = trimmed.lines().filter { it.isNotBlank() }
        val kept = ArrayDeque<String>()
        var total = 0
        for (line in lines.asReversed()) {
            val cost = line.length + 1
            if (total + cost > maxChars && kept.isNotEmpty()) break
            kept.addFirst(line.take(maxChars))
            total += cost
        }
        return kept.joinToString("\n").takeLast(maxChars)
    }
}
