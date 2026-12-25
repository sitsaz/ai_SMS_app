package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BulkReportDao {
    // --- Retry Queue ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRetryEntry(entry: SmsRetryQueueEntity): Long

    @Query("SELECT * FROM sms_retry_queue WHERE smsLocalId = :smsLocalId LIMIT 1")
    suspend fun getRetryBySmsLocalId(smsLocalId: Long): SmsRetryQueueEntity?

    @Query("SELECT * FROM sms_retry_queue WHERE status = 'PENDING' AND nextRetryAtMs <= :nowMs ORDER BY nextRetryAtMs ASC LIMIT 50")
    suspend fun getDueRetries(nowMs: Long): List<SmsRetryQueueEntity>

    @Query("SELECT * FROM sms_retry_queue WHERE status = 'PENDING' ORDER BY nextRetryAtMs ASC LIMIT 1")
    suspend fun getNextPendingRetry(): SmsRetryQueueEntity?

    @Query("SELECT COUNT(*) FROM sms_retry_queue WHERE status = 'PENDING'")
    fun observePendingRetryCount(): Flow<Int>

    @Query("DELETE FROM sms_retry_queue WHERE smsLocalId = :smsLocalId")
    suspend fun deleteRetryBySmsLocalId(smsLocalId: Long)

    @Query("UPDATE sms_retry_queue SET status = :status, lastError = :error, updatedAtMs = :updatedAtMs WHERE smsLocalId = :smsLocalId")
    suspend fun updateRetryStatusBySmsId(smsLocalId: Long, status: String, error: String, updatedAtMs: Long)

    @Query("UPDATE sms_retry_queue SET status = 'CANCELLED', updatedAtMs = :updatedAtMs WHERE status = 'PENDING' AND bulkCampaignId = :campaignId")
    suspend fun cancelPendingRetriesForCampaign(campaignId: Long, updatedAtMs: Long)

    // --- Bulk Campaigns ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampaign(campaign: BulkCampaignEntity): Long

    @Update
    suspend fun updateCampaign(campaign: BulkCampaignEntity)

    @Query("SELECT * FROM bulk_campaigns WHERE id = :campaignId LIMIT 1")
    suspend fun getCampaignById(campaignId: Long): BulkCampaignEntity?

    @Query("UPDATE bulk_campaigns SET status = :status, finishedAtMs = :finishedAtMs WHERE id = :campaignId")
    suspend fun updateCampaignStatus(campaignId: Long, status: String, finishedAtMs: Long)

    @Query("DELETE FROM bulk_campaigns WHERE id = :campaignId")
    suspend fun deleteCampaignById(campaignId: Long)

    @Query(
        """
        SELECT c.id, c.title, c.sourceType, c.sourceLabel, c.templateText, c.delayMs,
               c.retryEnabled, c.retryIntervalSeconds, c.maxRetries, c.totalCount,
               c.status, c.startedAtMs, c.finishedAtMs,
               SUM(CASE WHEN i.status = 'DELIVERED' THEN 1 ELSE 0 END) AS deliveredCount,
               SUM(CASE WHEN i.status = 'SENT' THEN 1 ELSE 0 END) AS sentCount,
               SUM(CASE WHEN i.status = 'RETRYING' THEN 1 ELSE 0 END) AS retryingCount,
               SUM(CASE WHEN i.status = 'FAILED' THEN 1 ELSE 0 END) AS failedCount,
               SUM(CASE WHEN i.status IN ('PENDING', 'SENDING') THEN 1 ELSE 0 END) AS pendingCount,
               SUM(CASE WHEN i.attemptCount > 1 THEN 1 ELSE 0 END) AS retriedItemCount
        FROM bulk_campaigns c
        LEFT JOIN bulk_campaign_items i ON i.campaignId = c.id
        GROUP BY c.id
        ORDER BY c.startedAtMs DESC
        """
    )
    fun observeCampaignSummaries(): Flow<List<BulkCampaignSummary>>

    @Query(
        """
        SELECT c.id, c.title, c.sourceType, c.sourceLabel, c.templateText, c.delayMs,
               c.retryEnabled, c.retryIntervalSeconds, c.maxRetries, c.totalCount,
               c.status, c.startedAtMs, c.finishedAtMs,
               SUM(CASE WHEN i.status = 'DELIVERED' THEN 1 ELSE 0 END) AS deliveredCount,
               SUM(CASE WHEN i.status = 'SENT' THEN 1 ELSE 0 END) AS sentCount,
               SUM(CASE WHEN i.status = 'RETRYING' THEN 1 ELSE 0 END) AS retryingCount,
               SUM(CASE WHEN i.status = 'FAILED' THEN 1 ELSE 0 END) AS failedCount,
               SUM(CASE WHEN i.status IN ('PENDING', 'SENDING') THEN 1 ELSE 0 END) AS pendingCount,
               SUM(CASE WHEN i.attemptCount > 1 THEN 1 ELSE 0 END) AS retriedItemCount
        FROM bulk_campaigns c
        LEFT JOIN bulk_campaign_items i ON i.campaignId = c.id
        GROUP BY c.id
        ORDER BY c.startedAtMs DESC
        """
    )
    suspend fun getCampaignSummariesOnce(): List<BulkCampaignSummary>

    // --- Bulk Campaign Items ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampaignItems(items: List<BulkCampaignItemEntity>): List<Long>

    @Update
    suspend fun updateCampaignItem(item: BulkCampaignItemEntity)

    @Query("SELECT * FROM bulk_campaign_items WHERE id = :itemId LIMIT 1")
    suspend fun getCampaignItemById(itemId: Long): BulkCampaignItemEntity?

    @Query("SELECT * FROM bulk_campaign_items WHERE lastSmsLocalId = :smsLocalId LIMIT 1")
    suspend fun getCampaignItemBySmsLocalId(smsLocalId: Long): BulkCampaignItemEntity?

    @Query("SELECT * FROM bulk_campaign_items WHERE campaignId = :campaignId ORDER BY rowIndex ASC, id ASC")
    fun observeCampaignItems(campaignId: Long): Flow<List<BulkCampaignItemEntity>>

    @Query("SELECT * FROM bulk_campaign_items WHERE campaignId = :campaignId ORDER BY rowIndex ASC, id ASC")
    suspend fun getCampaignItemsOnce(campaignId: Long): List<BulkCampaignItemEntity>

    @Query("SELECT COUNT(*) FROM bulk_campaign_items WHERE campaignId = :campaignId AND status = 'RETRYING'")
    suspend fun countRetryingItems(campaignId: Long): Int
}
