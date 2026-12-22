package com.example.sms

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.example.AiSmsApplication
import com.example.R
import com.example.core.compat.AndroidCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val threadId = intent.getLongExtra(EXTRA_THREAD_ID, -1L)
        if (threadId <= 0L) return

        val app = context.applicationContext as? AiSmsApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_MARK_SMS_READ -> {
                        app.container.smsRepository.markThreadRead(threadId)
                    }
                    ACTION_REPLY_SMS -> {
                        val address = intent.getStringExtra(EXTRA_ADDRESS).orEmpty().trim()
                        val replyText = RemoteInput.getResultsFromIntent(intent)
                            ?.getCharSequence(KEY_TEXT_REPLY)
                            ?.toString()
                            ?.trim()
                            .orEmpty()

                        if (address.isNotEmpty() && replyText.isNotEmpty()) {
                            val result = app.container.smsRepository.sendSmsMessage(
                                address = address,
                                body = replyText,
                                existingThreadId = threadId
                            )
                            val settings = app.container.settingsRepository.getCurrentSettings()
                            val isPersian = settings.language.code.equals("fa", ignoreCase = true)
                            if (result.isSuccess) {
                                app.container.smsRepository.markThreadRead(threadId)
                                val channelId = AndroidCompat.ensureSmsNotificationChannel(
                                    context = context,
                                    title = "SMS Messages",
                                    channelVersion = settings.notificationChannelVersion,
                                    ringtoneUriString = settings.smsRingtoneUri,
                                    vibrate = false
                                )
                                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                                val sentTitle = if (isPersian) "پاسخ ارسال شد" else "Reply sent"
                                val confirmation = NotificationCompat.Builder(context, channelId)
                                    .setSmallIcon(R.mipmap.ic_launcher)
                                    .setContentTitle(sentTitle)
                                    .setContentText(replyText)
                                    .setSilent(true)
                                    .setTimeoutAfter(2_500L)
                                    .setAutoCancel(true)
                                    .build()
                                manager?.notify(threadId.toInt(), confirmation)
                            } else {
                                val channelId = AndroidCompat.ensureSmsNotificationChannel(
                                    context = context,
                                    title = "SMS Messages",
                                    channelVersion = settings.notificationChannelVersion,
                                    ringtoneUriString = settings.smsRingtoneUri,
                                    vibrate = false
                                )
                                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                                val failTitle = if (isPersian) "ارسال پاسخ ناموفق بود" else "Failed to send reply"
                                val failure = NotificationCompat.Builder(context, channelId)
                                    .setSmallIcon(R.mipmap.ic_launcher)
                                    .setContentTitle(failTitle)
                                    .setContentText(result.exceptionOrNull()?.localizedMessage ?: address)
                                    .setAutoCancel(true)
                                    .build()
                                manager?.notify(threadId.toInt(), failure)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_SMS_READ = "com.example.ACTION_MARK_SMS_READ"
        const val ACTION_REPLY_SMS = "com.example.ACTION_REPLY_SMS"
        const val EXTRA_THREAD_ID = "extra_thread_id"
        const val EXTRA_ADDRESS = "extra_address"
        const val KEY_TEXT_REPLY = "key_sms_notification_text_reply"
    }
}
