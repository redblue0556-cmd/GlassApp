package com.glassapp.overlay.shortcuts

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.glassapp.overlay.data.InstalledAppInfo
import com.glassapp.overlay.data.MiniAppType

object ShortcutHelper {

    const val EXTRA_MINI_APP = "extra_launch_mini_app"
    const val EXTRA_TARGET_PACKAGE = "extra_launch_target_package"

    fun pinInstalledAppShortcut(context: Context, app: InstalledAppInfo): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_TARGET_PACKAGE, app.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val icon = app.icon?.let { IconCompat.createWithBitmap(drawableToBitmap(it)) }
            ?: IconCompat.createWithResource(context, R.drawable.img_app_icon_fg)

        val shortcut = ShortcutInfoCompat.Builder(context, "glass_app_${app.packageName}")
            .setShortLabel(app.label.take(18))
            .setLongLabel("Buka ${app.label} di glass_app")
            .setIcon(icon)
            .setIntent(launchIntent)
            .build()

        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    fun pinMiniAppShortcut(context: Context, miniApp: MiniAppType): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_MINI_APP, miniApp.name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val shortcut = ShortcutInfoCompat.Builder(context, "glass_mini_${miniApp.name.lowercase()}")
            .setShortLabel(miniApp.title)
            .setLongLabel("${miniApp.title} mengambang")
            .setIcon(IconCompat.createWithResource(context, R.drawable.img_app_icon_fg))
            .setIntent(launchIntent)
            .build()

        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = drawable.intrinsicWidth.coerceAtLeast(128)
        val height = drawable.intrinsicHeight.coerceAtLeast(128)
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
