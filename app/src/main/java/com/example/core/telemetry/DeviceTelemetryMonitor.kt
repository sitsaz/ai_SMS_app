package com.example.core.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Debug
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class TelemetrySample(
    val timestampMs: Long,
    val ramUsedPercent: Float,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val appHeapUsedMb: Float,
    val cpuUsagePercent: Float,
    val cpuFreqMhz: Int? = null,
    val temperatureCelsius: Float? = null,
    val batteryPercent: Int? = null,
    val isCharging: Boolean = false,
    val thermalStatus: Int = 0,
    val thermalHeadroom: Float? = null,
    val cpuSourceLabel: String = "process"
)

data class DeviceTelemetrySnapshot(
    val isSampling: Boolean = false,
    val latest: TelemetrySample? = null,
    val history: List<TelemetrySample> = emptyList()
)

/**
 * Pure Kotlin bounded ring-buffer helper for telemetry chart history.
 */
class TelemetryHistoryBuffer(private val maxSamples: Int = 36) {
    private val items = ArrayDeque<TelemetrySample>()

    @Synchronized
    fun add(sample: TelemetrySample): List<TelemetrySample> {
        items.addLast(sample)
        while (items.size > maxSamples) {
            items.removeFirst()
        }
        return items.toList()
    }

    @Synchronized
    fun snapshot(): List<TelemetrySample> = items.toList()

    @Synchronized
    fun clear() {
        items.clear()
    }

    companion object {
        fun computeCpuPercent(
            prevTotal: Long,
            prevIdle: Long,
            curTotal: Long,
            curIdle: Long
        ): Float {
            val totalDelta = curTotal - prevTotal
            val idleDelta = curIdle - prevIdle
            if (totalDelta <= 0L) return 0f
            val used = (totalDelta - idleDelta).coerceAtLeast(0L)
            return ((used.toFloat() / totalDelta.toFloat()) * 100f).coerceIn(0f, 100f)
        }

        fun computeProcessCpuPercent(
            prevCpuMs: Long,
            prevWallMs: Long,
            curCpuMs: Long,
            curWallMs: Long,
            cpuCores: Int
        ): Float {
            val wallDelta = curWallMs - prevWallMs
            if (wallDelta <= 0L) return 0f
            val cores = cpuCores.coerceAtLeast(1)
            val cpuDelta = (curCpuMs - prevCpuMs).coerceAtLeast(0L)
            return ((cpuDelta.toFloat() / (wallDelta.toFloat() * cores)) * 100f).coerceIn(0f, 100f)
        }

        fun thermalStatusLabel(status: Int, isPersian: Boolean): String = when (status) {
            0 -> if (isPersian) "عادی" else "Normal"
            1 -> if (isPersian) "کمی گرم" else "Light"
            2 -> if (isPersian) "متوسط" else "Moderate"
            3 -> if (isPersian) "داغ" else "Severe"
            4 -> if (isPersian) "بحرانی" else "Critical"
            5 -> if (isPersian) "اضطراری" else "Emergency"
            6 -> if (isPersian) "خاموشی" else "Shutdown"
            else -> if (isPersian) "نامشخص" else "Unknown"
        }
    }
}

/**
 * Samples real Android RAM, CPU, battery temperature, charge level, and thermal status.
 * Requires zero runtime or manifest permissions.
 */
