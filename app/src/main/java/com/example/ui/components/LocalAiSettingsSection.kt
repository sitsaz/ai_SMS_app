package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.DateUtils
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.data.ai.local.InstalledLocalModel
import com.example.data.ai.local.LocalAiMode
import com.example.data.ai.local.LocalEngineRuntimeState
import com.example.data.ai.local.LocalModelCatalog
import com.example.data.ai.local.LocalModelDownloadState
import com.example.data.ai.local.LocalModelSpec
import com.example.data.ai.local.PersianQualityLevel
import com.example.data.preferences.AppSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalAiSettingsSection(
    settings: AppSettings,
    downloadState: LocalModelDownloadState,
    statusMessage: String?,
    statusIsError: Boolean,
    isTestingLocalModel: Boolean,
    localEngineState: LocalEngineRuntimeState = LocalEngineRuntimeState(),
    onModeChange: (LocalAiMode) -> Unit,
    onIdleOffloadMinutesChange: (Int) -> Unit = {},
    onOffloadNow: () -> Unit = {},
    onSelectModel: (String) -> Unit,
    onDownloadModel: (LocalModelSpec) -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteModel: (InstalledLocalModel) -> Unit,
    onPickFolder: () -> Unit,
    onGrantDefaultFolder: () -> Unit = onPickFolder,
    onImportModelFile: () -> Unit,
    onScanSavedModels: () -> Unit,
    onTestLocalModel: () -> Unit,
    onStopLocalModelTest: () -> Unit = {},
    onDismissStatus: () -> Unit
) {
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    val installedById = settings.installedLocalModels.associateBy { it.modelId }
    val customImportedModels = settings.installedLocalModels.filter { LocalModelCatalog.findById(it.modelId) == null }
    val activeModelId = settings.activeLocalModel?.modelId.orEmpty()
    val isAnyDownloading = downloadState is LocalModelDownloadState.Downloading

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
                    imageVector = Icons.Default.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.sectionLocalAi,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.localAiSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))
            Text(strings.localAiModeLabel, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = settings.localAiMode == LocalAiMode.CLOUD_WITH_LOCAL_FALLBACK,
                    onClick = { onModeChange(LocalAiMode.CLOUD_WITH_LOCAL_FALLBACK) },
                    label = { Text(strings.localAiModeFallback) },
                    modifier = Modifier.testTag("local_ai_mode_fallback_chip")
                )
                FilterChip(
                    selected = settings.localAiMode == LocalAiMode.LOCAL_ONLY,
                    onClick = { onModeChange(LocalAiMode.LOCAL_ONLY) },
                    label = { Text(strings.localAiModeLocalOnly) },
                    modifier = Modifier.testTag("local_ai_mode_local_chip")
                )
                FilterChip(
                    selected = settings.localAiMode == LocalAiMode.CLOUD_ONLY,
                    onClick = { onModeChange(LocalAiMode.CLOUD_ONLY) },
                    label = { Text(strings.localAiModeCloudOnly) },
                    modifier = Modifier.testTag("local_ai_mode_cloud_chip")
                )
            }

            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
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
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.localAiStorageKeepNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (settings.customModelFolderUri.isNotBlank()) {
                            val folderShort = settings.customModelFolderUri.substringAfterLast("%3A").substringAfterLast('/')
                            Text(
                                text = "SAF: $folderShort",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                settings.installedLocalModels.isEmpty() &&
                settings.customModelFolderUri.isBlank()
            ) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.localAiReinstallScanHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Button(
                            onClick = onGrantDefaultFolder,
                            modifier = Modifier.testTag("grant_default_model_folder_button")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.localAiGrantDefaultFolderButton)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onGrantDefaultFolder,
                    modifier = Modifier.testTag("pick_model_folder_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.pickModelFolderButton)
                }
                OutlinedButton(
                    onClick = onImportModelFile,
                    modifier = Modifier.testTag("import_model_file_button")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.importModelFileButton)
                }
                OutlinedButton(
                    onClick = onScanSavedModels,
                    modifier = Modifier.testTag("scan_saved_models_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.scanDownloadsModelsButton)
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.localAiOffloadLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = strings.localAiOffloadDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val offloadOptions = listOf(0, 1, 2, 5, 10, 15, 30)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        offloadOptions.forEach { mins ->
                            val label = if (mins == 0) {
                                strings.localAiOffloadNever
                            } else {
                                if (isPersian) "${DateUtils.formatNumber(mins, true)} دقیقه" else "${mins}m"
                            }
                            FilterChip(
                                selected = settings.localAiIdleOffloadMinutes == mins,
                                onClick = { onIdleOffloadMinutesChange(mins) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("local_ai_offload_chip_$mins")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val stateText = when {
                            localEngineState.isLoading -> strings.localAiStateLoading
                            localEngineState.isLoaded -> buildString {
                                append(strings.localAiStateLoaded)
                                localEngineState.loadedModelName?.takeIf { it.isNotBlank() }?.let {
                                    append(" • ").append(it)
                                }
                            }
                            else -> strings.localAiStateOffloaded
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (localEngineState.isLoaded) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = stateText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (localEngineState.isLoaded) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (localEngineState.isLoaded) {
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                onClick = onOffloadNow,
                                modifier = Modifier.testTag("offload_local_model_now_button")
                            ) {
                                Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.localAiOffloadNowButton)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LocalModelCatalog.models.forEach { spec ->
                    val installed = installedById[spec.id]
                    val isActive = installed != null && activeModelId == spec.id
                    val activeDownload = (downloadState as? LocalModelDownloadState.Downloading)
                        ?.takeIf { it.modelId == spec.id }
                    val errorForThis = (downloadState as? LocalModelDownloadState.Error)
                        ?.takeIf { it.modelId == spec.id }

                    LocalModelCatalogCard(
                        spec = spec,
                        installed = installed,
                        isActive = isActive,
                        isPersian = isPersian,
                        activeDownload = activeDownload,
                        downloadError = errorForThis?.message,
                        disableOtherDownloads = isAnyDownloading && activeDownload == null,
                        onDownload = { onDownloadModel(spec) },
                        onCancelDownload = onCancelDownload,
                        onSelect = { onSelectModel(spec.id) },
                        onDelete = { if (installed != null) onDeleteModel(installed) }
                    )
                }

                customImportedModels.forEach { model ->
                    val isActive = activeModelId == model.modelId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_local_model_${model.modelId}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = model.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val mb = if (model.sizeBytes > 0L) {
                                        String.format(Locale.US, "%.0f MB", model.sizeBytes / (1024.0 * 1024.0))
                                    } else {
                                        "Custom"
                                    }
                                    Text(
                                        text = "$mb • ${model.storageLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = strings.activeModelBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isActive) {
                                    TextButton(onClick = { onSelectModel(model.modelId) }) {
                                        Text(strings.useModelButton)
                                    }
                                }
                                IconButton(onClick = { onDeleteModel(model) }) {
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

            if (settings.activeLocalModel != null) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onTestLocalModel,
                        enabled = !isTestingLocalModel && !isAnyDownloading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_local_model_button")
                    ) {
                        if (isTestingLocalModel) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Default.OfflineBolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(strings.testLocalModelButton)
                    }
                    if (isTestingLocalModel) {
                        Button(
                            onClick = onStopLocalModelTest,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.testTag("stop_local_model_test_button")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = strings.stopGeneration, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.stopGeneration)
                        }
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (statusIsError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (statusIsError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (statusIsError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        SelectionContainer(modifier = Modifier.weight(1f)) {
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (statusIsError) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        }
                        IconButton(onClick = onDismissStatus) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.cancel,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocalModelCatalogCard(
    spec: LocalModelSpec,
    installed: InstalledLocalModel?,
    isActive: Boolean,
    isPersian: Boolean,
    activeDownload: LocalModelDownloadState.Downloading?,
    downloadError: String?,
    disableOtherDownloads: Boolean,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val qualityLabel = when (spec.persianQuality) {
        PersianQualityLevel.BASIC -> if (isPersian) "فارسی پایه" else "${strings.persianBadgeLabel}: Basic"
        PersianQualityLevel.GOOD -> if (isPersian) "فارسی خوب" else "${strings.persianBadgeLabel}: Good"
        PersianQualityLevel.HIGH -> if (isPersian) "فارسی عالی" else "${strings.persianBadgeLabel}: High"
    }
    val sizeText = "${DateUtils.formatNumber(spec.approxSizeMb, isPersian)} MB"
    val ramText = if (isPersian) {
        "حداقل رم ${DateUtils.formatNumber(spec.minRamGb, true)} GB"
    } else {
        "${spec.minRamGb}GB+ RAM"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("local_model_card_${spec.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = spec.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isPersian) spec.descriptionFa else spec.descriptionEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isActive) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = strings.activeModelBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SmallMetaPill(sizeText)
                SmallMetaPill(ramText)
                SmallMetaPill(qualityLabel)
                if (installed != null && installed.persistsAfterUninstall) {
                    SmallMetaPill(strings.keptAfterUninstallBadge)
                }
            }

            if (installed != null && installed.storageLabel.isNotBlank()) {
                Text(
                    text = installed.storageLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (activeDownload != null) {
                val readMb = activeDownload.bytesRead / (1024f * 1024f)
                val totalMb = maxOf(activeDownload.totalBytes / (1024f * 1024f), 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { activeDownload.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.1f / %.0f MB (%d%%)",
                                readMb,
                                totalMb,
                                activeDownload.percent
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                        TextButton(
                            onClick = onCancelDownload,
                            modifier = Modifier.testTag("cancel_download_${spec.id}")
                        ) {
                            Text(strings.cancelDownloadButton)
                        }
                    }
                }
            } else {
                if (!downloadError.isNullOrBlank()) {
                    Text(
                        text = downloadError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (installed == null) {
                        OutlinedButton(
                            onClick = onDownload,
                            enabled = !disableOtherDownloads,
                            modifier = Modifier.testTag("download_model_${spec.id}")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.downloadModelButton)
                        }
                    } else {
                        if (!isActive) {
                            Button(
                                onClick = onSelect,
                                modifier = Modifier.testTag("select_model_${spec.id}")
                            ) {
                                Text(strings.useModelButton)
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_model_${spec.id}")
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
}

@Composable
private fun SmallMetaPill(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
