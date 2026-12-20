package com.example.data.ai.local

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

data class PersistentModelTarget(
    val contentUri: Uri,
    val filePath: String,
    val storageLabel: String,
    val persistsAfterUninstall: Boolean,
    val closeOnComplete: (Boolean) -> Unit = {}
)

/**
 * Stores downloaded local LLM models in user-persistent storage (MediaStore Downloads/AiSmsModels
 * on Android 10+ or a user-picked SAF folder) so models are NOT deleted when the app is uninstalled.
 * Uses zero broad storage permissions (Google Play compliant).
 */
class LocalModelStorageManager(private val context: Context) {

    fun defaultStorageLabel(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "Downloads/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}"
        } else {
            val ext = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            if (ext != null) "Downloads/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}" else "App Files"
        }
    }

    fun createPersistentTarget(
        fileName: String,
        customTreeUriString: String
    ): Pair<PersistentModelTarget, OutputStream> {
        val safeName = sanitizeFileName(fileName)
        if (customTreeUriString.isNotBlank()) {
            val treeUri = runCatching { Uri.parse(customTreeUriString) }.getOrNull()
            if (treeUri != null) {
                val created = runCatching { createInSafTree(treeUri, safeName) }.getOrNull()
                if (created != null) return created
            }
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            createInMediaStoreDownloads(safeName)
        } else {
            createInLegacyPublicDownloads(safeName)
        }
    }

    private fun createInSafTree(
        treeUri: Uri,
        fileName: String
    ): Pair<PersistentModelTarget, OutputStream>? {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val existingUri = findExistingInSafTree(treeUri, fileName)
        val docUri = existingUri ?: DocumentsContract.createDocument(
            context.contentResolver,
            parentDocUri,
            "application/octet-stream",
            fileName
        ) ?: return null

        val out = context.contentResolver.openOutputStream(docUri, "w") ?: return null
        val folderName = treeUri.lastPathSegment?.substringAfterLast(':').orEmpty().ifBlank { "Custom Folder" }
        return PersistentModelTarget(
            contentUri = docUri,
            filePath = "",
            storageLabel = "$folderName/$fileName",
            persistsAfterUninstall = true
        ) to out
    }

    private fun findExistingInSafTree(treeUri: Uri, fileName: String): Uri? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri)
        )
        return runCatching {
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIdx).equals(fileName, ignoreCase = true)) {
                        val childId = cursor.getString(idIdx)
                        return@use DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun createInMediaStoreDownloads(fileName: String): Pair<PersistentModelTarget, OutputStream> {
        val resolver = context.contentResolver
        val relPath = "${Environment.DIRECTORY_DOWNLOADS}/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}/"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Remove any stale duplicate with same display name in our subfolder
            findInMediaStoreDownloads(fileName)?.let { stale ->
                runCatching { resolver.delete(stale, null, null) }
            }
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                put(MediaStore.Downloads.RELATIVE_PATH, relPath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create model entry in Downloads/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}")
            val out = resolver.openOutputStream(uri, "w")
                ?: error("Unable to open output stream for $fileName")
            val guessedPath = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "${LocalModelCatalog.DOWNLOADS_SUBFOLDER}/$fileName"
            ).absolutePath
            return PersistentModelTarget(
                contentUri = uri,
                filePath = guessedPath,
                storageLabel = "Downloads/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}/$fileName",
                persistsAfterUninstall = true,
                closeOnComplete = { success ->
                    if (success) {
                        val doneValues = ContentValues().apply {
                            put(MediaStore.Downloads.IS_PENDING, 0)
                        }
                        runCatching { resolver.update(uri, doneValues, null, null) }
                    } else {
                        runCatching { resolver.delete(uri, null, null) }
                    }
                }
            ) to out
        }
        return createInLegacyPublicDownloads(fileName)
    }

    private fun findInMediaStoreDownloads(fileName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val relPath = "${Environment.DIRECTORY_DOWNLOADS}/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}/"
        return runCatching {
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME),
                "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} = ?",
                arrayOf(fileName, relPath),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID))
                    ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun createInLegacyPublicDownloads(fileName: String): Pair<PersistentModelTarget, OutputStream> {
        val dir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
            LocalModelCatalog.DOWNLOADS_SUBFOLDER
        ).apply { mkdirs() }
        val file = File(dir, fileName)
        return PersistentModelTarget(
            contentUri = Uri.fromFile(file),
            filePath = file.absolutePath,
            storageLabel = "Downloads/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}/$fileName",
            persistsAfterUninstall = false,
            closeOnComplete = { success -> if (!success) runCatching { file.delete() } }
        ) to file.outputStream()
    }

    suspend fun inspectImportedModel(uri: Uri): InstalledLocalModel? = withContext(Dispatchers.IO) {
        runCatching {
            var displayName = uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "custom_model.litertlm" }
            var sizeBytes = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }
            val matchedSpec = LocalModelCatalog.models.firstOrNull {
                it.fileName.equals(displayName, ignoreCase = true)
            }
            InstalledLocalModel(
                modelId = matchedSpec?.id ?: "imported_${displayName.hashCode().toUInt()}",
                displayName = matchedSpec?.displayName ?: displayName,
                fileName = displayName,
                contentUri = uri.toString(),
                filePath = "",
                storageLabel = displayName,
                sizeBytes = sizeBytes,
                contextTokens = matchedSpec?.contextTokens ?: 2048,
                persistsAfterUninstall = true,
                isImported = true
            )
        }.getOrNull()
    }

    /**
     * Resolves a POSIX path readable by LiteRT-LM native runtime.
     * Reuses the direct Downloads path if readable; otherwise copies once into private noBackup cache.
     */
    suspend fun resolveRunnableModelPath(model: InstalledLocalModel): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (model.filePath.isNotBlank()) {
                val direct = File(model.filePath)
                if (direct.exists() && direct.canRead() && direct.length() > 1024L) {
                    return@runCatching direct.absolutePath
                }
            }
            val uri = model.contentUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                ?: error("Model file path is missing. Please re-download or import the model file.")
            val cacheDir = File(context.noBackupFilesDir, "litertlm_cache").apply { mkdirs() }
            val cachedFile = File(cacheDir, sanitizeFileName(model.fileName))
            if (cachedFile.exists() && model.sizeBytes > 0L && cachedFile.length() == model.sizeBytes) {
                return@runCatching cachedFile.absolutePath
            }
            val tmpFile = File(cacheDir, "${sanitizeFileName(model.fileName)}.tmp")
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Cannot open saved model URI. Please re-import it.")
            input.use { src ->
                tmpFile.outputStream().use { dst ->
                    src.copyTo(dst, bufferSize = 64 * 1024)
                }
            }
            if (cachedFile.exists()) cachedFile.delete()
            if (!tmpFile.renameTo(cachedFile)) {
                tmpFile.copyTo(cachedFile, overwrite = true)
                tmpFile.delete()
            }
            cachedFile.absolutePath
        }
    }

    suspend fun deleteModelFiles(model: InstalledLocalModel): Boolean = withContext(Dispatchers.IO) {
        var deletedAny = false
        if (model.contentUri.isNotBlank()) {
            runCatching {
                val uri = Uri.parse(model.contentUri)
                if (uri.scheme == "content") {
                    deletedAny = context.contentResolver.delete(uri, null, null) > 0 || deletedAny
                } else if (uri.scheme == "file") {
                    val f = File(uri.path.orEmpty())
                    deletedAny = f.delete() || deletedAny
                }
            }
        }
        if (model.filePath.isNotBlank()) {
            runCatching { deletedAny = File(model.filePath).delete() || deletedAny }
        }
        runCatching {
            val cached = File(File(context.noBackupFilesDir, "litertlm_cache"), sanitizeFileName(model.fileName))
            if (cached.exists()) cached.delete()
        }
        deletedAny
    }

    suspend fun scanPersistentDownloadsForKnownModels(): List<InstalledLocalModel> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext emptyList()
        val found = mutableListOf<InstalledLocalModel>()
        val relPath = "${Environment.DIRECTORY_DOWNLOADS}/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}/"
        runCatching {
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(
                    MediaStore.Downloads._ID,
                    MediaStore.Downloads.DISPLAY_NAME,
                    MediaStore.Downloads.SIZE
                ),
                "${MediaStore.Downloads.RELATIVE_PATH} = ?",
                arrayOf(relPath),
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx).orEmpty()
                    if (!name.endsWith(".litertlm", ignoreCase = true) &&
                        !name.endsWith(".task", ignoreCase = true)
                    ) continue
                    val id = cursor.getLong(idIdx)
                    val size = cursor.getLong(sizeIdx)
                    val uri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
                    val spec = LocalModelCatalog.models.firstOrNull { it.fileName.equals(name, ignoreCase = true) }
                    val guessedPath = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "${LocalModelCatalog.DOWNLOADS_SUBFOLDER}/$name"
                    ).absolutePath
                    found.add(
                        InstalledLocalModel(
                            modelId = spec?.id ?: "imported_${name.hashCode().toUInt()}",
                            displayName = spec?.displayName ?: name,
                            fileName = name,
                            contentUri = uri.toString(),
                            filePath = guessedPath,
                            storageLabel = "Downloads/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}/$name",
                            sizeBytes = size,
                            contextTokens = spec?.contextTokens ?: 2048,
                            persistsAfterUninstall = true,
                            isImported = spec == null
                        )
                    )
                }
            }
        }
        found
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("""[^a-zA-Z0-9._-]"""), "_").ifBlank { "model.litertlm" }
}
