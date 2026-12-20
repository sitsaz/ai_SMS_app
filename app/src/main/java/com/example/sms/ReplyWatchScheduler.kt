package com.example.sms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.core.compat.AndroidCompat

object ReplyWatchScheduler {
    private const val ALARM_REQUEST_CODE = 71_001

    fun scheduleNextCheck(context: Context, intervalMinutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val safeIntervalMs = intervalMinutes.coerceIn(1, 1440) * 60_000L
        val triggerAtMs = System.currentTimeMillis() + safeIntervalMs
        val pi = buildCheckPendingIntent(context)

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
        }
    }

    fun cancelScheduledCheck(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildCheckPendingIntent(context))
    }

    private fun buildCheckPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReplyWatchReceiver::class.java).apply {
            action = ReplyWatchNotifier.ACTION_CHECK_REPLY_WATCH
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            AndroidCompat.pendingIntentImmutableFlags()
        )
    }
}
