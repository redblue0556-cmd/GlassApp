package com.glassapp.overlay.overlay

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.view.MotionEvent
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.glassapp.overlay.data.ChatBubbleMessage
import com.glassapp.overlay.data.MiniAppType
import com.glassapp.overlay.data.WindowContentKind
import com.glassapp.overlay.notifications.GlassNotificationRepository
import com.glassapp.overlay.ui.theme.CrystalAquaGlow
import com.glassapp.overlay.ui.theme.CrystalWhite
import com.glassapp.overlay.ui.theme.DeepRefractionTeal
import com.glassapp.overlay.ui.theme.EmeraldReady
import com.glassapp.overlay.ui.theme.GlacierCyan
import com.glassapp.overlay.ui.theme.InkMuted
import com.glassapp.overlay.ui.theme.InkSlate
import com.glassapp.overlay.ui.theme.JetBrainsMonoFontFamily
import com.glassapp.overlay.ui.theme.LiquidGlassCapsule
import com.glassapp.overlay.ui.theme.LiquidGlassIconButton
import com.glassapp.overlay.ui.theme.LiquidGlassSurface
import com.glassapp.overlay.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun FloatingMiniAppRouter(
    kind: WindowContentKind,
    savedQuickNote: String,
    activeWindowCount: Int,
    chatBubbles: List<ChatBubbleMessage>,
    reduceAnimations: Boolean,
    supportsFreeformOs: Boolean = false,
    onSaveQuickNote: (String) -> Unit,
    onRequestTextFocus: (Boolean) -> Unit,
    onLaunchNativeApp: (packageName: String, splitAdjacent: Boolean) -> Unit,
    onOpenDeveloperMultiWindow: () -> Unit = {},
    onCloseWindow: () -> Unit
) {
    when (kind) {
        is WindowContentKind.MiniApp -> when (kind.type) {
            MiniAppType.BROWSER -> WebBrowserMiniApp(
                initialUrl = "https://www.google.com",
                showAddressBar = true,
                reduceAnimations = reduceAnimations,
                onRequestTextFocus = onRequestTextFocus
            )
            else -> Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                when (kind.type) {
                    MiniAppType.NOTES -> QuickNotesMiniApp(
                        initialNote = savedQuickNote,
                        reduceAnimations = reduceAnimations,
                        onSaveNote = onSaveQuickNote,
                        onRequestTextFocus = onRequestTextFocus
                    )
                    MiniAppType.CALCULATOR -> CalculatorMiniApp(reduceAnimations = reduceAnimations)
                    MiniAppType.STOPWATCH -> StopwatchMiniApp(reduceAnimations = reduceAnimations)
                    MiniAppType.CLIPBOARD -> ClipboardMiniApp(reduceAnimations = reduceAnimations)
                    MiniAppType.SYSTEM_MONITOR -> SystemMonitorMiniApp(activeWindowCount = activeWindowCount)
                    MiniAppType.BROWSER -> Unit
                }
            }
        }
        is WindowContentKind.WebCompanion -> WebBrowserMiniApp(
            initialUrl = kind.initialUrl,
            showAddressBar = false,
            reduceAnimations = reduceAnimations,
            onRequestTextFocus = onRequestTextFocus
        )
        is WindowContentKind.AppPortal -> AppPortalMiniApp(
            appLabel = kind.appLabel,
            packageName = kind.packageName,
            suggestedWebUrl = kind.suggestedWebUrl,
            reduceAnimations = reduceAnimations,
            supportsFreeformOs = supportsFreeformOs,
            onRequestTextFocus = onRequestTextFocus,
            onLaunchNativeApp = onLaunchNativeApp,
            onOpenDeveloperMultiWindow = onOpenDeveloperMultiWindow
        )
        is WindowContentKind.QuickReply -> Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            QuickReplyMiniApp(
                bubbleKey = kind.bubbleKey,
                chatBubbles = chatBubbles,
                reduceAnimations = reduceAnimations,
                onRequestTextFocus = onRequestTextFocus,
                onCloseWindow = onCloseWindow
            )
        }
    }
}

