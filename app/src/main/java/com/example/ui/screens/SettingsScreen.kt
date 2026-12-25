package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.localization.AppLanguage
import com.example.core.localization.BiDiUtils
import com.example.core.localization.CalendarPreference
import com.example.core.localization.DateFormatter
import com.example.core.localization.DateUtils
import com.example.core.localization.LocalCalendarMode
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.data.ai.AiSearchClient
import com.example.data.ai.local.InstalledLocalModel
import com.example.data.ai.local.LocalAiMode
import com.example.data.ai.local.LocalModelDownloadState
import com.example.data.ai.local.LocalModelSpec
import com.example.data.drive.LocalBackupFileInfo
import com.example.data.local.AiProviderType
import com.example.data.local.BackupSyncMode
import com.example.data.local.ThemeMode
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SmsSortOrder
import com.example.core.telemetry.DeviceTelemetrySnapshot
import com.example.core.webhost.WebHostStatus
import com.example.sms.MutedSender
import com.example.ui.components.CreatorAttributionBanner
import com.example.ui.components.LocalAiSettingsSection
import com.example.ui.components.LocalWebHostSettingsSection
import com.example.ui.components.ScrollToBottomScrollButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.ConnectionTestState
import com.example.ui.viewmodel.DriveBackupUiState
import com.example.ui.viewmodel.ModelsFetchState
import com.example.ui.viewmodel.SystemStatusState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    systemStatus: SystemStatusState,
    testState: ConnectionTestState,
    modelsState: ModelsFetchState,
    driveState: DriveBackupUiState,
    localBackups: List<LocalBackupFileInfo> = emptyList(),
    apkPackageName: String,
    apkSha1Fingerprint: String,
    onLanguageChange: (AppLanguage) -> Unit,
    onCalendarPreferenceChange: (CalendarPreference) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onSmsSortOrderChange: (SmsSortOrder) -> Unit = {},
    onCaptureNotificationsChange: (Boolean) -> Unit,
    onSmsNotificationsChange: (Boolean) -> Unit,
    onNotificationPreviewChange: (Boolean) -> Unit,
    onNotificationVibrateChange: (Boolean) -> Unit,
    onAutoCopyOtpChange: (Boolean) -> Unit = {},
    onAddBlockedPackage: (String) -> Unit = {},
    onRemoveBlockedPackage: (String) -> Unit = {},
    onAddBlockedKeyword: (String) -> Unit = {},
    onRemoveBlockedKeyword: (String) -> Unit = {},
    onReplyWatchIntervalChange: (Int) -> Unit = {},
    onReplyWatchVibrateChange: (Boolean) -> Unit = {},
    onStopReplyWatch: (Long, String) -> Unit = { _, _ -> },
    onTestReplyWatchAlert: () -> Unit = {},
    onToggleMutedSenderRemove: (MutedSender) -> Unit = {},
    onSaveSmsAutoRetry: (enabled: Boolean, intervalSeconds: Int, maxRetries: Int) -> Unit = { _, _, _ -> },
    onPickSmsRingtone: () -> Unit,
    onOpenSmsChannelSettings: () -> Unit,
    onRequestDefaultSms: () -> Unit,
    onShowDefaultSmsHelp: () -> Unit = {},
    onRequestContactsPermission: () -> Unit = {},
    onRequestNotificationsPermission: () -> Unit = {},
    onOpenNotificationListenerSettings: () -> Unit,
    onSaveAiConfig: (AiProviderType, String, String, String, Int) -> Unit,
    onTestAiConnection: (AiProviderType, String, String, String, Int) -> Unit,
    onFetchModels: (AiProviderType, String, String) -> Unit,
    onClearAiConfig: () -> Unit,
    onBackupScopeChange: (Boolean, Boolean) -> Unit,
    onBackupSyncModeChange: (BackupSyncMode) -> Unit,
    onConnectGoogleDrive: () -> Unit,
    onConnectDriveFallbackAccount: () -> Unit,
    onLaunchDriveBrowserPkce: (String) -> Unit,
    onLaunchDriveLoopbackPkce: (String) -> Unit = {},
    onCompleteDriveBrowserPkce: (String) -> Unit,
    onConnectDriveWithToken: (String) -> Unit,
    onToggleDriveTroubleshooting: (Boolean) -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onRefreshDriveBackups: () -> Unit,
    onBackupToGoogleDrive: () -> Unit,
    onRestoreFromGoogleDrive: (String) -> Unit,
    onDeleteDriveBackup: (String) -> Unit,
    onExportLocalBackup: () -> Unit,
    onImportLocalBackup: () -> Unit,
    onCreateLocalJsonBackup: () -> Unit = {},
    onRestoreLocalJsonBackup: (String) -> Unit = {},
    onDeleteLocalJsonBackup: (String) -> Unit = {},
    localModelDownloadState: LocalModelDownloadState = LocalModelDownloadState.Idle,
    localModelStatusMessage: String? = null,
    localModelStatusIsError: Boolean = false,
    isTestingLocalModel: Boolean = false,
    localEngineState: com.example.data.ai.local.LocalEngineRuntimeState = com.example.data.ai.local.LocalEngineRuntimeState(),
    onLocalAiModeChange: (LocalAiMode) -> Unit = {},
    onIdleOffloadMinutesChange: (Int) -> Unit = {},
    onOffloadLocalModelNow: () -> Unit = {},
    onSelectLocalModel: (String) -> Unit = {},
    onDownloadLocalModel: (LocalModelSpec) -> Unit = {},
    onCancelLocalModelDownload: () -> Unit = {},
    onDeleteLocalModel: (InstalledLocalModel) -> Unit = {},
    onPickLocalModelFolder: () -> Unit = {},
    onGrantDefaultLocalModelFolder: () -> Unit = onPickLocalModelFolder,
    onImportLocalModelFile: () -> Unit = {},
    onScanSavedLocalModels: () -> Unit = {},
    onTestLocalModel: () -> Unit = {},
    onStopLocalModelTest: () -> Unit = {},
    onDismissLocalModelStatus: () -> Unit = {},
    webHostStatus: WebHostStatus = WebHostStatus(),
    onToggleWebHost: (Boolean, Int, Boolean, String) -> Unit = { _, _, _, _ -> },
    onWebHostPortChange: (Int) -> Unit = {},
    onWebHostPinChange: (String) -> Unit = {},
    onRegenerateWebHostPin: () -> Unit = {},
    onWebHostAllowLanChange: (Boolean) -> Unit = {},
    telemetrySnapshot: DeviceTelemetrySnapshot? = null,
    onAutoCategorizeEnabledChange: (Boolean) -> Unit = {},
    onAutoCategorizeIncomingChange: (Boolean) -> Unit = {},
    onCategorizePromptSave: (String) -> Unit = {},
    onCategorizePromptReset: () -> Unit = {},
    onOpenCategories: () -> Unit = {}
) {
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    val calendarMode = LocalCalendarMode.current
    val clipboard = LocalClipboardManager.current

    var provider by remember(settings.aiProviderType) { mutableStateOf(settings.aiProviderType) }
    var baseUrl by remember(settings.aiBaseUrl) { mutableStateOf(settings.aiBaseUrl) }
    var modelName by remember(settings.aiModelName) { mutableStateOf(settings.aiModelName) }
    var apiKey by remember(settings.aiApiKey) { mutableStateOf(settings.aiApiKey) }
    var contextLimitText by remember(settings.aiContextLimitTokens) {
        mutableStateOf(settings.aiContextLimitTokens.toString())
    }
    var showKey by remember { mutableStateOf(false) }
    var inlineStatusMessage by remember { mutableStateOf<String?>(null) }

    var customClientId by remember(settings.driveCustomClientId) {
        mutableStateOf(settings.driveCustomClientId)
    }
    var manualPkceCodeInput by remember { mutableStateOf("") }
    var manualAccessTokenInput by remember { mutableStateOf("") }
    var diagCopiedMessage by remember { mutableStateOf(false) }
    var blockedPkgInput by remember { mutableStateOf("") }
    var blockedKeywordInput by remember { mutableStateOf("") }
    var replyIntervalInput by remember(settings.replyWatchIntervalMinutes) {
        mutableStateOf(settings.replyWatchIntervalMinutes.toString())
    }
    var smsRetryEnabledDraft by remember(settings.smsAutoRetryEnabled) {
        mutableStateOf(settings.smsAutoRetryEnabled)
    }
    var smsRetryIntervalInput by remember(settings.smsRetryIntervalSeconds) {
        mutableStateOf(settings.smsRetryIntervalSeconds.toString())
    }
    var smsRetryMaxInput by remember(settings.smsMaxRetries) {
        mutableStateOf(settings.smsMaxRetries.toString())
    }
    var smsRetrySavedBanner by remember { mutableStateOf(false) }
    var categorizePromptDraft by remember(settings.aiCategorizePrompt) {
        mutableStateOf(settings.aiCategorizePrompt)
    }

    LaunchedEffect(
        settings.aiProviderType,
        settings.aiBaseUrl,
        settings.aiModelName,
        settings.aiApiKey,
        settings.aiContextLimitTokens
    ) {
        provider = settings.aiProviderType
        baseUrl = settings.aiBaseUrl
        modelName = settings.aiModelName
        apiKey = settings.aiApiKey
        contextLimitText = settings.aiContextLimitTokens.toString()
    }

    LaunchedEffect(settings.driveCustomClientId) {
        if (customClientId.isBlank() && settings.driveCustomClientId.isNotBlank()) {
            customClientId = settings.driveCustomClientId
        }
    }

    LaunchedEffect(testState) {
        val success = testState as? ConnectionTestState.Success
        val detected = success?.detectedContextLength
        if (detected != null && detected >= 1_024) {
            contextLimitText = detected.toString()
        }
    }

    val resolvedContextLimit = contextLimitText.toIntOrNull()?.coerceIn(1_024, 2_000_000)
        ?: settings.aiContextLimitTokens

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 0. Copyright Attribution Banner (moved to top of Settings)
            CreatorAttributionBanner()

            // 1. Language & Calendar
            SettingsSectionCard(
                icon = Icons.Default.Language,
                title = strings.sectionLanguage
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = settings.language == AppLanguage.SYSTEM,
                        onClick = { onLanguageChange(AppLanguage.SYSTEM) },
                        label = { Text(strings.languageSystem) },
                        modifier = Modifier.testTag("lang_system_chip")
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                        label = { Text(strings.languageEnglish) },
                        modifier = Modifier.testTag("lang_english_chip")
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.PERSIAN,
                        onClick = { onLanguageChange(AppLanguage.PERSIAN) },
                        label = { Text(strings.languagePersian) },
                        modifier = Modifier.testTag("lang_persian_chip")
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                Spacer(Modifier.height(10.dp))

                Text(strings.calendarModeLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = settings.calendarPreference == CalendarPreference.AUTO,
                        onClick = { onCalendarPreferenceChange(CalendarPreference.AUTO) },
                        label = { Text(strings.calendarAuto) },
                        modifier = Modifier.testTag("calendar_auto_chip")
                    )
                    FilterChip(
                        selected = settings.calendarPreference == CalendarPreference.JALALI,
                        onClick = { onCalendarPreferenceChange(CalendarPreference.JALALI) },
                        label = { Text(strings.calendarJalali) },
                        modifier = Modifier.testTag("calendar_jalali_chip")
                    )
                    FilterChip(
                        selected = settings.calendarPreference == CalendarPreference.GREGORIAN,
                        onClick = { onCalendarPreferenceChange(CalendarPreference.GREGORIAN) },
                        label = { Text(strings.calendarGregorian) },
                        modifier = Modifier.testTag("calendar_gregorian_chip")
                    )
                }
            }

            // 2. Default SMS & Notification Archive
            SettingsSectionCard(
                icon = Icons.Default.Sms,
                title = strings.sectionMessagingAndArchive
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (systemStatus.isDefaultSmsApp) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    onClick = {
                        if (!systemStatus.isDefaultSmsApp) onRequestDefaultSms()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_default_sms_row")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (systemStatus.isDefaultSmsApp) {
                                strings.defaultSmsStatusActive
                            } else {
                                strings.defaultSmsStatusInactive
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (systemStatus.isDefaultSmsApp) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                if (!systemStatus.isDefaultSmsApp) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = onShowDefaultSmsHelp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("default_sms_help_button")
                    ) {
                        Text(strings.defaultSmsHelpButton)
                    }
                }

                if (!systemStatus.hasContactsPermission) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onRequestContactsPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_contacts_perm_button")
                    ) {
                        Text(strings.enableContactsOptionalButton)
                    }
                }

                if (!systemStatus.hasNotificationsPermission) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onRequestNotificationsPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_notifications_perm_button")
                    ) {
                        Text(strings.enableNotificationsOptionalButton)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = strings.smsSortOrderLabel,
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val sortChoices = listOf(
                        SmsSortOrder.UNREAD_FIRST to strings.smsSortUnreadFirst,
                        SmsSortOrder.NEWEST_FIRST to strings.smsSortNewestFirst,
                        SmsSortOrder.OLDEST_FIRST to strings.smsSortOldestFirst,
                        SmsSortOrder.NAME_ASC to strings.smsSortNameAsc
                    )
                    sortChoices.forEach { (order, label) ->
                        FilterChip(
                            selected = settings.smsSortOrder == order,
                            onClick = { onSmsSortOrderChange(order) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("sms_sort_${order.name}_chip")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.captureNotificationsToggle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            strings.captureNotificationsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.captureNotifications,
                        onCheckedChange = onCaptureNotificationsChange,
                        modifier = Modifier.testTag("capture_notifications_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onOpenNotificationListenerSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_notif_access_button")
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${strings.systemNotificationAccess}: " +
                            if (systemStatus.isNotificationListenerEnabled) "ON" else "OFF"
                    )
                }
            }

            // 3. Notification Display & Ringtone Settings
            SettingsSectionCard(
                icon = Icons.Default.NotificationsActive,
                title = strings.sectionNotificationSettings
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.incomingSmsNotifToggle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            strings.incomingSmsNotifSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = settings.smsNotificationsEnabled,
                        onCheckedChange = onSmsNotificationsChange,
                        modifier = Modifier.testTag("sms_notifications_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.notifPreviewTextToggle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            strings.notifPreviewTextSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = settings.showNotificationPreviewText,
                        onCheckedChange = onNotificationPreviewChange,
                        enabled = settings.smsNotificationsEnabled,
                        modifier = Modifier.testTag("notif_preview_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.notifVibrateToggle,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.notificationVibrate,
                        onCheckedChange = onNotificationVibrateChange,
                        enabled = settings.smsNotificationsEnabled,
                        modifier = Modifier.testTag("notif_vibrate_switch")
                    )
                }

                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    onClick = onPickSmsRingtone,
                    enabled = settings.smsNotificationsEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_sms_ringtone_row")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.smsRingtoneLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = settings.smsRingtoneTitle.ifBlank { strings.ringtoneDefault },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.autoCopyOtpToggle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            strings.autoCopyOtpSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = settings.autoCopyOtp,
                        onCheckedChange = onAutoCopyOtpChange,
                        modifier = Modifier.testTag("auto_copy_otp_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onOpenSmsChannelSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_sms_channel_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SettingsApplications,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.openSystemChannelSettings)
                }
            }

            // 3.1 Muted Senders List
            SettingsSectionCard(
                icon = Icons.Default.NotificationsOff,
                title = strings.mutedSendersTitle
            ) {
                if (settings.mutedSmsSenders.isEmpty()) {
                    Text(
                        text = strings.mutedSendersEmpty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        settings.mutedSmsSenders.forEach { muted ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("muted_sender_row_${muted.threadId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = BiDiUtils.formatAddressOrName(muted.displayName.ifBlank { muted.address }),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = BiDiUtils.isolateLtr(muted.address),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                textDirection = androidx.compose.ui.text.style.TextDirection.Ltr
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    TextButton(
                                        onClick = { onToggleMutedSenderRemove(muted) },
                                        modifier = Modifier.testTag("unmute_sender_button_${muted.threadId}")
                                    ) {
                                        Text(strings.unmuteSender)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3.2 Auto-Retry Undelivered SMS Settings
            SettingsSectionCard(
                icon = Icons.Default.Replay,
                title = strings.smsRetrySectionTitle
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.smsRetryEnabledLabel, style = MaterialTheme.typography.titleSmall)
                        Text(
                            strings.smsRetryHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = smsRetryEnabledDraft,
                        onCheckedChange = { enabled ->
                            smsRetryEnabledDraft = enabled
                            smsRetrySavedBanner = false
                            val interval = smsRetryIntervalInput.toIntOrNull()?.coerceIn(5, 86_400) ?: 60
                            val maxR = smsRetryMaxInput.toIntOrNull()?.coerceIn(1, 10) ?: 2
                            onSaveSmsAutoRetry(enabled, interval, maxR)
                        },
                        modifier = Modifier.testTag("sms_auto_retry_switch")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = smsRetryIntervalInput,
                        onValueChange = { raw ->
                            smsRetryIntervalInput = raw.filter { it.isDigit() }.take(5)
                            smsRetrySavedBanner = false
                        },
                        label = { Text(strings.smsRetryIntervalLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sms_retry_interval_input")
                    )
                    OutlinedTextField(
                        value = smsRetryMaxInput,
                        onValueChange = { raw ->
                            smsRetryMaxInput = raw.filter { it.isDigit() }.take(2)
                            smsRetrySavedBanner = false
                        },
                        label = { Text(strings.smsRetryMaxLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sms_retry_max_input")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val interval = smsRetryIntervalInput.toIntOrNull()?.coerceIn(5, 86_400) ?: 60
                        val maxR = smsRetryMaxInput.toIntOrNull()?.coerceIn(1, 10) ?: 2
                        smsRetryIntervalInput = interval.toString()
                        smsRetryMaxInput = maxR.toString()
                        onSaveSmsAutoRetry(smsRetryEnabledDraft, interval, maxR)
                        smsRetrySavedBanner = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sms_retry_save_button")
                ) {
                    Text(if (isPersian) "ذخیره تنظیمات تکرار" else "Save Retry Settings")
                }
                if (smsRetrySavedBanner) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isPersian) "تنظیمات تکرار ذخیره شد." else "Retry settings saved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 3a. Waiting for Reply Settings
            SettingsSectionCard(
                icon = Icons.Default.NotificationsActive,
                title = strings.waitForReplyTitle
            ) {
                Text(
                    text = strings.waitForReplySettingsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                Text(
                    text = "${strings.waitForReplyIntervalLabel}: ${DateUtils.formatNumber(settings.replyWatchIntervalMinutes, isPersian)} ${strings.waitForReplyMinutesUnit}",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(1, 2, 5, 10, 15, 30, 60).forEach { preset ->
                        FilterChip(
                            selected = settings.replyWatchIntervalMinutes == preset,
                            onClick = {
                                replyIntervalInput = preset.toString()
                                onReplyWatchIntervalChange(preset)
                            },
                            label = {
                                Text("${DateUtils.formatNumber(preset, isPersian)} ${strings.waitForReplyMinutesUnit}")
                            },
                            modifier = Modifier.testTag("wait_reply_interval_chip_$preset")
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (settings.replyWatchIntervalMinutes - 1).coerceAtLeast(1)
                            replyIntervalInput = next.toString()
                            onReplyWatchIntervalChange(next)
                        },
                        enabled = settings.replyWatchIntervalMinutes > 1,
                        modifier = Modifier.testTag("wait_reply_interval_dec")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "-")
                    }
                    OutlinedTextField(
                        value = replyIntervalInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            replyIntervalInput = digits
                            digits.toIntOrNull()?.takeIf { it in 1..1440 }?.let { valid ->
                                onReplyWatchIntervalChange(valid)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text(strings.waitForReplyMinutesUnit) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wait_reply_interval_input")
                    )
                    IconButton(
                        onClick = {
                            val next = (settings.replyWatchIntervalMinutes + 1).coerceAtMost(1440)
                            replyIntervalInput = next.toString()
                            onReplyWatchIntervalChange(next)
                        },
                        modifier = Modifier.testTag("wait_reply_interval_inc")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "+")
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.waitForReplyVibrateToggle,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = settings.replyWatchVibrate,
                        onCheckedChange = onReplyWatchVibrateChange,
                        modifier = Modifier.testTag("wait_reply_vibrate_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onTestReplyWatchAlert,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_wait_reply_notif_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.waitForReplyTestAlertButton)
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                Spacer(Modifier.height(10.dp))

                Text(strings.waitForReplyActiveListTitle, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                if (settings.replyWatches.isEmpty()) {
                    Text(
                        text = strings.waitForReplyNoActive,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        settings.replyWatches.forEach { watch ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (watch.hasReceivedReply) {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wait_reply_watch_row_${watch.threadId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = watch.displayName.ifBlank { watch.address },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (watch.hasReceivedReply) {
                                                "${strings.waitForReplyReceivedBadge} (#${DateUtils.formatNumber(watch.alertCount, isPersian)})"
                                            } else {
                                                strings.waitForReplyActiveBadge
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (watch.hasReceivedReply) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                    TextButton(
                                        onClick = { onStopReplyWatch(watch.threadId, watch.address) },
                                        modifier = Modifier.testTag("wait_reply_stop_row_${watch.threadId}")
                                    ) {
                                        Text(strings.waitForReplyStop)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3b. Notification Block-List
            SettingsSectionCard(
                icon = Icons.Default.Block,
                title = strings.notifBlockListTitle
            ) {
                Text(
                    text = strings.notifBlockListSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                Text(strings.blockedAppsLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = blockedPkgInput,
                        onValueChange = { blockedPkgInput = it },
                        placeholder = { Text(strings.addBlockedAppHint) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("blocked_app_input")
                    )
                    Button(
                        onClick = {
                            onAddBlockedPackage(blockedPkgInput)
                            blockedPkgInput = ""
                        },
                        enabled = blockedPkgInput.isNotBlank(),
                        modifier = Modifier.testTag("add_blocked_app_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addButton)
                    }
                }
                if (settings.blockedNotificationPackages.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        settings.blockedNotificationPackages.sorted().forEach { pkg ->
                            InputChip(
                                selected = false,
                                onClick = { onRemoveBlockedPackage(pkg) },
                                label = { Text(pkg, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = strings.deleteAction,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                Spacer(Modifier.height(12.dp))

                Text(strings.blockedKeywordsLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = blockedKeywordInput,
                        onValueChange = { blockedKeywordInput = it },
                        placeholder = { Text(strings.addBlockedKeywordHint) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("blocked_keyword_input")
                    )
                    Button(
                        onClick = {
                            onAddBlockedKeyword(blockedKeywordInput)
                            blockedKeywordInput = ""
                        },
                        enabled = blockedKeywordInput.isNotBlank(),
                        modifier = Modifier.testTag("add_blocked_keyword_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addButton)
                    }
                }
                if (settings.blockedNotificationKeywords.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        settings.blockedNotificationKeywords.sorted().forEach { kw ->
                            InputChip(
                                selected = false,
                                onClick = { onRemoveBlockedKeyword(kw) },
                                label = { Text(kw, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = strings.deleteAction,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 4. AI API Configuration + Context Window & Capabilities
            SettingsSectionCard(
                icon = Icons.Default.Key,
                title = strings.sectionAiConfiguration
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.aiSetupHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        val clip = clipboard.getText()?.text.orEmpty()
                        val (parsedUrl, parsedKey) = AiSearchClient.parseCredentialsText(clip)
                        if (parsedUrl == null && parsedKey == null) {
                            inlineStatusMessage = strings.smartPasteEmpty
                        } else {
                            if (parsedUrl != null) {
                                baseUrl = parsedUrl
                                if (parsedUrl.contains("generativelanguage.googleapis.com", ignoreCase = true)) {
                                    provider = AiProviderType.GEMINI_REST
                                } else if (provider == AiProviderType.GEMINI_REST) {
                                    provider = AiProviderType.OPENAI_COMPATIBLE
                                }
                            }
                            if (parsedKey != null) {
                                apiKey = parsedKey
                            }
                            inlineStatusMessage = strings.smartPasteApplied
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_paste_ai_config_button")
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.smartPasteConfig)
                }

                Spacer(Modifier.height(10.dp))

                Text(strings.aiProviderLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        AiProviderType.OPENAI_COMPATIBLE to strings.providerOpenAiCompat,
                        AiProviderType.GEMINI_REST to strings.providerGeminiRest,
                        AiProviderType.CUSTOM to strings.providerCustom
                    ).forEach { (type, label) ->
                        FilterChip(
                            selected = provider == type,
                            onClick = {
                                val prevDefaultUrl = SettingsRepository.defaultBaseUrlFor(provider)
                                val prevDefaultModel = SettingsRepository.defaultModelFor(provider)
                                provider = type
                                if (baseUrl.isBlank() || baseUrl == prevDefaultUrl) {
                                    baseUrl = SettingsRepository.defaultBaseUrlFor(type)
                                }
                                if (modelName.isBlank() || modelName == prevDefaultModel) {
                                    modelName = SettingsRepository.defaultModelFor(type)
                                }
                                inlineStatusMessage = null
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = {
                        baseUrl = it
                        inlineStatusMessage = null
                    },
                    label = { Text(strings.aiBaseUrlLabel) },
                    placeholder = { Text("https://.../v1") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_base_url_input")
                )

                if (AiSearchClient.isValidHttpUrl(baseUrl)) {
                    val resolvedChatPreview = remember(provider, baseUrl, modelName) {
                        when (provider) {
                            AiProviderType.GEMINI_REST -> {
                                val b = AiSearchClient.normalizeBaseUrl(baseUrl)
                                val m = modelName.trim().ifBlank { "gemini-2.5-flash" }.removePrefix("models/")
                                if (b.contains(":generateContent")) b else "$b/models/$m:generateContent"
                            }
                            AiProviderType.OPENAI_COMPATIBLE,
                            AiProviderType.CUSTOM -> AiSearchClient.buildOpenAiChatUrl(baseUrl)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${strings.resolvedEndpointLabel}: $resolvedChatPreview",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        inlineStatusMessage = null
                    },
                    label = { Text(strings.aiApiKeyLabel) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_api_key_input")
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = modelName,
                        onValueChange = {
                            modelName = it
                            inlineStatusMessage = null
                        },
                        label = { Text(strings.aiModelLabel) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_model_input")
                    )
                    OutlinedButton(
                        onClick = { onFetchModels(provider, baseUrl, apiKey) },
                        enabled = modelsState !is ModelsFetchState.Loading &&
                            AiSearchClient.isValidHttpUrl(baseUrl) &&
                            apiKey.isNotBlank(),
                        modifier = Modifier.testTag("fetch_models_button")
                    ) {
                        if (modelsState is ModelsFetchState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.fetchModels)
                        }
                    }
                }

                when (modelsState) {
                    is ModelsFetchState.Success -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${strings.fetchedModelsLabel} (${DateUtils.formatNumber(modelsState.models.size, isPersian)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            modelsState.models.take(20).forEach { fetchedModel ->
                                FilterChip(
                                    selected = modelName.trim() == fetchedModel,
                                    onClick = {
                                        modelName = fetchedModel
                                        inlineStatusMessage = null
                                    },
                                    label = {
                                        Text(
                                            text = fetchedModel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                    },
                                    modifier = Modifier.testTag("fetched_model_chip")
                                )
                            }
                        }
                    }
                    is ModelsFetchState.Error -> {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = modelsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> Unit
                }

                Spacer(Modifier.height(10.dp))

                // Context window limit setting + preset chips
                OutlinedTextField(
                    value = contextLimitText,
                    onValueChange = { raw ->
                        contextLimitText = raw.filter { it.isDigit() }.take(7)
                        inlineStatusMessage = null
                    },
                    label = { Text(strings.aiContextLimitLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_context_limit_input")
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(4_096, 8_192, 16_384, 32_000, 65_536, 128_000).forEach { presetTokens ->
                        FilterChip(
                            selected = resolvedContextLimit == presetTokens,
                            onClick = { contextLimitText = presetTokens.toString() },
                            label = {
                                Text(
                                    text = "${presetTokens / 1000}K",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveAiConfig(provider, baseUrl, modelName, apiKey, resolvedContextLimit)
                            inlineStatusMessage = strings.aiConfigSaved
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_ai_config_button")
                    ) {
                        Text(strings.saveAiConfig)
                    }
                    OutlinedButton(
                        onClick = {
                            inlineStatusMessage = null
                            onTestAiConnection(provider, baseUrl, modelName, apiKey, resolvedContextLimit)
                        },
                        enabled = testState !is ConnectionTestState.Testing,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_ai_connection_button")
                    ) {
                        if (testState is ConnectionTestState.Testing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(strings.testAiConnection)
                        }
                    }
                }

                if (apiKey.isNotBlank() || settings.aiApiKey.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                onClearAiConfig()
                                inlineStatusMessage = strings.aiConfigCleared
                            },
                            modifier = Modifier.testTag("clear_ai_config_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.clearAiConfig)
                        }
                    }
                }

                inlineStatusMessage?.let { msg ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                // Detected or persisted AI capabilities (stored in DataStore and enforced dynamically)
                val showCapabilities = testState is ConnectionTestState.Success || settings.aiCapabilitiesChecked
                val successState = testState as? ConnectionTestState.Success
                val capFileSupported = successState?.supportsFileUpload ?: settings.aiSupportsFileUpload
                val capImageSupported = successState?.supportsImageInput ?: settings.aiSupportsImageInput
                val capSystemSupported = successState?.supportsSystemPrompt ?: settings.aiSupportsSystemPrompt
                val capTempSupported = successState?.supportsTemperature ?: settings.aiSupportsTemperature
                val capJsonSupported = successState?.supportsJsonMode ?: settings.aiSupportsJsonMode
                val capMaxOut = successState?.maxOutputTokens ?: settings.aiMaxOutputTokens
                val detectedCtx = successState?.detectedContextLength
                    ?: if (settings.aiCapabilitiesChecked) settings.aiContextLimitTokens else null

                if (showCapabilities) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.aiCapabilitiesLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.aiConstraintsAppliedNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CapabilityBadge(
                            icon = Icons.Default.AttachFile,
                            label = if (capFileSupported) {
                                strings.capabilityFileSupported
                            } else {
                                strings.capabilityFileUnsupported
                            },
                            supported = capFileSupported
                        )
                        CapabilityBadge(
                            icon = Icons.Default.Image,
                            label = if (capImageSupported) {
                                strings.capabilityImageSupported
                            } else {
                                strings.capabilityImageUnsupported
                            },
                            supported = capImageSupported
                        )
                        CapabilityBadge(
                            icon = Icons.Default.SettingsApplications,
                            label = if (capSystemSupported) {
                                strings.capabilitySystemSupported
                            } else {
                                strings.capabilitySystemUnsupported
                            },
                            supported = capSystemSupported
                        )
                        CapabilityBadge(
                            icon = Icons.Default.Build,
                            label = if (capTempSupported) {
                                strings.capabilityTempSupported
                            } else {
                                strings.capabilityTempUnsupported
                            },
                            supported = capTempSupported
                        )
                        if (capJsonSupported) {
                            CapabilityBadge(
                                icon = Icons.Default.CheckCircle,
                                label = strings.capabilityJsonSupported,
                                supported = true
                            )
                        }
                        if (capMaxOut > 0) {
                            CapabilityBadge(
                                icon = Icons.Default.Info,
                                label = "${strings.aiMaxOutputTokensLabel}: ${DateUtils.formatNumber(capMaxOut, isPersian)}",
                                supported = true
                            )
                        }
                        if (detectedCtx != null) {
                            FilterChip(
                                selected = resolvedContextLimit == detectedCtx,
                                onClick = { contextLimitText = detectedCtx.toString() },
                                label = {
                                    Text(
                                        text = "${strings.capabilityDetectedCtx}: ${DateUtils.formatNumber(detectedCtx, isPersian)}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }

                when (testState) {
                    is ConnectionTestState.Success -> {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SelectionContainer {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "OK: ${testState.preview}" +
                                            if (testState.capabilitySummary.isNotBlank()) "\n${testState.capabilitySummary}" else "",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    is ConnectionTestState.Error -> {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SelectionContainer {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = testState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }

            // 4b. Offline Local AI Models (Persian / LiteRT-LM / Persistent Storage)
            LocalAiSettingsSection(
                settings = settings,
                downloadState = localModelDownloadState,
                statusMessage = localModelStatusMessage,
                statusIsError = localModelStatusIsError,
                isTestingLocalModel = isTestingLocalModel,
                localEngineState = localEngineState,
                onModeChange = onLocalAiModeChange,
                onIdleOffloadMinutesChange = onIdleOffloadMinutesChange,
                onOffloadNow = onOffloadLocalModelNow,
                onSelectModel = onSelectLocalModel,
                onDownloadModel = onDownloadLocalModel,
                onCancelDownload = onCancelLocalModelDownload,
                onDeleteModel = onDeleteLocalModel,
                onPickFolder = onPickLocalModelFolder,
                onGrantDefaultFolder = onGrantDefaultLocalModelFolder,
                onImportModelFile = onImportLocalModelFile,
                onScanSavedModels = onScanSavedLocalModels,
                onTestLocalModel = onTestLocalModel,
                onStopLocalModelTest = onStopLocalModelTest,
                onDismissStatus = onDismissLocalModelStatus
            )

            // 4c. AI Topic Categorization
            SettingsSectionCard(
                icon = Icons.Default.Category,
                title = strings.sectionTopicCategorization
            ) {
                Text(
                    text = strings.autoCategorizeSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.autoCategorizeToggle,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.aiAutoCategorizeEnabled,
                        onCheckedChange = onAutoCategorizeEnabledChange,
                        modifier = Modifier.testTag("settings_auto_categorize_switch")
                    )
                }
                AnimatedVisibility(visible = settings.aiAutoCategorizeEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.autoCategorizeIncomingToggle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.aiAutoCategorizeOnIncoming,
                            onCheckedChange = onAutoCategorizeIncomingChange,
                            modifier = Modifier.testTag("settings_auto_categorize_incoming_switch")
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = categorizePromptDraft,
                    onValueChange = { categorizePromptDraft = it },
                    label = { Text(strings.categorizePromptLabel) },
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_categorize_prompt_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onCategorizePromptReset()
                            categorizePromptDraft = SettingsRepository.DEFAULT_CATEGORIZE_PROMPT
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_categorize_prompt_reset")
                    ) {
                        Text(strings.resetPromptDefault, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onCategorizePromptSave(categorizePromptDraft) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_categorize_prompt_save")
                    ) {
                        Text(strings.apply, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenCategories,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_categories_button")
                ) {
                    Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.openCategoriesButton)
                }
            }

            // 5. Google Drive Backup & Restore + Device OAuth Fallbacks
            SettingsSectionCard(
                icon = Icons.Default.Backup,
                title = strings.sectionGoogleDriveBackup
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (driveState.isConnected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (driveState.isConnected) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = if (driveState.isConnected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (driveState.isConnected) {
                                    val email = driveState.accountEmail.ifBlank { "Google Account" }
                                    "${strings.driveConnectedLabel}: $email"
                                } else {
                                    strings.driveNotConnectedHint
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (settings.lastDriveBackupMs > 0L) {
                                val tsLabel = DateUtils.formatDateTime(
                                    settings.lastDriveBackupMs,
                                    calendarMode,
                                    usePersianDigits = isPersian
                                )
                                Text(
                                    text = "${strings.lastBackupLabel}: $tsLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(strings.backupScopeLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = settings.backupIncludeSms,
                        onClick = {
                            onBackupScopeChange(
                                !settings.backupIncludeSms,
                                settings.backupIncludeNotifications
                            )
                        },
                        label = { Text(strings.includeSmsLabel) },
                        modifier = Modifier.testTag("backup_scope_sms_chip")
                    )
                    FilterChip(
                        selected = settings.backupIncludeNotifications,
                        onClick = {
                            onBackupScopeChange(
                                settings.backupIncludeSms,
                                !settings.backupIncludeNotifications
                            )
                        },
                        label = { Text(strings.includeNotificationsLabel) },
                        modifier = Modifier.testTag("backup_scope_notifications_chip")
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                Spacer(Modifier.height(10.dp))

                val isAutoBackup = settings.backupSyncMode == BackupSyncMode.AUTOMATIC
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.backupSyncModeLabel, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (isAutoBackup) {
                                strings.backupModeAutoSubtitle
                            } else {
                                strings.backupModeManualSubtitle
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = isAutoBackup,
                        onCheckedChange = { enabled ->
                            onBackupSyncModeChange(
                                if (enabled) BackupSyncMode.AUTOMATIC else BackupSyncMode.MANUAL
                            )
                        },
                        modifier = Modifier.testTag("backup_auto_toggle")
                    )
                }

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isAutoBackup,
                        onClick = { onBackupSyncModeChange(BackupSyncMode.MANUAL) },
                        label = { Text(strings.backupModeManual) },
                        modifier = Modifier.testTag("backup_mode_manual_chip")
                    )
                    FilterChip(
                        selected = isAutoBackup,
                        onClick = { onBackupSyncModeChange(BackupSyncMode.AUTOMATIC) },
                        label = { Text(strings.backupModeAutomatic) },
                        modifier = Modifier.testTag("backup_mode_auto_chip")
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (!driveState.isConnected) {
                    Button(
                        onClick = onConnectGoogleDrive,
                        enabled = !driveState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("connect_drive_button")
                    ) {
                        if (driveState.isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.driveConnectButton)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onConnectDriveFallbackAccount,
                        enabled = !driveState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drive_fallback_account_button")
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.driveFallbackAccountButton)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { onToggleDriveTroubleshooting(!driveState.showTroubleshooting) },
                            modifier = Modifier.testTag("toggle_drive_troubleshooting_button")
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.driveTroubleshootingTitle)
                        }
                    }

                    AnimatedVisibility(visible = driveState.showTroubleshooting) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.driveDiagnosticsHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                SelectionContainer {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${strings.drivePackageLabel}: $apkPackageName",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                        Text(
                                            text = "${strings.driveSha1Label}: $apkSha1Fingerprint",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        val diag = "Package: $apkPackageName\nSHA-1: $apkSha1Fingerprint\nRedirect URI: $apkPackageName:/oauth2redirect"
                                        clipboard.setText(AnnotatedString(diag))
                                        diagCopiedMessage = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (diagCopiedMessage) strings.copiedToClipboard else strings.driveCopyDiagInfo)
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                                Text(
                                    text = strings.driveLoopbackHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = customClientId,
                                    onValueChange = { customClientId = it },
                                    label = { Text(strings.driveCustomClientIdLabel) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = { onLaunchDriveLoopbackPkce(customClientId) },
                                    enabled = customClientId.isNotBlank() && !driveState.isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drive_loopback_pkce_button")
                                ) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.driveLoopbackPkceButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = { onLaunchDriveBrowserPkce(customClientId) },
                                    enabled = customClientId.isNotBlank() && !driveState.isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.driveBrowserLoginButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                if (customClientId.isNotBlank()) {
                                    OutlinedTextField(
                                        value = manualPkceCodeInput,
                                        onValueChange = { manualPkceCodeInput = it },
                                        label = { Text("OAuth Redirect URL / Code") },
                                        singleLine = true,
                                        trailingIcon = {
                                            TextButton(
                                                onClick = { onCompleteDriveBrowserPkce(manualPkceCodeInput) },
                                                enabled = manualPkceCodeInput.isNotBlank()
                                            ) {
                                                Text(strings.apply)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                                OutlinedTextField(
                                    value = manualAccessTokenInput,
                                    onValueChange = { manualAccessTokenInput = it },
                                    label = { Text(strings.drivePasteTokenLabel) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { onConnectDriveWithToken(manualAccessTokenInput) },
                                    enabled = manualAccessTokenInput.isNotBlank() && !driveState.isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(strings.driveConnectWithTokenButton)
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onBackupToGoogleDrive,
                            enabled = !driveState.isBusy && (settings.backupIncludeSms || settings.backupIncludeNotifications),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drive_backup_now_button")
                        ) {
                            if (driveState.isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.backupNowButton)
                            }
                        }
                        OutlinedButton(
                            onClick = onRefreshDriveBackups,
                            enabled = !driveState.isBusy,
                            modifier = Modifier.testTag("drive_refresh_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = strings.refreshDriveBackups, modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(
                            onClick = onDisconnectGoogleDrive,
                            enabled = !driveState.isBusy,
                            modifier = Modifier.testTag("disconnect_drive_button")
                        ) {
                            Text(strings.driveDisconnectButton)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    if (driveState.backups.isEmpty() && !driveState.isBusy) {
                        Text(
                            text = strings.driveBackupsEmpty,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (backup in driveState.backups) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = backup.name,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                                maxLines = 1
                                            )
                                            val ts = DateFormatter.formatChatTimestamp(
                                                backup.modifiedAtMs,
                                                calendarMode,
                                                usePersianDigits = isPersian
                                            )
                                            val smsN = DateUtils.formatNumber(backup.smsCount, isPersian)
                                            val notifN = DateUtils.formatNumber(backup.notificationCount, isPersian)
                                            Text(
                                                text = "$ts • $smsN ${strings.smsLabel} • $notifN ${strings.notificationLabel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onRestoreFromGoogleDrive(backup.id) },
                                            enabled = !driveState.isBusy && (settings.backupIncludeSms || settings.backupIncludeNotifications),
                                            modifier = Modifier.testTag("drive_restore_button")
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.restoreButton)
                                        }
                                        IconButton(
                                            onClick = { onDeleteDriveBackup(backup.id) },
                                            enabled = !driveState.isBusy
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportLocalBackup,
                        enabled = !driveState.isBusy && (settings.backupIncludeSms || settings.backupIncludeNotifications),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_local_backup_button")
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportLocalBackup)
                    }
                    OutlinedButton(
                        onClick = onImportLocalBackup,
                        enabled = !driveState.isBusy && (settings.backupIncludeSms || settings.backupIncludeNotifications),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_local_backup_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.importLocalBackup)
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                Spacer(Modifier.height(10.dp))

                Text(strings.privateJsonBackupTitle, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.privateJsonBackupSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onCreateLocalJsonBackup,
                    enabled = !driveState.isBusy && (settings.backupIncludeSms || settings.backupIncludeNotifications),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_local_json_backup_button")
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.createLocalJsonBackup)
                }

                Spacer(Modifier.height(8.dp))
                if (localBackups.isEmpty()) {
                    Text(
                        text = strings.noLocalJsonBackups,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        localBackups.forEach { file ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = file.fileName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sizeKb = String.format(java.util.Locale.US, "%.1f KB", file.sizeBytes / 1024.0)
                                        val ts = DateFormatter.formatChatTimestamp(
                                            file.lastModifiedMs,
                                            calendarMode,
                                            usePersianDigits = isPersian
                                        )
                                        Text(
                                            text = "$ts • $sizeKb",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onRestoreLocalJsonBackup(file.fileName) },
                                        enabled = !driveState.isBusy,
                                        modifier = Modifier.testTag("restore_local_backup_${file.fileName}")
                                    ) {
                                        Text(strings.restoreAction)
                                    }
                                    IconButton(
                                        onClick = { onDeleteLocalJsonBackup(file.fileName) },
                                        enabled = !driveState.isBusy
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = strings.deleteAction,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                driveState.statusMessage?.let { statusMsg ->
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (driveState.isError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SelectionContainer {
                            Text(
                                text = statusMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (driveState.isError) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // 6. Appearance
            SettingsSectionCard(
                icon = Icons.Default.Palette,
                title = strings.sectionAppearance
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        label = { Text(strings.themeSystem) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                        label = { Text(strings.themeLight) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeModeChange(ThemeMode.DARK) },
                        label = { Text(strings.themeDark) }
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.dynamicColorToggle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                strings.dynamicColorSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.dynamicColor,
                            onCheckedChange = onDynamicColorChange
                        )
                    }
                }
            }

            // Local Web Host
            LocalWebHostSettingsSection(
                webHostStatus = webHostStatus,
                savedPort = settings.webHostPort,
                savedPin = settings.webHostPin,
                savedAllowLan = settings.webHostAllowLan,
                onToggleServer = onToggleWebHost,
                onSavePort = onWebHostPortChange,
                onSavePin = onWebHostPinChange,
                onRegeneratePin = onRegenerateWebHostPin,
                onSaveAllowLan = onWebHostAllowLanChange
            )

            // 7. About / Release Version Info
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.sectionAbout, style = MaterialTheme.typography.titleSmall)
                    val verCode = DateUtils.formatNumber(BuildConfig.VERSION_CODE, isPersian)
                    Text(
                        text = "${strings.versionLabel} ${BuildConfig.VERSION_NAME} ($verCode)",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        ScrollToBottomScrollButton(
            scrollState = scrollState,
            testTag = "settings_scroll_bottom",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        )
        }
    }
}

@Composable
private fun CapabilityBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    supported: Boolean
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (supported) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = if (supported) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (supported) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
