package com.glassapp.overlay.data

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Display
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
        "com.google.android.apps.youtube.music" to "https://music.youtube.com",
        "com.zhiliaoapp.musically" to "https://www.tiktok.com",
        "com.zhiliaoapp.musically.go" to "https://www.tiktok.com",
        "com.ss.android.ugc.trill" to "https://www.tiktok.com",
        "com.instagram.android" to "https://www.instagram.com",
        "com.instagram.lite" to "https://www.instagram.com",
        "com.openai.chatgpt" to "https://chatgpt.com",
        "com.twitter.android" to "https://x.com",
        "com.reddit.frontpage" to "https://www.reddit.com",
        "com.android.chrome" to "https://www.google.com",
        "com.spotify.music" to "https://open.spotify.com",
        "com.spotify.lite" to "https://open.spotify.com",
        "com.facebook.katana" to "https://m.facebook.com",
        "com.facebook.lite" to "https://m.facebook.com",
        "org.telegram.messenger" to "https://web.telegram.org",
        "org.telegram.messenger.web" to "https://web.telegram.org",
        "org.thunderdog.challegram" to "https://web.telegram.org",
        "com.whatsapp" to "https://web.whatsapp.com",
        "com.whatsapp.w4b" to "https://web.whatsapp.com",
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
        "com.bstar.intl" to "https://www.bilibili.tv",
        "com.lemon.lvoverseas" to "https://www.capcut.com",
        "com.snapchat.android" to "https://web.snapchat.com",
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
        "com.grabtaxi.passenger" to "https://www.grab.com",
        "com.roblox.client" to "https://www.roblox.com",
        "com.dts.freefireth" to "https://ff.garena.com",
        "com.dts.freefiremax" to "https://ff.garena.com",
        "com.mobile.legends" to "https://m.mobilelegends.com",
        "com.tencent.ig" to "https://www.pubgmobile.com",
        "com.miHoYo.GenshinImpact" to "https://genshin.hoyoverse.com",
        "com.supercell.brawlstars" to "https://supercell.com/en/games/brawlstars"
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
        val systemFeature = runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        }.getOrDefault(false)
        val devFreeform = runCatching {
            Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) == 1
        }.getOrDefault(false)
        val forceResizable = runCatching {
            Settings.Global.getInt(context.contentResolver, "force_resizable_activities", 0) == 1
        }.getOrDefault(false)
        return systemFeature || devFreeform || forceResizable
    }

    private fun computeFreeformSlotRect(slotIndex: Int): Rect {
        val metrics = context.resources.displayMetrics
        val w = metrics.widthPixels.coerceAtLeast(400)
        val h = metrics.heightPixels.coerceAtLeast(400)
        val isLandscape = w > h
        return if (isLandscape) {
            when (slotIndex % 3) {
                0 -> Rect((w * 0.04f).toInt(), (h * 0.08f).toInt(), (w * 0.48f).toInt(), (h * 0.88f).toInt())
                1 -> Rect((w * 0.52f).toInt(), (h * 0.08f).toInt(), (w * 0.96f).toInt(), (h * 0.88f).toInt())
                else -> Rect((w * 0.24f).toInt(), (h * 0.12f).toInt(), (w * 0.76f).toInt(), (h * 0.92f).toInt())
            }
        } else {
            when (slotIndex % 3) {
                0 -> Rect((w * 0.06f).toInt(), (h * 0.09f).toInt(), (w * 0.84f).toInt(), (h * 0.54f).toInt())
                1 -> Rect((w * 0.16f).toInt(), (h * 0.42f).toInt(), (w * 0.94f).toInt(), (h * 0.87f).toInt())
                else -> Rect((w * 0.10f).toInt(), (h * 0.22f).toInt(), (w * 0.90f).toInt(), (h * 0.72f).toInt())
            }
        }
    }

    fun launchAppInFreeformOrAdjacent(
        packageName: String,
        forceSplitAdjacent: Boolean = false,
        slotIndex: Int = 0,
        forceFreeformMode: Boolean = false
    ): AppLaunchOutcome {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
            ?: return AppLaunchOutcome.Failed("Aplikasi tidak memiliki launcher activity.")

        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
        if (forceSplitAdjacent) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        }

        val freeformBounds = computeFreeformSlotRect(slotIndex)
        val options = ActivityOptions.makeBasic()
        if (!forceSplitAdjacent) {
            options.setLaunchBounds(freeformBounds)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { options.setLaunchDisplayId(Display.DEFAULT_DISPLAY) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                options.setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
            }
        }
        val canTryFreeform = !forceSplitAdjacent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        var invokedFreeformMode = false
        if (canTryFreeform) {
            // WindowConfiguration.WINDOWING_MODE_FREEFORM == 5
            invokedFreeformMode = runCatching {
                val method = ActivityOptions::class.java.getMethod(
                    "setLaunchWindowingMode",
                    Int::class.javaPrimitiveType
                )
                method.invoke(options, 5)
                true
            }.getOrDefault(false)
        }

        return try {
            val bundle = options.toBundle()
            val startedViaActivity = runCatching {
                context.startActivity(launchIntent, bundle)
                true
            }.getOrDefault(false)

            if (!startedViaActivity) {
                val pi = PendingIntent.getActivity(
                    context,
                    (packageName.hashCode() + slotIndex),
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    bundle
                )
                pi.send()
            }

            if ((supportsFreeformWindows() || forceFreeformMode) && invokedFreeformMode && !forceSplitAdjacent) {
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

    fun openDeveloperMultiWindowSettings(): Boolean {
        val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedDev = runCatching {
            context.startActivity(devIntent)
            true
        }.getOrDefault(false)
        if (openedDev) return true

        return runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
