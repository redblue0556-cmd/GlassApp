package com.glassapp.overlay.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glassapp.overlay.data.AppLaunchOutcome
import com.glassapp.overlay.data.ChatBubbleMessage
import com.glassapp.overlay.data.FloatingWindowSpec
import com.glassapp.overlay.data.GlassPreferencesRepository
import com.glassapp.overlay.data.InstalledAppInfo
import com.glassapp.overlay.data.InstalledAppsRepository
import com.glassapp.overlay.data.MiniAppType
import com.glassapp.overlay.data.OverlayPreferences
import com.glassapp.overlay.data.WindowContentKind
import com.glassapp.overlay.notifications.GlassNotificationRepository
import com.glassapp.overlay.ui.theme.CoralDismiss
import com.glassapp.overlay.ui.theme.CrystalAquaGlow
import com.glassapp.overlay.ui.theme.CrystalIceTint
import com.glassapp.overlay.ui.theme.CrystalWhite
import com.glassapp.overlay.ui.theme.DeepRefractionTeal
import com.glassapp.overlay.ui.theme.GlacierCyan
import com.glassapp.overlay.ui.theme.GlassAppTheme
import com.glassapp.overlay.ui.theme.InkMuted
import com.glassapp.overlay.ui.theme.InkSlate
import com.glassapp.overlay.ui.theme.LiquidGlassCapsule
import com.glassapp.overlay.ui.theme.LiquidGlassIconButton
import com.glassapp.overlay.ui.theme.LiquidGlassSurface
import com.glassapp.overlay.ui.theme.PlusJakartaSansFontFamily
import com.glassapp.overlay.ui.theme.PrismCyan
import com.glassapp.overlay.ui.theme.liquidGlassPressClickable
import com.glassapp.overlay.ui.theme.liquidGlassTouchParticles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.roundToInt

