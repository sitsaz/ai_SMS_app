package com.example.sms

import org.json.JSONArray
import org.json.JSONObject

enum class ScheduledSmsStatus {
    PENDING,
    SENT,
    FAILED,
    CANCELLED
}

data class ScheduledSmsItem(
    val id: Long,
    val threadId: Long,
    val address: String,
    val displayName: String,
    val body: String,
    val scheduledAtMs: Long,
    val createdAtMs: Long,
    val status: ScheduledSmsStatus = ScheduledSmsStatus.PENDING,
    val errorMessage: String = ""
)

object ScheduledSmsCodec {
    fun encode(items: List<ScheduledSmsItem>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("threadId", item.threadId)
                    put("address", item.address)
                    put("displayName", item.displayName)
                    put("body", item.body)
                    put("scheduledAtMs", item.scheduledAtMs)
                    put("createdAtMs", item.createdAtMs)
                    put("status", item.status.name)
                    put("errorMessage", item.errorMessage)
                }
            )
        }
        return arr.toString()
    }

    fun decode(rawJson: String): List<ScheduledSmsItem> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optLong("id", 0L)
                    val address = obj.optString("address").trim()
                    val body = obj.optString("body")
                    if (id <= 0L || address.isBlank() || body.isBlank()) continue
                    val status = runCatching {
                        ScheduledSmsStatus.valueOf(obj.optString("status", ScheduledSmsStatus.PENDING.name))
                    }.getOrDefault(ScheduledSmsStatus.PENDING)
                    add(
                        ScheduledSmsItem(
                            id = id,
                            threadId = obj.optLong("threadId", -1L),
                            address = address,
                            displayName = obj.optString("displayName").trim().ifBlank { address },
                            body = body,
                            scheduledAtMs = obj.optLong("scheduledAtMs", 0L),
                            createdAtMs = obj.optLong("createdAtMs", 0L),
                            status = status,
                            errorMessage = obj.optString("errorMessage")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
