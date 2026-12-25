package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class SmsRetryStatus {
    PENDING,
    SENT,
    DELIVERED,
    EXHAUSTED,
    CANCELLED
}

enum class BulkCampaignStatus {
    RUNNING,
    COMPLETED,
    STOPPED,
    RETRYING
}

enum class BulkItemStatus {
    PENDING,
    SENDING,
    SENT,
    DELIVERED,
    RETRYING,
    FAILED
}

data class BulkAttemptLogEntry(
    val attempt: Int,
    val status: String,
    val error: String = "",
    val atMs: Long = System.currentTimeMillis()
)

object BulkAttemptLogCodec {
    fun decode(rawJson: String): List<BulkAttemptLogEntry> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        BulkAttemptLogEntry(
                            attempt = obj.optInt("attempt", i + 1),
                            status = obj.optString("status", ""),
                            error = obj.optString("error", ""),
                            atMs = obj.optLong("atMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun append(
        rawJson: String,
        attempt: Int,
        status: String,
        error: String = "",
        atMs: Long = System.currentTimeMillis()
    ): String {
        val list = decode(rawJson).toMutableList()
        list.add(BulkAttemptLogEntry(attempt = attempt, status = status, error = error, atMs = atMs))
        val trimmed = if (list.size > 30) list.takeLast(30) else list
        val arr = JSONArray()
        for (entry in trimmed) {
            arr.put(
                JSONObject()
                    .put("attempt", entry.attempt)
                    .put("status", entry.status)
                    .put("error", entry.error)
                    .put("atMs", entry.atMs)
            )
        }
        return arr.toString()
    }
}

@Entity(
    tableName = "sms_retry_queue",
    indices = [
        Index(value = ["smsLocalId"], unique = true),
        Index(value = ["status", "nextRetryAtMs"]),
        Index(value = ["bulkItemId"])
    ]
)
data class SmsRetryQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val smsLocalId: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val attemptCount: Int = 1,
    val maxRetries: Int = 2,
    val retryIntervalSeconds: Int = 60,
    val nextRetryAtMs: Long = 0L,
    val status: String = SmsRetryStatus.PENDING.name,
    val lastError: String = "",
    val bulkCampaignId: Long? = null,
    val bulkItemId: Long? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bulk_campaigns",
    indices = [Index(value = ["startedAtMs"])]
)
data class BulkCampaignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val sourceType: String, // "TEXT" or "FILE"
    val sourceLabel: String = "",
    val templateText: String = "",
    val delayMs: Long = 800L,
    val retryEnabled: Boolean = false,
    val retryIntervalSeconds: Int = 60,
    val maxRetries: Int = 2,
    val totalCount: Int = 0,
    val status: String = BulkCampaignStatus.RUNNING.name,
    val startedAtMs: Long = System.currentTimeMillis(),
    val finishedAtMs: Long = 0L
)

@Entity(
    tableName = "bulk_campaign_items",
    foreignKeys = [
        ForeignKey(
            entity = BulkCampaignEntity::class,
            parentColumns = ["id"],
            childColumns = ["campaignId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["campaignId"]),
        Index(value = ["lastSmsLocalId"]),
        Index(value = ["status"])
    ]
)
data class BulkCampaignItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val campaignId: Long,
    val rowIndex: Int,
    val phoneNumber: String,
    val messageBody: String,
    val lastSmsLocalId: Long? = null,
    val status: String = BulkItemStatus.PENDING.name,
    val attemptCount: Int = 0,
    val maxRetries: Int = 0,
    val retryIntervalSeconds: Int = 60,
    val nextRetryAtMs: Long = 0L,
    val lastError: String = "",
    val attemptsLogJson: String = "[]",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class BulkCampaignSummary(
    val id: Long,
    val title: String,
    val sourceType: String,
    val sourceLabel: String,
    val templateText: String,
    val delayMs: Long,
    val retryEnabled: Boolean,
    val retryIntervalSeconds: Int,
    val maxRetries: Int,
    val totalCount: Int,
    val status: String,
    val startedAtMs: Long,
    val finishedAtMs: Long,
    val deliveredCount: Int,
    val sentCount: Int,
    val retryingCount: Int,
    val failedCount: Int,
    val pendingCount: Int,
    val retriedItemCount: Int
)
