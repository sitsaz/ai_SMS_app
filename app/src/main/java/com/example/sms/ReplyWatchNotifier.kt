package com.example.sms

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.compat.AndroidCompat
import com.example.core.localization.DateUtils

object ReplyWatchNotifier {
    const val NOTIFICATION_ID_BASE = 70_000
    const val TEST_NOTIFICATION_ID = 79_999

    const val ACTION_CHECK_REPLY_WATCH = "com.example.ACTION_CHECK_REPLY_WATCH"
    const val ACTION_REPLY_WATCH_MARK_READ = "com.example.ACTION_REPLY_WATCH_MARK_READ"
    const val ACTION_REPLY_WATCH_STOP = "com.example.ACTION_REPLY_WATCH_STOP"
    const val EXTRA_THREAD_ID = "extra_reply_watch_thread_id"
    const val EXTRA_ADDRESS = "extra_reply_watch_address"

    fun notificationIdForThread(threadId: Long): Int {
        return NOTIFICATION_ID_BASE + (kotlin.math.abs(threadId.toInt()) % 9_000)
    }

    fun showUrgentReplyAlert(
        context: Context,
        watch: ReplyWatch,
        isPersian: Boolean,
        ringtoneUriString: String,
        vibrate: Boolean,
        channelVersion: Int,
        showPreviewText: Boolean,
        isTest: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AndroidCompat.hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        ) {
            return
        }

        val channelTitle = if (isPersian) "هشدار انتظار پاسخ" else "Waiting for Reply Alerts"
        val channelId = AndroidCompat.ensureWaitingReplyChannel(
            context = context,
            title = channelTitle,
            channelVersion = channelVersion,
            ringtoneUriString = ringtoneUriString,
            vibrate = vibrate
        )

        val displaySender = watch.displayName.ifBlank { watch.address }
        val alertNum = watch.alertCount.coerceAtLeast(1)
        val formattedCount = DateUtils.formatNumber(alertNum, isPersian)

        val title = if (isPersian) {
            if (isTest) {
                "آزمایش هشدار انتظار پاسخ"
            } else if (alertNum > 1) {
                "پاسخ خوانده‌نشده از $displaySender (هشدار $formattedCount)"
            } else {
                "پاسخ دریافت شد از $displaySender"
            }
        } else {
            if (isTest) {
                "Waiting for Reply Alert (Test)"
            } else if (alertNum > 1) {
                "Unread reply from $displaySender (Alert #$alertNum)"
            } else {
                "Reply received from $displaySender"
            }
        }

        val bodyText = when {
            isTest -> if (isPersian) {
                "این یک اعلان آزمایشی بزرگ و مهم برای بررسی صدا، لرزش و نمایش انتظار پاسخ است."
            } else {
                "This is a large urgent test alert to preview sound, vibration, and buttons for Waiting for Reply."
            }
            !showPreviewText -> if (isPersian) {
                "یک پیامک جدید از فرستنده تحت نظر دریافت شده و هنوز خوانده نشده است."
            } else {
                "A new reply arrived from your watched sender and has not been read yet."
            }
            else -> watch.lastReplyBody.ifBlank {
                if (isPersian) "پیام جدید دریافت شد" else "New message received"
            }
        }

        val subText = if (isPersian) {
            if (alertNum > 1) "انتظار پاسخ • یادآوری #$formattedCount" else "انتظار پاسخ"
        } else {
            if (alertNum > 1) "Waiting for Reply • Reminder #$alertNum" else "Waiting for Reply"
        }

        val notifId = if (isTest) TEST_NOTIFICATION_ID else notificationIdForThread(watch.threadId)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!isTest) {
                putExtra(MainActivity.EXTRA_OPEN_DESTINATION, "THREAD")
                putExtra(MainActivity.EXTRA_OPEN_THREAD_ID, watch.threadId)
                putExtra(MainActivity.EXTRA_OPEN_ADDRESS, watch.address)
                putExtra(MainActivity.EXTRA_OPEN_MESSAGE_ID, watch.lastReplyMessageId)
            }
        }
        val openPi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            AndroidCompat.pendingIntentImmutableFlags()
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setSubText(subText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .setSummaryText(subText)
                    .bigText(bodyText)
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(
                if (showPreviewText || isTest) {
                    NotificationCompat.VISIBILITY_PUBLIC
                } else {
                    NotificationCompat.VISIBILITY_PRIVATE
                }
            )
            .setOnlyAlertOnce(false)
            .setAutoCancel(isTest)
            .setContentIntent(openPi)
            .setTimeoutAfter(0L)

        if (!isTest) {
            val markReadIntent = Intent(context, ReplyWatchReceiver::class.java).apply {
                action = ACTION_REPLY_WATCH_MARK_READ
                putExtra(EXTRA_THREAD_ID, watch.threadId)
                putExtra(EXTRA_ADDRESS, watch.address)
            }
            val markReadPi = PendingIntent.getBroadcast(
                context,
                notifId + 1,
                markReadIntent,
                AndroidCompat.pendingIntentImmutableFlags()
            )

            val stopIntent = Intent(context, ReplyWatchReceiver::class.java).apply {
                action = ACTION_REPLY_WATCH_STOP
                putExtra(EXTRA_THREAD_ID, watch.threadId)
                putExtra(EXTRA_ADDRESS, watch.address)
            }
            val stopPi = PendingIntent.getBroadcast(
                context,
                notifId + 2,
                stopIntent,
                AndroidCompat.pendingIntentImmutableFlags()
            )

            builder.addAction(
                R.mipmap.ic_launcher,
                if (isPersian) "خوانده شد" else "Mark Read",
                markReadPi
            )
            builder.addAction(
                R.mipmap.ic_launcher,
                if (isPersian) "توقف انتظار" else "Stop Waiting",
                stopPi
            )
        }

        if (ringtoneUriString == AndroidCompat.RINGTONE_SILENT_VALUE) {
            builder.setSilent(true)
        } else {
            val soundUri = runCatching {
                if (ringtoneUriString.isNotBlank()) Uri.parse(ringtoneUriString) else null
            }.getOrNull()
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (soundUri != null) {
                builder.setSound(soundUri)
            }
        }

        if (vibrate) {
            builder.setVibrate(URGENT_VIBRATION_PATTERN)
            builder.setDefaults(Notification.DEFAULT_LIGHTS)
        } else {
            builder.setVibrate(longArrayOf(0L))
            builder.setDefaults(Notification.DEFAULT_LIGHTS)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notifId, builder.build())
    }

    fun cancelAlertForThread(context: Context, threadId: Long) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(notificationIdForThread(threadId))
    }

    fun cancelAllAlerts(context: Context, watches: List<ReplyWatch>) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        for (watch in watches) {
            manager.cancel(notificationIdForThread(watch.threadId))
        }
    }

    val URGENT_VIBRATION_PATTERN = longArrayOf(0L, 500L, 250L, 500L, 250L, 800L)
}
