package com.example.core.localization

import androidx.compose.runtime.staticCompositionLocalOf

interface AppStrings {
    val appName: String
    val tabMessages: String
    val tabSearch: String
    val tabNotifications: String
    val tabSettings: String
    val defaultSmsBannerTitle: String
    val defaultSmsBannerBody: String
    val setAsDefaultSms: String
    val smsPermissionsMissingTitle: String
    val smsPermissionsMissingBody: String
    val grantPermissions: String
    val smsRationaleTitle: String
    val smsRationaleBody: String
    val smsRationaleReadPoint: String
    val smsRationaleSendPoint: String
    val smsRationaleContactsPoint: String
    val smsPermissionDeniedTitle: String
    val smsPermissionDeniedBody: String
    val openAppPermissions: String
    val continueAction: String
    val sendSmsPermissionBanner: String
    val emptyThreadHint: String
    val syncSmsNow: String
    val syncing: String
    val newMessage: String
    val noConversationsTitle: String
    val noConversationsBody: String
    val typeMessageHint: String
    val send: String
    val unknownSender: String
    val statusSending: String
    val statusSent: String
    val statusDelivered: String
    val statusFailed: String
    val incoming: String
    val outgoing: String
    val saveContact: String
    val viewContact: String
    val deleteMessage: String
    val deleteThread: String
    val selectContactTitle: String
    val searchContactsOrNumberHint: String
    val startChatWithNumber: String
    val noContactsFound: String
    val searchModeLocal: String
    val searchModeAiTopics: String
    val searchPlaceholder: String
    val sortNewest: String
    val sortOldest: String
    val sortSenderAsc: String
    val filterAll: String
    val filterSmsOnly: String
    val filterNotificationsOnly: String
    val filterIncoming: String
    val filterOutgoing: String
    val filterDateRange: String
    val clearDateFilter: String
    val resultsCountLabel: String
    val noSearchResultsTitle: String
    val noSearchResultsBody: String
    val tapToOpenInThread: String
    val smsLabel: String
    val notificationLabel: String
    val aiTopicsTitle: String
    val newTopic: String
    val deleteTopic: String
    val noTopicsTitle: String
    val noTopicsBody: String
    val askAiHint: String
    val selectHistoryPromptTitle: String
    val selectHistoryPromptSubtitle: String
    val presetToday: String
    val presetTwoDays: String
    val presetThreeDays: String
    val presetOneWeek: String
    val presetTwoWeeks: String
    val presetOneMonth: String
    val presetOneYear: String
    val presetCustomRange: String
    val customStartDate: String
    val customEndDate: String
    val maxItemsLabel: String
    val includeSmsLabel: String
    val includeNotificationsLabel: String
    val matchedArchiveSummary: String
    val previewXml: String
    val sendToAiWithXml: String
    val xmlPreviewTitle: String
    val copyXml: String
    val copiedToClipboard: String
    val aiNotConfiguredTitle: String
    val aiNotConfiguredBody: String
    val openSettings: String
    val aiThinking: String
    val matchedReferencesTitle: String
    val changeScope: String
    val notificationsTitle: String
    val notifAccessDisabledTitle: String
    val notifAccessDisabledBody: String
    val enableNotifAccess: String
    val notifCapturePausedTitle: String
    val notifCapturePausedBody: String
    val clearAllNotifications: String
    val filterAppsHint: String
    val noNotificationsTitle: String
    val noNotificationsBody: String
    val settingsTitle: String
    val sectionLanguage: String
    val languageSystem: String
    val languageEnglish: String
    val languagePersian: String
    val calendarModeLabel: String
    val calendarAuto: String
    val calendarJalali: String
    val calendarGregorian: String
    val searchMessagesHint: String
    val closeSearch: String
    val sectionMessagingAndArchive: String
    val defaultSmsStatusActive: String
    val defaultSmsStatusInactive: String
    val captureNotificationsToggle: String
    val captureNotificationsSubtitle: String
    val systemNotificationAccess: String
    val sectionAiConfiguration: String
    val aiProviderLabel: String
    val providerOpenAiCompat: String
    val providerGeminiRest: String
    val providerCustom: String
    val aiBaseUrlLabel: String
    val aiModelLabel: String
    val aiApiKeyLabel: String
    val saveAiConfig: String
    val testAiConnection: String
    val aiConfigSaved: String
    val aiSetupHint: String
    val smartPasteConfig: String
    val smartPasteEmpty: String
    val smartPasteApplied: String
    val fetchModels: String
    val fetchedModelsLabel: String
    val clearAiConfig: String
    val aiConfigCleared: String
    val resolvedEndpointLabel: String
    val aiContextModeLabel: String
    val contextCompactText: String
    val contextKeywordPrefilter: String
    val contextInlineXml: String
    val contextNoUploadHint: String
    val aiSummaryLabel: String
    val aiMatchReasonPrefix: String
    val suggestedFollowUpsLabel: String
    val sectionGoogleDriveBackup: String
    val driveConnectButton: String
    val driveDisconnectButton: String
    val driveConnectedLabel: String
    val driveNotConnectedHint: String
    val backupScopeLabel: String
    val backupNowButton: String
    val refreshDriveBackups: String
    val restoreButton: String
    val exportLocalBackup: String
    val importLocalBackup: String
    val driveBackupsEmpty: String
    val lastBackupLabel: String
    val backupSyncModeLabel: String
    val backupModeManual: String
    val backupModeAutomatic: String
    val backupModeAutoSubtitle: String
    val backupModeManualSubtitle: String
    val tabAiChat: String
    val aiChatTitle: String
    val sourceSmsThread: String
    val sourceNotificationHistory: String
    val sourceCombinedArchive: String
    val notificationHistoryLabel: String
    val selectSmsThreadTitle: String
    val selectSmsThreadHint: String
    val noThreadSelected: String
    val allAppsFilter: String
    val autoXmlPromptBadge: String
    val askAiAboutThread: String
    val askAiAboutNotifications: String
    val quickSuggestSummarize: String
    val quickSuggestOtpAmounts: String
    val quickSuggestDates: String
    val quickSuggestNotifSummary: String
    val quickSuggestNotifFinance: String
    val aiChatEmptyTitle: String
    val aiChatEmptyBody: String
    val newChat: String
    val openAiChatScreen: String
    val sectionAppearance: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val dynamicColorToggle: String
    val dynamicColorSubtitle: String
    val sectionAbout: String
    val versionLabel: String
    val cancel: String
    val apply: String
    val confirm: String
    val back: String
    val yearLabel: String
    val monthLabel: String
    val dayLabel: String
    val copyMessage: String
    val copyLink: String
    val linksLabel: String
    val openLink: String
    val openNotificationApp: String
    val pinThread: String
    val unpinThread: String
    val pinnedThreadsBadge: String
    val pinMessage: String
    val unpinMessage: String
    val pinnedMessagesBanner: String
    val viewAllPinned: String
    val noPinnedMessages: String
    val jumpToMessage: String
    val dismissForToday: String
    val aiContextLimitLabel: String
    val aiCapabilitiesLabel: String
    val capabilityFileSupported: String
    val capabilityFileUnsupported: String
    val capabilityImageSupported: String
    val capabilityImageUnsupported: String
    val capabilityDetectedCtx: String
    val contextSmartAuto: String
    val contextSmartAutoDesc: String
    val smartFileUploadedBadge: String
    val smartBudgetLastNBadge: String
    val sectionNotificationSettings: String
    val incomingSmsNotifToggle: String
    val incomingSmsNotifSubtitle: String
    val notifPreviewTextToggle: String
    val notifPreviewTextSubtitle: String
    val notifVibrateToggle: String
    val smsRingtoneLabel: String
    val openSystemChannelSettings: String
    val ringtoneDefault: String
    val ringtoneSilent: String
    val driveTroubleshootingTitle: String
    val driveFallbackAccountButton: String
    val driveSha1Label: String
    val drivePackageLabel: String
    val driveCopyDiagInfo: String
    val driveCustomClientIdLabel: String
    val driveBrowserLoginButton: String
    val drivePasteTokenLabel: String
    val driveConnectWithTokenButton: String
    val driveDiagnosticsHint: String
    val tabArchive: String
    val archiveTitle: String
    val archiveFilterAll: String
    val archiveFilterSearches: String
    val archiveFilterAiChats: String
    val archiveSearchHint: String
    val saveSearchAction: String
    val searchSavedToast: String
    val recentSearchesLabel: String
    val savedAiChatsLabel: String
    val noArchiveItemsTitle: String
    val noArchiveItemsBody: String
    val clearSearchHistory: String
    val rerunSearch: String
    val continueAiChat: String
    val archivedResultsCountLabel: String
    val messagesCountLabel: String
    val matchedItemsBadge: String
    val originSearchTab: String
    val originSmsBar: String
    val originAiChatTab: String
    val originAiTopicsTab: String
    val archivedSnapshotNote: String
    val threadAiHistoryBanner: String
    val noThreadAiHistory: String
    val markAllAsRead: String
    val allMarkedAsRead: String
    val openArchiveButton: String
    val exportConversation: String
    val exportAsText: String
    val exportAsJson: String
    val exportCompletedToast: String
    val aiMaxOutputTokensLabel: String
    val capabilitySystemSupported: String
    val capabilitySystemUnsupported: String
    val capabilityTempSupported: String
    val capabilityTempUnsupported: String
    val capabilityJsonSupported: String
    val aiConstraintsAppliedNote: String
    val driveLoopbackPkceButton: String
    val driveLoopbackHint: String
    val quickRepliesTitle: String
    val manageQuickReplies: String
    val addQuickReply: String
    val quickReplyInputHint: String
    val resetDefaults: String
    val quickReplySentToast: String
    val toggleQuickReplies: String
    val openSourceApp: String
    val refreshNotifications: String
    val notificationOpenFailed: String
    val destinationAppLabel: String
    val copyAppId: String
    val statusRead: String
    val autoCopyOtpToggle: String
    val autoCopyOtpSubtitle: String
    val notifBlockListTitle: String
    val notifBlockListSubtitle: String
    val blockedAppsLabel: String
    val blockedKeywordsLabel: String
    val addBlockedAppHint: String
    val addBlockedKeywordHint: String
    val addButton: String
    val notifViewList: String
    val notifViewDashboard: String
    val notifTrendsTitle: String
    val notifTopSourcesTitle: String
    val notifRange7Days: String
    val notifRange30Days: String
    val notifRangeAllTime: String
    val categoryFinance: String
    val categorySocial: String
    val categoryMessaging: String
    val categoryShopping: String
    val categorySystem: String
    val categoryOther: String
    val categoryAll: String
    val senderFilterLabel: String
    val aiSummarizeButton: String
    val aiSummarizing: String
    val aiSummaryDialogTitle: String
    val phoneNumbersLabel: String
    val callNumber: String
    val copyToClipboard: String
    val privateJsonBackupTitle: String
    val privateJsonBackupSubtitle: String
    val createLocalJsonBackup: String
    val noLocalJsonBackups: String
    val restoreAction: String
    val deleteAction: String
    val swipeDeletedToast: String
    val swipeMarkedReadToast: String
    val notificationDetailTitle: String
    val waitForReplyTitle: String
    val waitForReplyEnable: String
    val waitForReplyStop: String
    val waitForReplyActiveBadge: String
    val waitForReplyReceivedBadge: String
    val waitForReplyBannerWaiting: String
    val waitForReplyBannerReceived: String
    val waitForReplyEnabledToast: String
    val waitForReplyStoppedToast: String
    val waitForReplySettingsSubtitle: String
    val waitForReplyIntervalLabel: String
    val waitForReplyMinutesUnit: String
    val waitForReplyVibrateToggle: String
    val waitForReplyTestAlertButton: String
    val waitForReplyActiveListTitle: String
    val waitForReplyNoActive: String
    val waitForReplyTestSentToast: String
    val sectionLocalAi: String
    val localAiSubtitle: String
    val localAiModeLabel: String
    val localAiModeFallback: String
    val localAiModeLocalOnly: String
    val localAiModeCloudOnly: String
    val localAiStorageKeepNote: String
    val pickModelFolderButton: String
    val importModelFileButton: String
    val scanDownloadsModelsButton: String
    val downloadModelButton: String
    val cancelDownloadButton: String
    val useModelButton: String
    val activeModelBadge: String
    val testLocalModelButton: String
    val persianBadgeLabel: String
    val keptAfterUninstallBadge: String
    val scheduleSmsTitle: String
    val scheduleSmsAction: String
    val scheduledSmsListTitle: String
    val noScheduledSms: String
    val scheduledSmsAddedToast: String
    val scheduledSmsCancelledToast: String
    val sendNowButton: String
    val pickDateButton: String
    val pickTimeButton: String
    val presetIn15Min: String
    val presetIn1Hour: String
    val presetIn3Hours: String
    val presetTomorrow9Am: String
    val statusPending: String
    val statusCancelled: String
    val stopGeneration: String
    val generationStoppedNotice: String
    val telemetryTitle: String
    val telemetryRamLabel: String
    val telemetryCpuLabel: String
    val telemetryTempLabel: String
    val telemetryBatteryLabel: String
    val telemetryThermalLabel: String
    val telemetryHeapLabel: String
    val telemetryExpand: String
    val telemetryCollapse: String
    val telemetryActiveLocalAi: String
    val localAiOffloadLabel: String
    val localAiOffloadDesc: String
    val localAiOffloadNever: String
    val localAiOffloadNowButton: String
    val localAiStateLoaded: String
    val localAiStateLoading: String
    val localAiStateOffloaded: String
    val localAiGrantDefaultFolderButton: String
    val localAiReinstallScanHint: String
    val defaultSmsRestrictedTitle: String
    val defaultSmsRestrictedBody: String
    val defaultSmsRestrictedStep1: String
    val defaultSmsRestrictedStep2: String
    val defaultSmsRestrictedStep3: String
    val defaultSmsRestrictedNote: String
    val defaultSmsHelpButton: String
    val openDefaultAppsSettings: String
    val retryAction: String
    val enableContactsOptionalButton: String
    val enableNotificationsOptionalButton: String
    val forwardMessage: String
    val forwardTitle: String
    val forwardSelectRecipient: String
    val forwardManualPhoneHint: String
    val forwardSendButton: String
    val forwardedToast: String
    val smsSortOrderLabel: String
    val smsSortUnreadFirst: String
    val smsSortNewestFirst: String
    val smsSortOldestFirst: String
    val smsSortNameAsc: String
    val filtersButton: String
    val clearAllFilters: String
    val filterUnreadOnly: String
    val filterWithLinks: String
    val notifActionMarkRead: String
    val notifActionReply: String
    val notifReplyHint: String
    val notifReplySent: String
    val notifReplyFailed: String
    val scrollToBottom: String
    val sectionWebHost: String
    val webHostSubtitle: String
    val webHostEnableToggle: String
    val webHostStatusRunning: String
    val webHostStatusStopped: String
    val webHostPortLabel: String
    val webHostPortError: String
    val webHostPinLabel: String
    val webHostPinHint: String
    val webHostRegeneratePin: String
    val webHostAllowLanToggle: String
    val webHostAllowLanSubtitle: String
    val webHostUrlLabel: String
    val webHostCopyUrl: String
    val webHostOpenBrowser: String
    val webHostUrlCopiedToast: String
    val webHostPinCopiedToast: String
    val webHostSecurityNote: String
    val webHostFutureNote: String
    val webHostStopAction: String
    val webHostNotificationTitle: String
    val webHostActiveConnections: String
    val copyPhoneNumber: String
    val phoneCopiedToast: String
    val dialerOpenFailed: String
    val tabCategories: String
    val categoriesTitle: String
    val sectionTopicCategorization: String
    val autoCategorizeToggle: String
    val autoCategorizeSubtitle: String
    val autoCategorizeIncomingToggle: String
    val categorizePromptLabel: String
    val resetPromptDefault: String
    val openCategoriesButton: String
    val scanMessagesButton: String
    val stopScanButton: String
    val scanRangeLabel: String
    val scanReclassifyToggle: String
    val scanAllTime: String
    val scanLast7Days: String
    val scanLast30Days: String
    val scanLast90Days: String
    val addCategoryButton: String
    val renameCategoryTitle: String
    val categoryNameHint: String
    val categoryDescHint: String
    val assignCategoryAction: String
    val removeCategoryAction: String
    val selectCategoryTitle: String
    val noCategoriesYetTitle: String
    val noCategoriesYetBody: String
    val aiBadgeLabel: String
    val manualBadgeLabel: String
    val uncategorizedLabel: String
    val categoryUpdatedToast: String
    val categoryDeletedToast: String
    val webHostLiveAlertsToggle: String
    val scrollToTop: String
    val bulkSmsTitle: String
    val bulkSmsModeText: String
    val bulkSmsModeFile: String
    val bulkSmsPhoneListHint: String
    val bulkSmsDeduplicateToggle: String
    val bulkSmsPickFileButton: String
    val bulkSmsFileHint: String
    val bulkSmsPhoneColumnLabel: String
    val bulkSmsPlaceholdersLabel: String
    val bulkSmsTemplateLabel: String
    val bulkSmsTemplateHint: String
    val bulkSmsPreviewTitle: String
    val bulkSmsDelayLabel: String
    val bulkSmsStartButton: String
    val bulkSmsStopButton: String
    val bulkSmsConfirmTitle: String
    val bulkSmsNoRecipients: String
    val bulkSmsRowsLoaded: String
    val bulkSmsColumnsLabel: String
    val bulkSmsClearFile: String
    val bulkSmsSentCount: String
    val bulkSmsFailedCount: String
    val bulkSmsResultsTitle: String
    val bulkSmsSendPermissionMissing: String
    val bulkSmsOffloadActionShort: String
    // Mute sender
    val muteSender: String
    val unmuteSender: String
    val senderMutedBadge: String
    val senderMutedToast: String
    val senderUnmutedToast: String
    val mutedSendersTitle: String
    val mutedSendersEmpty: String
    // FAB submenu
    val fabMenuNewSms: String
    val fabMenuBulkSms: String
    val fabMenuBulkReports: String
    val fabMenuClose: String
    // Bulk SMS updates (plain mode, custom delay, retry)
    val bulkSmsPlainMessageLabel: String
    val bulkSmsPlainMessageHint: String
    val bulkSmsPlainModeNote: String
    val bulkSmsCustomDelayLabel: String
    val bulkSmsCustomDelayHint: String
    val bulkSmsRetryTitle: String
    val bulkSmsRetryToggle: String
    val bulkSmsRetryIntervalSeconds: String
    val bulkSmsRetryMaxAttempts: String
    val bulkSmsReportsButton: String
    // Global SMS retry settings
    val smsRetrySectionTitle: String
    val smsRetryEnabledLabel: String
    val smsRetryIntervalLabel: String
    val smsRetryMaxLabel: String
    val smsRetryHint: String
    // Bulk Reports screen
    val bulkReportsTitle: String
    val bulkReportsEmpty: String
    val bulkReportsFilterAll: String
    val bulkReportsFilterDelivered: String
    val bulkReportsFilterSent: String
    val bulkReportsFilterRetrying: String
    val bulkReportsFilterFailed: String
    val bulkReportsRetryFailedNow: String
    val bulkReportsExportCsv: String
    val bulkReportsExportText: String
    val bulkReportsDelete: String
    val bulkReportsAttemptLog: String
    val bulkReportsAttemptsLabel: String
    val bulkReportsRetriedCount: String
    val bulkReportsViewReport: String
}