class FloatingWindowManager(
    private val context: Context,
    private val prefsRepo: GlassPreferencesRepository,
    private val appsRepo: InstalledAppsRepository
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _windows = MutableStateFlow<List<FloatingWindowSpec>>(emptyList())
    val windows: StateFlow<List<FloatingWindowSpec>> = _windows.asStateFlow()

    private val _preferences = MutableStateFlow(OverlayPreferences())
    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isDockMenuOpen = MutableStateFlow(false)
    private val _isDismissVisible = MutableStateFlow(false)
    private val _isHoveringDismiss = MutableStateFlow(false)

    private data class HostedWindow(
        val rootView: View,
        val composeView: ComposeView,
        val params: WindowManager.LayoutParams,
        val lifecycleOwner: OverlayLifecycleOwner
    )

    private var orbHost: HostedWindow? = null
    private var dockMenuHost: HostedWindow? = null
    private var dismissHost: HostedWindow? = null
    private val floatingHosts = mutableMapOf<String, HostedWindow>()

    private var snapAnimator: ValueAnimator? = null
    private var zCounter = 1L

    init {
        scope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                val sideChanged = _preferences.value.sidebarOnLeft != prefs.sidebarOnLeft
                _preferences.value = prefs
                if (sideChanged) {
                    orbHost?.let { snapOrbToPreferredEdge(it, prefs.sidebarOnLeft, prefs.reduceAnimations) }
                }
            }
        }
        scope.launch {
            _installedApps.value = appsRepo.loadInstalledApps()
        }
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun dpToPx(dp: Int): Int = (dp * context.resources.displayMetrics.density).roundToInt()

    private fun screenWidthPx(): Int = context.resources.displayMetrics.widthPixels

    private fun screenHeightPx(): Int = context.resources.displayMetrics.heightPixels

    private fun canDrawOverlaysSafe(): Boolean = runCatching {
        Settings.canDrawOverlays(context)
    }.getOrDefault(false)

    private fun setDismissVisible(visible: Boolean) {
        _isDismissVisible.value = visible
        dismissHost?.rootView?.visibility = if (visible) View.VISIBLE else View.GONE
        if (!visible) {
            _isHoveringDismiss.value = false
        }
    }

    fun showOrb() {
        if (orbHost != null || !canDrawOverlaysSafe()) return

        val edgeMarginPx = 0
        val handleContainerWidthPx = dpToPx(28)
        val startOnLeft = _preferences.value.sidebarOnLeft
        val orbParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (startOnLeft) edgeMarginPx else (screenWidthPx() - handleContainerWidthPx).coerceAtLeast(0)
            y = (screenHeightPx() * 0.36f).roundToInt()
        }

        val lifecycleOwner = OverlayLifecycleOwner()
        val composeView = ComposeView(context).apply {
            lifecycleOwner.attachToView(this)
            setContent {
                GlassAppTheme {
                    val prefs by _preferences.collectAsStateWithLifecycle()
                    val activeWindows by _windows.collectAsStateWithLifecycle()
                    val chatBubbles by GlassNotificationRepository.chatBubbles.collectAsStateWithLifecycle()

                    EdgeGlassHandleOverlay(
                        prefs = prefs,
                        minimizedWindows = activeWindows.filter { it.isMinimized },
                        chatBubbles = if (prefs.chatBubblesEnabled) chatBubbles else emptyList(),
                        onTapHandle = { toggleDockMenu() },
                        onTapMinimizedWindow = { restoreWindow(it) },
                        onTapChatBubble = { openQuickReplyWindow(it) }
                    )
                }
            }
        }

        val dragContainer = DraggableOverlayContainer(
            context = context,
            isOnLeftEdge = { _preferences.value.sidebarOnLeft },
            onSwipeInward = {
                if (!_isDockMenuOpen.value) {
                    showDockMenu()
                }
            },
            onDragStart = {
                if (_windows.value.isNotEmpty()) {
                    setDismissVisible(true)
                }
            },
            onDragDeltaFromStart = { startX, startY, totalDx, totalDy ->
                val host = orbHost ?: return@DraggableOverlayContainer
                val currentWidth = host.rootView.width.coerceAtLeast(handleContainerWidthPx)
                val currentHeight = host.rootView.height.coerceAtLeast(dpToPx(84))
                host.params.x = (startX + totalDx.roundToInt())
                    .coerceIn(0, (screenWidthPx() - currentWidth).coerceAtLeast(0))
                host.params.y = (startY + totalDy.roundToInt())
                    .coerceIn(dpToPx(24), (screenHeightPx() - dpToPx(100)).coerceAtLeast(dpToPx(24)))
                runCatching { windowManager.updateViewLayout(host.rootView, host.params) }
                if (_isDismissVisible.value) {
                    updateDismissHoverState(
                        centerX = host.params.x + currentWidth / 2f,
                        centerY = host.params.y + currentHeight / 2f
                    )
                }
            },
            onDragEnd = {
                val host = orbHost ?: return@DraggableOverlayContainer
                val hoveringDismiss = _isHoveringDismiss.value
                setDismissVisible(false)
                if (hoveringDismiss) {
                    closeAllWindows()
                }
                val snappedLeft = (host.params.x + host.rootView.width / 2f) < (screenWidthPx() / 2f)
                if (snappedLeft != _preferences.value.sidebarOnLeft) {
                    scope.launch { prefsRepo.setSidebarOnLeft(snappedLeft) }
                }
                snapOrbToPreferredEdge(host, snappedLeft, _preferences.value.reduceAnimations)
            },
            paramsProvider = { orbParams }
        ).apply {
            addView(composeView)
        }

        lifecycleOwner.attachToView(dragContainer)
        lifecycleOwner.start()
        val added = runCatching {
            windowManager.addView(dragContainer, orbParams)
        }.isSuccess
        if (!added) {
            lifecycleOwner.destroy()
            return
        }
        orbHost = HostedWindow(dragContainer, composeView, orbParams, lifecycleOwner)
        ensureDismissTargetCreated()
    }

    fun hideOrbAndAllWindows() {
        snapAnimator?.cancel()
        snapAnimator = null
        closeAllWindows()
        hideDockMenu()
        dismissHost?.let { host ->
            runCatching { windowManager.removeView(host.rootView) }
            host.lifecycleOwner.destroy()
        }
        dismissHost = null
        orbHost?.let { host ->
            runCatching { windowManager.removeView(host.rootView) }
            host.lifecycleOwner.destroy()
        }
        orbHost = null
    }

    private fun snapOrbToPreferredEdge(host: HostedWindow, onLeft: Boolean, reduceAnimations: Boolean) {
        snapAnimator?.cancel()
        val width = host.rootView.width.coerceAtLeast(dpToPx(24))
        val targetX = if (onLeft) 0 else (screenWidthPx() - width).coerceAtLeast(0)
        if (reduceAnimations) {
            host.params.x = targetX
            runCatching { windowManager.updateViewLayout(host.rootView, host.params) }
            return
        }
        snapAnimator = ValueAnimator.ofInt(host.params.x, targetX).apply {
            duration = 240L
            interpolator = OvershootInterpolator(1.04f)
            addUpdateListener { anim ->
                if (orbHost === host && host.rootView.isAttachedToWindow) {
                    host.params.x = anim.animatedValue as Int
                    runCatching { windowManager.updateViewLayout(host.rootView, host.params) }
                }
            }
            start()
        }
    }

    private fun ensureDismissTargetCreated() {
        if (dismissHost != null || !canDrawOverlaysSafe()) return

        val sizePx = dpToPx(96)
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dpToPx(34)
        }

        val lifecycleOwner = OverlayLifecycleOwner()
        val composeView = ComposeView(context).apply {
            lifecycleOwner.attachToView(this)
            setContent {
                GlassAppTheme {
                    val visible by _isDismissVisible.collectAsStateWithLifecycle()
                    val hovering by _isHoveringDismiss.collectAsStateWithLifecycle()
                    val activeWindows by _windows.collectAsStateWithLifecycle()
                    val prefs by _preferences.collectAsStateWithLifecycle()

                    DismissTargetZone(
                        visible = visible,
                        isHovering = hovering,
                        activeCount = activeWindows.size,
                        reduceAnimations = prefs.reduceAnimations
                    )
                }
            }
        }
        val rootContainer = FrameLayout(context).apply {
            visibility = View.GONE
            lifecycleOwner.attachToView(this)
            addView(composeView)
        }
        lifecycleOwner.start()
        val added = runCatching {
            windowManager.addView(rootContainer, params)
        }.isSuccess
        if (!added) {
            lifecycleOwner.destroy()
            return
        }
        dismissHost = HostedWindow(rootContainer, composeView, params, lifecycleOwner)
    }

    private fun updateDismissHoverState(centerX: Float, centerY: Float) {
        val targetCenterX = screenWidthPx() / 2f
        val targetCenterY = screenHeightPx() - dpToPx(82).toFloat()
        val hitRadius = dpToPx(76).toFloat()
        _isHoveringDismiss.value = OverlayMath.isInsideDismissTarget(
            dragCenterX = centerX,
            dragCenterY = centerY,
            targetCenterX = targetCenterX,
            targetCenterY = targetCenterY,
            hitRadiusPx = hitRadius
        )
    }

    fun toggleDockMenu() {
        if (_isDockMenuOpen.value) {
            hideDockMenu()
        } else {
            showDockMenu()
        }
    }

    private fun showDockMenu() {
        if (dockMenuHost != null || !canDrawOverlaysSafe()) return
        _isDockMenuOpen.value = true
        scope.launch { _installedApps.value = appsRepo.loadInstalledApps() }

        val onLeft = _preferences.value.sidebarOnLeft
        val widthPx = dpToPx(116).coerceAtMost((screenWidthPx() * 0.36f).roundToInt())
        val heightPx = (screenHeightPx() * 0.84f).roundToInt().coerceAtMost(screenHeightPx() - dpToPx(24))
        val useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && _preferences.value.enableWindowBlur
        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            overlayWindowType(),
            if (useBlur) baseFlags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND else baseFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (onLeft) Gravity.START else Gravity.END) or Gravity.CENTER_VERTICAL
            x = dpToPx(8)
            y = 0
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
            if (useBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blurBehindRadius = 24
            }
        }

        val lifecycleOwner = OverlayLifecycleOwner()
        val composeView = ComposeView(context).apply {
            lifecycleOwner.attachToView(this)
            setContent {
                GlassAppTheme {
                    val prefs by _preferences.collectAsStateWithLifecycle()
                    val apps by _installedApps.collectAsStateWithLifecycle()
                    val openCount by _windows.collectAsStateWithLifecycle()

                    FloatingEdgeSidebarDock(
                        prefs = prefs,
                        apps = apps,
                        openWindowCount = openCount.size,
                        onSearchFocusChanged = { focused ->
                            val host = dockMenuHost ?: return@FloatingEdgeSidebarDock
                            setWindowFocusable(host, focused)
                        },
                        onTogglePreferFreeform = {
                            scope.launch { prefsRepo.setPreferNativeFreeform(!prefs.preferNativeFreeform) }
                        },
                        onLaunchMiniApp = { miniApp ->
                            hideDockMenu()
                            openMiniApp(miniApp)
                        },
                        onLaunchInstalledApp = { app ->
                            val slotIndex = _windows.value.size
                            val forceFreeform = _preferences.value.preferNativeFreeform
                            hideDockMenu()
                            scope.launch { prefsRepo.recordRecentPackage(app.packageName) }
                            if (appsRepo.supportsFreeformWindows() || forceFreeform) {
                                val outcome = appsRepo.launchAppInFreeformOrAdjacent(
                                    packageName = app.packageName,
                                    slotIndex = slotIndex,
                                    forceFreeformMode = forceFreeform
                                )
                                if (outcome !is AppLaunchOutcome.LaunchedFreeform) {
                                    if (app.suggestedWebUrl != null) {
                                        openWebCompanion(app.label, app.packageName, app.suggestedWebUrl)
                                    } else {
                                        openAppPortal(app.label, app.packageName, null)
                                    }
                                }
                            } else if (app.suggestedWebUrl != null) {
                                openWebCompanion(app.label, app.packageName, app.suggestedWebUrl)
                            } else {
                                openAppPortal(app.label, app.packageName, null)
                            }
                        },
                        onCloseAllWindows = {
                            closeAllWindows()
                            hideDockMenu()
                        },
                        onDismiss = { hideDockMenu() }
                    )
                }
            }
        }

        val container = OutsideTouchAwareContainer(
            context = context,
            onOutsideTouch = { hideDockMenu() }
        ).apply {
            lifecycleOwner.attachToView(this)
            addView(composeView)
        }

        lifecycleOwner.start()
        val added = runCatching {
            windowManager.addView(container, params)
        }.isSuccess
        if (!added) {
            _isDockMenuOpen.value = false
            lifecycleOwner.destroy()
            return
        }
        dockMenuHost = HostedWindow(container, composeView, params, lifecycleOwner)
    }

    fun hideDockMenu() {
        _isDockMenuOpen.value = false
        dockMenuHost?.let { host ->
            runCatching { windowManager.removeView(host.rootView) }
            host.lifecycleOwner.destroy()
        }
        dockMenuHost = null
    }

    private fun setWindowFocusable(host: HostedWindow, focusable: Boolean) {
        val newFlags = if (focusable) {
            (host.params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()) or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        } else {
            host.params.flags or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }
        if (newFlags != host.params.flags) {
            host.params.flags = newFlags
            runCatching { windowManager.updateViewLayout(host.rootView, host.params) }
        }
    }

    private fun computeCascadedOriginPx(widthDp: Int, heightDp: Int, slotIndex: Int): Pair<Int, Int> {
        val wPx = dpToPx(widthDp)
        val hPx = dpToPx(heightDp)
        val screenW = screenWidthPx().coerceAtLeast(wPx + dpToPx(24))
        val screenH = screenHeightPx().coerceAtLeast(hPx + dpToPx(48))
        val isLandscape = screenW > screenH
        return if (isLandscape) {
            val yTop = dpToPx(18) + (slotIndex % 2) * dpToPx(14)
            val xPos = when (slotIndex % 3) {
                0 -> dpToPx(14)
                1 -> (screenW - wPx - dpToPx(18)).coerceAtLeast(dpToPx(14))
                else -> ((screenW - wPx) / 2).coerceAtLeast(dpToPx(14))
            }
            Pair(xPos, yTop)
        } else {
            val step = (slotIndex % 4) * dpToPx(18)
            val xPos = (dpToPx(18) + step).coerceAtMost((screenW - wPx - dpToPx(10)).coerceAtLeast(0))
            val yPos = (dpToPx(76) + step * 2).coerceAtMost((screenH - hPx - dpToPx(40)).coerceAtLeast(dpToPx(24)))
            Pair(xPos, yPos)
        }
    }

    fun openMiniApp(type: MiniAppType) {
        val allowMultiple = type == MiniAppType.BROWSER &&
            _windows.value.count { it.kind is WindowContentKind.MiniApp && it.kind.type == MiniAppType.BROWSER } < 4
        if (!allowMultiple) {
            val existing = _windows.value.find {
                it.kind is WindowContentKind.MiniApp && it.kind.type == type
            }
            if (existing != null) {
                restoreWindow(existing.id)
                return
            }
        }

        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val screenHeightDp = (screenHeightPx() / density).roundToInt()
        val screenWidthDp = (screenWidthPx() / density).roundToInt()
        val isLandscape = screenWidthDp > screenHeightDp
        val widthDp = if (isLandscape) type.defaultWidthDp.coerceAtMost((screenWidthDp * 0.44f).roundToInt().coerceAtLeast(220)) else type.defaultWidthDp
        val heightDp = if (isLandscape) type.defaultHeightDp.coerceAtMost((screenHeightDp * 0.80f).roundToInt().coerceAtLeast(195)) else type.defaultHeightDp
        val slot = _windows.value.size
        val (xPx, yPx) = computeCascadedOriginPx(widthDp, heightDp, slot)
        val spec = FloatingWindowSpec(
            id = "mini_${type.name}_${UUID.randomUUID().toString().take(6)}",
            title = type.title,
            kind = WindowContentKind.MiniApp(type),
            xPx = xPx,
            yPx = yPx,
            widthDp = widthDp,
            heightDp = heightDp,
            isMinimized = false,
            zOrder = ++zCounter
        )
        addAndAttachWindow(spec)
    }

    fun openWebCompanion(appLabel: String, packageName: String, url: String) {
        val existing = _windows.value.find {
            it.kind is WindowContentKind.WebCompanion && it.packageName == packageName
        }
        if (existing != null) {
            restoreWindow(existing.id)
            return
        }

        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val screenWidthDp = (screenWidthPx() / density).roundToInt()
        val screenHeightDp = (screenHeightPx() / density).roundToInt()
        val isLandscape = screenWidthDp > screenHeightDp
        val defaultWidthDp = if (isLandscape) {
            (screenWidthDp * 0.44f).roundToInt().coerceIn(250, 380)
        } else {
            (screenWidthDp * 0.86f).roundToInt().coerceIn(270, 410)
        }
        val defaultHeightDp = if (isLandscape) {
            (screenHeightDp * 0.80f).roundToInt().coerceIn(220, 340)
        } else {
            (screenHeightDp * 0.68f).roundToInt().coerceIn(380, 620)
        }
        val (xPx, yPx) = computeCascadedOriginPx(defaultWidthDp, defaultHeightDp, _windows.value.size)
        val spec = FloatingWindowSpec(
            id = "web_${packageName}_${UUID.randomUUID().toString().take(6)}",
            title = appLabel,
            kind = WindowContentKind.WebCompanion(appLabel, packageName, url),
            packageName = packageName,
            xPx = xPx,
            yPx = yPx,
            widthDp = defaultWidthDp,
            heightDp = defaultHeightDp,
            isMinimized = false,
            zOrder = ++zCounter
        )
        addAndAttachWindow(spec)
    }

    fun openAppPortal(appLabel: String, packageName: String, suggestedWebUrl: String?) {
        val existing = _windows.value.find {
            it.kind is WindowContentKind.AppPortal && it.packageName == packageName
        }
        if (existing != null) {
            restoreWindow(existing.id)
            return
        }

        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val screenWidthDp = (screenWidthPx() / density).roundToInt()
        val screenHeightDp = (screenHeightPx() / density).roundToInt()
        val isLandscape = screenWidthDp > screenHeightDp
        val widthDp = if (isLandscape) 292 else 296
        val heightDp = if (isLandscape) {
            (screenHeightDp * 0.80f).roundToInt().coerceIn(210, 310)
        } else {
            328
        }
        val (xPx, yPx) = computeCascadedOriginPx(widthDp, heightDp, _windows.value.size)
        val spec = FloatingWindowSpec(
            id = "portal_${packageName}_${UUID.randomUUID().toString().take(6)}",
            title = appLabel,
            kind = WindowContentKind.AppPortal(appLabel, packageName, suggestedWebUrl),
            packageName = packageName,
            xPx = xPx,
            yPx = yPx,
            widthDp = widthDp,
            heightDp = heightDp,
            isMinimized = false,
            zOrder = ++zCounter
        )
        addAndAttachWindow(spec)
    }

    fun openQuickReplyWindow(bubble: ChatBubbleMessage) {
        val existing = _windows.value.find {
            it.kind is WindowContentKind.QuickReply && it.kind.bubbleKey == bubble.key
        }
        if (existing != null) {
            restoreWindow(existing.id)
            return
        }

        val (xPx, yPx) = computeCascadedOriginPx(286, 250, _windows.value.size)
        val spec = FloatingWindowSpec(
            id = "reply_${UUID.randomUUID().toString().take(6)}",
            title = "Balas ${bubble.senderName}",
            kind = WindowContentKind.QuickReply(bubble.key),
            packageName = bubble.packageName,
            xPx = xPx,
            yPx = yPx,
            widthDp = 286,
            heightDp = 250,
            isMinimized = false,
            zOrder = ++zCounter
        )
        addAndAttachWindow(spec)
    }

    private fun addAndAttachWindow(spec: FloatingWindowSpec) {
        _windows.update { it + spec }
        attachWindowHost(spec)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachWindowHost(spec: FloatingWindowSpec) {
        if (floatingHosts.containsKey(spec.id) || !canDrawOverlaysSafe()) return

        val clamped = OverlayMath.clampWindowBounds(
            x = spec.xPx,
            y = spec.yPx,
            widthPx = dpToPx(spec.widthDp),
            heightPx = dpToPx(spec.heightDp),
            screenWidthPx = screenWidthPx(),
            screenHeightPx = screenHeightPx(),
            minWidthPx = dpToPx(200),
            minHeightPx = dpToPx(180),
            maxWidthPx = (screenWidthPx() * 0.96f).roundToInt(),
            maxHeightPx = (screenHeightPx() * 0.88f).roundToInt()
        )

        val useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && _preferences.value.enableWindowBlur
        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        val params = WindowManager.LayoutParams(
            clamped.width,
            clamped.height,
            overlayWindowType(),
            if (useBlur) baseFlags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND else baseFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = clamped.x
            y = clamped.y
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
            if (useBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blurBehindRadius = 28
            }
        }

        val lifecycleOwner = OverlayLifecycleOwner()
        val composeView = ComposeView(context).apply {
            lifecycleOwner.attachToView(this)
            setContent {
                GlassAppTheme {
                    val prefs by _preferences.collectAsStateWithLifecycle()
                    val allWindows by _windows.collectAsStateWithLifecycle()
                    val chatBubbles by GlassNotificationRepository.chatBubbles.collectAsStateWithLifecycle()
                    val hoveringDismiss by _isHoveringDismiss.collectAsStateWithLifecycle()
                    var isDraggingThis by remember { mutableStateOf(false) }

                    FloatingGlassWindowFrame(
                        title = spec.title,
                        glassOpacity = prefs.glassOpacity,
                        reduceAnimations = prefs.reduceAnimations,
                        isDraggingOverDismiss = isDraggingThis && hoveringDismiss,
                        onDragHeaderStart = {
                            isDraggingThis = true
                            setDismissVisible(true)
                            bringToFront(spec.id)
                            floatingHosts[spec.id]?.let { Pair(it.params.x, it.params.y) }
                        },
                        onDragHeaderTo = { targetX, targetY ->
                            val host = floatingHosts[spec.id] ?: return@FloatingGlassWindowFrame
                            val updated = OverlayMath.clampWindowBounds(
                                x = targetX,
                                y = targetY,
                                widthPx = host.params.width,
                                heightPx = host.params.height,
                                screenWidthPx = screenWidthPx(),
                                screenHeightPx = screenHeightPx(),
                                minWidthPx = dpToPx(200),
                                minHeightPx = dpToPx(180),
                                maxWidthPx = (screenWidthPx() * 0.96f).roundToInt(),
                                maxHeightPx = (screenHeightPx() * 0.88f).roundToInt(),
                                safeBottomPx = 0
                            )
                            host.params.x = updated.x
                            host.params.y = updated.y
                            runCatching { windowManager.updateViewLayout(host.rootView, host.params) }
                            updateDismissHoverState(
                                centerX = host.params.x + host.params.width / 2f,
                                centerY = host.params.y + host.params.height / 2f
                            )
                        },
                        onDragHeaderEnd = {
                            val shouldClose = isDraggingThis && _isHoveringDismiss.value
                            isDraggingThis = false
                            setDismissVisible(false)
                            if (shouldClose) {
                                closeWindow(spec.id)
                            }
                        },
                        onResizeCornerStart = {
                            floatingHosts[spec.id]?.let { Pair(it.params.width, it.params.height) }
                        },
                        onResizeCornerTo = { targetW, targetH ->
                            val host = floatingHosts[spec.id] ?: return@FloatingGlassWindowFrame
                            val updated = OverlayMath.clampWindowBounds(
                                x = host.params.x,
                                y = host.params.y,
                                widthPx = targetW,
                                heightPx = targetH,
                                screenWidthPx = screenWidthPx(),
                                screenHeightPx = screenHeightPx(),
                                minWidthPx = dpToPx(200),
                                minHeightPx = dpToPx(180),
                                maxWidthPx = (screenWidthPx() * 0.96f).roundToInt(),
                                maxHeightPx = (screenHeightPx() * 0.88f).roundToInt()
                            )
                            host.params.width = updated.width
                            host.params.height = updated.height
                            runCatching { windowManager.updateViewLayout(host.rootView, host.params) }
                        },
                        onMinimize = { minimizeWindow(spec.id) },
                        onClose = { closeWindow(spec.id) }
                    ) {
                        FloatingMiniAppRouter(
                            kind = spec.kind,
                            savedQuickNote = prefs.savedQuickNote,
                            activeWindowCount = allWindows.size,
                            chatBubbles = chatBubbles,
                            reduceAnimations = prefs.reduceAnimations,
                            supportsFreeformOs = appsRepo.supportsFreeformWindows(),
                            onSaveQuickNote = { note -> scope.launch { prefsRepo.saveQuickNote(note) } },
                            onRequestTextFocus = { needFocus ->
                                val host = floatingHosts[spec.id] ?: return@FloatingMiniAppRouter
                                setWindowFocusable(host, needFocus)
                            },
                            onLaunchNativeApp = { pkg, splitAdjacent ->
                                appsRepo.launchAppInFreeformOrAdjacent(
                                    packageName = pkg,
                                    forceSplitAdjacent = splitAdjacent,
                                    slotIndex = allWindows.size,
                                    forceFreeformMode = true
                                )
                            },
                            onOpenDeveloperMultiWindow = {
                                appsRepo.openDeveloperMultiWindowSettings()
                            },
                            onCloseWindow = { closeWindow(spec.id) }
                        )
                    }
                }
            }
        }

        val container = OutsideTouchAwareContainer(
            context = context,
            onOutsideTouch = {
                floatingHosts[spec.id]?.let { setWindowFocusable(it, false) }
            }
        ).apply {
            lifecycleOwner.attachToView(this)
            addView(composeView)
        }

        lifecycleOwner.start()
        val added = runCatching {
            windowManager.addView(container, params)
        }.isSuccess
        if (!added) {
            lifecycleOwner.destroy()
            _windows.update { list -> list.filterNot { it.id == spec.id } }
            return
        }
        floatingHosts[spec.id] = HostedWindow(container, composeView, params, lifecycleOwner)
    }

    private fun bringToFront(id: String) {
        if (floatingHosts.size <= 1) return
        val currentTop = _windows.value.filterNot { it.isMinimized }.maxByOrNull { it.zOrder }?.id
        if (currentTop == id) return

        val newZ = ++zCounter
        _windows.update { list -> list.map { if (it.id == id) it.copy(zOrder = newZ) else it } }
        val host = floatingHosts[id] ?: return
        host.rootView.post {
            if (floatingHosts[id] === host && host.rootView.isAttachedToWindow) {
                runCatching {
                    windowManager.removeViewImmediate(host.rootView)
                    windowManager.addView(host.rootView, host.params)
                }
            }
        }
    }

    fun minimizeWindow(id: String) {
        floatingHosts.remove(id)?.let { host ->
            runCatching { windowManager.removeView(host.rootView) }
            host.lifecycleOwner.destroy()
        }
        _windows.update { list ->
            list.map { if (it.id == id) it.copy(isMinimized = true) else it }
        }
    }

    fun restoreWindow(id: String) {
        var target: FloatingWindowSpec? = null
        _windows.update { list ->
            list.map {
                if (it.id == id) {
                    val restored = it.copy(isMinimized = false, zOrder = ++zCounter)
                    target = restored
                    restored
                } else {
                    it
                }
            }
        }
        target?.let {
            if (floatingHosts.containsKey(it.id)) {
                bringToFront(it.id)
            } else {
                attachWindowHost(it)
            }
        }
    }

    fun closeWindow(id: String) {
        floatingHosts.remove(id)?.let { host ->
            runCatching { windowManager.removeView(host.rootView) }
            host.lifecycleOwner.destroy()
        }
        _windows.update { list -> list.filterNot { it.id == id } }
    }

    fun closeAllWindows() {
        floatingHosts.values.toList().forEach { host ->
            runCatching { windowManager.removeView(host.rootView) }
            host.lifecycleOwner.destroy()
        }
        floatingHosts.clear()
        _windows.value = emptyList()
    }

    fun onConfigurationChanged() {
        val prefs = _preferences.value
        orbHost?.let { snapOrbToPreferredEdge(it, prefs.sidebarOnLeft, prefs.reduceAnimations) }
        floatingHosts.values.forEach { host ->
            val clamped = OverlayMath.clampWindowBounds(
                x = host.params.x,
                y = host.params.y,
                widthPx = host.params.width,
                heightPx = host.params.height,
                screenWidthPx = screenWidthPx(),
                screenHeightPx = screenHeightPx(),
                minWidthPx = dpToPx(200),
                minHeightPx = dpToPx(180),
                maxWidthPx = (screenWidthPx() * 0.96f).roundToInt(),
                maxHeightPx = (screenHeightPx() * 0.88f).roundToInt()
            )
            host.params.x = clamped.x
            host.params.y = clamped.y
            host.params.width = clamped.width
            host.params.height = clamped.height
            runCatching { windowManager.updateViewLayout(host.rootView, host.params) }
        }
    }

    fun destroy() {
        hideOrbAndAllWindows()
        scope.cancel()
    }
}

