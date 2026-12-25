package com.example.data.sms

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.compat.AndroidCompat
import com.example.data.local.ConversationRow
import com.example.data.local.DeliveryStatus
import com.example.data.local.PinnedThreadEntity
import com.example.data.local.SmsDao
import com.example.data.local.SmsMessage
import com.example.data.local.SmsThreadDao
import com.example.data.local.SmsThreadEntity
import com.example.data.preferences.SettingsRepository
import com.example.sms.ReplyWatchManager
import com.example.sms.SmsSenderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class SmsDispatchResult(
    val threadId: Long,
    val localMessageId: Long
)

class SmsRepository(
    private val context: Context,
    private val smsDao: SmsDao,
    private val smsThreadDao: SmsThreadDao? = null,
    private val contactsRepository: ContactsRepository,
    private val senderManager: SmsSenderManager,
    private val settingsRepository: SettingsRepository,
    private val replyWatchManager: ReplyWatchManager? = null,
    private val categorizationManagerProvider: (() -> com.example.data.ai.SmsCategorizationManager)? = null,
    private val smsRetryManagerProvider: (() -> com.example.sms.SmsRetryManager)? = null
) {

    fun observeConversations(): Flow<List<ConversationRow>> = smsDao.observeConversations()

    fun observeThreadMessages(threadId: Long): Flow<List<SmsMessage>> =
        smsDao.observeThreadMessages(threadId)

    fun observePinnedMessagesInThread(threadId: Long): Flow<List<SmsMessage>> =
        smsDao.observePinnedMessagesInThread(threadId)

    suspend fun syncFromSystemInbox(limit: Int? = null): Int = withContext(Dispatchers.IO) {
        if (!AndroidCompat.hasPermission(context, Manifest.permission.READ_SMS)) {
            return@withContext 0
        }
        val contactMap = contactsRepository.buildLookupMap()
        val pinnedBySysId = smsDao.getPinnedSystemSmsMeta().associateBy { it.systemSmsId }
        val imported = mutableListOf<SmsMessage>()

        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.THREAD_ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ,
            Telephony.Sms.STATUS
        )

        runCatching {
            val sortOrder = if (limit != null && limit > 0) {
                "${Telephony.Sms.DATE} DESC LIMIT $limit"
            } else {
                "${Telephony.Sms.DATE} DESC"
            }
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                val threadIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
                val addressIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val typeIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val readIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
                val statusIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.STATUS)

                while (cursor.moveToNext()) {
                    val sysId = cursor.getLong(idIdx)
                    val threadId = cursor.getLong(threadIdx)
                    val address = cursor.getString(addressIdx)?.trim().orEmpty().ifBlank { "Unknown" }
                    val normalized = ContactsRepository.normalizeNumberKey(address)
                    val body = cursor.getString(bodyIdx).orEmpty()
                    val date = cursor.getLong(dateIdx)
                    val type = cursor.getInt(typeIdx)
                    val isOutgoing = type == Telephony.Sms.MESSAGE_TYPE_SENT ||
                        type == Telephony.Sms.MESSAGE_TYPE_OUTBOX ||
                        type == Telephony.Sms.MESSAGE_TYPE_QUEUED
                    val isRead = cursor.getInt(readIdx) == 1 || isOutgoing
                    val statusVal = cursor.getInt(statusIdx)
                    val deliveryStatus = when {
                        !isOutgoing -> DeliveryStatus.NONE
                        type == Telephony.Sms.MESSAGE_TYPE_FAILED -> DeliveryStatus.FAILED
                        statusVal == Telephony.Sms.STATUS_COMPLETE -> DeliveryStatus.DELIVERED
                        statusVal == Telephony.Sms.STATUS_FAILED -> DeliveryStatus.FAILED
                        statusVal == Telephony.Sms.STATUS_PENDING -> DeliveryStatus.SENDING
                        else -> DeliveryStatus.SENT
                    }

                    val resolvedName = contactMap[normalized]
                    val pinnedMeta = pinnedBySysId[sysId]
                    imported.add(
                        SmsMessage(
                            systemSmsId = sysId,
                            threadId = threadId,
                            sender = resolvedName ?: address,
                            address = address,
                            normalizedAddress = normalized,
                            contactName = resolvedName,
                            body = body,
                            timestamp = date,
                            isOutgoing = isOutgoing,
                            deliveryStatus = deliveryStatus.name,
                            isRead = isRead,
                            isPinned = pinnedMeta?.isPinned ?: false,
                            pinnedAt = pinnedMeta?.pinnedAt ?: 0L
                        )
                    )
                }
            }
        }.onFailure { err ->
            Log.e("SmsRepository", "Error querying system SMS", err)
        }

        if (imported.isNotEmpty()) {
            for (batch in imported.chunked(300)) {
                smsDao.upsertAll(batch)
            }
            for (tid in imported.map { it.threadId }.distinct()) {
                syncThreadSummary(tid)
            }
        }
        imported.size
    }

    suspend fun syncRecentChanges(limit: Int = 80): Int {
        val count = syncFromSystemInbox(limit = limit)
        replyWatchManager?.checkPendingWatchesAndRealert()
        return count
    }

    suspend fun resolveOrCreateThreadId(address: String): Long = withContext(Dispatchers.IO) {
        val normalized = ContactsRepository.normalizeNumberKey(address)
        val existing = smsDao.findLatestByNormalizedAddress(normalized)
        if (existing != null) return@withContext existing.threadId

        val systemThread = runCatching {
            Telephony.Threads.getOrCreateThreadId(context, address)
        }.getOrNull()
        if (systemThread != null && systemThread > 0L) {
            return@withContext systemThread
        }
        smsDao.nextSyntheticThreadId()
    }

    suspend fun sendSmsMessage(
        address: String,
        body: String,
        existingThreadId: Long? = null
    ): Result<Long> = sendSmsMessageWithId(
        address = address,
        body = body,
        existingThreadId = existingThreadId,
        isRetryAttempt = false
    ).map { it.threadId }

    suspend fun sendSmsMessageWithId(
        address: String,
        body: String,
        existingThreadId: Long? = null,
        isRetryAttempt: Boolean = false,
        skipAutoRetryOnFailure: Boolean = false
    ): Result<SmsDispatchResult> = withContext(Dispatchers.IO) {
        val cleanAddress = address.trim()
        val cleanBody = body.trim()
        if (cleanAddress.isEmpty() || cleanBody.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Empty address or body"))
        }

        val now = System.currentTimeMillis()
        val threadId = existingThreadId ?: resolveOrCreateThreadId(cleanAddress)
        val normalized = ContactsRepository.normalizeNumberKey(cleanAddress)
        val contactName = contactsRepository.buildLookupMap()[normalized]

        var systemSmsId: Long? = null
        if (AndroidCompat.isDefaultSmsApp(context)) {
            runCatching {
                val values = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, cleanAddress)
                    put(Telephony.Sms.BODY, cleanBody)
                    put(Telephony.Sms.DATE, now)
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                    put(Telephony.Sms.THREAD_ID, threadId)
                }
                val uri: Uri? = context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
                systemSmsId = uri?.lastPathSegment?.toLongOrNull()
            }
        }

        val localId = smsDao.insertMessage(
            SmsMessage(
                systemSmsId = systemSmsId,
                threadId = threadId,
                sender = contactName ?: cleanAddress,
                address = cleanAddress,
                normalizedAddress = normalized,
                contactName = contactName,
                body = cleanBody,
                timestamp = now,
                isOutgoing = true,
                deliveryStatus = DeliveryStatus.SENDING.name,
                isRead = true
            )
        )

        val sendResult = senderManager.sendSms(localId, cleanAddress, cleanBody)
        if (sendResult.isFailure) {
            val errMsg = sendResult.exceptionOrNull()?.localizedMessage ?: "SMS send failed"
            smsDao.updateDeliveryStatus(localId, DeliveryStatus.FAILED.name)
            syncThreadSummary(threadId)
            if (!isRetryAttempt && !skipAutoRetryOnFailure) {
                runCatching { smsRetryManagerProvider?.invoke()?.onSmsFailed(localId, errMsg) }
            }
            return@withContext Result.failure(sendResult.exceptionOrNull() ?: Exception(errMsg))
        }

        syncThreadSummary(threadId)
        Result.success(SmsDispatchResult(threadId = threadId, localMessageId = localId))
    }

    suspend fun handleIncomingSms(
        address: String,
        body: String,
        timestamp: Long
    ) = withContext(Dispatchers.IO) {
        val cleanAddress = address.trim().ifBlank { "Unknown" }
        val normalized = ContactsRepository.normalizeNumberKey(cleanAddress)
        val threadId = resolveOrCreateThreadId(cleanAddress)
        val contactName = contactsRepository.buildLookupMap()[normalized]

        var systemSmsId: Long? = null
        if (AndroidCompat.isDefaultSmsApp(context)) {
            runCatching {
                val values = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, cleanAddress)
                    put(Telephony.Sms.BODY, body)
                    put(Telephony.Sms.DATE, timestamp)
                    put(Telephony.Sms.READ, 0)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                    put(Telephony.Sms.THREAD_ID, threadId)
                }
                val uri = context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
                systemSmsId = uri?.lastPathSegment?.toLongOrNull()
            }
        }

        val incomingEntity = SmsMessage(
            systemSmsId = systemSmsId,
            threadId = threadId,
            sender = contactName ?: cleanAddress,
            address = cleanAddress,
            normalizedAddress = normalized,
            contactName = contactName,
            body = body,
            timestamp = timestamp,
            isOutgoing = false,
            deliveryStatus = DeliveryStatus.NONE.name,
            isRead = false
        )
        val localId = smsDao.insertMessage(incomingEntity)

        syncThreadSummary(threadId)

        val persistedIncoming = incomingEntity.copy(id = if (localId > 0L) localId else incomingEntity.id)
        replyWatchManager?.onIncomingSms(persistedIncoming)
        categorizationManagerProvider?.invoke()?.categorizeIncomingAsync(persistedIncoming)

        val settings = settingsRepository.getCurrentSettings()
        if (settings.autoCopyOtp) {
            val isPersian = settings.language.code.equals("fa", ignoreCase = true) ||
                settings.resolvedCalendarMode == com.example.core.localization.CalendarMode.JALALI
            com.example.sms.OtpExtractor.copyOtpIfDetected(
                context = context,
                body = body,
                isPersian = isPersian,
                showToast = true
            )
        }

        postIncomingSmsNotification(
            threadId = threadId,
            messageId = localId,
            address = cleanAddress,
            title = contactName ?: cleanAddress,
            body = body
        )
    }

    private suspend fun postIncomingSmsNotification(
        threadId: Long,
        messageId: Long,
        address: String,
        title: String,
        body: String
    ) {
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.smsNotificationsEnabled) return
        if (settings.isSenderMuted(threadId, address)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AndroidCompat.hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        ) {
            return
        }
        val channelId = AndroidCompat.ensureSmsNotificationChannel(
            context = context,
            title = "SMS Messages",
            channelVersion = settings.notificationChannelVersion,
            ringtoneUriString = settings.smsRingtoneUri,
            vibrate = settings.notificationVibrate
        )
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_DESTINATION, "THREAD")
            putExtra(MainActivity.EXTRA_OPEN_THREAD_ID, threadId)
            putExtra(MainActivity.EXTRA_OPEN_ADDRESS, address)
            putExtra(MainActivity.EXTRA_OPEN_MESSAGE_ID, messageId)
        }
        val pi = PendingIntent.getActivity(
            context,
            threadId.toInt(),
            launchIntent,
            AndroidCompat.pendingIntentImmutableFlags()
        )
        val displayBody = if (settings.showNotificationPreviewText) {
            body
        } else {
            "New SMS message received"
        }
        val isPersian = settings.language.code.equals("fa", ignoreCase = true) ||
            settings.resolvedCalendarMode == com.example.core.localization.CalendarMode.JALALI

        val markReadLabel = if (isPersian) "خوانده شد" else "Mark as read"
        val replyLabel = if (isPersian) "پاسخ سریع" else "Reply"
        val replyHint = if (isPersian) "پاسخ خود را بنویسید..." else "Type a reply..."

        val markReadIntent = Intent(context, com.example.sms.SmsNotificationActionReceiver::class.java).apply {
            action = com.example.sms.SmsNotificationActionReceiver.ACTION_MARK_SMS_READ
            putExtra(com.example.sms.SmsNotificationActionReceiver.EXTRA_THREAD_ID, threadId)
        }
        val markReadPi = PendingIntent.getBroadcast(
            context,
            (threadId.toInt() * 31) + 1,
            markReadIntent,
            AndroidCompat.pendingIntentImmutableFlags()
        )

        val remoteInput = androidx.core.app.RemoteInput.Builder(
            com.example.sms.SmsNotificationActionReceiver.KEY_TEXT_REPLY
        )
            .setLabel(replyHint)
            .build()

        val replyIntent = Intent(context, com.example.sms.SmsNotificationActionReceiver::class.java).apply {
            action = com.example.sms.SmsNotificationActionReceiver.ACTION_REPLY_SMS
            putExtra(com.example.sms.SmsNotificationActionReceiver.EXTRA_THREAD_ID, threadId)
            putExtra(com.example.sms.SmsNotificationActionReceiver.EXTRA_ADDRESS, address)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPi = PendingIntent.getBroadcast(
            context,
            (threadId.toInt() * 31) + 2,
            replyIntent,
            replyFlags
        )
        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            replyLabel,
            replyPi
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .addAction(android.R.drawable.ic_menu_view, markReadLabel, markReadPi)
            .addAction(replyAction)

        if (!settings.showNotificationPreviewText) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        }
        if (settings.smsRingtoneUri == AndroidCompat.RINGTONE_SILENT_VALUE) {
            builder.setSilent(true)
        } else if (settings.smsRingtoneUri.isNotBlank()) {
            runCatching { Uri.parse(settings.smsRingtoneUri) }.getOrNull()?.let { uri ->
                builder.setSound(uri)
            }
        } else {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
        }
        if (!settings.notificationVibrate) {
            builder.setVibrate(longArrayOf(0L))
        } else {
            builder.setDefaults(Notification.DEFAULT_LIGHTS or Notification.DEFAULT_VIBRATE)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(threadId.toInt(), builder.build())
    }

    fun cancelSmsNotification(threadId: Long) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(threadId.toInt())
    }

    suspend fun markThreadRead(threadId: Long) = withContext(Dispatchers.IO) {
        smsDao.markThreadRead(threadId)
        smsThreadDao?.markThreadRead(threadId)
        if (AndroidCompat.isDefaultSmsApp(context)) {
            runCatching {
                val values = ContentValues().apply { put(Telephony.Sms.READ, 1) }
                context.contentResolver.update(
                    Telephony.Sms.CONTENT_URI,
                    values,
                    "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0",
                    arrayOf(threadId.toString())
                )
            }
        }
        replyWatchManager?.onThreadMarkedRead(threadId)
        cancelSmsNotification(threadId)
    }

    suspend fun markAllMessagesRead() = withContext(Dispatchers.IO) {
        smsDao.markAllMessagesRead()
        smsThreadDao?.markAllThreadsRead()
        if (AndroidCompat.isDefaultSmsApp(context)) {
            runCatching {
                val values = ContentValues().apply { put(Telephony.Sms.READ, 1) }
                context.contentResolver.update(
                    Telephony.Sms.CONTENT_URI,
                    values,
                    "${Telephony.Sms.READ} = 0",
                    null
                )
            }
        }
        replyWatchManager?.onAllThreadsMarkedRead()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancelAll()
    }

    suspend fun deleteMessage(message: SmsMessage) = withContext(Dispatchers.IO) {
        smsDao.deleteMessageById(message.id)
        syncThreadSummary(message.threadId)
        if (AndroidCompat.isDefaultSmsApp(context) && message.systemSmsId != null) {
            runCatching {
                context.contentResolver.delete(
                    Telephony.Sms.CONTENT_URI,
                    "${Telephony.Sms._ID} = ?",
                    arrayOf(message.systemSmsId.toString())
                )
            }
        }
    }

    suspend fun deleteThread(threadId: Long) = withContext(Dispatchers.IO) {
        smsDao.unpinThread(threadId)
        smsDao.deleteThread(threadId)
        smsThreadDao?.deleteThread(threadId)
        cancelSmsNotification(threadId)
        if (AndroidCompat.isDefaultSmsApp(context)) {
            runCatching {
                context.contentResolver.delete(
                    Telephony.Sms.CONTENT_URI,
                    "${Telephony.Sms.THREAD_ID} = ?",
                    arrayOf(threadId.toString())
                )
            }
        }
    }

    suspend fun setMessagePinned(messageId: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        smsDao.setMessagePinned(
            id = messageId,
            pinned = pinned,
            pinnedAt = if (pinned) System.currentTimeMillis() else 0L
        )
    }

    suspend fun setThreadPinned(threadId: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (pinned) {
            smsDao.pinThread(PinnedThreadEntity(threadId = threadId, pinnedAt = now))
            smsThreadDao?.updateThreadPin(threadId, true, now, now)
        } else {
            smsDao.unpinThread(threadId)
            smsThreadDao?.updateThreadPin(threadId, false, 0L, now)
        }
    }

    private suspend fun syncThreadSummary(threadId: Long) {
        val threadDao = smsThreadDao ?: return
        val msgs = smsDao.getThreadMessagesOnce(threadId)
        if (msgs.isEmpty()) {
            threadDao.deleteThread(threadId)
            return
        }
        val latest = msgs.maxWithOrNull(compareBy<SmsMessage> { it.timestamp }.thenBy { it.id }) ?: return
        val existing = threadDao.getThreadById(threadId)
        val isPinned = (existing?.isPinned == true) || smsDao.isThreadPinned(threadId) > 0
        val pinnedAt = existing?.pinnedAt ?: 0L
        val unread = msgs.count { !it.isRead && !it.isOutgoing }
        val contactName = msgs.lastOrNull { !it.contactName.isNullOrBlank() }?.contactName ?: latest.contactName

        threadDao.upsertThread(
            SmsThreadEntity(
                threadId = threadId,
                address = latest.address,
                normalizedAddress = latest.normalizedAddress,
                contactName = contactName,
                snippet = latest.body,
                lastMessageTimestamp = latest.timestamp,
                isLastOutgoing = latest.isOutgoing,
                lastDeliveryStatus = latest.deliveryStatus,
                unreadCount = unread,
                messageCount = msgs.size,
                isPinned = isPinned,
                pinnedAt = pinnedAt,
                updatedAt = System.currentTimeMillis()
            )
        )
    }
}
