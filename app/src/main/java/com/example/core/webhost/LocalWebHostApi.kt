package com.example.core.webhost

import com.example.AppContainer
import com.example.core.compat.AndroidCompat
import com.example.core.links.LinkExtractor
import com.example.core.localization.AppLanguage
import com.example.core.localization.CalendarPreference
import com.example.core.localization.englishStrings
import com.example.core.localization.persianStrings
import com.example.core.localization.resolveIsPersian
import com.example.data.ai.local.LocalAiMode
import com.example.data.archive.ConversationExportFormat
import com.example.data.archive.ConversationExportFormatter
import com.example.data.local.AiChatContextSource
import com.example.data.local.AiChatMessageEntity
import com.example.data.local.AiContextMode
import com.example.data.local.AiProviderType
import com.example.data.local.AiTopicEntity
import com.example.data.local.ArchiveRangePreset
import com.example.data.local.BackupSyncMode
import com.example.data.local.BulkAttemptLogCodec
import com.example.data.local.SearchDirectionFilter
import com.example.data.local.SearchSortOrder
import com.example.data.local.SearchSourceFilter
import com.example.data.local.ThemeMode
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SmsSortOrder
import com.example.notifications.NotificationCategory
import com.example.notifications.NotificationCategoryClassifier
import com.example.sms.BulkCampaignOptions
import com.example.sms.BulkSmsParser
import com.example.sms.BulkSmsRecipient
import com.example.sms.SmsRetryScheduler
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class LocalWebHostApi(
    private val context: android.content.Context,
    private val container: AppContainer,
    private val authManager: WebHostAuthManager,
    private val serverStatusProvider: () -> WebHostStatus
) {
    private val smsDao = container.database.smsDao()
    private val notificationDao = container.database.notificationDao()
    private val aiTopicDao = container.database.aiTopicDao()
    private val searchHistoryDao = container.database.searchHistoryDao()
    private val settingsRepo = container.settingsRepository

    suspend fun handle(request: HttpRequest): HttpResponse {
        val path = request.path.trimEnd('/').ifEmpty { "/" }
        val method = request.method

        // Public endpoints
        if (method == "GET" && (path == "/" || path == "/index.html")) {
            return HttpResponse.html(LocalWebHostHtml.renderAppHtml())
        }
        if (method == "GET" && path == "/api/health") {
            return HttpResponse.json(200, JSONObject().put("ok", true).toString())
        }
        if (method == "POST" && path == "/api/auth/login") {
            return handleLogin(request)
        }

        // All other /api/* routes require a valid Bearer session token
        if (!path.startsWith("/api/")) {
            return HttpResponse.json(404, errorJson("Not found"))
        }

        val token = request.bearerToken()
        if (!authManager.isValidSession(token)) {
            return HttpResponse.json(401, errorJson("Unauthorized: please sign in with your PIN."))
        }

        return try {
            routeAuthenticated(method, path, request, token)
        } catch (e: IllegalArgumentException) {
            HttpResponse.json(400, errorJson(e.message ?: "Bad request"))
        } catch (e: Exception) {
            HttpResponse.json(500, errorJson(e.localizedMessage ?: "Internal server error"))
        }
    }

    private suspend fun handleLogin(request: HttpRequest): HttpResponse {
        if (authManager.isLockedOut(request.clientIp)) {
            return HttpResponse.json(429, errorJson("Too many failed attempts. Please wait 30 seconds."))
        }
        val body = parseJson(request.body)
        val pin = body.optString("pin", "")
        val token = authManager.verifyPinAndCreateSession(pin, request.clientIp)
            ?: return HttpResponse.json(401, errorJson("Invalid access PIN."))
        val settings = settingsRepo.getCurrentSettings()
        val res = JSONObject()
            .put("token", token)
            .put("isPersian", settings.language.resolveIsPersian())
            .put("themeMode", settings.themeMode.name)
            .put("smsSortOrder", settings.smsSortOrder.name)
        return HttpResponse.json(200, res.toString())
    }

    private suspend fun routeAuthenticated(
        method: String,
        path: String,
        req: HttpRequest,
        token: String?
    ): HttpResponse {
        // Auth logout
        if (method == "POST" && path == "/api/auth/logout") {
            authManager.revokeSession(token)
            return HttpResponse.json(200, okJson())
        }

        // Status & telemetry
        if (method == "GET" && path == "/api/status") {
            val s = settingsRepo.getCurrentSettings()
            val status = serverStatusProvider()
            val tel = container.deviceTelemetryMonitor.readSample()
            val json = JSONObject()
                .put("hasSmsPermissions", AndroidCompat.hasCoreSmsPermissions(context))
                .put("hasSendSmsPermission", AndroidCompat.hasSendSmsPermission(context))
                .put("hasContactsPermission", AndroidCompat.hasPermission(context, android.Manifest.permission.READ_CONTACTS))
                .put("isDefaultSmsApp", AndroidCompat.isDefaultSmsApp(context))
                .put("isNotificationListenerEnabled", AndroidCompat.isNotificationListenerEnabled(context))
                .put("isAiConfigured", s.isAiConfigured)
                .put("isCloudAiConfigured", s.isCloudAiConfigured)
                .put("isLocalAiReady", s.isLocalAiReady)
                .put("isLocalModelLoaded", container.localLlmRunner.runtimeState.value.isLoaded)
                .put("activeLocalModelName", s.activeLocalModel?.displayName ?: "")
                .put("localAiMode", s.localAiMode.name)
                .put("replyWatchesCount", s.replyWatches.size)
                .put("scheduledPendingCount", s.scheduledSmsList.count { it.status.name == "PENDING" })
                .put("uptimeMs", if (status.startedAtMs > 0L) System.currentTimeMillis() - status.startedAtMs else 0L)
                .put("activeRequests", status.activeRequests)
                .put("telemetry", telemetryToJson(tel))
            return HttpResponse.json(200, json.toString())
        }
        if (method == "GET" && path == "/api/telemetry") {
            return HttpResponse.json(200, telemetryToJson(container.deviceTelemetryMonitor.readSample()).toString())
        }

        // Live events polling for browser alerts
        if (method == "GET" && path == "/api/events") {
            val lastSmsId = req.queryParams["lastSmsId"]?.toLongOrNull() ?: 0L
            val lastNotifId = req.queryParams["lastNotifId"]?.toLongOrNull() ?: 0L
            val bootstrap = lastSmsId <= 0L && lastNotifId <= 0L
            val recentSms = smsDao.getSmsInRange(0L, Long.MAX_VALUE, 50)
            val recentNotifs = notificationDao.getNotificationsInRange(0L, Long.MAX_VALUE, 50)
            val maxSmsId = recentSms.maxOfOrNull { it.id } ?: 0L
            val maxNotifId = recentNotifs.maxOfOrNull { it.id } ?: 0L

            val newSmsArr = JSONArray()
            val newNotifArr = JSONArray()
            if (!bootstrap) {
                recentSms
                    .filter { it.id > lastSmsId && !it.isOutgoing }
                    .sortedBy { it.id }
                    .takeLast(20)
                    .forEach { m ->
                        newSmsArr.put(
                            JSONObject()
                                .put("id", m.id)
                                .put("threadId", m.threadId)
                                .put("address", m.address)
                                .put("displayName", m.contactName?.takeIf { it.isNotBlank() } ?: m.address)
                                .put("body", m.body.take(300))
                                .put("timestamp", m.timestamp)
                        )
                    }
                recentNotifs
                    .filter { it.id > lastNotifId }
                    .sortedBy { it.id }
                    .takeLast(20)
                    .forEach { n ->
                        val urls = extractSafeHttpUrls(n.extractedUrls, n.senderOrTitle, n.body, n.subText)
                        newNotifArr.put(
                            JSONObject()
                                .put("id", n.id)
                                .put("appName", n.appName)
                                .put("senderOrTitle", n.senderOrTitle)
                                .put("body", n.body.take(300))
                                .put("timestamp", n.timestamp)
                                .put("urls", JSONArray(urls))
                        )
                    }
            }
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("serverTimeMs", System.currentTimeMillis())
                    .put("maxSmsId", maxOf(maxSmsId, lastSmsId))
                    .put("maxNotifId", maxOf(maxNotifId, lastNotifId))
                    .put("newSms", newSmsArr)
                    .put("newNotifications", newNotifArr)
                    .toString()
            )
        }

        // Conversations
        if (method == "GET" && path == "/api/conversations") {
            val s = settingsRepo.getCurrentSettings()
            val sortParam = req.queryParams["sort"]
            val sortOrder = runCatching {
                if (!sortParam.isNullOrBlank()) SmsSortOrder.valueOf(sortParam) else s.smsSortOrder
            }.getOrDefault(s.smsSortOrder)
            val rows = MainViewModel.sortConversations(smsDao.observeConversations().first(), sortOrder)
            val arr = JSONArray()
            rows.forEach { row ->
                val watch = s.replyWatches.firstOrNull { it.matchesSender(row.threadId, row.address) }
                arr.put(
                    JSONObject()
                        .put("threadId", row.threadId)
                        .put("address", row.address)
                        .put("displayName", row.contactName?.takeIf { it.isNotBlank() } ?: row.address)
                        .put("body", row.body)
                        .put("timestamp", row.timestamp)
                        .put("isOutgoing", row.isOutgoing)
                        .put("deliveryStatus", row.deliveryStatus)
                        .put("unreadCount", row.unreadCount)
                        .put("isPinned", row.isPinned)
                        .put("isMuted", s.isSenderMuted(row.threadId, row.address))
                        .put("isReplyWatchActive", watch != null)
                        .put("hasUnreadWatchedReply", watch?.hasReceivedReply == true)
                )
            }
            return HttpResponse.json(
                200,
                JSONObject().put("sortOrder", sortOrder.name).put("conversations", arr).toString()
            )
        }

        // Thread messages / actions
        Regex("""^/api/threads/(\d+)/messages$""").matchEntire(path)?.let { m ->
            if (method == "GET") {
                val threadId = m.groupValues[1].toLong()
                val messages = smsDao.getThreadMessagesOnce(threadId)
                val catBySmsId = container.smsCategorizationManager
                    .observeThreadCategorizedMessages(threadId)
                    .first()
                    .associateBy { it.smsId }
                val s = settingsRepo.getCurrentSettings()
                val arr = JSONArray()
                messages.forEach { msg ->
                    val cat = catBySmsId[msg.id]
                    arr.put(
                        JSONObject()
                            .put("id", msg.id)
                            .put("threadId", msg.threadId)
                            .put("address", msg.address)
                            .put("contactName", msg.contactName ?: "")
                            .put("body", msg.body)
                            .put("timestamp", msg.timestamp)
                            .put("isOutgoing", msg.isOutgoing)
                            .put("isRead", msg.isRead)
                            .put("isPinned", msg.isPinned)
                            .put("deliveryStatus", msg.deliveryStatus)
                            .put("categoryId", cat?.categoryId ?: -1L)
                            .put("categoryName", cat?.categoryName ?: "")
                            .put("categoryReason", cat?.reason ?: "")
                            .put("isAiAssigned", cat?.isAiAssigned ?: false)
                    )
                }
                val address = messages.firstOrNull()?.address.orEmpty()
                val displayName = messages.firstOrNull { !it.contactName.isNullOrBlank() }?.contactName ?: address
                val watch = if (address.isNotBlank()) s.replyWatches.firstOrNull { it.matchesSender(threadId, address) } else null
                return HttpResponse.json(
                    200,
                    JSONObject()
                        .put("threadId", threadId)
                        .put("address", address)
                        .put("displayName", displayName)
                        .put("isMuted", if (address.isNotBlank()) s.isSenderMuted(threadId, address) else false)
                        .put("isReplyWatchActive", watch != null)
                        .put("hasUnreadWatchedReply", watch?.hasReceivedReply == true)
                        .put("messages", arr)
                        .toString()
                )
            }
        }
        Regex("""^/api/threads/(\d+)/read$""").matchEntire(path)?.let { m ->
            if (method == "POST") {
                container.smsRepository.markThreadRead(m.groupValues[1].toLong())
                return HttpResponse.json(200, okJson())
            }
        }
        Regex("""^/api/threads/(\d+)/pin$""").matchEntire(path)?.let { m ->
            if (method == "POST") {
                val pinned = parseJson(req.body).optBoolean("pinned", true)
                container.smsRepository.setThreadPinned(m.groupValues[1].toLong(), pinned)
                return HttpResponse.json(200, okJson())
            }
        }
        Regex("""^/api/threads/(\d+)$""").matchEntire(path)?.let { m ->
            if (method == "DELETE") {
                container.smsRepository.deleteThread(m.groupValues[1].toLong())
                return HttpResponse.json(200, okJson())
            }
        }

        // Export thread
        Regex("""^/api/export/thread/(\d+)$""").matchEntire(path)?.let { m ->
            if (method == "GET") {
                val threadId = m.groupValues[1].toLong()
                val fmt = if (req.queryParams["format"].equals("TEXT", ignoreCase = true)) {
                    ConversationExportFormat.TEXT
                } else {
                    ConversationExportFormat.JSON
                }
                val isPersian = settingsRepo.getCurrentSettings().language.resolveIsPersian()
                container.chatArchiveRepository.refreshThreadSummary(threadId)
                val archive = container.chatArchiveRepository.observeThreadWithAiArchive(threadId).first()
                    ?: return HttpResponse.json(404, errorJson("Thread not found"))
                val formatted = ConversationExportFormatter.formatSmsThreadArchive(archive, fmt, isPersian)
                val ext = if (fmt == ConversationExportFormat.TEXT) "txt" else "json"
                return if (fmt == ConversationExportFormat.TEXT) {
                    HttpResponse.text(200, formatted, "sms_thread_${threadId}.$ext")
                } else {
                    HttpResponse.json(200, formatted)
                }
            }
        }

        // SMS send / read-all / message pin / delete
        if (method == "POST" && path == "/api/sms/send") {
            val body = parseJson(req.body)
            val address = body.optString("address", "").trim()
            val text = body.optString("body", "").trim()
            val threadId = body.optLong("threadId", 0L).takeIf { it > 0L }
            if (address.isEmpty() || text.isEmpty()) {
                return HttpResponse.json(400, errorJson("Address and message body are required."))
            }
            val result = container.smsRepository.sendSmsMessage(address, text, threadId)
            return result.fold(
                onSuccess = { resolvedTid ->
                    HttpResponse.json(200, JSONObject().put("ok", true).put("threadId", resolvedTid).toString())
                },
                onFailure = { err ->
                    HttpResponse.json(500, errorJson(err.localizedMessage ?: "Failed to send SMS"))
                }
            )
        }
        if (method == "POST" && path == "/api/sms/read-all") {
            container.smsRepository.markAllMessagesRead()
            return HttpResponse.json(200, okJson())
        }
        Regex("""^/api/messages/(\d+)/pin$""").matchEntire(path)?.let { m ->
            if (method == "POST") {
                val pinned = parseJson(req.body).optBoolean("pinned", true)
                container.smsRepository.setMessagePinned(m.groupValues[1].toLong(), pinned)
                return HttpResponse.json(200, okJson())
            }
        }
        Regex("""^/api/messages/(\d+)$""").matchEntire(path)?.let { m ->
            if (method == "DELETE") {
                val msg = smsDao.getById(m.groupValues[1].toLong())
                    ?: return HttpResponse.json(404, errorJson("Message not found"))
                container.smsRepository.deleteMessage(msg)
                return HttpResponse.json(200, okJson())
            }
        }

        // Contacts
        if (method == "GET" && path == "/api/contacts") {
            val contacts = container.contactsRepository.loadContacts()
            val arr = JSONArray()
            contacts.forEach { c ->
                arr.put(
                    JSONObject()
                        .put("contactId", c.contactId)
                        .put("displayName", c.displayName)
                        .put("phoneNumber", c.phoneNumber)
                        .put("label", c.label)
                )
            }
            return HttpResponse.json(200, JSONObject().put("contacts", arr).toString())
        }

        // Notifications
        if (method == "GET" && path == "/api/notifications") {
            val q = req.queryParams["q"].orEmpty().trim().lowercase()
            val unreadOnly = req.queryParams["unreadOnly"] == "true"
            val categoryParam = req.queryParams["category"].orEmpty().uppercase()
            val items = notificationDao.observeAll().first().filter { item ->
                val matchesQ = q.isEmpty() ||
                    item.appName.lowercase().contains(q) ||
                    item.senderOrTitle.lowercase().contains(q) ||
                    item.body.lowercase().contains(q)
                val matchesUnread = !unreadOnly || !item.isRead
                val cat = NotificationCategoryClassifier.classify(item)
                val matchesCat = categoryParam.isEmpty() || categoryParam == "ALL" || cat.name == categoryParam
                matchesQ && matchesUnread && matchesCat
            }
            val arr = JSONArray()
            items.take(300).forEach { n ->
                val urls = extractSafeHttpUrls(n.extractedUrls, n.senderOrTitle, n.body, n.subText)
                arr.put(
                    JSONObject()
                        .put("id", n.id)
                        .put("packageName", n.packageName)
                        .put("appName", n.appName)
                        .put("senderOrTitle", n.senderOrTitle)
                        .put("body", n.body)
                        .put("subText", n.subText)
                        .put("timestamp", n.timestamp)
                        .put("isRead", n.isRead)
                        .put("extractedUrls", urls.joinToString("\n"))
                        .put("urls", JSONArray(urls))
                        .put("category", NotificationCategoryClassifier.classify(n).name)
                )
            }
            return HttpResponse.json(200, JSONObject().put("notifications", arr).toString())
        }
        Regex("""^/api/notifications/(\d+)/read$""").matchEntire(path)?.let { m ->
            if (method == "POST") {
                container.notificationRepository.markRead(m.groupValues[1].toLong())
                return HttpResponse.json(200, okJson())
            }
        }
        if (method == "POST" && path == "/api/notifications/read-all") {
            container.notificationRepository.markAllRead()
            return HttpResponse.json(200, okJson())
        }
        Regex("""^/api/notifications/(\d+)$""").matchEntire(path)?.let { m ->
            if (method == "DELETE") {
                container.notificationRepository.deleteById(m.groupValues[1].toLong())
                return HttpResponse.json(200, okJson())
            }
        }
        if (method == "DELETE" && path == "/api/notifications") {
            container.notificationRepository.clearAll()
            return HttpResponse.json(200, okJson())
        }

        // Local search & archive
        if (method == "GET" && path == "/api/search") {
            val q = req.queryParams["q"].orEmpty().trim()
            val source = runCatching {
                SearchSourceFilter.valueOf(req.queryParams["source"] ?: SearchSourceFilter.ALL.name)
            }.getOrDefault(SearchSourceFilter.ALL)
            val direction = runCatching {
                SearchDirectionFilter.valueOf(req.queryParams["direction"] ?: SearchDirectionFilter.ALL.name)
            }.getOrDefault(SearchDirectionFilter.ALL)
            val sort = runCatching {
                SearchSortOrder.valueOf(req.queryParams["sort"] ?: SearchSortOrder.NEWEST_FIRST.name)
            }.getOrDefault(SearchSortOrder.NEWEST_FIRST)
            val cat = req.queryParams["category"]?.takeIf { it.isNotBlank() && it != "ALL" }?.let {
                runCatching { NotificationCategory.valueOf(it) }.getOrNull()
            }
            val startMs = req.queryParams["startMs"]?.toLongOrNull() ?: 0L
            val endMs = req.queryParams["endMs"]?.toLongOrNull() ?: 0L
            val hits = container.searchRepository.searchUnified(
                query = q,
                sourceFilter = source,
                directionFilter = direction,
                sortOrder = sort,
                startMs = startMs,
                endMs = endMs,
                categoryFilter = cat
            ).first()
            val arr = JSONArray()
            hits.take(250).forEach { r ->
                arr.put(
                    JSONObject()
                        .put("refId", r.refId)
                        .put("source", r.source.name)
                        .put("itemId", r.itemId)
                        .put("threadId", r.threadId ?: -1L)
                        .put("senderDisplayName", r.senderDisplayName)
                        .put("senderSecondary", r.senderSecondary)
                        .put("body", r.body)
                        .put("timestamp", r.timestamp)
                        .put("isOutgoing", r.isOutgoing)
                        .put("category", r.notificationCategory?.name ?: "")
                )
            }
            return HttpResponse.json(200, JSONObject().put("results", arr).toString())
        }
        if (method == "GET" && path == "/api/archive/searches") {
            val history = searchHistoryDao.observeAll().first()
            val arr = JSONArray()
            history.take(100).forEach { h ->
                arr.put(
                    JSONObject()
                        .put("id", h.id)
                        .put("query", h.query)
                        .put("resultCount", h.resultCount)
                        .put("sourceFilter", h.sourceFilter)
                        .put("timestamp", h.timestamp)
                )
            }
            return HttpResponse.json(200, JSONObject().put("history", arr).toString())
        }
        Regex("""^/api/archive/searches/(\d+)$""").matchEntire(path)?.let { m ->
            if (method == "DELETE") {
                searchHistoryDao.deleteById(m.groupValues[1].toLong())
                return HttpResponse.json(200, okJson())
            }
        }

        // AI Chat
        if (method == "GET" && path == "/api/ai/topics") {
            val topics = aiTopicDao.observeTopics().first()
            val arr = JSONArray()
            topics.forEach { t ->
                arr.put(
                    JSONObject()
                        .put("id", t.id)
                        .put("title", t.title)
                        .put("updatedAt", t.updatedAt)
                        .put("originScreen", t.originScreen)
                )
            }
            return HttpResponse.json(200, JSONObject().put("topics", arr).toString())
        }
        Regex("""^/api/ai/topics/(\d+)$""").matchEntire(path)?.let { m ->
            val topicId = m.groupValues[1].toLong()
            if (method == "GET") {
                val msgs = aiTopicDao.getMessagesForTopicOnce(topicId)
                val arr = JSONArray()
                msgs.forEach { msg ->
                    arr.put(
                        JSONObject()
                            .put("id", msg.id)
                            .put("role", msg.role)
                            .put("text", msg.text)
                            .put("isError", msg.isError)
                            .put("timestamp", msg.timestamp)
                    )
                }
                return HttpResponse.json(200, JSONObject().put("topicId", topicId).put("messages", arr).toString())
            }
            if (method == "DELETE") {
                aiTopicDao.deleteTopic(topicId)
                return HttpResponse.json(200, okJson())
            }
        }
        if (method == "POST" && path == "/api/ai/stop") {
            container.aiSearchClient.cancelLocalGeneration()
            return HttpResponse.json(200, okJson())
        }
        if (method == "POST" && path == "/api/ai/offload") {
            container.localLlmRunner.release()
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("ok", true)
                    .put("isLocalModelLoaded", container.localLlmRunner.runtimeState.value.isLoaded)
                    .toString()
            )
        }
        if (method == "POST" && path == "/api/ai/ask") {
            return handleAiAsk(req)
        }

        // Bulk SMS (plain phone list + N-column Excel/CSV template personalization)
        if (method == "POST" && path == "/api/bulk/parse-text") {
            val b = parseJson(req.body)
            val text = b.optString("text", "")
            val deduplicate = b.optBoolean("deduplicate", true)
            val phones = BulkSmsParser.parsePhoneList(text, deduplicate)
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("count", phones.size)
                    .put("phones", JSONArray(phones))
                    .toString()
            )
        }
        if (method == "POST" && path == "/api/bulk/parse-file") {
            val b = parseJson(req.body)
            val fileName = b.optString("fileName", "contacts.xlsx").trim().ifEmpty { "contacts.xlsx" }
            val rawBase64 = b.optString("base64Data", "").trim()
            if (rawBase64.isEmpty()) {
                return HttpResponse.json(400, errorJson("File data is empty."))
            }
            val cleaned = rawBase64.substringAfter("base64,", rawBase64)
            val bytes = try {
                android.util.Base64.decode(cleaned, android.util.Base64.DEFAULT)
            } catch (_: IllegalArgumentException) {
                return HttpResponse.json(400, errorJson("Invalid base64 file payload."))
            }
            if (bytes.isEmpty()) {
                return HttpResponse.json(400, errorJson("Uploaded file is empty."))
            }
            if (bytes.size > 4_500_000) {
                return HttpResponse.json(413, errorJson("File exceeds maximum allowed size (4 MB)."))
            }
            val table = BulkSmsParser.parseSpreadsheetBytes(bytes, fileName)
            container.bulkSmsManager.setLoadedTable(table)
            val previewRows = JSONArray()
            table.rows.take(25).forEach { r ->
                previewRows.put(JSONArray(r))
            }
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("ok", true)
                    .put("fileName", table.sourceLabel)
                    .put("headers", JSONArray(table.headers))
                    .put("rowCount", table.rows.size)
                    .put("suggestedPhoneColumnIndex", table.suggestedPhoneColumnIndex)
                    .put("previewRows", previewRows)
                    .toString()
            )
        }
        if (method == "GET" && path == "/api/bulk/table") {
            val table = container.bulkSmsManager.loadedTable.value
            if (table == null) {
                return HttpResponse.json(200, JSONObject().put("hasTable", false).toString())
            }
            val previewRows = JSONArray()
            table.rows.take(25).forEach { r -> previewRows.put(JSONArray(r)) }
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("hasTable", true)
                    .put("fileName", table.sourceLabel)
                    .put("headers", JSONArray(table.headers))
                    .put("rowCount", table.rows.size)
                    .put("suggestedPhoneColumnIndex", table.suggestedPhoneColumnIndex)
                    .put("previewRows", previewRows)
                    .toString()
            )
        }
        if (method == "POST" && path == "/api/bulk/preview") {
            val b = parseJson(req.body)
            val recipients = buildBulkRecipientsFromRequest(b)
            val limit = b.optInt("limit", 25).coerceIn(1, 100)
            val items = JSONArray()
            recipients.take(limit).forEach { rec ->
                items.put(
                    JSONObject()
                        .put("rowIndex", rec.rowIndex)
                        .put("phoneNumber", rec.phoneNumber)
                        .put("messageBody", rec.messageBody)
                )
            }
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("totalCount", recipients.size)
                    .put("items", items)
                    .toString()
            )
        }
        if (method == "POST" && path == "/api/bulk/send") {
            val b = parseJson(req.body)
            if (container.bulkSmsManager.sendState.value.isRunning) {
                return HttpResponse.json(409, errorJson("Bulk SMS send is already running."))
            }
            val recipients = buildBulkRecipientsFromRequest(b)
            if (recipients.isEmpty()) {
                return HttpResponse.json(400, errorJson("No valid recipients or message body."))
            }
            val s = settingsRepo.getCurrentSettings()
            val delayMs = b.optLong("delayMs", 800L).coerceIn(0L, 300_000L)
            val useTextList = b.optBoolean("useTextList", false)
            val retryEnabled = if (b.has("retryEnabled")) b.optBoolean("retryEnabled") else s.smsAutoRetryEnabled
            val retryIntervalSeconds = b.optInt("retryIntervalSeconds", s.smsRetryIntervalSeconds).coerceIn(5, 86_400)
            val maxRetries = b.optInt("maxRetries", s.smsMaxRetries).coerceIn(0, 10)
            val sourceLabel = b.optString("sourceLabel", "").trim()
                .ifEmpty { if (useTextList) "" else container.bulkSmsManager.loadedTable.value?.sourceLabel.orEmpty() }
            val templateText = b.optString("template", "").trim()
            val title = b.optString("title", "").trim()
            val isPersian = s.language.resolveIsPersian()
            val options = BulkCampaignOptions(
                title = title,
                sourceType = if (useTextList) "TEXT" else "FILE",
                sourceLabel = sourceLabel,
                templateText = templateText,
                delayMs = delayMs,
                retryEnabled = retryEnabled && maxRetries > 0,
                retryIntervalSeconds = retryIntervalSeconds,
                maxRetries = maxRetries
            )
            container.bulkSmsManager.startSending(recipients, delayMs, isPersian, options)
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("ok", true)
                    .put("totalCount", recipients.size)
                    .toString()
            )
        }
        if (method == "GET" && path == "/api/bulk/status") {
            val st = container.bulkSmsManager.sendState.value
            val resultsArr = JSONArray()
            st.results.takeLast(100).forEach { r ->
                resultsArr.put(
                    JSONObject()
                        .put("rowIndex", r.rowIndex)
                        .put("phoneNumber", r.phoneNumber)
                        .put("success", r.success)
                        .put("error", r.error ?: "")
                )
            }
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("isRunning", st.isRunning)
                    .put("activeCampaignId", st.activeCampaignId ?: -1L)
                    .put("totalCount", st.totalCount)
                    .put("processedCount", st.processedCount)
                    .put("sentCount", st.sentCount)
                    .put("failedCount", st.failedCount)
                    .put("progress", st.progress.toDouble())
                    .put("currentPhone", st.currentPhone)
                    .put("lastMessage", st.lastMessage ?: "")
                    .put("results", resultsArr)
                    .toString()
            )
        }
        if (method == "POST" && path == "/api/bulk/stop") {
            container.bulkSmsManager.cancelSending()
            return HttpResponse.json(200, okJson())
        }
        if (method == "POST" && path == "/api/bulk/clear") {
            val b = parseJson(req.body)
            container.bulkSmsManager.clearResults()
            if (b.optBoolean("clearTable", false)) {
                container.bulkSmsManager.setLoadedTable(null)
            }
            return HttpResponse.json(200, okJson())
        }

        // Bulk SMS Campaign Reports & Retry Results
        if (method == "GET" && path == "/api/bulk/campaigns") {
            val summaries = container.bulkSmsManager.getCampaignSummariesOnce()
            val arr = JSONArray()
            summaries.forEach { c ->
                arr.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("title", c.title)
                        .put("sourceType", c.sourceType)
                        .put("sourceLabel", c.sourceLabel)
                        .put("templateText", c.templateText)
                        .put("delayMs", c.delayMs)
                        .put("retryEnabled", c.retryEnabled)
                        .put("retryIntervalSeconds", c.retryIntervalSeconds)
                        .put("maxRetries", c.maxRetries)
                        .put("totalCount", c.totalCount)
                        .put("status", c.status)
                        .put("startedAtMs", c.startedAtMs)
                        .put("finishedAtMs", c.finishedAtMs)
                        .put("deliveredCount", c.deliveredCount)
                        .put("sentCount", c.sentCount)
                        .put("retryingCount", c.retryingCount)
                        .put("failedCount", c.failedCount)
                        .put("pendingCount", c.pendingCount)
                        .put("retriedItemCount", c.retriedItemCount)
                )
            }
            return HttpResponse.json(200, JSONObject().put("campaigns", arr).toString())
        }
        Regex("""^/api/bulk/campaigns/(\d+)/retry-failed$""").matchEntire(path)?.let { m ->
            if (method == "POST") {
                val campaignId = m.groupValues[1].toLong()
                if (container.bulkSmsManager.sendState.value.isRunning) {
                    return HttpResponse.json(409, errorJson("Another bulk send is currently running."))
                }
                val isPersian = settingsRepo.getCurrentSettings().language.resolveIsPersian()
                val retriedOk = container.bulkSmsManager.retryFailedInCampaign(campaignId, isPersian)
                return HttpResponse.json(200, JSONObject().put("ok", true).put("sentCount", retriedOk).toString())
            }
        }
        Regex("""^/api/bulk/campaigns/(\d+)/export$""").matchEntire(path)?.let { m ->
            if (method == "GET") {
                val campaignId = m.groupValues[1].toLong()
                val format = req.queryParams["format"].orEmpty()
                val asCsv = format.equals("CSV", ignoreCase = true)
                val isPersian = settingsRepo.getCurrentSettings().language.resolveIsPersian()
                val content = container.bulkSmsManager.exportCampaignReport(campaignId, asCsv, isPersian)
                if (content.isEmpty()) {
                    return HttpResponse.json(404, errorJson("Campaign report not found"))
                }
                val ext = if (asCsv) "csv" else "txt"
                val fileName = "bulk_report_${campaignId}.$ext"
                val headers = mapOf(
                    "Cache-Control" to "no-store",
                    "X-Content-Type-Options" to "nosniff",
                    "Content-Disposition" to "attachment; filename=\"$fileName\""
                )
                return HttpResponse(
                    statusCode = 200,
                    statusText = "OK",
                    contentType = if (asCsv) "text/csv; charset=utf-8" else "text/plain; charset=utf-8",
                    bodyBytes = content.toByteArray(Charsets.UTF_8),
                    extraHeaders = headers
                )
            }
        }
        Regex("""^/api/bulk/campaigns/(\d+)$""").matchEntire(path)?.let { m ->
            val campaignId = m.groupValues[1].toLong()
            if (method == "GET") {
                val campaign = container.bulkSmsManager.getCampaignById(campaignId)
                    ?: return HttpResponse.json(404, errorJson("Campaign not found"))
                val items = container.bulkSmsManager.getCampaignItemsOnce(campaignId)
                val itemsArr = JSONArray()
                items.forEach { item ->
                    val logArr = JSONArray()
                    BulkAttemptLogCodec.decode(item.attemptsLogJson).forEach { e ->
                        logArr.put(
                            JSONObject()
                                .put("attempt", e.attempt)
                                .put("status", e.status)
                                .put("error", e.error)
                                .put("atMs", e.atMs)
                        )
                    }
                    itemsArr.put(
                        JSONObject()
                            .put("id", item.id)
                            .put("rowIndex", item.rowIndex)
                            .put("phoneNumber", item.phoneNumber)
                            .put("messageBody", item.messageBody)
                            .put("status", item.status)
                            .put("attemptCount", item.attemptCount)
                            .put("maxRetries", item.maxRetries)
                            .put("retryIntervalSeconds", item.retryIntervalSeconds)
                            .put("nextRetryAtMs", item.nextRetryAtMs)
                            .put("lastError", item.lastError)
                            .put("attemptsLog", logArr)
                            .put("updatedAtMs", item.updatedAtMs)
                    )
                }
                val campJson = JSONObject()
                    .put("id", campaign.id)
                    .put("title", campaign.title)
                    .put("sourceType", campaign.sourceType)
                    .put("sourceLabel", campaign.sourceLabel)
                    .put("templateText", campaign.templateText)
                    .put("delayMs", campaign.delayMs)
                    .put("retryEnabled", campaign.retryEnabled)
                    .put("retryIntervalSeconds", campaign.retryIntervalSeconds)
                    .put("maxRetries", campaign.maxRetries)
                    .put("totalCount", campaign.totalCount)
                    .put("status", campaign.status)
                    .put("startedAtMs", campaign.startedAtMs)
                    .put("finishedAtMs", campaign.finishedAtMs)
                return HttpResponse.json(
                    200,
                    JSONObject().put("campaign", campJson).put("items", itemsArr).toString()
                )
            }
            if (method == "DELETE") {
                container.bulkSmsManager.deleteCampaign(campaignId)
                return HttpResponse.json(200, okJson())
            }
        }

        // Reply Watches
        if (method == "GET" && path == "/api/reply-watches") {
            val s = settingsRepo.getCurrentSettings()
            val arr = JSONArray()
            s.replyWatches.forEach { w ->
                arr.put(
                    JSONObject()
                        .put("threadId", w.threadId)
                        .put("address", w.address)
                        .put("displayName", w.displayName)
                        .put("hasReceivedReply", w.hasReceivedReply)
                        .put("lastReplyBody", w.lastReplyBody)
                        .put("alertCount", w.alertCount)
                )
            }
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("intervalMinutes", s.replyWatchIntervalMinutes)
                    .put("watches", arr)
                    .toString()
            )
        }
        if (method == "POST" && path == "/api/reply-watches/toggle") {
            val b = parseJson(req.body)
            val threadId = b.optLong("threadId", 0L)
            val address = b.optString("address", "").trim()
            val displayName = b.optString("displayName", address).trim()
            if (address.isEmpty()) return HttpResponse.json(400, errorJson("Address required"))
            val enabled = container.replyWatchManager.toggleWatch(threadId, address, displayName)
            return HttpResponse.json(200, JSONObject().put("ok", true).put("enabled", enabled).toString())
        }
        Regex("""^/api/reply-watches/(\d+)$""").matchEntire(path)?.let { m ->
            if (method == "DELETE") {
                container.replyWatchManager.stopWatch(m.groupValues[1].toLong())
                return HttpResponse.json(200, okJson())
            }
        }

        // Muted SMS Senders
        if (method == "GET" && path == "/api/muted-senders") {
            val s = settingsRepo.getCurrentSettings()
            val arr = JSONArray()
            s.mutedSmsSenders.forEach { m ->
                arr.put(
                    JSONObject()
                        .put("threadId", m.threadId)
                        .put("address", m.address)
                        .put("displayName", m.displayName)
                        .put("mutedAtMs", m.mutedAtMs)
                )
            }
            return HttpResponse.json(200, JSONObject().put("mutedSenders", arr).toString())
        }
        if (method == "POST" && path == "/api/muted-senders/toggle") {
            val b = parseJson(req.body)
            val threadId = b.optLong("threadId", 0L)
            val address = b.optString("address", "").trim()
            val displayName = b.optString("displayName", address).trim().ifEmpty { address }
            if (address.isEmpty() && threadId <= 0L) {
                return HttpResponse.json(400, errorJson("Address or threadId required"))
            }
            val muted = settingsRepo.toggleMutedSender(threadId, address, displayName)
            return HttpResponse.json(200, JSONObject().put("ok", true).put("muted", muted).toString())
        }
        Regex("""^/api/muted-senders/(\d+)$""").matchEntire(path)?.let { m ->
            if (method == "DELETE") {
                val targetId = m.groupValues[1].toLong()
                val cur = settingsRepo.getCurrentSettings().mutedSmsSenders
                settingsRepo.saveMutedSmsSenders(cur.filterNot { it.threadId == targetId })
                return HttpResponse.json(200, okJson())
            }
        }

        // Scheduled SMS
        if (method == "GET" && path == "/api/scheduled") {
            val s = settingsRepo.getCurrentSettings()
            val arr = JSONArray()
            s.scheduledSmsList.forEach { item ->
                arr.put(
                    JSONObject()
                        .put("id", item.id)
                        .put("threadId", item.threadId)
                        .put("address", item.address)
                        .put("displayName", item.displayName)
                        .put("body", item.body)
                        .put("scheduledAtMs", item.scheduledAtMs)
                        .put("status", item.status.name)
                )
            }
            return HttpResponse.json(200, JSONObject().put("items", arr).toString())
        }
        if (method == "POST" && path == "/api/scheduled") {
            val b = parseJson(req.body)
            val address = b.optString("address", "").trim()
            val displayName = b.optString("displayName", address).trim()
            val body = b.optString("body", "").trim()
            val scheduledAtMs = b.optLong("scheduledAtMs", 0L)
            val threadId = b.optLong("threadId", 0L)
            if (address.isEmpty() || body.isEmpty() || scheduledAtMs <= System.currentTimeMillis()) {
                return HttpResponse.json(400, errorJson("Provide address, message body, and a future timestamp."))
            }
            val item = container.scheduledSmsManager.scheduleSms(threadId, address, displayName, body, scheduledAtMs)
            return HttpResponse.json(201, JSONObject().put("ok", true).put("id", item.id).toString())
        }
        Regex("""^/api/scheduled/(\d+)/send-now$""").matchEntire(path)?.let { m ->
            if (method == "POST") {
                val res = container.scheduledSmsManager.sendNow(m.groupValues[1].toLong())
                return res.fold(
                    onSuccess = { HttpResponse.json(200, okJson()) },
                    onFailure = { HttpResponse.json(500, errorJson(it.localizedMessage ?: "Send failed")) }
                )
            }
        }
        Regex("""^/api/scheduled/(\d+)/cancel$""").matchEntire(path)?.let { m ->
            if (method == "POST") {
                container.scheduledSmsManager.cancelScheduled(m.groupValues[1].toLong())
                return HttpResponse.json(200, okJson())
            }
        }
        Regex("""^/api/scheduled/(\d+)$""").matchEntire(path)?.let { m ->
            if (method == "DELETE") {
                container.scheduledSmsManager.deleteScheduled(m.groupValues[1].toLong())
                return HttpResponse.json(200, okJson())
            }
        }

        // Topic categorization CRUD & batch AI scan
        if (method == "GET" && path == "/api/categories") {
            val cats = container.smsCategorizationManager.getCategoriesWithCounts()
            val arr = JSONArray()
            cats.forEach { c ->
                arr.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("name", c.name)
                        .put("description", c.description)
                        .put("isAiCreated", c.isAiCreated)
                        .put("messageCount", c.messageCount)
                )
            }
            return HttpResponse.json(200, JSONObject().put("categories", arr).toString())
        }
        if (method == "POST" && path == "/api/categories") {
            val b = parseJson(req.body)
            val name = b.optString("name", "").trim()
            val desc = b.optString("description", "").trim()
            if (name.isEmpty()) return HttpResponse.json(400, errorJson("Category name is required."))
            val id = container.smsCategorizationManager.createCategory(name, desc, isAiCreated = false)
            return HttpResponse.json(201, JSONObject().put("ok", true).put("id", id).toString())
        }
        if (method == "GET" && path == "/api/categories/messages") {
            val categoryId = req.queryParams["categoryId"]?.toLongOrNull()?.takeIf { it > 0L }
            val rows = container.smsCategorizationManager.getCategorizedMessages(categoryId, limit = 500)
            val arr = JSONArray()
            rows.forEach { r ->
                arr.put(
                    JSONObject()
                        .put("smsId", r.smsId)
                        .put("threadId", r.threadId)
                        .put("address", r.address)
                        .put("displayName", r.contactName?.takeIf { it.isNotBlank() } ?: r.address)
                        .put("body", r.body)
                        .put("timestamp", r.timestamp)
                        .put("isOutgoing", r.isOutgoing)
                        .put("categoryId", r.categoryId)
                        .put("categoryName", r.categoryName)
                        .put("isAiAssigned", r.isAiAssigned)
                        .put("reason", r.reason)
                )
            }
            return HttpResponse.json(200, JSONObject().put("messages", arr).toString())
        }
        if (method == "POST" && path == "/api/categories/scan") {
            val b = parseJson(req.body)
            val now = System.currentTimeMillis()
            val startMs = b.optLong("startMs", 0L).coerceAtLeast(0L)
            val endMs = b.optLong("endMs", now).takeIf { it > 0L } ?: now
            val reclassify = b.optBoolean("reclassifyExisting", false)
            container.smsCategorizationManager.startBatchCategorization(
                startMs = startMs,
                endMs = endMs,
                reclassifyExisting = reclassify
            )
            return HttpResponse.json(200, okJson())
        }
        if (method == "POST" && path == "/api/categories/scan/stop") {
            container.smsCategorizationManager.cancelBatchCategorization()
            return HttpResponse.json(200, okJson())
        }
        if (method == "GET" && path == "/api/categories/scan/status") {
            val st = container.smsCategorizationManager.batchState.value
            return HttpResponse.json(
                200,
                JSONObject()
                    .put("isRunning", st.isRunning)
                    .put("totalCount", st.totalCount)
                    .put("processedCount", st.processedCount)
                    .put("assignedCount", st.assignedCount)
                    .put("skippedCount", st.skippedCount)
                    .put("errorCount", st.errorCount)
                    .put("progress", st.progress.toDouble())
                    .put("lastMessage", st.lastMessage ?: "")
                    .toString()
            )
        }
        Regex("""^/api/categories/(\d+)$""").matchEntire(path)?.let { m ->
            val categoryId = m.groupValues[1].toLong()
            if (method == "PUT") {
                val b = parseJson(req.body)
                val name = b.optString("name", "").trim()
                val desc = if (b.has("description")) b.optString("description", "").trim() else null
                if (name.isEmpty()) return HttpResponse.json(400, errorJson("Category name is required."))
                val updated = container.smsCategorizationManager.renameCategory(categoryId, name, desc)
                return if (updated) HttpResponse.json(200, okJson())
                else HttpResponse.json(404, errorJson("Category not found"))
            }
            if (method == "DELETE") {
                container.smsCategorizationManager.deleteCategory(categoryId)
                return HttpResponse.json(200, okJson())
            }
        }
        Regex("""^/api/messages/(\d+)/category$""").matchEntire(path)?.let { m ->
            if (method == "POST") {
                val smsId = m.groupValues[1].toLong()
                val b = parseJson(req.body)
                if (b.optBoolean("remove", false)) {
                    container.smsCategorizationManager.removeAssignment(smsId)
                    return HttpResponse.json(200, okJson())
                }
                var categoryId = b.optLong("categoryId", -1L)
                val categoryName = b.optString("categoryName", "").trim()
                if (categoryId <= 0L && categoryName.isNotEmpty()) {
                    categoryId = container.smsCategorizationManager.createCategory(categoryName, "", isAiCreated = false)
                }
                if (categoryId <= 0L) {
                    return HttpResponse.json(400, errorJson("Provide categoryId, categoryName, or remove: true."))
                }
                container.smsCategorizationManager.assignMessageToCategory(
                    smsId = smsId,
                    categoryId = categoryId,
                    isAiAssigned = false,
                    reason = b.optString("reason", "").trim()
                )
                return HttpResponse.json(200, JSONObject().put("ok", true).put("categoryId", categoryId).toString())
            }
        }

        // Safe settings (never exposes raw API keys, OAuth tokens, or PIN)
        if (method == "GET" && path == "/api/settings") {
            val s = settingsRepo.getCurrentSettings()
            return HttpResponse.json(200, buildSafeSettingsJson(s).toString())
        }
        if (method == "POST" && path == "/api/settings") {
            val b = parseJson(req.body)
            val current = settingsRepo.getCurrentSettings()
            if (b.has("language")) {
                runCatching { AppLanguage.valueOf(b.getString("language")) }
                    .onSuccess { settingsRepo.setLanguage(it) }
            }
            if (b.has("calendarPreference")) {
                runCatching { CalendarPreference.valueOf(b.getString("calendarPreference")) }
                    .onSuccess { settingsRepo.setCalendarPreference(it) }
            }
            if (b.has("themeMode")) {
                runCatching { ThemeMode.valueOf(b.getString("themeMode")) }
                    .onSuccess { settingsRepo.setThemeMode(it) }
            }
            if (b.has("dynamicColor")) settingsRepo.setDynamicColor(b.optBoolean("dynamicColor"))
            if (b.has("smsSortOrder")) {
                runCatching { SmsSortOrder.valueOf(b.getString("smsSortOrder")) }
                    .onSuccess { settingsRepo.setSmsSortOrder(it) }
            }
            if (b.has("autoCopyOtp")) settingsRepo.setAutoCopyOtp(b.optBoolean("autoCopyOtp"))
            if (b.has("captureNotifications")) settingsRepo.setCaptureNotifications(b.optBoolean("captureNotifications"))
            if (b.has("smsNotificationsEnabled")) settingsRepo.setSmsNotificationsEnabled(b.optBoolean("smsNotificationsEnabled"))
            if (b.has("showNotificationPreviewText")) settingsRepo.setShowNotificationPreviewText(b.optBoolean("showNotificationPreviewText"))
            if (b.has("notificationVibrate")) settingsRepo.setNotificationVibrate(b.optBoolean("notificationVibrate"))
            if (b.has("blockedNotificationPackages")) {
                val arr = b.optJSONArray("blockedNotificationPackages")
                if (arr != null) {
                    val set = buildSet {
                        for (i in 0 until arr.length()) {
                            val v = arr.optString(i).trim()
                            if (v.isNotEmpty()) add(v)
                        }
                    }
                    settingsRepo.saveBlockedNotificationPackages(set)
                }
            }
            if (b.has("blockedNotificationKeywords")) {
                val arr = b.optJSONArray("blockedNotificationKeywords")
                if (arr != null) {
                    val set = buildSet {
                        for (i in 0 until arr.length()) {
                            val v = arr.optString(i).trim()
                            if (v.isNotEmpty()) add(v)
                        }
                    }
                    settingsRepo.saveBlockedNotificationKeywords(set)
                }
            }
            if (b.has("replyWatchIntervalMinutes")) {
                settingsRepo.setReplyWatchIntervalMinutes(b.optInt("replyWatchIntervalMinutes", current.replyWatchIntervalMinutes))
            }
            if (b.has("replyWatchVibrate")) settingsRepo.setReplyWatchVibrate(b.optBoolean("replyWatchVibrate"))
            if (b.has("smsAutoRetryEnabled") || b.has("smsRetryIntervalSeconds") || b.has("smsMaxRetries")) {
                val enabled = if (b.has("smsAutoRetryEnabled")) b.optBoolean("smsAutoRetryEnabled") else current.smsAutoRetryEnabled
                val intervalSec = if (b.has("smsRetryIntervalSeconds")) {
                    b.optInt("smsRetryIntervalSeconds", current.smsRetryIntervalSeconds).coerceIn(5, 86_400)
                } else current.smsRetryIntervalSeconds
                val maxRetries = if (b.has("smsMaxRetries")) {
                    b.optInt("smsMaxRetries", current.smsMaxRetries).coerceIn(0, 10)
                } else current.smsMaxRetries
                settingsRepo.setSmsAutoRetrySettings(enabled, intervalSec, maxRetries)
                if (enabled) {
                    container.smsRetryManager.scheduleNextAlarm()
                } else {
                    SmsRetryScheduler.cancel(context)
                }
            }
            if (b.optBoolean("resetQuickReplies", false)) {
                settingsRepo.resetQuickReplyTemplates()
            } else if (b.has("quickReplies")) {
                val arr = b.optJSONArray("quickReplies")
                if (arr != null) {
                    val list = buildList {
                        for (i in 0 until arr.length()) add(arr.optString(i))
                    }
                    settingsRepo.saveQuickReplyTemplates(list)
                }
            }
            // Cloud AI (write-only API key update; blank leaves existing key intact)
            if (b.has("aiProviderType") || b.has("aiBaseUrl") || b.has("aiModelName") ||
                b.has("aiApiKey") || b.has("aiContextLimitTokens") || b.optBoolean("clearAiApiKey", false)
            ) {
                val provider = if (b.has("aiProviderType")) {
                    runCatching { AiProviderType.valueOf(b.getString("aiProviderType")) }.getOrDefault(current.aiProviderType)
                } else current.aiProviderType
                val baseUrl = if (b.has("aiBaseUrl")) b.optString("aiBaseUrl", "").trim() else current.aiBaseUrl
                val modelName = if (b.has("aiModelName")) b.optString("aiModelName", "").trim() else current.aiModelName
                val ctxTokens = if (b.has("aiContextLimitTokens")) b.optInt("aiContextLimitTokens", current.aiContextLimitTokens) else current.aiContextLimitTokens
                val newKeyRaw = if (b.has("aiApiKey")) b.optString("aiApiKey", "").trim() else ""
                val resolvedKey = when {
                    b.optBoolean("clearAiApiKey", false) -> ""
                    newKeyRaw.isNotEmpty() -> newKeyRaw
                    else -> current.aiApiKey
                }
                settingsRepo.saveAiConfig(
                    provider = provider,
                    baseUrl = baseUrl,
                    modelName = modelName,
                    apiKey = resolvedKey,
                    contextLimitTokens = ctxTokens
                )
            }
            if (b.has("aiMaxOutputTokens")) {
                settingsRepo.saveAiCapabilities(
                    supportsFileUpload = current.aiSupportsFileUpload,
                    supportsImageInput = current.aiSupportsImageInput,
                    supportsSystemPrompt = current.aiSupportsSystemPrompt,
                    supportsTemperature = current.aiSupportsTemperature,
                    supportsJsonMode = current.aiSupportsJsonMode,
                    maxOutputTokens = b.optInt("aiMaxOutputTokens", current.aiMaxOutputTokens),
                    detectedContextLimit = null,
                    detail = current.aiCapabilitiesDetail
                )
            }
            if (b.has("localAiMode")) {
                runCatching { LocalAiMode.valueOf(b.getString("localAiMode")) }
                    .onSuccess { settingsRepo.setLocalAiMode(it) }
            }
            if (b.has("localAiIdleOffloadMinutes")) {
                val mins = b.optInt("localAiIdleOffloadMinutes", 5).coerceIn(0, 120)
                settingsRepo.setLocalAiIdleOffloadMinutes(mins)
                container.localLlmRunner.setIdleOffloadMinutes(mins)
            }
            if (b.has("selectedLocalModelId")) {
                val reqModelId = b.optString("selectedLocalModelId", "").trim()
                if (reqModelId.isEmpty() || current.installedLocalModels.any { it.modelId == reqModelId }) {
                    settingsRepo.setSelectedLocalModelId(reqModelId)
                }
            }
            if (b.has("aiAutoCategorizeEnabled")) settingsRepo.setAiAutoCategorizeEnabled(b.optBoolean("aiAutoCategorizeEnabled"))
            if (b.has("aiAutoCategorizeOnIncoming")) settingsRepo.setAiAutoCategorizeOnIncoming(b.optBoolean("aiAutoCategorizeOnIncoming"))
            if (b.optBoolean("resetAiCategorizePrompt", false)) {
                settingsRepo.resetAiCategorizePrompt()
            } else if (b.has("aiCategorizePrompt")) {
                settingsRepo.setAiCategorizePrompt(b.optString("aiCategorizePrompt", ""))
            }
            if (b.has("backupIncludeSms") || b.has("backupIncludeNotifications")) {
                settingsRepo.setBackupScope(
                    includeSms = if (b.has("backupIncludeSms")) b.optBoolean("backupIncludeSms") else current.backupIncludeSms,
                    includeNotifications = if (b.has("backupIncludeNotifications")) b.optBoolean("backupIncludeNotifications") else current.backupIncludeNotifications
                )
            }
            if (b.has("backupSyncMode")) {
                runCatching { BackupSyncMode.valueOf(b.getString("backupSyncMode")) }
                    .onSuccess { settingsRepo.setBackupSyncMode(it) }
            }
            return HttpResponse.json(200, buildSafeSettingsJson(settingsRepo.getCurrentSettings()).toString())
        }

        return HttpResponse.json(404, errorJson("Endpoint not found: $method $path"))
    }

    private suspend fun handleAiAsk(req: HttpRequest): HttpResponse {
        val b = parseJson(req.body)
        val question = b.optString("question", "").trim()
        if (question.isEmpty()) return HttpResponse.json(400, errorJson("Question cannot be empty."))

        val s = settingsRepo.getCurrentSettings()
        if (!s.isAiConfigured) {
            return HttpResponse.json(400, errorJson("AI is not configured yet. Configure a Cloud API or Local Model in Android Settings."))
        }

        val isPersian = s.language.resolveIsPersian()
        val requestedTopicId = b.optLong("topicId", 0L)
        val threadId = b.optLong("threadId", 0L).takeIf { it > 0L }
        val includeNotifs = b.optBoolean("includeNotifications", true)
        val now = System.currentTimeMillis()
        val startMs = b.optLong("startMs", now - 7L * 86_400_000L)

        val topicId = if (requestedTopicId > 0L && aiTopicDao.getTopicById(requestedTopicId) != null) {
            requestedTopicId
        } else {
            aiTopicDao.insertTopic(
                AiTopicEntity(
                    title = question.take(48),
                    createdAt = now,
                    updatedAt = now,
                    contextMode = AiContextMode.SMART_AUTO.name,
                    selectedThreadId = threadId,
                    originScreen = "WEB"
                )
            )
        }

        val strings = if (isPersian) persianStrings() else englishStrings()
        val prior = aiTopicDao.getMessagesForTopicOnce(topicId)
        val xmlPrompt: String
        val smsCount: Int
        val notifCount: Int
        if (threadId != null) {
            val built = container.xmlArchiveBuilder.buildStructuredXmlPromptForSource(
                userQuestion = question,
                source = AiChatContextSource.SELECTED_SMS_THREAD,
                selectedThreadId = threadId,
                selectedThreadLabel = "Thread #$threadId",
                selectedAppPackage = null,
                selectedAppLabel = null,
                preset = ArchiveRangePreset.CUSTOM,
                customStartMs = startMs,
                customEndMs = now,
                maxItems = 60,
                isPersian = isPersian,
                strings = strings,
                smartContextBudget = true,
                contextLimitTokens = s.aiContextLimitTokens
            )
            xmlPrompt = built.xmlPrompt
            smsCount = built.smsCount
            notifCount = built.notificationCount
        } else {
            val built = container.xmlArchiveBuilder.buildContextForAi(
                question = question,
                contextMode = AiContextMode.SMART_AUTO,
                preset = ArchiveRangePreset.CUSTOM,
                customStartMs = startMs,
                customEndMs = now,
                maxItems = 60,
                includeSms = true,
                includeNotifications = includeNotifs,
                isPersian = isPersian,
                strings = strings,
                contextLimitTokens = s.aiContextLimitTokens
            )
            xmlPrompt = built.xmlContent
            smsCount = built.smsCount
            notifCount = built.notificationCount
        }
        aiTopicDao.insertChatMessage(
            AiChatMessageEntity(
                topicId = topicId,
                role = "USER",
                text = question,
                xmlSummaryLabel = "Web $smsCount SMS / $notifCount Alerts",
                xmlContent = xmlPrompt,
                timestamp = now
            )
        )

        val result = container.aiSearchClient.askWithSearchContext(
            settings = s,
            userQuestion = question,
            contextPayload = xmlPrompt,
            contextMode = AiContextMode.COMPACT_TEXT,
            priorHistory = prior.takeLast(8),
            isPersian = isPersian
        )

        return result.fold(
            onSuccess = { parsed ->
                val replyText = parsed.answer.ifBlank { parsed.summary }
                val refs = parsed.matches.joinToString(",") { it.refId }
                aiTopicDao.insertChatMessage(
                    AiChatMessageEntity(
                        topicId = topicId,
                        role = "ASSISTANT",
                        text = replyText,
                        matchedRefsCsv = refs,
                        timestamp = System.currentTimeMillis()
                    )
                )
                aiTopicDao.getTopicById(topicId)?.let { t ->
                    aiTopicDao.updateTopic(t.copy(updatedAt = System.currentTimeMillis()))
                }
                val refsArr = JSONArray().apply {
                    parsed.matches.forEach { m ->
                        put(
                            JSONObject()
                                .put("refId", m.refId)
                                .put("snippet", m.snippet)
                                .put("reason", m.relevanceReason)
                        )
                    }
                }
                HttpResponse.json(
                    200,
                    JSONObject()
                        .put("ok", true)
                        .put("topicId", topicId)
                        .put("answer", replyText)
                        .put("summary", parsed.summary)
                        .put("matches", refsArr)
                        .toString()
                )
            },
            onFailure = { err ->
                val msg = err.localizedMessage ?: "AI request failed"
                aiTopicDao.insertChatMessage(
                    AiChatMessageEntity(
                        topicId = topicId,
                        role = "ASSISTANT",
                        text = msg,
                        isError = true,
                        timestamp = System.currentTimeMillis()
                    )
                )
                HttpResponse.json(500, errorJson(msg))
            }
        )
    }

    private fun buildBulkRecipientsFromRequest(b: JSONObject): List<BulkSmsRecipient> {
        val useTextList = b.optBoolean("useTextList", false)
        val template = b.optString("template", "").trim()
        val deduplicate = b.optBoolean("deduplicate", true)
        if (template.isEmpty()) return emptyList()
        return if (useTextList) {
            val rawPhones = mutableListOf<String>()
            val arr = b.optJSONArray("phones")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i, "").trim()
                    if (v.isNotEmpty()) rawPhones.add(v)
                }
            }
            val rawText = b.optString("rawText", "")
            val parsed = if (rawPhones.isNotEmpty()) {
                if (deduplicate) rawPhones.mapNotNull { BulkSmsParser.sanitizePhoneNumber(it).takeIf(String::isNotEmpty) }.distinct()
                else rawPhones.mapNotNull { BulkSmsParser.sanitizePhoneNumber(it).takeIf(String::isNotEmpty) }
            } else {
                BulkSmsParser.parsePhoneList(rawText, deduplicate)
            }
            BulkSmsParser.buildRecipientsFromPhoneList(parsed, template)
        } else {
            val table = container.bulkSmsManager.loadedTable.value
                ?: throw IllegalArgumentException("No Excel or CSV file loaded yet.")
            val phoneCol = b.optInt("phoneColumnIndex", table.suggestedPhoneColumnIndex)
            BulkSmsParser.buildRecipientsFromTable(
                table = table,
                phoneColumnIndex = phoneCol,
                template = template,
                deduplicatePhones = deduplicate
            )
        }
    }

    private fun extractSafeHttpUrls(serialized: String, vararg extraTexts: CharSequence?): List<String> =
        LinkExtractor.parseSerializedUrls(serialized, *extraTexts)
            .filter { url ->
                val lower = url.lowercase()
                lower.startsWith("https://") || lower.startsWith("http://")
            }

    private fun telemetryToJson(t: com.example.core.telemetry.TelemetrySample): JSONObject =
        JSONObject()
            .put("ramUsedPercent", t.ramUsedPercent.toDouble())
            .put("ramUsedMb", t.ramUsedMb)
            .put("ramTotalMb", t.ramTotalMb)
            .put("appHeapUsedMb", t.appHeapUsedMb.toDouble())
            .put("cpuUsagePercent", t.cpuUsagePercent.toDouble())
            .put("temperatureCelsius", (t.temperatureCelsius ?: 0f).toDouble())
            .put("batteryPercent", t.batteryPercent ?: -1)

    private fun parseJson(raw: String): JSONObject =
        if (raw.isBlank()) JSONObject()
        else runCatching { JSONObject(raw) }.getOrElse { throw IllegalArgumentException("Invalid JSON body") }

    private fun okJson(): String = JSONObject().put("ok", true).toString()

    private fun errorJson(message: String): String = JSONObject().put("error", message).toString()

    companion object {
        internal fun buildSafeSettingsJson(s: AppSettings): JSONObject {
            val repliesArr = JSONArray().apply {
                s.resolvedQuickReplies(s.language.resolveIsPersian()).forEach { put(it) }
            }
            val blockedPkgs = JSONArray().apply { s.blockedNotificationPackages.forEach { put(it) } }
            val blockedKws = JSONArray().apply { s.blockedNotificationKeywords.forEach { put(it) } }
            val localModelsArr = JSONArray().apply {
                s.installedLocalModels.forEach { m ->
                    put(JSONObject().put("modelId", m.modelId).put("displayName", m.displayName))
                }
            }
            return JSONObject()
                .put("language", s.language.name)
                .put("calendarPreference", s.calendarPreference.name)
                .put("themeMode", s.themeMode.name)
                .put("dynamicColor", s.dynamicColor)
                .put("smsSortOrder", s.smsSortOrder.name)
                .put("autoCopyOtp", s.autoCopyOtp)
                .put("captureNotifications", s.captureNotifications)
                .put("smsNotificationsEnabled", s.smsNotificationsEnabled)
                .put("showNotificationPreviewText", s.showNotificationPreviewText)
                .put("notificationVibrate", s.notificationVibrate)
                .put("blockedNotificationPackages", blockedPkgs)
                .put("blockedNotificationKeywords", blockedKws)
                .put("replyWatchIntervalMinutes", s.replyWatchIntervalMinutes)
                .put("replyWatchVibrate", s.replyWatchVibrate)
                .put("smsAutoRetryEnabled", s.smsAutoRetryEnabled)
                .put("smsRetryIntervalSeconds", s.smsRetryIntervalSeconds)
                .put("smsMaxRetries", s.smsMaxRetries)
                .put("mutedSendersCount", s.mutedSmsSenders.size)
                .put("quickReplies", repliesArr)
                // Cloud AI: never expose raw API key
                .put("aiProviderType", s.aiProviderType.name)
                .put("aiBaseUrl", s.aiBaseUrl)
                .put("aiModelName", s.aiModelName)
                .put("aiContextLimitTokens", s.aiContextLimitTokens)
                .put("aiMaxOutputTokens", s.aiMaxOutputTokens)
                .put("aiApiKeyConfigured", s.aiApiKey.isNotBlank())
                // Local AI
                .put("localAiMode", s.localAiMode.name)
                .put("localAiIdleOffloadMinutes", s.localAiIdleOffloadMinutes)
                .put("selectedLocalModelId", s.selectedLocalModelId)
                .put("installedLocalModels", localModelsArr)
                // Topic Categorization
                .put("aiAutoCategorizeEnabled", s.aiAutoCategorizeEnabled)
                .put("aiAutoCategorizeOnIncoming", s.aiAutoCategorizeOnIncoming)
                .put("aiCategorizePrompt", s.aiCategorizePrompt.ifBlank { SettingsRepository.DEFAULT_CATEGORIZE_PROMPT })
                // Backup (never expose OAuth tokens)
                .put("backupIncludeSms", s.backupIncludeSms)
                .put("backupIncludeNotifications", s.backupIncludeNotifications)
                .put("backupSyncMode", s.backupSyncMode.name)
        }
    }
}
