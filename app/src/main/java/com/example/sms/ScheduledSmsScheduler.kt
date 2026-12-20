package com.example.sms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.core.compat.AndroidCompat

object ScheduledSmsScheduler {
    const val ACTION_SEND_SCHEDULED_SMS = "com.example.ACTION_SEND_SCHEDULED_SMS"
    const val EXTRA_SCHEDULED_ID = "extra_scheduled_sms_id"
    private const val REQUEST_CODE_BASE = 82_000

    fun schedule(context: Context, item: ScheduledSmsItem) {
        if (item.status != ScheduledSmsStatus.PENDING) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = maxOf(item.scheduledAtMs, System.currentTimeMillis() + 1_000L)
        val pi = buildPendingIntent(context, item.id)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancel(context: Context, scheduledId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, scheduledId))
    }

    private fun buildPendingIntent(context: Context, scheduledId: Long): PendingIntent {
        val intent = Intent(context, ScheduledSmsReceiver::class.java).apply {
            action = ACTION_SEND_SCHEDULED_SMS
            putExtra(EXTRA_SCHEDULED_ID, scheduledId)
        }
        val reqCode = REQUEST_CODE_BASE + (kotlin.math.abs(scheduledId.toInt()) % 10_000)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            AndroidCompat.pendingIntentImmutableFlags()
        )
    }
}
