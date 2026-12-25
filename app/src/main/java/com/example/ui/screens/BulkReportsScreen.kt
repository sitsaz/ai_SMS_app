package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.localization.BiDiUtils
import com.example.core.localization.DateFormatter
import com.example.core.localization.DateUtils
import com.example.core.localization.LocalCalendarMode
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.data.local.BulkAttemptLogCodec
import com.example.data.local.BulkCampaignItemEntity
import com.example.data.local.BulkCampaignSummary
import com.example.data.local.BulkItemStatus
import com.example.ui.components.ScrollToBottomButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BulkReportsScreen(
    campaigns: List<BulkCampaignSummary>,
    observeItems: (Long) -> Flow<List<BulkCampaignItemEntity>>,
    onRetryFailedNow: suspend (Long) -> Int,
    onDeleteCampaign: suspend (Long) -> Unit,
    onExportReport: suspend (campaignId: Long, asCsv: Boolean) -> String,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    val calendarMode = LocalCalendarMode.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCampaignId by remember { mutableStateOf<Long?>(null) }
    var statusFilter by remember { mutableStateOf("ALL") }
    var expandedItemId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteCampaign by remember { mutableStateOf<BulkCampaignSummary?>(null) }
    var isRetrying by remember { mutableStateOf(false) }
    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    val selectedSummary = remember(campaigns, selectedCampaignId) {
        campaigns.firstOrNull { it.id == selectedCampaignId }
    }

    val listState = rememberLazyListState()
    val detailListState = rememberLazyListState()

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && content != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }.onSuccess {
                    Toast.makeText(context, strings.exportCompletedToast, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Export failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && content != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }.onSuccess {
                    Toast.makeText(context, strings.exportCompletedToast, Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Export failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    BackHandler {
        if (selectedCampaignId != null) {
            selectedCampaignId = null
            statusFilter = "ALL"
            expandedItemId = null
        } else {
            onBack()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = selectedSummary?.title?.ifBlank { strings.bulkReportsTitle }
                            ?: strings.bulkReportsTitle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (selectedCampaignId != null) {
                                selectedCampaignId = null
                                statusFilter = "ALL"
                                expandedItemId = null
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("bulk_reports_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    if (selectedSummary != null) {
                        IconButton(
                            onClick = { pendingDeleteCampaign = selectedSummary },
                            modifier = Modifier.testTag("bulk_reports_delete_button")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = strings.bulkReportsDelete,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            if (selectedSummary == null) {
                if (campaigns.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Assessment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = strings.bulkReportsEmpty,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(campaigns, key = { it.id }) { camp ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCampaignId = camp.id
                                        statusFilter = "ALL"
                                        expandedItemId = null
                                    }
                                    .testTag("bulk_report_card_${camp.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = camp.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        StatusBadgeChip(status = camp.status)
                                    }
                                    Text(
                                        text = buildString {
                                            append(if (camp.sourceType == "FILE") strings.bulkSmsModeFile else strings.bulkSmsModeText)
                                            append(" • ")
                                            append(DateFormatter.formatDualTimestamp(camp.startedAtMs, calendarMode, isPersian))
                                            if (camp.retryEnabled) {
                                                append(" • ↻ ${DateUtils.formatNumber(camp.maxRetries, isPersian)}x / ${DateUtils.formatNumber(camp.retryIntervalSeconds, isPersian)}s")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CountPill(
                                            label = strings.bulkReportsFilterAll,
                                            count = camp.totalCount,
                                            isPersian = isPersian,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                        CountPill(
                                            label = strings.bulkReportsFilterDelivered,
                                            count = camp.deliveredCount,
                                            isPersian = isPersian,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        CountPill(
                                            label = strings.bulkReportsFilterSent,
                                            count = camp.sentCount,
                                            isPersian = isPersian,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        if (camp.retryingCount > 0) {
                                            CountPill(
                                                label = strings.bulkReportsFilterRetrying,
                                                count = camp.retryingCount,
                                                isPersian = isPersian,
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                        if (camp.failedCount > 0) {
                                            CountPill(
                                                label = strings.bulkReportsFilterFailed,
                                                count = camp.failedCount,
                                                isPersian = isPersian,
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        if (camp.retriedItemCount > 0) {
                                            CountPill(
                                                label = strings.bulkReportsRetriedCount,
                                                count = camp.retriedItemCount,
                                                isPersian = isPersian,
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    ScrollToBottomButton(
                        listState = listState,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                        testTag = "bulk_reports_scroll_nav"
                    )
                }
            } else {
                val itemsList by remember(selectedSummary.id) {
                    observeItems(selectedSummary.id)
                }.collectAsStateWithLifecycle(initialValue = emptyList())

                val filteredItems = remember(itemsList, statusFilter) {
                    if (statusFilter == "ALL") itemsList
                    else itemsList.filter { it.status == statusFilter }
                }

                val hasFailedOrRetrying = selectedSummary.failedCount > 0 || selectedSummary.retryingCount > 0

                LazyColumn(
                    state = detailListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Summary + actions card
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CountPill(strings.bulkReportsFilterAll, selectedSummary.totalCount, isPersian, MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface)
                                    CountPill(strings.bulkReportsFilterDelivered, selectedSummary.deliveredCount, isPersian, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                    CountPill(strings.bulkReportsFilterSent, selectedSummary.sentCount, isPersian, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                    CountPill(strings.bulkReportsFilterRetrying, selectedSummary.retryingCount, isPersian, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                                    CountPill(strings.bulkReportsFilterFailed, selectedSummary.failedCount, isPersian, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                                    CountPill(strings.bulkReportsRetriedCount, selectedSummary.retriedItemCount, isPersian, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.primary)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (hasFailedOrRetrying) {
                                        FilledTonalButton(
                                            enabled = !isRetrying,
                                            onClick = {
                                                scope.launch {
                                                    isRetrying = true
                                                    val okCount = onRetryFailedNow(selectedSummary.id)
                                                    isRetrying = false
                                                    Toast.makeText(
                                                        context,
                                                        if (isPersian) "تلاش مجدد انجام شد ($okCount موفق)" else "Retried failed items ($okCount sent)",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            },
                                            modifier = Modifier.testTag("bulk_report_retry_failed_button")
                                        ) {
                                            if (isRetrying) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.bulkReportsRetryFailedNow)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val csv = onExportReport(selectedSummary.id, true)
                                                pendingExportContent = csv
                                                exportCsvLauncher.launch("bulk_report_${selectedSummary.id}.csv")
                                            }
                                        },
                                        modifier = Modifier.testTag("bulk_report_export_csv_button")
                                    ) {
                                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.bulkReportsExportCsv)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val txt = onExportReport(selectedSummary.id, false)
                                                pendingExportContent = txt
                                                exportTxtLauncher.launch("bulk_report_${selectedSummary.id}.txt")
                                            }
                                        },
                                        modifier = Modifier.testTag("bulk_report_export_txt_button")
                                    ) {
                                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.bulkReportsExportText)
                                    }
                                }
                            }
                        }
                    }

                    // Filter chips
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ALL" to strings.bulkReportsFilterAll,
                                BulkItemStatus.DELIVERED.name to strings.bulkReportsFilterDelivered,
                                BulkItemStatus.SENT.name to strings.bulkReportsFilterSent,
                                BulkItemStatus.RETRYING.name to strings.bulkReportsFilterRetrying,
                                BulkItemStatus.FAILED.name to strings.bulkReportsFilterFailed
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = statusFilter == key,
                                    onClick = { statusFilter = key },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("bulk_report_filter_$key")
                                )
                            }
                        }
                    }

                    // Recipient cards
                    items(filteredItems, key = { it.id }) { item ->
                        val isExpanded = expandedItemId == item.id
                        val logs = remember(item.attemptsLogJson) {
                            BulkAttemptLogCodec.decode(item.attemptsLogJson)
                        }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = when (item.status) {
                                    BulkItemStatus.FAILED.name -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                                    BulkItemStatus.RETRYING.name -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                    BulkItemStatus.DELIVERED.name -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedItemId = if (isExpanded) null else item.id }
                                .testTag("bulk_report_item_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val statusIcon = when (item.status) {
                                            BulkItemStatus.DELIVERED.name -> Icons.Default.DoneAll
                                            BulkItemStatus.SENT.name -> Icons.Default.CheckCircle
                                            BulkItemStatus.RETRYING.name -> Icons.Default.Schedule
                                            BulkItemStatus.FAILED.name -> Icons.Default.ErrorOutline
                                            else -> Icons.Default.Schedule
                                        }
                                        val iconTint = when (item.status) {
                                            BulkItemStatus.DELIVERED.name, BulkItemStatus.SENT.name -> MaterialTheme.colorScheme.primary
                                            BulkItemStatus.FAILED.name -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.tertiary
                                        }
                                        Icon(statusIcon, contentDescription = item.status, tint = iconTint, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = BiDiUtils.isolateLtr(item.phoneNumber),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                textDirection = TextDirection.Ltr
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${DateUtils.formatNumber(item.attemptCount, isPersian)} ${strings.bulkReportsAttemptsLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.messageBody,
                                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                    maxLines = if (isExpanded) 10 else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.lastError.isNotBlank()) {
                                    Text(
                                        text = item.lastError,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                AnimatedVisibility(visible = isExpanded && logs.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = strings.bulkReportsAttemptLog,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        logs.forEach { entry ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(
                                                    text = "#${DateUtils.formatNumber(entry.attempt, isPersian)} • ${entry.status}" +
                                                        if (entry.error.isNotBlank()) " (${entry.error})" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (entry.status == BulkItemStatus.FAILED.name || entry.status == BulkItemStatus.RETRYING.name) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = DateFormatter.formatSmsTimestamp(entry.atMs, calendarMode, isPersian),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                ScrollToBottomButton(
                    listState = detailListState,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    testTag = "bulk_report_detail_scroll_nav"
                )
            }
        }
    }

    pendingDeleteCampaign?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCampaign = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null) },
            title = { Text(strings.bulkReportsDelete) },
            text = { Text(target.title) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteCampaign = null
                        selectedCampaignId = null
                        scope.launch { onDeleteCampaign(target.id) }
                    },
                    modifier = Modifier.testTag("bulk_report_confirm_delete")
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCampaign = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun StatusBadgeChip(status: String) {
    val bg = when (status) {
        "COMPLETED" -> MaterialTheme.colorScheme.primaryContainer
        "RETRYING" -> MaterialTheme.colorScheme.tertiaryContainer
        "STOPPED" -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val fg = when (status) {
        "COMPLETED" -> MaterialTheme.colorScheme.onPrimaryContainer
        "RETRYING" -> MaterialTheme.colorScheme.onTertiaryContainer
        "STOPPED" -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun CountPill(
    label: String,
    count: Int,
    isPersian: Boolean,
    containerColor: Color,
    contentColor: Color
) {
    Surface(shape = RoundedCornerShape(999.dp), color = containerColor) {
        Text(
            text = "$label: ${DateUtils.formatNumber(count, isPersian)}",
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
