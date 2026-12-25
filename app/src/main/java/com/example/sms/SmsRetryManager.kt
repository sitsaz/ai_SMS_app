package com.example.sms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.AiSmsApplication
import com.example.core.compat.AndroidCompat
import com.example.data.local.BulkAttemptLogCodec
import com.example.data.local.BulkCampaignStatus
import com.example.data.local.BulkItemStatus
import com.example.data.local.BulkReportDao
import com.example.data.local.DeliveryStatus
import com.example.data.local.SmsDao
import com.example.data.local.SmsRetryQueueEntity
import com.example.data.local.SmsRetryStatus
import com.example.data.preferences.SettingsRepository
import com.example.data.sms.SmsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object SmsRetryScheduler {
    const val ACTION_PROCESS_SMS_RETRIES = "com.example.ACTION_PROCESS_SMS_RETRIES"
    private const val REQUEST_CODE = 91_400

    fun scheduleAt(context: Context, triggerAtMs: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildPendingIntent(context)
        val safeTrigger = maxOf(triggerAtMs, System.currentTimeMillis() + 3_000L)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
            }
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { am.cancel(buildPendingIntent(context)) }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SmsRetryReceiver::class.java).apply {
            action = ACTION_PROCESS_SMS_RETRIES
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            AndroidCompat.pendingIntentImmutableFlags()
        )
    }
}

