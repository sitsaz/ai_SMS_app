package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.localization.CalendarMode
import com.example.core.localization.DateFormatter
import com.example.core.localization.DateUtils
import com.example.data.ai.AiSearchClient
import com.example.data.archive.ChatArchiveRepository
import com.example.data.archive.ConversationExportFormat
import com.example.data.archive.ConversationExportFormatter
import com.example.data.archive.ThreadWithAiArchive
import com.example.data.local.AiChatContextSource
import com.example.data.local.AiChatMessageEntity
import com.example.data.local.AiContextMode
import com.example.data.local.AiTopicEntity
import com.example.data.local.AiTopicWithMessages
import com.example.data.local.DeliveryStatus
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SmsArchiveDatabase
import com.example.data.local.SmsMessage
import com.example.data.local.SmsThreadEntity
import com.example.data.search.ArchiveItemSource
import com.example.data.search.SearchResultItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import android.content.Intent
import com.example.core.links.DeepLinkTarget
import com.example.core.links.LinkExtractor
import com.example.core.links.NotificationDeepLinkParser
import com.example.data.ai.AiXmlResponseParser
import com.example.data.drive.BackupManager
import com.example.data.drive.GoogleDriveBackupManager
import com.example.data.drive.LocalJsonBackupManager
import com.example.data.local.NotificationItem
import com.example.data.preferences.SettingsRepository
import com.example.notifications.NotificationCategory
import com.example.notifications.NotificationCategoryClassifier
import com.example.sms.OtpExtractor
import com.example.ui.components.TextHighlighter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeatureVerificationTest {

    private lateinit var db: SmsArchiveDatabase
    private lateinit var repository: ChatArchiveRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SmsArchiveDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        repository = ChatArchiveRepository(
            smsDao = db.smsDao(),
            smsThreadDao = db.smsThreadDao(),
            aiTopicDao = db.aiTopicDao()
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun extractOpenAiStyleText_handlesStandardWrappedSseResponsesAnthropicAndErrorPayloads() {
        val openAiStandard = """
            {
              "id": "chatcmpl-123",
              "choices": [
                {
                  "index": 0,
                  "message": { "role": "assistant", "content": "Standard reply OK" }
                }
              ]
            }
        """.trimIndent()
        assertEquals("Standard reply OK", AiSearchClient.extractOpenAiStyleText(openAiStandard))

        val nestedDataEnvelope = """
            {
              "status": true,
              "data": {
                "choices": [
                  {
                    "message": {
                      "content": [
                        { "type": "text", "text": "Nested gateway " },
                        { "type": "text", "text": "choices OK" }
                      ]
                    }
                  }
                ]
              }
            }
        """.trimIndent()
        assertEquals("Nested gateway choices OK", AiSearchClient.extractOpenAiStyleText(nestedDataEnvelope))

        val responsesApi = """
            {
              "id": "resp_1",
              "output_text": "Responses API reply"
            }
        """.trimIndent()
        assertEquals("Responses API reply", AiSearchClient.extractOpenAiStyleText(responsesApi))

        val anthropicPayload = """
            {
              "id": "msg_1",
              "type": "message",
              "role": "assistant",
              "content": [
                { "type": "text", "text": "Anthropic " },
                { "type": "text", "text": "format OK" }
              ]
            }
        """.trimIndent()
        assertEquals("Anthropic format OK", AiSearchClient.extractOpenAiStyleText(anthropicPayload))

        val ssePayload = """
            data: {"choices":[{"delta":{"content":"Hello "}}]}
            data: {"choices":[{"delta":{"content":"SSE world"}}]}
            data: [DONE]
        """.trimIndent()
        assertEquals("Hello SSE world", AiSearchClient.extractOpenAiStyleText(ssePayload))

        val http200ErrorPayload = """
            {
              "error": {
                "message": "Invalid quota for model",
                "type": "insufficient_quota"
              }
            }
        """.trimIndent()
        val thrown = assertThrows(IllegalStateException::class.java) {
            AiSearchClient.extractOpenAiStyleText(http200ErrorPayload)
        }
        assertTrue(thrown.message?.contains("Invalid quota for model") == true)
    }

    @Test
    fun dateFormatter_formatsJalaliGregorianAndDualTimestamps() {
        val sampleTs = DateUtils.toEpochMillis(2026, 11, 25, isPersian = false, endOfDay = false)
        val jalali = DateFormatter.formatJalali(sampleTs, usePersianDigits = false)
        val gregorian = DateFormatter.formatGregorian(sampleTs)
        val dualFa = DateFormatter.formatDualTimestamp(sampleTs, primaryMode = CalendarMode.JALALI, usePersianDigits = true)
        val dualShortEn = DateFormatter.formatDualShortDate(sampleTs, primaryMode = CalendarMode.GREGORIAN, usePersianDigits = false)

        assertTrue("Expected Jalali year 1405, got $jalali", jalali.startsWith("1405/09/04"))
        assertTrue("Expected Gregorian 2026/11/25, got $gregorian", gregorian.startsWith("2026/11/25"))
        assertTrue("Expected Persian digits in dual timestamp, got $dualFa", dualFa.contains("۱۴۰۵/۰۹/۰۴"))
        assertTrue("Expected Gregorian date in dual timestamp, got $dualFa", dualFa.contains("2026/11/25"))
        assertTrue("Expected short dual format, got $dualShortEn", dualShortEn.contains("2026-11-25") && dualShortEn.contains("1405/09/04"))
    }

    @Test
    fun conversationExportFormatter_producesReadableTextAndValidJsonForChatsThreadsAndSearches() {
        val sampleTs = DateUtils.toEpochMillis(2026, 11, 25, isPersian = false, endOfDay = false)

        val topicWithMessages = AiTopicWithMessages(
            topic = AiTopicEntity(
                id = 7L,
                title = "Bank OTP Analysis",
                createdAt = sampleTs,
                updatedAt = sampleTs + 5_000L,
                contextMode = AiContextMode.SMART_AUTO.name,
                contextSource = AiChatContextSource.SELECTED_SMS_THREAD.name,
                selectedThreadId = 42L
            ),
            messages = listOf(
                AiChatMessageEntity(
                    id = 1L,
                    topicId = 7L,
                    role = "USER",
                    text = "Find latest transfer OTP",
                    xmlSummaryLabel = "XML 2 SMS",
                    xmlContent = "<ai_query_request><user_query>Find latest transfer OTP</user_query></ai_query_request>",
                    timestamp = sampleTs + 1_000L
                ),
                AiChatMessageEntity(
                    id = 2L,
                    topicId = 7L,
                    role = "ASSISTANT",
                    text = "Latest code is **4821**.",
                    matchedRefsCsv = "sms:101",
                    timestamp = sampleTs + 2_000L
                )
            )
        )

        val aiText = ConversationExportFormatter.formatAiChatTopic(
            topicWithMessages = topicWithMessages,
            format = ConversationExportFormat.TEXT,
            isPersian = false
        )
        assertTrue(aiText.contains("Bank OTP Analysis"))
        assertTrue(aiText.contains("Find latest transfer OTP"))
        assertTrue(aiText.contains("<ai_query_request>"))
        assertTrue(aiText.contains("1405/09/04"))
        assertTrue(aiText.contains("2026/11/25"))

        val aiJson = JSONObject(
            ConversationExportFormatter.formatAiChatTopic(
                topicWithMessages = topicWithMessages,
                format = ConversationExportFormat.JSON,
                isPersian = true
            )
        )
        assertEquals("ai_chat_thread", aiJson.getString("exportType"))
        assertEquals("Bank OTP Analysis", aiJson.getJSONObject("topic").getString("title"))
        assertEquals(2, aiJson.getJSONArray("messages").length())
        assertTrue(aiJson.getJSONObject("topic").getString("createdAtJalali").startsWith("1405/09/04"))
        assertTrue(aiJson.getJSONObject("topic").getString("createdAtGregorian").startsWith("2026/11/25"))

        val smsArchive = ThreadWithAiArchive(
            thread = SmsThreadEntity(
                threadId = 42L,
                address = "+989120001122",
                normalizedAddress = "9120001122",
                contactName = "Bank Mellat",
                snippet = "Transfer code 4821",
                lastMessageTimestamp = sampleTs,
                messageCount = 1,
                unreadCount = 0
            ),
            messages = listOf(
                SmsMessage(
                    id = 101L,
                    threadId = 42L,
                    sender = "Bank Mellat",
                    address = "+989120001122",
                    normalizedAddress = "9120001122",
                    contactName = "Bank Mellat",
                    body = "Transfer code 4821",
                    timestamp = sampleTs,
                    isOutgoing = false
                )
            ),
            incomingMessages = emptyList(),
            aiSessions = listOf(topicWithMessages),
            xmlChatLogs = emptyList()
        )
        val threadJson = JSONObject(
            ConversationExportFormatter.formatSmsThreadArchive(
                archive = smsArchive,
                format = ConversationExportFormat.JSON,
                isPersian = false
            )
        )
        assertEquals("sms_thread_archive", threadJson.getString("exportType"))
        assertEquals(1, threadJson.getJSONArray("smsMessages").length())
        assertEquals(1, threadJson.getJSONArray("linkedAiSessions").length())

        val searchEntry = SearchHistoryEntity(
            id = 3L,
            query = "4821",
            resultCount = 1,
            timestamp = sampleTs
        )
        val searchResult = SearchResultItem(
            refId = "sms:101",
            source = ArchiveItemSource.SMS,
            itemId = 101L,
            threadId = 42L,
            senderDisplayName = "Bank Mellat",
            senderSecondary = "+989120001122",
            body = "Transfer code 4821",
            timestamp = sampleTs,
            isOutgoing = false,
            deliveryStatus = DeliveryStatus.DELIVERED
        )
        val searchText = ConversationExportFormatter.formatSearchArchiveEntry(
            entry = searchEntry,
            results = listOf(searchResult),
            format = ConversationExportFormat.TEXT,
            isPersian = false
        )
        assertTrue(searchText.contains("SEARCH ARCHIVE: 4821"))
        assertTrue(searchText.contains("Transfer code 4821"))

        val searchJson = JSONObject(
            ConversationExportFormatter.formatSearchArchiveEntry(
                entry = searchEntry,
                results = listOf(searchResult),
                format = ConversationExportFormat.JSON,
                isPersian = false
            )
        )
        assertEquals("search_archive_entry", searchJson.getString("exportType"))
        assertEquals(1, searchJson.getJSONArray("results").length())
    }

    @Test
    fun markAllMessagesAndThreadsRead_clearsAllUnreadCounts() = runTest {
        repository.persistSmsAndUpdateThread(
            SmsMessage(
                systemSmsId = 5001L,
                threadId = 10L,
                sender = "SenderA",
                address = "+10001",
                normalizedAddress = "10001",
                body = "Unread message 1",
                timestamp = 1_700_000_001_000L,
                isOutgoing = false,
                isRead = false
            )
        )
        repository.persistSmsAndUpdateThread(
            SmsMessage(
                systemSmsId = 5002L,
                threadId = 20L,
                sender = "SenderB",
                address = "+10002",
                normalizedAddress = "10002",
                body = "Unread message 2",
                timestamp = 1_700_000_002_000L,
                isOutgoing = false,
                isRead = false
            )
        )

        val beforeRows = db.smsDao().observeConversations().first()
        assertEquals(2, beforeRows.sumOf { it.unreadCount })

        db.smsDao().markAllMessagesRead()
        db.smsThreadDao().markAllThreadsRead()

        val afterRows = db.smsDao().observeConversations().first()
        assertEquals(0, afterRows.sumOf { it.unreadCount })

        val afterThreads = db.smsThreadDao().observeThreads().first()
        assertEquals(0, afterThreads.sumOf { it.unreadCount })
        assertEquals(2, afterThreads.size)
    }

    @Test
    fun otpExtractor_detectsPersianAndEnglishCodesAndIgnoresYears() {
        assertEquals("482915", OtpExtractor.extractCode("کد تایید شما: ۴۸۲۹۱۵ می‌باشد. تاریخ 1405"))
        assertEquals("7391", OtpExtractor.extractCode("Your verification code is 7391. Valid in 2026."))
        assertEquals("604218", OtpExtractor.extractCode("رمز پویا: 604218"))
        assertNull(OtpExtractor.extractCode("سلام، فردا ساعت 1400 جلسه داریم."))
    }

    @Test
    fun notificationCategoryClassifier_classifiesCommonAppsAndKeywords() {
        assertEquals(
            NotificationCategory.FINANCE,
            NotificationCategoryClassifier.classify("com.bank.app", "Bank Mellat", "Deposit", "واریز مبلغ ۵۰۰۰۰۰ تومان")
        )
        assertEquals(
            NotificationCategory.MESSAGING,
            NotificationCategoryClassifier.classify("org.telegram.messenger", "Telegram", "Ali", "Hey!")
        )
        assertEquals(
            NotificationCategory.SHOPPING,
            NotificationCategoryClassifier.classify("com.digikala.app", "Digikala", "Order", "سفارش شما ارسال شد")
        )
        assertEquals(
            NotificationCategory.SOCIAL,
            NotificationCategoryClassifier.classify("com.instagram.android", "Instagram", "New like", "liked your photo")
        )
        assertEquals(
            NotificationCategory.SYSTEM,
            NotificationCategoryClassifier.classify("android", "Android System", "Battery", "Charging slowly")
        )
    }

    @Test
    fun aiXmlResponseParser_stripsLeakedXmlAndRecoversMalformedMatchesAndFollowups() {
        val malformed = """
            خلاصه یافته‌ها در پیامک‌ها:
            <match ref="sms:42">
            <snippet>پرداخت قبض برق انجام شد</snippet>
            <reason>مطابق جستجوی قبض</reason>
            </match>
            <followups>
            <question>آیا رسید دیگری هست؟</question>
            </followups>
        """.trimIndent()

        val parsed = AiXmlResponseParser.parse(malformed)
        assertFalse("Answer must not leak raw <snippet>", parsed.answer.contains("<snippet>"))
        assertFalse("Answer must not leak raw <reason>", parsed.answer.contains("<reason>"))
        assertFalse("Answer must not leak raw <followups>", parsed.answer.contains("<followups>"))
        assertFalse("Answer must not leak raw <question>", parsed.answer.contains("<question>"))
        assertEquals(1, parsed.matches.size)
        assertEquals("sms:42", parsed.matches.first().refId)
        assertEquals("پرداخت قبض برق انجام شد", parsed.matches.first().snippet)
        assertEquals("مطابق جستجوی قبض", parsed.matches.first().relevanceReason)
        assertEquals(listOf("آیا رسید دیگری هست؟"), parsed.suggestedFollowUps)
    }

    @Test
    fun linkExtractor_extractsUrlsAndPhoneNumbers() {
        val text = "Visit www.example.com or tg://resolve?domain=test or call ۰۹۱۲۳۴۵۶۷۸۹ / +1-555-234-5678"
        val urls = LinkExtractor.extractUrlsFromTexts(text)
        val phones = LinkExtractor.extractPhoneNumbers(text)

        assertTrue(urls.any { it.contains("example.com") })
        assertTrue(urls.any { it.startsWith("tg://") })
        assertTrue(phones.any { it.contains("09123456789") })
        assertTrue(phones.any { it.contains("555") && it.contains("5678") })
    }

    @Test
    fun notificationDeepLinkParser_parsesThreadTopicAndTabTargets() {
        val threadIntent = Intent().apply {
            putExtra(NotificationDeepLinkParser.EXTRA_OPEN_THREAD_ID, 99L)
            putExtra(NotificationDeepLinkParser.EXTRA_OPEN_ADDRESS, "+989120001122")
            putExtra(NotificationDeepLinkParser.EXTRA_OPEN_MESSAGE_ID, 777L)
        }
        val threadTarget = NotificationDeepLinkParser.parse(threadIntent)
        assertEquals(DeepLinkTarget.Thread(99L, "+989120001122", 777L), threadTarget)

        val topicIntent = Intent().apply {
            putExtra(NotificationDeepLinkParser.EXTRA_OPEN_DESTINATION, "AI_TOPIC")
            putExtra(NotificationDeepLinkParser.EXTRA_OPEN_TOPIC_ID, 15L)
        }
        assertEquals(DeepLinkTarget.AiTopic(15L), NotificationDeepLinkParser.parse(topicIntent))

        val notifIntent = Intent().apply {
            putExtra(NotificationDeepLinkParser.EXTRA_OPEN_DESTINATION, "NOTIFICATIONS")
        }
        assertEquals(DeepLinkTarget.Notifications, NotificationDeepLinkParser.parse(notifIntent))
    }

    @Test
    fun textHighlighter_matchesPersianNormalizedAndCaseInsensitiveTerms() {
        val ranges = TextHighlighter.findMatchRanges("كارت ملي يادآوري OTP 1234", "کارت ملی یادآوری otp")
        assertTrue("Expected match ranges to be non-empty", ranges.isNotEmpty())
        assertEquals(0, ranges.first().first)
    }

    @Test
    fun settingsQuickReplies_andNotificationPackageDeletion_workProperly() = runTest {
        val defaultsEn = SettingsRepository.defaultQuickReplies(isPersian = false)
        val defaultsFa = SettingsRepository.defaultQuickReplies(isPersian = true)
        assertTrue(defaultsEn.isNotEmpty())
        assertTrue(defaultsFa.isNotEmpty())
        assertEquals(listOf("OK", "Thanks"), SettingsRepository.decodeQuickReplies("""["OK","Thanks"]"""))

        db.notificationDao().insert(
            NotificationItem(
                notificationKey = "notif_sms_1",
                packageName = "com.google.android.apps.messaging",
                appName = "Messages",
                senderOrTitle = "SMS",
                body = "Excluded SMS",
                timestamp = 1000L
            )
        )
        db.notificationDao().insert(
            NotificationItem(
                notificationKey = "notif_tg_1",
                packageName = "org.telegram.messenger",
                appName = "Telegram",
                senderOrTitle = "Ali",
                body = "Keep me",
                timestamp = 2000L
            )
        )
        db.notificationDao().deleteByPackageNames(listOf("com.google.android.apps.messaging"))
        val remaining = db.notificationDao().observeAll().first()
        assertEquals(1, remaining.size)
        assertEquals("org.telegram.messenger", remaining.first().packageName)
    }

    @Test
    fun localJsonBackupManager_createsListsRestoresAndDeletesUnencryptedJson() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val settingsRepo = SettingsRepository(ctx)
        val driveBackup = GoogleDriveBackupManager(
            smsDao = db.smsDao(),
            notificationDao = db.notificationDao()
        )
        val backupManager = BackupManager(ctx, driveBackup, settingsRepo)
        val localMgr = LocalJsonBackupManager(ctx, backupManager)

        // Seed 1 SMS
        repository.persistSmsAndUpdateThread(
            SmsMessage(
                systemSmsId = 8881L,
                threadId = 33L,
                sender = "Tester",
                address = "+989121112233",
                normalizedAddress = "9121112233",
                body = "Local JSON Backup Check",
                timestamp = 1_700_000_010_000L,
                isOutgoing = false
            )
        )

        val created = localMgr.createUnencryptedBackup(includeSms = true, includeNotifications = false).getOrThrow()
        assertTrue(localMgr.listBackups().any { it.fileName == created.fileName })

        // Remove the SMS so restoreFromBackup actually re-inserts it instead of skipping as duplicate
        db.smsDao().deleteThread(33L)
        assertTrue(db.smsDao().observeConversations().first().isEmpty())

        val restoreSummary = localMgr.restoreFromBackup(
            fileName = created.fileName,
            restoreSms = true,
            restoreNotifications = false
        ).getOrThrow()
        assertEquals(1, restoreSummary.restoredSmsCount)
        assertTrue(localMgr.deleteBackup(created.fileName))
    }

    @Test
    fun replyWatchCodec_roundTripsAndEvaluatesTriggerAndRepeatIntervals() {
        val watch = com.example.sms.ReplyWatch(
            threadId = 77L,
            address = "+989123456789",
            normalizedAddress = "9123456789",
            displayName = "Sara",
            enabledAtMs = 1_000_000L
        )

        val encoded = com.example.sms.ReplyWatchCodec.encode(listOf(watch))
        val decoded = com.example.sms.ReplyWatchCodec.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals(watch, decoded.first())

        // Matches by normalized phone number even with local 09 format
        assertTrue(watch.matchesSender(999L, "09123456789"))
        assertTrue(watch.matchesSender(77L, "+111111111"))

        // Trigger rules
        assertFalse(
            com.example.sms.ReplyWatchCodec.shouldTriggerInitialReply(
                watch = watch,
                messageId = 1L,
                messageTimestampMs = 900_000L, // before enabledAt
                isOutgoing = false,
                isRead = false
            )
        )
        assertFalse(
            com.example.sms.ReplyWatchCodec.shouldTriggerInitialReply(
                watch = watch,
                messageId = 2L,
                messageTimestampMs = 1_005_000L,
                isOutgoing = true,
                isRead = false
            )
        )
        assertFalse(
            com.example.sms.ReplyWatchCodec.shouldTriggerInitialReply(
                watch = watch,
                messageId = 3L,
                messageTimestampMs = 1_005_000L,
                isOutgoing = false,
                isRead = true
            )
        )
        assertTrue(
            com.example.sms.ReplyWatchCodec.shouldTriggerInitialReply(
                watch = watch,
                messageId = 4L,
                messageTimestampMs = 1_005_000L,
                isOutgoing = false,
                isRead = false
            )
        )

        val alerted = watch.copy(
            replyReceivedAtMs = 1_005_000L,
            lastReplyMessageId = 4L,
            lastReplyBody = "I am here!",
            lastAlertedAtMs = 1_005_000L,
            alertCount = 1
        )
        // Not due after 2 minutes when interval is 5 minutes
        assertFalse(
            com.example.sms.ReplyWatchCodec.isRepeatAlertDue(
                watch = alerted,
                intervalMinutes = 5,
                nowMs = 1_005_000L + 2 * 60_000L
            )
        )
        // Due after 5 minutes
        assertTrue(
            com.example.sms.ReplyWatchCodec.isRepeatAlertDue(
                watch = alerted,
                intervalMinutes = 5,
                nowMs = 1_005_000L + 5 * 60_000L
            )
        )
    }

    @Test
    fun replyWatchManager_detectsIncomingReplyRealertsAndClearsOnRead() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val settingsRepo = SettingsRepository(ctx)
        settingsRepo.setReplyWatchIntervalMinutes(5)
        val manager = com.example.sms.ReplyWatchManager(ctx, db.smsDao(), settingsRepo)

        val enabled = manager.toggleWatch(threadId = 55L, address = "+989125551234", displayName = "Reza")
        assertTrue(enabled)
        assertEquals(1, settingsRepo.getCurrentSettings().replyWatches.size)

        val now = System.currentTimeMillis()
        val msg = SmsMessage(
            id = 5501L,
            systemSmsId = 5501L,
            threadId = 55L,
            sender = "Reza",
            address = "09125551234",
            normalizedAddress = "9125551234",
            body = "Please call me ASAP",
            timestamp = now + 2_000L,
            isOutgoing = false,
            isRead = false
        )
        db.smsDao().insertMessage(msg)
        manager.onIncomingSms(msg)

        val afterReply = settingsRepo.getCurrentSettings().replyWatches.first()
        assertTrue(afterReply.hasReceivedReply)
        assertEquals(1, afterReply.alertCount)
        assertEquals("Please call me ASAP", afterReply.lastReplyBody)

        // Simulate 6 minutes having elapsed since last alert
        settingsRepo.saveReplyWatches(
            listOf(afterReply.copy(lastAlertedAtMs = now - 6 * 60_000L))
        )
        manager.checkPendingWatchesAndRealert()
        val afterRepeat = settingsRepo.getCurrentSettings().replyWatches.first()
        assertEquals(2, afterRepeat.alertCount)

        // Marking thread read clears the watch automatically
        db.smsDao().markThreadRead(55L)
        manager.onThreadMarkedRead(55L)
        assertTrue(settingsRepo.getCurrentSettings().replyWatches.isEmpty())
    }
}
