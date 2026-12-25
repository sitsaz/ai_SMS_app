package com.example.sms

import com.example.data.sms.ContactsRepository
import org.json.JSONArray
import org.json.JSONObject

data class MutedSender(
    val threadId: Long,
    val address: String,
    val normalizedAddress: String,
    val displayName: String,
    val mutedAtMs: Long = System.currentTimeMillis()
) {
    fun matches(targetThreadId: Long, targetAddress: String): Boolean {
        if (threadId > 0L && targetThreadId > 0L && threadId == targetThreadId) {
            return true
        }
        val targetNorm = ContactsRepository.normalizeNumberKey(targetAddress)
        val selfNorm = normalizedAddress.ifBlank { ContactsRepository.normalizeNumberKey(address) }
        return selfNorm.isNotEmpty() && targetNorm.isNotEmpty() && selfNorm == targetNorm
    }
}

object MutedSenderCodec {
    fun encode(items: List<MutedSender>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject()
                    .put("threadId", item.threadId)
                    .put("address", item.address)
                    .put("normalizedAddress", item.normalizedAddress)
                    .put("displayName", item.displayName)
                    .put("mutedAtMs", item.mutedAtMs)
            )
        }
        return arr.toString()
    }

    fun decode(rawJson: String): List<MutedSender> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val addr = obj.optString("address", "").trim()
                    val tid = obj.optLong("threadId", 0L)
                    if (addr.isEmpty() && tid <= 0L) continue
                    val norm = obj.optString("normalizedAddress", "")
                        .ifBlank { ContactsRepository.normalizeNumberKey(addr) }
                    add(
                        MutedSender(
                            threadId = tid,
                            address = addr,
                            normalizedAddress = norm,
                            displayName = obj.optString("displayName", addr).ifBlank { addr },
                            mutedAtMs = obj.optLong("mutedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
