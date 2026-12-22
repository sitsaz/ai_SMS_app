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

    suspend fun scanPersistentDownloadsForKnownModels(
        customTreeUriString: String = ""
    ): List<InstalledLocalModel> = withContext(Dispatchers.IO) {
        val found = mutableListOf<InstalledLocalModel>()

        // 1. Scan user-selected / previously granted SAF folder (recursive up to depth 2)
        if (customTreeUriString.isNotBlank()) {
            val treeUri = runCatching { Uri.parse(customTreeUriString) }.getOrNull()
            if (treeUri != null) {
                scanSafTreeRecursive(treeUri, DocumentsContract.getTreeDocumentId(treeUri), 0, found)
            }
        }

        // 2. Scan MediaStore.Downloads with tolerant LIKE matching (handles trailing slash differences)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            scanMediaStoreDownloads(found)
            scanMediaStoreFilesFallback(found)
        }

        // 3. Direct filesystem check (works on Android 9/10 and ROMs allowing Downloads read access)
        scanDirectFilesystemDirs(found)

        // 4. Local app cache fallback (survives updates or restored data)
        scanPrivateCacheDir(found)

        mergeDiscoveredModels(emptyList(), found)
    }

    private fun scanSafTreeRecursive(
        treeUri: Uri,
        parentDocId: String,
        depth: Int,
        out: MutableList<InstalledLocalModel>
    ) {
        if (depth > 2) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val folderShort = treeUri.lastPathSegment?.substringAfterLast(':').orEmpty().ifBlank { "SAF" }
        runCatching {
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idIdx).orEmpty()
                    val name = cursor.getString(nameIdx).orEmpty()
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (depth < 2 && docId.isNotBlank()) {
                            scanSafTreeRecursive(treeUri, docId, depth + 1, out)
                        }
                        continue
                    }
                    if (!isSupportedModelFileName(name)) continue
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    if (size in 1L..1024L) continue
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    out.add(
                        buildDiscoveredModel(
                            fileName = name,
                            contentUri = docUri.toString(),
                            filePath = "",
                            storageLabel = "$folderShort/$name",
                            sizeBytes = size,
                            persistsAfterUninstall = true
                        )
                    )
                }
            }
        }
    }

    private fun scanMediaStoreDownloads(out: MutableList<InstalledLocalModel>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val subfolderPattern = "%${LocalModelCatalog.DOWNLOADS_SUBFOLDER}%"
        val projection = arrayOf(
            MediaStore.Downloads._ID,
            MediaStore.Downloads.DISPLAY_NAME,
            MediaStore.Downloads.SIZE,
            MediaStore.Downloads.RELATIVE_PATH
        )
        val queryPlans = listOf(
            "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?" to arrayOf(subfolderPattern),
            "${MediaStore.Downloads.DISPLAY_NAME} LIKE ? OR ${MediaStore.Downloads.DISPLAY_NAME} LIKE ?" to arrayOf("%.litertlm", "%.task")
        )
        for ((selection, args) in queryPlans) {
            runCatching {
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    args,
                    null
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(MediaStore.Downloads.SIZE)
                    val relIdx = cursor.getColumnIndex(MediaStore.Downloads.RELATIVE_PATH)
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(nameIdx).orEmpty()
                        if (!isSupportedModelFileName(name)) continue
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                        if (size in 1L..1024L) continue
                        val id = cursor.getLong(idIdx)
                        val rel = if (relIdx >= 0) cursor.getString(relIdx).orEmpty().trimEnd('/') else "Download/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}"
                        val uri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
                        val guessedPath = File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                            if (rel.contains(LocalModelCatalog.DOWNLOADS_SUBFOLDER, ignoreCase = true)) {
                                "${LocalModelCatalog.DOWNLOADS_SUBFOLDER}/$name"
                            } else {
                                name
                            }
                        ).absolutePath
                        out.add(
                            buildDiscoveredModel(
                                fileName = name,
                                contentUri = uri.toString(),
                                filePath = guessedPath,
                                storageLabel = "$rel/$name",
                                sizeBytes = size,
                                persistsAfterUninstall = true
                            )
                        )
                    }
                }
            }
        }
    }

    private fun scanMediaStoreFilesFallback(out: MutableList<InstalledLocalModel>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.RELATIVE_PATH
        )
        runCatching {
            val filesUri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
            context.contentResolver.query(
                filesUri,
                projection,
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
                arrayOf("%.litertlm", "%.task"),
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                val relIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx).orEmpty()
                    if (!isSupportedModelFileName(name)) continue
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    if (size in 1L..1024L) continue
                    val id = cursor.getLong(idIdx)
                    val rel = if (relIdx >= 0) cursor.getString(relIdx).orEmpty().trimEnd('/') else "Downloads"
                    val uri = ContentUris.withAppendedId(filesUri, id)
                    out.add(
                        buildDiscoveredModel(
                            fileName = name,
                            contentUri = uri.toString(),
                            filePath = "",
                            storageLabel = "$rel/$name",
                            sizeBytes = size,
                            persistsAfterUninstall = true
                        )
                    )
                }
            }
        }
    }

    private fun scanDirectFilesystemDirs(out: MutableList<InstalledLocalModel>) {
        val publicDownloads = runCatching {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        }.getOrNull()
        val candidateDirs = listOfNotNull(
            publicDownloads?.let { File(it, LocalModelCatalog.DOWNLOADS_SUBFOLDER) to "Downloads/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}" },
            publicDownloads?.let { it to "Downloads" },
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let {
                File(it, LocalModelCatalog.DOWNLOADS_SUBFOLDER) to "App Downloads/${LocalModelCatalog.DOWNLOADS_SUBFOLDER}"
            }
        )
        for ((dir, labelPrefix) in candidateDirs) {
            runCatching {
                val files = dir.listFiles() ?: return@runCatching
                for (file in files) {
                    if (!file.isFile || !file.canRead()) continue
                    if (!isSupportedModelFileName(file.name)) continue
                    if (file.length() <= 1024L) continue
                    out.add(
                        buildDiscoveredModel(
                            fileName = file.name,
                            contentUri = Uri.fromFile(file).toString(),
                            filePath = file.absolutePath,
                            storageLabel = "$labelPrefix/${file.name}",
                            sizeBytes = file.length(),
                            persistsAfterUninstall = labelPrefix.startsWith("Downloads")
                        )
                    )
                }
            }
        }
    }

    private fun scanPrivateCacheDir(out: MutableList<InstalledLocalModel>) {
        runCatching {
            val cacheDir = File(context.noBackupFilesDir, "litertlm_cache")
            val files = cacheDir.listFiles() ?: return@runCatching
            for (file in files) {
                if (!file.isFile || !isSupportedModelFileName(file.name)) continue
                if (file.length() <= 1024L) continue
                out.add(
                    buildDiscoveredModel(
                        fileName = file.name,
                        contentUri = Uri.fromFile(file).toString(),
                        filePath = file.absolutePath,
                        storageLabel = "Cache/${file.name}",
                        sizeBytes = file.length(),
                        persistsAfterUninstall = false
                    )
                )
            }
        }
    }

    private fun buildDiscoveredModel(
        fileName: String,
        contentUri: String,
        filePath: String,
        storageLabel: String,
        sizeBytes: Long,
        persistsAfterUninstall: Boolean
    ): InstalledLocalModel {
        val spec = LocalModelCatalog.models.firstOrNull { it.fileName.equals(fileName, ignoreCase = true) }
        return InstalledLocalModel(
            modelId = spec?.id ?: "imported_${fileName.lowercase().hashCode().toUInt()}",
            displayName = spec?.displayName ?: fileName,
            fileName = fileName,
            contentUri = contentUri,
            filePath = filePath,
            storageLabel = storageLabel,
            sizeBytes = sizeBytes,
            contextTokens = spec?.contextTokens ?: 2048,
            persistsAfterUninstall = persistsAfterUninstall,
            isImported = spec == null
        )
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("""[^a-zA-Z0-9._-]"""), "_").ifBlank { "model.litertlm" }

    companion object {
        fun isSupportedModelFileName(name: String): Boolean =
            name.endsWith(".litertlm", ignoreCase = true) || name.endsWith(".task", ignoreCase = true)

        fun defaultDownloadsFolderInitialUri(): Uri =
            Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload%2F${LocalModelCatalog.DOWNLOADS_SUBFOLDER}")

        fun mergeDiscoveredModels(
            existing: List<InstalledLocalModel>,
            discovered: List<InstalledLocalModel>
        ): List<InstalledLocalModel> {
            val byKey = LinkedHashMap<String, InstalledLocalModel>()
            for (item in existing) {
                byKey[item.fileName.lowercase()] = item
            }
            for (candidate in discovered) {
                val key = candidate.fileName.lowercase()
                val prev = byKey[key]
                if (prev == null) {
                    byKey[key] = candidate
                } else {
                    val prevScore = scoreModelEntry(prev)
                    val candScore = scoreModelEntry(candidate)
                    byKey[key] = if (candScore >= prevScore) {
                        candidate.copy(
                            filePath = candidate.filePath.ifBlank { prev.filePath },
                            sizeBytes = maxOf(candidate.sizeBytes, prev.sizeBytes),
                            persistsAfterUninstall = candidate.persistsAfterUninstall || prev.persistsAfterUninstall
                        )
                    } else {
                        prev.copy(
                            filePath = prev.filePath.ifBlank { candidate.filePath },
                            sizeBytes = maxOf(prev.sizeBytes, candidate.sizeBytes),
                            persistsAfterUninstall = prev.persistsAfterUninstall || candidate.persistsAfterUninstall
                        )
                    }
                }
            }
            return byKey.values.toList()
        }

        private fun scoreModelEntry(m: InstalledLocalModel): Int {
            var s = 0
            if (m.persistsAfterUninstall) s += 10
            if (m.contentUri.startsWith("content://")) s += 6
            if (m.filePath.isNotBlank()) s += 4
            if (m.sizeBytes > 1024L) s += 2
            return s
        }
    }
}
