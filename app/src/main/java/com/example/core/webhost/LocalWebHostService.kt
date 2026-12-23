package com.example.core.webhost

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.AiSmsApplication
import com.example.MainActivity
import com.example.R
import com.example.core.localization.englishStrings
import com.example.core.localization.persianStrings
import com.example.core.localization.resolveIsPersian
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class LocalWebHostService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as AiSmsApplication
        val container = app.container

        when (intent?.action) {
            ACTION_STOP -> {
                container.localWebHostServer.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                val portExtra = intent?.getIntExtra(EXTRA_PORT, -1) ?: -1
                val allowLanExtra = intent?.hasExtra(EXTRA_ALLOW_LAN) == true
                val allowLanVal = intent?.getBooleanExtra(EXTRA_ALLOW_LAN, true) ?: true
                val pinExtra = intent?.getStringExtra(EXTRA_PIN)

                serviceScope.launch {
                    val settings = container.settingsRepository.getCurrentSettings()
                    val isPersian = settings.language.resolveIsPersian()
                    val strings = if (isPersian) persianStrings() else englishStrings()
                    val port = if (WebHostUtils.isValidPort(portExtra)) portExtra else settings.webHostPort
                    val allowLan = if (allowLanExtra) allowLanVal else settings.webHostAllowLan
                    val pin = when {
                        !pinExtra.isNullOrBlank() && WebHostUtils.isValidPin(pinExtra) -> pinExtra
                        WebHostUtils.isValidPin(settings.webHostPin) -> settings.webHostPin
                        else -> WebHostUtils.generateSecurePin(6).also {
                            container.settingsRepository.setWebHostPin(it)
                        }
                    }

                    ensureChannel(strings.sectionWebHost)
                    val initialUrl = WebHostUtils.buildAccessUrls(port, allowLan).firstOrNull().orEmpty()
                    val notif = buildNotification(strings.webHostNotificationTitle, initialUrl, strings.webHostStopAction)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(
                            NOTIFICATION_ID,
                            notif,
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                            } else {
                                0
                            }
                        )
                    } else {
                        startForeground(NOTIFICATION_ID, notif)
                    }

                    val res = container.localWebHostServer.start(port, allowLan, pin)
                    if (res.isFailure) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        val activeUrl = res.getOrThrow().urls.firstOrNull().orEmpty()
                        val mgr = getSystemService(NotificationManager::class.java)
                        mgr?.notify(
                            NOTIFICATION_ID,
                            buildNotification(strings.webHostNotificationTitle, activeUrl, strings.webHostStopAction)
                        )
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        val app = application as AiSmsApplication
        app.container.localWebHostServer.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureChannel(title: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    title,
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    setShowBadge(false)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(title: String, urlText: String, stopLabel: String): android.app.Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            9401,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, LocalWebHostService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            9402,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(urlText.ifBlank { "127.0.0.1" })
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(0, stopLabel, stopPi)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        const val ACTION_START = "com.example.ACTION_START_WEB_HOST"
        const val ACTION_STOP = "com.example.ACTION_STOP_WEB_HOST"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_ALLOW_LAN = "extra_allow_lan"
        const val EXTRA_PIN = "extra_pin"
        private const val CHANNEL_ID = "local_web_host_channel"
        private const val NOTIFICATION_ID = 9400

        fun start(context: Context, port: Int, allowLan: Boolean, pin: String) {
            val intent = Intent(context, LocalWebHostService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PORT, port)
                putExtra(EXTRA_ALLOW_LAN, allowLan)
                putExtra(EXTRA_PIN, pin)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, LocalWebHostService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
