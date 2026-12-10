package com.glassapp.overlay.data

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface AppLaunchOutcome {
    data object LaunchedFreeform : AppLaunchOutcome
    data object LaunchedStandard : AppLaunchOutcome
    data class Failed(val reason: String) : AppLaunchOutcome
}

class InstalledAppsRepository(private val context: Context) {

    private val webCompanionMap = mapOf(
        "com.google.android.youtube" to "https://m.youtube.com",
        "com.zhiliaoapp.musically" to "https://www.tiktok.com",
        "com.ss.android.ugc.trill" to "https://www.tiktok.com",
        "com.instagram.android" to "https://www.instagram.com",
        "com.openai.chatgpt" to "https://chatgpt.com",
        "com.twitter.android" to "https://x.com",
        "com.reddit.frontpage" to "https://www.reddit.com",
        "com.android.chrome" to "https://www.google.com",
        "com.spotify.music" to "https://open.spotify.com",
        "com.facebook.katana" to "https://m.facebook.com",
        "com.facebook.lite" to "https://m.facebook.com",
        "org.telegram.messenger" to "https://web.telegram.org",
        "com.whatsapp" to "https://web.whatsapp.com",
        "com.google.android.apps.maps" to "https://maps.google.com",
        "com.google.android.apps.translate" to "https://translate.google.com",
        "com.google.android.gm" to "https://mail.google.com",
        "com.google.android.apps.docs" to "https://docs.google.com",
        "com.google.android.apps.docs.editors.docs" to "https://docs.google.com",
        "com.google.android.calendar" to "https://calendar.google.com",
        "com.google.android.apps.meetings" to "https://meet.google.com",
        "com.discord" to "https://discord.com/app",
        "jp.naver.line.android" to "https://line.me",
        "com.instagram.barcelona" to "https://www.threads.net",
        "com.pinterest" to "https://www.pinterest.com",
        "tv.twitch.android.app" to "https://m.twitch.tv",
        "com.netflix.mediaclient" to "https://www.netflix.com",
        "com.canva.editor" to "https://www.canva.com",
        "com.github.android" to "https://github.com",
        "com.linkedin.android" to "https://www.linkedin.com",
        "notion.id" to "https://www.notion.so",
        "org.wikipedia" to "https://id.m.wikipedia.org",
        "com.shopee.id" to "https://shopee.co.id",
        "com.tokopedia.tkpd" to "https://www.tokopedia.com",
        "com.lazada.android" to "https://www.lazada.co.id",
        "blibli.mobile.commerce" to "https://www.blibli.com",
        "com.gojek.app" to "https://www.gojek.com",
        "com.grabtaxi.passenger" to "https://www.grab.com"
    )

    fun resolveUniversalWebUrl(appLabel: String, packageName: String): String {
        return webCompanionMap[packageName]
            ?: "https://www.google.com/search?q=${Uri.encode("$appLabel web app")}"
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val selfPkg = context.packageName
        resolveInfos
            .asSequence()
            .filter { it.activityInfo?.packageName != null && it.activityInfo.packageName != selfPkg }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val appInfo = info.activityInfo.applicationInfo
                val isGame = if (appInfo == null) {
                    false
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appInfo.category == ApplicationInfo.CATEGORY_GAME
                } else {
                    @Suppress("DEPRECATION")
                    (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                }
                val drawable = runCatching { info.loadIcon(pm) }.getOrNull()
                val renderedBitmap = runCatching {
                    drawable?.toBitmap(
                        width = 128,
                        height = 128,
                        config = Bitmap.Config.ARGB_8888
                    )?.asImageBitmap()
                }.getOrNull()
                val appLabel = runCatching {
                    info.loadLabel(pm).toString()
                }.getOrNull().orEmpty().ifBlank { pkg }

                InstalledAppInfo(
                    packageName = pkg,
                    label = appLabel,
                    icon = drawable,
                    iconBitmap = renderedBitmap,
                    suggestedWebUrl = webCompanionMap[pkg],
                    isLikelyGame = isGame
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun supportsFreeformWindows(): Boolean {
        return runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        }.getOrDefault(false)
    }

    fun launchAppInFreeformOrAdjacent(packageName: String, forceSplitAdjacent: Boolean = false): AppLaunchOutcome {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
            ?: return AppLaunchOutcome.Failed("Aplikasi tidak memiliki launcher activity.")

        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
        if (forceSplitAdjacent) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        }

        val metrics = context.resources.displayMetrics
        val left = (metrics.widthPixels * 0.10f).toInt()
        val top = (metrics.heightPixels * 0.14f).toInt()
        val right = (metrics.widthPixels * 0.90f).toInt()
        val bottom = (metrics.heightPixels * 0.74f).toInt()
        val freeformBounds = Rect(left, top, right, bottom)

        return try {
            val options = ActivityOptions.makeBasic()
            options.setLaunchBounds(freeformBounds)
            if (!forceSplitAdjacent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // WindowConfiguration.WINDOWING_MODE_FREEFORM == 5
                runCatching {
                    val method = ActivityOptions::class.java.getMethod(
                        "setLaunchWindowingMode",
                        Int::class.javaPrimitiveType
                    )
                    method.invoke(options, 5)
                }
            }
            context.startActivity(launchIntent, options.toBundle())
            if (supportsFreeformWindows()) {
                AppLaunchOutcome.LaunchedFreeform
            } else {
                AppLaunchOutcome.LaunchedStandard
            }
        } catch (_: Exception) {
            try {
                val fallbackIntent = pm.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (forceSplitAdjacent) {
                        addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                    }
                }
                if (fallbackIntent != null) {
                    context.startActivity(fallbackIntent)
                    AppLaunchOutcome.LaunchedStandard
                } else {
                    AppLaunchOutcome.Failed("Gagal membuka aplikasi.")
                }
            } catch (e: Exception) {
                AppLaunchOutcome.Failed(e.localizedMessage ?: "Gagal membuka aplikasi.")
            }
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
