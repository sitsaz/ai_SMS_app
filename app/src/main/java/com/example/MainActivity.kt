package com.example

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.data.drive.GoogleDriveAuthHelper
import com.example.data.drive.PkceSession
import com.google.android.gms.auth.api.identity.Identity
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AssistChip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import com.example.core.compat.AndroidCompat
import com.example.core.links.DeepLinkTarget
import com.example.core.links.LinkExtractor
import com.example.core.links.NotificationDeepLinkParser
import com.example.core.localization.DateFormatter
import com.example.core.localization.DateUtils
import com.example.core.localization.LocalCalendarMode
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.core.localization.resolveIsPersian
import com.example.data.archive.ConversationExportFormat
import com.example.data.search.ArchiveItemSource
import com.example.data.search.SearchResultItem
import com.example.ui.components.ClickableNotificationText
import com.example.ui.components.DefaultSmsRestrictedDialog
import com.example.ui.components.DeviceTelemetryHud
import com.example.ui.components.SmsPermissionRationaleDialog
import com.example.ui.components.SmsPermissionSettingsDialog
import com.example.sms.BulkCampaignOptions
import com.example.ui.navigation.AIChatRoute
import com.example.ui.navigation.ArchiveRoute
import com.example.ui.navigation.BulkReportsRoute
import com.example.ui.navigation.BulkSmsRoute
import com.example.ui.navigation.CategoriesRoute
import com.example.ui.navigation.MessagesRoute
import com.example.ui.navigation.NotificationsRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.ThreadRoute
import com.example.ui.screens.AIChatScreen
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.BulkReportsScreen
import com.example.ui.screens.BulkSmsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.SearchAndAiScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThreadScreen
import com.example.ui.theme.AiSmsManagerTheme
import com.example.ui.viewmodel.AiChatViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SearchAndAiViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_DESTINATION = NotificationDeepLinkParser.EXTRA_OPEN_DESTINATION
        const val EXTRA_OPEN_THREAD_ID = NotificationDeepLinkParser.EXTRA_OPEN_THREAD_ID
        const val EXTRA_OPEN_ADDRESS = NotificationDeepLinkParser.EXTRA_OPEN_ADDRESS
        const val EXTRA_OPEN_MESSAGE_ID = NotificationDeepLinkParser.EXTRA_OPEN_MESSAGE_ID
        const val EXTRA_OPEN_TOPIC_ID = NotificationDeepLinkParser.EXTRA_OPEN_TOPIC_ID
    }

    private var launchIntentState by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        launchIntentState = intent
        setContent {
            val settingsVm: SettingsViewModel = viewModel()
            val settings by settingsVm.settings.collectAsStateWithLifecycle()
            val calendarMode by settingsVm.calendarMode.collectAsStateWithLifecycle()
            val isPersian = settings.language.resolveIsPersian()

            AiSmsManagerTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                isPersian = isPersian,
                calendarMode = calendarMode
            ) {
                AiSmsManagerRoot(
                    settingsVm = settingsVm,
                    pendingIntent = launchIntentState,
                    onConsumeIntent = { launchIntentState = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchIntentState = intent
    }
}

@Composable
private fun AiSmsManagerRoot(
    settingsVm: SettingsViewModel,
    pendingIntent: Intent?,
    onConsumeIntent: () -> Unit
) {
    val mainVm: MainViewModel = viewModel()
    val searchAiVm: SearchAndAiViewModel = viewModel()
    val aiChatVm: AiChatViewModel = viewModel()
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    val calendarMode = LocalCalendarMode.current

    val settings by settingsVm.settings.collectAsStateWithLifecycle()
    val testState by settingsVm.testState.collectAsStateWithLifecycle()
    val modelsState by settingsVm.modelsState.collectAsStateWithLifecycle()
    val driveState by settingsVm.driveState.collectAsStateWithLifecycle()
    val conversations by mainVm.conversations.collectAsStateWithLifecycle()
    val contacts by mainVm.contacts.collectAsStateWithLifecycle()
    val notifications by mainVm.notifications.collectAsStateWithLifecycle()
    val replyWatches by mainVm.replyWatches.collectAsStateWithLifecycle()
    val mutedSmsSenders by mainVm.mutedSmsSenders.collectAsStateWithLifecycle()
    val scheduledSmsList by mainVm.scheduledSmsList.collectAsStateWithLifecycle()
    val isSyncing by mainVm.isSyncing.collectAsStateWithLifecycle()
    val systemStatus by mainVm.systemStatus.collectAsStateWithLifecycle()
    val isSmsSearchExpanded by mainVm.isSmsSearchExpanded.collectAsStateWithLifecycle()
    val smsSearchQuery by mainVm.smsSearchQuery.collectAsStateWithLifecycle()
    val smsSearchResults by mainVm.smsSearchResults.collectAsStateWithLifecycle()

    val filterState by searchAiVm.filterState.collectAsStateWithLifecycle()
    val localResults by searchAiVm.localResults.collectAsStateWithLifecycle()
    val availableSenders by searchAiVm.availableSenders.collectAsStateWithLifecycle()
    val topics by searchAiVm.topics.collectAsStateWithLifecycle()
    val activeTopicId by searchAiVm.activeTopicId.collectAsStateWithLifecycle()
    val activeTopic by searchAiVm.activeTopic.collectAsStateWithLifecycle()
    val chatMessages by searchAiVm.chatMessages.collectAsStateWithLifecycle()
    val isAiSending by searchAiVm.isAiSending.collectAsStateWithLifecycle()
    val isTopicsSummarizing by searchAiVm.isSummarizing.collectAsStateWithLifecycle()
    val topicsSummaryText by searchAiVm.topicSummaryDialogText.collectAsStateWithLifecycle()
    val showScopeSheet by searchAiVm.showScopeSheet.collectAsStateWithLifecycle()
    val pendingQuestion by searchAiVm.pendingQuestion.collectAsStateWithLifecycle()
    val scopeDraft by searchAiVm.scopeDraft.collectAsStateWithLifecycle()
    val draftCounts by searchAiVm.draftCounts.collectAsStateWithLifecycle()
    val xmlPreview by searchAiVm.xmlPreview.collectAsStateWithLifecycle()
    val recentSearches by searchAiVm.recentSearches.collectAsStateWithLifecycle()
    val searchHistory by searchAiVm.searchHistory.collectAsStateWithLifecycle()
    val aiChatArchive by searchAiVm.aiChatArchive.collectAsStateWithLifecycle()
    val selectedArchivedSearch by searchAiVm.selectedArchivedSearch.collectAsStateWithLifecycle()
    val selectedArchivedAiChat by searchAiVm.selectedArchivedAiChat.collectAsStateWithLifecycle()
    val searchSavedTick by searchAiVm.searchSavedTick.collectAsStateWithLifecycle()
    val localBackups by settingsVm.localBackups.collectAsStateWithLifecycle()
    val localModelDownloadState by settingsVm.localModelDownloadState.collectAsStateWithLifecycle()
    val localModelStatusMessage by settingsVm.localModelStatusMessage.collectAsStateWithLifecycle()
    val localModelStatusIsError by settingsVm.localModelStatusIsError.collectAsStateWithLifecycle()
    val isTestingLocalModel by settingsVm.isTestingLocalModel.collectAsStateWithLifecycle()
    val localEngineState by settingsVm.localEngineState.collectAsStateWithLifecycle()
    val webHostStatus by settingsVm.webHostStatus.collectAsStateWithLifecycle()

    val showDefaultSmsBanner by mainVm.shouldShowDefaultSmsBanner.collectAsStateWithLifecycle()
    val telemetryMonitor = remember(context) {
        (context.applicationContext as AiSmsApplication).container.deviceTelemetryMonitor
    }
    val telemetrySnapshot by telemetryMonitor.state.collectAsStateWithLifecycle()
    val categorizationManager = remember(context) {
        (context.applicationContext as AiSmsApplication).container.smsCategorizationManager
    }
    val smsCategories by categorizationManager.observeCategoriesWithCounts()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val categorizedMessages by categorizationManager.observeCategorizedMessages(categoryId = null)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val categorizationBatchState by categorizationManager.batchState.collectAsStateWithLifecycle()
    val bulkSmsManager = remember(context) {
        (context.applicationContext as AiSmsApplication).container.bulkSmsManager
    }
    val bulkLoadedTable by bulkSmsManager.loadedTable.collectAsStateWithLifecycle()
    val bulkSendState by bulkSmsManager.sendState.collectAsStateWithLifecycle()
    val bulkCampaignSummaries by bulkSmsManager.observeCampaignSummaries()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val clipboard = LocalClipboardManager.current

    var selectedNotificationDetail by remember { mutableStateOf<SearchResultItem?>(null) }
    var showSmsRationaleDialog by remember { mutableStateOf(false) }
    var showSmsSettingsDialog by remember { mutableStateOf(false) }
    var showDefaultSmsRestrictedDialog by remember { mutableStateOf(false) }
    var hasPromptedSmsPermissionsOnce by remember { mutableStateOf(false) }
    var pendingPkceSession by remember { mutableStateOf<PkceSession?>(null) }
    var pendingFallbackAccountEmail by remember { mutableStateOf<String?>(null) }
    var pendingExportText by remember { mutableStateOf<String?>(null) }
    val activity = remember(context) { AndroidCompat.findActivity(context) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPromptedSmsPermissionsOnce = true
        mainVm.syncAllIfPermitted()
        val hasCoreSms = AndroidCompat.hasCoreSmsPermissions(context)
        if (!hasCoreSms && results.isNotEmpty()) {
            if (AndroidCompat.shouldShowSmsRationale(activity)) {
                showSmsRationaleDialog = true
            } else {
                showSmsSettingsDialog = true
            }
        }
    }

    val optionalPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        mainVm.refreshSystemStatuses()
        mainVm.syncAllIfPermitted()
    }

    val defaultSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        mainVm.refreshSystemStatuses()
        mainVm.syncAllIfPermitted()
        if (!AndroidCompat.isDefaultSmsApp(context)) {
            showDefaultSmsRestrictedDialog = true
        }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val data = res.data
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri == null) {
                settingsVm.setSmsRingtone(AndroidCompat.RINGTONE_SILENT_VALUE, strings.ringtoneSilent)
                AndroidCompat.ensureSmsNotificationChannel(
                    context = context,
                    title = strings.tabMessages,
                    channelVersion = settings.notificationChannelVersion + 1,
                    ringtoneUriString = AndroidCompat.RINGTONE_SILENT_VALUE,
                    vibrate = settings.notificationVibrate
                )
            } else {
                val uriStr = pickedUri.toString()
                val title = AndroidCompat.resolveRingtoneTitle(context, uriStr, isPersian)
                settingsVm.setSmsRingtone(uriStr, title)
                AndroidCompat.ensureSmsNotificationChannel(
                    context = context,
                    title = strings.tabMessages,
                    channelVersion = settings.notificationChannelVersion + 1,
                    ringtoneUriString = uriStr,
                    vibrate = settings.notificationVibrate
                )
            }
        }
    }

    val driveRecoverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val email = pendingFallbackAccountEmail
        if (res.resultCode == Activity.RESULT_OK && !email.isNullOrBlank()) {
            settingsVm.connectDriveWithGoogleAccount(email, isPersian) {
                settingsVm.onDriveAuthFailed(
                    if (isPersian) "تایید مجدد Google Drive تکمیل نشد." else "Google Drive consent incomplete."
                )
            }
        } else if (res.resultCode != Activity.RESULT_OK) {
            settingsVm.onDriveAuthFailed(
                if (isPersian) "تایید دسترسی Google Drive لغو شد." else "Google Drive authorization cancelled."
            )
        }
    }

    val driveAccountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val email = res.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim().orEmpty()
            if (email.isNotBlank()) {
                pendingFallbackAccountEmail = email
                settingsVm.connectDriveWithGoogleAccount(email, isPersian) { recoverIntent ->
                    driveRecoverLauncher.launch(recoverIntent)
                }
            }
        } else {
            settingsVm.setDriveTroubleshootingVisible(true)
        }
    }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        try {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(activityResult.data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                settingsVm.onDriveAuthorized(token, isPersian)
            } else {
                settingsVm.onDriveAuthFailed(
                    if (isPersian) "توکن دسترسی Google Drive دریافت نشد." else "Google Drive access token was empty."
                )
            }
        } catch (e: Exception) {
            settingsVm.onDriveAuthException(e, isPersian)
        }
    }

    val connectGoogleDrive = {
        val targetActivity = activity
        if (targetActivity == null) {
            settingsVm.onDriveAuthFailed("Activity unavailable")
        } else {
            Identity.getAuthorizationClient(targetActivity)
                .authorize(settingsVm.buildDriveAuthorizationRequest())
                .addOnSuccessListener { result ->
                    val pendingIntent = result.pendingIntent
                    if (result.hasResolution() && pendingIntent != null) {
                        driveAuthLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    } else {
                        val token = result.accessToken
                        if (!token.isNullOrBlank()) {
                            settingsVm.onDriveAuthorized(token, isPersian)
                        } else {
                            settingsVm.onDriveAuthFailed(
                                if (isPersian) "توکن Google Drive دریافت نشد." else "No access token returned."
                            )
                        }
                    }
                }
                .addOnFailureListener { e ->
                    settingsVm.onDriveAuthException(e, isPersian)
                }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = settingsVm.exportLocalBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }.onSuccess {
                    settingsVm.setLocalDriveMessage(
                        if (isPersian) "فایل بکاپ با موفقیت ذخیره شد." else "Backup JSON saved."
                    )
                }.onFailure { err ->
                    settingsVm.setLocalDriveMessage(
                        err.localizedMessage ?: "Export failed",
                        isError = true
                    )
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Cannot read selected file")
                }.onSuccess { rawJson ->
                    settingsVm.importLocalBackupJson(rawJson, isPersian)
                }.onFailure { err ->
                    settingsVm.setLocalDriveMessage(
                        err.localizedMessage ?: "Import failed",
                        isError = true
                    )
                }
            }
        }
    }

    val pickModelFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            settingsVm.setCustomModelFolderUri(treeUri.toString(), isPersian)
        }
    }

    val importLocalModelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { docUri ->
        if (docUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    docUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            settingsVm.importLocalModelUri(docUri, isPersian)
        }
    }

    val exportConversationTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val payload = pendingExportText
        pendingExportText = null
        if (uri != null && payload != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }.onSuccess {
                    Toast.makeText(context, strings.exportCompletedToast, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Export failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val exportConversationJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = pendingExportText
        pendingExportText = null
        if (uri != null && payload != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }.onSuccess {
                    Toast.makeText(context, strings.exportCompletedToast, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Export failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val startConversationExport: (String, ConversationExportFormat, String) -> Unit = { prefix, format, content ->
        val safePrefix = prefix.replace(Regex("""[^a-zA-Z0-9_-]"""), "_").take(32).ifBlank { "export" }
        val fileName = "${safePrefix}_${System.currentTimeMillis()}.${format.extension}"
        pendingExportText = content
        when (format) {
            ConversationExportFormat.TEXT -> exportConversationTxtLauncher.launch(fileName)
            ConversationExportFormat.JSON -> exportConversationJsonLauncher.launch(fileName)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isAppResumed = true
                    mainVm.ensureSmsObserverRegistered()
                    settingsVm.triggerAutoBackupIfDue()
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isAppResumed = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(settings.isLocalAiReady, isAppResumed) {
        if (settings.isLocalAiReady && isAppResumed) {
            telemetryMonitor.start()
        } else {
            telemetryMonitor.stop()
        }
    }
    DisposableEffect(telemetryMonitor) {
        onDispose { telemetryMonitor.stop() }
    }

    // Handle external sms:/smsto:, OAuth PKCE redirect, or notification click intents
    LaunchedEffect(pendingIntent) {
        val intent = pendingIntent ?: return@LaunchedEffect
        val dataUri = intent.data
        if (intent.action == Intent.ACTION_VIEW &&
            dataUri != null &&
            dataUri.scheme == context.packageName &&
            dataUri.path == "/oauth2redirect"
        ) {
            val session = pendingPkceSession
            if (session != null) {
                settingsVm.completeBrowserPkce(session, dataUri.toString(), isPersian)
                pendingPkceSession = null
            }
            onConsumeIntent()
            return@LaunchedEffect
        }

        when (val target = NotificationDeepLinkParser.parse(intent)) {
            is DeepLinkTarget.Thread -> {
                val resolvedAddress = target.address.ifBlank {
                    conversations.firstOrNull { it.threadId == target.threadId }?.address.orEmpty()
                }
                if (resolvedAddress.isNotBlank()) {
                    navController.navigate(ThreadRoute(target.threadId, resolvedAddress, target.messageId)) {
                        launchSingleTop = true
                    }
                } else {
                    navController.navigate(MessagesRoute) { launchSingleTop = true }
                }
                onConsumeIntent()
            }
            is DeepLinkTarget.AiTopic -> {
                navController.navigate(AIChatRoute(topicId = target.topicId)) {
                    launchSingleTop = true
                }
                onConsumeIntent()
            }
            DeepLinkTarget.Notifications -> {
                navController.navigate(NotificationsRoute) { launchSingleTop = true }
                onConsumeIntent()
            }
            DeepLinkTarget.Archive -> {
                navController.navigate(ArchiveRoute) { launchSingleTop = true }
                onConsumeIntent()
            }
            is DeepLinkTarget.ComposeRecipient -> {
                val resolvedThread = mainVm.resolveThreadForAddress(target.recipient)
                navController.navigate(ThreadRoute(resolvedThread, target.recipient, -1L)) {
                    launchSingleTop = true
                }
                onConsumeIntent()
            }
            null -> Unit
        }
    }

    val launchRingtonePicker = {
        val existingUri: Uri? = when {
            settings.smsRingtoneUri == AndroidCompat.RINGTONE_SILENT_VALUE -> null
            settings.smsRingtoneUri.isNotBlank() -> runCatching { Uri.parse(settings.smsRingtoneUri) }.getOrNull()
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, strings.smsRingtoneLabel)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
        }
        ringtonePickerLauncher.launch(pickerIntent)
    }

    val launchSystemPermissionPrompt = {
        permissionsLauncher.launch(AndroidCompat.requiredCoreSmsPermissions())
    }

    val requestAllNeededPermissions = {
        if (!AndroidCompat.hasCoreSmsPermissions(context)) {
            if (AndroidCompat.shouldShowSmsRationale(activity) || !hasPromptedSmsPermissionsOnce) {
                showSmsRationaleDialog = true
            } else {
                launchSystemPermissionPrompt()
            }
        } else {
            launchSystemPermissionPrompt()
        }
    }

    val requestDefaultSmsRole: () -> Unit = {
        runCatching {
            defaultSmsLauncher.launch(AndroidCompat.createDefaultSmsIntent(context))
        }.onFailure {
            showDefaultSmsRestrictedDialog = true
        }
        Unit
    }

    val openNotificationAccessSettings = {
        context.startActivity(
            AndroidCompat.createNotificationListenerSettingsIntent().apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    val onSearchItemClicked: (SearchResultItem) -> Unit = { item ->
        if (item.source == ArchiveItemSource.SMS && item.threadId != null) {
            navController.navigate(
                ThreadRoute(
                    threadId = item.threadId,
                    address = item.senderSecondary,
                    targetMessageId = item.itemId
                )
            )
        } else {
            selectedNotificationDetail = item
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val isInSubScreen = currentDest?.hasRoute<ThreadRoute>() == true ||
        currentDest?.hasRoute<ArchiveRoute>() == true ||
        currentDest?.hasRoute<CategoriesRoute>() == true ||
        currentDest?.hasRoute<BulkSmsRoute>() == true ||
        currentDest?.hasRoute<BulkReportsRoute>() == true
    val showTelemetryHud = settings.isLocalAiReady && telemetrySnapshot.latest != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        val navigateTopTab: (Any) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val navHostContent: @Composable (Modifier) -> Unit = { mod ->
            NavHost(
                navController = navController,
                startDestination = MessagesRoute,
                modifier = mod
            ) {
                composable<MessagesRoute> {
                    MessagesScreen(
                        conversations = conversations,
                        contacts = contacts,
                        systemStatus = systemStatus,
                        showDefaultSmsBanner = showDefaultSmsBanner,
                        isSyncing = isSyncing,
                        isSearchExpanded = isSmsSearchExpanded,
                        searchQuery = smsSearchQuery,
                        searchResults = smsSearchResults,
                        onSearchExpandedChange = mainVm::setSmsSearchExpanded,
                        onSearchQueryChange = mainVm::updateSmsSearchQuery,
                        onSearchSubmit = mainVm::saveCurrentSmsSearchToArchive,
                        onRequestPermissions = requestAllNeededPermissions,
                        onRequestDefaultSms = requestDefaultSmsRole,
                        onDismissDefaultSmsBanner = mainVm::dismissDefaultSmsBannerToday,
                        onSyncSms = { mainVm.syncAllIfPermitted() },
                        onOpenThread = { threadId, address, targetMsgId ->
                            navController.navigate(ThreadRoute(threadId, address, targetMsgId))
                        },
                        onStartChatWithAddress = { address ->
                            scope.launch {
                                val tid = mainVm.resolveThreadForAddress(address)
                                navController.navigate(ThreadRoute(tid, address, -1L))
                            }
                        },
                        onTogglePinThread = mainVm::setThreadPinned,
                        onDeleteThread = { mainVm.deleteThread(it) },
                        onMarkAllRead = mainVm::markAllMessagesRead,
                        onOpenArchive = { navController.navigate(ArchiveRoute) },
                        onOpenCategories = { navController.navigate(CategoriesRoute) },
                        onOpenBulkSms = { navController.navigate(BulkSmsRoute) },
                        onOpenBulkReports = { navController.navigate(BulkReportsRoute) },
                        mutedSenders = mutedSmsSenders,
                        onToggleMuteSender = { tid, addr, name ->
                            mainVm.toggleMuteSender(tid, addr, name) { muted ->
                                Toast.makeText(
                                    context,
                                    if (muted) strings.senderMutedToast else strings.senderUnmutedToast,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        replyWatches = replyWatches,
                        onToggleReplyWatch = { tid, addr, name ->
                            mainVm.toggleReplyWatch(tid, addr, name) { enabled ->
                                Toast.makeText(
                                    context,
                                    if (enabled) strings.waitForReplyEnabledToast else strings.waitForReplyStoppedToast,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        scheduledSmsList = scheduledSmsList,
                        onCancelScheduledSms = mainVm::cancelScheduledSms,
                        onDeleteScheduledSms = mainVm::deleteScheduledSms,
                        onSendScheduledSmsNow = { id ->
                            mainVm.sendScheduledSmsNow(id) { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) strings.statusSent else strings.statusFailed,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        sortOrder = settings.smsSortOrder,
                        onSortOrderChange = mainVm::setSmsSortOrder
                    )
                }

                composable<SearchRoute> {
                    SearchAndAiScreen(
                        filterState = filterState,
                        localResults = localResults,
                        availableSenders = availableSenders,
                        recentSearches = recentSearches,
                        selectedArchivedSearch = selectedArchivedSearch,
                        searchSavedTick = searchSavedTick,
                        isAiConfigured = settings.isAiConfigured,
                        topics = topics,
                        activeTopicId = activeTopicId,
                        activeTopic = activeTopic,
                        chatMessages = chatMessages,
                        isAiSending = isAiSending,
                        isSummarizing = isTopicsSummarizing,
                        summaryDialogText = topicsSummaryText,
                        showScopeSheet = showScopeSheet,
                        pendingQuestion = pendingQuestion,
                        scopeDraft = scopeDraft,
                        draftCounts = draftCounts,
                        xmlPreview = xmlPreview,
                        onQueryChange = searchAiVm::updateQuery,
                        onSortChange = searchAiVm::updateSortOrder,
                        onSourceChange = searchAiVm::updateSourceFilter,
                        onDirectionChange = searchAiVm::updateDirectionFilter,
                        onCategoryChange = searchAiVm::updateCategoryFilter,
                        onSenderChange = searchAiVm::updateSenderFilter,
                        onDateRangeChange = searchAiVm::updateLocalDateRange,
                        onClearDateRange = searchAiVm::clearLocalDateRange,
                        onSaveSearchNow = { searchAiVm.saveCurrentSearchNow() },
                        onOpenArchivedSearch = searchAiVm::openArchivedSearch,
                        onDismissArchivedSearch = searchAiVm::dismissArchivedSearch,
                        onRerunArchivedSearch = searchAiVm::rerunArchivedSearch,
                        onOpenArchive = { navController.navigate(ArchiveRoute) },
                        onSelectTopic = searchAiVm::selectTopic,
                        onNewTopic = searchAiVm::startNewTopic,
                        onDeleteTopic = searchAiVm::deleteTopic,
                        onAskQuestion = searchAiVm::requestScopeAndSend,
                        onSummarizeTopic = { searchAiVm.summarizeActiveTopic(isPersian) },
                        onDismissSummaryDialog = searchAiVm::dismissTopicSummary,
                        onOpenScopeEditor = searchAiVm::openScopeEditorOnly,
                        onDismissScopeSheet = searchAiVm::dismissScopeSheet,
                        onUpdateScopeDraft = searchAiVm::updateScopeDraft,
                        onPreviewXml = { searchAiVm.generateXmlPreview(isPersian, strings) },
                        onShowExistingXml = searchAiVm::showExistingXml,
                        onDismissXmlPreview = searchAiVm::dismissXmlPreview,
                        onConfirmScopeAndSend = { searchAiVm.confirmScopeAndSendIfPending(isPersian, strings) },
                        onStopAiGeneration = { searchAiVm.stopAiGeneration(strings) },
                        onOpenSettings = { navigateTopTab(SettingsRoute) },
                        onSearchResultClick = onSearchItemClicked
                    )
                }

                composable<ArchiveRoute> {
                    ArchiveScreen(
                        searchHistory = searchHistory,
                        aiChatArchive = aiChatArchive,
                        selectedArchivedSearch = selectedArchivedSearch,
                        selectedArchivedAiChat = selectedArchivedAiChat,
                        xmlPreview = xmlPreview,
                        onBack = { navController.popBackStack() },
                        onOpenArchivedSearch = searchAiVm::openArchivedSearch,
                        onDismissArchivedSearch = searchAiVm::dismissArchivedSearch,
                        onRerunSearch = { entry ->
                            searchAiVm.rerunArchivedSearch(entry)
                            navController.popBackStack()
                            navigateTopTab(SearchRoute)
                        },
                        onDeleteArchivedSearch = searchAiVm::deleteArchivedSearch,
                        onClearSearchHistory = searchAiVm::clearSearchHistory,
                        onOpenArchivedAiChat = searchAiVm::openArchivedAiChat,
                        onDismissArchivedAiChat = searchAiVm::dismissArchivedAiChat,
                        onContinueAiChat = { topic ->
                            if (topic.originScreen == "AICHAT") {
                                navController.navigate(AIChatRoute(topicId = topic.id))
                            } else {
                                searchAiVm.selectTopic(topic.id)
                                navController.popBackStack()
                                navigateTopTab(SearchRoute)
                            }
                        },
                        onDeleteAiChatTopic = searchAiVm::deleteTopic,
                        onExportAiChat = { topicId, format ->
                            scope.launch {
                                val exported = searchAiVm.exportTopic(topicId, format, isPersian)
                                if (exported != null) {
                                    startConversationExport("ai_chat_$topicId", format, exported)
                                }
                            }
                        },
                        onExportSearchEntry = { entry, format ->
                            scope.launch {
                                val exported = searchAiVm.exportSearchEntry(entry, format, isPersian)
                                startConversationExport("search_archive_${entry.id}", format, exported)
                            }
                        },
                        onShowExistingXml = searchAiVm::showExistingXml,
                        onDismissXmlPreview = searchAiVm::dismissXmlPreview,
                        onResultClick = onSearchItemClicked
                    )
                }

                composable<CategoriesRoute> {
                    CategoriesScreen(
                        categories = smsCategories,
                        categorizedMessages = categorizedMessages,
                        batchState = categorizationBatchState,
                        isAiConfigured = settings.isAiConfigured,
                        onBack = { navController.popBackStack() },
                        onOpenThread = { threadId, address, msgId ->
                            navController.navigate(ThreadRoute(threadId, address, msgId))
                        },
                        onStartScan = { startMs, endMs, reclassify ->
                            categorizationManager.startBatchCategorization(
                                startMs = startMs,
                                endMs = endMs,
                                reclassifyExisting = reclassify
                            )
                        },
                        onStopScan = { categorizationManager.cancelBatchCategorization() },
                        onCreateCategory = { name, desc ->
                            scope.launch { categorizationManager.createCategory(name, desc, isAiCreated = false) }
                        },
                        onRenameCategory = { id, newName, newDesc ->
                            scope.launch { categorizationManager.renameCategory(id, newName, newDesc) }
                        },
                        onDeleteCategory = { id ->
                            scope.launch { categorizationManager.deleteCategory(id) }
                        },
                        onRemoveMessageCategory = { smsId ->
                            scope.launch { categorizationManager.removeAssignment(smsId) }
                        },
                        onOpenSettings = {
                            navController.popBackStack()
                            navigateTopTab(SettingsRoute)
                        }
                    )
                }

                composable<NotificationsRoute> {
                    NotificationsScreen(
                        notifications = notifications,
                        isListenerEnabled = systemStatus.isNotificationListenerEnabled,
                        isCaptureEnabledInSettings = settings.captureNotifications,
                        onOpenListenerSettings = openNotificationAccessSettings,
                        onOpenAppSettings = { navigateTopTab(SettingsRoute) },
                        onDeleteNotification = mainVm::deleteNotification,
                        onMarkNotificationRead = mainVm::markNotificationRead,
                        onClearAll = mainVm::clearAllNotifications,
                        onRefreshNotifications = mainVm::refreshNotificationsListener,
                        onAskAiAboutNotifications = {
                            navController.navigate(AIChatRoute(source = "NOTIFICATIONS", threadId = -1L))
                        }
                    )
                }

                composable<AIChatRoute> { backStack ->
                    val route = backStack.toRoute<AIChatRoute>()
                    LaunchedEffect(route.source, route.threadId, route.topicId) {
                        if (route.topicId > 0L || route.source.isNotBlank() || route.threadId > 0L) {
                            aiChatVm.applyInitialRouteContext(route.source, route.threadId, route.topicId)
                        }
                    }

                    val aiContextConfig by aiChatVm.contextConfig.collectAsStateWithLifecycle()
                    val aiConversations by aiChatVm.conversations.collectAsStateWithLifecycle()
                    val aiNotifApps by aiChatVm.notificationApps.collectAsStateWithLifecycle()
                    val aiNotifCount by aiChatVm.totalNotificationCount.collectAsStateWithLifecycle()
                    val aiMessages by aiChatVm.messages.collectAsStateWithLifecycle()
                    val aiArchivedSessions by aiChatVm.archivedSessions.collectAsStateWithLifecycle()
                    val aiActiveTopicId by aiChatVm.activeSessionTopicId.collectAsStateWithLifecycle()
                    val aiSending by aiChatVm.isSending.collectAsStateWithLifecycle()
                    val aiSummarizing by aiChatVm.isSummarizing.collectAsStateWithLifecycle()
                    val aiSummaryText by aiChatVm.topicSummaryDialogText.collectAsStateWithLifecycle()
                    val aiXmlPreview by aiChatVm.xmlPreview.collectAsStateWithLifecycle()

                    AIChatScreen(
                        isAiConfigured = settings.isAiConfigured,
                        aiContextLimitTokens = settings.aiContextLimitTokens,
                        aiSupportsFileUpload = settings.aiSupportsFileUpload,
                        contextConfig = aiContextConfig,
                        conversations = aiConversations,
                        notificationApps = aiNotifApps,
                        totalNotificationCount = aiNotifCount,
                        messages = aiMessages,
                        archivedSessions = aiArchivedSessions,
                        activeTopicId = aiActiveTopicId,
                        isSending = aiSending,
                        isSummarizing = aiSummarizing,
                        summaryDialogText = aiSummaryText,
                        xmlPreview = aiXmlPreview,
                        onSelectSource = aiChatVm::selectSource,
                        onSelectThread = aiChatVm::selectThread,
                        onSelectNotificationApp = aiChatVm::selectNotificationApp,
                        onSelectRangePreset = aiChatVm::selectRangePreset,
                        onToggleSmartContext = aiChatVm::toggleSmartContext,
                        onNewChat = aiChatVm::startNewSession,
                        onLoadArchivedSession = aiChatVm::loadArchivedSession,
                        onDeleteArchivedSession = aiChatVm::deleteArchivedSession,
                        onSummarizeTopic = { aiChatVm.summarizeActiveTopic(isPersian) },
                        onDismissSummaryDialog = aiChatVm::dismissTopicSummary,
                        onPreviewCurrentXml = { q ->
                            aiChatVm.previewCurrentXmlPrompt(q, isPersian, strings)
                        },
                        onShowStoredXml = aiChatVm::showStoredXml,
                        onDismissXmlPreview = aiChatVm::dismissXmlPreview,
                        onSendMessage = { q ->
                            aiChatVm.sendMessage(q, isPersian, strings)
                        },
                        onStopGeneration = {
                            aiChatVm.stopGeneration(strings)
                        },
                        onOpenSettings = { navigateTopTab(SettingsRoute) },
                        onOpenArchive = { navController.navigate(ArchiveRoute) },
                        onExportChat = { topicId, format ->
                            scope.launch {
                                val exported = aiChatVm.exportTopic(topicId, format, isPersian)
                                if (exported != null) {
                                    startConversationExport("ai_chat_$topicId", format, exported)
                                }
                            }
                        },
                        onMatchedItemClick = onSearchItemClicked
                    )
                }

                composable<SettingsRoute> {
                    SettingsScreen(
                        settings = settings,
                        systemStatus = systemStatus,
                        testState = testState,
                        modelsState = modelsState,
                        driveState = driveState,
                        localBackups = localBackups,
                        apkPackageName = settingsVm.apkPackageName,
                        apkSha1Fingerprint = settingsVm.apkSha1Fingerprint,
                        onLanguageChange = settingsVm::setLanguage,
                        onCalendarPreferenceChange = settingsVm::setCalendarPreference,
                        onThemeModeChange = settingsVm::setThemeMode,
                        onDynamicColorChange = settingsVm::setDynamicColor,
                        onSmsSortOrderChange = settingsVm::setSmsSortOrder,
                        onCaptureNotificationsChange = settingsVm::setCaptureNotifications,
                        onSmsNotificationsChange = settingsVm::setSmsNotificationsEnabled,
                        onNotificationPreviewChange = settingsVm::setShowNotificationPreviewText,
                        onNotificationVibrateChange = { enabled ->
                            settingsVm.setNotificationVibrate(enabled)
                            AndroidCompat.ensureSmsNotificationChannel(
                                context = context,
                                title = strings.tabMessages,
                                channelVersion = settings.notificationChannelVersion + 1,
                                ringtoneUriString = settings.smsRingtoneUri,
                                vibrate = enabled
                            )
                        },
                        onAutoCopyOtpChange = settingsVm::setAutoCopyOtp,
                        onAddBlockedPackage = settingsVm::addBlockedPackage,
                        onRemoveBlockedPackage = settingsVm::removeBlockedPackage,
                        onAddBlockedKeyword = settingsVm::addBlockedKeyword,
                        onRemoveBlockedKeyword = settingsVm::removeBlockedKeyword,
                        onReplyWatchIntervalChange = settingsVm::setReplyWatchIntervalMinutes,
                        onReplyWatchVibrateChange = settingsVm::setReplyWatchVibrate,
                        onStopReplyWatch = settingsVm::stopReplyWatch,
                        onTestReplyWatchAlert = {
                            settingsVm.sendTestReplyWatchAlert(isPersian)
                            Toast.makeText(context, strings.waitForReplyTestSentToast, Toast.LENGTH_SHORT).show()
                        },
                        onToggleMutedSenderRemove = settingsVm::unmuteSender,
                        onSaveSmsAutoRetry = settingsVm::setSmsAutoRetrySettings,
                        onPickSmsRingtone = launchRingtonePicker,
                        onOpenSmsChannelSettings = {
                            AndroidCompat.ensureSmsNotificationChannel(
                                context = context,
                                title = strings.tabMessages,
                                channelVersion = settings.notificationChannelVersion,
                                ringtoneUriString = settings.smsRingtoneUri,
                                vibrate = settings.notificationVibrate
                            )
                            context.startActivity(
                                AndroidCompat.createSmsChannelSettingsIntent(
                                    context,
                                    settings.notificationChannelVersion
                                )
                            )
                        },
                        onRequestDefaultSms = requestDefaultSmsRole,
                        onShowDefaultSmsHelp = { showDefaultSmsRestrictedDialog = true },
                        onRequestContactsPermission = {
                            optionalPermissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
                        },
                        onRequestNotificationsPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                optionalPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onOpenNotificationListenerSettings = openNotificationAccessSettings,
                        onSaveAiConfig = settingsVm::saveAiConfig,
                        onTestAiConnection = { p, u, m, k, ctx ->
                            settingsVm.testAiConnection(p, u, m, k, ctx, isPersian)
                        },
                        onFetchModels = { p, u, k ->
                            settingsVm.fetchModels(p, u, k, isPersian)
                        },
                        onClearAiConfig = settingsVm::clearAiConfig,
                        onBackupScopeChange = settingsVm::setBackupScope,
                        onBackupSyncModeChange = settingsVm::setBackupSyncMode,
                        onConnectGoogleDrive = { connectGoogleDrive() },
                        onConnectDriveFallbackAccount = {
                            driveAccountPickerLauncher.launch(
                                GoogleDriveAuthHelper.createGoogleAccountPickerIntent(driveState.accountEmail)
                            )
                        },
                        onLaunchDriveBrowserPkce = { clientId ->
                            val session = settingsVm.startBrowserPkceSession(clientId)
                            if (session != null) {
                                pendingPkceSession = session
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(session.authUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }.onFailure { err ->
                                    settingsVm.onDriveAuthFailed(err.localizedMessage ?: "Cannot launch browser")
                                }
                            }
                        },
                        onLaunchDriveLoopbackPkce = { clientId ->
                            settingsVm.startLoopbackBrowserPkce(clientId, isPersian) { authUrl ->
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }.onFailure { err ->
                                    settingsVm.onDriveAuthFailed(err.localizedMessage ?: "Cannot launch browser")
                                }
                            }
                        },
                        onCompleteDriveBrowserPkce = { raw ->
                            val session = pendingPkceSession
                            if (session != null) {
                                settingsVm.completeBrowserPkce(session, raw, isPersian)
                                pendingPkceSession = null
                            } else {
                                settingsVm.onDriveAuthFailed(
                                    if (isPersian) "ابتدا ورود از طریق مرورگر را آغاز کنید." else "Start browser login first."
                                )
                            }
                        },
                        onConnectDriveWithToken = { token ->
                            settingsVm.connectWithManualAccessToken(token, isPersian)
                        },
                        onToggleDriveTroubleshooting = settingsVm::setDriveTroubleshootingVisible,
                        onDisconnectGoogleDrive = { settingsVm.disconnectDrive(isPersian) },
                        onRefreshDriveBackups = { settingsVm.refreshDriveBackups(isPersian) },
                        onBackupToGoogleDrive = { settingsVm.backupToGoogleDrive(isPersian) },
                        onRestoreFromGoogleDrive = { fileId ->
                            settingsVm.restoreFromGoogleDrive(fileId, isPersian)
                        },
                        onDeleteDriveBackup = { fileId ->
                            settingsVm.deleteDriveBackup(fileId, isPersian)
                        },
                        onExportLocalBackup = {
                            exportBackupLauncher.launch("ai_sms_backup_${System.currentTimeMillis()}.json")
                        },
                        onImportLocalBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        onCreateLocalJsonBackup = { settingsVm.createLocalJsonBackup(isPersian) },
                        onRestoreLocalJsonBackup = { fileName ->
                            settingsVm.restoreLocalJsonBackup(fileName, isPersian)
                        },
                        onDeleteLocalJsonBackup = { fileName ->
                            settingsVm.deleteLocalJsonBackup(fileName, isPersian)
                        },
                        localModelDownloadState = localModelDownloadState,
                        localModelStatusMessage = localModelStatusMessage,
                        localModelStatusIsError = localModelStatusIsError,
                        isTestingLocalModel = isTestingLocalModel,
                        localEngineState = localEngineState,
                        onLocalAiModeChange = settingsVm::setLocalAiMode,
                        onIdleOffloadMinutesChange = settingsVm::setLocalAiIdleOffloadMinutes,
                        onOffloadLocalModelNow = { settingsVm.offloadLocalModelNow(isPersian) },
                        onSelectLocalModel = settingsVm::selectLocalModel,
                        onDownloadLocalModel = settingsVm::downloadLocalModel,
                        onCancelLocalModelDownload = settingsVm::cancelLocalModelDownload,
                        onDeleteLocalModel = { model -> settingsVm.deleteLocalModel(model, isPersian) },
                        onPickLocalModelFolder = {
                            pickModelFolderLauncher.launch(
                                com.example.data.ai.local.LocalModelStorageManager.defaultDownloadsFolderInitialUri()
                            )
                        },
                        onGrantDefaultLocalModelFolder = {
                            pickModelFolderLauncher.launch(
                                com.example.data.ai.local.LocalModelStorageManager.defaultDownloadsFolderInitialUri()
                            )
                        },
                        onImportLocalModelFile = { importLocalModelLauncher.launch(arrayOf("*/*")) },
                        onScanSavedLocalModels = { settingsVm.scanSavedLocalModels(isPersian) },
                        onTestLocalModel = { settingsVm.testLocalModel(isPersian) },
                        onStopLocalModelTest = { settingsVm.stopLocalModelTest(isPersian) },
                        onDismissLocalModelStatus = settingsVm::dismissLocalModelStatus,
                        webHostStatus = webHostStatus,
                        onToggleWebHost = settingsVm::toggleWebHostServer,
                        onWebHostPortChange = settingsVm::setWebHostPort,
                        onWebHostPinChange = settingsVm::setWebHostPin,
                        onRegenerateWebHostPin = settingsVm::regenerateWebHostPin,
                        onWebHostAllowLanChange = settingsVm::setWebHostAllowLan,
                        telemetrySnapshot = telemetrySnapshot,
                        onAutoCategorizeEnabledChange = settingsVm::setAiAutoCategorizeEnabled,
                        onAutoCategorizeIncomingChange = settingsVm::setAiAutoCategorizeOnIncoming,
                        onCategorizePromptSave = settingsVm::setAiCategorizePrompt,
                        onCategorizePromptReset = settingsVm::resetAiCategorizePrompt,
                        onOpenCategories = { navController.navigate(CategoriesRoute) }
                    )
                }

                composable<ThreadRoute> { backStack ->
                    val route = backStack.toRoute<ThreadRoute>()
                    val threadMessages by mainVm.observeThreadMessages(route.threadId)
                        .collectAsStateWithLifecycle(initialValue = emptyList())
                    val pinnedMessages by mainVm.observePinnedMessagesInThread(route.threadId)
                        .collectAsStateWithLifecycle(initialValue = emptyList())
                    val threadAiHistory by mainVm.observeThreadAiHistory(route.threadId)
                        .collectAsStateWithLifecycle(initialValue = emptyList())
                    val threadCategoryRows by categorizationManager.observeThreadCategorizedMessages(route.threadId)
                        .collectAsStateWithLifecycle(initialValue = emptyList())
                    val messageCategoryMap = remember(threadCategoryRows) {
                        threadCategoryRows.associateBy { it.smsId }
                    }

                    ThreadScreen(
                        threadId = route.threadId,
                        address = route.address,
                        targetMessageId = route.targetMessageId,
                        messages = threadMessages,
                        pinnedMessages = pinnedMessages,
                        threadAiHistory = threadAiHistory,
                        hasSendSmsPermission = systemStatus.hasSendSmsPermission,
                        onRequestSmsPermissions = requestAllNeededPermissions,
                        onBack = { navController.popBackStack() },
                        onMarkRead = { mainVm.markThreadRead(route.threadId) },
                        onSendSms = { text ->
                            mainVm.sendSms(route.threadId, route.address, text)
                        },
                        onTogglePinMessage = { msg, pin ->
                            mainVm.setMessagePinned(msg.id, pin)
                        },
                        onDeleteMessage = mainVm::deleteMessage,
                        conversations = conversations,
                        contacts = contacts,
                        onForwardSms = { targetAddress, body ->
                            mainVm.sendSms(null, targetAddress, body) {
                                Toast.makeText(context, strings.forwardedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onSaveContact = { addr ->
                            context.startActivity(mainVm.buildSaveContactIntent(addr))
                        },
                        onAskAiAboutThread = {
                            navController.navigate(AIChatRoute(source = "THREAD", threadId = route.threadId))
                        },
                        onOpenAiTopic = { topicId ->
                            navController.navigate(AIChatRoute(topicId = topicId))
                        },
                        onExportThread = { format ->
                            scope.launch {
                                val exported = mainVm.exportThreadArchive(route.threadId, format, isPersian)
                                if (exported != null) {
                                    startConversationExport("sms_thread_${route.threadId}", format, exported)
                                }
                            }
                        },
                        quickReplyTemplates = settings.resolvedQuickReplies(isPersian),
                        onAddQuickReply = { text -> settingsVm.addQuickReplyTemplate(text, isPersian) },
                        onDeleteQuickReply = { text -> settingsVm.deleteQuickReplyTemplate(text, isPersian) },
                        onResetQuickReplies = { settingsVm.resetQuickReplyTemplates() },
                        activeReplyWatch = replyWatches.firstOrNull { it.matchesSender(route.threadId, route.address) },
                        replyWatchIntervalMinutes = settings.replyWatchIntervalMinutes,
                        onToggleReplyWatch = { name ->
                            mainVm.toggleReplyWatch(route.threadId, route.address, name) { enabled ->
                                Toast.makeText(
                                    context,
                                    if (enabled) strings.waitForReplyEnabledToast else strings.waitForReplyStoppedToast,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        isMuted = mutedSmsSenders.any { it.matches(route.threadId, route.address) },
                        onToggleMute = { name ->
                            mainVm.toggleMuteSender(route.threadId, route.address, name) { muted ->
                                Toast.makeText(
                                    context,
                                    if (muted) strings.senderMutedToast else strings.senderUnmutedToast,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        scheduledMessages = remember(scheduledSmsList, route.threadId, route.address) {
                            scheduledSmsList.filter {
                                it.threadId == route.threadId || it.address == route.address
                            }
                        },
                        onScheduleSms = { displayName, body, scheduledAtMs ->
                            mainVm.scheduleSms(
                                threadId = route.threadId,
                                address = route.address,
                                displayName = displayName,
                                body = body,
                                scheduledAtMs = scheduledAtMs
                            ) {
                                Toast.makeText(context, strings.scheduledSmsAddedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onCancelScheduledSms = { id ->
                            mainVm.cancelScheduledSms(id)
                            Toast.makeText(context, strings.scheduledSmsCancelledToast, Toast.LENGTH_SHORT).show()
                        },
                        onSendScheduledSmsNow = { id ->
                            mainVm.sendScheduledSmsNow(id) { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) strings.statusSent else strings.statusFailed,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        categories = smsCategories,
                        messageCategoryMap = messageCategoryMap,
                        onAssignMessageCategory = { smsId, catId ->
                            scope.launch {
                                categorizationManager.assignMessageToCategory(smsId, catId, isAiAssigned = false)
                                Toast.makeText(context, strings.categoryUpdatedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onRemoveMessageCategory = { smsId ->
                            scope.launch {
                                categorizationManager.removeAssignment(smsId)
                                Toast.makeText(context, strings.categoryUpdatedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onCreateCategoryAndAssign = { smsId, name ->
                            scope.launch {
                                val catId = categorizationManager.createCategory(name, isAiCreated = false)
                                if (catId > 0L) {
                                    categorizationManager.assignMessageToCategory(smsId, catId, isAiAssigned = false)
                                    Toast.makeText(context, strings.categoryUpdatedToast, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }

                composable<BulkSmsRoute> {
                    BulkSmsScreen(
                        loadedTable = bulkLoadedTable,
                        sendState = bulkSendState,
                        hasSendSmsPermission = systemStatus.hasSendSmsPermission,
                        defaultRetryEnabled = settings.smsAutoRetryEnabled,
                        defaultRetryIntervalSeconds = settings.smsRetryIntervalSeconds,
                        defaultRetryMaxRetries = settings.smsMaxRetries,
                        onRequestSmsPermissions = requestAllNeededPermissions,
                        onTableLoaded = bulkSmsManager::setLoadedTable,
                        onStartSend = { recipients, options ->
                            bulkSmsManager.startSending(
                                recipients = recipients,
                                delayMs = options.delayMs,
                                isPersian = isPersian,
                                options = options
                            )
                        },
                        onStopSend = bulkSmsManager::cancelSending,
                        onClearResults = bulkSmsManager::clearResults,
                        onOpenReports = { navController.navigate(BulkReportsRoute) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<BulkReportsRoute> {
                    BulkReportsScreen(
                        campaigns = bulkCampaignSummaries,
                        observeItems = { cid -> bulkSmsManager.observeCampaignItems(cid) },
                        onRetryFailedNow = { cid -> bulkSmsManager.retryFailedInCampaign(cid, isPersian) },
                        onDeleteCampaign = { cid -> bulkSmsManager.deleteCampaign(cid) },
                        onExportReport = { cid, asCsv -> bulkSmsManager.exportCampaignReport(cid, asCsv, isPersian) },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (!isInSubScreen) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<MessagesRoute>() == true,
                            onClick = { navigateTopTab(MessagesRoute) },
                            icon = {
                                Icon(
                                    if (currentDest?.hasRoute<MessagesRoute>() == true) Icons.Filled.Sms else Icons.Outlined.Sms,
                                    contentDescription = strings.tabMessages
                                )
                            },
                            label = { Text(strings.tabMessages) }
                        )
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<SearchRoute>() == true,
                            onClick = { navigateTopTab(SearchRoute) },
                            icon = {
                                Icon(
                                    if (currentDest?.hasRoute<SearchRoute>() == true) Icons.Filled.Search else Icons.Outlined.Search,
                                    contentDescription = strings.tabSearch
                                )
                            },
                            label = { Text(strings.tabSearch) }
                        )
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<AIChatRoute>() == true,
                            onClick = { navigateTopTab(AIChatRoute()) },
                            icon = {
                                Icon(
                                    if (currentDest?.hasRoute<AIChatRoute>() == true) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = strings.tabAiChat
                                )
                            },
                            label = { Text(strings.tabAiChat) }
                        )
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<NotificationsRoute>() == true,
                            onClick = { navigateTopTab(NotificationsRoute) },
                            icon = {
                                Icon(
                                    if (currentDest?.hasRoute<NotificationsRoute>() == true) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                    contentDescription = strings.tabNotifications
                                )
                            },
                            label = { Text(strings.tabNotifications) }
                        )
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<SettingsRoute>() == true,
                            onClick = { navigateTopTab(SettingsRoute) },
                            icon = {
                                Icon(
                                    if (currentDest?.hasRoute<SettingsRoute>() == true) Icons.Filled.Settings else Icons.Outlined.Settings,
                                    contentDescription = strings.tabSettings
                                )
                            },
                            label = { Text(strings.tabSettings) }
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedVisibility(visible = showTelemetryHud) {
                        DeviceTelemetryHud(
                            snapshot = telemetrySnapshot,
                            localEngineState = localEngineState,
                            onOffloadModelNow = { settingsVm.offloadLocalModelNow(isPersian) }
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        navHostContent(
                            if (showTelemetryHud) {
                                Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.statusBars)
                            } else {
                                Modifier.fillMaxSize()
                            }
                        )
                    }
                }
            }
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!isInSubScreen) {
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentDest?.hasRoute<MessagesRoute>() == true,
                                onClick = { navigateTopTab(MessagesRoute) },
                                icon = {
                                    Icon(
                                        if (currentDest?.hasRoute<MessagesRoute>() == true) Icons.Filled.Sms else Icons.Outlined.Sms,
                                        contentDescription = strings.tabMessages
                                    )
                                },
                                label = { Text(strings.tabMessages) },
                                modifier = Modifier.testTag("nav_messages_tab")
                            )
                            NavigationBarItem(
                                selected = currentDest?.hasRoute<SearchRoute>() == true,
                                onClick = { navigateTopTab(SearchRoute) },
                                icon = {
                                    Icon(
                                        if (currentDest?.hasRoute<SearchRoute>() == true) Icons.Filled.Search else Icons.Outlined.Search,
                                        contentDescription = strings.tabSearch
                                    )
                                },
                                label = { Text(strings.tabSearch) },
                                modifier = Modifier.testTag("nav_search_tab")
                            )
                            NavigationBarItem(
                                selected = currentDest?.hasRoute<AIChatRoute>() == true,
                                onClick = { navigateTopTab(AIChatRoute()) },
                                icon = {
                                    Icon(
                                        if (currentDest?.hasRoute<AIChatRoute>() == true) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                                        contentDescription = strings.tabAiChat
                                    )
                                },
                                label = { Text(strings.tabAiChat) },
                                modifier = Modifier.testTag("nav_aichat_tab")
                            )
                            NavigationBarItem(
                                selected = currentDest?.hasRoute<NotificationsRoute>() == true,
                                onClick = { navigateTopTab(NotificationsRoute) },
                                icon = {
                                    Icon(
                                        if (currentDest?.hasRoute<NotificationsRoute>() == true) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                        contentDescription = strings.tabNotifications
                                    )
                                },
                                label = { Text(strings.tabNotifications) },
                                modifier = Modifier.testTag("nav_notifications_tab")
                            )
                            NavigationBarItem(
                                selected = currentDest?.hasRoute<SettingsRoute>() == true,
                                onClick = { navigateTopTab(SettingsRoute) },
                                icon = {
                                    Icon(
                                        if (currentDest?.hasRoute<SettingsRoute>() == true) Icons.Filled.Settings else Icons.Outlined.Settings,
                                        contentDescription = strings.tabSettings
                                    )
                                },
                                label = { Text(strings.tabSettings) },
                                modifier = Modifier.testTag("nav_settings_tab")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    AnimatedVisibility(visible = showTelemetryHud) {
                        DeviceTelemetryHud(
                            snapshot = telemetrySnapshot,
                            localEngineState = localEngineState,
                            onOffloadModelNow = { settingsVm.offloadLocalModelNow(isPersian) }
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        navHostContent(
                            if (showTelemetryHud) {
                                Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.statusBars)
                            } else {
                                Modifier.fillMaxSize()
                            }
                        )
                    }
                }
            }
        }
    }

    selectedNotificationDetail?.let { notifItem ->
        val urls = remember(notifItem.body) { LinkExtractor.extractUrlsFromTexts(notifItem.body) }
        val phones = remember(notifItem.body) { LinkExtractor.extractPhoneNumbers(notifItem.body) }
        val fullCopyText = remember(notifItem, urls, phones) {
            buildString {
                append(notifItem.senderDisplayName)
                if (notifItem.senderSecondary.isNotBlank()) {
                    append(" • ").append(notifItem.senderSecondary)
                }
                append("\n\n").append(notifItem.body)
                if (urls.isNotEmpty()) {
                    append("\n\n").append(urls.joinToString("\n"))
                }
                if (phones.isNotEmpty()) {
                    append("\n").append(phones.joinToString(" • "))
                }
            }
        }
        AlertDialog(
            onDismissRequest = { selectedNotificationDetail = null },
            title = { Text("${notifItem.senderDisplayName} • ${notifItem.senderSecondary}") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClickableNotificationText(
                        text = notifItem.body,
                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        onOpenUrl = { url -> LinkExtractor.openUrlSafely(context, url) },
                        onOpenPhone = { phone -> LinkExtractor.openDialerSafely(context, phone) }
                    )
                    if (urls.isNotEmpty()) {
                        urls.take(4).forEach { url ->
                            AssistChip(
                                onClick = { LinkExtractor.openUrlSafely(context, url) },
                                leadingIcon = {
                                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(url, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                    if (phones.isNotEmpty()) {
                        phones.take(4).forEach { phone ->
                            AssistChip(
                                onClick = { LinkExtractor.openDialerSafely(context, phone) },
                                leadingIcon = {
                                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(phone, maxLines = 1) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = DateFormatter.formatDualTimestamp(notifItem.timestamp, calendarMode, usePersianDigits = isPersian),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(fullCopyText))
                            Toast.makeText(context, strings.copiedToClipboard, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("search_notif_detail_copy_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.copyToClipboard)
                    }
                    TextButton(
                        onClick = {
                            selectedNotificationDetail = null
                            navController.navigate(NotificationsRoute)
                        }
                    ) {
                        Text(strings.tabNotifications)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedNotificationDetail = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showSmsRationaleDialog) {
        SmsPermissionRationaleDialog(
            strings = strings,
            onConfirm = {
                showSmsRationaleDialog = false
                launchSystemPermissionPrompt()
            },
            onDismiss = { showSmsRationaleDialog = false }
        )
    }

    if (showSmsSettingsDialog) {
        SmsPermissionSettingsDialog(
            strings = strings,
            onOpenSettings = {
                showSmsSettingsDialog = false
                context.startActivity(AndroidCompat.createAppDetailsSettingsIntent(context))
            },
            onDismiss = { showSmsSettingsDialog = false }
        )
    }

    if (showDefaultSmsRestrictedDialog) {
        DefaultSmsRestrictedDialog(
            strings = strings,
            onOpenAppSettings = {
                showDefaultSmsRestrictedDialog = false
                context.startActivity(AndroidCompat.createAppDetailsSettingsIntent(context))
            },
            onOpenDefaultApps = {
                showDefaultSmsRestrictedDialog = false
                context.startActivity(AndroidCompat.createDefaultAppsSettingsIntent(context))
            },
            onRetry = {
                showDefaultSmsRestrictedDialog = false
                requestDefaultSmsRole()
            },
            onDismiss = { showDefaultSmsRestrictedDialog = false }
        )
    }
}
