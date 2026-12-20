package com.example.core.links

import android.content.Intent

sealed interface DeepLinkTarget {
    data class Thread(
        val threadId: Long,
        val address: String,
        val messageId: Long = -1L
    ) : DeepLinkTarget

    data class AiTopic(val topicId: Long) : DeepLinkTarget
    data object Notifications : DeepLinkTarget
    data object Archive : DeepLinkTarget
    data class ComposeRecipient(val recipient: String) : DeepLinkTarget
}

/**
 * Parses incoming notification and external intent extras so background/cold-start
 * deep jumping works reliably for SMS threads, AI chat topics, and app tabs.
 */
object NotificationDeepLinkParser {
    const val EXTRA_OPEN_DESTINATION = "extra_open_destination"
    const val EXTRA_OPEN_THREAD_ID = "extra_open_thread_id"
    const val EXTRA_OPEN_ADDRESS = "extra_open_address"
    const val EXTRA_OPEN_MESSAGE_ID = "extra_open_message_id"
    const val EXTRA_OPEN_TOPIC_ID = "extra_open_topic_id"

    fun parse(intent: Intent?): DeepLinkTarget? {
        if (intent == null) return null

        val dest = intent.getStringExtra(EXTRA_OPEN_DESTINATION)?.trim()?.uppercase().orEmpty()

        val topicId = listOf(
            intent.getLongExtra(EXTRA_OPEN_TOPIC_ID, -1L),
            intent.getLongExtra("extra_topic_id", -1L),
            intent.getLongExtra("topic_id", -1L)
        ).firstOrNull { it > 0L } ?: -1L

        if (topicId > 0L || dest == "AI_TOPIC" || dest == "AI_CHAT") {
            if (topicId > 0L) return DeepLinkTarget.AiTopic(topicId)
        }

        val threadId = listOf(
            intent.getLongExtra(EXTRA_OPEN_THREAD_ID, -1L),
            intent.getLongExtra("extra_thread_id", -1L),
            intent.getLongExtra("sms_thread_id", -1L),
            intent.getLongExtra("thread_id", -1L)
        ).firstOrNull { it > 0L } ?: -1L

        val address = sequenceOf(
            intent.getStringExtra(EXTRA_OPEN_ADDRESS),
            intent.getStringExtra("address"),
            intent.getStringExtra("sender")
        ).firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()

        val msgId = listOf(
            intent.getLongExtra(EXTRA_OPEN_MESSAGE_ID, -1L),
            intent.getLongExtra("extra_message_id", -1L),
            intent.getLongExtra("message_id", -1L)
        ).firstOrNull { it > 0L } ?: -1L

        if (threadId > 0L && address.isNotBlank()) {
            return DeepLinkTarget.Thread(threadId, address, msgId)
        }
        if (threadId > 0L) {
            return DeepLinkTarget.Thread(threadId, "", msgId)
        }

        when (dest) {
            "NOTIFICATIONS", "ALERTS" -> return DeepLinkTarget.Notifications
            "ARCHIVE" -> return DeepLinkTarget.Archive
        }

        if (intent.action == Intent.ACTION_SENDTO || intent.action == Intent.ACTION_SEND) {
            val recipient = intent.data?.schemeSpecificPart?.trim().orEmpty()
                .ifBlank { address }
            if (recipient.isNotEmpty()) {
                return DeepLinkTarget.ComposeRecipient(recipient)
            }
        }

        return null
    }
}