@Composable
private fun AppPortalMiniApp(
    appLabel: String,
    packageName: String,
    suggestedWebUrl: String?,
    reduceAnimations: Boolean,
    supportsFreeformOs: Boolean,
    onRequestTextFocus: (Boolean) -> Unit,
    onLaunchNativeApp: (packageName: String, splitAdjacent: Boolean) -> Unit,
    onOpenDeveloperMultiWindow: () -> Unit
) {
    val context = LocalContext.current
    var embeddedWebMode by remember(packageName) { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val appIconBitmap = remember(packageName) {
        runCatching {
            context.packageManager.getApplicationIcon(packageName).toImageBitmapOrNull()
        }.getOrNull()
    }

    if (embeddedWebMode) {
        val targetUrl = suggestedWebUrl
            ?: "https://www.google.com/search?q=${Uri.encode("$appLabel web app")}"
        WebBrowserMiniApp(
            initialUrl = targetUrl,
            showAddressBar = true,
            reduceAnimations = reduceAnimations,
            onRequestTextFocus = onRequestTextFocus
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            glassOpacity = 0.28f,
            elevation = 0.dp,
            reduceAnimations = reduceAnimations,
            contentPadding = PaddingValues(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = appLabel,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = packageName,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LiquidGlassCapsule(
            onClick = { onLaunchNativeApp(packageName, false) },
            modifier = Modifier.fillMaxWidth(),
            reduceAnimations = reduceAnimations,
            tintColor = CrystalAquaGlow,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Buka Freeform OS",
                    tint = DeepRefractionTeal,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Luncurkan Freeform OS",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LiquidGlassCapsule(
            onClick = { onLaunchNativeApp(packageName, true) },
            modifier = Modifier.fillMaxWidth(),
            reduceAnimations = reduceAnimations,
            tintColor = CrystalWhite,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Splitscreen,
                    contentDescription = "Buka Berdampingan",
                    tint = DeepRefractionTeal,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Buka Berdampingan (Split)",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LiquidGlassCapsule(
            onClick = { embeddedWebMode = true },
            modifier = Modifier.fillMaxWidth(),
            reduceAnimations = reduceAnimations,
            tintColor = CrystalAquaGlow.copy(alpha = 0.72f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Language,
                    contentDescription = "Mode Web Mengambang",
                    tint = DeepRefractionTeal,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Buka Versi Web di Jendela Ini",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!supportsFreeformOs) {
            LiquidGlassCapsule(
                onClick = onOpenDeveloperMultiWindow,
                modifier = Modifier.fillMaxWidth(),
                reduceAnimations = reduceAnimations,
                glassOpacity = 0.24f,
                tintColor = CrystalWhite,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Aktifkan Multi-Jendela di Opsi Pengembang",
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 11.sp,
                    color = DeepRefractionTeal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = if (supportsFreeformOs) {
                "Freeform OS aktif. Anda dapat membuka beberapa jendela/aplikasi secara bersamaan."
            } else {
                "Aktifkan \"Jendela bentuk bebas\" & \"Paksa aktivitas dapat diubah ukurannya\" di Opsi Pengembang untuk multi-game/app native."
            },
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            color = InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
        )
    }
}

@Composable
private fun QuickNotesMiniApp(
    initialNote: String,
    reduceAnimations: Boolean,
    onSaveNote: (String) -> Unit,
    onRequestTextFocus: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var text by remember(initialNote) { mutableStateOf(initialNote) }

    LaunchedEffect(text) {
        delay(250)
        onSaveNote(text)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                onRequestTextFocus(true)
                            }
                        }
                    }
                },
            shape = RoundedCornerShape(16.dp),
            glassOpacity = 0.32f,
            elevation = 0.dp,
            reduceAnimations = reduceAnimations,
            contentPadding = PaddingValues(12.dp)
        ) {
            BasicTextField(
                value = text,
                onValueChange = {
                    onRequestTextFocus(true)
                    text = it
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("mini_notes_input"),
                textStyle = TextStyle(
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = InkSlate
                ),
                cursorBrush = SolidColor(GlacierCyan),
                decorationBox = { inner ->
                    if (text.isEmpty()) {
                        Text(
                            text = "Ketik catatan cepat di sini…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                    inner()
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassCapsule(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("glass_note", text))
                },
                modifier = Modifier.weight(1f),
                reduceAnimations = reduceAnimations,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Salin catatan", tint = DeepRefractionTeal, modifier = Modifier.size(16.dp))
                    Text("Salin", style = MaterialTheme.typography.labelMedium, color = InkSlate)
                }
            }
            LiquidGlassCapsule(
                onClick = {
                    text = ""
                    onSaveNote("")
                },
                reduceAnimations = reduceAnimations,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus catatan", tint = InkMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebBrowserMiniApp(
    initialUrl: String,
    showAddressBar: Boolean = true,
    reduceAnimations: Boolean,
    onRequestTextFocus: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var activeUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = if (showAddressBar) Arrangement.spacedBy(6.dp) else Arrangement.Top
    ) {
        if (showAddressBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LiquidGlassIconButton(
                    onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() },
                    sizeDp = 34.dp,
                    reduceAnimations = reduceAnimations
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = InkSlate, modifier = Modifier.size(16.dp))
                }

                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.any { it.pressed }) {
                                        onRequestTextFocus(true)
                                    }
                                }
                            }
                        },
                    shape = CircleShape,
                    glassOpacity = 0.65f,
                    elevation = 0.dp,
                    reduceAnimations = reduceAnimations,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    BasicTextField(
                        value = urlInput,
                        onValueChange = {
                            onRequestTextFocus(true)
                            urlInput = it
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = InkSlate
                        ),
                        cursorBrush = SolidColor(GlacierCyan),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                LiquidGlassCapsule(
                    onClick = {
                        onRequestTextFocus(false)
                        val formatted = if (urlInput.startsWith("http://") || urlInput.startsWith("https://")) {
                            urlInput
                        } else if (urlInput.contains(".")) {
                            "https://$urlInput"
                        } else {
                            "https://www.google.com/search?q=${Uri.encode(urlInput)}"
                        }
                        activeUrl = formatted
                        webViewRef?.loadUrl(formatted)
                    },
                    reduceAnimations = reduceAnimations,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Language, contentDescription = "Buka URL", tint = DeepRefractionTeal, modifier = Modifier.size(15.dp))
                }

                LiquidGlassIconButton(
                    onClick = { webViewRef?.reload() },
                    sizeDp = 34.dp,
                    reduceAnimations = reduceAnimations
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Muat ulang", tint = InkSlate, modifier = Modifier.size(16.dp))
                }

                LiquidGlassIconButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, activeUrl.toUri()).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    },
                    sizeDp = 34.dp,
                    reduceAnimations = reduceAnimations
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Buka di browser penuh", tint = DeepRefractionTeal, modifier = Modifier.size(16.dp))
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CrystalWhite)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        settings.mediaPlaybackRequiresUserGesture = false
                        isFocusable = true
                        isFocusableInTouchMode = true
                        setOnTouchListener { v, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    onRequestTextFocus(true)
                                    v.requestFocusFromTouch()
                                }
                                MotionEvent.ACTION_UP -> v.performClick()
                            }
                            false
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) {
                                    urlInput = url
                                    activeUrl = url
                                }
                            }
                        }
                        webChromeClient = WebChromeClient()
                        loadUrl(activeUrl)
                        webViewRef = this
                    }
                }
            )
        }
    }
}

