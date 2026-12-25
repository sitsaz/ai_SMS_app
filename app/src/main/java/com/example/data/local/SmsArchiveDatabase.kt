package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SmsMessage::class,
        SmsMessageFts::class,
        PinnedThreadEntity::class,
        NotificationItem::class,
        NotificationItemFts::class,
        AiTopicEntity::class,
        AiChatMessageEntity::class,
        SearchHistoryEntity::class,
        SmsThreadEntity::class,
        SmsCategoryEntity::class,
        SmsCategoryAssignmentEntity::class,
        SmsRetryQueueEntity::class,
        BulkCampaignEntity::class,
        BulkCampaignItemEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class SmsArchiveDatabase : RoomDatabase() {
    abstract fun smsDao(): SmsDao
    abstract fun smsThreadDao(): SmsThreadDao
    abstract fun notificationDao(): NotificationDao
    abstract fun aiTopicDao(): AiTopicDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun smsCategoryDao(): SmsCategoryDao
    abstract fun bulkReportDao(): BulkReportDao

    companion object {
        @Volatile
        private var INSTANCE: SmsArchiveDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ai_topics ADD COLUMN contextMode TEXT NOT NULL DEFAULT 'COMPACT_TEXT'")
                db.execSQL("ALTER TABLE ai_chat_messages ADD COLUMN structuredJson TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sms_messages ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sms_messages ADD COLUMN pinnedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_messages_isPinned ON sms_messages(isPinned)")
                db.execSQL("ALTER TABLE notification_items ADD COLUMN extractedUrls TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pinned_threads (
                        threadId INTEGER NOT NULL PRIMARY KEY,
                        pinnedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ai_topics ADD COLUMN contextSource TEXT NOT NULL DEFAULT 'COMBINED_ARCHIVE'")
                db.execSQL("ALTER TABLE ai_topics ADD COLUMN selectedThreadId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE ai_topics ADD COLUMN selectedAppPackage TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE ai_topics ADD COLUMN originScreen TEXT NOT NULL DEFAULT 'TOPICS'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS search_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        query TEXT NOT NULL,
                        origin TEXT NOT NULL DEFAULT 'UNIFIED',
                        sourceFilter TEXT NOT NULL DEFAULT 'ALL',
                        directionFilter TEXT NOT NULL DEFAULT 'ALL',
                        sortOrder TEXT NOT NULL DEFAULT 'NEWEST_FIRST',
                        dateStartMs INTEGER NOT NULL DEFAULT 0,
                        dateEndMs INTEGER NOT NULL DEFAULT 0,
                        resultCount INTEGER NOT NULL DEFAULT 0,
                        matchedRefsCsv TEXT NOT NULL DEFAULT '',
                        resultsSnapshotJson TEXT NOT NULL DEFAULT '',
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_search_history_timestamp ON search_history(timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_search_history_query ON search_history(query)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sms_threads (
                        threadId INTEGER NOT NULL PRIMARY KEY,
                        address TEXT NOT NULL,
                        normalizedAddress TEXT NOT NULL,
                        contactName TEXT DEFAULT NULL,
                        snippet TEXT NOT NULL DEFAULT '',
                        lastMessageTimestamp INTEGER NOT NULL DEFAULT 0,
                        isLastOutgoing INTEGER NOT NULL DEFAULT 0,
                        lastDeliveryStatus TEXT NOT NULL DEFAULT 'NONE',
                        unreadCount INTEGER NOT NULL DEFAULT 0,
                        messageCount INTEGER NOT NULL DEFAULT 0,
                        isPinned INTEGER NOT NULL DEFAULT 0,
                        pinnedAt INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_threads_normalizedAddress ON sms_threads(normalizedAddress)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_threads_lastMessageTimestamp ON sms_threads(lastMessageTimestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_threads_isPinned ON sms_threads(isPinned)")
                db.execSQL(
                    """
                    INSERT OR REPLACE INTO sms_threads (
                        threadId, address, normalizedAddress, contactName, snippet,
                        lastMessageTimestamp, isLastOutgoing, lastDeliveryStatus,
                        unreadCount, messageCount, isPinned, pinnedAt, updatedAt
                    )
                    SELECT s.threadId, s.address, s.normalizedAddress, s.contactName, s.body,
                           s.timestamp, s.isOutgoing, s.deliveryStatus,
                           (SELECT COUNT(*) FROM sms_messages u WHERE u.threadId = s.threadId AND u.isRead = 0 AND u.isOutgoing = 0),
                           (SELECT COUNT(*) FROM sms_messages c WHERE c.threadId = s.threadId),
                           CASE WHEN pt.threadId IS NOT NULL THEN 1 ELSE 0 END,
                           COALESCE(pt.pinnedAt, 0),
                           s.timestamp
                    FROM sms_messages s
                    INNER JOIN (
                        SELECT threadId, MAX(timestamp) AS maxTs
                        FROM sms_messages
                        GROUP BY threadId
                    ) latest ON s.threadId = latest.threadId AND s.timestamp = latest.maxTs
                    LEFT JOIN pinned_threads pt ON s.threadId = pt.threadId
                    GROUP BY s.threadId
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sms_categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        isAiCreated INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_sms_categories_name ON sms_categories(name)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sms_category_assignments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        smsId INTEGER NOT NULL,
                        categoryId INTEGER NOT NULL,
                        isAiAssigned INTEGER NOT NULL DEFAULT 0,
                        reason TEXT NOT NULL DEFAULT '',
                        assignedAt INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(categoryId) REFERENCES sms_categories(id) ON DELETE CASCADE,
                        FOREIGN KEY(smsId) REFERENCES sms_messages(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_sms_category_assignments_smsId ON sms_category_assignments(smsId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_category_assignments_categoryId ON sms_category_assignments(categoryId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_category_assignments_assignedAt ON sms_category_assignments(assignedAt)")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sms_retry_queue (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        smsLocalId INTEGER NOT NULL,
                        threadId INTEGER NOT NULL,
                        address TEXT NOT NULL,
                        body TEXT NOT NULL,
                        attemptCount INTEGER NOT NULL DEFAULT 1,
                        maxRetries INTEGER NOT NULL DEFAULT 2,
                        retryIntervalSeconds INTEGER NOT NULL DEFAULT 60,
                        nextRetryAtMs INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'PENDING',
                        lastError TEXT NOT NULL DEFAULT '',
                        bulkCampaignId INTEGER DEFAULT NULL,
                        bulkItemId INTEGER DEFAULT NULL,
                        createdAtMs INTEGER NOT NULL DEFAULT 0,
                        updatedAtMs INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_sms_retry_queue_smsLocalId ON sms_retry_queue(smsLocalId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_retry_queue_status_nextRetryAtMs ON sms_retry_queue(status, nextRetryAtMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_retry_queue_bulkItemId ON sms_retry_queue(bulkItemId)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bulk_campaigns (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        sourceType TEXT NOT NULL,
                        sourceLabel TEXT NOT NULL DEFAULT '',
                        templateText TEXT NOT NULL DEFAULT '',
                        delayMs INTEGER NOT NULL DEFAULT 800,
                        retryEnabled INTEGER NOT NULL DEFAULT 0,
                        retryIntervalSeconds INTEGER NOT NULL DEFAULT 60,
                        maxRetries INTEGER NOT NULL DEFAULT 2,
                        totalCount INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'RUNNING',
                        startedAtMs INTEGER NOT NULL DEFAULT 0,
                        finishedAtMs INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_bulk_campaigns_startedAtMs ON bulk_campaigns(startedAtMs)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bulk_campaign_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        campaignId INTEGER NOT NULL,
                        rowIndex INTEGER NOT NULL,
                        phoneNumber TEXT NOT NULL,
                        messageBody TEXT NOT NULL,
                        lastSmsLocalId INTEGER DEFAULT NULL,
                        status TEXT NOT NULL DEFAULT 'PENDING',
                        attemptCount INTEGER NOT NULL DEFAULT 0,
                        maxRetries INTEGER NOT NULL DEFAULT 0,
                        retryIntervalSeconds INTEGER NOT NULL DEFAULT 60,
                        nextRetryAtMs INTEGER NOT NULL DEFAULT 0,
                        lastError TEXT NOT NULL DEFAULT '',
                        attemptsLogJson TEXT NOT NULL DEFAULT '[]',
                        createdAtMs INTEGER NOT NULL DEFAULT 0,
                        updatedAtMs INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(campaignId) REFERENCES bulk_campaigns(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_bulk_campaign_items_campaignId ON bulk_campaign_items(campaignId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_bulk_campaign_items_lastSmsLocalId ON bulk_campaign_items(lastSmsLocalId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_bulk_campaign_items_status ON bulk_campaign_items(status)")
            }
        }

        fun getInstance(context: Context): SmsArchiveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmsArchiveDatabase::class.java,
                    "ai_sms_manager.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
