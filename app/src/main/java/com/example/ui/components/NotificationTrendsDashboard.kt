package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppStrings
import com.example.core.localization.DateUtils
import com.example.core.localization.LocalCalendarMode
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.data.local.NotificationItem
import com.example.notifications.NotificationCategory
import com.example.notifications.NotificationCategoryClassifier
import java.util.Calendar

private enum class TrendRange(val days: Int) {
    DAYS_7(7),
    DAYS_30(30),
    ALL(0)
}

private data class DailyCategoryBucket(
    val dayStartMs: Long,
    val label: String,
    val counts: Map<NotificationCategory, Int>
) {
    val total: Int get() = counts.values.sum()
}

@Composable
fun categoryDisplayName(category: NotificationCategory, strings: AppStrings): String = when (category) {
    NotificationCategory.FINANCE -> strings.categoryFinance
    NotificationCategory.SOCIAL -> strings.categorySocial
    NotificationCategory.MESSAGING -> strings.categoryMessaging
    NotificationCategory.SHOPPING -> strings.categoryShopping
    NotificationCategory.SYSTEM -> strings.categorySystem
    NotificationCategory.OTHER -> strings.categoryOther
}

@Composable
fun categoryColor(category: NotificationCategory): Color {
    return when (category) {
        NotificationCategory.FINANCE -> Color(0xFF0E9F6E)
        NotificationCategory.SOCIAL -> Color(0xFFE11D48)
        NotificationCategory.MESSAGING -> Color(0xFF2563EB)
        NotificationCategory.SHOPPING -> Color(0xFFD97706)
        NotificationCategory.SYSTEM -> Color(0xFF64748B)
        NotificationCategory.OTHER -> MaterialTheme.colorScheme.tertiary
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationTrendsDashboard(
    notifications: List<NotificationItem>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    val calendarMode = LocalCalendarMode.current
    var range by remember { mutableStateOf(TrendRange.DAYS_7) }

    val now = remember(notifications.size) { System.currentTimeMillis() }
    val filteredItems = remember(notifications, range, now) {
        if (range == TrendRange.ALL) notifications
        else {
            val cutoff = now - range.days * 86_400_000L
            notifications.filter { it.timestamp >= cutoff }
        }
    }

    val classified = remember(filteredItems) {
        filteredItems.map { it to NotificationCategoryClassifier.classify(it) }
    }

    val categoryTotals = remember(classified) {
        NotificationCategory.entries.associateWith { cat ->
            classified.count { it.second == cat }
        }
    }

    val topSources = remember(classified) {
        classified.groupBy { it.first.appName.ifBlank { it.first.packageName } }
            .map { (app, entries) ->
                Triple(app, entries.size, entries.first().second)
            }
            .sortedByDescending { it.second }
            .take(6)
    }

    val buckets = remember(classified, range, calendarMode, isPersian) {
        if (classified.isEmpty()) return@remember emptyList<DailyCategoryBucket>()
        val numDays = when (range) {
            TrendRange.DAYS_7 -> 7
            TrendRange.DAYS_30 -> 10
            TrendRange.ALL -> 8
        }
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val oldestTs = if (range == TrendRange.ALL) {
            classified.minOf { it.first.timestamp }
        } else {
            cal.timeInMillis - (range.days - 1) * 86_400_000L
        }
        val spanMs = (now - oldestTs).coerceAtLeast(86_400_000L)
        val bucketWidthMs = spanMs / numDays

        (0 until numDays).map { idx ->
            val start = oldestTs + idx * bucketWidthMs
            val end = if (idx == numDays - 1) Long.MAX_VALUE else oldestTs + (idx + 1) * bucketWidthMs
            val inBucket = classified.filter { (item, _) ->
                item.timestamp in start until end
            }
            val map = inBucket.groupingBy { it.second }.eachCount()
            val shortLabel = DateUtils.formatDateShort(start, calendarMode, usePersianDigits = isPersian)
                .substringAfter('/')
            DailyCategoryBucket(start, shortLabel, map)
        }
    }

    val palette = NotificationCategory.entries.associateWith { categoryColor(it) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("notification_trends_dashboard"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Range selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = range == TrendRange.DAYS_7,
                onClick = { range = TrendRange.DAYS_7 },
                label = { Text(strings.notifRange7Days) },
                modifier = Modifier.testTag("trend_range_7d")
            )
            FilterChip(
                selected = range == TrendRange.DAYS_30,
                onClick = { range = TrendRange.DAYS_30 },
                label = { Text(strings.notifRange30Days) },
                modifier = Modifier.testTag("trend_range_30d")
            )
            FilterChip(
                selected = range == TrendRange.ALL,
                onClick = { range = TrendRange.ALL },
                label = { Text(strings.notifRangeAllTime) },
                modifier = Modifier.testTag("trend_range_all")
            )
        }

        if (filteredItems.isEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(strings.noNotificationsTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        strings.noNotificationsBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return@Column
        }

        // Stacked Bar + Trend Line Chart Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.notifTrendsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = DateUtils.formatNumber(filteredItems.size, isPersian),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                val maxBucket = remember(buckets) { (buckets.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1) }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val topPad = 12f
                    val bottomPad = 10f
                    val chartH = h - topPad - bottomPad

                    // Subtle horizontal grid lines
                    for (i in 0..3) {
                        val y = topPad + chartH * (i / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.5f
                        )
                    }

                    if (buckets.isNotEmpty()) {
                        val slotW = w / buckets.size
                        val barW = (slotW * 0.56f).coerceIn(14f, 52f)
                        val linePoints = mutableListOf<Offset>()

                        buckets.forEachIndexed { idx, bucket ->
                            val cx = slotW * idx + slotW / 2f
                            val barLeft = cx - barW / 2f
                            var currentBottom = topPad + chartH

                            NotificationCategory.entries.forEach { cat ->
                                val count = bucket.counts[cat] ?: 0
                                if (count > 0) {
                                    val segH = (count.toFloat() / maxBucket) * chartH
                                    val topY = currentBottom - segH
                                    drawRoundRect(
                                        color = palette[cat] ?: Color.Gray,
                                        topLeft = Offset(barLeft, topY),
                                        size = Size(barW, segH.coerceAtLeast(3f)),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                    currentBottom = topY
                                }
                            }
                            linePoints.add(Offset(cx, currentBottom))
                        }

                        if (linePoints.size > 1) {
                            val path = Path().apply {
                                moveTo(linePoints.first().x, linePoints.first().y)
                                for (i in 1 until linePoints.size) {
                                    val prev = linePoints[i - 1]
                                    val cur = linePoints[i]
                                    val midX = (prev.x + cur.x) / 2f
                                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                                }
                            }
                            drawPath(path = path, color = lineColor, style = Stroke(width = 3f))
                            linePoints.forEach { pt ->
                                drawCircle(color = lineColor, radius = 5f, center = pt)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    buckets.forEach { b ->
                        Text(
                            text = b.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NotificationCategory.entries.forEach { cat ->
                        val count = categoryTotals[cat] ?: 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(palette[cat] ?: Color.Gray)
                            )
                            Text(
                                text = "${categoryDisplayName(cat, strings)} (${DateUtils.formatNumber(count, isPersian)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // High-traffic notification sources card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.notifTopSourcesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val maxSourceCount = (topSources.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                for ((app, count, cat) in topSources) {
                    val catColor = palette[cat] ?: MaterialTheme.colorScheme.primary
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(catColor)
                                )
                                Text(
                                    text = app,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${DateUtils.formatNumber(count, isPersian)} • ${categoryDisplayName(cat, strings)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { count.toFloat() / maxSourceCount },
                            color = catColor,
                            trackColor = catColor.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
