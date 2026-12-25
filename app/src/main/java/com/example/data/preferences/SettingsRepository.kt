package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.localization.AppLanguage
import com.example.core.localization.CalendarMode
import com.example.core.localization.CalendarPreference
import com.example.core.localization.resolveIsPersian
import com.example.core.security.KeystoreCrypto
import com.example.data.ai.local.InstalledLocalModel
import com.example.data.ai.local.InstalledLocalModelCodec
import com.example.data.ai.local.LocalAiMode
import com.example.data.local.AiProviderType
import com.example.data.local.BackupSyncMode
import com.example.data.local.ThemeMode
import com.example.sms.MutedSender
import com.example.sms.MutedSenderCodec
import com.example.sms.ReplyWatch
import com.example.sms.ReplyWatchCodec
import com.example.sms.ScheduledSmsCodec
import com.example.sms.ScheduledSmsItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.appSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ai_sms_settings"
)

enum class SmsSortOrder {
    UNREAD_FIRST,
    NEWEST_FIRST,
    OLDEST_FIRST,
    NAME_ASC
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val calendarPreference: CalendarPreference = CalendarPreference.AUTO,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val captureNotifications: Boolean = true,
    val aiProviderType: AiProviderType = AiProviderType.OPENAI_COMPATIBLE,
    val aiBaseUrl: String = "https://api.openai.com/v1",
    val aiModelName: String = "gpt-4o-mini",
    val aiApiKey: String = "",
    val aiContextLimitTokens: Int = 32_000,
    val aiMaxOutputTokens: Int = 4_096,
    val aiSupportsFileUpload: Boolean = false,
    val aiSupportsImageInput: Boolean = false,
    val aiSupportsSystemPrompt: Boolean = true,
    val aiSupportsTemperature: Boolean = true,
    val aiSupportsJsonMode: Boolean = false,
    val aiCapabilitiesChecked: Boolean = false,
    val aiCapabilitiesDetail: String = "",
    val smsNotificationsEnabled: Boolean = true,
    val showNotificationPreviewText: Boolean = true,
    val notificationVibrate: Boolean = true,
    val smsRingtoneUri: String = "",
    val smsRingtoneTitle: String = "",
    val notificationChannelVersion: Int = 1,
    val lastDefaultSmsBannerShownMs: Long = 0L,
    val backupIncludeSms: Boolean = true,
    val backupIncludeNotifications: Boolean = true,
    val backupSyncMode: BackupSyncMode = BackupSyncMode.MANUAL,
    val driveConnectedEmail: String = "",
    val driveAccessToken: String = "",
    val driveRefreshToken: String = "",
    val driveCustomClientId: String = "",
    val lastDriveBackupMs: Long = 0L,
    val quickReplyTemplates: List<String> = emptyList(),
    val hasCustomQuickReplies: Boolean = false,
    val autoCopyOtp: Boolean = false,
    val smsSortOrder: SmsSortOrder = SmsSortOrder.UNREAD_FIRST,
    val blockedNotificationPackages: Set<String> = emptySet(),
    val blockedNotificationKeywords: Set<String> = emptySet(),
    val replyWatches: List<ReplyWatch> = emptyList(),
    val replyWatchIntervalMinutes: Int = 5,
    val replyWatchVibrate: Boolean = true,
    val replyWatchChannelVersion: Int = 1,
    val localAiMode: LocalAiMode = LocalAiMode.CLOUD_WITH_LOCAL_FALLBACK,
    val selectedLocalModelId: String = "",
    val installedLocalModels: List<InstalledLocalModel> = emptyList(),
    val customModelFolderUri: String = "",
    val localAiIdleOffloadMinutes: Int = 5,
    val scheduledSmsList: List<ScheduledSmsItem> = emptyList(),
    val webHostPort: Int = 4040,
    val webHostPin: String = "",
    val webHostAllowLan: Boolean = true,
    val aiAutoCategorizeEnabled: Boolean = false,
    val aiAutoCategorizeOnIncoming: Boolean = true,
    val aiCategorizePrompt: String = SettingsRepository.DEFAULT_CATEGORIZE_PROMPT,
    val mutedSmsSenders: List<MutedSender> = emptyList(),
    val smsAutoRetryEnabled: Boolean = false,
    val smsRetryIntervalSeconds: Int = 60,
    val smsMaxRetries: Int = 2
) {
    fun isSenderMuted(threadId: Long, address: String): Boolean =
        mutedSmsSenders.any { it.matches(threadId, address) }
    val activeLocalModel: InstalledLocalModel?
        get() = installedLocalModels.firstOrNull { it.modelId == selectedLocalModelId }
            ?: installedLocalModels.firstOrNull()

    val isLocalAiReady: Boolean
        get() = activeLocalModel != null && localAiMode != LocalAiMode.CLOUD_ONLY

    val isAiConfigured: Boolean
        get() = (aiBaseUrl.isNotBlank() && aiModelName.isNotBlank() && aiApiKey.isNotBlank() && localAiMode != LocalAiMode.LOCAL_ONLY) ||
            isLocalAiReady

    val isCloudAiConfigured: Boolean
        get() = aiBaseUrl.isNotBlank() && aiModelName.isNotBlank() && aiApiKey.isNotBlank()

    val resolvedCalendarMode: CalendarMode
        get() = calendarPreference.resolve(language.resolveIsPersian())

    fun resolvedQuickReplies(isPersian: Boolean): List<String> =
        if (hasCustomQuickReplies) quickReplyTemplates else SettingsRepository.defaultQuickReplies(isPersian)
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val CALENDAR_PREFERENCE = stringPreferencesKey("calendar_preference")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val CAPTURE_NOTIFICATIONS = booleanPreferencesKey("capture_notifications")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_API_KEY_ENC = stringPreferencesKey("ai_api_key_enc")
        val AI_CONTEXT_LIMIT_TOKENS = intPreferencesKey("ai_context_limit_tokens")
        val AI_MAX_OUTPUT_TOKENS = intPreferencesKey("ai_max_output_tokens")
        val AI_SUPPORTS_FILE_UPLOAD = booleanPreferencesKey("ai_supports_file_upload")
        val AI_SUPPORTS_IMAGE_INPUT = booleanPreferencesKey("ai_supports_image_input")
        val AI_SUPPORTS_SYSTEM_PROMPT = booleanPreferencesKey("ai_supports_system_prompt")
        val AI_SUPPORTS_TEMPERATURE = booleanPreferencesKey("ai_supports_temperature")
        val AI_SUPPORTS_JSON_MODE = booleanPreferencesKey("ai_supports_json_mode")
        val AI_CAPABILITIES_CHECKED = booleanPreferencesKey("ai_capabilities_checked")
        val AI_CAPABILITIES_DETAIL = stringPreferencesKey("ai_capabilities_detail")
        val SMS_NOTIFICATIONS_ENABLED = booleanPreferencesKey("sms_notifications_enabled")
        val SHOW_NOTIFICATION_PREVIEW_TEXT = booleanPreferencesKey("show_notification_preview_text")
        val NOTIFICATION_VIBRATE = booleanPreferencesKey("notification_vibrate")
        val SMS_RINGTONE_URI = stringPreferencesKey("sms_ringtone_uri")
        val SMS_RINGTONE_TITLE = stringPreferencesKey("sms_ringtone_title")
        val NOTIFICATION_CHANNEL_VERSION = intPreferencesKey("notification_channel_version")
        val LAST_DEFAULT_SMS_BANNER_MS = longPreferencesKey("last_default_sms_banner_ms")
        val BACKUP_INCLUDE_SMS = booleanPreferencesKey("backup_include_sms")
        val BACKUP_INCLUDE_NOTIFICATIONS = booleanPreferencesKey("backup_include_notifications")
        val BACKUP_SYNC_MODE = stringPreferencesKey("backup_sync_mode")
        val DRIVE_CONNECTED_EMAIL = stringPreferencesKey("drive_connected_email")
        val DRIVE_ACCESS_TOKEN_ENC = stringPreferencesKey("drive_access_token_enc")
        val DRIVE_REFRESH_TOKEN_ENC = stringPreferencesKey("drive_refresh_token_enc")
        val DRIVE_CUSTOM_CLIENT_ID = stringPreferencesKey("drive_custom_client_id")
        val LAST_DRIVE_BACKUP_MS = longPreferencesKey("last_drive_backup_ms")
        val QUICK_REPLY_TEMPLATES_JSON = stringPreferencesKey("quick_reply_templates_json")
        val HAS_CUSTOM_QUICK_REPLIES = booleanPreferencesKey("has_custom_quick_replies")
        val SMS_SORT_ORDER = stringPreferencesKey("sms_sort_order")
        val AUTO_COPY_OTP = booleanPreferencesKey("auto_copy_otp")
        val BLOCKED_NOTIF_PACKAGES_JSON = stringPreferencesKey("blocked_notif_packages_json")
        val BLOCKED_NOTIF_KEYWORDS_JSON = stringPreferencesKey("blocked_notif_keywords_json")
        val REPLY_WATCHES_JSON = stringPreferencesKey("reply_watches_json")
        val REPLY_WATCH_INTERVAL_MINUTES = intPreferencesKey("reply_watch_interval_minutes")
        val REPLY_WATCH_VIBRATE = booleanPreferencesKey("reply_watch_vibrate")
        val REPLY_WATCH_CHANNEL_VERSION = intPreferencesKey("reply_watch_channel_version")
        val LOCAL_AI_MODE = stringPreferencesKey("local_ai_mode")
        val SELECTED_LOCAL_MODEL_ID = stringPreferencesKey("selected_local_model_id")
        val INSTALLED_LOCAL_MODELS_JSON = stringPreferencesKey("installed_local_models_json")
        val CUSTOM_MODEL_FOLDER_URI = stringPreferencesKey("custom_model_folder_uri")
        val LOCAL_AI_IDLE_OFFLOAD_MINUTES = intPreferencesKey("local_ai_idle_offload_minutes")
        val SCHEDULED_SMS_JSON = stringPreferencesKey("scheduled_sms_json")
        val WEB_HOST_PORT = intPreferencesKey("web_host_port")
        val WEB_HOST_PIN_ENC = stringPreferencesKey("web_host_pin_enc")
        val WEB_HOST_ALLOW_LAN = booleanPreferencesKey("web_host_allow_lan")
        val AI_AUTO_CATEGORIZE_ENABLED = booleanPreferencesKey("ai_auto_categorize_enabled")
        val AI_AUTO_CATEGORIZE_ON_INCOMING = booleanPreferencesKey("ai_auto_categorize_on_incoming")
        val AI_CATEGORIZE_PROMPT = stringPreferencesKey("ai_categorize_prompt")
        val MUTED_SMS_SENDERS_JSON = stringPreferencesKey("muted_sms_senders_json")
        val SMS_AUTO_RETRY_ENABLED = booleanPreferencesKey("sms_auto_retry_enabled")
        val SMS_RETRY_INTERVAL_SECONDS = intPreferencesKey("sms_retry_interval_seconds")
        val SMS_MAX_RETRIES = intPreferencesKey("sms_max_retries")
    }

    val settingsFlow: Flow<AppSettings> = context.appSettingsDataStore.data.map { prefs ->
        val provider = runCatching {
            AiProviderType.valueOf(prefs[Keys.AI_PROVIDER] ?: AiProviderType.OPENAI_COMPATIBLE.name)
        }.getOrDefault(AiProviderType.OPENAI_COMPATIBLE)

        val theme = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        val calPref = runCatching {
            CalendarPreference.valueOf(prefs[Keys.CALENDAR_PREFERENCE] ?: CalendarPreference.AUTO.name)
        }.getOrDefault(CalendarPreference.AUTO)

        val syncMode = runCatching {
            BackupSyncMode.valueOf(prefs[Keys.BACKUP_SYNC_MODE] ?: BackupSyncMode.MANUAL.name)
        }.getOrDefault(BackupSyncMode.MANUAL)

        val encKey = prefs[Keys.AI_API_KEY_ENC].orEmpty()
        val decryptedKey = if (encKey.isNotEmpty()) KeystoreCrypto.decrypt(encKey) else ""

        val encDriveToken = prefs[Keys.DRIVE_ACCESS_TOKEN_ENC].orEmpty()
        val decryptedDriveToken = if (encDriveToken.isNotEmpty()) KeystoreCrypto.decrypt(encDriveToken) else ""

        val encDriveRefresh = prefs[Keys.DRIVE_REFRESH_TOKEN_ENC].orEmpty()
        val decryptedDriveRefresh = if (encDriveRefresh.isNotEmpty()) KeystoreCrypto.decrypt(encDriveRefresh) else ""

        val encWebPin = prefs[Keys.WEB_HOST_PIN_ENC].orEmpty()
        val decryptedWebPin = if (encWebPin.isNotEmpty()) KeystoreCrypto.decrypt(encWebPin) else ""

        AppSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            calendarPreference = calPref,
            themeMode = theme,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            captureNotifications = prefs[Keys.CAPTURE_NOTIFICATIONS] ?: true,
            aiProviderType = provider,
            aiBaseUrl = prefs[Keys.AI_BASE_URL] ?: defaultBaseUrlFor(provider),
            aiModelName = prefs[Keys.AI_MODEL] ?: defaultModelFor(provider),
            aiApiKey = decryptedKey,
            aiContextLimitTokens = (prefs[Keys.AI_CONTEXT_LIMIT_TOKENS] ?: 32_000).coerceIn(1_024, 2_000_000),
            aiMaxOutputTokens = (prefs[Keys.AI_MAX_OUTPUT_TOKENS] ?: 4_096).coerceIn(256, 131_072),
            aiSupportsFileUpload = prefs[Keys.AI_SUPPORTS_FILE_UPLOAD] ?: false,
            aiSupportsImageInput = prefs[Keys.AI_SUPPORTS_IMAGE_INPUT] ?: false,
            aiSupportsSystemPrompt = prefs[Keys.AI_SUPPORTS_SYSTEM_PROMPT] ?: true,
            aiSupportsTemperature = prefs[Keys.AI_SUPPORTS_TEMPERATURE] ?: true,
            aiSupportsJsonMode = prefs[Keys.AI_SUPPORTS_JSON_MODE] ?: false,
            aiCapabilitiesChecked = prefs[Keys.AI_CAPABILITIES_CHECKED] ?: false,
            aiCapabilitiesDetail = prefs[Keys.AI_CAPABILITIES_DETAIL].orEmpty(),
            smsNotificationsEnabled = prefs[Keys.SMS_NOTIFICATIONS_ENABLED] ?: true,
            showNotificationPreviewText = prefs[Keys.SHOW_NOTIFICATION_PREVIEW_TEXT] ?: true,
            notificationVibrate = prefs[Keys.NOTIFICATION_VIBRATE] ?: true,
            smsRingtoneUri = prefs[Keys.SMS_RINGTONE_URI].orEmpty(),
            smsRingtoneTitle = prefs[Keys.SMS_RINGTONE_TITLE].orEmpty(),
            notificationChannelVersion = (prefs[Keys.NOTIFICATION_CHANNEL_VERSION] ?: 1).coerceAtLeast(1),
            lastDefaultSmsBannerShownMs = prefs[Keys.LAST_DEFAULT_SMS_BANNER_MS] ?: 0L,
            backupIncludeSms = prefs[Keys.BACKUP_INCLUDE_SMS] ?: true,
            backupIncludeNotifications = prefs[Keys.BACKUP_INCLUDE_NOTIFICATIONS] ?: true,
            backupSyncMode = syncMode,
            driveConnectedEmail = prefs[Keys.DRIVE_CONNECTED_EMAIL].orEmpty(),
            driveAccessToken = decryptedDriveToken,
            driveRefreshToken = decryptedDriveRefresh,
            driveCustomClientId = prefs[Keys.DRIVE_CUSTOM_CLIENT_ID].orEmpty(),
            lastDriveBackupMs = prefs[Keys.LAST_DRIVE_BACKUP_MS] ?: 0L,
            quickReplyTemplates = decodeQuickReplies(prefs[Keys.QUICK_REPLY_TEMPLATES_JSON].orEmpty()),
            hasCustomQuickReplies = prefs[Keys.HAS_CUSTOM_QUICK_REPLIES] ?: false,
            autoCopyOtp = prefs[Keys.AUTO_COPY_OTP] ?: false,
            smsSortOrder = runCatching {
                SmsSortOrder.valueOf(prefs[Keys.SMS_SORT_ORDER] ?: SmsSortOrder.UNREAD_FIRST.name)
            }.getOrDefault(SmsSortOrder.UNREAD_FIRST),
            blockedNotificationPackages = decodeQuickReplies(prefs[Keys.BLOCKED_NOTIF_PACKAGES_JSON].orEmpty()).toSet(),
            blockedNotificationKeywords = decodeQuickReplies(prefs[Keys.BLOCKED_NOTIF_KEYWORDS_JSON].orEmpty()).toSet(),
            replyWatches = ReplyWatchCodec.decode(prefs[Keys.REPLY_WATCHES_JSON].orEmpty()),
            replyWatchIntervalMinutes = (prefs[Keys.REPLY_WATCH_INTERVAL_MINUTES] ?: 5).coerceIn(1, 1440),
            replyWatchVibrate = prefs[Keys.REPLY_WATCH_VIBRATE] ?: true,
            replyWatchChannelVersion = (prefs[Keys.REPLY_WATCH_CHANNEL_VERSION] ?: 1).coerceAtLeast(1),
            localAiMode = runCatching {
                LocalAiMode.valueOf(prefs[Keys.LOCAL_AI_MODE] ?: LocalAiMode.CLOUD_WITH_LOCAL_FALLBACK.name)
            }.getOrDefault(LocalAiMode.CLOUD_WITH_LOCAL_FALLBACK),
            selectedLocalModelId = prefs[Keys.SELECTED_LOCAL_MODEL_ID].orEmpty(),
            installedLocalModels = InstalledLocalModelCodec.decode(prefs[Keys.INSTALLED_LOCAL_MODELS_JSON].orEmpty()),
            customModelFolderUri = prefs[Keys.CUSTOM_MODEL_FOLDER_URI].orEmpty(),
            localAiIdleOffloadMinutes = (prefs[Keys.LOCAL_AI_IDLE_OFFLOAD_MINUTES] ?: 5).coerceIn(0, 120),
            scheduledSmsList = ScheduledSmsCodec.decode(prefs[Keys.SCHEDULED_SMS_JSON].orEmpty()),
            webHostPort = (prefs[Keys.WEB_HOST_PORT] ?: 4040).coerceIn(1024, 65535),
            webHostPin = decryptedWebPin,
            webHostAllowLan = prefs[Keys.WEB_HOST_ALLOW_LAN] ?: true,
            aiAutoCategorizeEnabled = prefs[Keys.AI_AUTO_CATEGORIZE_ENABLED] ?: false,
            aiAutoCategorizeOnIncoming = prefs[Keys.AI_AUTO_CATEGORIZE_ON_INCOMING] ?: true,
            aiCategorizePrompt = prefs[Keys.AI_CATEGORIZE_PROMPT]?.takeIf { it.isNotBlank() }
                ?: DEFAULT_CATEGORIZE_PROMPT,
            mutedSmsSenders = MutedSenderCodec.decode(prefs[Keys.MUTED_SMS_SENDERS_JSON].orEmpty()),
            smsAutoRetryEnabled = prefs[Keys.SMS_AUTO_RETRY_ENABLED] ?: false,
            smsRetryIntervalSeconds = (prefs[Keys.SMS_RETRY_INTERVAL_SECONDS] ?: 60).coerceIn(5, 86_400),
            smsMaxRetries = (prefs[Keys.SMS_MAX_RETRIES] ?: 2).coerceIn(0, 10)
        )
    }

    val calendarModeFlow: Flow<CalendarMode> = settingsFlow
        .map { it.resolvedCalendarMode }
        .distinctUntilChanged()

    suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.appSettingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setCalendarPreference(preference: CalendarPreference) {
        context.appSettingsDataStore.edit { it[Keys.CALENDAR_PREFERENCE] = preference.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.appSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setCaptureNotifications(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.CAPTURE_NOTIFICATIONS] = enabled }
    }

    suspend fun setSmsNotificationsEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.SMS_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setShowNotificationPreviewText(enabled: Boolean) {
        context.appSettingsDataStore.edit { it[Keys.SHOW_NOTIFICATION_PREVIEW_TEXT] = enabled }
    }

    suspend fun setNotificationVibrate(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_VIBRATE] = enabled
            val curVer = (prefs[Keys.NOTIFICATION_CHANNEL_VERSION] ?: 1).coerceAtLeast(1)
            prefs[Keys.NOTIFICATION_CHANNEL_VERSION] = curVer + 1
        }
    }

    suspend fun setSmsRingtone(uri: String, title: String) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.SMS_RINGTONE_URI] = uri.trim()
            prefs[Keys.SMS_RINGTONE_TITLE] = title.trim()
            val curVer = (prefs[Keys.NOTIFICATION_CHANNEL_VERSION] ?: 1).coerceAtLeast(1)
            prefs[Keys.NOTIFICATION_CHANNEL_VERSION] = curVer + 1
        }
    }

    suspend fun setLastDefaultSmsBannerShownMs(timestampMs: Long) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.LAST_DEFAULT_SMS_BANNER_MS] = timestampMs
        }
    }

    suspend fun setBackupScope(includeSms: Boolean, includeNotifications: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.BACKUP_INCLUDE_SMS] = includeSms
            prefs[Keys.BACKUP_INCLUDE_NOTIFICATIONS] = includeNotifications
        }
    }

    suspend fun setBackupSyncMode(mode: BackupSyncMode) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.BACKUP_SYNC_MODE] = mode.name
        }
    }

    suspend fun setDriveConnectionInfo(email: String) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.DRIVE_CONNECTED_EMAIL] = email.trim()
        }
    }

    suspend fun setDriveTokens(accessToken: String, refreshToken: String = "") {
        val cleanAccess = accessToken.trim()
        val cleanRefresh = refreshToken.trim()
        val encAccess = if (cleanAccess.isNotEmpty()) KeystoreCrypto.encrypt(cleanAccess) else ""
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.DRIVE_ACCESS_TOKEN_ENC] = encAccess
            if (cleanRefresh.isNotEmpty()) {
                prefs[Keys.DRIVE_REFRESH_TOKEN_ENC] = KeystoreCrypto.encrypt(cleanRefresh)
            } else if (cleanAccess.isEmpty()) {
                prefs.remove(Keys.DRIVE_REFRESH_TOKEN_ENC)
            }
        }
    }

    suspend fun setDriveCustomClientId(clientId: String) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.DRIVE_CUSTOM_CLIENT_ID] = clientId.trim()
        }
    }

    suspend fun setLastDriveBackupMs(timestampMs: Long) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.LAST_DRIVE_BACKUP_MS] = timestampMs
        }
    }

    suspend fun saveQuickReplyTemplates(templates: List<String>) {
        val cleaned = templates.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val json = JSONArray().apply { cleaned.forEach { put(it) } }.toString()
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.QUICK_REPLY_TEMPLATES_JSON] = json
            prefs[Keys.HAS_CUSTOM_QUICK_REPLIES] = true
        }
    }

    suspend fun resetQuickReplyTemplates() {
        context.appSettingsDataStore.edit { prefs ->
            prefs.remove(Keys.QUICK_REPLY_TEMPLATES_JSON)
            prefs.remove(Keys.HAS_CUSTOM_QUICK_REPLIES)
        }
    }

    suspend fun setAutoCopyOtp(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.AUTO_COPY_OTP] = enabled
        }
    }

    suspend fun setSmsSortOrder(order: SmsSortOrder) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.SMS_SORT_ORDER] = order.name
        }
    }

    suspend fun saveBlockedNotificationPackages(packages: Set<String>) {
        val cleaned = packages.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        val json = JSONArray().apply { cleaned.forEach { put(it) } }.toString()
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.BLOCKED_NOTIF_PACKAGES_JSON] = json
        }
    }

    suspend fun saveBlockedNotificationKeywords(keywords: Set<String>) {
        val cleaned = keywords.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        val json = JSONArray().apply { cleaned.forEach { put(it) } }.toString()
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.BLOCKED_NOTIF_KEYWORDS_JSON] = json
        }
    }

    suspend fun saveReplyWatches(watches: List<ReplyWatch>) {
        val encoded = ReplyWatchCodec.encode(watches)
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.REPLY_WATCHES_JSON] = encoded
        }
    }

    suspend fun setReplyWatchIntervalMinutes(minutes: Int) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.REPLY_WATCH_INTERVAL_MINUTES] = minutes.coerceIn(1, 1440)
        }
    }

    suspend fun setReplyWatchVibrate(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.REPLY_WATCH_VIBRATE] = enabled
            val curVer = (prefs[Keys.REPLY_WATCH_CHANNEL_VERSION] ?: 1).coerceAtLeast(1)
            prefs[Keys.REPLY_WATCH_CHANNEL_VERSION] = curVer + 1
        }
    }

    suspend fun setLocalAiMode(mode: LocalAiMode) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.LOCAL_AI_MODE] = mode.name
        }
    }

    suspend fun setSelectedLocalModelId(modelId: String) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.SELECTED_LOCAL_MODEL_ID] = modelId.trim()
        }
    }

    suspend fun saveInstalledLocalModels(models: List<InstalledLocalModel>) {
        val encoded = InstalledLocalModelCodec.encode(models)
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.INSTALLED_LOCAL_MODELS_JSON] = encoded
        }
    }

    suspend fun setCustomModelFolderUri(uriString: String) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_MODEL_FOLDER_URI] = uriString.trim()
        }
    }

    suspend fun setLocalAiIdleOffloadMinutes(minutes: Int) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.LOCAL_AI_IDLE_OFFLOAD_MINUTES] = minutes.coerceIn(0, 120)
        }
    }

    suspend fun saveScheduledSmsList(items: List<ScheduledSmsItem>) {
        val encoded = ScheduledSmsCodec.encode(items)
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.SCHEDULED_SMS_JSON] = encoded
        }
    }

    suspend fun setWebHostPort(port: Int) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.WEB_HOST_PORT] = port.coerceIn(1024, 65535)
        }
    }

    suspend fun setWebHostPin(pin: String) {
        val clean = pin.trim().take(24)
        val encrypted = if (clean.isNotEmpty()) KeystoreCrypto.encrypt(clean) else ""
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.WEB_HOST_PIN_ENC] = encrypted
        }
    }

    suspend fun setWebHostAllowLan(allowLan: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.WEB_HOST_ALLOW_LAN] = allowLan
        }
    }

    suspend fun setAiAutoCategorizeEnabled(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.AI_AUTO_CATEGORIZE_ENABLED] = enabled
        }
    }

    suspend fun setAiAutoCategorizeOnIncoming(enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.AI_AUTO_CATEGORIZE_ON_INCOMING] = enabled
        }
    }

    suspend fun setAiCategorizePrompt(prompt: String) {
        val clean = prompt.trim().ifBlank { DEFAULT_CATEGORIZE_PROMPT }
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.AI_CATEGORIZE_PROMPT] = clean
        }
    }

    suspend fun resetAiCategorizePrompt() {
        context.appSettingsDataStore.edit { prefs ->
            prefs.remove(Keys.AI_CATEGORIZE_PROMPT)
        }
    }

    suspend fun saveMutedSmsSenders(items: List<MutedSender>) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.MUTED_SMS_SENDERS_JSON] = MutedSenderCodec.encode(items)
        }
    }

    suspend fun toggleMutedSender(
        threadId: Long,
        address: String,
        displayName: String
    ): Boolean {
        var nowMuted = false
        context.appSettingsDataStore.edit { prefs ->
            val current = MutedSenderCodec.decode(prefs[Keys.MUTED_SMS_SENDERS_JSON].orEmpty())
            val existingIdx = current.indexOfFirst { it.matches(threadId, address) }
            val updated = if (existingIdx >= 0) {
                nowMuted = false
                current.toMutableList().apply { removeAt(existingIdx) }
            } else {
                nowMuted = true
                val norm = com.example.data.sms.ContactsRepository.normalizeNumberKey(address)
                current + MutedSender(
                    threadId = threadId,
                    address = address.trim(),
                    normalizedAddress = norm,
                    displayName = displayName.trim().ifBlank { address.trim() },
                    mutedAtMs = System.currentTimeMillis()
                )
            }
            prefs[Keys.MUTED_SMS_SENDERS_JSON] = MutedSenderCodec.encode(updated)
        }
        return nowMuted
    }

    suspend fun setSmsAutoRetrySettings(
        enabled: Boolean,
        intervalSeconds: Int,
        maxRetries: Int
    ) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.SMS_AUTO_RETRY_ENABLED] = enabled
            prefs[Keys.SMS_RETRY_INTERVAL_SECONDS] = intervalSeconds.coerceIn(5, 86_400)
            prefs[Keys.SMS_MAX_RETRIES] = maxRetries.coerceIn(0, 10)
        }
    }

    suspend fun saveAiConfig(
        provider: AiProviderType,
        baseUrl: String,
        modelName: String,
        apiKey: String,
        contextLimitTokens: Int? = null
    ) {
        val cleanKey = apiKey.trim()
        val encrypted = if (cleanKey.isNotEmpty()) KeystoreCrypto.encrypt(cleanKey) else ""
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.AI_PROVIDER] = provider.name
            prefs[Keys.AI_BASE_URL] = baseUrl.trim().trim('"', '\'', '`').trimEnd('/')
            prefs[Keys.AI_MODEL] = modelName.trim()
            prefs[Keys.AI_API_KEY_ENC] = encrypted
            if (contextLimitTokens != null) {
                prefs[Keys.AI_CONTEXT_LIMIT_TOKENS] = contextLimitTokens.coerceIn(1_024, 2_000_000)
            }
        }
    }

    suspend fun saveAiCapabilities(
        supportsFileUpload: Boolean,
        supportsImageInput: Boolean,
        supportsSystemPrompt: Boolean = true,
        supportsTemperature: Boolean = true,
        supportsJsonMode: Boolean = false,
        maxOutputTokens: Int? = null,
        detectedContextLimit: Int? = null,
        detail: String
    ) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[Keys.AI_SUPPORTS_FILE_UPLOAD] = supportsFileUpload
            prefs[Keys.AI_SUPPORTS_IMAGE_INPUT] = supportsImageInput
            prefs[Keys.AI_SUPPORTS_SYSTEM_PROMPT] = supportsSystemPrompt
            prefs[Keys.AI_SUPPORTS_TEMPERATURE] = supportsTemperature
            prefs[Keys.AI_SUPPORTS_JSON_MODE] = supportsJsonMode
            if (maxOutputTokens != null && maxOutputTokens >= 256) {
                prefs[Keys.AI_MAX_OUTPUT_TOKENS] = maxOutputTokens.coerceIn(256, 131_072)
            }
            if (detectedContextLimit != null && detectedContextLimit >= 1_024) {
                prefs[Keys.AI_CONTEXT_LIMIT_TOKENS] = detectedContextLimit.coerceIn(1_024, 2_000_000)
            }
            prefs[Keys.AI_CAPABILITIES_CHECKED] = true
            prefs[Keys.AI_CAPABILITIES_DETAIL] = detail.take(500)
        }
    }

    suspend fun clearAiConfig() {
        context.appSettingsDataStore.edit { prefs ->
            prefs.remove(Keys.AI_PROVIDER)
            prefs.remove(Keys.AI_BASE_URL)
            prefs.remove(Keys.AI_MODEL)
            prefs.remove(Keys.AI_API_KEY_ENC)
            prefs.remove(Keys.AI_MAX_OUTPUT_TOKENS)
            prefs.remove(Keys.AI_SUPPORTS_FILE_UPLOAD)
            prefs.remove(Keys.AI_SUPPORTS_IMAGE_INPUT)
            prefs.remove(Keys.AI_SUPPORTS_SYSTEM_PROMPT)
            prefs.remove(Keys.AI_SUPPORTS_TEMPERATURE)
            prefs.remove(Keys.AI_SUPPORTS_JSON_MODE)
            prefs.remove(Keys.AI_CAPABILITIES_CHECKED)
            prefs.remove(Keys.AI_CAPABILITIES_DETAIL)
        }
    }

    companion object {
        const val DEFAULT_CATEGORIZE_PROMPT = """You are an SMS topic classifier for both Persian and English messages.
Analyze the SMS content and decide whether it belongs to a meaningful topic category.
Prefer reusing one of the existing categories whenever it fits. If none fits and the message has a clear topic (e.g. Banking/بانکی, Verification/کد تایید, Shopping/خرید, Delivery/ارسال, Bills/قبض, Work/کاری, Personal/شخصی, Health/سلامت, Travel/سفر, Ads/تبلیغات), propose a short 1-3 word category name in the same language as the user's interface or message.
If the message is trivial or does not warrant categorization (e.g. just "ok" or "باشه"), return null for category.
Respond ONLY with valid JSON:
{"category": "short name or null", "reason": "one brief sentence"}"""

        fun defaultBaseUrlFor(provider: AiProviderType): String = when (provider) {
            AiProviderType.OPENAI_COMPATIBLE -> "https://api.openai.com/v1"
            AiProviderType.GEMINI_REST -> "https://generativelanguage.googleapis.com/v1beta"
            AiProviderType.CUSTOM -> ""
        }

        fun defaultModelFor(provider: AiProviderType): String = when (provider) {
            AiProviderType.OPENAI_COMPATIBLE -> "gpt-4o-mini"
            AiProviderType.GEMINI_REST -> "gemini-2.5-flash"
            AiProviderType.CUSTOM -> ""
        }

        fun defaultQuickReplies(isPersian: Boolean): List<String> = if (isPersian) {
            listOf(
                "در راهم، الان می‌رسم",
                "کمی دیگه تماس می‌گیرم",
                "دریافت شد، ممنون",
                "الان جلسه هستم، بعداً پیام می‌دم",
                "تایید شد"
            )
        } else {
            listOf(
                "On my way!",
                "I'll call you back soon.",
                "Got it, thanks!",
                "In a meeting, text you later.",
                "Confirmed."
            )
        }

        internal fun decodeQuickReplies(rawJson: String): List<String> {
            if (rawJson.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(rawJson)
                buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
