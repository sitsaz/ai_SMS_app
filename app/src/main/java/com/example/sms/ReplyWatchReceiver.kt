package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AiSmsApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReplyWatchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val app = context.applicationContext as? AiSmsApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ReplyWatchNotifier.ACTION_CHECK_REPLY_WATCH,
                    Intent.ACTION_BOOT_COMPLETED -> {
                        app.container.replyWatchManager.checkPendingWatchesAndRealert()
                    }
                    ReplyWatchNotifier.ACTION_REPLY_WATCH_MARK_READ -> {
                        val threadId = intent.getLongExtra(ReplyWatchNotifier.EXTRA_THREAD_ID, -1L)
                        if (threadId > 0L) {
                            app.container.smsRepository.markThreadRead(threadId)
                        }
                    }
                    ReplyWatchNotifier.ACTION_REPLY_WATCH_STOP -> {
                        val threadId = intent.getLongExtra(ReplyWatchNotifier.EXTRA_THREAD_ID, -1L)
                        val address = intent.getStringExtra(ReplyWatchNotifier.EXTRA_ADDRESS).orEmpty()
                        app.container.replyWatchManager.stopWatch(threadId, address)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
