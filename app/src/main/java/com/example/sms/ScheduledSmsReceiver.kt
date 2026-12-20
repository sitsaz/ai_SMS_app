package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AiSmsApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScheduledSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val app = context.applicationContext as? AiSmsApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ScheduledSmsScheduler.ACTION_SEND_SCHEDULED_SMS -> {
                        val id = intent.getLongExtra(ScheduledSmsScheduler.EXTRA_SCHEDULED_ID, -1L)
                        if (id > 0L) {
                            app.container.scheduledSmsManager.dispatchById(id)
                        } else {
                            app.container.scheduledSmsManager.dispatchDueOrReschedule()
                        }
                    }
                    Intent.ACTION_BOOT_COMPLETED -> {
                        app.container.scheduledSmsManager.dispatchDueOrReschedule()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
