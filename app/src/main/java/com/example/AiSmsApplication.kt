package com.example

import android.app.Application
import com.example.core.telemetry.DeviceTelemetryMonitor
import com.example.core.webhost.LocalWebHostServer
import com.example.data.ai.AiSearchClient
import com.example.data.ai.DynamicAiRetrofitProvider
import com.example.data.ai.SmsCategorizationManager
import com.example.data.ai.XmlArchiveBuilder
import com.example.data.ai.local.LiteRtLmRunner
import com.example.data.ai.local.LocalModelDownloader
import com.example.data.ai.local.LocalModelStorageManager
import com.example.data.archive.ChatArchiveRepository
import com.example.data.drive.BackupManager
import com.example.data.drive.GoogleDriveBackupManager
import com.example.data.drive.LocalJsonBackupManager
import com.example.data.local.SmsArchiveDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.search.ArchiveSearchRepository
import com.example.data.sms.ContactsRepository
import com.example.data.sms.SmsRepository
import com.example.notifications.NotificationRepository
import com.example.sms.ReplyWatchManager
import com.example.sms.ScheduledSmsManager
import com.example.sms.SmsProviderObserver
import com.example.sms.SmsSenderManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: SmsArchiveDatabase by lazy { SmsArchiveDatabase.getInstance(application) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(application) }
    val contactsRepository: ContactsRepository by lazy { ContactsRepository(application) }
    val smsSenderManager: SmsSenderManager by lazy { SmsSenderManager(application) }
    val replyWatchManager: ReplyWatchManager by lazy {
        ReplyWatchManager(
            context = application,
            smsDao = database.smsDao(),
            settingsRepository = settingsRepository
        )
    }
    val smsRepository: SmsRepository by lazy {
        SmsRepository(
            context = application,
            smsDao = database.smsDao(),
            smsThreadDao = database.smsThreadDao(),
            contactsRepository = contactsRepository,
            senderManager = smsSenderManager,
            settingsRepository = settingsRepository,
            replyWatchManager = replyWatchManager,
            categorizationManagerProvider = { smsCategorizationManager },
            smsRetryManagerProvider = { smsRetryManager }
        )
    }
    val smsProviderObserver: SmsProviderObserver by lazy {
        SmsProviderObserver(application, smsRepository)
    }
    val notificationRepository: NotificationRepository by lazy {
        NotificationRepository(database.notificationDao())
    }
    val searchRepository: ArchiveSearchRepository by lazy {
        ArchiveSearchRepository(database.smsDao(), database.notificationDao(), database.searchHistoryDao())
    }
    val chatArchiveRepository: ChatArchiveRepository by lazy {
        ChatArchiveRepository(
            smsDao = database.smsDao(),
            smsThreadDao = database.smsThreadDao(),
            aiTopicDao = database.aiTopicDao()
        )
    }
    val xmlArchiveBuilder: XmlArchiveBuilder by lazy {
        XmlArchiveBuilder(database.smsDao(), database.notificationDao())
    }
    val dynamicAiRetrofitProvider: DynamicAiRetrofitProvider by lazy {
        DynamicAiRetrofitProvider()
    }
    val localModelStorageManager: LocalModelStorageManager by lazy {
        LocalModelStorageManager(application)
    }
    val localLlmRunner: LiteRtLmRunner by lazy {
        LiteRtLmRunner(application, localModelStorageManager)
    }
    val localModelDownloader: LocalModelDownloader by lazy {
        LocalModelDownloader(localModelStorageManager) { installed ->
            val current = settingsRepository.getCurrentSettings()
            val updatedList = current.installedLocalModels
                .filterNot { it.modelId == installed.modelId } + installed
            settingsRepository.saveInstalledLocalModels(updatedList)
            if (current.selectedLocalModelId.isBlank()) {
                settingsRepository.setSelectedLocalModelId(installed.modelId)
            }
        }
    }
    val scheduledSmsManager: ScheduledSmsManager by lazy {
        ScheduledSmsManager(
            context = application,
            smsRepository = smsRepository,
            settingsRepository = settingsRepository
        )
    }
    val aiSearchClient: AiSearchClient by lazy {
        AiSearchClient(dynamicAiRetrofitProvider, localLlmRunner)
    }
    val smsCategorizationManager: SmsCategorizationManager by lazy {
        SmsCategorizationManager(
            smsCategoryDao = database.smsCategoryDao(),
            settingsRepository = settingsRepository,
            aiSearchClient = aiSearchClient
        )
    }
    val smsRetryManager: com.example.sms.SmsRetryManager by lazy {
        com.example.sms.SmsRetryManager(
            context = application,
            smsDao = database.smsDao(),
            bulkReportDao = database.bulkReportDao(),
            settingsRepository = settingsRepository,
            smsRepositoryProvider = { smsRepository }
        )
    }
    val bulkSmsManager: com.example.sms.BulkSmsManager by lazy {
        com.example.sms.BulkSmsManager(
            smsRepository = smsRepository,
            bulkReportDao = database.bulkReportDao(),
            smsRetryManagerProvider = { smsRetryManager }
        )
    }
    val deviceTelemetryMonitor: DeviceTelemetryMonitor by lazy {
        DeviceTelemetryMonitor(application)
    }
    val localWebHostServer: LocalWebHostServer by lazy {
        LocalWebHostServer(application, this)
    }
    val googleDriveBackupManager: GoogleDriveBackupManager by lazy {
        GoogleDriveBackupManager(database.smsDao(), database.notificationDao())
    }
    val backupManager: BackupManager by lazy {
        BackupManager(
            context = application,
            googleDriveBackupManager = googleDriveBackupManager,
            settingsRepository = settingsRepository
        )
    }
    val localJsonBackupManager: LocalJsonBackupManager by lazy {
        LocalJsonBackupManager(
            context = application,
            backupManager = backupManager
        )
    }
    suspend fun autoScanSavedLocalModels(): Int {
        val current = settingsRepository.getCurrentSettings()
        val discovered = localModelStorageManager.scanPersistentDownloadsForKnownModels(
            customTreeUriString = current.customModelFolderUri
        )
        if (discovered.isEmpty()) return 0
        val merged = LocalModelStorageManager.mergeDiscoveredModels(
            existing = current.installedLocalModels,
            discovered = discovered
        )
        if (merged != current.installedLocalModels) {
            settingsRepository.saveInstalledLocalModels(merged)
        }
        if (current.selectedLocalModelId.isBlank() && merged.isNotEmpty()) {
            settingsRepository.setSelectedLocalModelId(merged.first().modelId)
        }
        return discovered.size
    }
}

class AiSmsApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.smsProviderObserver.registerIfPermitted()
        appScope.launch {
            runCatching {
                val settings = container.settingsRepository.getCurrentSettings()
                container.localLlmRunner.setIdleOffloadMinutes(settings.localAiIdleOffloadMinutes)
            }
            runCatching { container.autoScanSavedLocalModels() }
            runCatching { container.backupManager.ensureScheduleMatchesSettings() }
            runCatching { container.replyWatchManager.checkPendingWatchesAndRealert() }
            runCatching { container.scheduledSmsManager.dispatchDueOrReschedule() }
            runCatching { container.smsRetryManager.processDueRetries() }
        }
    }
}
