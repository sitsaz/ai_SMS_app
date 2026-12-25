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

    @Test
    fun localModelCatalogAndCodec_roundTripAndTrimContextForSmallModels() {
        assertTrue(com.example.data.ai.local.LocalModelCatalog.models.size >= 3)
        val first = com.example.data.ai.local.LocalModelCatalog.models.first()
        val installed = com.example.data.ai.local.InstalledLocalModel(
            modelId = first.id,
            displayName = first.displayName,
            fileName = first.fileName,
            contentUri = "content://media/external/downloads/42",
            filePath = "/storage/emulated/0/Download/AiSmsModels/${first.fileName}",
            storageLabel = "Downloads/AiSmsModels/${first.fileName}",
            sizeBytes = 340_000_000L,
            contextTokens = first.contextTokens,
            persistsAfterUninstall = true,
            isImported = false
        )
        val encoded = com.example.data.ai.local.InstalledLocalModelCodec.encode(listOf(installed))
        val decoded = com.example.data.ai.local.InstalledLocalModelCodec.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals(installed, decoded.first())
        assertTrue(decoded.first().persistsAfterUninstall)

        val longContext = (1..200).joinToString("\n") { "Message $it: سلام تست شماره $it با متن طولانی برای بررسی محدودیت کانتکس" }
        val trimmed = com.example.data.ai.local.LocalModelPromptBudget.trimContextForLocalModel(longContext, contextTokens = 1024)
        assertTrue("Expected trimmed context <= 1800 chars, got ${trimmed.length}", trimmed.length <= 1800)
        assertTrue("Expected newest message to be preserved", trimmed.contains("Message 200"))
    }

    @Test
    fun aiSearchClient_usesLocalModelWhenCloudUnconfiguredOrLocalOnly() = runTest {
        val capturedPrompts = mutableListOf<String>()
        val fakeRunner = object : com.example.data.ai.local.LocalLlmRunner {
            override suspend fun generate(
                model: com.example.data.ai.local.InstalledLocalModel,
                systemPrompt: String,
                userPrompt: String
            ): Result<String> {
                capturedPrompts.add(userPrompt)
                return Result.success("پاسخ آفلاین از مدل محلی: کد تایید ۱۲۳۴ است.")
            }

            override suspend fun release() {}
        }
        val client = AiSearchClient(localLlmRunner = fakeRunner)
        val localModel = com.example.data.ai.local.InstalledLocalModel(
            modelId = "qwen3_0_6b_int4",
            displayName = "Qwen3 0.6B",
            fileName = "qwen3.litertlm",
            storageLabel = "Downloads/AiSmsModels/qwen3.litertlm",
            contextTokens = 2048,
            persistsAfterUninstall = true
        )
        val settings = com.example.data.preferences.AppSettings(
            aiApiKey = "", // no cloud key -> automatic fallback to local
            localAiMode = com.example.data.ai.local.LocalAiMode.CLOUD_WITH_LOCAL_FALLBACK,
            selectedLocalModelId = localModel.modelId,
            installedLocalModels = listOf(localModel)
        )
        assertTrue(settings.isAiConfigured)

        val result = client.askWithSearchContext(
            settings = settings,
            userQuestion = "کد تایید چیست؟",
            contextPayload = "SMS: کد تایید شما ۱۲۳۴ است",
            contextMode = AiContextMode.COMPACT_TEXT,
            priorHistory = emptyList(),
            isPersian = true
        )
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().answer.contains("۱۲۳۴"))
        assertEquals(1, capturedPrompts.size)
        assertTrue(capturedPrompts.first().contains("کد تایید"))
    }

    @Test
    fun scheduledSmsCodec_roundTripsAndPreservesStatuses() {
        val now = 1_750_000_000_000L
        val items = listOf(
            com.example.sms.ScheduledSmsItem(
                id = 1L,
                threadId = 10L,
                address = "+989120001111",
                displayName = "Ali",
                body = "سلام، یادآوری جلسه",
                scheduledAtMs = now + 3_600_000L,
                createdAtMs = now,
                status = com.example.sms.ScheduledSmsStatus.PENDING
            ),
            com.example.sms.ScheduledSmsItem(
                id = 2L,
                threadId = 20L,
                address = "+989120002222",
                displayName = "Sara",
                body = "Sent reminder",
                scheduledAtMs = now - 10_000L,
                createdAtMs = now - 60_000L,
                status = com.example.sms.ScheduledSmsStatus.SENT
            )
        )
        val encoded = com.example.sms.ScheduledSmsCodec.encode(items)
        val decoded = com.example.sms.ScheduledSmsCodec.decode(encoded)
        assertEquals(items, decoded)
    }

    @Test
    fun telemetryHistoryBuffer_capsSamplesAndComputesSafeCpuPercentages() {
        val buffer = com.example.core.telemetry.TelemetryHistoryBuffer(maxSamples = 5)
        repeat(8) { idx ->
            buffer.add(
                com.example.core.telemetry.TelemetrySample(
                    timestampMs = 1_000L + idx,
                    ramUsedPercent = 40f + idx,
                    ramUsedMb = 2048L + idx * 10L,
                    ramTotalMb = 6144L,
                    appHeapUsedMb = 48f + idx,
                    cpuUsagePercent = 12f + idx,
                    temperatureCelsius = 34f + idx * 0.5f,
                    batteryPercent = 80
                )
            )
        }
        val items = buffer.snapshot()
        assertEquals(5, items.size)
        assertEquals(1_003L, items.first().timestampMs)
        assertEquals(1_007L, items.last().timestampMs)

        // CPU delta math stays within 0..100 and handles zero delta without NaN
        assertEquals(
            0f,
            com.example.core.telemetry.TelemetryHistoryBuffer.computeCpuPercent(100L, 50L, 100L, 50L),
            0.01f
        )
        assertEquals(
            75f,
            com.example.core.telemetry.TelemetryHistoryBuffer.computeCpuPercent(100L, 50L, 200L, 75L),
            0.01f
        )
        assertEquals(
            50f,
            com.example.core.telemetry.TelemetryHistoryBuffer.computeProcessCpuPercent(
                prevCpuMs = 100L,
                prevWallMs = 1000L,
                curCpuMs = 1100L,
                curWallMs = 1500L,
                cpuCores = 4
            ),
            0.01f
        )
        assertFalse(
            com.example.core.telemetry.TelemetryHistoryBuffer.thermalStatusLabel(2, isPersian = true).isBlank()
        )
    }

    @Test
    fun aiSearchClient_cancelLocalGenerationDelegatesToRunner() {
        var cancelCalls = 0
        val fakeRunner = object : com.example.data.ai.local.LocalLlmRunner {
            override suspend fun generate(
                model: com.example.data.ai.local.InstalledLocalModel,
                systemPrompt: String,
                userPrompt: String
            ): Result<String> = Result.success("ok")

            override fun cancelActiveGeneration() {
                cancelCalls++
            }

            override suspend fun release() {}
        }
        val client = AiSearchClient(localLlmRunner = fakeRunner)
        client.cancelLocalGeneration()
        assertEquals(1, cancelCalls)
    }

    @Test
    fun creatorAttribution_containsAmirAbdoliKamaliInPersianAndEnglish() {
        val fa = com.example.ui.components.CreatorAttribution.TEXT_FA
        val en = com.example.ui.components.CreatorAttribution.TEXT_EN
        assertTrue(fa.contains("امیر عبدلی کمالی"))
        assertTrue(fa.contains("هوش مصنوعی"))
        assertTrue(en.contains("Amir Abdoli Kamali"))
        assertTrue(en.contains("AI"))
    }

    @Test
    fun localEngineRuntimeState_computesRemainingIdleOffloadMsCorrectly() {
        val lastUsed = 1_000_000L
        // Disabled (0 min) always returns 0
        assertEquals(
            0L,
            com.example.data.ai.local.LocalEngineRuntimeState.computeRemainingOffloadMs(
                lastUsedAtMs = lastUsed,
                idleOffloadMinutes = 0,
                nowMs = lastUsed + 10_000L
            )
        )
        // 5 min idle, 2 min elapsed -> 3 min remaining
        assertEquals(
            180_000L,
            com.example.data.ai.local.LocalEngineRuntimeState.computeRemainingOffloadMs(
                lastUsedAtMs = lastUsed,
                idleOffloadMinutes = 5,
                nowMs = lastUsed + 120_000L
            )
        )
        // 5 min idle, 7 min elapsed -> 0 remaining (due immediately)
        assertEquals(
            0L,
            com.example.data.ai.local.LocalEngineRuntimeState.computeRemainingOffloadMs(
                lastUsedAtMs = lastUsed,
                idleOffloadMinutes = 5,
                nowMs = lastUsed + 420_000L
            )
        )
    }

    @Test
    fun localModelStorageManager_mergesDiscoveredModelsAndPrefersPersistentContentUri() {
        val cacheEntry = com.example.data.ai.local.InstalledLocalModel(
            modelId = "qwen3_0_6b_int4",
            displayName = "Qwen3 0.6B",
            fileName = "Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
            contentUri = "file:///cache/qwen.litertlm",
            filePath = "/cache/qwen.litertlm",
            storageLabel = "Cache/qwen.litertlm",
            sizeBytes = 340_000_000L,
            persistsAfterUninstall = false
        )
        val safEntry = com.example.data.ai.local.InstalledLocalModel(
            modelId = "qwen3_0_6b_int4",
            displayName = "Qwen3 0.6B",
            fileName = "Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
            contentUri = "content://com.android.externalstorage.documents/tree/primary%3ADownload%2FAiSmsModels/document/qwen",
            filePath = "",
            storageLabel = "Download/AiSmsModels/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
            sizeBytes = 340_000_000L,
            persistsAfterUninstall = true
        )
        val extraEntry = com.example.data.ai.local.InstalledLocalModel(
            modelId = "qwen2_5_0_5b_q8",
            displayName = "Qwen2.5 0.5B",
            fileName = "Qwen2.5-0.5B.litertlm",
            contentUri = "content://media/external/downloads/99",
            storageLabel = "Download/AiSmsModels/Qwen2.5-0.5B.litertlm",
            sizeBytes = 500_000_000L,
            persistsAfterUninstall = true
        )
        val merged = com.example.data.ai.local.LocalModelStorageManager.mergeDiscoveredModels(
            existing = listOf(cacheEntry),
            discovered = listOf(safEntry, extraEntry)
        )
        assertEquals(2, merged.size)
        val qwen = merged.first { it.modelId == "qwen3_0_6b_int4" }
        assertTrue(qwen.persistsAfterUninstall)
        assertTrue(qwen.contentUri.startsWith("content://"))
        assertEquals("/cache/qwen.litertlm", qwen.filePath)
        assertTrue(com.example.data.ai.local.LocalModelStorageManager.isSupportedModelFileName("model.LITERTLM"))
        assertTrue(com.example.data.ai.local.LocalModelStorageManager.isSupportedModelFileName("gemma.task"))
        assertFalse(com.example.data.ai.local.LocalModelStorageManager.isSupportedModelFileName("notes.txt"))
    }

    @Test
    fun androidCompat_coreSmsPermissionsAreMinimalAndDefaultAppsIntentIsSafe() {
        val core = com.example.core.compat.AndroidCompat.requiredCoreSmsPermissions().toSet()
        assertEquals(
            setOf(
                android.Manifest.permission.READ_SMS,
                android.Manifest.permission.SEND_SMS,
                android.Manifest.permission.RECEIVE_SMS
            ),
            core
        )
        assertFalse(core.contains(android.Manifest.permission.READ_CONTACTS))
        assertFalse(core.contains("android.permission.POST_NOTIFICATIONS"))

        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val fallbackIntent = com.example.core.compat.AndroidCompat.createDefaultAppsSettingsIntent(ctx)
        assertTrue(
            fallbackIntent.action == android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS ||
                fallbackIntent.action == android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        )
    }

    @Test
    fun sortConversations_supportsUnreadFirstDefaultNewestOldestNameAndPinnedTop() {
        val rows = listOf(
            com.example.data.local.ConversationRow(
                id = 101L,
                threadId = 1L,
                address = "+989120000001",
                normalizedAddress = "9120000001",
                contactName = "Zara",
                body = "Newest read",
                timestamp = 3_000L,
                isOutgoing = false,
                deliveryStatus = "NONE",
                unreadCount = 0,
                isPinned = false
            ),
            com.example.data.local.ConversationRow(
                id = 102L,
                threadId = 2L,
                address = "+989120000002",
                normalizedAddress = "9120000002",
                contactName = "Ali",
                body = "Older unread",
                timestamp = 1_500L,
                isOutgoing = false,
                deliveryStatus = "NONE",
                unreadCount = 2,
                isPinned = false
            ),
            com.example.data.local.ConversationRow(
                id = 103L,
                threadId = 3L,
                address = "+989120000003",
                normalizedAddress = "9120000003",
                contactName = "Mina",
                body = "Middle unread",
                timestamp = 2_000L,
                isOutgoing = false,
                deliveryStatus = "NONE",
                unreadCount = 1,
                isPinned = false
            ),
            com.example.data.local.ConversationRow(
                id = 104L,
                threadId = 4L,
                address = "+989120000004",
                normalizedAddress = "9120000004",
                contactName = "Babak",
                body = "Pinned oldest read",
                timestamp = 500L,
                isOutgoing = false,
                deliveryStatus = "NONE",
                unreadCount = 0,
                isPinned = true
            )
        )

        assertEquals(
            com.example.data.preferences.SmsSortOrder.UNREAD_FIRST,
            com.example.data.preferences.AppSettings().smsSortOrder
        )
        assertFalse(com.example.data.preferences.AppSettings().autoCopyOtp)

        assertEquals(
            listOf(4L, 3L, 2L, 1L),
            com.example.ui.viewmodel.MainViewModel.sortConversations(
                rows,
                com.example.data.preferences.SmsSortOrder.UNREAD_FIRST
            ).map { it.threadId }
        )
        assertEquals(
            listOf(4L, 1L, 3L, 2L),
            com.example.ui.viewmodel.MainViewModel.sortConversations(
                rows,
                com.example.data.preferences.SmsSortOrder.NEWEST_FIRST
            ).map { it.threadId }
        )
        assertEquals(
            listOf(4L, 2L, 3L, 1L),
            com.example.ui.viewmodel.MainViewModel.sortConversations(
                rows,
                com.example.data.preferences.SmsSortOrder.OLDEST_FIRST
            ).map { it.threadId }
        )
        assertEquals(
            listOf(4L, 2L, 3L, 1L),
            com.example.ui.viewmodel.MainViewModel.sortConversations(
                rows,
                com.example.data.preferences.SmsSortOrder.NAME_ASC
            ).map { it.threadId }
        )
    }

    @Test
    fun linkExtractor_findUrlMatchesHandlesBareDomainsAndSkipsEmailsAndNonUrls() {
        val sample = "Check https://example.com/a, www.test.ir/b, digikala.com/p/123, t.me/channel. " +
            "Ignore user@example.com, price 3.14, code 12345678, and model.litertlm."
        val matches = LinkExtractor.findUrlMatches(sample)
        val urls = matches.map { it.normalizedUrl }

        assertTrue(urls.contains("https://example.com/a"))
        assertTrue(urls.contains("https://www.test.ir/b"))
        assertTrue(urls.contains("https://digikala.com/p/123"))
        assertTrue(urls.contains("https://t.me/channel"))
        assertFalse(urls.any { it.contains("user@") || it == "https://example.com" })
        assertFalse(urls.any { it.contains("3.14") })
        assertFalse(urls.any { it.contains("12345678") })
        assertFalse(urls.any { it.contains("litertlm") })
    }

    @Test
    fun webHostUtils_validatesPortPinUrlsQueryParamsAndHttpParsing() {
        assertTrue(com.example.core.webhost.WebHostUtils.isValidPort(4040))
        assertTrue(com.example.core.webhost.WebHostUtils.isValidPort(1024))
        assertTrue(com.example.core.webhost.WebHostUtils.isValidPort(65535))
        assertFalse(com.example.core.webhost.WebHostUtils.isValidPort(80))
        assertFalse(com.example.core.webhost.WebHostUtils.isValidPort(70000))

        assertTrue(com.example.core.webhost.WebHostUtils.isValidPin("123456"))
        assertFalse(com.example.core.webhost.WebHostUtils.isValidPin("12"))
        val pin = com.example.core.webhost.WebHostUtils.generateSecurePin(6)
        assertEquals(6, pin.length)
        assertTrue(pin.all { it.isDigit() })

        assertTrue(com.example.core.webhost.WebHostUtils.constantTimeEquals("987654", "987654"))
        assertFalse(com.example.core.webhost.WebHostUtils.constantTimeEquals("987654", "987655"))

        val lanUrls = com.example.core.webhost.WebHostUtils.buildAccessUrls(
            port = 4040,
            allowLan = true,
            lanIps = listOf("192.168.1.42")
        )
        assertEquals(listOf("http://192.168.1.42:4040", "http://127.0.0.1:4040"), lanUrls)

        val localOnly = com.example.core.webhost.WebHostUtils.buildAccessUrls(
            port = 4040,
            allowLan = false,
            lanIps = listOf("192.168.1.42")
        )
        assertEquals(listOf("http://127.0.0.1:4040"), localOnly)

        val params = com.example.core.webhost.WebHostUtils.parseQueryParams("q=%D8%B3%D9%84%D8%A7%D9%85&sort=UNREAD_FIRST")
        assertEquals("سلام", params["q"])
        assertEquals("UNREAD_FIRST", params["sort"])

        val jsonBody = """{"pin":"123456","text":"سلام"}"""
        val bodyBytes = jsonBody.toByteArray(Charsets.UTF_8)
        val rawHttp = (
            "POST /api/sms/send?draft=1 HTTP/1.1\r\n" +
                "Host: 192.168.1.42:4040\r\n" +
                "Authorization: Bearer abc123\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: ${bodyBytes.size}\r\n\r\n" +
                jsonBody
            ).toByteArray(Charsets.UTF_8)
        val req = com.example.core.webhost.WebHostUtils.parseHttpRequest(
            input = java.io.ByteArrayInputStream(rawHttp),
            clientIp = "192.168.1.10"
        )!!
        assertEquals("POST", req.method)
        assertEquals("/api/sms/send", req.path)
        assertEquals("1", req.queryParams["draft"])
        assertEquals("abc123", req.bearerToken())
        assertEquals(jsonBody, req.body)

        val oversized = (
            "POST /api/sms/send HTTP/1.1\r\n" +
                "Content-Length: ${com.example.core.webhost.WebHostUtils.MAX_BODY_BYTES + 1}\r\n\r\n"
            ).toByteArray(Charsets.UTF_8)
        assertThrows(IllegalArgumentException::class.java) {
            com.example.core.webhost.WebHostUtils.parseHttpRequest(
                input = java.io.ByteArrayInputStream(oversized),
                clientIp = "192.168.1.10"
            )
        }
    }

    @Test
    fun webHostAuthManager_enforcesPinLockoutSessionTtlPinChangeAndLogout() {
        val mgr = com.example.core.webhost.WebHostAuthManager(
            sessionTtlMs = 60_000L,
            maxFailuresBeforeLockout = 5,
            lockoutDurationMs = 30_000L
        )
        mgr.configurePin("246810")
        val t0 = 1_000_000L

        assertNull(mgr.verifyPinAndCreateSession("000000", "10.0.0.2", t0))
        val token = mgr.verifyPinAndCreateSession("246810", "10.0.0.2", t0 + 100L)
        assertTrue(!token.isNullOrBlank())
        assertTrue(mgr.isValidSession(token, t0 + 1_000L))
        assertFalse(mgr.isValidSession(token, t0 + 61_000L))

        // Logout revokes token
        mgr.revokeSession(token)
        assertFalse(mgr.isValidSession(token, t0 + 1_000L))

        // Changing PIN invalidates existing sessions
        val token2 = mgr.verifyPinAndCreateSession("246810", "10.0.0.3", t0 + 2_000L)
        assertTrue(mgr.isValidSession(token2, t0 + 2_500L))
        mgr.configurePin("135790")
        assertFalse(mgr.isValidSession(token2, t0 + 2_500L))

        // 5 failures lock out client IP for 30s
        repeat(5) { i ->
            assertNull(mgr.verifyPinAndCreateSession("wrong", "10.0.0.9", t0 + i * 100L))
        }
        assertTrue(mgr.isLockedOut("10.0.0.9", t0 + 5_000L))
        assertNull(mgr.verifyPinAndCreateSession("135790", "10.0.0.9", t0 + 5_000L))
        assertFalse(mgr.isLockedOut("10.0.0.9", t0 + 35_000L))
        assertTrue(!mgr.verifyPinAndCreateSession("135790", "10.0.0.9", t0 + 35_000L).isNullOrBlank())
    }

    @Test
    fun bidiUtils_isolatesPhoneNumbersSanitizesDialerAndStripsThinkingBlocks() {
        val isolated = com.example.core.localization.BiDiUtils.isolateLtr("+98 912 345 6789")
        assertTrue(isolated.startsWith("\u2066") && isolated.endsWith("\u2069"))
        assertEquals(isolated, com.example.core.localization.BiDiUtils.isolateLtr(isolated))

        assertTrue(com.example.core.localization.BiDiUtils.looksLikePhoneNumber("+989123456789"))
        assertTrue(com.example.core.localization.BiDiUtils.looksLikePhoneNumber("۰۹۱۲۳۴۵۶۷۸۹"))
        assertFalse(com.example.core.localization.BiDiUtils.looksLikePhoneNumber("Bank Mellat"))

        assertEquals(
            "+989123456789",
            com.example.core.localization.BiDiUtils.sanitizeForDialer("+۹۸ (912) 345-6789")
        )
        assertEquals(
            "09123456789",
            com.example.core.localization.BiDiUtils.sanitizeForDialer("۰۹۱۲-۳۴۵-۶۷۸۹")
        )

        val (cleanReply, truncated1) = com.example.core.localization.BiDiUtils.stripThinkingBlocks(
            "<think>Let me analyze this SMS carefully.</think>\nپاسخ نهایی کامل است."
        )
        assertFalse(truncated1)
        assertEquals("پاسخ نهایی کامل است.", cleanReply)

        val (partial, truncated2) = com.example.core.localization.BiDiUtils.stripThinkingBlocks(
            "<think>در حال بررسی پیامک‌ها هستم"
        )
        assertTrue(truncated2)
        assertTrue(partial.contains("در حال بررسی"))

        val (normal, truncated3) = com.example.core.localization.BiDiUtils.stripThinkingBlocks("سلام خوبی؟")
        assertFalse(truncated3)
        assertEquals("سلام خوبی؟", normal)
    }

    @Test
    fun localModelPromptBudget_reservesHeadroomForPersianOutput() {
        val fa = "سلام این یک پیامک تست طولانی فارسی است برای بررسی تخمین توکن."
        val en = "Hello this is a test SMS message in English for token check."
        val faTokens = com.example.data.ai.local.LocalModelPromptBudget.estimateTokens(fa)
        val enTokens = com.example.data.ai.local.LocalModelPromptBudget.estimateTokens(en)
        assertTrue("Expected Persian text ($faTokens) to estimate higher tokens than English ($enTokens)", faTokens > enTokens)

        val bigPersian = (1..120).joinToString("\n") { "پیام شماره $it: مبلغ واریز شده به حساب بانکی شما تایید گردید." }
        val trimmed = com.example.data.ai.local.LocalModelPromptBudget.trimContextForLocalModel(bigPersian, contextTokens = 2048)
        val usedTokens = com.example.data.ai.local.LocalModelPromptBudget.estimateTokens(trimmed)
        assertTrue("Expected prompt tokens ($usedTokens) <= 980 for 2048 ctx", usedTokens <= 980)
        assertTrue(trimmed.contains("پیام شماره 120"))
    }

    @Test
    fun smsCategorizationParser_handlesJsonFencedNullAndFallback() {
        val valid = com.example.data.ai.SmsCategorizationManager.parseCategoryDecision(
            """{"category": "بانکی", "reason": "پیامک واریز وجه"}"""
        )
        assertEquals("بانکی", valid.categoryName)
        assertEquals("پیامک واریز وجه", valid.reason)

        val fenced = com.example.data.ai.SmsCategorizationManager.parseCategoryDecision(
            "```json\n{\"category\":\"Verification\",\"reason\":\"OTP code\"}\n```"
        )
        assertEquals("Verification", fenced.categoryName)

        val skipped = com.example.data.ai.SmsCategorizationManager.parseCategoryDecision(
            """{"category": null, "reason": "trivial ok reply"}"""
        )
        assertNull(skipped.categoryName)

        val skippedPersian = com.example.data.ai.SmsCategorizationManager.parseCategoryDecision(
            """{"category": "ندارد", "reason": "بدون موضوع خاص"}"""
        )
        assertNull(skippedPersian.categoryName)
    }

    @Test
    fun smsCategoryDao_insertsAssignsFiltersAndDeletesCategories() = runTest {
        val smsId = db.smsDao().insertMessage(
            SmsMessage(
                systemSmsId = 9901L,
                threadId = 88L,
                sender = "Bank",
                address = "+982100001",
                normalizedAddress = "982100001",
                body = "Deposit 1,000,000 IRR",
                timestamp = 1_750_000_000_000L,
                isOutgoing = false
            )
        )
        val catId = db.smsCategoryDao().insertCategory(
            com.example.data.local.SmsCategoryEntity(
                name = "Finance",
                description = "Banking SMS",
                isAiCreated = true,
                createdAt = 1_750_000_000_000L
            )
        )
        db.smsCategoryDao().upsertAssignment(
            com.example.data.local.SmsCategoryAssignmentEntity(
                smsId = smsId,
                categoryId = catId,
                isAiAssigned = true,
                reason = "Bank deposit notification",
                assignedAt = 1_750_000_001_000L
            )
        )

        val cats = db.smsCategoryDao().getCategoriesWithCounts()
        assertEquals(1, cats.size)
        assertEquals(1, cats.first().messageCount)

        val rows = db.smsCategoryDao().getCategorizedMessages(catId, limit = 50)
        assertEquals(1, rows.size)
        assertEquals("Finance", rows.first().categoryName)
        assertEquals(smsId, rows.first().smsId)

        val threadRows = db.smsCategoryDao().observeThreadCategorizedMessages(88L).first()
        assertEquals(1, threadRows.size)

        db.smsCategoryDao().deleteCategoryById(catId)
        assertTrue(db.smsCategoryDao().getCategoriesWithCounts().isEmpty())
    }

    @Test
    fun webHostSafeSettingsAndHtml_neverLeakSecretsAndFixLayoutBugs() {
        val settings = com.example.data.preferences.AppSettings(
            aiApiKey = "sk-super-secret-key-12345",
            driveAccessToken = "ya29.secret-token",
            driveRefreshToken = "1//secret-refresh",
            webHostPin = "654321",
            aiAutoCategorizeEnabled = true
        )
        val json = com.example.core.webhost.LocalWebHostApi.buildSafeSettingsJson(settings)
        val raw = json.toString()
        assertFalse(raw.contains("sk-super-secret-key-12345"))
        assertFalse(raw.contains("ya29.secret-token"))
        assertFalse(raw.contains("1//secret-refresh"))
        assertFalse(raw.contains("654321"))
        assertFalse(json.has("aiApiKey"))
        assertFalse(json.has("webHostPin"))
        assertFalse(json.has("driveAccessToken"))
        assertTrue(json.getBoolean("aiApiKeyConfigured"))
        assertTrue(json.getBoolean("aiAutoCategorizeEnabled"))

        val html = com.example.core.webhost.LocalWebHostHtml.renderAppHtml()
        assertTrue(html.contains("""id="tab-ai" class="split hidden""""))
        assertTrue(html.contains("""id="threadAskAiBtn""""))
        assertTrue(html.contains("""id="tab-categories""""))
        assertTrue(html.contains("""id="tab-bulk""""))
        assertTrue(html.contains("""id="offloadModelBtn""""))
        assertTrue(html.contains("scroll-up-btn"))
        assertTrue(html.contains("/api/ai/offload"))
        assertTrue(html.contains("/api/bulk/parse-file"))
        assertTrue(html.contains("/api/events"))
        assertTrue(html.contains("""unicode-bidi:plaintext"""))
        assertTrue(html.contains("""dir="ltr""""))
    }

    @Test
    fun bulkSmsParser_parsesPersianPhoneListWithDedupAndMixedSeparators() {
        val raw = "۰۹۱۲ ۳۴۵ ۶۷۸۹، +98 912 345 6789\n09351112233; 09123456789\t٠٩١٩٠٠٠١١٢٢"
        val deduped = com.example.sms.BulkSmsParser.parsePhoneList(raw, deduplicate = true)
        assertEquals(listOf("09123456789", "+989123456789", "09351112233", "09190001122"), deduped)

        val notDeduped = com.example.sms.BulkSmsParser.parsePhoneList("09123456789, 09123456789", deduplicate = false)
        assertEquals(2, notDeduped.size)
    }

    @Test
    fun bulkSmsParser_parsesCsvWithBomQuotedFieldsAndRendersTemplates() {
        val csv = "\uFEFFنام,شماره تلفن,شرکت,رتبه\n" +
            "علی رضایی,۰۹۱۲۱۱۱۲۲۳۳,\"آریا, تهران\",1\n" +
            "سارا محمدی,09354445566,نوین پرداز,2\n"
        val table = com.example.sms.BulkSmsParser.parseDelimitedText(csv, "test.csv")
        assertEquals(listOf("نام", "شماره تلفن", "شرکت", "رتبه"), table.headers)
        assertEquals(2, table.rows.size)
        assertEquals(1, table.suggestedPhoneColumnIndex)

        val template = "{نام} گرامی سلام ، شماره تلفن شما {شماره تلفن} و شرکت شما {شرکت} و رتبه شما {رتبه} می باشد."
        val recipients = com.example.sms.BulkSmsParser.buildRecipientsFromTable(
            table = table,
            phoneColumnIndex = table.suggestedPhoneColumnIndex,
            template = template,
            deduplicatePhones = true
        )
        assertEquals(2, recipients.size)
        assertEquals("09121112233", recipients[0].phoneNumber)
        assertEquals(
            "علی رضایی گرامی سلام ، شماره تلفن شما ۰۹۱۲۱۱۱۲۲۳۳ و شرکت شما آریا, تهران و رتبه شما 1 می باشد.",
            recipients[0].messageBody
        )
        assertEquals(
            "سارا محمدی گرامی سلام ، شماره تلفن شما 09354445566 و شرکت شما نوین پرداز و رتبه شما 2 می باشد.",
            recipients[1].messageBody
        )
    }

    @Test
    fun bulkSmsParser_parsesMinimalXlsxWithSharedStringsAndSkippedCells() {
        val sharedStringsXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="7" uniqueCount="7">
              <si><t>شماره تلفن</t></si>
              <si><t>نام</t></si>
              <si><t>شرکت</t></si>
              <si><t>رتبه</t></si>
              <si><t>امیر</t></si>
              <si><t>نیکا</t></si>
              <si><t>پارس تک</t></si>
            </sst>
        """.trimIndent()
        val sheetXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                <row r="1">
                  <c r="A1" t="s"><v>0</v></c>
                  <c r="B1" t="s"><v>1</v></c>
                  <c r="C1" t="s"><v>2</v></c>
                  <c r="D1" t="s"><v>3</v></c>
                </row>
                <row r="2">
                  <c r="A2" t="inlineStr"><is><t>09120001111</t></is></c>
                  <c r="B2" t="s"><v>4</v></c>
                  <c r="C2" t="s"><v>6</v></c>
                  <c r="D2"><v>3.0</v></c>
                </row>
                <row r="3">
                  <c r="A3" t="inlineStr"><is><t>09350002222</t></is></c>
                  <c r="B3" t="s"><v>5</v></c>
                  <c r="D3"><v>1</v></c>
                </row>
              </sheetData>
            </worksheet>
        """.trimIndent()

        val baos = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(java.util.zip.ZipEntry("xl/sharedStrings.xml"))
            zos.write(sharedStringsXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            zos.putNextEntry(java.util.zip.ZipEntry("xl/worksheets/sheet1.xml"))
            zos.write(sheetXml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val table = com.example.sms.BulkSmsParser.parseSpreadsheetBytes(baos.toByteArray(), "vip.xlsx")
        assertEquals(listOf("شماره تلفن", "نام", "شرکت", "رتبه"), table.headers)
        assertEquals(2, table.rows.size)
        assertEquals(0, table.suggestedPhoneColumnIndex)
        assertEquals("3", table.rows[0][3])
        // Skipped cell C3 must remain empty rather than shifting D3 into C3
        assertEquals("", table.rows[1][2])
        assertEquals("1", table.rows[1][3])

        val msg = com.example.sms.BulkSmsParser.renderTemplate(
            "{نام} - {شرکت} - رتبه {رتبه}",
            table.headers,
            table.rows[0]
        )
        assertEquals("امیر - پارس تک - رتبه 3", msg)
    }

    @Test
    fun bulkSmsParser_rejectsLegacyOle2XlsFileAndAllowsLargerWebHostUploadBody() {
        val ole2Header = byteArrayOf(
            0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(),
            0xA1.toByte(), 0xB1.toByte(), 0x1A.toByte(), 0xE1.toByte()
        )
        assertThrows(IllegalArgumentException::class.java) {
            com.example.sms.BulkSmsParser.parseSpreadsheetBytes(ole2Header, "old.xls")
        }
        assertTrue(com.example.core.webhost.WebHostUtils.MAX_BODY_BYTES >= 6_000_000)
    }

    @Test
    fun mutedSenderCodec_roundTripsAndMatchesByThreadOrNormalizedPhone() {
        val muted = com.example.sms.MutedSender(
            threadId = 44L,
            address = "+989123456789",
            normalizedAddress = "9123456789",
            displayName = "Bank Alerts",
            mutedAtMs = 1_750_000_000_000L
        )
        val encoded = com.example.sms.MutedSenderCodec.encode(listOf(muted))
        val decoded = com.example.sms.MutedSenderCodec.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals(muted, decoded.first())

        assertTrue(muted.matches(44L, "+1000000000"))
        assertTrue(muted.matches(999L, "09123456789"))
        assertFalse(muted.matches(999L, "09350000000"))
    }

    @Test
    fun bulkSmsParser_parseCustomDelayMsHandlesPersianDigitsDecimalsAndClamping() {
        assertEquals(2500L, com.example.sms.BulkSmsParser.parseCustomDelayMs("۲٫۵"))
        assertEquals(1500L, com.example.sms.BulkSmsParser.parseCustomDelayMs("1,5"))
        assertEquals(0L, com.example.sms.BulkSmsParser.parseCustomDelayMs("0"))
        assertEquals(300_000L, com.example.sms.BulkSmsParser.parseCustomDelayMs("999"))
        assertNull(com.example.sms.BulkSmsParser.parseCustomDelayMs("-1"))
        assertNull(com.example.sms.BulkSmsParser.parseCustomDelayMs("abc"))
        assertNull(com.example.sms.BulkSmsParser.parseCustomDelayMs(""))
    }

    @Test
    fun bulkAttemptLogCodec_appendsDecodesAndCapsAtThirtyEntries() {
        var json = "[]"
        repeat(35) { i ->
            json = com.example.data.local.BulkAttemptLogCodec.append(
                rawJson = json,
                attempt = i + 1,
                status = if (i == 34) "DELIVERED" else "RETRYING",
                error = "err_$i",
                atMs = 1_000L + i
            )
        }
        val decoded = com.example.data.local.BulkAttemptLogCodec.decode(json)
        assertEquals(30, decoded.size)
        assertEquals(6, decoded.first().attempt)
        assertEquals(35, decoded.last().attempt)
        assertEquals("DELIVERED", decoded.last().status)
    }

    @Test
    fun bulkReportDao_summarizesStatusesRetriesAndCascadesDelete() = runTest {
        val dao = db.bulkReportDao()
        val campaignId = dao.insertCampaign(
            com.example.data.local.BulkCampaignEntity(
                title = "Spring Campaign",
                sourceType = "FILE",
                sourceLabel = "clients.xlsx",
                templateText = "Hello {Name}",
                delayMs = 2000L,
                retryEnabled = true,
                retryIntervalSeconds = 45,
                maxRetries = 3,
                totalCount = 4,
                status = com.example.data.local.BulkCampaignStatus.RETRYING.name,
                startedAtMs = 1_750_000_000_000L
            )
        )
        dao.insertCampaignItems(
            listOf(
                com.example.data.local.BulkCampaignItemEntity(
                    campaignId = campaignId,
                    rowIndex = 1,
                    phoneNumber = "09120000001",
                    messageBody = "Hi 1",
                    status = com.example.data.local.BulkItemStatus.DELIVERED.name,
                    attemptCount = 1
                ),
                com.example.data.local.BulkCampaignItemEntity(
                    campaignId = campaignId,
                    rowIndex = 2,
                    phoneNumber = "09120000002",
                    messageBody = "Hi 2",
                    status = com.example.data.local.BulkItemStatus.SENT.name,
                    attemptCount = 2
                ),
                com.example.data.local.BulkCampaignItemEntity(
                    campaignId = campaignId,
                    rowIndex = 3,
                    phoneNumber = "09120000003",
                    messageBody = "Hi 3",
                    status = com.example.data.local.BulkItemStatus.RETRYING.name,
                    attemptCount = 2
                ),
                com.example.data.local.BulkCampaignItemEntity(
                    campaignId = campaignId,
                    rowIndex = 4,
                    phoneNumber = "09120000004",
                    messageBody = "Hi 4",
                    status = com.example.data.local.BulkItemStatus.FAILED.name,
                    attemptCount = 3,
                    lastError = "No signal"
                )
            )
        )

        val summaries = dao.getCampaignSummariesOnce()
        assertEquals(1, summaries.size)
        val s = summaries.first()
        assertEquals(1, s.deliveredCount)
        assertEquals(1, s.sentCount)
        assertEquals(1, s.retryingCount)
        assertEquals(1, s.failedCount)
        assertEquals(3, s.retriedItemCount)

        dao.deleteCampaignById(campaignId)
        assertTrue(dao.getCampaignSummariesOnce().isEmpty())
        assertTrue(dao.getCampaignItemsOnce(campaignId).isEmpty())
    }

    @Test
    fun webHost_exposesMuteRetryAndBulkReportFeaturesSafely() {
        val settings = com.example.data.preferences.AppSettings(
            aiApiKey = "secret-key-xyz",
            webHostPin = "998877",
            smsAutoRetryEnabled = true,
            smsRetryIntervalSeconds = 90,
            smsMaxRetries = 4,
            mutedSmsSenders = listOf(
                com.example.sms.MutedSender(
                    threadId = 12L,
                    address = "+989120001122",
                    normalizedAddress = "9120001122",
                    displayName = "Promo"
                )
            )
        )
        val json = com.example.core.webhost.LocalWebHostApi.buildSafeSettingsJson(settings)
        assertTrue(json.getBoolean("smsAutoRetryEnabled"))
        assertEquals(90, json.getInt("smsRetryIntervalSeconds"))
        assertEquals(4, json.getInt("smsMaxRetries"))
        assertEquals(1, json.getInt("mutedSendersCount"))
        assertFalse(json.toString().contains("secret-key-xyz"))
        assertFalse(json.toString().contains("998877"))

        val html = com.example.core.webhost.LocalWebHostHtml.renderAppHtml()
        assertTrue(html.contains("""id="threadMuteBtn""""))
        assertTrue(html.contains("/api/muted-senders"))
        assertTrue(html.contains("/api/bulk/campaigns"))
        assertTrue(html.contains("""bulkDelayInput"""))
        assertTrue(html.contains("""bulkRetryEnabled"""))
        assertTrue(html.contains("""bulkTabReports"""))
        assertTrue(html.contains("padding-bottom:96px"))
    }
}
