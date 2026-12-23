package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.links.LinkExtractor
import com.example.core.links.LiveNotificationIntentCache
import com.example.core.localization.DateFormatter
import com.example.core.localization.LocalCalendarMode
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.data.local.NotificationItem
import com.example.notifications.NotificationCategoryClassifier
import com.example.ui.components.ClickableNotificationText
import com.example.ui.components.NotificationTrendsDashboard
import com.example.ui.components.ScrollToBottomButton
import com.example.ui.components.SenderAvatar
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryDisplayName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    isListenerEnabled: Boolean,
    isCaptureEnabledInSettings: Boolean,
    onOpenListenerSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onDeleteNotification: (Long) -> Unit,
    onClearAll: () -> Unit,
    onRefreshNotifications: () -> Unit = {},
    onAskAiAboutNotifications: () -> Unit = {},
    onMarkNotificationRead: (Long) -> Unit = {}
) {
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    val calendarMode = LocalCalendarMode.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = List, 1 = Trends Dashboard
    var showFilters by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }
    var filterUnreadOnly by remember { mutableStateOf(false) }
    var filterWithLinksOnly by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var copiedKey by remember { mutableStateOf<String?>(null) }
    var detailNotification by remember { mutableStateOf<NotificationItem?>(null) }
    var locallyReadIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val listState = rememberLazyListState()

    val activeFilterCount = remember(filterQuery, filterUnreadOnly, filterWithLinksOnly) {
        var c = 0
        if (filterQuery.isNotBlank()) c++
        if (filterUnreadOnly) c++
        if (filterWithLinksOnly) c++
        c
    }

    val filtered = remember(notifications, filterQuery, filterUnreadOnly, filterWithLinksOnly, locallyReadIds) {
        val q = filterQuery.trim().lowercase()
        notifications.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.appName.lowercase().contains(q) ||
                item.senderOrTitle.lowercase().contains(q) ||
                item.body.lowercase().contains(q) ||
                item.subText.lowercase().contains(q) ||
                item.extractedUrls.lowercase().contains(q)
            val isRead = item.isRead || item.id in locallyReadIds
            val matchesUnread = !filterUnreadOnly || !isRead
            val matchesLinks = !filterWithLinksOnly ||
                item.extractedUrls.isNotBlank() ||
                LinkExtractor.findUrlMatches(item.body).isNotEmpty()
            matchesQuery && matchesUnread && matchesLinks
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.notificationsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(
                        onClick = onRefreshNotifications,
                        modifier = Modifier.testTag("refresh_notifications_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = strings.refreshNotifications)
                    }
                    IconButton(
                        onClick = onAskAiAboutNotifications,
                        modifier = Modifier.testTag("notifications_ask_ai_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = strings.askAiAboutNotifications)
                    }
                    if (notifications.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("clear_notifications_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = strings.clearAllNotifications)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = !isListenerEnabled) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.notifAccessDisabledTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                strings.notifAccessDisabledBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onOpenListenerSettings,
                            modifier = Modifier.testTag("enable_notif_access_button")
                        ) {
                            Text(strings.enableNotifAccess)
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isListenerEnabled && !isCaptureEnabledInSettings) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.notifCapturePausedTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                strings.notifCapturePausedBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(onClick = onOpenAppSettings) {
                            Text(strings.openSettings)
                        }
                    }
                }
            }

            // View toggle: Alerts List vs Trends Dashboard
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("notif_tab_list")
                ) {
                    Text(strings.notifViewList)
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("notif_tab_dashboard")
                ) {
                    Text(strings.notifViewDashboard)
                }
            }

            if (selectedTab == 1) {
                NotificationTrendsDashboard(
                    notifications = notifications,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = showFilters || activeFilterCount > 0,
                        onClick = { showFilters = !showFilters },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = strings.filtersButton,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                if (activeFilterCount > 0) {
                                    "${strings.filtersButton} (${com.example.core.localization.DateUtils.formatNumber(activeFilterCount, isPersian)})"
                                } else {
                                    strings.filtersButton
                                }
                            )
                        },
                        modifier = Modifier.testTag("toggle_notif_filters_button")
                    )
                    if (activeFilterCount > 0) {
                        TextButton(
                            onClick = {
                                filterQuery = ""
                                filterUnreadOnly = false
                                filterWithLinksOnly = false
                            },
                            modifier = Modifier.testTag("reset_notif_filters_button")
                        ) {
                            Text(strings.clearAllFilters)
                        }
                    }
                }

                AnimatedVisibility(visible = showFilters) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            placeholder = { Text(strings.filterAppsHint) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (filterQuery.isNotEmpty()) {
                                    IconButton(onClick = { filterQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = null)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notifications_filter_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = filterUnreadOnly,
                                onClick = { filterUnreadOnly = !filterUnreadOnly },
                                label = { Text(strings.filterUnreadOnly) },
                                modifier = Modifier.testTag("notif_filter_unread_chip")
                            )
                            FilterChip(
                                selected = filterWithLinksOnly,
                                onClick = { filterWithLinksOnly = !filterWithLinksOnly },
                                label = { Text(strings.filterWithLinks) },
                                modifier = Modifier.testTag("notif_filter_links_chip")
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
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
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Text(strings.noNotificationsTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                strings.noNotificationsBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { notif ->
                            val fullText = if (notif.subText.isNotBlank()) {
                                "${notif.body}\n(${notif.subText})"
                            } else {
                                notif.body
                            }
                            val copyPayload = buildString {
                                append(notif.senderOrTitle)
                                if (fullText.isNotBlank()) {
                                    append('\n').append(fullText)
                                }
                            }
                            val extractedLinks = remember(notif.id, notif.extractedUrls, notif.body, notif.senderOrTitle, notif.subText) {
                                LinkExtractor.parseSerializedUrls(
                                    notif.extractedUrls,
                                    notif.senderOrTitle,
                                    notif.body,
                                    notif.subText
                                )
                            }
                            val extractedPhones = remember(notif.id, notif.body, notif.senderOrTitle, notif.subText) {
                                LinkExtractor.extractPhoneNumbers(notif.senderOrTitle, notif.body, notif.subText)
                            }
                            val category = remember(notif.id, notif.packageName, notif.body) {
                                NotificationCategoryClassifier.classify(notif)
                            }
                            val hasLiveIntent = remember(notif.notificationKey) {
                                LiveNotificationIntentCache.hasIntent(notif.notificationKey)
                            }
                            val isLocallyRead = notif.isRead || notif.id in locallyReadIds

                            val openTargetAction = {
                                val opened = LinkExtractor.openNotificationTarget(
                                    context = context,
                                    notificationKey = notif.notificationKey,
                                    packageName = notif.packageName,
                                    primaryUrl = extractedLinks.firstOrNull()
                                )
                                if (!opened) {
                                    Toast.makeText(context, strings.notificationOpenFailed, Toast.LENGTH_SHORT).show()
                                }
                            }

                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    when (value) {
                                        SwipeToDismissBoxValue.EndToStart -> {
                                            onDeleteNotification(notif.id)
                                            Toast.makeText(context, strings.swipeDeletedToast, Toast.LENGTH_SHORT).show()
                                            true
                                        }
                                        SwipeToDismissBoxValue.StartToEnd -> {
                                            locallyReadIds = locallyReadIds + notif.id
                                            onMarkNotificationRead(notif.id)
                                            Toast.makeText(context, strings.swipeMarkedReadToast, Toast.LENGTH_SHORT).show()
                                            false // snap back cleanly after marking read
                                        }
                                        SwipeToDismissBoxValue.Settled -> false
                                    }
                                }
                            )

                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {
                                    val target = dismissState.targetValue
                                    val bgColor by animateColorAsState(
                                        targetValue = when (target) {
                                            SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                                            SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.secondaryContainer
                                            SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        label = "swipe_bg"
                                    )
                                    val align = if (target == SwipeToDismissBoxValue.StartToEnd) {
                                        Alignment.CenterStart
                                    } else {
                                        Alignment.CenterEnd
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(bgColor)
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = align
                                    ) {
                                        if (target == SwipeToDismissBoxValue.StartToEnd) {
                                            Icon(
                                                Icons.Default.DoneAll,
                                                contentDescription = strings.swipeMarkedReadToast,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = strings.deleteMessage,
                                                tint = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            ) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("notification_card_${notif.id}")
                                        .clickable { openTargetAction() },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isLocallyRead) {
                                            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        }
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            SenderAvatar(
                                                label = notif.senderOrTitle,
                                                isNotification = true,
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = notif.senderOrTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (isLocallyRead) FontWeight.Normal else FontWeight.SemiBold
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = notif.appName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = categoryColor(category).copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = categoryDisplayName(category, strings),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = categoryColor(category),
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = { detailNotification = notif },
                                                modifier = Modifier.testTag("detail_notification_${notif.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Info,
                                                    contentDescription = strings.notificationDetailTitle,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(copyPayload))
                                                    copiedKey = "notif_${notif.id}"
                                                },
                                                modifier = Modifier.testTag("copy_notification_${notif.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (copiedKey == "notif_${notif.id}") Icons.Default.Check else Icons.Default.ContentCopy,
                                                    contentDescription = strings.copyMessage,
                                                    tint = if (copiedKey == "notif_${notif.id}") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(onClick = { onDeleteNotification(notif.id) }) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = strings.deleteMessage,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(8.dp))

                                        SelectionContainer {
                                            ClickableNotificationText(
                                                text = fullText,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = MaterialTheme.colorScheme.onSurface
                                                ),
                                                onOpenUrl = { url ->
                                                    if (!LinkExtractor.openUrlSafely(context, url)) {
                                                        Toast.makeText(context, strings.notificationOpenFailed, Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                onOpenPhone = { phone ->
                                                    if (!LinkExtractor.openDialerSafely(context, phone)) {
                                                        Toast.makeText(context, strings.notificationOpenFailed, Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            )
                                        }

                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = DateFormatter.formatChatTimestamp(notif.timestamp, calendarMode, usePersianDigits = isPersian),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            TextButton(
                                                onClick = { openTargetAction() },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("open_live_notif_${notif.id}")
                                            ) {
                                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (hasLiveIntent) strings.openNotificationApp else "${strings.openSourceApp}: ${notif.appName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(8.dp))
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                                        Spacer(Modifier.height(8.dp))

                                        if (extractedLinks.isNotEmpty() || extractedPhones.isNotEmpty()) {
                                            if (extractedLinks.isNotEmpty()) {
                                                Text(
                                                    text = strings.linksLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    extractedLinks.forEachIndexed { idx, link ->
                                                        val linkCopiedId = "link_${notif.id}_$idx"
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clickable {
                                                                    if (!LinkExtractor.openUrlSafely(context, link)) {
                                                                        Toast.makeText(context, strings.notificationOpenFailed, Toast.LENGTH_SHORT).show()
                                                                    }
                                                                }
                                                                .testTag("notification_link_${notif.id}_$idx")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Link,
                                                                    contentDescription = strings.openLink,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                                Text(
                                                                    text = link,
                                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                                        color = MaterialTheme.colorScheme.primary,
                                                                        textDecoration = TextDecoration.Underline
                                                                    ),
                                                                    maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                                IconButton(
                                                                    onClick = {
                                                                        clipboard.setText(AnnotatedString(link))
                                                                        copiedKey = linkCopiedId
                                                                    },
                                                                    modifier = Modifier.testTag("copy_notification_link_${notif.id}_$idx")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (copiedKey == linkCopiedId) Icons.Default.Check else Icons.Default.ContentCopy,
                                                                        contentDescription = strings.copyLink,
                                                                        tint = if (copiedKey == linkCopiedId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        modifier = Modifier.size(15.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (extractedPhones.isNotEmpty()) {
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = strings.phoneNumbersLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    extractedPhones.forEachIndexed { idx, phone ->
                                                        val phoneCopiedId = "phone_${notif.id}_$idx"
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clickable {
                                                                    if (!LinkExtractor.openDialerSafely(context, phone)) {
                                                                        Toast.makeText(context, strings.notificationOpenFailed, Toast.LENGTH_SHORT).show()
                                                                    }
                                                                }
                                                                .testTag("notification_phone_${notif.id}_$idx")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Phone,
                                                                    contentDescription = strings.callNumber,
                                                                    tint = MaterialTheme.colorScheme.secondary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                                Text(
                                                                    text = phone,
                                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                                        color = MaterialTheme.colorScheme.secondary,
                                                                        textDecoration = TextDecoration.Underline
                                                                    ),
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                                IconButton(
                                                                    onClick = {
                                                                        clipboard.setText(AnnotatedString(phone))
                                                                        copiedKey = phoneCopiedId
                                                                    }
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (copiedKey == phoneCopiedId) Icons.Default.Check else Icons.Default.ContentCopy,
                                                                        contentDescription = strings.copyToClipboard,
                                                                        tint = if (copiedKey == phoneCopiedId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        modifier = Modifier.size(15.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            val fallbackUri = "android-app://${notif.packageName}"
                                            val destCopiedId = "dest_${notif.id}"
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { openTargetAction() }
                                                    .testTag("notification_destination_${notif.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.OpenInNew,
                                                        contentDescription = strings.openSourceApp,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "${strings.destinationAppLabel}: ${notif.appName}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Text(
                                                            text = fallbackUri,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(fallbackUri))
                                                            copiedKey = destCopiedId
                                                        },
                                                        modifier = Modifier.testTag("copy_notification_dest_${notif.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (copiedKey == destCopiedId) Icons.Default.Check else Icons.Default.ContentCopy,
                                                            contentDescription = strings.copyAppId,
                                                            tint = if (copiedKey == destCopiedId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                    ScrollToBottomButton(
                        listState = listState,
                        testTag = "notifications_scroll_bottom",
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    )
                    }
                }
            }
        }
    }

    detailNotification?.let { notif ->
        val fullText = buildString {
            append(notif.senderOrTitle)
            if (notif.body.isNotBlank()) append("\n\n").append(notif.body)
            if (notif.subText.isNotBlank()) append("\n(").append(notif.subText).append(')')
        }
        val urls = remember(notif.id) {
            LinkExtractor.parseSerializedUrls(notif.extractedUrls, notif.senderOrTitle, notif.body, notif.subText)
        }
        val phones = remember(notif.id) {
            LinkExtractor.extractPhoneNumbers(notif.senderOrTitle, notif.body, notif.subText)
        }
        AlertDialog(
            onDismissRequest = { detailNotification = null },
            title = {
                Column {
                    Text(notif.senderOrTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${notif.appName} • ${DateFormatter.formatDualTimestamp(notif.timestamp, calendarMode, usePersianDigits = isPersian)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SelectionContainer {
                        ClickableNotificationText(
                            text = notif.body + if (notif.subText.isNotBlank()) "\n(${notif.subText})" else "",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            onOpenUrl = { LinkExtractor.openUrlSafely(context, it) },
                            onOpenPhone = { LinkExtractor.openDialerSafely(context, it) }
                        )
                    }
                    if (urls.isNotEmpty()) {
                        HorizontalDivider()
                        urls.forEach { link ->
                            TextButton(
                                onClick = { LinkExtractor.openUrlSafely(context, link) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(link, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (phones.isNotEmpty()) {
                        HorizontalDivider()
                        phones.forEach { phone ->
                            TextButton(
                                onClick = { LinkExtractor.openDialerSafely(context, phone) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${strings.callNumber}: $phone")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(fullText))
                        Toast.makeText(context, strings.copiedToClipboard, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("notif_detail_copy_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.copyToClipboard)
                }
            },
            dismissButton = {
                TextButton(onClick = { detailNotification = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(strings.clearAllNotifications) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearAll()
                    }
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