@Composable
private fun CalculatorMiniApp(reduceAnimations: Boolean) {
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }

    val buttons = remember {
        listOf(
            listOf("C", "(", ")", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "⌫", "=")
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            glassOpacity = 0.32f,
            elevation = 0.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expression.ifEmpty { "0" },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = result,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    color = InkSlate,
                    maxLines = 1
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            buttons.forEach { row ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { token ->
                        val isAction = token in listOf("C", "÷", "×", "-", "+", "=")
                        LiquidGlassCapsule(
                            onClick = {
                                when (token) {
                                    "C" -> {
                                        expression = ""
                                        result = "0"
                                    }
                                    "⌫" -> {
                                        if (expression.isNotEmpty()) {
                                            expression = expression.dropLast(1)
                                            result = if (expression.isEmpty()) "0" else OverlayMath.evaluateCalculatorExpression(expression)
                                        }
                                    }
                                    "=" -> {
                                        result = OverlayMath.evaluateCalculatorExpression(expression)
                                        if (result != "Error") expression = result
                                    }
                                    else -> {
                                        expression += token
                                        val preview = OverlayMath.evaluateCalculatorExpression(expression)
                                        if (preview != "Error") result = preview
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            reduceAnimations = reduceAnimations,
                            glassOpacity = if (token == "=") 0.78f else 0.52f,
                            tintColor = if (token == "=") CrystalAquaGlow else CrystalWhite,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(2.dp)
                        ) {
                            Text(
                                text = token,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = if (isAction) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp,
                                color = if (token == "=") DeepRefractionTeal else InkSlate
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StopwatchMiniApp(reduceAnimations: Boolean) {
    var running by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<Long>() }

    LaunchedEffect(running) {
        var lastTick = System.currentTimeMillis()
        while (running) {
            delay(50L)
            val now = System.currentTimeMillis()
            elapsedMs += (now - lastTick)
            lastTick = now
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            glassOpacity = 0.32f,
            elevation = 0.dp,
            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp)
        ) {
            val mins = (elapsedMs / 60000L)
            val secs = (elapsedMs / 1000L) % 60L
            val tenths = (elapsedMs / 100L) % 10L
            Text(
                text = String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 30.sp,
                color = InkSlate,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassCapsule(
                onClick = { running = !running },
                modifier = Modifier.weight(1f),
                reduceAnimations = reduceAnimations,
                tintColor = if (running) CrystalWhite else CrystalAquaGlow,
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        if (running) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (running) "Jeda" else "Mulai",
                        tint = DeepRefractionTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(if (running) "Jeda" else "Mulai", style = MaterialTheme.typography.labelLarge, color = InkSlate)
                }
            }

            LiquidGlassCapsule(
                onClick = {
                    if (running) {
                        laps.add(0, elapsedMs)
                    } else {
                        elapsedMs = 0L
                        laps.clear()
                    }
                },
                reduceAnimations = reduceAnimations,
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp)
            ) {
                Icon(
                    if (running) Icons.Default.Flag else Icons.Default.RestartAlt,
                    contentDescription = if (running) "Lap" else "Reset",
                    tint = InkSlate,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(laps) { index, lapMs ->
                val mins = lapMs / 60000L
                val secs = (lapMs / 1000L) % 60L
                val tenths = (lapMs / 100L) % 10L
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CrystalWhite.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Lap ${laps.size - index}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    Text(
                        String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = InkSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun ClipboardMiniApp(reduceAnimations: Boolean) {
    val context = LocalContext.current
    val cm = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    val clips = remember { mutableStateListOf<String>() }

    fun captureCurrentClip() {
        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
        if (!text.isNullOrEmpty() && !clips.contains(text)) {
            clips.add(0, text)
        }
    }

    LaunchedEffect(Unit) {
        captureCurrentClip()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiquidGlassCapsule(
            onClick = { captureCurrentClip() },
            modifier = Modifier.fillMaxWidth(),
            reduceAnimations = reduceAnimations,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = "Segarkan clipboard", tint = DeepRefractionTeal, modifier = Modifier.size(16.dp))
                Text("Ambil Teks Clipboard Terbaru", style = MaterialTheme.typography.labelMedium, color = InkSlate)
            }
        }

        if (clips.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Belum ada teks tersalin.", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(clips) { item ->
                    LiquidGlassCapsule(
                        onClick = {
                            cm.setPrimaryClip(ClipData.newPlainText("glass_clip", item))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        reduceAnimations = reduceAnimations,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSlate,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.ContentCopy, contentDescription = "Salin ulang", tint = DeepRefractionTeal, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemMonitorMiniApp(activeWindowCount: Int) {
    val context = LocalContext.current
    var usedMb by remember { mutableLongStateOf(0L) }
    var totalMb by remember { mutableLongStateOf(1L) }
    var batteryPct by remember { mutableStateOf(100) }

    LaunchedEffect(Unit) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        while (true) {
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
            val availMb = memInfo.availMem / (1024L * 1024L)
            usedMb = (totalMb - availMb).coerceAtLeast(0L)
            batteryPct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
            delay(1500L)
        }
    }

    val memRatio = (usedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            glassOpacity = 0.56f,
            elevation = 0.dp,
            contentPadding = PaddingValues(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = DeepRefractionTeal, modifier = Modifier.size(16.dp))
                        Text("Memori RAM", style = MaterialTheme.typography.titleSmall, color = InkSlate)
                    }
                    Text(
                        "${usedMb} / ${totalMb} MB",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = InkMuted
                    )
                }
                LinearProgressIndicator(
                    progress = { memRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = GlacierCyan,
                    trackColor = CrystalWhite.copy(alpha = 0.55f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassSurface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                glassOpacity = 0.54f,
                elevation = 0.dp,
                contentPadding = PaddingValues(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(16.dp))
                    Text("$batteryPct%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = InkSlate)
                    Text("Baterai", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }

            LiquidGlassSurface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                glassOpacity = 0.54f,
                elevation = 0.dp,
                contentPadding = PaddingValues(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("$activeWindowCount", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = DeepRefractionTeal)
                    Text("Jendela Aktif", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }
        }

        Text(
            text = "Tips: Gunakan mini-app ringan saat bermain game berat agar FPS dan suhu perangkat tetap stabil.",
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
        )
    }
}

@Composable
private fun QuickReplyMiniApp(
    bubbleKey: String,
    chatBubbles: List<ChatBubbleMessage>,
    reduceAnimations: Boolean,
    onRequestTextFocus: (Boolean) -> Unit,
    onCloseWindow: () -> Unit
) {
    val context = LocalContext.current
    val bubble = chatBubbles.find { it.key == bubbleKey }
    var replyText by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }

    if (bubble == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Notifikasi sudah dibalas atau ditutup.", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                LiquidGlassCapsule(onClick = onCloseWindow, reduceAnimations = reduceAnimations) {
                    Text("Tutup", style = MaterialTheme.typography.labelMedium, color = InkSlate)
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            glassOpacity = 0.60f,
            elevation = 0.dp,
            contentPadding = PaddingValues(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${bubble.senderName} • ${bubble.appName}", style = MaterialTheme.typography.titleSmall, color = DeepRefractionTeal)
                Text(bubble.messageText.ifBlank { "Pesan baru masuk" }, style = MaterialTheme.typography.bodyMedium, color = InkSlate)
            }
        }

        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                onRequestTextFocus(true)
                            }
                        }
                    }
                },
            shape = RoundedCornerShape(16.dp),
            glassOpacity = 0.65f,
            elevation = 0.dp,
            contentPadding = PaddingValues(12.dp)
        ) {
            BasicTextField(
                value = replyText,
                onValueChange = {
                    onRequestTextFocus(true)
                    replyText = it
                },
                textStyle = TextStyle(
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.sp,
                    color = InkSlate
                ),
                cursorBrush = SolidColor(GlacierCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                decorationBox = { inner ->
                    if (replyText.isEmpty()) {
                        Text("Tulis balasan cepat…", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                    }
                    inner()
                }
            )
        }

        statusText?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = DeepRefractionTeal)
        }

        LiquidGlassCapsule(
            onClick = {
                val sent = GlassNotificationRepository.sendQuickReply(context, bubble.key, replyText)
                if (sent) {
                    onRequestTextFocus(false)
                    onCloseWindow()
                } else {
                    statusText = "Gagal mengirim balasan (RemoteInput tidak tersedia)."
                }
            },
            modifier = Modifier.fillMaxWidth(),
            reduceAnimations = reduceAnimations,
            tintColor = CrystalAquaGlow
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim balasan", tint = DeepRefractionTeal, modifier = Modifier.size(16.dp))
                Text("Kirim Balasan", style = MaterialTheme.typography.labelLarge, color = InkSlate)
            }
        }
    }
}