private object EnglishStrings : AppStrings {
    override val appName = "AI SMS Manager"
    override val tabMessages = "Messages"
    override val tabSearch = "Search"
    override val tabNotifications = "Alerts"
    override val tabSettings = "Settings"
    override val defaultSmsBannerTitle = "Set as Default SMS App"
    override val defaultSmsBannerBody = "Enable sending, receiving, and live delivery reports."
    override val setAsDefaultSms = "Set Default"
    override val smsPermissionsMissingTitle = "SMS Access Needed"
    override val smsPermissionsMissingBody = "Grant Read & Send SMS permissions to load your threads and send replies."
    override val grantPermissions = "Grant Access"
    override val smsRationaleTitle = "Why SMS Permissions Are Needed"
    override val smsRationaleBody = "AI SMS Manager asks only for core SMS permissions first. Contacts and Notifications are optional and can be enabled separately in Settings."
    override val smsRationaleReadPoint = "• Read & Receive SMS: Syncs your inbox into the local searchable database."
    override val smsRationaleSendPoint = "• Send SMS: Lets you compose and reply to messages directly with delivery reports."
    override val smsRationaleContactsPoint = "• Optional (in Settings): Contacts for sender names and Notifications for alerts."
    override val smsPermissionDeniedTitle = "SMS Permission Required"
    override val smsPermissionDeniedBody = "Read or Send SMS access is turned off in Android settings. Open App Settings to enable SMS permissions."
    override val openAppPermissions = "Open App Settings"
    override val continueAction = "Continue"
    override val sendSmsPermissionBanner = "Send SMS permission is required to send messages."
    override val emptyThreadHint = "No messages in this conversation yet. Write a message below to send an SMS."
    override val syncSmsNow = "Sync SMS"
    override val syncing = "Syncing..."
    override val newMessage = "New SMS"
    override val noConversationsTitle = "No SMS conversations yet"
    override val noConversationsBody = "Tap New SMS to start messaging or grant SMS permission to load your inbox."
    override val typeMessageHint = "Write an SMS..."
    override val send = "Send"
    override val unknownSender = "Unknown"
    override val statusSending = "Sending"
    override val statusSent = "Sent"
    override val statusDelivered = "Delivered"
    override val statusFailed = "Failed"
    override val incoming = "Incoming"
    override val outgoing = "Outgoing"
    override val saveContact = "Save Contact"
    override val viewContact = "Contact"
    override val deleteMessage = "Delete message"
    override val deleteThread = "Delete thread"
    override val selectContactTitle = "New Conversation"
    override val searchContactsOrNumberHint = "Search contacts or type phone number..."
    override val startChatWithNumber = "Message"
    override val noContactsFound = "No matching contacts found"
    override val searchModeLocal = "Local Search"
    override val searchModeAiTopics = "AI Chat Topics"
    override val searchPlaceholder = "Search full text of all SMS & notifications..."
    override val sortNewest = "Newest"
    override val sortOldest = "Oldest"
    override val sortSenderAsc = "Sender A–Z"
    override val filterAll = "All"
    override val filterSmsOnly = "SMS"
    override val filterNotificationsOnly = "Notifications"
    override val filterIncoming = "Incoming"
    override val filterOutgoing = "Outgoing"
    override val filterDateRange = "Date Range"
    override val clearDateFilter = "Clear Dates"
    override val resultsCountLabel = "results"
    override val noSearchResultsTitle = "No matching records"
    override val noSearchResultsBody = "Try another keyword or relax your source and date filters."
    override val tapToOpenInThread = "Open in sender thread"
    override val smsLabel = "SMS"
    override val notificationLabel = "Notification"
    override val aiTopicsTitle = "AI Search Topics"
    override val newTopic = "New Topic"
    override val deleteTopic = "Delete Topic"
    override val noTopicsTitle = "Start an isolated AI search topic"
    override val noTopicsBody = "Each topic keeps its own XML archive scope and chat history so questions never mix."
    override val askAiHint = "Ask AI about your messages & notifications..."
    override val selectHistoryPromptTitle = "Choose Archive History for AI"
    override val selectHistoryPromptSubtitle = "Select how far back to convert SMS & notifications into XML before sending."
    override val presetToday = "Today"
    override val presetTwoDays = "Last 2 Days"
    override val presetThreeDays = "Last 3 Days"
    override val presetOneWeek = "Last 1 Week"
    override val presetTwoWeeks = "Last 2 Weeks"
    override val presetOneMonth = "Last 1 Month"
    override val presetOneYear = "Last 1 Year"
    override val presetCustomRange = "Custom Range"
    override val customStartDate = "Start Date"
    override val customEndDate = "End Date"
    override val maxItemsLabel = "Max items in XML"
    override val includeSmsLabel = "Include SMS"
    override val includeNotificationsLabel = "Include Notifications"
    override val matchedArchiveSummary = "Archive ready"
    override val previewXml = "Preview XML"
    override val sendToAiWithXml = "Attach XML & Ask"
    override val xmlPreviewTitle = "Generated XML Archive"
    override val copyXml = "Copy XML"
    override val copiedToClipboard = "Copied to clipboard"
    override val aiNotConfiguredTitle = "Configure AI API First"
    override val aiNotConfiguredBody = "Set your API endpoint, model name, and API key in Settings to use AI search."
    override val openSettings = "Open Settings"
    override val aiThinking = "Analyzing XML archive..."
    override val matchedReferencesTitle = "Matched Messages & Alerts"
    override val changeScope = "Change Range"
    override val notificationsTitle = "Notification Archive"
    override val notifAccessDisabledTitle = "Notification Access Disabled"
    override val notifAccessDisabledBody = "Allow Notification Access in Android Settings to archive notifications in real time."
    override val enableNotifAccess = "Open Access Settings"
    override val notifCapturePausedTitle = "Archiving Paused in Settings"
    override val notifCapturePausedBody = "Turn on Notification Archiving in Settings to capture incoming notifications."
    override val clearAllNotifications = "Clear Archive"
    override val filterAppsHint = "Filter by app, title, or content..."
    override val noNotificationsTitle = "No archived notifications yet"
    override val noNotificationsBody = "Incoming notifications will appear here automatically once enabled."
    override val settingsTitle = "Settings"
    override val sectionLanguage = "Language & Calendar"
    override val languageSystem = "System Default"
    override val languageEnglish = "English (Gregorian)"
    override val languagePersian = "Persian / فارسی (Jalali)"
    override val calendarModeLabel = "Calendar Mode"
    override val calendarAuto = "Auto (Follow Language)"
    override val calendarJalali = "Jalali (Persian)"
    override val calendarGregorian = "Gregorian"
    override val searchMessagesHint = "Search SMS messages (FTS)..."
    override val closeSearch = "Close search"
    override val sectionMessagingAndArchive = "SMS & Notification Archive"
    override val defaultSmsStatusActive = "Active Default SMS App"
    override val defaultSmsStatusInactive = "Not Default SMS App (Tap to set)"
    override val captureNotificationsToggle = "Real-time Notification Archive"
    override val captureNotificationsSubtitle = "Save incoming notifications locally for search & AI XML export"
    override val systemNotificationAccess = "Android Notification Access"
    override val sectionAiConfiguration = "AI Search API Configuration"
    override val aiProviderLabel = "API Format"
    override val providerOpenAiCompat = "OpenAI Compatible"
    override val providerGeminiRest = "Gemini REST"
    override val providerCustom = "Custom OpenAI-Style"
    override val aiBaseUrlLabel = "Endpoint / Base URL"
    override val aiModelLabel = "Model ID"
    override val aiApiKeyLabel = "API Key (Encrypted on device)"
    override val saveAiConfig = "Save API Settings"
    override val testAiConnection = "Test Connection"
    override val aiConfigSaved = "AI settings saved securely"
    override val aiSetupHint = "For OpenAI-compatible gateways (e.g. .../v1/), select OpenAI Compatible, enter Base URL & API Key, then tap Fetch Models or Test Connection."
    override val smartPasteConfig = "Paste URL & Key from Clipboard"
    override val smartPasteEmpty = "No URL or API key detected in clipboard"
    override val smartPasteApplied = "Detected URL / API key filled below"
    override val fetchModels = "Fetch Models"
    override val fetchedModelsLabel = "Available models (tap to select):"
    override val clearAiConfig = "Clear"
    override val aiConfigCleared = "API key and custom endpoint cleared"
    override val resolvedEndpointLabel = "Chat endpoint"
    override val aiContextModeLabel = "AI Search Data Mode"
    override val contextCompactText = "Smart Text (No Upload)"
    override val contextKeywordPrefilter = "FTS Keyword Digest"
    override val contextInlineXml = "Inline XML Text"
    override val contextNoUploadHint = "Works with any LLM without requiring file upload support."
    override val aiSummaryLabel = "Summary"
    override val aiMatchReasonPrefix = "Why it matched"
    override val suggestedFollowUpsLabel = "Follow-up questions"
    override val sectionGoogleDriveBackup = "Google Drive Backup & Restore"
    override val driveConnectButton = "Connect Google Drive"
    override val driveDisconnectButton = "Disconnect"
    override val driveConnectedLabel = "Connected"
    override val driveNotConnectedHint = "Connect your Google account to back up and restore selected SMS & notifications on Google Drive."
    override val backupScopeLabel = "Select items for Backup & Restore:"
    override val backupNowButton = "Back Up to Drive"
    override val refreshDriveBackups = "Refresh"
    override val restoreButton = "Restore"
    override val exportLocalBackup = "Export JSON"
    override val importLocalBackup = "Import JSON"
    override val driveBackupsEmpty = "No Google Drive backups found yet."
    override val lastBackupLabel = "Last backup"
    override val backupSyncModeLabel = "Backup Schedule Mode"
    override val backupModeManual = "Manual"
    override val backupModeAutomatic = "Automatic"
    override val backupModeAutoSubtitle = "Automatically backs up selected logs daily to Google Drive when online"
    override val backupModeManualSubtitle = "Manual backup only (tap Back Up to Drive anytime)"
    override val tabAiChat = "AI Chat"
    override val aiChatTitle = "AI Assistant Chat"
    override val sourceSmsThread = "SMS Thread"
    override val sourceNotificationHistory = "Notifications"
    override val sourceCombinedArchive = "All Archive"
    override val notificationHistoryLabel = "Notification History"
    override val selectSmsThreadTitle = "Select SMS Thread"
    override val selectSmsThreadHint = "Choose a conversation to include in your XML prompt"
    override val noThreadSelected = "Tap to choose an SMS thread"
    override val allAppsFilter = "All Apps"
    override val autoXmlPromptBadge = "Auto XML Prompt"
    override val askAiAboutThread = "Ask AI about this thread"
    override val askAiAboutNotifications = "Ask AI about notifications"
    override val quickSuggestSummarize = "Summarize this conversation"
    override val quickSuggestOtpAmounts = "Find OTPs & payment amounts"
    override val quickSuggestDates = "Extract dates & key actions"
    override val quickSuggestNotifSummary = "Summarize recent notifications"
    override val quickSuggestNotifFinance = "Any bank alerts or deliveries?"
    override val aiChatEmptyTitle = "Chat with your SMS & Alert History"
    override val aiChatEmptyBody = "Pick an SMS thread or notification history above. Every question is automatically formatted as a structured XML prompt."
    override val newChat = "New Chat"
    override val openAiChatScreen = "Open Dedicated AI Chat"
    override val sectionAppearance = "Appearance"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val dynamicColorToggle = "Material You Dynamic Color"
    override val dynamicColorSubtitle = "Adapt colors to device wallpaper on Android 12+"
    override val sectionAbout = "App Release Info"
    override val versionLabel = "Version"
    override val cancel = "Cancel"
    override val apply = "Apply"
    override val confirm = "Confirm"
    override val back = "Back"
    override val yearLabel = "Year"
    override val monthLabel = "Month"
    override val dayLabel = "Day"
    override val copyMessage = "Copy"
    override val copyLink = "Copy Link"
    override val linksLabel = "Links"
    override val openLink = "Open Link"
    override val openNotificationApp = "Open Alert"
    override val pinThread = "Pin Chat"
    override val unpinThread = "Unpin Chat"
    override val pinnedThreadsBadge = "Pinned"
    override val pinMessage = "Pin Message"
    override val unpinMessage = "Unpin"
    override val pinnedMessagesBanner = "Pinned Messages"
    override val viewAllPinned = "View All"
    override val noPinnedMessages = "No pinned messages in this conversation."
    override val jumpToMessage = "Jump"
    override val dismissForToday = "Hide today"
    override val aiContextLimitLabel = "Model Context Limit (Tokens)"
    override val aiCapabilitiesLabel = "Detected Model Capabilities"
    override val capabilityFileSupported = "File Upload: Supported"
    override val capabilityFileUnsupported = "File Upload: Not Supported"
    override val capabilityImageSupported = "Image Input: Supported"
    override val capabilityImageUnsupported = "Image Input: Not Supported"
    override val capabilityDetectedCtx = "Detected Model Window"
    override val contextSmartAuto = "Smart Auto (Context + Upload)"
    override val contextSmartAutoDesc = "Uploads full file if model supports it; otherwise sends the last N messages fitting your context limit."
    override val smartFileUploadedBadge = "Full Archive File Upload"
    override val smartBudgetLastNBadge = "Smart Last-N Budget"
    override val sectionNotificationSettings = "Notification Display & Ringtone"
    override val incomingSmsNotifToggle = "Incoming SMS Notifications"
    override val incomingSmsNotifSubtitle = "Show alerts when new SMS messages arrive"
    override val notifPreviewTextToggle = "Show Message Content Preview"
    override val notifPreviewTextSubtitle = "Hide sensitive message text in alerts when turned off"
    override val notifVibrateToggle = "Vibrate on Incoming SMS"
    override val smsRingtoneLabel = "SMS Notification Sound"
    override val openSystemChannelSettings = "System Notification Sound & Channel Settings"
    override val ringtoneDefault = "System Default Sound"
    override val ringtoneSilent = "Silent"
    override val driveTroubleshootingTitle = "Sign-In Helper & Diagnostics"
    override val driveFallbackAccountButton = "Sign in with Google Account (Fallback)"
    override val driveSha1Label = "APK Signing SHA-1"
    override val drivePackageLabel = "Package Name"
    override val driveCopyDiagInfo = "Copy Package & SHA-1"
    override val driveCustomClientIdLabel = "OAuth Client ID (Android/Installed, Optional)"
    override val driveBrowserLoginButton = "Sign in via Browser (PKCE)"
    override val drivePasteTokenLabel = "Or paste Google Drive OAuth Access Token"
    override val driveConnectWithTokenButton = "Connect Token"
    override val driveDiagnosticsHint = "If Google Play Sign-In returns error 10/12500 on this device, register the SHA-1 below in Google Cloud Console, use the Google Account fallback, or connect via Browser PKCE."
    override val tabArchive = "Archive"
    override val archiveTitle = "Searches & AI Archive"
    override val archiveFilterAll = "All"
    override val archiveFilterSearches = "Searches"
    override val archiveFilterAiChats = "AI Chats"
    override val archiveSearchHint = "Filter past searches, AI answers, or snippets..."
    override val saveSearchAction = "Save Search"
    override val searchSavedToast = "Search saved to archive"
    override val recentSearchesLabel = "Recent Searches"
    override val savedAiChatsLabel = "AI Chat Archive"
    override val noArchiveItemsTitle = "No archived history yet"
    override val noArchiveItemsBody = "Performed searches and AI conversations are saved here so you can reopen previous results anytime."
    override val clearSearchHistory = "Clear Searches"
    override val rerunSearch = "Re-run Search"
    override val continueAiChat = "Open in AI Chat"
    override val archivedResultsCountLabel = "saved results"
    override val messagesCountLabel = "messages"
    override val matchedItemsBadge = "matched"
    override val originSearchTab = "Search"
    override val originSmsBar = "SMS Bar"
    override val originAiChatTab = "AI Chat"
    override val originAiTopicsTab = "AI Topic"
    override val archivedSnapshotNote = "Viewing archived results snapshot"
    override val threadAiHistoryBanner = "Previous AI Chats for Thread"
    override val noThreadAiHistory = "No previous AI chats recorded for this thread yet."
    override val markAllAsRead = "Mark all as read"
    override val allMarkedAsRead = "All messages marked as read"
    override val openArchiveButton = "Archive"
    override val exportConversation = "Export Conversation"
    override val exportAsText = "Export Readable Text (.txt)"
    override val exportAsJson = "Export JSON (.json)"
    override val exportCompletedToast = "Conversation exported successfully"
    override val aiMaxOutputTokensLabel = "Max Output Tokens"
    override val capabilitySystemSupported = "System Prompt: Supported"
    override val capabilitySystemUnsupported = "System Prompt: Folded to User"
    override val capabilityTempSupported = "Temperature: Supported"
    override val capabilityTempUnsupported = "Temperature: Fixed/Omitted"
    override val capabilityJsonSupported = "JSON Output: Supported"
    override val aiConstraintsAppliedNote = "Model constraints saved and dynamically enforced on future requests."
    override val driveLoopbackPkceButton = "Sign in via Browser (Loopback PKCE)"
    override val driveLoopbackHint = "No SHA-1 needed when using a Desktop OAuth Client ID (redirects automatically via 127.0.0.1)."
    override val quickRepliesTitle = "Quick Replies"
    override val manageQuickReplies = "Edit Templates"
    override val addQuickReply = "Add Template"
    override val quickReplyInputHint = "Write a quick-reply template..."
    override val resetDefaults = "Reset Defaults"
    override val quickReplySentToast = "Quick reply sent"
    override val toggleQuickReplies = "Toggle quick replies"
    override val openSourceApp = "Open App"
    override val refreshNotifications = "Refresh Alerts"
    override val notificationOpenFailed = "Could not open target app or link"
    override val destinationAppLabel = "Target App"
    override val copyAppId = "Copy App ID"
    override val statusRead = "Read"
    override val autoCopyOtpToggle = "Auto-copy verification codes (OTP)"
    override val autoCopyOtpSubtitle = "Automatically copies numeric codes from incoming verification SMS to clipboard"
    override val notifBlockListTitle = "Notification Block-List"
    override val notifBlockListSubtitle = "Ignore notifications from selected apps or containing specific keywords"
    override val blockedAppsLabel = "Blocked Apps / Packages"
    override val blockedKeywordsLabel = "Blocked Keywords"
    override val addBlockedAppHint = "Package name (e.g. com.example.app)"
    override val addBlockedKeywordHint = "Keyword to ignore..."
    override val addButton = "Add"
    override val notifViewList = "Alerts"
    override val notifViewDashboard = "Trends"
    override val notifTrendsTitle = "Notification Volume by Category"
    override val notifTopSourcesTitle = "Top Traffic Sources"
    override val notifRange7Days = "7 Days"
    override val notifRange30Days = "30 Days"
    override val notifRangeAllTime = "All Time"
    override val categoryFinance = "Finance"
    override val categorySocial = "Social"
    override val categoryMessaging = "Messaging"
    override val categoryShopping = "Shopping"
    override val categorySystem = "System"
    override val categoryOther = "Other"
    override val categoryAll = "All Categories"
    override val senderFilterLabel = "Sender / App"
    override val aiSummarizeButton = "AI Summarize"
    override val aiSummarizing = "Summarizing..."
    override val aiSummaryDialogTitle = "Conversation Summary"
    override val phoneNumbersLabel = "Phone Numbers"
    override val callNumber = "Call"
    override val copyToClipboard = "Copy to Clipboard"
    override val privateJsonBackupTitle = "Private Local JSON Backup"
    override val privateJsonBackupSubtitle = "Save and restore unencrypted JSON backups inside the app's private documents folder"
    override val createLocalJsonBackup = "Create Unencrypted JSON Backup"
    override val noLocalJsonBackups = "No local JSON backups saved yet."
    override val restoreAction = "Restore"
    override val deleteAction = "Delete"
    override val swipeDeletedToast = "Notification deleted"
    override val swipeMarkedReadToast = "Marked as read"
    override val notificationDetailTitle = "Notification Details"
    override val waitForReplyTitle = "Waiting for Reply"
    override val waitForReplyEnable = "Wait for reply"
    override val waitForReplyStop = "Stop waiting"
    override val waitForReplyActiveBadge = "Waiting"
    override val waitForReplyReceivedBadge = "Unread reply!"
    override val waitForReplyBannerWaiting = "Waiting for reply • Checks every"
    override val waitForReplyBannerReceived = "Unread reply received! Re-alerting every"
    override val waitForReplyEnabledToast = "Waiting for reply enabled"
    override val waitForReplyStoppedToast = "Waiting for reply stopped"
    override val waitForReplySettingsSubtitle = "Get a large urgent alert when a watched sender replies, and repeat every N minutes while unread"
    override val waitForReplyIntervalLabel = "Check & repeat interval"
    override val waitForReplyMinutesUnit = "min"
    override val waitForReplyVibrateToggle = "Strong vibration for reply alerts"
    override val waitForReplyTestAlertButton = "Test Urgent Alert"
    override val waitForReplyActiveListTitle = "Active watched senders"
    override val waitForReplyNoActive = "No active Waiting for Reply watches. Enable it inside any SMS thread."
    override val waitForReplyTestSentToast = "Urgent test alert sent"
    override val sectionLocalAi = "Offline Local AI Models (Persian)"
    override val localAiSubtitle = "Download a lightweight on-device model to chat and search offline when the cloud API is unavailable"
    override val localAiModeLabel = "AI Execution Mode"
    override val localAiModeFallback = "Cloud + Local Fallback"
    override val localAiModeLocalOnly = "Local Only (Offline)"
    override val localAiModeCloudOnly = "Cloud Only"
    override val localAiStorageKeepNote = "Models are saved in Downloads/AiSmsModels (or your chosen folder) and are NOT deleted when the app is uninstalled."
    override val pickModelFolderButton = "Choose Folder"
    override val importModelFileButton = "Import Model File"
    override val scanDownloadsModelsButton = "Scan Saved Models"
    override val downloadModelButton = "Download"
    override val cancelDownloadButton = "Cancel"
    override val useModelButton = "Use Model"
    override val activeModelBadge = "Active"
    override val testLocalModelButton = "Test Local Model (Persian)"
    override val persianBadgeLabel = "Persian"
    override val keptAfterUninstallBadge = "Kept after uninstall"
    override val scheduleSmsTitle = "Schedule SMS"
    override val scheduleSmsAction = "Schedule"
    override val scheduledSmsListTitle = "Scheduled Messages"
    override val noScheduledSms = "No scheduled messages yet."
    override val scheduledSmsAddedToast = "Message scheduled"
    override val scheduledSmsCancelledToast = "Scheduled message cancelled"
    override val sendNowButton = "Send Now"
    override val pickDateButton = "Date"
    override val pickTimeButton = "Time"
    override val presetIn15Min = "+15 min"
    override val presetIn1Hour = "+1 hour"
    override val presetIn3Hours = "+3 hours"
    override val presetTomorrow9Am = "Tomorrow 9:00"
    override val statusPending = "Pending"
    override val statusCancelled = "Cancelled"
    override val stopGeneration = "Stop"
    override val generationStoppedNotice = "Generation stopped by user."
    override val telemetryTitle = "Local AI Monitor"
    override val telemetryRamLabel = "RAM"
    override val telemetryCpuLabel = "CPU"
    override val telemetryTempLabel = "Temp"
    override val telemetryBatteryLabel = "Battery"
    override val telemetryThermalLabel = "Thermal"
    override val telemetryHeapLabel = "App Heap"
    override val telemetryExpand = "Expand monitor"
    override val telemetryCollapse = "Collapse monitor"
    override val telemetryActiveLocalAi = "Local AI Active"
    override val localAiOffloadLabel = "Auto-Offload Idle Timeout"
    override val localAiOffloadDesc = "Automatically unload the model from RAM after inactivity and reload on demand."
    override val localAiOffloadNever = "Off"
    override val localAiOffloadNowButton = "Offload Now"
    override val localAiStateLoaded = "Loaded in RAM"
    override val localAiStateLoading = "Loading..."
    override val localAiStateOffloaded = "Offloaded (auto-loads when needed)"
    override val localAiGrantDefaultFolderButton = "Open Downloads/AiSmsModels"
    override val localAiReinstallScanHint = "On Android 11+, models downloaded by a previous install require granting one-time access to Downloads/AiSmsModels."
    override val defaultSmsRestrictedTitle = "Restricted by Android Security"
    override val defaultSmsRestrictedBody = "Android 13–16 blocks sideloaded apps that use sensitive SMS permissions or Notification Access from becoming the default SMS app until you unlock Restricted Settings."
    override val defaultSmsRestrictedStep1 = "1. Tap \"Open App Settings\" below, tap the 3-dot menu (⋮) in the top-right corner, and select \"Allow restricted settings\" (confirm PIN/fingerprint)."
    override val defaultSmsRestrictedStep2 = "2. Tap \"Default Apps\", choose \"SMS app\", and select AI SMS Manager."
    override val defaultSmsRestrictedStep3 = "3. On Samsung/Xiaomi, check Auto Blocker or Security > App permissions if the 3-dot option is hidden."
    override val defaultSmsRestrictedNote = "Only core SMS permissions are requested first; Contacts and Notifications can be enabled separately in Settings."
    override val defaultSmsHelpButton = "Why can't I set default SMS? (Fix)"
    override val openDefaultAppsSettings = "Default Apps"
    override val retryAction = "Try Again"
    override val enableContactsOptionalButton = "Allow Contacts (optional)"
    override val enableNotificationsOptionalButton = "Allow Notifications (optional)"
    override val forwardMessage = "Forward"
    override val forwardTitle = "Forward Message"
    override val forwardSelectRecipient = "Choose conversation or contact"
    override val forwardManualPhoneHint = "Enter phone number..."
    override val forwardSendButton = "Forward SMS"
    override val forwardedToast = "Message forwarded"
    override val smsSortOrderLabel = "Sort Conversations"
    override val smsSortUnreadFirst = "Unread first (newest)"
    override val smsSortNewestFirst = "Date received (newest)"
    override val smsSortOldestFirst = "Date received (oldest)"
    override val smsSortNameAsc = "By name (A–Z)"
    override val filtersButton = "Filters"
    override val clearAllFilters = "Reset"
    override val filterUnreadOnly = "Unread only"
    override val filterWithLinks = "With links"
    override val notifActionMarkRead = "Mark as read"
    override val notifActionReply = "Reply"
    override val notifReplyHint = "Type a reply..."
    override val notifReplySent = "Reply sent"
    override val notifReplyFailed = "Failed to send reply"
    override val scrollToBottom = "Scroll to bottom"
    override val sectionWebHost = "Local Web Host (Web Access)"
    override val webHostSubtitle = "Host the full app on your local Wi-Fi (e.g. 192.168.1.x:4040) so you can use all features from any browser."
    override val webHostEnableToggle = "Run Local Web Server"
    override val webHostStatusRunning = "Running"
    override val webHostStatusStopped = "Stopped"
    override val webHostPortLabel = "Port"
    override val webHostPortError = "Enter a valid port (1024–65535)"
    override val webHostPinLabel = "Access PIN"
    override val webHostPinHint = "4–24 characters"
    override val webHostRegeneratePin = "New PIN"
    override val webHostAllowLanToggle = "Allow Local Wi-Fi (LAN)"
    override val webHostAllowLanSubtitle = "When off, only this phone (127.0.0.1) can access the web panel."
    override val webHostUrlLabel = "Web Address"
    override val webHostCopyUrl = "Copy URL"
    override val webHostOpenBrowser = "Open"
    override val webHostUrlCopiedToast = "Web URL copied"
    override val webHostPinCopiedToast = "Access PIN copied"
    override val webHostSecurityNote = "Every browser must sign in with this PIN. Sessions stay in memory only and reset when stopped."
    override val webHostFutureNote = "Expandable API foundation — ready for future remote features."
    override val webHostStopAction = "Stop"
    override val webHostNotificationTitle = "Local Web Host is running"
    override val webHostActiveConnections = "Active requests"
    override val copyPhoneNumber = "Copy Number"
    override val phoneCopiedToast = "Phone number copied"
    override val dialerOpenFailed = "Could not open phone dialer"
    override val tabCategories = "Categories"
    override val categoriesTitle = "Topic Categories"
    override val sectionTopicCategorization = "AI Topic Categorization"
    override val autoCategorizeToggle = "Enable automatic AI categorization"
    override val autoCategorizeSubtitle = "Let AI analyze SMS messages and group them into topic categories"
    override val autoCategorizeIncomingToggle = "Classify new incoming SMS automatically"
    override val categorizePromptLabel = "AI Classification Prompt"
    override val resetPromptDefault = "Reset Default"
    override val openCategoriesButton = "Open Topic Categories"
    override val scanMessagesButton = "Scan Messages with AI"
    override val stopScanButton = "Stop Scan"
    override val scanRangeLabel = "Date range to scan"
    override val scanReclassifyToggle = "Re-classify already categorized messages"
    override val scanAllTime = "All time"
    override val scanLast7Days = "7 days"
    override val scanLast30Days = "30 days"
    override val scanLast90Days = "90 days"
    override val addCategoryButton = "New Category"
    override val renameCategoryTitle = "Edit Category"
    override val categoryNameHint = "Category name (e.g. Banking)"
    override val categoryDescHint = "Description (optional)"
    override val assignCategoryAction = "Assign Category"
    override val removeCategoryAction = "Remove Category"
    override val selectCategoryTitle = "Select Topic Category"
    override val noCategoriesYetTitle = "No topic categories yet"
    override val noCategoriesYetBody = "Run an AI scan above or create a category manually to organize your messages."
    override val aiBadgeLabel = "AI"
    override val manualBadgeLabel = "Manual"
    override val uncategorizedLabel = "No category"
    override val categoryUpdatedToast = "Category updated"
    override val categoryDeletedToast = "Category deleted"
    override val webHostLiveAlertsToggle = "Live browser alerts"
    override val scrollToTop = "Scroll to top"
    override val bulkSmsTitle = "Bulk SMS"
    override val bulkSmsModeText = "Phone List"
    override val bulkSmsModeFile = "Excel / CSV File"
    override val bulkSmsPhoneListHint = "Paste phone numbers separated by new line, comma, or semicolon..."
    override val bulkSmsDeduplicateToggle = "Remove duplicate numbers"
    override val bulkSmsPickFileButton = "Pick Excel / CSV (.xlsx, .csv)"
    override val bulkSmsFileHint = "Row 1 should contain column titles (e.g. Phone, Name, Company, Rank). Legacy .xls files should be saved as .xlsx or .csv."
    override val bulkSmsPhoneColumnLabel = "Phone number column"
    override val bulkSmsPlaceholdersLabel = "Tap a column to insert placeholder:"
    override val bulkSmsTemplateLabel = "Message template"
    override val bulkSmsTemplateHint = "Hello {Name}, your phone is {Phone} and your company is {Company}..."
    override val bulkSmsPreviewTitle = "Personalized Preview"
    override val bulkSmsDelayLabel = "Delay between SMS"
    override val bulkSmsStartButton = "Send Bulk SMS"
    override val bulkSmsStopButton = "Stop Sending"
    override val bulkSmsConfirmTitle = "Confirm Bulk SMS"
    override val bulkSmsNoRecipients = "No valid recipients found yet."
    override val bulkSmsRowsLoaded = "rows"
    override val bulkSmsColumnsLabel = "columns"
    override val bulkSmsClearFile = "Clear"
    override val bulkSmsSentCount = "Sent"
    override val bulkSmsFailedCount = "Failed"
    override val bulkSmsResultsTitle = "Send Log"
    override val bulkSmsSendPermissionMissing = "Grant SMS send permission before starting bulk send."
    override val bulkSmsOffloadActionShort = "Unload"
    override val muteSender = "Mute"
    override val unmuteSender = "Unmute"
    override val senderMutedBadge = "Muted"
    override val senderMutedToast = "Sender muted"
    override val senderUnmutedToast = "Sender unmuted"
    override val mutedSendersTitle = "Muted Senders"
    override val mutedSendersEmpty = "No muted senders. Mute any contact from a conversation or by long-pressing a thread."
    override val fabMenuNewSms = "New SMS"
    override val fabMenuBulkSms = "Bulk SMS"
    override val fabMenuBulkReports = "Bulk Reports"
    override val fabMenuClose = "Close"
    override val bulkSmsPlainMessageLabel = "Message text (same for all numbers)"
    override val bulkSmsPlainMessageHint = "Write the SMS text to send to every number in the list..."
    override val bulkSmsPlainModeNote = "In Phone List mode, one identical message is sent to all numbers. Switch to Excel / CSV File mode to personalize with {Column} placeholders."
    override val bulkSmsCustomDelayLabel = "Custom delay between SMS (seconds)"
    override val bulkSmsCustomDelayHint = "e.g. 0, 0.5, 2, 10"
    override val bulkSmsRetryTitle = "Auto-Retry Undelivered SMS"
    override val bulkSmsRetryToggle = "Retry undelivered / failed messages"
    override val bulkSmsRetryIntervalSeconds = "Retry interval (seconds)"
    override val bulkSmsRetryMaxAttempts = "Max retries"
    override val bulkSmsReportsButton = "Bulk Reports"
    override val smsRetrySectionTitle = "Auto-Retry Undelivered SMS"
    override val smsRetryEnabledLabel = "Automatically retry undelivered SMS"
    override val smsRetryIntervalLabel = "Interval between retries (seconds)"
    override val smsRetryMaxLabel = "Max retry attempts"
    override val smsRetryHint = "Retries failed or undelivered outgoing SMS automatically on the configured interval."
    override val bulkReportsTitle = "Bulk SMS Reports"
    override val bulkReportsEmpty = "No bulk SMS campaigns recorded yet."
    override val bulkReportsFilterAll = "All"
    override val bulkReportsFilterDelivered = "Delivered"
    override val bulkReportsFilterSent = "Sent"
    override val bulkReportsFilterRetrying = "Retrying"
    override val bulkReportsFilterFailed = "Failed"
    override val bulkReportsRetryFailedNow = "Retry Failed"
    override val bulkReportsExportCsv = "Export CSV"
    override val bulkReportsExportText = "Export TXT"
    override val bulkReportsDelete = "Delete Report"
    override val bulkReportsAttemptLog = "Attempt Log"
    override val bulkReportsAttemptsLabel = "attempts"
    override val bulkReportsRetriedCount = "Retried"
    override val bulkReportsViewReport = "View Report"
}

