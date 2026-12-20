package com.example.data.drive

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalBackupFileInfo(
    val fileName: String,
    val absolutePath: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long
)

/**
 * Manages unencrypted local JSON backups of SMS and notification archives
 * inside the app's private documents directory.
 */
class LocalJsonBackupManager(
    private val context: Context,
    private val backupManager: BackupManager
) {

    fun getBackupsDirectory(): File {
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: File(context.filesDir, "documents")
        return File(baseDir, "json_backups").apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun listBackups(): List<LocalBackupFileInfo> = withContext(Dispatchers.IO) {
        val dir = getBackupsDirectory()
        dir.listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
            .map { file ->
                LocalBackupFileInfo(
                    fileName = file.name,
                    absolutePath = file.absolutePath,
                    sizeBytes = file.length(),
                    lastModifiedMs = file.lastModified()
                )
            }
    }

    suspend fun createUnencryptedBackup(
        includeSms: Boolean? = null,
        includeNotifications: Boolean? = null
    ): Result<LocalBackupFileInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val json = backupManager.exportLocalBackupJson(
                includeSms = includeSms,
                includeNotifications = includeNotifications
            )
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(getBackupsDirectory(), "sms_notif_backup_$stamp.json")
            file.writeText(json, Charsets.UTF_8)
            LocalBackupFileInfo(
                fileName = file.name,
                absolutePath = file.absolutePath,
                sizeBytes = file.length(),
                lastModifiedMs = file.lastModified()
            )
        }
    }

    suspend fun restoreFromBackup(
        fileName: String,
        restoreSms: Boolean? = null,
        restoreNotifications: Boolean? = null
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = File(fileName).name
            val file = File(getBackupsDirectory(), safeName)
            require(file.exists() && file.isFile) { "Backup file not found: $safeName" }
            val rawJson = file.readText(Charsets.UTF_8)
            backupManager.importLocalBackupJson(
                rawJson = rawJson,
                restoreSms = restoreSms,
                restoreNotifications = restoreNotifications
            ).getOrThrow()
        }
    }

    suspend fun deleteBackup(fileName: String): Boolean = withContext(Dispatchers.IO) {
        val safeName = File(fileName).name
        val file = File(getBackupsDirectory(), safeName)
        file.exists() && file.delete()
    }
}
