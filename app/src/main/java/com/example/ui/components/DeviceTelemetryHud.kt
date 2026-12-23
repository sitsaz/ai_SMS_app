package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Eject
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.DateUtils
import com.example.core.localization.LocalIsPersian
import com.example.core.localization.LocalStrings
import com.example.core.telemetry.DeviceTelemetrySnapshot
import com.example.core.telemetry.TelemetryHistoryBuffer
import com.example.data.ai.local.LocalEngineRuntimeState
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

/**
 * Persistent compact telemetry strip shown whenever Local AI is enabled.
 * Displays real-time RAM, CPU, temperature, battery, and thermal status in both
 * textual form and live Compose Canvas sparkline graphs.
 */
@Composable
fun DeviceTelemetryHud(
    snapshot: DeviceTelemetrySnapshot,
    modifier: Modifier = Modifier,
    localEngineState: LocalEngineRuntimeState? = null,
    onOffloadModelNow: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    val isPersian = LocalIsPersian.current
    var expanded by rememberSaveable { mutableStateOf(false) }

    val latest = snapshot.latest
    val ramPct = latest?.ramUsedPercent ?: 0f
    val cpuPct = latest?.cpuUsagePercent ?: 0f
    val tempC = latest?.temperatureCelsius
    val batteryPct = latest?.batteryPercent
    val thermalStatus = latest?.thermalStatus ?: 0

    val thermalColor by animateColorAsState(
        targetValue = when {
            thermalStatus >= 3 || (tempC != null && tempC >= 44f) -> MaterialTheme.colorScheme.error
            thermalStatus >= 1 || (tempC != null && tempC >= 38f) -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.primary
        },
        label = "telemetryThermalColor"
    )

    val ramColor = MaterialTheme.colorScheme.primary
    val cpuColor = MaterialTheme.colorScheme.secondary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .testTag("device_telemetry_hud"),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact clickable header strip with mini sparkline + live textual numbers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("telemetry_hud_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(thermalColor)
                )

                Text(
                    text = if (latest == null) {
                        strings.telemetryActiveLocalAi
                    } else {
                        buildString {
                            append("${strings.telemetryRamLabel} ${DateUtils.formatNumber(ramPct.toInt(), isPersian)}%")
                            append(" • ${strings.telemetryCpuLabel} ${DateUtils.formatNumber(cpuPct.toInt(), isPersian)}%")
                            if (tempC != null) {
                                val tStr = String.format(Locale.US, "%.1f°C", tempC)
                                append(" • $tStr")
                            }
                        }
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (snapshot.history.size >= 2) {
                    TelemetryMiniSparkline(
                        values = snapshot.history.map { it.ramUsedPercent },
                        lineColor = ramColor,
                        minVal = 0f,
                        maxVal = 100f,
                        modifier = Modifier
                            .width(44.dp)
                            .height(18.dp)
                    )
                }

                if (batteryPct != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (latest.isCharging) {
                                Icons.Default.BatteryChargingFull
                            } else {
                                Icons.Default.BatteryStd
                            },
                            contentDescription = strings.telemetryBatteryLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${DateUtils.formatNumber(batteryPct, isPersian)}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (onOffloadModelNow != null) {
                    val isModelLoaded = localEngineState?.isLoaded == true
                    val isModelBusy = localEngineState?.isLoading == true
                    IconButton(
                        onClick = onOffloadModelNow,
                        enabled = isModelLoaded && !isModelBusy,
                        modifier = Modifier.testTag("telemetry_hud_offload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Eject,
                            contentDescription = strings.localAiOffloadNowButton,
                            tint = if (isModelLoaded) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) strings.telemetryCollapse else strings.telemetryExpand,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.telemetryTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (localEngineState != null) {
                                val engLabel = when {
                                    localEngineState.isLoading -> strings.localAiStateLoading
                                    localEngineState.isLoaded -> if (isPersian) "مدل در رم" else "In RAM"
                                    else -> if (isPersian) "تخلیه‌شده" else "Offloaded"
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (localEngineState.isLoaded) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                ) {
                                    Text(
                                        text = engLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (localEngineState.isLoaded) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            val thermalText = TelemetryHistoryBuffer.thermalStatusLabel(thermalStatus, isPersian)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = thermalColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${strings.telemetryThermalLabel}: $thermalText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = thermalColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val ramDetail = if (latest != null) {
                            val usedGb = latest.ramUsedMb / 1024f
                            val totalGb = latest.ramTotalMb / 1024f
                            String.format(Locale.US, "%.1f/%.1f GB", usedGb, totalGb)
                        } else "—"
                        val heapDetail = if (latest != null) {
                            "${strings.telemetryHeapLabel}: ${String.format(Locale.US, "%.0f MB", latest.appHeapUsedMb)}"
                        } else ""

                        TelemetryGraphCard(
                            icon = { Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(14.dp), tint = ramColor) },
                            title = strings.telemetryRamLabel,
                            valueText = "${String.format(Locale.US, "%.0f%%", ramPct)}",
                            subText = "$ramDetail\n$heapDetail".trim(),
                            values = snapshot.history.map { it.ramUsedPercent },
                            minVal = 0f,
                            maxVal = 100f,
                            accentColor = ramColor,
                            modifier = Modifier.weight(1f)
                        )

                        val cpuFreqText = latest?.cpuFreqMhz?.let { "$it MHz" }
                        val cpuSrcText = when (latest?.cpuSourceLabel) {
                            "sys" -> if (isPersian) "کل سیستم" else "System"
                            "app" -> if (isPersian) "پردازش برنامه" else "App Process"
                            else -> ""
                        }
                        val cpuSub = listOfNotNull(cpuFreqText, cpuSrcText.takeIf { it.isNotBlank() }).joinToString(" • ")

                        TelemetryGraphCard(
                            icon = { Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(14.dp), tint = cpuColor) },
                            title = strings.telemetryCpuLabel,
                            valueText = String.format(Locale.US, "%.1f%%", cpuPct),
                            subText = cpuSub.ifBlank { "—" },
                            values = snapshot.history.map { it.cpuUsagePercent },
                            minVal = 0f,
                            maxVal = 100f,
                            accentColor = cpuColor,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val tempHistory = snapshot.history.mapNotNull { it.temperatureCelsius }
                    val tempValue = tempC?.let { String.format(Locale.US, "%.1f °C", it) } ?: "N/A"
                    val headroomText = latest?.thermalHeadroom?.let {
                        val pct = (it * 100f).toInt().coerceIn(0, 150)
                        if (isPersian) "سقف حرارتی: $pct%" else "Headroom: $pct%"
                    }
                    val batteryText = batteryPct?.let {
                        val chargeLabel = if (latest.isCharging) {
                            if (isPersian) "در حال شارژ" else "Charging"
                        } else {
                            if (isPersian) "باتری" else "Battery"
                        }
                        "$chargeLabel: $it%"
                    }
                    val tempSub = listOfNotNull(batteryText, headroomText).joinToString(" • ")

                    TelemetryGraphCard(
                        icon = { Icon(Icons.Default.Thermostat, contentDescription = null, modifier = Modifier.size(14.dp), tint = thermalColor) },
                        title = strings.telemetryTempLabel,
                        valueText = tempValue,
                        subText = tempSub.ifBlank { "—" },
                        values = tempHistory,
                        minVal = 15f,
                        maxVal = 55f,
                        accentColor = thermalColor,
                        chartHeightDp = 42,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (onOffloadModelNow != null) {
                        val isLoaded = localEngineState?.isLoaded == true
                        FilledTonalButton(
                            onClick = onOffloadModelNow,
                            enabled = isLoaded && localEngineState?.isLoading != true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("telemetry_hud_expanded_offload_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Eject,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isLoaded) {
                                    strings.localAiOffloadNowButton
                                } else {
                                    strings.localAiStateOffloaded
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryGraphCard(
    icon: @Composable () -> Unit,
    title: String,
    valueText: String,
    subText: String,
    values: List<Float>,
    minVal: Float,
    maxVal: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    chartHeightDp: Int = 38
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                icon()
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accentColor
                )
            }

            TelemetryAreaChart(
                values = values,
                lineColor = accentColor,
                gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                minVal = minVal,
                maxVal = maxVal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeightDp.dp)
            )

            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TelemetryAreaChart(
    values: List<Float>,
    lineColor: Color,
    gridColor: Color,
    minVal: Float,
    maxVal: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Subtle horizontal reference grid lines
        val strokeGrid = 1.dp.toPx()
        drawLine(gridColor, Offset(0f, h * 0.25f), Offset(w, h * 0.25f), strokeWidth = strokeGrid)
        drawLine(gridColor, Offset(0f, h * 0.50f), Offset(w, h * 0.50f), strokeWidth = strokeGrid)
        drawLine(gridColor, Offset(0f, h * 0.75f), Offset(w, h * 0.75f), strokeWidth = strokeGrid)

        if (values.isEmpty()) return@Canvas
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val count = values.size
        val linePath = Path()
        val fillPath = Path()

        values.forEachIndexed { index, rawVal ->
            val clamped = rawVal.coerceIn(minVal, maxVal)
            val normY = (clamped - minVal) / range
            val x = if (count <= 1) w else (index.toFloat() / (count - 1).toFloat()) * w
            val y = h - (normY * (h - 4f)) - 2f
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        if (count >= 2) {
            fillPath.lineTo(w, h)
            fillPath.close()
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.28f),
                        lineColor.copy(alpha = 0.02f)
                    ),
                    startY = 0f,
                    endY = h
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        val lastVal = values.last().coerceIn(minVal, maxVal)
        val lastNormY = (lastVal - minVal) / range
        val lastY = h - (lastNormY * (h - 4f)) - 2f
        drawCircle(color = lineColor, radius = 3.dp.toPx(), center = Offset(w - 2f, lastY))
    }
}

@Composable
private fun TelemetryMiniSparkline(
    values: List<Float>,
    lineColor: Color,
    minVal: Float,
    maxVal: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || values.size < 2) return@Canvas
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val path = Path()
        values.forEachIndexed { index, raw ->
            val clamped = raw.coerceIn(minVal, maxVal)
            val x = (index.toFloat() / (values.size - 1).toFloat()) * w
            val y = h - (((clamped - minVal) / range) * (h - 2f)) - 1f
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
