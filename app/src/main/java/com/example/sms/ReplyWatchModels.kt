package com.example.sms

import com.example.data.sms.ContactsRepository
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tracks a sender/thread for which the user enabled "Waiting for Reply".
 * Once a new incoming unread message arrives after [enabledAtMs], the app posts a
 * prominent alert notification and re-checks every N minutes until read or stopped.
 */
data class ReplyWatch(
    val threadId: Long,
    val address: String,
    val normalizedAddress: String,
    val displayName: String,
    val enabledAtMs: Long,
    val replyReceivedAtMs: Long = 0L,
    val lastReplyMessageId: Long = -1L,
    val lastReplyBody: String = "",
    val lastAlertedAtMs: Long = 0L,
    val alertCount: Int = 0
) {
    val hasReceivedReply: Boolean get() = replyReceivedAtMs > 0L

    fun matchesSender(candidateThreadId: Long, candidateAddress: String): Boolean {
        if (threadId > 0L && candidateThreadId == threadId) return true
        val normCandidate = ContactsRepository.normalizeNumberKey(candidateAddress)
        if (normCandidate.isNotBlank() && normalizedAddress.isNotBlank()) {
            return normCandidate == normalizedAddress
        }
        return address.equals(candidateAddress, ignoreCase = true)
    }
}

object ReplyWatchCodec {
    private const val CLOCK_SKEW_TOLERANCE_MS = 5_000L
    private const val INTERVAL_GRACE_MS = 10_000L

    fun encode(watches: List<ReplyWatch>): String {
        val arr = JSONArray()
        for (watch in watches) {
            arr.put(
                JSONObject().apply {
                    put("threadId", watch.threadId)
                    put("address", watch.address)
                    put("normalizedAddress", watch.normalizedAddress)
                    put("displayName", watch.displayName)
                    put("enabledAtMs", watch.enabledAtMs)
                    put("replyReceivedAtMs", watch.replyReceivedAtMs)
                    put("lastReplyMessageId", watch.lastReplyMessageId)
                    put("lastReplyBody", watch.lastReplyBody)
                    put("lastAlertedAtMs", watch.lastAlertedAtMs)
                    put("alertCount", watch.alertCount)
                }
            )
        }
        return arr.toString()
    }

    fun decode(rawJson: String): List<ReplyWatch> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val threadId = obj.optLong("threadId", -1L)
                    val address = obj.optString("address").trim()
                    if (threadId <= 0L && address.isBlank()) continue
                    val normalized = obj.optString("normalizedAddress").trim()
                        .ifBlank { ContactsRepository.normalizeNumberKey(address) }
                    add(
                        ReplyWatch(
                            threadId = threadId,
                            address = address,
                            normalizedAddress = normalized,
                            displayName = obj.optString("displayName").trim().ifBlank { address },
                            enabledAtMs = obj.optLong("enabledAtMs", 0L),
                            replyReceivedAtMs = obj.optLong("replyReceivedAtMs", 0L),
                            lastReplyMessageId = obj.optLong("lastReplyMessageId", -1L),
                            lastReplyBody = obj.optString("lastReplyBody"),
                            lastAlertedAtMs = obj.optLong("lastAlertedAtMs", 0L),
                            alertCount = obj.optInt("alertCount", 0).coerceAtLeast(0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun shouldTriggerInitialReply(
        watch: ReplyWatch,
        messageId: Long,
        messageTimestampMs: Long,
        isOutgoing: Boolean,
        isRead: Boolean
    ): Boolean {
        if (isOutgoing || isRead) return false
        if (messageTimestampMs < watch.enabledAtMs - CLOCK_SKEW_TOLERANCE_MS) return false
        // Avoid re-triggering for the exact same message already alerted
        if (watch.hasReceivedReply && messageId > 0L && watch.lastReplyMessageId == messageId) {
            return false
        }
        return true
    }

    fun isRepeatAlertDue(
        watch: ReplyWatch,
        intervalMinutes: Int,
        nowMs: Long
    ): Boolean {
        if (!watch.hasReceivedReply) return false
        val safeIntervalMs = intervalMinutes.coerceIn(1, 1440) * 60_000L
        if (watch.lastAlertedAtMs <= 0L) return true
        return (nowMs - watch.lastAlertedAtMs) >= (safeIntervalMs - INTERVAL_GRACE_MS)
    }
}
