package com.example.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AiSmsApplication
import com.example.data.local.DeliveryStatus
import com.example.data.local.SmsArchiveDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val localId = intent.getLongExtra(SmsSenderManager.EXTRA_LOCAL_MESSAGE_ID, -1L)
        if (localId <= 0L) return

        val action = intent.action ?: return
        val resultCode = resultCode
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = SmsArchiveDatabase.getInstance(context)
                val dao = db.smsDao()
                val threadDao = db.smsThreadDao()
                val retryManager = (context.applicationContext as? AiSmsApplication)?.container?.smsRetryManager
                val current = dao.getById(localId)
                val updatedStatus: String? = when (action) {
                    SmsSenderManager.ACTION_SMS_SENT -> {
                        val nextStatus = if (resultCode == Activity.RESULT_OK) {
                            DeliveryStatus.SENT
                        } else {
                            DeliveryStatus.FAILED
                        }
                        if (current?.deliveryStatus != DeliveryStatus.DELIVERED.name &&
                            current?.deliveryStatus != DeliveryStatus.READ.name
                        ) {
                            dao.updateDeliveryStatus(localId, nextStatus.name)
                            if (nextStatus == DeliveryStatus.SENT) {
                                retryManager?.onSmsSentOk(localId)
                            } else {
                                retryManager?.onSmsFailed(localId, "Send error code: $resultCode")
                            }
                            nextStatus.name
                        } else {
                            null
                        }
                    }
                    SmsSenderManager.ACTION_SMS_DELIVERED -> {
                        if (resultCode == Activity.RESULT_OK &&
                            current?.deliveryStatus != DeliveryStatus.READ.name
                        ) {
                            dao.updateDeliveryStatus(localId, DeliveryStatus.DELIVERED.name)
                            retryManager?.onSmsDeliveredOk(localId)
                            DeliveryStatus.DELIVERED.name
                        } else if (resultCode != Activity.RESULT_OK &&
                            current?.deliveryStatus != DeliveryStatus.DELIVERED.name &&
                            current?.deliveryStatus != DeliveryStatus.READ.name
                        ) {
                            dao.updateDeliveryStatus(localId, DeliveryStatus.FAILED.name)
                            retryManager?.onSmsFailed(localId, "Not delivered (code: $resultCode)")
                            DeliveryStatus.FAILED.name
                        } else {
                            null
                        }
                    }
                    else -> null
                }
                if (updatedStatus != null && current != null) {
                    val thread = threadDao.getThreadById(current.threadId)
                    if (thread != null && thread.isLastOutgoing && current.timestamp >= thread.lastMessageTimestamp) {
                        threadDao.upsertThread(
                            thread.copy(
                                lastDeliveryStatus = updatedStatus,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
