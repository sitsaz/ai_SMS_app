package com.example.sms

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.compat.AndroidCompat
import com.example.core.localization.resolveIsPersian
import com.example.data.preferences.SettingsRepository
import com.example.data.sms.SmsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ScheduledSmsManager(
    private val context: Context,
    private val smsRepository: SmsRepository,
    private val settingsRepository: SettingsRepository
) {
    private val notifBaseId = 86_000

    suspend fun scheduleSms(
        threadId: Long,
        address: String,
        displayName: String,
        body: String,
        scheduledAtMs: Long
    ): ScheduledSmsItem = withContext(Dispatchers.IO) {
        val cleanAddress = address.trim()
        val cleanBody = body.trim()
        require(cleanAddress.isNotEmpty() && cleanBody.isNotEmpty()) {
            "Address and message body cannot be empty."
        }
        val now = System.currentTimeMillis()
        val settings = settingsRepository.getCurrentSettings()
        val nextId = ((settings.scheduledSmsList.maxOfOrNull { it.id } ?: 0L) + 1L)
            .coerceAtLeast(now % 100_000_000L)
        val item = ScheduledSmsItem(
            id = nextId,
            threadId = threadId,
            address = cleanAddress,
            displayName = displayName.trim().ifBlank { cleanAddress },
            body = cleanBody,
            scheduledAtMs = maxOf(scheduledAtMs, now + 30_000L),
            createdAtMs = now,
            status = ScheduledSmsStatus.PENDING
        )
        settingsRepository.saveScheduledSmsList(
            (settings.scheduledSmsList + item).sortedBy { it.scheduledAtMs }
        )
        ScheduledSmsScheduler.schedule(context, item)
        item
    }

    suspend fun cancelScheduled(id: Long) = withContext(Dispatchers.IO) {
        ScheduledSmsScheduler.cancel(context, id)
        val settings = settingsRepository.getCurrentSettings()
        val updated = settings.scheduledSmsList.map {
            if (it.id == id && it.status == ScheduledSmsStatus.PENDING) {
                it.copy(status = ScheduledSmsStatus.CANCELLED)
            } else {
                it
            }
        }
        settingsRepository.saveScheduledSmsList(updated)
    }

    suspend fun deleteScheduled(id: Long) = withContext(Dispatchers.IO) {
        ScheduledSmsScheduler.cancel(context, id)
        val settings = settingsRepository.getCurrentSettings()
        settingsRepository.saveScheduledSmsList(settings.scheduledSmsList.filterNot { it.id == id })
    }

    suspend fun sendNow(id: Long): Result<Long> = withContext(Dispatchers.IO) {
        ScheduledSmsScheduler.cancel(context, id)
        dispatchById(id)
    }

    suspend fun dispatchById(id: Long): Result<Long> = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getCurrentSettings()
        val item = settings.scheduledSmsList.firstOrNull { it.id == id }
            ?: return@withContext Result.failure(IllegalArgumentException("Scheduled SMS not found"))
        if (item.status != ScheduledSmsStatus.PENDING) {
            return@withContext Result.failure(IllegalStateException("Scheduled SMS is not pending"))
        }

        val sendResult = smsRepository.sendSmsMessage(
            address = item.address,
            body = item.body,
            existingThreadId = item.threadId.takeIf { it > 0L }
        )
        val updatedItem = sendResult.fold(
            onSuccess = { item.copy(status = ScheduledSmsStatus.SENT, errorMessage = "") },
            onFailure = { err ->
                item.copy(
                    status = ScheduledSmsStatus.FAILED,
                    errorMessage = err.localizedMessage ?: err.message ?: "Send failed"
                )
            }
        )
        val refreshedList = settingsRepository.getCurrentSettings().scheduledSmsList
            .map { if (it.id == id) updatedItem else it }
        settingsRepository.saveScheduledSmsList(refreshedList)

        notifyDispatchOutcome(updatedItem, settings.language.resolveIsPersian(), settings.notificationChannelVersion, settings.smsRingtoneUri, settings.notificationVibrate)
        sendResult
    }

    suspend fun dispatchDueOrReschedule() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val pending = settingsRepository.getCurrentSettings().scheduledSmsList
            .filter { it.status == ScheduledSmsStatus.PENDING }
        for (item in pending) {
            if (item.scheduledAtMs <= now + 5_000L) {
                dispatchById(item.id)
            } else {
                ScheduledSmsScheduler.schedule(context, item)
            }
        }
    }

    private fun notifyDispatchOutcome(
        item: ScheduledSmsItem,
        isPersian: Boolean,
        channelVersion: Int,
        ringtoneUri: String,
        vibrate: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AndroidCompat.hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        ) {
            return
        }
        val channelId = AndroidCompat.ensureSmsNotificationChannel(
            context = context,
            title = if (isPersian) "پیامک‌ها" else "SMS Messages",
            channelVersion = channelVersion,
            ringtoneUriString = ringtoneUri,
            vibrate = vibrate
        )
        val isSent = item.status == ScheduledSmsStatus.SENT
        val title = if (isPersian) {
            if (isSent) "پیامک زمان‌بندی‌شده ارسال شد" else "خطا در ارسال پیامک زمان‌بندی‌شده"
        } else {
            if (isSent) "Scheduled SMS sent" else "Scheduled SMS failed"
        }
        val content = "${item.displayName}: ${item.body.take(120)}"
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_DESTINATION, "THREAD")
            putExtra(MainActivity.EXTRA_OPEN_THREAD_ID, item.threadId)
            putExtra(MainActivity.EXTRA_OPEN_ADDRESS, item.address)
        }
        val pi = PendingIntent.getActivity(
            context,
            notifBaseId + (item.id.toInt() % 1000),
            launchIntent,
            AndroidCompat.pendingIntentImmutableFlags()
        )
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notifBaseId + (item.id.toInt() % 1000), notif)
    }
}