class DeviceTelemetryMonitor(
    private val context: Context,
    private val sampleIntervalMs: Long = 1_500L
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val historyBuffer = TelemetryHistoryBuffer(maxSamples = 36)

    private val _state = MutableStateFlow(DeviceTelemetrySnapshot())
    val state: StateFlow<DeviceTelemetrySnapshot> = _state.asStateFlow()

    private var pollingJob: Job? = null

    private var lastProcTotal: Long? = null
    private var lastProcIdle: Long? = null
    private var lastProcessCpuMs: Long? = null
    private var lastWallElapsedMs: Long? = null

    private val cpuCores: Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

    @Synchronized
    fun start() {
        if (pollingJob?.isActive == true) return
        _state.value = _state.value.copy(isSampling = true)
        pollingJob = scope.launch {
            // Immediate baseline sample so CPU delta computes quickly on the next tick.
            emitSample()
            while (isActive) {
                delay(sampleIntervalMs)
                emitSample()
            }
        }
    }

    @Synchronized
    fun stop() {
        pollingJob?.cancel()
        pollingJob = null
        _state.value = _state.value.copy(isSampling = false)
    }

    private fun emitSample() {
        val sample = readSample()
        val history = historyBuffer.add(sample)
        _state.value = DeviceTelemetrySnapshot(
            isSampling = pollingJob?.isActive == true,
            latest = sample,
            history = history
        )
    }

    fun readSample(): TelemetrySample {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val totalBytes = memInfo.totalMem.coerceAtLeast(1L)
        val availBytes = memInfo.availMem.coerceIn(0L, totalBytes)
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
        val ramPercent = ((usedBytes.toFloat() / totalBytes.toFloat()) * 100f).coerceIn(0f, 100f)

        val rt = Runtime.getRuntime()
        val javaUsedBytes = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        val nativeUsedBytes = runCatching { Debug.getNativeHeapAllocatedSize() }.getOrDefault(0L).coerceAtLeast(0L)
        val appHeapMb = (javaUsedBytes + nativeUsedBytes) / (1024f * 1024f)

        val (cpuPercent, cpuSource) = readCpuUsage()
        val cpuFreqMhz = readCpuFreqMhz()

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val tempC = if (tempTenths != null && tempTenths != Int.MIN_VALUE && tempTenths > -500 && tempTenths < 1500) {
            tempTenths / 10f
        } else {
            null
        }

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
        } else {
            null
        }
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val isCharging = plugged != 0

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val thermalStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { powerManager?.currentThermalStatus ?: 0 }.getOrDefault(0)
        } else {
            0
        }
        val thermalHeadroom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val hr = powerManager?.getThermalHeadroom(10)
                if (hr != null && hr.isFinite() && hr >= 0f) hr else null
            }.getOrNull()
        } else {
            null
        }

        return TelemetrySample(
            timestampMs = System.currentTimeMillis(),
            ramUsedPercent = ramPercent,
            ramUsedMb = usedBytes / (1024L * 1024L),
            ramTotalMb = totalBytes / (1024L * 1024L),
            appHeapUsedMb = appHeapMb,
            cpuUsagePercent = cpuPercent,
            cpuFreqMhz = cpuFreqMhz,
            temperatureCelsius = tempC,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            thermalStatus = thermalStatus,
            thermalHeadroom = thermalHeadroom,
            cpuSourceLabel = cpuSource
        )
    }

    private fun readCpuUsage(): Pair<Float, String> {
        // Prefer system-wide /proc/stat if readable; Android 8+ SELinux often restricts it.
        val procStat = runCatching {
            val line = File("/proc/stat").bufferedReader().use { it.readLine() }
            if (line != null && line.startsWith("cpu ")) {
                val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
                if (parts.size >= 4) {
                    val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
                    val total = parts.sum()
                    total to idle
                } else {
                    null
                }
            } else {
                null
            }
        }.getOrNull()

        if (procStat != null) {
            val (curTotal, curIdle) = procStat
            val pTotal = lastProcTotal
            val pIdle = lastProcIdle
            lastProcTotal = curTotal
            lastProcIdle = curIdle
            val pct = if (pTotal != null && pIdle != null) {
                TelemetryHistoryBuffer.computeCpuPercent(pTotal, pIdle, curTotal, curIdle)
            } else {
                0f
            }
            return pct to "sys"
        }

        // Fallback: accurate app process CPU usage across cores.
        val curCpuMs = Process.getElapsedCpuTime()
        val curWallMs = SystemClock.elapsedRealtime()
        val pCpu = lastProcessCpuMs
        val pWall = lastWallElapsedMs
        lastProcessCpuMs = curCpuMs
        lastWallElapsedMs = curWallMs
        val pct = if (pCpu != null && pWall != null) {
            TelemetryHistoryBuffer.computeProcessCpuPercent(pCpu, pWall, curCpuMs, curWallMs, cpuCores)
        } else {
            0f
        }
        return pct to "app"
    }

    private fun readCpuFreqMhz(): Int? {
        return runCatching {
            val raw = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq").readText().trim()
            val khz = raw.toLongOrNull() ?: return@runCatching null
            if (khz > 0L) (khz / 1000L).toInt() else null
        }.getOrNull()
    }
}