private object PersianStrings : AppStrings {
    override val appName = "مدیریت پیامک هوشمند"
    override val tabMessages = "پیامک‌ها"
    override val tabSearch = "جستجو"
    override val tabNotifications = "اعلان‌ها"
    override val tabSettings = "تنظیمات"
    override val defaultSmsBannerTitle = "تنظیم به عنوان برنامه پیش‌فرض پیامک"
    override val defaultSmsBannerBody = "برای ارسال، دریافت و گزارش تحویل لحظه‌ای برنامه را پیش‌فرض کنید."
    override val setAsDefaultSms = "پیش‌فرض کن"
    override val smsPermissionsMissingTitle = "نیاز به دسترسی پیامک"
    override val smsPermissionsMissingBody = "برای نمایش گفتگوها و ارسال پاسخ، فقط مجوزهای اصلی پیامک درخواست می‌شود."
    override val grantPermissions = "اعطای دسترسی"
    override val smsRationaleTitle = "چرا به دسترسی پیامک نیاز داریم؟"
    override val smsRationaleBody = "برای کاهش دسترسی‌های اولیه، ابتدا فقط مجوزهای اصلی پیامک درخواست می‌شود. مخاطبین و اعلان‌ها اختیاری هستند و جداگانه در تنظیمات فعال می‌شوند:"
    override val smsRationaleReadPoint = "• خواندن و دریافت پیامک: همگام‌سازی پیامک‌ها در پایگاه داده محلی برای جستجوی فوری."
    override val smsRationaleSendPoint = "• ارسال پیامک: امکان ارسال مستقیم پیامک و دریافت گزارش تحویل."
    override val smsRationaleContactsPoint = "• اختیاری (در تنظیمات): مخاطبین برای نام فرستنده و اعلان‌ها برای نمایش هشدار."
    override val smsPermissionDeniedTitle = "دسترسی پیامک مسدود شده است"
    override val smsPermissionDeniedBody = "دسترسی خواندن یا ارسال پیامک در تنظیمات اندروید غیرفعال شده است. برای فعال‌سازی وارد تنظیمات برنامه شوید."
    override val openAppPermissions = "تنظیمات برنامه"
    override val continueAction = "ادامه و تایید"
    override val sendSmsPermissionBanner = "برای ارسال پیامک، تایید دسترسی Send SMS الزامی است."
    override val emptyThreadHint = "هنوز پیامی در این گفتگو وجود ندارد. برای ارسال پیامک متن خود را در پایین بنویسید."
    override val syncSmsNow = "همگام‌سازی"
    override val syncing = "در حال همگام‌سازی..."
    override val newMessage = "پیام جدید"
    override val noConversationsTitle = "هنوز گفتگویی ثبت نشده است"
    override val noConversationsBody = "برای ارسال پیام جدید دکمه پیام جدید را بزنید یا دسترسی پیامک را فعال کنید."
    override val typeMessageHint = "متن پیامک را بنویسید..."
    override val send = "ارسال"
    override val unknownSender = "ناشناس"
    override val statusSending = "در حال ارسال"
    override val statusSent = "ارسال شد"
    override val statusDelivered = "تحویل داده شد"
    override val statusFailed = "ناموفق"
    override val incoming = "دریافتی"
    override val outgoing = "ارسالی"
    override val saveContact = "ذخیره مخاطب"
    override val viewContact = "مخاطب"
    override val deleteMessage = "حذف پیام"
    override val deleteThread = "حذف گفتگو"
    override val selectContactTitle = "گفتگوی جدید"
    override val searchContactsOrNumberHint = "جستجوی مخاطب یا شماره تلفن..."
    override val startChatWithNumber = "ارسال پیام به"
    override val noContactsFound = "مخاطبی پیدا نشد"
    override val searchModeLocal = "جستجوی فوری"
    override val searchModeAiTopics = "چت هوش مصنوعی"
    override val searchPlaceholder = "جستجو در متن کامل همه پیامک‌ها و نوتیفیکیشن‌ها..."
    override val sortNewest = "جدید به قدیم"
    override val sortOldest = "قدیم به جدید"
    override val sortSenderAsc = "فرستنده (الف-ی)"
    override val filterAll = "همه"
    override val filterSmsOnly = "فقط پیامک"
    override val filterNotificationsOnly = "فقط اعلان"
    override val filterIncoming = "دریافتی"
    override val filterOutgoing = "ارسالی"
    override val filterDateRange = "بازه تاریخی"
    override val clearDateFilter = "حذف تاریخ"
    override val resultsCountLabel = "نتیجه"
    override val noSearchResultsTitle = "موردی پیدا نشد"
    override val noSearchResultsBody = "عبارت دیگری جستجو کنید یا فیلتر منبع و تاریخ را تغییر دهید."
    override val tapToOpenInThread = "مشاهده در گفتگوی فرستنده"
    override val smsLabel = "پیامک"
    override val notificationLabel = "اعلان"
    override val aiTopicsTitle = "تاپیک‌های جستجوی هوشمند"
    override val newTopic = "تاپیک جدید"
    override val deleteTopic = "حذف تاپیک"
    override val noTopicsTitle = "یک تاپیک مجزا برای جستجو بسازید"
    override val noTopicsBody = "هر تاپیک تاریخچه چت و فایل XML مخصوص خود را دارد تا سوالات با هم تداخل نکنند."
    override val askAiHint = "سوال خود را درباره پیام‌ها و اعلان‌ها بپرسید..."
    override val selectHistoryPromptTitle = "انتخاب بازه زمانی آرشیو برای هوش مصنوعی"
    override val selectHistoryPromptSubtitle = "مشخص کنید تاریخچه پیامک‌ها و اعلان‌های چند وقت گذشته به XML تبدیل و ارسال شود."
    override val presetToday = "امروز"
    override val presetTwoDays = "۲ روز گذشته"
    override val presetThreeDays = "۳ روز گذشته"
    override val presetOneWeek = "یک هفته گذشته"
    override val presetTwoWeeks = "۲ هفته گذشته"
    override val presetOneMonth = "یک ماه گذشته"
    override val presetOneYear = "یک سال گذشته"
    override val presetCustomRange = "بازه تاریخی دلخواه"
    override val customStartDate = "تاریخ شروع"
    override val customEndDate = "تاریخ پایان"
    override val maxItemsLabel = "حداکثر تعداد پیام در XML"
    override val includeSmsLabel = "شامل پیامک‌ها"
    override val includeNotificationsLabel = "شامل نوتیفیکیشن‌ها"
    override val matchedArchiveSummary = "آرشیو آماده ارسال"
    override val previewXml = "پیش‌نمایش XML"
    override val sendToAiWithXml = "ارسال XML و پرسش"
    override val xmlPreviewTitle = "فایل XML تولید شده"
    override val copyXml = "کپی XML"
    override val copiedToClipboard = "در حافظه کپی شد"
    override val aiNotConfiguredTitle = "ابتدا API هوش مصنوعی را تنظیم کنید"
    override val aiNotConfiguredBody = "برای جستجو با هوش مصنوعی، آدرس API، نام مدل و کلید را در تنظیمات وارد کنید."
    override val openSettings = "رفتن به تنظیمات"
    override val aiThinking = "در حال تحلیل آرشیو XML..."
    override val matchedReferencesTitle = "پیام‌ها و اعلان‌های مرتبط"
    override val changeScope = "تغییر بازه"
    override val notificationsTitle = "آرشیو نوتیفیکیشن‌ها"
    override val notifAccessDisabledTitle = "دسترسی نوتیفیکیشن غیرفعال است"
    override val notifAccessDisabledBody = "برای ذخیره لحظه‌ای اعلان‌ها، دسترسی Notification Access را در تنظیمات اندروید فعال کنید."
    override val enableNotifAccess = "تنظیم دسترسی اندروید"
    override val notifCapturePausedTitle = "ذخیره اعلان در تنظیمات خاموش است"
    override val notifCapturePausedBody = "برای ثبت اعلان‌های جدید، گزینه آرشیو نوتیفیکیشن را در تنظیمات روشن کنید."
    override val clearAllNotifications = "پاکسازی آرشیو"
    override val filterAppsHint = "فیلتر بر اساس برنامه، عنوان یا متن..."
    override val noNotificationsTitle = "هنوز اعلانی آرشیو نشده است"
    override val noNotificationsBody = "پس از فعال‌سازی، اعلان‌های دریافتی به صورت لحظه‌ای اینجا ذخیره می‌شوند."
    override val settingsTitle = "تنظیمات"
    override val sectionLanguage = "زبان و تقویم"
    override val languageSystem = "مطابق زبان گوشی"
    override val languageEnglish = "انگلیسی (تقویم میلادی)"
    override val languagePersian = "فارسی (تقویم شمسی)"
    override val calendarModeLabel = "نوع تقویم"
    override val calendarAuto = "خودکار (مطابق زبان)"
    override val calendarJalali = "شمسی (جلالی)"
    override val calendarGregorian = "میلادی"
    override val searchMessagesHint = "جستجوی لحظه‌ای در متن پیامک‌ها..."
    override val closeSearch = "بستن جستجو"
    override val sectionMessagingAndArchive = "پیامک و آرشیو نوتیفیکیشن"
    override val defaultSmsStatusActive = "برنامه پیش‌فرض پیامک فعال است"
    override val defaultSmsStatusInactive = "پیش‌فرض نیست (برای تنظیم لمس کنید)"
    override val captureNotificationsToggle = "آرشیو لحظه‌ای نوتیفیکیشن‌ها"
    override val captureNotificationsSubtitle = "ذخیره محلی اعلان‌ها برای جستجو و ارسال XML به هوش مصنوعی"
    override val systemNotificationAccess = "دسترسی خواندن اعلان‌های سیستم"
    override val sectionAiConfiguration = "تنظیمات API هوش مصنوعی"
    override val aiProviderLabel = "فرمت API"
    override val providerOpenAiCompat = "سازگار با OpenAI"
    override val providerGeminiRest = "Gemini REST"
    override val providerCustom = "آدرس سفارشی"
    override val aiBaseUrlLabel = "آدرس Endpoint / Base URL"
    override val aiModelLabel = "نام مدل (Model ID)"
    override val aiApiKeyLabel = "کلید API (ذخیره رمزنگاری‌شده)"
    override val saveAiConfig = "ذخیره تنظیمات API"
    override val testAiConnection = "تست اتصال"
    override val aiConfigSaved = "تنظیمات هوش مصنوعی با امنیت ذخیره شد"
    override val aiSetupHint = "برای سرویس‌های سازگار با OpenAI (دارای /v1/)، گزینه «سازگار با OpenAI» را انتخاب کنید، آدرس Base URL و کلید را وارد کرده و «دریافت مدل‌ها» یا «تست اتصال» را بزنید."
    override val smartPasteConfig = "جای‌گذاری هوشمند آدرس و کلید از کلیپ‌بورد"
    override val smartPasteEmpty = "آدرس یا کلید معتبری در کلیپ‌بورد پیدا نشد"
    override val smartPasteApplied = "آدرس و کلید شناسایی‌شده در فیلدها قرار گرفت"
    override val fetchModels = "دریافت مدل‌ها"
    override val fetchedModelsLabel = "مدل‌های در دسترس (برای انتخاب لمس کنید):"
    override val clearAiConfig = "پاکسازی"
    override val aiConfigCleared = "کلید API و تنظیمات سفارشی پاک شد"
    override val resolvedEndpointLabel = "آدرس نهایی چت"
    override val aiContextModeLabel = "روش ارسال به هوش مصنوعی"
    override val contextCompactText = "متن هوشمند (بدون آپلود)"
    override val contextKeywordPrefilter = "خلاصه فیلتر کلمات (FTS)"
    override val contextInlineXml = "متن XML داخل پرامپت"
    override val contextNoUploadHint = "بدون نیاز به آپلود فایل XML و سازگار با همه مدل‌های زبانی."
    override val aiSummaryLabel = "خلاصه"
    override val aiMatchReasonPrefix = "دلیل تطابق"
    override val suggestedFollowUpsLabel = "سوالات پیشنهادی"
    override val sectionGoogleDriveBackup = "بکاپ و بازگردانی Google Drive"
    override val driveConnectButton = "اتصال به Google Drive"
    override val driveDisconnectButton = "قطع اتصال"
    override val driveConnectedLabel = "متصل"
    override val driveNotConnectedHint = "برای تهیه نسخه پشتیبان و بازگردانی پیامک‌ها یا اعلان‌های انتخابی به Google Drive متصل شوید."
    override val backupScopeLabel = "انتخاب موارد برای بکاپ و بازگردانی:"
    override val backupNowButton = "بکاپ در Google Drive"
    override val refreshDriveBackups = "به‌روزرسانی"
    override val restoreButton = "بازگردانی"
    override val exportLocalBackup = "خروجی JSON"
    override val importLocalBackup = "ورود از JSON"
    override val driveBackupsEmpty = "هنوز بکاپی در Google Drive پیدا نشد."
    override val lastBackupLabel = "آخرین بکاپ"
    override val backupSyncModeLabel = "نحوه پشتیبان‌گیری"
    override val backupModeManual = "دستی"
    override val backupModeAutomatic = "خودکار"
    override val backupModeAutoSubtitle = "بکاپ خودکار روزانه از موارد انتخابی هنگام اتصال به اینترنت"
    override val backupModeManualSubtitle = "فقط بکاپ دستی (هر زمان بخواهید دکمه بکاپ را بزنید)"
    override val tabAiChat = "چت AI"
    override val aiChatTitle = "گفتگو با هوش مصنوعی"
    override val sourceSmsThread = "گفتگوی پیامکی"
    override val sourceNotificationHistory = "تاریخچه اعلان‌ها"
    override val sourceCombinedArchive = "کل آرشیو"
    override val notificationHistoryLabel = "تاریخچه نوتیفیکیشن‌ها"
    override val selectSmsThreadTitle = "انتخاب گفتگوی پیامکی"
    override val selectSmsThreadHint = "یک گفتگو را برای تبدیل خودکار به پرامپت XML انتخاب کنید"
    override val noThreadSelected = "برای انتخاب گفتگو لمس کنید"
    override val allAppsFilter = "همه برنامه‌ها"
    override val autoXmlPromptBadge = "پرامپت خودکار XML"
    override val askAiAboutThread = "پرسش از AI درباره این گفتگو"
    override val askAiAboutNotifications = "پرسش از AI درباره اعلان‌ها"
    override val quickSuggestSummarize = "این گفتگو را خلاصه کن"
    override val quickSuggestOtpAmounts = "کدهای تایید و مبالغ را پیدا کن"
    override val quickSuggestDates = "تاریخ‌ها و کارهای مهم را استخراج کن"
    override val quickSuggestNotifSummary = "اعلان‌های اخیر را خلاصه کن"
    override val quickSuggestNotifFinance = "تراکنش بانکی یا سفارش ارسالی هست؟"
    override val aiChatEmptyTitle = "گفتگو با آرشیو پیامک و اعلان‌ها"
    override val aiChatEmptyBody = "در بالا یک گفتگوی پیامکی یا تاریخچه اعلان‌ها را انتخاب کنید؛ سوال شما به صورت خودکار در قالب XML ساختاریافته ارسال می‌شود."
    override val newChat = "گفتگوی جدید"
    override val openAiChatScreen = "ورود به صفحه اختصاصی چت AI"
    override val sectionAppearance = "ظاهر برنامه"
    override val themeSystem = "مطابق سیستم"
    override val themeLight = "روشن"
    override val themeDark = "تیره"
    override val dynamicColorToggle = "رنگ‌بندی پویای متریال ۳"
    override val dynamicColorSubtitle = "هماهنگی رنگ‌ها با پس‌زمینه در اندروید ۱۲ به بالا"
    override val sectionAbout = "اطلاعات نسخه"
    override val versionLabel = "نسخه"
    override val cancel = "انصراف"
    override val apply = "اعمال"
    override val confirm = "تایید"
    override val back = "بازگشت"
    override val yearLabel = "سال"
    override val monthLabel = "ماه"
    override val dayLabel = "روز"
    override val copyMessage = "کپی متن"
    override val copyLink = "کپی لینک"
    override val linksLabel = "لینک‌ها"
    override val openLink = "باز کردن لینک"
    override val openNotificationApp = "باز کردن اعلان"
    override val pinThread = "پین گفتگو"
    override val unpinThread = "برداشتن پین"
    override val pinnedThreadsBadge = "پین‌شده"
    override val pinMessage = "پین پیام"
    override val unpinMessage = "برداشتن پین"
    override val pinnedMessagesBanner = "پیام‌های پین‌شده"
    override val viewAllPinned = "مشاهده همه"
    override val noPinnedMessages = "پیام پین‌شده‌ای در این گفتگو وجود ندارد."
    override val jumpToMessage = "رفتن به پیام"
    override val dismissForToday = "عدم نمایش تا فردا"
    override val aiContextLimitLabel = "محدودیت کانتکس مدل (تعداد توکن)"
    override val aiCapabilitiesLabel = "قابلیت‌های شناسایی‌شده مدل"
    override val capabilityFileSupported = "آپلود فایل: پشتیبانی می‌شود"
    override val capabilityFileUnsupported = "آپلود فایل: پشتیبانی نمی‌شود"
    override val capabilityImageSupported = "ورودی تصویر: پشتیبانی می‌شود"
    override val capabilityImageUnsupported = "ورودی تصویر: پشتیبانی نمی‌شود"
    override val capabilityDetectedCtx = "کانتکس شناسایی‌شده مدل"
    override val contextSmartAuto = "حالت هوشمند (کانتکس + آپلود)"
    override val contextSmartAutoDesc = "در صورت پشتیبانی مدل، کل آرشیو را به صورت فایل ارسال می‌کند؛ در غیر این صورت تنها N پیام آخر متناسب با کانتکس ارسال می‌شود."
    override val smartFileUploadedBadge = "ارسال فایل کامل آرشیو"
    override val smartBudgetLastNBadge = "ارسال هوشمند N پیام آخر"
    override val sectionNotificationSettings = "تنظیمات نمایش نوتیفیکیشن و رینگتون"
    override val incomingSmsNotifToggle = "نمایش نوتیفیکیشن پیامک ورودی"
    override val incomingSmsNotifSubtitle = "نمایش اعلان هنگام دریافت پیامک جدید"
    override val notifPreviewTextToggle = "نمایش متن پیام در نوتیفیکیشن"
    override val notifPreviewTextSubtitle = "در صورت خاموش بودن، متن پیامک برای حفظ حریم خصوصی مخفی می‌شود"
    override val notifVibrateToggle = "لرزش هنگام دریافت پیامک"
    override val smsRingtoneLabel = "صدای زنگ (رینگتون) پیامک"
    override val openSystemChannelSettings = "تنظیمات کانال و صدای سیستم اندروید"
    override val ringtoneDefault = "صدای پیش‌فرض سیستم"
    override val ringtoneSilent = "بی‌صدا"
    override val driveTroubleshootingTitle = "راهنمای رفع خطای ورود و روش‌های جایگزین"
    override val driveFallbackAccountButton = "ورود با حساب گوگل گوشی (روش جایگزین)"
    override val driveSha1Label = "امضای SHA-1 برنامه"
    override val drivePackageLabel = "شناسه بسته (Package)"
    override val driveCopyDiagInfo = "کپی شناسه و SHA-1"
    override val driveCustomClientIdLabel = "شناسه OAuth Client ID (اختیاری برای مرورگر)"
    override val driveBrowserLoginButton = "ورود از طریق مرورگر (PKCE)"
    override val drivePasteTokenLabel = "یا جای‌گذاری مستقیم Access Token گوگل درایو"
    override val driveConnectWithTokenButton = "اتصال با توکن"
    override val driveDiagnosticsHint = "اگر اتصال مستقیم گوگل روی گوشی با خطای 10 یا 12500 مواجه شد، از دکمه «ورود با حساب گوگل گوشی» استفاده کنید یا SHA-1 زیر را در Google Cloud ثبت نمایید."
    override val tabArchive = "آرشیو"
    override val archiveTitle = "آرشیو جستجوها و چت AI"
    override val archiveFilterAll = "همه"
    override val archiveFilterSearches = "جستجوها"
    override val archiveFilterAiChats = "چت‌های AI"
    override val archiveSearchHint = "جستجو در سابقه جستجوها، پاسخ‌های AI یا نتایج..."
    override val saveSearchAction = "ذخیره جستجو"
    override val searchSavedToast = "جستجو در آرشیو ذخیره شد"
    override val recentSearchesLabel = "جستجوهای اخیر"
    override val savedAiChatsLabel = "آرشیو چت‌های AI"
    override val noArchiveItemsTitle = "هنوز موردی در آرشیو ثبت نشده است"
    override val noArchiveItemsBody = "جستجوهای انجام‌شده و گفتگوهای هوش مصنوعی اینجا ذخیره می‌شوند تا هر زمان به نتایج قبلی دسترسی داشته باشید."
    override val clearSearchHistory = "پاکسازی جستجوها"
    override val rerunSearch = "اجرای مجدد"
    override val continueAiChat = "باز کردن در چت AI"
    override val archivedResultsCountLabel = "نتیجه ذخیره‌شده"
    override val messagesCountLabel = "پیام"
    override val matchedItemsBadge = "مورد مرتبط"
    override val originSearchTab = "جستجو"
    override val originSmsBar = "جستجوی پیامک"
    override val originAiChatTab = "چت AI"
    override val originAiTopicsTab = "تاپیک AI"
    override val archivedSnapshotNote = "نمایش نتایج ذخیره‌شده از آرشیو"
    override val threadAiHistoryBanner = "سابقه گفتگوهای AI این رشته پیام"
    override val noThreadAiHistory = "هنوز گفتگوی AI برای این رشته پیامک ثبت نشده است."
    override val markAllAsRead = "علامت‌گذاری همه به عنوان خوانده‌شده"
    override val allMarkedAsRead = "تمام پیام‌ها به عنوان خوانده‌شده علامت‌گذاری شدند"
    override val openArchiveButton = "آرشیو"
    override val exportConversation = "خروجی گفتگو (ذخیره محلی)"
    override val exportAsText = "خروجی متنی خوانا (.txt)"
    override val exportAsJson = "خروجی ساخت‌یافته (.json)"
    override val exportCompletedToast = "فایل گفتگو با موفقیت ذخیره شد"
    override val aiMaxOutputTokensLabel = "حداکثر توکن خروجی"
    override val capabilitySystemSupported = "System Prompt: پشتیبانی می‌شود"
    override val capabilitySystemUnsupported = "System Prompt: ادغام در پیام کاربر"
    override val capabilityTempSupported = "Temperature: پشتیبانی می‌شود"
    override val capabilityTempUnsupported = "Temperature: حذف خودکار"
    override val capabilityJsonSupported = "خروجی JSON: پشتیبانی می‌شود"
    override val aiConstraintsAppliedNote = "محدودیت‌های مدل در حافظه ذخیره و در درخواست‌های بعدی اعمال می‌شوند."
    override val driveLoopbackPkceButton = "ورود با مرورگر (Loopback PKCE خودکار)"
    override val driveLoopbackHint = "با Desktop OAuth Client ID نیازی به ثبت SHA-1 نیست و کد ورود به صورت خودکار دریافت می‌شود."
    override val quickRepliesTitle = "پاسخ سریع"
    override val manageQuickReplies = "ویرایش قالب‌ها"
    override val addQuickReply = "افزودن قالب"
    override val quickReplyInputHint = "متن قالب پاسخ سریع را بنویسید..."
    override val resetDefaults = "بازگردانی پیش‌فرض"
    override val quickReplySentToast = "پاسخ سریع ارسال شد"
    override val toggleQuickReplies = "نمایش/مخفی کردن پاسخ سریع"
    override val openSourceApp = "باز کردن برنامه"
    override val refreshNotifications = "به‌روزرسانی اعلان‌ها"
    override val notificationOpenFailed = "باز کردن برنامه یا لینک مقصد انجام نشد"
    override val destinationAppLabel = "برنامه مقصد"
    override val copyAppId = "کپی شناسه برنامه"
    override val statusRead = "خوانده‌شده"
    override val autoCopyOtpToggle = "کپی خودکار کد تایید پیامک (OTP)"
    override val autoCopyOtpSubtitle = "کد عددی موجود در پیامک‌های تایید و رمز پویا را خودکار در کلیپبورد کپی می‌کند"
    override val notifBlockListTitle = "لیست مسدودسازی اعلان‌ها"
    override val notifBlockListSubtitle = "نادیده گرفتن اعلان‌های برنامه‌ها یا کلیدواژه‌های انتخاب‌شده در آرشیو"
    override val blockedAppsLabel = "برنامه‌ها / پکیج‌های مسدودشده"
    override val blockedKeywordsLabel = "کلیدواژه‌های مسدودشده"
    override val addBlockedAppHint = "نام پکیج (مثلاً com.example.app)"
    override val addBlockedKeywordHint = "کلیدواژه برای نادیده گرفتن..."
    override val addButton = "افزودن"
    override val notifViewList = "اعلان‌ها"
    override val notifViewDashboard = "آمار و روند"
    override val notifTrendsTitle = "حجم اعلان‌ها بر اساس دسته‌بندی"
    override val notifTopSourcesTitle = "پرترافیک‌ترین منابع اعلان"
    override val notifRange7Days = "۷ روز"
    override val notifRange30Days = "۳۰ روز"
    override val notifRangeAllTime = "همه زمان‌ها"
    override val categoryFinance = "مالی"
    override val categorySocial = "اجتماعی"
    override val categoryMessaging = "پیام‌رسان"
    override val categoryShopping = "خرید"
    override val categorySystem = "سیستم"
    override val categoryOther = "سایر"
    override val categoryAll = "همه دسته‌ها"
    override val senderFilterLabel = "فرستنده / برنامه"
    override val aiSummarizeButton = "خلاصه‌سازی AI"
    override val aiSummarizing = "در حال خلاصه‌سازی..."
    override val aiSummaryDialogTitle = "خلاصه گفتگو"
    override val phoneNumbersLabel = "شماره تلفن‌ها"
    override val callNumber = "تماس"
    override val copyToClipboard = "کپی در کلیپبورد"
    override val privateJsonBackupTitle = "پشتیبان محلی JSON (غیررمزگذاری‌شده)"
    override val privateJsonBackupSubtitle = "ذخیره و بازگردانی فایل JSON در پوشه اسناد خصوصی برنامه"
    override val createLocalJsonBackup = "ایجاد بکاپ JSON محلی"
    override val noLocalJsonBackups = "هنوز فایل بکاپ JSON محلی ذخیره نشده است."
    override val restoreAction = "بازگردانی"
    override val deleteAction = "حذف"
    override val swipeDeletedToast = "اعلان حذف شد"
    override val swipeMarkedReadToast = "خوانده‌شده علامت‌گذاری شد"
    override val notificationDetailTitle = "جزئیات اعلان"
    override val waitForReplyTitle = "انتظار پاسخ"
    override val waitForReplyEnable = "انتظار برای پاسخ"
    override val waitForReplyStop = "توقف انتظار"
    override val waitForReplyActiveBadge = "در انتظار"
    override val waitForReplyReceivedBadge = "پاسخ جدید!"
    override val waitForReplyBannerWaiting = "انتظار پاسخ فعال است • بررسی هر"
    override val waitForReplyBannerReceived = "پاسخ خوانده‌نشده دریافت شد! تکرار هشدار هر"
    override val waitForReplyEnabledToast = "حالت انتظار برای پاسخ فعال شد"
    override val waitForReplyStoppedToast = "انتظار برای پاسخ متوقف شد"
    override val waitForReplySettingsSubtitle = "در صورت دریافت پیام از فرستنده مشخص‌شده با نوتیفیکیشن بزرگ هشدار می‌دهد و هر N دقیقه تا زمان خوانده شدن تکرار می‌کند"
    override val waitForReplyIntervalLabel = "فاصله زمانی بررسی و تکرار هشدار"
    override val waitForReplyMinutesUnit = "دقیقه"
    override val waitForReplyVibrateToggle = "لرزش شدید برای هشدار انتظار پاسخ"
    override val waitForReplyTestAlertButton = "تست نوتیفیکیشن بزرگ هشدار"
    override val waitForReplyActiveListTitle = "فرستنده‌های در حال انتظار"
    override val waitForReplyNoActive = "مورد فعالی وجود ندارد. از داخل هر گفتگوی پیامکی دکمه انتظار پاسخ را فعال کنید."
    override val waitForReplyTestSentToast = "اعلان آزمایشی ارسال شد"
    override val sectionLocalAi = "هوش مصنوعی آفلاین (مدل زبانی لوکال فارسی)"
    override val localAiSubtitle = "دانلود مدل کم‌حجم موبایلی با درک فارسی برای استفاده آفلاین هنگام در دسترس نبودن API"
    override val localAiModeLabel = "حالت اجرای هوش مصنوعی"
    override val localAiModeFallback = "API + پشتیبان لوکال"
    override val localAiModeLocalOnly = "فقط لوکال (آفلاین)"
    override val localAiModeCloudOnly = "فقط API ابری"
    override val localAiStorageKeepNote = "مدل‌ها در پوشه Downloads/AiSmsModels (یا پوشه انتخابی شما) ذخیره می‌شوند و با حذف برنامه پاک نمی‌شوند."
    override val pickModelFolderButton = "انتخاب پوشه"
    override val importModelFileButton = "افزودن فایل مدل"
    override val scanDownloadsModelsButton = "جستجوی مدل‌های ذخیره‌شده"
    override val downloadModelButton = "دانلود"
    override val cancelDownloadButton = "لغو"
    override val useModelButton = "انتخاب"
    override val activeModelBadge = "فعال"
    override val testLocalModelButton = "تست مدل لوکال (فارسی)"
    override val persianBadgeLabel = "فارسی"
    override val keptAfterUninstallBadge = "حفظ پس از حذف برنامه"
    override val scheduleSmsTitle = "ارسال زمان‌بندی‌شده پیامک"
    override val scheduleSmsAction = "زمان‌بندی"
    override val scheduledSmsListTitle = "پیامک‌های زمان‌بندی‌شده"
    override val noScheduledSms = "هنوز پیامک زمان‌بندی‌شده‌ای ثبت نشده است."
    override val scheduledSmsAddedToast = "پیامک با موفقیت زمان‌بندی شد"
    override val scheduledSmsCancelledToast = "ارسال زمان‌بندی‌شده لغو شد"
    override val sendNowButton = "ارسال الان"
    override val pickDateButton = "انتخاب تاریخ"
    override val pickTimeButton = "انتخاب ساعت"
    override val presetIn15Min = "۱۵ دقیقه دیگر"
    override val presetIn1Hour = "۱ ساعت دیگر"
    override val presetIn3Hours = "۳ ساعت دیگر"
    override val presetTomorrow9Am = "فردا ساعت ۹"
    override val statusPending = "در صف ارسال"
    override val statusCancelled = "لغو شده"
    override val stopGeneration = "توقف پردازش"
    override val generationStoppedNotice = "پردازش توسط کاربر متوقف شد."
    override val telemetryTitle = "پایش منابع هوش مصنوعی محلی"
    override val telemetryRamLabel = "رم"
    override val telemetryCpuLabel = "پردازنده"
    override val telemetryTempLabel = "دما"
    override val telemetryBatteryLabel = "باتری"
    override val telemetryThermalLabel = "وضعیت حرارتی"
    override val telemetryHeapLabel = "حافظه برنامه"
    override val telemetryExpand = "نمایش گراف‌ها"
    override val telemetryCollapse = "جمع کردن پایشگر"
    override val telemetryActiveLocalAi = "هوش مصنوعی محلی فعال"
    override val localAiOffloadLabel = "تخلیه خودکار مدل از رم (Offload)"
    override val localAiOffloadDesc = "پس از مدت بیکاری، مدل از رم خارج می‌شود و در صورت نیاز مجدداً خودکار بارگذاری می‌گردد."
    override val localAiOffloadNever = "خاموش"
    override val localAiOffloadNowButton = "تخلیه از رم"
    override val localAiStateLoaded = "بارگذاری‌شده در رم"
    override val localAiStateLoading = "در حال بارگذاری..."
    override val localAiStateOffloaded = "تخلیه‌شده (بارگذاری خودکار هنگام نیاز)"
    override val localAiGrantDefaultFolderButton = "انتخاب پوشه پیش‌فرض AiSmsModels"
    override val localAiReinstallScanHint = "در اندروید ۱۱ به بالا، برای شناسایی مدل‌های نصب قبلی در پوشه Downloads/AiSmsModels یک‌بار دسترسی به آن پوشه را تایید کنید."
    override val defaultSmsRestrictedTitle = "محدودیت امنیتی اندروید"
    override val defaultSmsRestrictedBody = "در اندروید ۱۳ تا ۱۶، برنامه‌هایی که خارج از گوگل‌پلی نصب می‌شوند و دسترسی پیامک یا خواندن اعلان دارند، تا زمان آزادسازی «تنظیمات محدودشده» نمی‌توانند پیام‌رسان پیش‌فرض شوند."
    override val defaultSmsRestrictedStep1 = "۱. روی «تنظیمات برنامه» بزنید، از منوی سه‌نقطه (⋮) بالای صفحه گزینه «اجازه به تنظیمات محدودشده» (Allow restricted settings) را بزنید و با اثرانگشت یا رمز تایید کنید."
    override val defaultSmsRestrictedStep2 = "۲. سپس روی «برنامه‌های پیش‌فرض» بزنید، وارد بخش پیامک (SMS app) شوید و این برنامه را انتخاب کنید."
    override val defaultSmsRestrictedStep3 = "۳. اگر گزینه سه‌نقطه نمایش داده نمی‌شود، در گوشی‌های سامسونگ «Auto Blocker» یا در شیائومی بخش امنیت/مجوزهای برنامه را بررسی کنید."
    override val defaultSmsRestrictedNote = "درخواست اولیه فقط شامل مجوزهای اصلی پیامک است؛ مخاطبین و اعلان‌ها را می‌توانید جداگانه در تنظیمات فعال کنید."
    override val defaultSmsHelpButton = "رفع خطای پیش‌فرض نشدن پیام‌رسان"
    override val openDefaultAppsSettings = "برنامه‌های پیش‌فرض"
    override val retryAction = "تلاش مجدد"
    override val enableContactsOptionalButton = "دسترسی مخاطبین (اختیاری)"
    override val enableNotificationsOptionalButton = "دسترسی نمایش اعلان (اختیاری)"
    override val forwardMessage = "فوروارد"
    override val forwardTitle = "فوروارد پیام"
    override val forwardSelectRecipient = "انتخاب گفتگو یا مخاطب"
    override val forwardManualPhoneHint = "شماره تلفن مقصد را وارد کنید..."
    override val forwardSendButton = "ارسال فوروارد"
    override val forwardedToast = "پیام فوروارد شد"
    override val smsSortOrderLabel = "نحوه مرتب‌سازی پیامک‌ها"
    override val smsSortUnreadFirst = "خوانده‌نشده‌ها اول (جدید به قدیم)"
    override val smsSortNewestFirst = "تاریخ دریافت (جدید به قدیم)"
    override val smsSortOldestFirst = "تاریخ دریافت (قدیم به جدید)"
    override val smsSortNameAsc = "بر اساس نام (الف تا ی)"
    override val filtersButton = "فیلترها"
    override val clearAllFilters = "پاک کردن"
    override val filterUnreadOnly = "فقط خوانده‌نشده"
    override val filterWithLinks = "دارای لینک"
    override val notifActionMarkRead = "خوانده شد"
    override val notifActionReply = "پاسخ سریع"
    override val notifReplyHint = "پاسخ خود را بنویسید..."
    override val notifReplySent = "پاسخ ارسال شد"
    override val notifReplyFailed = "ارسال پاسخ ناموفق بود"
    override val scrollToBottom = "رفتن به انتهای لیست"
    override val sectionWebHost = "هاست لوکال (دسترسی تحت وب)"
    override val webHostSubtitle = "راه‌اندازی سرور وب داخلی روی شبکه وای‌فای (مثلاً 192.168.1.x:4040) تا تمام قابلیت‌های برنامه از طریق مرورگر در دسترس باشد."
    override val webHostEnableToggle = "فعال‌سازی هاست لوکال"
    override val webHostStatusRunning = "در حال اجرا"
    override val webHostStatusStopped = "متوقف"
    override val webHostPortLabel = "پورت (Port)"
    override val webHostPortError = "پورت معتبر بین ۱۰۲۴ تا ۶۵۵۳۵ وارد کنید"
    override val webHostPinLabel = "رمز ورود (PIN)"
    override val webHostPinHint = "۴ تا ۲۴ کاراکتر"
    override val webHostRegeneratePin = "رمز جدید"
    override val webHostAllowLanToggle = "دسترسی از شبکه وای‌فای (LAN)"
    override val webHostAllowLanSubtitle = "در صورت غیرفعال بودن، فقط از همین گوشی (127.0.0.1) قابل دسترسی است."
    override val webHostUrlLabel = "آدرس تحت وب"
    override val webHostCopyUrl = "کپی آدرس"
    override val webHostOpenBrowser = "باز کردن"
    override val webHostUrlCopiedToast = "آدرس وب کپی شد"
    override val webHostPinCopiedToast = "رمز ورود کپی شد"
    override val webHostSecurityNote = "ورود از مرورگر نیازمند این رمز است. نشست‌ها فقط در حافظه رم نگهداری می‌شوند و با توقف سرور پاک می‌گردند."
    override val webHostFutureNote = "زیرساخت API توسعه‌پذیر برای قابلیت‌های آینده."
    override val webHostStopAction = "توقف"
    override val webHostNotificationTitle = "هاست لوکال در حال اجرا است"
    override val webHostActiveConnections = "درخواست‌های فعال"
    override val copyPhoneNumber = "کپی شماره"
    override val phoneCopiedToast = "شماره تلفن کپی شد"
    override val dialerOpenFailed = "باز کردن شماره‌گیر انجام نشد"
    override val tabCategories = "دسته‌بندی موضوعی"
    override val categoriesTitle = "دسته‌بندی موضوعی پیامک‌ها"
    override val sectionTopicCategorization = "دسته‌بندی موضوعی خودکار با هوش مصنوعی"
    override val autoCategorizeToggle = "فعال‌سازی دسته‌بندی خودکار با AI"
    override val autoCategorizeSubtitle = "بررسی محتوای پیامک‌ها توسط هوش مصنوعی و قرار دادن آن‌ها در دسته‌های موضوعی مناسب"
    override val autoCategorizeIncomingToggle = "بررسی خودکار پیامک‌های دریافتی جدید"
    override val categorizePromptLabel = "پرامپت پیش‌فرض دسته‌بندی AI"
    override val resetPromptDefault = "بازگردانی پیش‌فرض"
    override val openCategoriesButton = "مشاهده بخش دسته‌بندی موضوعی"
    override val scanMessagesButton = "بررسی پیامک‌ها با هوش مصنوعی"
    override val stopScanButton = "توقف بررسی"
    override val scanRangeLabel = "بازه زمانی بررسی"
    override val scanReclassifyToggle = "بررسی مجدد پیامک‌های دسته‌بندی‌شده"
    override val scanAllTime = "همه زمان‌ها"
    override val scanLast7Days = "۷ روز اخیر"
    override val scanLast30Days = "۳۰ روز اخیر"
    override val scanLast90Days = "۹۰ روز اخیر"
    override val addCategoryButton = "دسته جدید"
    override val renameCategoryTitle = "ویرایش دسته‌بندی"
    override val categoryNameHint = "نام دسته (مثلاً بانکی)"
    override val categoryDescHint = "توضیحات (اختیاری)"
    override val assignCategoryAction = "دسته‌بندی پیام"
    override val removeCategoryAction = "حذف از دسته‌بندی"
    override val selectCategoryTitle = "انتخاب دسته موضوعی"
    override val noCategoriesYetTitle = "هنوز دسته‌بندی موضوعی ایجاد نشده"
    override val noCategoriesYetBody = "برای سازمان‌دهی پیامک‌ها، اسکن هوشمند را اجرا کنید یا یک دسته جدید بسازید."
    override val aiBadgeLabel = "هوش مصنوعی"
    override val manualBadgeLabel = "دستی"
    override val uncategorizedLabel = "بدون دسته"
    override val categoryUpdatedToast = "دسته‌بندی ذخیره شد"
    override val categoryDeletedToast = "دسته‌بندی حذف شد"
    override val webHostLiveAlertsToggle = "هشدار زنده در مرورگر"
    override val scrollToTop = "رفتن به ابتدای لیست"
    override val bulkSmsTitle = "ارسال پیامک گروهی"
    override val bulkSmsModeText = "لیست شماره"
    override val bulkSmsModeFile = "فایل اکسل / CSV"
    override val bulkSmsPhoneListHint = "شماره تلفن‌ها را با خط جدید، کاما یا نقطه‌ویرگول وارد کنید..."
    override val bulkSmsDeduplicateToggle = "حذف شماره‌های تکراری"
    override val bulkSmsPickFileButton = "انتخاب فایل اکسل / CSV"
    override val bulkSmsFileHint = "ردیف اول فایل باید عنوان ستون‌ها باشد (مثل شماره تلفن، نام، شرکت، رتبه). فایل‌های قدیمی .xls را به .xlsx یا .csv تبدیل کنید."
    override val bulkSmsPhoneColumnLabel = "ستون شماره تلفن"
    override val bulkSmsPlaceholdersLabel = "برای درج در متن پیام روی ستون بزنید:"
    override val bulkSmsTemplateLabel = "قالب متن پیامک"
    override val bulkSmsTemplateHint = "مثال: {نام} گرامی سلام، شماره شما {شماره تلفن} و شرکت شما {شرکت} و رتبه شما {رتبه} می‌باشد."
    override val bulkSmsPreviewTitle = "پیش‌نمایش شخصی‌سازی‌شده"
    override val bulkSmsDelayLabel = "فاصله بین ارسال‌ها"
    override val bulkSmsStartButton = "ارسال گروهی پیامک"
    override val bulkSmsStopButton = "توقف ارسال"
    override val bulkSmsConfirmTitle = "تایید ارسال گروهی"
    override val bulkSmsNoRecipients = "هنوز مخاطب معتبری شناسایی نشده است."
    override val bulkSmsRowsLoaded = "ردیف"
    override val bulkSmsColumnsLabel = "ستون"
    override val bulkSmsClearFile = "پاک کردن"
    override val bulkSmsSentCount = "ارسال‌شده"
    override val bulkSmsFailedCount = "ناموفق"
    override val bulkSmsResultsTitle = "گزارش ارسال"
    override val bulkSmsSendPermissionMissing = "ابتدا مجوز ارسال پیامک (SEND_SMS) را فعال کنید."
    override val bulkSmsOffloadActionShort = "تخلیه رم"
    override val muteSender = "بی‌صدا کردن"
    override val unmuteSender = "رفع بی‌صدا"
    override val senderMutedBadge = "بی‌صدا"
    override val senderMutedToast = "اعلان‌های این مخاطب بی‌صدا شد"
    override val senderUnmutedToast = "اعلان‌های این مخاطب فعال شد"
    override val mutedSendersTitle = "مخاطبین بی‌صدا شده (Muted)"
    override val mutedSendersEmpty = "هیچ مخاطبی بی‌صدا نشده است. از داخل گفتگو یا با نگه داشتن روی گفتگو می‌توانید پیام‌های یک مخاطب را بی‌صدا کنید."
    override val fabMenuNewSms = "پیام جدید"
    override val fabMenuBulkSms = "ارسال پیامک گروهی"
    override val fabMenuBulkReports = "گزارش پیامک‌های گروهی"
    override val fabMenuClose = "بستن"
    override val bulkSmsPlainMessageLabel = "متن پیامک (یکسان برای همه شماره‌ها)"
    override val bulkSmsPlainMessageHint = "متن پیامکی که برای همه شماره‌های لیست ارسال می‌شود را بنویسید..."
    override val bulkSmsPlainModeNote = "در حالت لیست شماره، یک متن یکسان به همه شماره‌ها ارسال می‌شود. برای شخصی‌سازی با {عنوان ستون} از حالت فایل اکسل / CSV استفاده کنید."
    override val bulkSmsCustomDelayLabel = "زمان دلخواه بین هر ارسال (ثانیه)"
    override val bulkSmsCustomDelayHint = "مثلاً 0، 0.5، 2، 10"
    override val bulkSmsRetryTitle = "تکرار ارسال پیامک‌های دلیور نشده"
    override val bulkSmsRetryToggle = "تکرار خودکار پیامک‌های ناموفق / دلیور نشده"
    override val bulkSmsRetryIntervalSeconds = "فاصله هر تکرار (ثانیه)"
    override val bulkSmsRetryMaxAttempts = "تعداد دفعات تکرار"
    override val bulkSmsReportsButton = "گزارش‌ها"
    override val smsRetrySectionTitle = "تکرار خودکار ارسال پیامک‌های دلیور نشده"
    override val smsRetryEnabledLabel = "تکرار خودکار پیامک‌های ناموفق / دلیور نشده"
    override val smsRetryIntervalLabel = "بازه زمانی هر تکرار (ثانیه)"
    override val smsRetryMaxLabel = "حداکثر تعداد دفعات تکرار"
    override val smsRetryHint = "پیامک‌های ارسالی که ارسال یا تحویل آن‌ها ناموفق باشد به صورت خودکار با بازه زمانی مشخص دوباره ارسال می‌شوند."
    override val bulkReportsTitle = "گزارش پیامک‌های گروهی"
    override val bulkReportsEmpty = "هنوز گزارشی از ارسال پیامک گروهی ثبت نشده است."
    override val bulkReportsFilterAll = "همه"
    override val bulkReportsFilterDelivered = "تحویل‌شده"
    override val bulkReportsFilterSent = "ارسال‌شده"
    override val bulkReportsFilterRetrying = "در انتظار تکرار"
    override val bulkReportsFilterFailed = "ناموفق"
    override val bulkReportsRetryFailedNow = "تکرار ناموفق‌ها"
    override val bulkReportsExportCsv = "خروجی CSV"
    override val bulkReportsExportText = "خروجی TXT"
    override val bulkReportsDelete = "حذف گزارش"
    override val bulkReportsAttemptLog = "تاریخچه تلاش‌ها"
    override val bulkReportsAttemptsLabel = "تلاش"
    override val bulkReportsRetriedCount = "تکرارشده"
    override val bulkReportsViewReport = "مشاهده گزارش"
}

fun englishStrings(): AppStrings = EnglishStrings

fun persianStrings(): AppStrings = PersianStrings

val LocalStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
val LocalIsPersian = staticCompositionLocalOf { false }
