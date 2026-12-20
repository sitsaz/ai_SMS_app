package com.example.data.ai.local

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class LocalModelDownloader(
    private val storageManager: LocalModelStorageManager,
    private val onDownloadCompleted: suspend (InstalledLocalModel) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _downloadState = MutableStateFlow<LocalModelDownloadState>(LocalModelDownloadState.Idle)
    val downloadState: StateFlow<LocalModelDownloadState> = _downloadState.asStateFlow()

    fun startDownload(spec: LocalModelSpec, customTreeUri: String) {
        if (activeJob?.isActive == true) return
        _downloadState.value = LocalModelDownloadState.Downloading(
            modelId = spec.id,
            bytesRead = 0L,
            totalBytes = spec.approxSizeMb.toLong() * 1024L * 1024L
        )
        activeJob = scope.launch {
            var target: PersistentModelTarget? = null
            var succeeded = false
            try {
                val request = Request.Builder()
                    .url(spec.downloadUrl)
                    .header("User-Agent", "AI-SMS-Manager-Android/1.0")
                    .build()

                val response = client.newCall(request).execute()
                if (!response.isSuccessful) {
                    val code = response.code
                    response.close()
                    error("HTTP $code downloading ${spec.displayName}. You can also download manually from HuggingFace and import it via SAF.")
                }

                val body = response.body ?: error("Empty response body")
                val contentLength = body.contentLength().takeIf { it > 0L }
                    ?: (spec.approxSizeMb.toLong() * 1024L * 1024L)

                val (createdTarget, outStream) = storageManager.createPersistentTarget(
                    fileName = spec.fileName,
                    customTreeUriString = customTreeUri
                )
                target = createdTarget

                var downloaded = 0L
                var lastEmitMs = 0L
                val buffer = ByteArray(64 * 1024)

                body.byteStream().use { input ->
                    outStream.use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 180L) {
                                lastEmitMs = now
                                _downloadState.value = LocalModelDownloadState.Downloading(
                                    modelId = spec.id,
                                    bytesRead = downloaded,
                                    totalBytes = maxOf(contentLength, downloaded)
                                )
                            }
                        }
                        output.flush()
                    }
                }

                succeeded = true
                target.closeOnComplete(true)

                val installed = InstalledLocalModel(
                    modelId = spec.id,
                    displayName = spec.displayName,
                    fileName = spec.fileName,
                    contentUri = target.contentUri.toString(),
                    filePath = target.filePath,
                    storageLabel = target.storageLabel,
                    sizeBytes = downloaded,
                    contextTokens = spec.contextTokens,
                    persistsAfterUninstall = target.persistsAfterUninstall,
                    isImported = false
                )
                onDownloadCompleted(installed)
                _downloadState.value = LocalModelDownloadState.Completed(installed)
            } catch (cancel: CancellationException) {
                target?.closeOnComplete(false)
                _downloadState.value = LocalModelDownloadState.Idle
                throw cancel
            } catch (err: Throwable) {
                if (!succeeded) target?.closeOnComplete(false)
                _downloadState.value = LocalModelDownloadState.Error(
                    modelId = spec.id,
                    message = err.localizedMessage ?: err.message ?: "Download failed"
                )
            }
        }
    }

    fun cancelDownload() {
        activeJob?.cancel()
        activeJob = null
        _downloadState.value = LocalModelDownloadState.Idle
    }

    fun resetStatus() {
        if (activeJob?.isActive != true) {
            _downloadState.value = LocalModelDownloadState.Idle
        }
    }
}