/**
 * Intercepts drags beyond touchSlop using hardware rawX/rawY while letting taps pass natively to Compose children.
 */
@SuppressLint("ViewConstructor")
private class DraggableOverlayContainer(
    context: Context,
    private val isOnLeftEdge: () -> Boolean,
    private val onSwipeInward: () -> Unit,
    private val onDragStart: () -> Unit,
    private val onDragDeltaFromStart: (startX: Int, startY: Int, totalDx: Float, totalDy: Float) -> Unit,
    private val onDragEnd: () -> Unit,
    private val paramsProvider: () -> WindowManager.LayoutParams
) : FrameLayout(context) {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.coerceAtLeast(6)
    private var downRawX = 0f
    private var downRawY = 0f
    private var startParamX = 0
    private var startParamY = 0
    private var isDragging = false
    private var swipeHandled = false

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = ev.rawX
                downRawY = ev.rawY
                val p = paramsProvider()
                startParamX = p.x
                startParamY = p.y
                isDragging = false
                swipeHandled = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.rawX - downRawX
                val dy = ev.rawY - downRawY
                val inwardSwipe = if (isOnLeftEdge()) dx > touchSlop else dx < -touchSlop
                if (!swipeHandled && !isDragging && inwardSwipe && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.15f) {
                    swipeHandled = true
                    onSwipeInward()
                    return true
                }
                if (!isDragging && !swipeHandled && hypot(dx, dy) > touchSlop) {
                    isDragging = true
                    onDragStart()
                    onDragDeltaFromStart(startParamX, startParamY, dx, dy)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                swipeHandled = false
            }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (swipeHandled) return true
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                val inwardSwipe = if (isOnLeftEdge()) dx > touchSlop else dx < -touchSlop
                if (!isDragging && inwardSwipe && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.15f) {
                    swipeHandled = true
                    onSwipeInward()
                    return true
                }
                if (!isDragging && hypot(dx, dy) > touchSlop) {
                    isDragging = true
                    onDragStart()
                }
                if (isDragging) {
                    onDragDeltaFromStart(startParamX, startParamY, dx, dy)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (swipeHandled) {
                    swipeHandled = false
                    return true
                }
                if (isDragging) {
                    isDragging = false
                    onDragEnd()
                    return true
                }
            }
        }
        return super.onTouchEvent(event)
    }
}

