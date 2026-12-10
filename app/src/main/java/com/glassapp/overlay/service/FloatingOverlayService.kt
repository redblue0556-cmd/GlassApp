package com.glassapp.overlay.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.glassapp.overlay.data.GlassPreferencesRepository
import com.glassapp.overlay.data.InstalledAppsRepository
import com.glassapp.overlay.data.MiniAppType
import com.glassapp.overlay.overlay.FloatingWindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import java.lang.ref.WeakReference

class FloatingOverlayService : Service() {

    private var windowManagerController: FloatingWindowManager? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val notification = buildForegroundNotification()
        val foregroundStarted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure { error ->
            Log.e(TAG, "Unable to enter foreground for overlay service", error)
        }.isSuccess

        if (!foregroundStarted) {
            stopSelf()
            return
        }

        val appContext = applicationContext
        val controller = FloatingWindowManager(
            context = this,
            prefsRepo = GlassPreferencesRepository(appContext),
            appsRepo = InstalledAppsRepository(appContext)
        )
        windowManagerController = controller
        activeControllerRef = WeakReference(controller)
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SERVICE) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!runCatching { Settings.canDrawOverlays(this) }.getOrDefault(false)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val controller = windowManagerController
        if (controller == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        runCatching {
            when (intent?.action) {
                ACTION_CLOSE_ALL_WINDOWS -> {
                    controller.closeAllWindows()
                }
                ACTION_OPEN_MINI_APP -> {
                    val typeName = intent.getStringExtra(EXTRA_MINI_APP_TYPE)
                    val type = MiniAppType.entries.find { it.name == typeName }
                    controller.showOrb()
                    if (type != null) {
                        controller.openMiniApp(type)
                    }
                }
                ACTION_OPEN_WEB_COMPANION -> {
                    val label = intent.getStringExtra(EXTRA_WEB_LABEL).orEmpty()
                    val pkg = intent.getStringExtra(EXTRA_WEB_PKG).orEmpty()
                    val url = intent.getStringExtra(EXTRA_WEB_URL).orEmpty()
                    controller.showOrb()
                    if (url.isNotBlank()) {
                        controller.openWebCompanion(label, pkg, url)
                    }
                }
                ACTION_OPEN_APP_PORTAL -> {
                    val label = intent.getStringExtra(EXTRA_WEB_LABEL).orEmpty()
                    val pkg = intent.getStringExtra(EXTRA_WEB_PKG).orEmpty()
                    val url = intent.getStringExtra(EXTRA_WEB_URL)
                    controller.showOrb()
                    if (pkg.isNotBlank()) {
                        controller.openAppPortal(label.ifBlank { pkg }, pkg, url)
                    }
                }
                else -> {
                    controller.showOrb()
                }
            }
        }.onFailure { error ->
            Log.e(TAG, "Failed handling overlay service command", error)
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        runCatching { windowManagerController?.onConfigurationChanged() }
    }

    override fun onDestroy() {
        runCatching { windowManagerController?.destroy() }
        windowManagerController = null
        activeControllerRef = null
        _isRunning.value = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val nm = getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.service_notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.service_notification_channel_desc)
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val closeAllIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, FloatingOverlayService::class.java).apply { action = ACTION_CLOSE_ALL_WINDOWS },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, FloatingOverlayService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_glass_stat)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_body))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .addAction(0, getString(R.string.close_all_windows), closeAllIntent)
            .addAction(0, "Nonaktifkan", stopIntent)
            .build()
    }

    companion object {
        private const val TAG = "FloatingOverlayService"
        private const val CHANNEL_ID = "glass_overlay_channel"
        private const val NOTIFICATION_ID = 7001

        const val ACTION_START_ORB = "com.glassapp.overlay.ACTION_START_ORB"
        const val ACTION_STOP_SERVICE = "com.glassapp.overlay.ACTION_STOP_SERVICE"
        const val ACTION_CLOSE_ALL_WINDOWS = "com.glassapp.overlay.ACTION_CLOSE_ALL_WINDOWS"
        const val ACTION_OPEN_MINI_APP = "com.glassapp.overlay.ACTION_OPEN_MINI_APP"
        const val ACTION_OPEN_WEB_COMPANION = "com.glassapp.overlay.ACTION_OPEN_WEB_COMPANION"
        const val ACTION_OPEN_APP_PORTAL = "com.glassapp.overlay.ACTION_OPEN_APP_PORTAL"

        const val EXTRA_MINI_APP_TYPE = "extra_mini_app_type"
        const val EXTRA_WEB_LABEL = "extra_web_label"
        const val EXTRA_WEB_PKG = "extra_web_pkg"
        const val EXTRA_WEB_URL = "extra_web_url"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        @Volatile
        private var activeControllerRef: WeakReference<FloatingWindowManager>? = null

        val activeController: FloatingWindowManager?
            get() = activeControllerRef?.get()

        fun startOrb(context: Context) {
            val intent = Intent(context, FloatingOverlayService::class.java).apply {
                action = ACTION_START_ORB
            }
            startServiceCompat(context, intent)
        }

        fun openMiniApp(context: Context, type: MiniAppType) {
            val intent = Intent(context, FloatingOverlayService::class.java).apply {
                action = ACTION_OPEN_MINI_APP
                putExtra(EXTRA_MINI_APP_TYPE, type.name)
            }
            startServiceCompat(context, intent)
        }

        fun openWebCompanion(context: Context, label: String, packageName: String, url: String) {
            val intent = Intent(context, FloatingOverlayService::class.java).apply {
                action = ACTION_OPEN_WEB_COMPANION
                putExtra(EXTRA_WEB_LABEL, label)
                putExtra(EXTRA_WEB_PKG, packageName)
                putExtra(EXTRA_WEB_URL, url)
            }
            startServiceCompat(context, intent)
        }

        fun openAppPortal(context: Context, label: String, packageName: String, suggestedWebUrl: String?) {
            val intent = Intent(context, FloatingOverlayService::class.java).apply {
                action = ACTION_OPEN_APP_PORTAL
                putExtra(EXTRA_WEB_LABEL, label)
                putExtra(EXTRA_WEB_PKG, packageName)
                putExtra(EXTRA_WEB_URL, suggestedWebUrl.orEmpty())
            }
            startServiceCompat(context, intent)
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, FloatingOverlayService::class.java))
            }
        }

        private fun startServiceCompat(context: Context, intent: Intent) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }.onFailure { error ->
                Log.e(TAG, "Failed to start FloatingOverlayService", error)
            }
        }
    }
}