class SmsRetryManager(
    private val context: Context,
    private val smsDao: SmsDao,
    private val bulkReportDao: BulkReportDao,
    private val settingsRepository: SettingsRepository,
    private val smsRepositoryProvider: () -> SmsRepository
) {
    private val tag = "SmsRetryManager"

    /**
     * Called when an outgoing SMS fails to send immediately or fails delivery confirmation.
     * Evaluates either the linked bulk campaign retry policy or the global SMS retry settings.
     */
    suspend fun onSmsFailed(
        smsLocalId: Long,
        errorReason: String
    ) = withContext(Dispatchers.IO) {
        if (smsLocalId <= 0L) return@withContext
        val now = System.currentTimeMillis()
        val message = smsDao.getById(smsLocalId) ?: return@withContext
        val bulkItem = bulkReportDao.getCampaignItemBySmsLocalId(smsLocalId)
        val existingQueue = bulkReportDao.getRetryBySmsLocalId(smsLocalId)

        if (bulkItem != null) {
            val campaign = bulkReportDao.getCampaignById(bulkItem.campaignId)
            val canRetry = campaign?.retryEnabled == true &&
                bulkItem.maxRetries > 0 &&
                bulkItem.attemptCount <= bulkItem.maxRetries

            if (canRetry) {
                val intervalSec = bulkItem.retryIntervalSeconds.coerceIn(5, 86_400)
                val nextAt = now + intervalSec * 1000L
                val updatedLog = BulkAttemptLogCodec.append(
                    rawJson = bulkItem.attemptsLogJson,
                    attempt = bulkItem.attemptCount,
                    status = BulkItemStatus.RETRYING.name,
                    error = errorReason,
                    atMs = now
                )
                bulkReportDao.updateCampaignItem(
                    bulkItem.copy(
                        status = BulkItemStatus.RETRYING.name,
                        nextRetryAtMs = nextAt,
                        lastError = errorReason,
                        attemptsLogJson = updatedLog,
                        updatedAtMs = now
                    )
                )
                bulkReportDao.updateCampaignStatus(bulkItem.campaignId, BulkCampaignStatus.RETRYING.name, 0L)
                bulkReportDao.upsertRetryEntry(
                    SmsRetryQueueEntity(
                        id = existingQueue?.id ?: 0L,
                        smsLocalId = smsLocalId,
                        threadId = message.threadId,
                        address = message.address,
                        body = message.body,
                        attemptCount = bulkItem.attemptCount,
                        maxRetries = bulkItem.maxRetries,
                        retryIntervalSeconds = intervalSec,
                        nextRetryAtMs = nextAt,
                        status = SmsRetryStatus.PENDING.name,
                        lastError = errorReason,
                        bulkCampaignId = bulkItem.campaignId,
                        bulkItemId = bulkItem.id,
                        createdAtMs = existingQueue?.createdAtMs ?: now,
                        updatedAtMs = now
                    )
                )
                scheduleNextAlarm()
            } else {
                val updatedLog = BulkAttemptLogCodec.append(
                    rawJson = bulkItem.attemptsLogJson,
                    attempt = bulkItem.attemptCount,
                    status = BulkItemStatus.FAILED.name,
                    error = errorReason,
                    atMs = now
                )
                bulkReportDao.updateCampaignItem(
                    bulkItem.copy(
                        status = BulkItemStatus.FAILED.name,
                        nextRetryAtMs = 0L,
                        lastError = errorReason,
                        attemptsLogJson = updatedLog,
                        updatedAtMs = now
                    )
                )
                bulkReportDao.updateRetryStatusBySmsId(smsLocalId, SmsRetryStatus.EXHAUSTED.name, errorReason, now)
                refreshCampaignCompletionState(bulkItem.campaignId)
            }
            return@withContext
        }

        // Regular (non-bulk) outgoing SMS
        val settings = settingsRepository.getCurrentSettings()
        if (!settings.smsAutoRetryEnabled || settings.smsMaxRetries <= 0) {
            return@withContext
        }
        val attemptCount = existingQueue?.attemptCount ?: 1
        val maxRetries = existingQueue?.maxRetries ?: settings.smsMaxRetries.coerceIn(0, 10)
        val intervalSec = (existingQueue?.retryIntervalSeconds ?: settings.smsRetryIntervalSeconds).coerceIn(5, 86_400)
        if (attemptCount <= maxRetries) {
            val nextAt = now + intervalSec * 1000L
            bulkReportDao.upsertRetryEntry(
                SmsRetryQueueEntity(
                    id = existingQueue?.id ?: 0L,
                    smsLocalId = smsLocalId,
                    threadId = message.threadId,
                    address = message.address,
                    body = message.body,
                    attemptCount = attemptCount,
                    maxRetries = maxRetries,
                    retryIntervalSeconds = intervalSec,
                    nextRetryAtMs = nextAt,
                    status = SmsRetryStatus.PENDING.name,
                    lastError = errorReason,
                    createdAtMs = existingQueue?.createdAtMs ?: now,
                    updatedAtMs = now
                )
            )
            scheduleNextAlarm()
        } else {
            bulkReportDao.updateRetryStatusBySmsId(smsLocalId, SmsRetryStatus.EXHAUSTED.name, errorReason, now)
        }
    }

    suspend fun onSmsSentOk(smsLocalId: Long) = withContext(Dispatchers.IO) {
        if (smsLocalId <= 0L) return@withContext
        val now = System.currentTimeMillis()
        val bulkItem = bulkReportDao.getCampaignItemBySmsLocalId(smsLocalId)
        if (bulkItem != null && bulkItem.status != BulkItemStatus.DELIVERED.name) {
            val updatedLog = BulkAttemptLogCodec.append(
                rawJson = bulkItem.attemptsLogJson,
                attempt = bulkItem.attemptCount,
                status = BulkItemStatus.SENT.name,
                atMs = now
            )
            bulkReportDao.updateCampaignItem(
                bulkItem.copy(
                    status = BulkItemStatus.SENT.name,
                    nextRetryAtMs = 0L,
                    lastError = "",
                    attemptsLogJson = updatedLog,
                    updatedAtMs = now
                )
            )
            refreshCampaignCompletionState(bulkItem.campaignId)
        }
        bulkReportDao.updateRetryStatusBySmsId(smsLocalId, SmsRetryStatus.SENT.name, "", now)
    }

    suspend fun onSmsDeliveredOk(smsLocalId: Long) = withContext(Dispatchers.IO) {
        if (smsLocalId <= 0L) return@withContext
        val now = System.currentTimeMillis()
        val bulkItem = bulkReportDao.getCampaignItemBySmsLocalId(smsLocalId)
        if (bulkItem != null) {
            val updatedLog = BulkAttemptLogCodec.append(
                rawJson = bulkItem.attemptsLogJson,
                attempt = bulkItem.attemptCount,
                status = BulkItemStatus.DELIVERED.name,
                atMs = now
            )
            bulkReportDao.updateCampaignItem(
                bulkItem.copy(
                    status = BulkItemStatus.DELIVERED.name,
                    nextRetryAtMs = 0L,
                    lastError = "",
                    attemptsLogJson = updatedLog,
                    updatedAtMs = now
                )
            )
            refreshCampaignCompletionState(bulkItem.campaignId)
        }
        bulkReportDao.updateRetryStatusBySmsId(smsLocalId, SmsRetryStatus.DELIVERED.name, "", now)
    }

    suspend fun processDueRetries(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val due = bulkReportDao.getDueRetries(now)
        if (due.isEmpty()) {
            scheduleNextAlarm()
            return@withContext 0
        }
        var processed = 0
        val repo = smsRepositoryProvider()
        for (entry in due) {
            processed++
            val nextAttempt = entry.attemptCount + 1
            // Mark old queue entry as cancelled/superseded so new smsLocalId owns tracking
            bulkReportDao.updateRetryStatusBySmsId(
                smsLocalId = entry.smsLocalId,
                status = SmsRetryStatus.CANCELLED.name,
                error = "Retried as attempt #$nextAttempt",
                updatedAtMs = now
            )

            val bulkItem = entry.bulkItemId?.let { bulkReportDao.getCampaignItemById(it) }
            if (bulkItem != null) {
                bulkReportDao.updateCampaignItem(
                    bulkItem.copy(
                        status = BulkItemStatus.SENDING.name,
                        attemptCount = nextAttempt,
                        nextRetryAtMs = 0L,
                        updatedAtMs = now
                    )
                )
            }

            val dispatchResult = repo.sendSmsMessageWithId(
                address = entry.address,
                body = entry.body,
                existingThreadId = entry.threadId.takeIf { it > 0L },
                isRetryAttempt = true
            )
            val attemptTime = System.currentTimeMillis()
            dispatchResult.fold(
                onSuccess = { dispatched ->
                    // Carry forward retry budget onto the newly dispatched smsLocalId
                    bulkReportDao.upsertRetryEntry(
                        SmsRetryQueueEntity(
                            smsLocalId = dispatched.localMessageId,
                            threadId = dispatched.threadId,
                            address = entry.address,
                            body = entry.body,
                            attemptCount = nextAttempt,
                            maxRetries = entry.maxRetries,
                            retryIntervalSeconds = entry.retryIntervalSeconds,
                            nextRetryAtMs = 0L,
                            status = SmsRetryStatus.SENT.name,
                            lastError = "",
                            bulkCampaignId = entry.bulkCampaignId,
                            bulkItemId = entry.bulkItemId,
                            createdAtMs = entry.createdAtMs,
                            updatedAtMs = attemptTime
                        )
                    )
                    if (bulkItem != null) {
                        val updatedLog = BulkAttemptLogCodec.append(
                            rawJson = bulkItem.attemptsLogJson,
                            attempt = nextAttempt,
                            status = BulkItemStatus.SENT.name,
                            atMs = attemptTime
                        )
                        bulkReportDao.updateCampaignItem(
                            bulkItem.copy(
                                lastSmsLocalId = dispatched.localMessageId,
                                status = BulkItemStatus.SENT.name,
                                attemptCount = nextAttempt,
                                nextRetryAtMs = 0L,
                                lastError = "",
                                attemptsLogJson = updatedLog,
                                updatedAtMs = attemptTime
                            )
                        )
                        refreshCampaignCompletionState(bulkItem.campaignId)
                    }
                },
                onFailure = { err ->
                    val errMsg = err.localizedMessage ?: err.message ?: "Retry send failed"
                    val canRetryAgain = nextAttempt <= entry.maxRetries
                    if (canRetryAgain) {
                        val nextAt = attemptTime + entry.retryIntervalSeconds.coerceIn(5, 86_400) * 1000L
                        bulkReportDao.upsertRetryEntry(
                            entry.copy(
                                attemptCount = nextAttempt,
                                nextRetryAtMs = nextAt,
                                status = SmsRetryStatus.PENDING.name,
                                lastError = errMsg,
                                updatedAtMs = attemptTime
                            )
                        )
                        if (bulkItem != null) {
                            val updatedLog = BulkAttemptLogCodec.append(
                                rawJson = bulkItem.attemptsLogJson,
                                attempt = nextAttempt,
                                status = BulkItemStatus.RETRYING.name,
                                error = errMsg,
                                atMs = attemptTime
                            )
                            bulkReportDao.updateCampaignItem(
                                bulkItem.copy(
                                    status = BulkItemStatus.RETRYING.name,
                                    attemptCount = nextAttempt,
                                    nextRetryAtMs = nextAt,
                                    lastError = errMsg,
                                    attemptsLogJson = updatedLog,
                                    updatedAtMs = attemptTime
                                )
                            )
                        }
                    } else {
                        bulkReportDao.updateRetryStatusBySmsId(
                            smsLocalId = entry.smsLocalId,
                            status = SmsRetryStatus.EXHAUSTED.name,
                            error = errMsg,
                            updatedAtMs = attemptTime
                        )
                        if (bulkItem != null) {
                            val updatedLog = BulkAttemptLogCodec.append(
                                rawJson = bulkItem.attemptsLogJson,
                                attempt = nextAttempt,
                                status = BulkItemStatus.FAILED.name,
                                error = errMsg,
                                atMs = attemptTime
                            )
                            bulkReportDao.updateCampaignItem(
                                bulkItem.copy(
                                    status = BulkItemStatus.FAILED.name,
                                    attemptCount = nextAttempt,
                                    nextRetryAtMs = 0L,
                                    lastError = errMsg,
                                    attemptsLogJson = updatedLog,
                                    updatedAtMs = attemptTime
                                )
                            )
                            refreshCampaignCompletionState(bulkItem.campaignId)
                        }
                    }
                    Log.w(tag, "Retry attempt #$nextAttempt failed for ${entry.address}: $errMsg")
                }
            )
        }
        scheduleNextAlarm()
        processed
    }

    suspend fun refreshCampaignCompletionState(campaignId: Long) = withContext(Dispatchers.IO) {
        val campaign = bulkReportDao.getCampaignById(campaignId) ?: return@withContext
        if (campaign.status == BulkCampaignStatus.RUNNING.name) return@withContext
        val retryingCount = bulkReportDao.countRetryingItems(campaignId)
        val nextStatus = if (retryingCount > 0) {
            BulkCampaignStatus.RETRYING.name
        } else {
            BulkCampaignStatus.COMPLETED.name
        }
        val finishedAt = if (nextStatus == BulkCampaignStatus.COMPLETED.name && campaign.finishedAtMs == 0L) {
            System.currentTimeMillis()
        } else {
            campaign.finishedAtMs
        }
        if (campaign.status != nextStatus || campaign.finishedAtMs != finishedAt) {
            bulkReportDao.updateCampaignStatus(campaignId, nextStatus, finishedAt)
        }
    }

    suspend fun scheduleNextAlarm() = withContext(Dispatchers.IO) {
        val next = bulkReportDao.getNextPendingRetry()
        if (next != null) {
            SmsRetryScheduler.scheduleAt(context, next.nextRetryAtMs)
        } else {
            SmsRetryScheduler.cancel(context)
        }
    }
}

class SmsRetryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != SmsRetryScheduler.ACTION_PROCESS_SMS_RETRIES &&
            action != Intent.ACTION_BOOT_COMPLETED
        ) {
            return
        }
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? AiSmsApplication ?: return@launch
                app.container.smsRetryManager.processDueRetries()
            } finally {
                pending.finish()
            }
        }
    }
}