@SuppressLint("ViewConstructor")
private class OutsideTouchAwareContainer(
    context: Context,
    private val onOutsideTouch: () -> Unit
) : FrameLayout(context) {

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onOutsideTouch()
            return false
        }
        return super.dispatchTouchEvent(ev)
    }
}

@Composable
private fun EdgeGlassHandleOverlay(
    prefs: OverlayPreferences,
    minimizedWindows: List<FloatingWindowSpec>,
    chatBubbles: List<ChatBubbleMessage>,
    onTapHandle: () -> Unit,
    onTapMinimizedWindow: (String) -> Unit,
    onTapChatBubble: (ChatBubbleMessage) -> Unit
) {
    Column(
        modifier = Modifier.padding(vertical = 4.dp),
        horizontalAlignment = if (prefs.sidebarOnLeft) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sleek translucent Liquid Glass edge bar with spring squish + bubble/star burst
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(92.dp)
                .liquidGlassPressClickable(
                    reduceAnimations = prefs.reduceAnimations,
                    pressedScale = 0.88f,
                    burstCount = 8,
                    onClick = onTapHandle
                ),
            contentAlignment = if (prefs.sidebarOnLeft) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .width(7.dp)
                    .height(82.dp),
                shape = CircleShape,
                glassOpacity = 0.24f,
                tintColor = PrismCyan,
                rimWidth = 1.4.dp,
                elevation = 10.dp,
                reduceAnimations = prefs.reduceAnimations,
                enableTouchParticles = false
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CrystalWhite.copy(alpha = 0.22f))
                )
            }
        }

        minimizedWindows.take(4).forEach { win ->
            LiquidGlassCapsule(
                onClick = { onTapMinimizedWindow(win.id) },
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(46.dp),
                reduceAnimations = prefs.reduceAnimations,
                glassOpacity = 0.22f,
                tintColor = PrismCyan,
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = iconForWindowKind(win.kind),
                    contentDescription = "Pulihkan ${win.title}",
                    tint = DeepRefractionTeal,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        chatBubbles.take(3).forEach { bubble ->
            Box(
                modifier = Modifier.padding(horizontal = 4.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                LiquidGlassCapsule(
                    onClick = { onTapChatBubble(bubble) },
                    modifier = Modifier.size(46.dp),
                    reduceAnimations = prefs.reduceAnimations,
                    glassOpacity = 0.26f,
                    tintColor = CrystalWhite,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = bubble.senderName.take(2).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepRefractionTeal
                    )
                }
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(CoralDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bubble.unreadCount.coerceAtMost(99).toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DismissTargetZone(
    visible: Boolean,
    isHovering: Boolean,
    activeCount: Int,
    reduceAnimations: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (isHovering) 1.26f else 1f,
        animationSpec = if (reduceAnimations) snap() else spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dismiss_scale"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = visible,
            enter = if (reduceAnimations) fadeIn() else fadeIn() + scaleIn(initialScale = 0.7f),
            exit = if (reduceAnimations) fadeOut() else fadeOut() + scaleOut(targetScale = 0.7f)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                    shape = CircleShape,
                    glassOpacity = if (isHovering) 0.88f else 0.62f,
                    tintColor = if (isHovering) CoralDismiss else CrystalIceTint,
                    elevation = 12.dp,
                    reduceAnimations = reduceAnimations
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup jendela",
                            tint = if (isHovering) Color.White else InkSlate,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                if (activeCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(CoralDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeCount.toString(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingEdgeSidebarDock(
    prefs: OverlayPreferences,
    apps: List<InstalledAppInfo>,
    openWindowCount: Int,
    onSearchFocusChanged: (Boolean) -> Unit,
    onTogglePreferFreeform: () -> Unit,
    onLaunchMiniApp: (MiniAppType) -> Unit,
    onLaunchInstalledApp: (InstalledAppInfo) -> Unit,
    onCloseAllWindows: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        shown = true
    }

    val filteredApps = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    AnimatedVisibility(
        visible = shown,
        enter = if (prefs.reduceAnimations) {
            fadeIn()
        } else {
            fadeIn() + slideInHorizontally(
                initialOffsetX = { if (prefs.sidebarOnLeft) -it else it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        },
        exit = fadeOut() + slideOutHorizontally(targetOffsetX = { if (prefs.sidebarOnLeft) -it else it })
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(30.dp),
            glassOpacity = prefs.glassOpacity.coerceIn(0.12f, 0.64f),
            tintColor = CrystalIceTint,
            elevation = 16.dp,
            reduceAnimations = prefs.reduceAnimations,
            enableTouchParticles = true,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconButton(
                        onClick = {
                            showSearch = !showSearch
                            if (!showSearch) {
                                query = ""
                                onSearchFocusChanged(false)
                            }
                        },
                        sizeDp = 36.dp,
                        reduceAnimations = prefs.reduceAnimations,
                        tintColor = if (showSearch) CrystalAquaGlow else CrystalWhite
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Cari aplikasi",
                            tint = if (showSearch) DeepRefractionTeal else InkSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    LiquidGlassIconButton(
                        onClick = onDismiss,
                        sizeDp = 36.dp,
                        reduceAnimations = prefs.reduceAnimations
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Tutup bilah sisi",
                            tint = InkSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                LiquidGlassCapsule(
                    onClick = onTogglePreferFreeform,
                    reduceAnimations = prefs.reduceAnimations,
                    tintColor = if (prefs.preferNativeFreeform) CrystalAquaGlow else CrystalWhite,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (prefs.preferNativeFreeform) "Mode: Freeform" else "Mode: Kaca",
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 10.sp,
                        color = DeepRefractionTeal,
                        maxLines = 1
                    )
                }

                if (openWindowCount > 0) {
                    LiquidGlassCapsule(
                        onClick = onCloseAllWindows,
                        reduceAnimations = prefs.reduceAnimations,
                        tintColor = CoralDismiss.copy(alpha = 0.25f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "Tutup ($openWindowCount)",
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 10.sp,
                            color = CoralDismiss
                        )
                    }
                }

                if (showSearch) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        if (event.changes.any { it.pressed }) {
                                            onSearchFocusChanged(true)
                                        }
                                    }
                                }
                            },
                        shape = CircleShape,
                        glassOpacity = 0.72f,
                        elevation = 0.dp,
                        reduceAnimations = prefs.reduceAnimations,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                color = InkSlate
                            ),
                            cursorBrush = SolidColor(GlacierCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    onSearchFocusChanged(focusState.isFocused)
                                },
                            decorationBox = { inner ->
                                if (query.isEmpty()) {
                                    Text("Cari…", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                }
                                inner()
                            }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(MiniAppType.entries, key = { "mini_${it.name}" }) { miniApp ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .liquidGlassPressClickable(
                                    reduceAnimations = prefs.reduceAnimations,
                                    pressedScale = 0.89f,
                                    burstCount = 10,
                                    onClick = { onLaunchMiniApp(miniApp) }
                                )
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(CrystalWhite.copy(alpha = 0.28f))
                                    .border(1.2.dp, CrystalWhite.copy(alpha = 0.90f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    iconForMiniApp(miniApp),
                                    contentDescription = miniApp.title,
                                    tint = DeepRefractionTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = miniApp.title,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    shadow = androidx.compose.ui.graphics.Shadow(
                                        color = Color(0xE0FFFFFF),
                                        offset = Offset.Zero,
                                        blurRadius = 6f
                                    )
                                ),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    item(key = "sidebar_divider") {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            color = CrystalWhite.copy(alpha = 0.65f)
                        )
                    }

                    items(filteredApps, key = { it.packageName }) { app ->
                        AppOrbTile(
                            app = app,
                            reduceAnimations = prefs.reduceAnimations,
                            onClick = { onLaunchInstalledApp(app) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppOrbTile(
    app: InstalledAppInfo,
    reduceAnimations: Boolean = false,
    onClick: () -> Unit
) {
    val bitmap = app.iconBitmap ?: remember(app.packageName) { app.icon?.toImageBitmapOrNull() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .liquidGlassPressClickable(
                reduceAnimations = reduceAnimations,
                pressedScale = 0.89f,
                burstCount = 10,
                onClick = onClick
            )
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = app.label,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(GlacierCyan.copy(alpha = 0.30f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.label.take(2).uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = DeepRefractionTeal
                )
            }
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodySmall.copy(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color(0xE0FFFFFF),
                    offset = Offset.Zero,
                    blurRadius = 6f
                )
            ),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun FloatingGlassWindowFrame(
    title: String,
    glassOpacity: Float,
    reduceAnimations: Boolean,
    isDraggingOverDismiss: Boolean,
    onDragHeaderStart: () -> Pair<Int, Int>?,
    onDragHeaderTo: (Int, Int) -> Unit,
    onDragHeaderEnd: () -> Unit,
    onResizeCornerStart: () -> Pair<Int, Int>?,
    onResizeCornerTo: (Int, Int) -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val dragScale by animateFloatAsState(
        targetValue = if (isDraggingOverDismiss) 0.86f else 1f,
        animationSpec = if (reduceAnimations) snap() else spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "window_dismiss_preview"
    )
    var isResizing by remember { mutableStateOf(false) }

    var headerDownRawX by remember { mutableStateOf(0f) }
    var headerDownRawY by remember { mutableStateOf(0f) }
    var headerStartPos by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    var resizeDownRawX by remember { mutableStateOf(0f) }
    var resizeDownRawY by remember { mutableStateOf(0f) }
    var resizeStartSize by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
                alpha = if (isDraggingOverDismiss) 0.65f else 1f
            }
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            glassOpacity = (glassOpacity + 0.10f).coerceIn(0.16f, 0.72f),
            tintColor = if (isResizing) CrystalAquaGlow else CrystalIceTint,
            rimWidth = if (isResizing) 2.dp else 1.4.dp,
            elevation = 16.dp,
            reduceAnimations = reduceAnimations,
            enableTouchParticles = false,
            contentPadding = PaddingValues(0.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Sleek minimal top handle bar using rawX/rawY for jitter-free WindowManager dragging
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(CrystalWhite.copy(alpha = 0.42f))
                        .liquidGlassTouchParticles(reduceAnimations = reduceAnimations, burstCount = 6)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Drag region covers title + center pill while leaving right buttons clickable
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .pointerInteropFilter { event ->
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN -> {
                                        headerDownRawX = event.rawX
                                        headerDownRawY = event.rawY
                                        headerStartPos = onDragHeaderStart()
                                        true
                                    }
                                    MotionEvent.ACTION_MOVE -> {
                                        val start = headerStartPos
                                        if (start != null) {
                                            val targetX = start.first + (event.rawX - headerDownRawX).roundToInt()
                                            val targetY = start.second + (event.rawY - headerDownRawY).roundToInt()
                                            onDragHeaderTo(targetX, targetY)
                                        }
                                        true
                                    }
                                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                        headerStartPos = null
                                        onDragHeaderEnd()
                                        true
                                    }
                                    else -> false
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = InkSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 4.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(InkSlate.copy(alpha = 0.25f))
                        )
                        Spacer(modifier = Modifier.weight(0.35f))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassIconButton(
                            onClick = onMinimize,
                            sizeDp = 28.dp,
                            reduceAnimations = reduceAnimations
                        ) {
                            Icon(Icons.Default.Minimize, contentDescription = "Perkecil ke gelembung", tint = InkSlate, modifier = Modifier.size(14.dp))
                        }
                        LiquidGlassIconButton(
                            onClick = onClose,
                            sizeDp = 28.dp,
                            reduceAnimations = reduceAnimations
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup jendela", tint = InkSlate, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                ) {
                    content()
                }
            }
        }

        // Bottom-Right Corner Resize Grip using rawX/rawY
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(30.dp)
                .pointerInteropFilter { event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            isResizing = true
                            resizeDownRawX = event.rawX
                            resizeDownRawY = event.rawY
                            resizeStartSize = onResizeCornerStart()
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val start = resizeStartSize
                            if (start != null) {
                                val targetW = start.first + (event.rawX - resizeDownRawX).roundToInt()
                                val targetH = start.second + (event.rawY - resizeDownRawY).roundToInt()
                                onResizeCornerTo(targetW, targetH)
                            }
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            isResizing = false
                            resizeStartSize = null
                            true
                        }
                        else -> false
                    }
                }
                .drawBehind {
                    val strokeColor = if (isResizing) GlacierCyan else DeepRefractionTeal.copy(alpha = 0.65f)
                    val pad = 7.dp.toPx()
                    val len = 10.dp.toPx()
                    drawLine(
                        color = strokeColor,
                        start = Offset(size.width - pad - len, size.height - pad),
                        end = Offset(size.width - pad, size.height - pad),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = strokeColor,
                        start = Offset(size.width - pad, size.height - pad - len),
                        end = Offset(size.width - pad, size.height - pad),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
        )
    }
}

private fun iconForMiniApp(type: MiniAppType) = when (type) {
    MiniAppType.NOTES -> Icons.Default.EditNote
    MiniAppType.BROWSER -> Icons.Default.Language
    MiniAppType.CALCULATOR -> Icons.Default.Calculate
    MiniAppType.STOPWATCH -> Icons.Default.Timer
    MiniAppType.CLIPBOARD -> Icons.Default.ContentPaste
    MiniAppType.SYSTEM_MONITOR -> Icons.Default.Memory
}

private fun iconForWindowKind(kind: WindowContentKind) = when (kind) {
    is WindowContentKind.MiniApp -> iconForMiniApp(kind.type)
    is WindowContentKind.WebCompanion -> Icons.Default.Language
    is WindowContentKind.AppPortal -> Icons.Default.Apps
    is WindowContentKind.QuickReply -> Icons.Default.ChatBubble
}

fun Drawable.toImageBitmapOrNull(): androidx.compose.ui.graphics.ImageBitmap? {
    return runCatching {
        if (this is BitmapDrawable && this.bitmap != null && !this.bitmap.isRecycled) {
            val source = this.bitmap
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE) {
                return source.copy(Bitmap.Config.ARGB_8888, false).asImageBitmap()
            }
            return source.asImageBitmap()
        }
        val w = intrinsicWidth.coerceIn(64, 144)
        val h = intrinsicHeight.coerceIn(64, 144)
        val bmp = createBitmap(w, h)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()
}
