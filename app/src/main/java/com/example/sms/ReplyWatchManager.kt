package com.example.sms

import android.Manifest
import android.content.Context
import android.provider.Telephony
import com.example.core.compat.AndroidCompat
import com.example.core.localization.resolveIsPersian
import com.example.data.local.SmsDao
import com.example.data.local.SmsMessage
import com.example.data.preferences.SettingsRepository
import com.example.data.sms.ContactsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ReplyWatchManager(
    private val context: Context,
    private val smsDao: SmsDao,
    private val settingsRepository: SettingsRepository
) {

    suspend fun toggleWatch(
        threadId: Long,
        address: String,
        displayName: String
    ): Boolean = withContext(Dispatchers.IO) {
        val current = settingsRepository.getCurrentSettings().replyWatches
        val existing = current.firstOrNull { it.matchesSender(threadId, address) }
        if (existing != null) {
            stopWatch(existing.threadId, existing.address)
            false
        } else {
            startWatch(threadId, address, displayName)
            true
        }
    }

    suspend fun startWatch(
        threadId: Long,
        address: String,
        displayName: String
    ) = withContext(Dispatchers.IO) {
        val cleanAddress = address.trim()
        val normalized = ContactsRepository.normalizeNumberKey(cleanAddress)
        val settings = settingsRepository.getCurrentSettings()
        val now = System.currentTimeMillis()
        val updated = settings.replyWatches
            .filterNot { it.matchesSender(threadId, cleanAddress) } +
            ReplyWatch(
                threadId = threadId,
                address = cleanAddress,
                normalizedAddress = normalized,
                displayName = displayName.trim().ifBlank { cleanAddress },
                enabledAtMs = now
            )
        settingsRepository.saveReplyWatches(updated)
        ReplyWatchNotifier.cancelAlertForThread(context, threadId)
    }

    suspend fun stopWatch(threadId: Long, address: String = "") = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getCurrentSettings()
        val matching = settings.replyWatches.filter { it.matchesSender(threadId, address) }
        val remaining = settings.replyWatches.filterNot { it.matchesSender(threadId, address) }
        settingsRepository.saveReplyWatches(remaining)
        for (watch in matching) {
            ReplyWatchNotifier.cancelAlertForThread(context, watch.threadId)
        }
        if (threadId > 0L) {
            ReplyWatchNotifier.cancelAlertForThread(context, threadId)
        }
        if (remaining.none { it.hasReceivedReply }) {
            ReplyWatchScheduler.cancelScheduledCheck(context)
        }
    }

    suspend fun onThreadMarkedRead(threadId: Long) = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getCurrentSettings()
        val matching = settings.replyWatches.filter { it.threadId == threadId && it.hasReceivedReply }
        if (matching.isEmpty()) {
            ReplyWatchNotifier.cancelAlertForThread(context, threadId)
            return@withContext
        }
        val remaining = settings.replyWatches.filterNot { it.threadId == threadId && it.hasReceivedReply }
        settingsRepository.saveReplyWatches(remaining)
        ReplyWatchNotifier.cancelAlertForThread(context, threadId)
        if (remaining.none { it.hasReceivedReply }) {
            ReplyWatchScheduler.cancelScheduledCheck(context)
        }
    }

    suspend fun onAllThreadsMarkedRead() = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getCurrentSettings()
        val received = settings.replyWatches.filter { it.hasReceivedReply }
        if (received.isEmpty()) return@withContext
        ReplyWatchNotifier.cancelAllAlerts(context, received)
        val remaining = settings.replyWatches.filterNot { it.hasReceivedReply }
        settingsRepository.saveReplyWatches(remaining)
        ReplyWatchScheduler.cancelScheduledCheck(context)
    }

    suspend fun onIncomingSms(message: SmsMessage) = withContext(Dispatchers.IO) {
        if (message.isOutgoing || message.isRead) return@withContext
        val settings = settingsRepository.getCurrentSettings()
        if (settings.replyWatches.isEmpty()) return@withContext

        val now = System.currentTimeMillis()
        var changed = false
        var shouldSchedule = false

        val updated = settings.replyWatches.map { watch ->
            if (watch.matchesSender(message.threadId, message.address) &&
                ReplyWatchCodec.shouldTriggerInitialReply(
                    watch = watch,
                    messageId = message.id,
                    messageTimestampMs = message.timestamp,
                    isOutgoing = message.isOutgoing,
                    isRead = message.isRead
                )
            ) {
                changed = true
                shouldSchedule = true
                val newWatch = watch.copy(
                    threadId = if (watch.threadId > 0L) watch.threadId else message.threadId,
                    replyReceivedAtMs = message.timestamp,
                    lastReplyMessageId = message.id,
                    lastReplyBody = message.body,
                    lastAlertedAtMs = now,
                    alertCount = watch.alertCount + 1
                )
                ReplyWatchNotifier.showUrgentReplyAlert(
                    context = context,
                    watch = newWatch,
                    isPersian = settings.language.resolveIsPersian(),
                    ringtoneUriString = settings.smsRingtoneUri,
                    vibrate = settings.replyWatchVibrate,
                    channelVersion = settings.replyWatchChannelVersion,
                    showPreviewText = settings.showNotificationPreviewText
                )
                newWatch
            } else {
                watch
            }
        }

        if (changed) {
            settingsRepository.saveReplyWatches(updated)
        }
        if (shouldSchedule) {
            ReplyWatchScheduler.scheduleNextCheck(context, settings.replyWatchIntervalMinutes)
        }
    }

    suspend fun checkPendingWatchesAndRealert() = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getCurrentSettings()
        val watches = settings.replyWatches
        if (watches.isEmpty()) {
            ReplyWatchScheduler.cancelScheduledCheck(context)
            return@withContext
        }

        val now = System.currentTimeMillis()
        val isPersian = settings.language.resolveIsPersian()
        val remaining = mutableListOf<ReplyWatch>()
        var changed = false

        for (watch in watches) {
            // Check both Room and system SMS provider (if readable) for unread replies
            val threadMsgs = smsDao.getThreadMessagesOnce(watch.threadId)
            val unreadReplies = threadMsgs
                .filter { !it.isOutgoing && !it.isRead && it.timestamp >= watch.enabledAtMs - 5_000L }
                .sortedByDescending { it.timestamp }

            if (!watch.hasReceivedReply) {
                // Still waiting — check if an unread reply slipped in since last check
                val newest = unreadReplies.firstOrNull()
                if (newest != null) {
                    val triggered = watch.copy(
                        replyReceivedAtMs = newest.timestamp,
                        lastReplyMessageId = newest.id,
                        lastReplyBody = newest.body,
                        lastAlertedAtMs = now,
                        alertCount = 1
                    )
                    ReplyWatchNotifier.showUrgentReplyAlert(
                        context = context,
                        watch = triggered,
                        isPersian = isPersian,
                        ringtoneUriString = settings.smsRingtoneUri,
                        vibrate = settings.replyWatchVibrate,
                        channelVersion = settings.replyWatchChannelVersion,
                        showPreviewText = settings.showNotificationPreviewText
                    )
                    remaining.add(triggered)
                    changed = true
                } else {
                    remaining.add(watch)
                }
                continue
            }

            // Reply was received earlier — check if user already read it (in this app OR system SMS app)
            val readInSystem = isMarkedReadInSystemProvider(watch.threadId, watch.replyReceivedAtMs)
            val stillUnread = unreadReplies.isNotEmpty() && !readInSystem
            if (!stillUnread) {
                // Mark locally read if system provider says it's read
                if (readInSystem && unreadReplies.isNotEmpty()) {
                    smsDao.markThreadRead(watch.threadId)
                }
                ReplyWatchNotifier.cancelAlertForThread(context, watch.threadId)
                changed = true
                continue
            }

            val latestUnread = unreadReplies.first()
            if (ReplyWatchCodec.isRepeatAlertDue(watch, settings.replyWatchIntervalMinutes, now)) {
                val updatedWatch = watch.copy(
                    lastReplyMessageId = latestUnread.id,
                    lastReplyBody = latestUnread.body,
                    lastAlertedAtMs = now,
                    alertCount = watch.alertCount + 1
                )
                ReplyWatchNotifier.showUrgentReplyAlert(
                    context = context,
                    watch = updatedWatch,
                    isPersian = isPersian,
                    ringtoneUriString = settings.smsRingtoneUri,
                    vibrate = settings.replyWatchVibrate,
                    channelVersion = settings.replyWatchChannelVersion,
                    showPreviewText = settings.showNotificationPreviewText
                )
                remaining.add(updatedWatch)
                changed = true
            } else {
                remaining.add(watch)
            }
        }

        if (changed) {
            settingsRepository.saveReplyWatches(remaining)
        }

        if (remaining.any { it.hasReceivedReply }) {
            ReplyWatchScheduler.scheduleNextCheck(context, settings.replyWatchIntervalMinutes)
        } else {
            ReplyWatchScheduler.cancelScheduledCheck(context)
        }
    }

    suspend fun sendTestUrgentAlert(isPersian: Boolean) = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getCurrentSettings()
        ReplyWatchNotifier.showUrgentReplyAlert(
            context = context,
            watch = ReplyWatch(
                threadId = -1L,
                address = "",
                normalizedAddress = "",
                displayName = if (isPersian) "مخاطب آزمایشی" else "Test Sender",
                enabledAtMs = System.currentTimeMillis(),
                replyReceivedAtMs = System.currentTimeMillis(),
                alertCount = 1
            ),
            isPersian = isPersian,
            ringtoneUriString = settings.smsRingtoneUri,
            vibrate = settings.replyWatchVibrate,
            channelVersion = settings.replyWatchChannelVersion,
            showPreviewText = true,
            isTest = true
        )
    }

    private fun isMarkedReadInSystemProvider(threadId: Long, sinceTimestampMs: Long): Boolean {
        if (threadId <= 0L) return false
        if (!AndroidCompat.hasPermission(context, Manifest.permission.READ_SMS)) return false
        return runCatching {
            val selection = "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.TYPE} = ? AND ${Telephony.Sms.DATE} >= ?"
            val args = arrayOf(
                threadId.toString(),
                Telephony.Sms.MESSAGE_TYPE_INBOX.toString(),
                (sinceTimestampMs - 5_000L).coerceAtLeast(0L).toString()
            )
            var foundAny = false
            var foundUnread = false
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(Telephony.Sms.READ),
                selection,
                args,
                null
            )?.use { cursor ->
                val readIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
                while (cursor.moveToNext()) {
                    foundAny = true
                    if (cursor.getInt(readIdx) == 0) {
                        foundUnread = true
                        break
                    }
                }
            }
            foundAny && !foundUnread
        }.getOrDefault(false)
    }
}
