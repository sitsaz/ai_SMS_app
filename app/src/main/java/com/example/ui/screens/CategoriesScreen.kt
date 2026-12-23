package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.BiDiUtils
import com.example.core.localization.DateFormatter
import com.example.core.localization.DateUtils
import com.example.core.localization.LocalCalendarMode
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.data.ai.CategorizationBatchState
import com.example.data.local.CategorizedSmsRow
import com.example.data.local.CategoryWithCount
import com.example.ui.components.ScrollToBottomButton

private enum class ScanRangePreset(val daysBack: Int?) {
    DAYS_7(7),
    DAYS_30(30),
    DAYS_90(90),
    ALL(null)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoriesScreen(
    categories: List<CategoryWithCount>,
    categorizedMessages: List<CategorizedSmsRow>,
    batchState: CategorizationBatchState,
    isAiConfigured: Boolean,
    onBack: () -> Unit,
    onOpenThread: (threadId: Long, address: String, messageId: Long) -> Unit,
    onStartScan: (startMs: Long, endMs: Long, reclassifyExisting: Boolean) -> Unit,
    onStopScan: () -> Unit,
    onCreateCategory: (name: String, description: String) -> Unit,
    onRenameCategory: (categoryId: Long, newName: String, newDescription: String) -> Unit,
    onDeleteCategory: (categoryId: Long) -> Unit,
    onRemoveMessageCategory: (smsId: Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    val calendarMode = LocalCalendarMode.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var selectedCategoryId by remember { mutableLongStateOf(-1L) } // -1 = all
    var selectedRange by remember { mutableStateOf(ScanRangePreset.DAYS_30) }
    var reclassifyExisting by remember { mutableStateOf(false) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var categoryToEdit by remember { mutableStateOf<CategoryWithCount?>(null) }
    var categoryToDelete by remember { mutableStateOf<CategoryWithCount?>(null) }
    var catNameInput by remember { mutableStateOf("") }
    var catDescInput by remember { mutableStateOf("") }

    val filteredMessages = remember(categorizedMessages, selectedCategoryId) {
        if (selectedCategoryId <= 0L) categorizedMessages
        else categorizedMessages.filter { it.categoryId == selectedCategoryId }
    }

    val selectedCategory = remember(categories, selectedCategoryId) {
        categories.firstOrNull { it.id == selectedCategoryId }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("categories_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(
                        text = strings.categoriesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            catNameInput = ""
                            catDescInput = ""
                            showCreateDialog = true
                        },
                        modifier = Modifier.testTag("categories_add_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = strings.addCategoryButton)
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Batch AI Scan Card
                item(key = "scan_card") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.sectionTopicCategorization,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = strings.scanRangeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    ScanRangePreset.DAYS_7 to strings.scanLast7Days,
                                    ScanRangePreset.DAYS_30 to strings.scanLast30Days,
                                    ScanRangePreset.DAYS_90 to strings.scanLast90Days,
                                    ScanRangePreset.ALL to strings.scanAllTime
                                ).forEach { (preset, label) ->
                                    FilterChip(
                                        selected = selectedRange == preset,
                                        onClick = { selectedRange = preset },
                                        label = { Text(label) },
                                        enabled = !batchState.isRunning
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.scanReclassifyToggle,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = reclassifyExisting,
                                    onCheckedChange = { reclassifyExisting = it },
                                    enabled = !batchState.isRunning
                                )
                            }

                            if (batchState.isRunning) {
                                LinearProgressIndicator(
                                    progress = { batchState.progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${DateUtils.formatNumber(batchState.processedCount, isPersian)} / ${DateUtils.formatNumber(batchState.totalCount, isPersian)} • +${DateUtils.formatNumber(batchState.assignedCount, isPersian)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedButton(
                                    onClick = onStopScan,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("categories_stop_scan_button")
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.stopScanButton)
                                }
                            } else {
                                if (!isAiConfigured) {
                                    OutlinedButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(strings.openSettings)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            val now = System.currentTimeMillis()
                                            val start = selectedRange.daysBack?.let { d ->
                                                now - d * 24L * 60L * 60L * 1000L
                                            } ?: 0L
                                            onStartScan(start, now, reclassifyExisting)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("categories_start_scan_button")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.scanMessagesButton)
                                    }
                                }
                            }

                            batchState.lastMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                // Category Chips Filter Row
                if (categories.isNotEmpty()) {
                    item(key = "category_chips") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = selectedCategoryId <= 0L,
                                onClick = { selectedCategoryId = -1L },
                                label = {
                                    Text("${strings.filterAll} (${DateUtils.formatNumber(categorizedMessages.size, isPersian)})")
                                }
                            )
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = { selectedCategoryId = cat.id },
                                    label = {
                                        Text("${cat.name} (${DateUtils.formatNumber(cat.messageCount, isPersian)})")
                                    }
                                )
                            }
                        }
                    }
                }

                // Selected category edit/delete header
                selectedCategory?.let { cat ->
                    item(key = "selected_cat_actions") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (cat.description.isNotBlank()) {
                                        Text(
                                            cat.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            catNameInput = cat.name
                                            catDescInput = cat.description
                                            categoryToEdit = cat
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = strings.renameCategoryTitle)
                                    }
                                    IconButton(onClick = { categoryToDelete = cat }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = strings.deleteAction,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Categorized Messages List
                if (filteredMessages.isEmpty()) {
                    item(key = "empty_categories") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp, horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    modifier = Modifier.size(44.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                                Text(strings.noCategoriesYetTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    strings.noCategoriesYetBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredMessages, key = { "${it.smsId}_${it.categoryId}" }) { row ->
                        val senderLabel = BiDiUtils.formatAddressOrName(
                            row.contactName?.takeIf { it.isNotBlank() } ?: row.address
                        )
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenThread(row.threadId, row.address, row.smsId) }
                                .testTag("categorized_sms_card_${row.smsId}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = senderLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (row.isAiAssigned) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = "${row.categoryName} • ${if (row.isAiAssigned) strings.aiBadgeLabel else strings.manualBadgeLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (row.isAiAssigned) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = row.body,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (row.reason.isNotBlank()) {
                                    Text(
                                        text = row.reason,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            textDirection = TextDirection.Content
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = DateFormatter.formatSmsTimestamp(row.timestamp, calendarMode, isPersian),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TextButton(
                                        onClick = { onRemoveMessageCategory(row.smsId) }
                                    ) {
                                        Text(strings.removeCategoryAction, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }

            ScrollToBottomButton(
                listState = listState,
                testTag = "categories_scroll_bottom",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 12.dp)
            )
        }
    }

    if (showCreateDialog || categoryToEdit != null) {
        val editing = categoryToEdit
        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                categoryToEdit = null
            },
            title = { Text(if (editing != null) strings.renameCategoryTitle else strings.addCategoryButton) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = catNameInput,
                        onValueChange = { catNameInput = it },
                        label = { Text(strings.categoryNameHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = catDescInput,
                        onValueChange = { catDescInput = it },
                        label = { Text(strings.categoryDescHint) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = catNameInput.trim()
                        if (cleanName.isNotEmpty()) {
                            if (editing != null) {
                                onRenameCategory(editing.id, cleanName, catDescInput.trim())
                            } else {
                                onCreateCategory(cleanName, catDescInput.trim())
                            }
                            Toast.makeText(context, strings.categoryUpdatedToast, Toast.LENGTH_SHORT).show()
                        }
                        showCreateDialog = false
                        categoryToEdit = null
                    },
                    enabled = catNameInput.isNotBlank()
                ) {
                    Text(strings.apply)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                        categoryToEdit = null
                    }
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text(strings.deleteAction) },
            text = { Text(cat.name) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat.id)
                        if (selectedCategoryId == cat.id) selectedCategoryId = -1L
                        categoryToDelete = null
                        Toast.makeText(context, strings.categoryDeletedToast, Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
