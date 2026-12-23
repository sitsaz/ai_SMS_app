package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.BiDiUtils
import com.example.core.localization.DateUtils
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.sms.BulkSmsParser
import com.example.sms.BulkSmsRecipient
import com.example.sms.BulkSmsSendState
import com.example.sms.BulkSmsTable
import com.example.ui.components.ScrollToBottomButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BulkSmsScreen(
    loadedTable: BulkSmsTable?,
    sendState: BulkSmsSendState,
    hasSendSmsPermission: Boolean,
    onRequestSmsPermissions: () -> Unit,
    onTableLoaded: (BulkSmsTable?) -> Unit,
    onStartSend: (recipients: List<BulkSmsRecipient>, delayMs: Long) -> Unit,
    onStopSend: () -> Unit,
    onClearResults: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var mode by remember { mutableIntStateOf(if (loadedTable != null) 1 else 0) } // 0=text, 1=excel/csv
    var rawPhoneList by remember { mutableStateOf("") }
    var deduplicatePhones by remember { mutableStateOf(true) }
    var selectedPhoneCol by remember(loadedTable) {
        mutableIntStateOf(loadedTable?.suggestedPhoneColumnIndex ?: 0)
    }
    var templateValue by remember { mutableStateOf(TextFieldValue("")) }
    var previewIndex by remember { mutableIntStateOf(0) }
    var delayMs by remember { mutableLongStateOf(800L) }
    var parseError by remember { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            parseError = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val name = resolveDisplayName(context, uri) ?: "contacts.xlsx"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to open selected file.")
                    BulkSmsParser.parseSpreadsheetBytes(bytes, name)
                }
            }
            result.fold(
                onSuccess = { table ->
                    onTableLoaded(table)
                    selectedPhoneCol = table.suggestedPhoneColumnIndex
                    previewIndex = 0
                    mode = 1
                    Toast.makeText(
                        context,
                        "${DateUtils.formatNumber(table.rows.size, isPersian)} ${strings.bulkSmsRowsLoaded}",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onFailure = { err ->
                    parseError = err.localizedMessage ?: "Failed to read file"
                }
            )
        }
    }

    val parsedPhones = remember(rawPhoneList, deduplicatePhones) {
        BulkSmsParser.parsePhoneList(rawPhoneList, deduplicatePhones)
    }

    val recipients = remember(mode, parsedPhones, loadedTable, selectedPhoneCol, templateValue.text, deduplicatePhones) {
        if (mode == 0) {
            BulkSmsParser.buildRecipientsFromPhoneList(parsedPhones, templateValue.text)
        } else if (loadedTable != null) {
            BulkSmsParser.buildRecipientsFromTable(
                table = loadedTable,
                phoneColumnIndex = selectedPhoneCol,
                template = templateValue.text,
                deduplicatePhones = deduplicatePhones
            )
        } else {
            emptyList()
        }
    }

    val safePreviewIdx = if (recipients.isEmpty()) 0 else previewIndex.coerceIn(0, recipients.lastIndex)

    val insertPlaceholder: (String) -> Unit = { header ->
        val token = "{$header}"
        val cur = templateValue
        val start = cur.selection.min.coerceIn(0, cur.text.length)
        val end = cur.selection.max.coerceIn(start, cur.text.length)
        val nextText = cur.text.substring(0, start) + token + cur.text.substring(end)
        val nextCursor = start + token.length
        templateValue = TextFieldValue(text = nextText, selection = TextRange(nextCursor))
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.bulkSmsTitle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("bulk_sms_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hasSendSmsPermission) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = strings.bulkSmsSendPermissionMissing,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onRequestSmsPermissions) {
                                    Text(strings.confirm)
                                }
                            }
                        }
                    }
                }

                // Mode selector
                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = mode == 0,
                            onClick = { mode = 0; previewIndex = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = { Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("bulk_sms_mode_text")
                        ) {
                            Text(strings.bulkSmsModeText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        SegmentedButton(
                            selected = mode == 1,
                            onClick = { mode = 1; previewIndex = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = { Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("bulk_sms_mode_file")
                        ) {
                            Text(strings.bulkSmsModeFile, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Input card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (mode == 0) {
                                OutlinedTextField(
                                    value = rawPhoneList,
                                    onValueChange = { rawPhoneList = it; previewIndex = 0 },
                                    label = { Text(strings.bulkSmsModeText) },
                                    placeholder = { Text(strings.bulkSmsPhoneListHint) },
                                    minLines = 3,
                                    maxLines = 8,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        textDirection = TextDirection.Ltr
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bulk_sms_phone_list_input")
                                )
                                Text(
                                    text = "${DateUtils.formatNumber(parsedPhones.size, isPersian)} ${strings.bulkSmsRowsLoaded}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            pickFileLauncher.launch(
                                                arrayOf(
                                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                    "application/vnd.ms-excel",
                                                    "text/csv",
                                                    "text/tab-separated-values",
                                                    "text/plain",
                                                    "*/*"
                                                )
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("bulk_sms_pick_file_button")
                                    ) {
                                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.bulkSmsPickFileButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (loadedTable != null) {
                                        OutlinedButton(
                                            onClick = { onTableLoaded(null); parseError = null },
                                            modifier = Modifier.testTag("bulk_sms_clear_file_button")
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = strings.bulkSmsClearFile, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = strings.bulkSmsFileHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                parseError?.let { err ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                if (loadedTable != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "${loadedTable.sourceLabel} • ${DateUtils.formatNumber(loadedTable.rows.size, isPersian)} ${strings.bulkSmsRowsLoaded} • ${DateUtils.formatNumber(loadedTable.headers.size, isPersian)} ${strings.bulkSmsColumnsLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                    Text(
                                        text = strings.bulkSmsPhoneColumnLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        loadedTable.headers.forEachIndexed { idx, header ->
                                            FilterChip(
                                                selected = selectedPhoneCol == idx,
                                                onClick = { selectedPhoneCol = idx; previewIndex = 0 },
                                                label = { Text(header, maxLines = 1) },
                                                modifier = Modifier.testTag("bulk_sms_phone_col_$idx")
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.bulkSmsDeduplicateToggle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = deduplicatePhones,
                                    onCheckedChange = { deduplicatePhones = it; previewIndex = 0 }
                                )
                            }
                        }
                    }
                }

                // Template card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.bulkSmsTemplateLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (mode == 1 && loadedTable != null) {
                                Text(
                                    text = strings.bulkSmsPlaceholdersLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    loadedTable.headers.forEachIndexed { idx, header ->
                                        AssistChip(
                                            onClick = { insertPlaceholder(header) },
                                            label = { Text("{$header}", maxLines = 1) },
                                            modifier = Modifier.testTag("bulk_sms_placeholder_$idx")
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = templateValue,
                                onValueChange = { templateValue = it },
                                placeholder = { Text(strings.bulkSmsTemplateHint) },
                                minLines = 3,
                                maxLines = 8,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    textDirection = TextDirection.Content
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_sms_template_input")
                            )
                            Text(
                                text = "${DateUtils.formatNumber(templateValue.text.length, isPersian)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Delay selector
                            Text(
                                text = strings.bulkSmsDelayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0L to "0s", 500L to "0.5s", 800L to "0.8s", 1500L to "1.5s", 3000L to "3s").forEach { (ms, lbl) ->
                                    FilterChip(
                                        selected = delayMs == ms,
                                        onClick = { delayMs = ms },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Personalized Preview
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(16.dp)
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
                                    text = strings.bulkSmsPreviewTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (recipients.size > 1) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { if (safePreviewIdx > 0) previewIndex = safePreviewIdx - 1 },
                                            enabled = safePreviewIdx > 0
                                        ) {
                                            Icon(Icons.Default.ChevronLeft, contentDescription = null)
                                        }
                                        Text(
                                            text = "${DateUtils.formatNumber(safePreviewIdx + 1, isPersian)}/${DateUtils.formatNumber(recipients.size, isPersian)}",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        IconButton(
                                            onClick = { if (safePreviewIdx < recipients.lastIndex) previewIndex = safePreviewIdx + 1 },
                                            enabled = safePreviewIdx < recipients.lastIndex
                                        ) {
                                            Icon(Icons.Default.ChevronRight, contentDescription = null)
                                        }
                                    }
                                }
                            }
                            if (recipients.isEmpty()) {
                                Text(
                                    text = strings.bulkSmsNoRecipients,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val sample = recipients[safePreviewIdx]
                                Text(
                                    text = BiDiUtils.isolateLtr(sample.phoneNumber),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        textDirection = TextDirection.Ltr
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = sample.messageBody,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDirection = TextDirection.Content
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Action / Progress
                item {
                    if (sendState.isRunning) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { sendState.progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.bulkSmsSentCount}: ${DateUtils.formatNumber(sendState.sentCount, isPersian)} • ${strings.bulkSmsFailedCount}: ${DateUtils.formatNumber(sendState.failedCount, isPersian)} / ${DateUtils.formatNumber(sendState.totalCount, isPersian)}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    if (sendState.currentPhone.isNotBlank()) {
                                        Text(
                                            text = BiDiUtils.isolateLtr(sendState.currentPhone),
                                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr)
                                        )
                                    }
                                }
                                Button(
                                    onClick = onStopSend,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bulk_sms_stop_button")
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.bulkSmsStopButton)
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = { showConfirmDialog = true },
                            enabled = recipients.isNotEmpty() && hasSendSmsPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("bulk_sms_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${strings.bulkSmsStartButton} (${DateUtils.formatNumber(recipients.size, isPersian)})"
                            )
                        }
                    }
                    sendState.lastMessage?.let { msg ->
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearResults) {
                                Text(strings.bulkSmsClearFile)
                            }
                        }
                    }
                }

                // Results log
                if (sendState.results.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.bulkSmsResultsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(sendState.results.asReversed().take(100), key = { "${it.rowIndex}_${it.phoneNumber}" }) { res ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (res.success) {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                } else {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (res.success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (res.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = BiDiUtils.isolateLtr(res.phoneNumber),
                                        style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = res.messageBody,
                                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    res.error?.let {
                                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    }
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
                testTag = "bulk_sms_scroll_nav"
            )
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(strings.bulkSmsConfirmTitle) },
            text = {
                Text(
                    text = if (isPersian) {
                        "آیا از ارسال ${DateUtils.formatNumber(recipients.size, true)} پیامک اطمینان دارید؟"
                    } else {
                        "Send ${recipients.size} SMS messages now?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onStartSend(recipients, delayMs)
                    },
                    modifier = Modifier.testTag("bulk_sms_confirm_send_button")
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}.getOrNull()
