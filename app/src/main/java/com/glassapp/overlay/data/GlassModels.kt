package com.glassapp.overlay.data

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap

enum class MiniAppType(
    val title: String,
    val subtitle: String,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int
) {
    NOTES("Catatan Cepat", "Tersimpan otomatis", 256, 260),
    BROWSER("Browser Mini", "Web & video mengambang", 290, 340),
    CALCULATOR("Kalkulator", "Hitung cepat", 244, 320),
    STOPWATCH("Stopwatch", "Timer & lap", 244, 248),
    CLIPBOARD("Papan Klip", "Riwayat salin", 256, 260),
    SYSTEM_MONITOR("Monitor Sistem", "RAM, baterai & jendela", 252, 232)
}

sealed interface WindowContentKind {
    data class MiniApp(val type: MiniAppType) : WindowContentKind
    data class WebCompanion(
        val appLabel: String,
        val packageName: String,
        val initialUrl: String
    ) : WindowContentKind
    data class AppPortal(
        val appLabel: String,
        val packageName: String,
        val suggestedWebUrl: String?
    ) : WindowContentKind
    data class QuickReply(val bubbleKey: String) : WindowContentKind
}

data class FloatingWindowSpec(
    val id: String,
    val title: String,
    val kind: WindowContentKind,
    val packageName: String? = null,
    val xPx: Int = 60,
    val yPx: Int = 220,
    val widthDp: Int = 270,
    val heightDp: Int = 310,
    val isMinimized: Boolean = false,
    val zOrder: Long = 0L
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable? = null,
    val iconBitmap: ImageBitmap? = null,
    val suggestedWebUrl: String? = null,
    val isLikelyGame: Boolean = false
)

data class OverlayPreferences(
    val launcherBubbleEnabled: Boolean = true,
    val chatBubblesEnabled: Boolean = true,
    val reduceAnimations: Boolean = false,
    val enableWindowBlur: Boolean = true,
    val sidebarOnLeft: Boolean = false,
    val preferNativeFreeform: Boolean = false,
    val glassOpacity: Float = 0.18f,
    val savedQuickNote: String = "",
    val recentPackages: List<String> = emptyList()
)

data class PermissionStatus(
    val canDrawOverlays: Boolean = false,
    val notificationListenerEnabled: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val serviceRunning: Boolean = false
) {
    val coreReady: Boolean get() = canDrawOverlays && postNotificationsGranted
}

data class ChatBubbleMessage(
    val key: String,
    val packageName: String,
    val appName: String,
    val senderName: String,
    val messageText: String,
    val unreadCount: Int,
    val timestampMs: Long,
    val replyPendingIntent: PendingIntent?,
    val remoteInput: RemoteInput?
)
