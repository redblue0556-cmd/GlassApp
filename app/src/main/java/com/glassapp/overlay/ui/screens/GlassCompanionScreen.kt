package com.glassapp.overlay.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddHome
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.glassapp.overlay.data.InstalledAppInfo
import com.glassapp.overlay.data.MiniAppType
import com.glassapp.overlay.data.PermissionStatus
import com.glassapp.overlay.overlay.toImageBitmapOrNull
import com.glassapp.overlay.service.PermissionHelper
import com.glassapp.overlay.ui.theme.AmberWarn
import com.glassapp.overlay.ui.theme.CoralDismiss
import com.glassapp.overlay.ui.theme.CrystalAquaGlow
import com.glassapp.overlay.ui.theme.AnimeCrystalBackdrop
import com.glassapp.overlay.ui.theme.CrystalIceTint
import com.glassapp.overlay.ui.theme.CrystalWhite
import com.glassapp.overlay.ui.theme.DeepRefractionTeal
import com.glassapp.overlay.ui.theme.EmeraldReady
import com.glassapp.overlay.ui.theme.GlacierCyan
import com.glassapp.overlay.ui.theme.InkMuted
import com.glassapp.overlay.ui.theme.InkSlate
import com.glassapp.overlay.ui.theme.LiquidDockTab
import com.glassapp.overlay.ui.theme.LiquidGlassCapsule
import com.glassapp.overlay.ui.theme.LiquidGlassIconButton
import com.glassapp.overlay.ui.theme.LiquidGlassSurface
import com.glassapp.overlay.ui.theme.LiquidMetaballDockBar
import com.glassapp.overlay.ui.theme.PlusJakartaSansFontFamily
import com.glassapp.overlay.ui.theme.PrismCyan
import com.glassapp.overlay.ui.theme.liquidGlassPressClickable
import com.glassapp.overlay.ui.theme.liquidGlassTouchParticles
import com.glassapp.overlay.ui.theme.supportsHardwareWindowBlur
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassCompanionScreen(
    viewModel: GlassMainViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var settingsExpanded by remember { mutableStateOf(false) }
    var showPermissionsSheet by remember { mutableStateOf(false) }
    var selectedAppForSheet by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var activeDockTab by remember { mutableStateOf(LiquidDockTab.HOME) }
    val listState = rememberLazyListState()
    val searchFocusRequester = remember { FocusRequester() }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { viewModel.refreshPermissions() }
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = selectedAppForSheet != null || showPermissionsSheet || settingsExpanded) {
        when {
            selectedAppForSheet != null -> selectedAppForSheet = null
            showPermissionsSheet -> showPermissionsSheet = false
            settingsExpanded -> settingsExpanded = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .liquidGlassTouchParticles(
                reduceAnimations = state.preferences.reduceAnimations,
                burstCount = 10,
                ringRadius = 90f
            )
    ) {
        AnimeCrystalBackdrop(
            modifier = Modifier.fillMaxSize()
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val columnCount = when {
                    maxWidth >= 840.dp -> 6
                    maxWidth >= 600.dp -> 5
                    else -> 4
                }

                val filteredApps = state.filteredApps
                val appRows = remember(filteredApps, columnCount) {
                    filteredApps.chunked(columnCount)
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 820.dp)
                        .fillMaxSize()
                        .testTag("companion_lazy_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Clean Top Header (matches video's compact top bar)
                    item(key = "header") {
                        HeaderBrandRow(
                            serviceRunning = state.permissions.serviceRunning,
                            canDrawOverlays = state.permissions.canDrawOverlays,
                            reduceAnimations = state.preferences.reduceAnimations,
                            onToggleService = {
                                val next = !state.permissions.serviceRunning
                                if (next && !state.permissions.canDrawOverlays) {
                                    showPermissionsSheet = true
                                } else {
                                    viewModel.setLauncherBubbleEnabled(next)
                                }
                            },
                            onCloseAll = { viewModel.closeAllFloatingWindows() }
                        )
                    }

                    // 2. Compact Status Indicator Row (tapping opens Permissions Sheet if needed)
                    item(key = "status_banner") {
                        StatusIndicatorBanner(
                            permissions = state.permissions,
                            reduceAnimations = state.preferences.reduceAnimations,
                            onClick = { showPermissionsSheet = true }
                        )
                    }

                    // 3. Compact Collapsible Pengaturan Card (with mini-app launchers & multi-window controls)
                    item(key = "settings_card") {
                        PengaturanHeaderGlassCard(
                            expanded = settingsExpanded,
                            reduceAnimations = state.preferences.reduceAnimations,
                            glassOpacity = state.preferences.glassOpacity,
                            onToggleExpanded = { settingsExpanded = !settingsExpanded }
                        )
                    }

                    if (settingsExpanded) {
                        item(key = "settings_mini_apps") {
                            PengaturanMiniAppsCard(
                                state = state,
                                onLaunchMiniApp = { viewModel.launchMiniApp(it) }
                            )
                        }
                        item(key = "settings_toggles_core") {
                            PengaturanCoreTogglesCard(
                                state = state,
                                onToggleLauncherBubble = {
                                    if (it && !state.permissions.canDrawOverlays) {
                                        showPermissionsSheet = true
                                    } else {
                                        viewModel.setLauncherBubbleEnabled(it)
                                    }
                                },
                                onToggleSidebarSide = { viewModel.setSidebarOnLeft(it) },
                                onTogglePreferFreeform = { viewModel.setPreferNativeFreeform(it) },
                                onToggleChatBubbles = { viewModel.setChatBubblesEnabled(it) }
                            )
                        }
                        item(key = "settings_toggles_visual") {
                            PengaturanVisualAndSystemCard(
                                state = state,
                                onToggleWindowBlur = { viewModel.setEnableWindowBlur(it) },
                                onToggleReduceAnimations = { viewModel.setReduceAnimations(it) },
                                onChangeGlassOpacity = { viewModel.setGlassOpacity(it) },
                                onOpenPermissions = { showPermissionsSheet = true },
                                onOpenDeveloperMultiWindow = { viewModel.openDeveloperMultiWindowSettings() }
                            )
                        }
                    }

                    // 4. Clear Prismatic Search Pill ("Cari aplikasi...")
                    item(key = "search_bar") {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape,
                            glassOpacity = (state.preferences.glassOpacity + 0.08f).coerceAtMost(0.60f),
                            elevation = 8.dp,
                            reduceAnimations = state.preferences.reduceAnimations,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Cari",
                                    tint = CrystalWhite,
                                    modifier = Modifier.size(19.dp)
                                )
                                BasicTextField(
                                    value = state.searchQuery,
                                    onValueChange = { viewModel.updateSearchQuery(it) },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 15.sp,
                                        color = CrystalWhite,
                                        shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 4f)
                                    ),
                                    cursorBrush = SolidColor(PrismCyan),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(searchFocusRequester)
                                        .testTag("search_apps_input"),
                                    decorationBox = { inner ->
                                        if (state.searchQuery.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.search_apps_hint),
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 4f)
                                                ),
                                                color = CrystalWhite.copy(alpha = 0.84f)
                                            )
                                        }
                                        inner()
                                    }
                                )
                                if (state.searchQuery.isNotEmpty()) {
                                    LiquidGlassIconButton(
                                        onClick = { viewModel.updateSearchQuery("") },
                                        sizeDp = 28.dp,
                                        reduceAnimations = state.preferences.reduceAnimations
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Hapus pencarian",
                                            tint = CrystalWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Terakhir dipakai (Recents row)
                    if (state.recentApps.isNotEmpty() && state.searchQuery.isBlank()) {
                        item(key = "recent_apps") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.recently_used_label),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        shadow = Shadow(Color(0xAA06120B), Offset(0f, 1f), 4f)
                                    ),
                                    color = CrystalWhite.copy(alpha = 0.90f)
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(state.recentApps, key = { "recent_${it.packageName}" }) { app ->
                                        InstalledAppGridTile(
                                            app = app,
                                            reduceAnimations = state.preferences.reduceAnimations,
                                            onClick = { selectedAppForSheet = app }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. Full-Screen Installed Apps Grid with crisp recognizable icons
                    if (state.isLoadingApps) {
                        item(key = "loading_apps") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = GlacierCyan)
                            }
                        }
                    } else if (appRows.isEmpty()) {
                        item(key = "empty_apps") {
                            LiquidGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                glassOpacity = 0.62f,
                                contentPadding = PaddingValues(20.dp)
                            ) {
                                Text(
                                    text = if (state.searchQuery.isBlank()) {
                                        "Belum ada aplikasi peluncur terdeteksi."
                                    } else {
                                        "Tidak ada aplikasi yang cocok dengan \"${state.searchQuery}\"."
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 4f)
                                    ),
                                    color = CrystalWhite,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        items(appRows, key = { row -> row.joinToString { it.packageName } }) { rowApps ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowApps.forEach { app ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        InstalledAppGridTile(
                                            app = app,
                                            reduceAnimations = state.preferences.reduceAnimations,
                                            onClick = { selectedAppForSheet = app }
                                        )
                                    }
                                }
                                repeat(columnCount - rowApps.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.navigationBarsPadding())
                    }
                }
            }
        }

        // Interactive Gooey Crystal Liquid Glass Pill Bar matching the video aesthetic
        LiquidMetaballDockBar(
            selectedTab = activeDockTab,
            serviceRunning = state.permissions.serviceRunning,
            reduceAnimations = state.preferences.reduceAnimations,
            glassOpacity = state.preferences.glassOpacity,
            onSelectHome = {
                activeDockTab = LiquidDockTab.HOME
                settingsExpanded = false
                coroutineScope.launch { listState.animateScrollToItem(0) }
            },
            onToggleSettings = {
                activeDockTab = LiquidDockTab.SETTINGS
                settingsExpanded = !settingsExpanded
                coroutineScope.launch { listState.animateScrollToItem(2) }
            },
            onFocusSearch = {
                activeDockTab = LiquidDockTab.SEARCH
                coroutineScope.launch {
                    listState.animateScrollToItem(3)
                    runCatching { searchFocusRequester.requestFocus() }
                }
            },
            onToggleFloatingService = {
                activeDockTab = LiquidDockTab.FLOATING
                val next = !state.permissions.serviceRunning
                if (next && !state.permissions.canDrawOverlays) {
                    showPermissionsSheet = true
                } else {
                    viewModel.setLauncherBubbleEnabled(next)
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Guided Permissions Modal Sheet (keeps main screen full-screen & uncluttered!)
        if (showPermissionsSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showPermissionsSheet = false },
                sheetState = sheetState,
                containerColor = CrystalWhite.copy(alpha = 0.96f),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassTouchParticles(
                            reduceAnimations = state.preferences.reduceAnimations,
                            burstCount = 9
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = DeepRefractionTeal, modifier = Modifier.size(20.dp))
                        Text("Izin Sistem & Pengaturan Awal", style = MaterialTheme.typography.titleMedium, color = InkSlate)
                    }

                    PermissionGuideRow(
                        icon = Icons.Default.Layers,
                        title = "Tampilkan di atas aplikasi lain",
                        explanation = "Wajib agar ikon + dan jendela kaca mengambang dapat muncul di atas aplikasi/game.",
                        granted = state.permissions.canDrawOverlays,
                        reduceAnimations = state.preferences.reduceAnimations,
                        testTag = "permission_overlay_button",
                        onClick = { PermissionHelper.openOverlayPermissionSettings(context) }
                    )

                    PermissionGuideRow(
                        icon = Icons.Default.NotificationsActive,
                        title = "Akses Notifikasi (Balas Cepat)",
                        explanation = "Menangkap chat masuk sebagai gelembung dengan balas cepat inline.",
                        granted = state.permissions.notificationListenerEnabled,
                        reduceAnimations = state.preferences.reduceAnimations,
                        testTag = "permission_listener_button",
                        onClick = { PermissionHelper.openNotificationListenerSettings(context) }
                    )

                    PermissionGuideRow(
                        icon = Icons.Default.Shield,
                        title = "Notifikasi Layanan (Android 13+)",
                        explanation = "Menjaga gelembung mengambang tetap aktif dan stabil di sistem.",
                        granted = state.permissions.postNotificationsGranted,
                        reduceAnimations = state.preferences.reduceAnimations,
                        testTag = "permission_notifications_button",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                PermissionHelper.openAppNotificationSettings(context)
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        // App Quick Action Sheet ("Buka di jendela mengambang", "Buat pintasan di layar utama", "Info aplikasi")
        selectedAppForSheet?.let { app ->
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { selectedAppForSheet = null },
                sheetState = sheetState,
                containerColor = CrystalWhite.copy(alpha = 0.96f),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                AppQuickActionSheetContent(
                    app = app,
                    supportsFreeform = state.supportsFreeform,
                    reduceAnimations = state.preferences.reduceAnimations,
                    onOpenFloating = { preferWeb, splitAdjacent ->
                        selectedAppForSheet = null
                        viewModel.launchAppInFloatingOrFreeform(
                            appInfo = app,
                            preferWebCompanion = preferWeb,
                            forceSplitAdjacent = splitAdjacent
                        )
                    },
                    onCreateShortcut = {
                        selectedAppForSheet = null
                        viewModel.createHomeShortcut(app)
                    },
                    onOpenAppInfo = {
                        selectedAppForSheet = null
                        viewModel.openAppInfo(app)
                    }
                )
            }
        }
    }
}

@Composable
private fun HeaderBrandRow(
    serviceRunning: Boolean,
    canDrawOverlays: Boolean,
    reduceAnimations: Boolean,
    onToggleService: () -> Unit,
    onCloseAll: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_app_icon_fg),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            )
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        shadow = Shadow(Color(0xAA06120B), Offset(0f, 1.5f), 5f)
                    ),
                    color = CrystalWhite
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall.copy(
                        shadow = Shadow(Color(0x9906120B), Offset(0f, 1f), 4f)
                    ),
                    color = CrystalWhite.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (serviceRunning) {
                LiquidGlassCapsule(
                    onClick = onCloseAll,
                    modifier = Modifier.testTag("close_all_button"),
                    reduceAnimations = reduceAnimations,
                    glassOpacity = 0.18f,
                    tintColor = CoralDismiss.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Tutup",
                        style = MaterialTheme.typography.labelMedium.copy(
                            shadow = Shadow(Color(0x77000000), Offset(0f, 1f), 3f)
                        ),
                        color = CrystalWhite
                    )
                }
            }
            LiquidGlassCapsule(
                onClick = onToggleService,
                modifier = Modifier.testTag("toggle_service_button"),
                reduceAnimations = reduceAnimations,
                glassOpacity = 0.18f,
                tintColor = if (serviceRunning) PrismCyan else CrystalWhite,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(
                        imageVector = Icons.Default.BubbleChart,
                        contentDescription = null,
                        tint = if (serviceRunning) PrismCyan else CrystalWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (serviceRunning) "Aktif" else if (canDrawOverlays) "Mulai" else "Izin",
                        style = MaterialTheme.typography.labelMedium.copy(
                            shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 4f)
                        ),
                        color = CrystalWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusIndicatorBanner(
    permissions: PermissionStatus,
    reduceAnimations: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassCapsule(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("status_banner_card"),
        reduceAnimations = reduceAnimations,
        shape = RoundedCornerShape(20.dp),
        glassOpacity = 0.18f,
        tintColor = if (permissions.coreReady) CrystalIceTint else AmberWarn.copy(alpha = 0.25f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (permissions.coreReady) EmeraldReady else AmberWarn)
                )
                Text(
                    text = if (permissions.coreReady) {
                        stringResource(R.string.status_ready)
                    } else {
                        stringResource(R.string.status_needs_permission)
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 4f)
                    ),
                    fontWeight = FontWeight.Medium,
                    color = CrystalWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (permissions.coreReady) "Izin" else "Atur",
                style = MaterialTheme.typography.labelMedium.copy(
                    shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 4f)
                ),
                color = PrismCyan
            )
        }
    }
}

@Composable
private fun PermissionGuideRow(
    icon: ImageVector,
    title: String,
    explanation: String,
    granted: Boolean,
    reduceAnimations: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CrystalIceTint.copy(alpha = 0.58f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = DeepRefractionTeal, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = InkSlate)
            Text(explanation, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        LiquidGlassCapsule(
            onClick = onClick,
            modifier = Modifier.testTag(testTag),
            reduceAnimations = reduceAnimations,
            tintColor = if (granted) EmeraldReady.copy(alpha = 0.25f) else CrystalAquaGlow,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (granted) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(14.dp))
                }
                Text(
                    text = if (granted) "Aktif" else "Atur",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (granted) EmeraldReady else DeepRefractionTeal
                )
            }
        }
    }
}

@Composable
private fun PengaturanHeaderGlassCard(
    expanded: Boolean,
    reduceAnimations: Boolean,
    glassOpacity: Float,
    onToggleExpanded: () -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        glassOpacity = (glassOpacity + 0.08f).coerceAtMost(0.60f),
        tintColor = CrystalIceTint,
        reduceAnimations = reduceAnimations,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .liquidGlassPressClickable(
                    reduceAnimations = reduceAnimations,
                    pressedScale = 0.97f,
                    burstCount = 8,
                    onClick = onToggleExpanded
                )
                .testTag("toggle_settings_card")
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = PrismCyan, modifier = Modifier.size(19.dp))
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 4f)
                        ),
                        color = CrystalWhite
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 4f)
                        ),
                        color = CrystalWhite.copy(alpha = 0.84f)
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = "Buka pengaturan",
                tint = CrystalWhite
            )
        }
    }
}

@Composable
private fun PengaturanMiniAppsCard(
    state: CompanionUiState,
    onLaunchMiniApp: (MiniAppType) -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        glassOpacity = (state.preferences.glassOpacity + 0.08f).coerceAtMost(0.60f),
        tintColor = CrystalIceTint,
        reduceAnimations = state.preferences.reduceAnimations,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Mini-App Mengambang",
                style = MaterialTheme.typography.labelMedium.copy(
                    shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 4f)
                ),
                color = PrismCyan
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MiniAppType.entries) { miniApp ->
                    LiquidGlassCapsule(
                        onClick = { onLaunchMiniApp(miniApp) },
                        modifier = Modifier.testTag("mini_app_chip_${miniApp.name.lowercase()}"),
                        reduceAnimations = state.preferences.reduceAnimations,
                        glassOpacity = 0.22f,
                        tintColor = CrystalAquaGlow,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(miniAppIcon(miniApp), contentDescription = miniApp.title, tint = PrismCyan, modifier = Modifier.size(15.dp))
                            Text(
                                text = miniApp.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 3f)
                                ),
                                color = CrystalWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PengaturanCoreTogglesCard(
    state: CompanionUiState,
    onToggleLauncherBubble: (Boolean) -> Unit,
    onToggleSidebarSide: (Boolean) -> Unit,
    onTogglePreferFreeform: (Boolean) -> Unit,
    onToggleChatBubbles: (Boolean) -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        glassOpacity = (state.preferences.glassOpacity + 0.08f).coerceAtMost(0.60f),
        tintColor = CrystalIceTint,
        reduceAnimations = state.preferences.reduceAnimations,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingToggleRow(
                title = "Garis Bilah Sisi Kaca",
                subtitle = "Tampilkan garis kaca bening di sisi layar (tarik/ketuk untuk daftar aplikasi)",
                checked = state.preferences.launcherBubbleEnabled,
                testTag = "toggle_launcher_bubble",
                onCheckedChange = onToggleLauncherBubble
            )

            SettingToggleRow(
                title = "Letakkan Garis di Sisi Kiri",
                subtitle = "Nonaktif = sisi kanan layar (bisa juga digeser langsung)",
                checked = state.preferences.sidebarOnLeft,
                testTag = "toggle_sidebar_left",
                onCheckedChange = onToggleSidebarSide
            )

            SettingToggleRow(
                title = "Mode Freeform Langsung (Multi-App)",
                subtitle = "Paksa semua aplikasi/game langsung mengambang di mode Freeform OS berjejer",
                checked = state.preferences.preferNativeFreeform,
                testTag = "toggle_prefer_freeform",
                onCheckedChange = onTogglePreferFreeform
            )

            SettingToggleRow(
                title = "Kartu Pesan & Balas Cepat",
                subtitle = "Tampilkan gelembung notifikasi chat dengan badge belum dibaca",
                checked = state.preferences.chatBubblesEnabled,
                testTag = "toggle_chat_bubbles",
                onCheckedChange = onToggleChatBubbles
            )
        }
    }
}

@Composable
private fun PengaturanVisualAndSystemCard(
    state: CompanionUiState,
    onToggleWindowBlur: (Boolean) -> Unit,
    onToggleReduceAnimations: (Boolean) -> Unit,
    onChangeGlassOpacity: (Float) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenDeveloperMultiWindow: () -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        glassOpacity = (state.preferences.glassOpacity + 0.08f).coerceAtMost(0.60f),
        tintColor = CrystalIceTint,
        reduceAnimations = state.preferences.reduceAnimations,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingToggleRow(
                title = "Blur Kaca Real-Time (Android 12+)",
                subtitle = if (supportsHardwareWindowBlur()) "Gunakan efek blur belakang jendela" else "Otomatis memakai fallback gradien ringan",
                checked = state.preferences.enableWindowBlur,
                testTag = "toggle_window_blur",
                onCheckedChange = onToggleWindowBlur
            )

            SettingToggleRow(
                title = "Kurangi Animasi & Partikel",
                subtitle = "Sederhanakan efek pegas & kilau bintang untuk hemat RAM",
                checked = state.preferences.reduceAnimations,
                testTag = "toggle_reduce_animations",
                onCheckedChange = onToggleReduceAnimations
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = PrismCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Transparansi Kaca",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 3f)
                            ),
                            color = CrystalWhite
                        )
                    }
                    Text(
                        text = "${(state.preferences.glassOpacity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrismCyan
                    )
                }
                Slider(
                    value = state.preferences.glassOpacity,
                    onValueChange = onChangeGlassOpacity,
                    valueRange = 0.08f..0.72f,
                    colors = SliderDefaults.colors(
                        thumbColor = CrystalWhite,
                        activeTrackColor = PrismCyan,
                        inactiveTrackColor = CrystalWhite.copy(alpha = 0.35f)
                    )
                )
            }

            LiquidGlassCapsule(
                onClick = onOpenPermissions,
                modifier = Modifier.fillMaxWidth(),
                reduceAnimations = state.preferences.reduceAnimations,
                glassOpacity = 0.20f,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Kelola Izin Overlay & Notifikasi",
                    style = MaterialTheme.typography.labelMedium.copy(
                        shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 3f)
                    ),
                    color = CrystalWhite
                )
            }

            LiquidGlassCapsule(
                onClick = onOpenDeveloperMultiWindow,
                modifier = Modifier.fillMaxWidth(),
                reduceAnimations = state.preferences.reduceAnimations,
                glassOpacity = 0.20f,
                tintColor = CrystalAquaGlow,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (state.supportsFreeform) {
                        "Multi-Jendela Freeform OS: Aktif"
                    } else {
                        "Aktifkan Multi-Jendela di Opsi Pengembang"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 3f)
                    ),
                    color = CrystalWhite
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x26000000))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tips Multi-Game & 3 Jendela Sekaligus", style = MaterialTheme.typography.titleSmall, color = PrismCyan)
                    Text(
                        text = "Untuk membuka 2+ game atau aplikasi native bersamaan di jendela Freeform, aktifkan \"Paksa aktivitas agar dapat diubah ukurannya\" & \"Aktifkan jendela bentuk bebas\" di Opsi Pengembang. Anda juga bisa langsung memakai 3+ jendela Kaca/Web & Mini-App bersamaan di atas game.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrystalWhite.copy(alpha = 0.86f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    shadow = Shadow(Color(0x8806120B), Offset(0f, 1f), 3f)
                ),
                fontWeight = FontWeight.SemiBold,
                color = CrystalWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CrystalWhite.copy(alpha = 0.80f)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = GlacierCyan,
                uncheckedThumbColor = CrystalWhite.copy(alpha = 0.85f),
                uncheckedTrackColor = Color(0x40FFFFFF)
            )
        )
    }
}

@Composable
private fun InstalledAppGridTile(
    app: InstalledAppInfo,
    reduceAnimations: Boolean = false,
    onClick: () -> Unit
) {
    val bitmap = app.iconBitmap ?: remember(app.packageName) { app.icon?.toImageBitmapOrNull() }

    Column(
        modifier = Modifier
            .widthIn(min = 72.dp, max = 96.dp)
            .clip(RoundedCornerShape(20.dp))
            .liquidGlassPressClickable(
                reduceAnimations = reduceAnimations,
                pressedScale = 0.89f,
                burstCount = 10,
                onClick = onClick
            )
            .testTag("app_grid_item_${app.packageName}")
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier.size(60.dp),
            shape = CircleShape,
            glassOpacity = 0.16f,
            rimWidth = 1.2.dp,
            elevation = 6.dp,
            reduceAnimations = reduceAnimations,
            enableTouchParticles = false,
            contentPadding = PaddingValues(4.dp)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(GlacierCyan.copy(alpha = 0.72f), DeepRefractionTeal.copy(alpha = 0.85f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(2).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodySmall.copy(
                shadow = Shadow(Color(0xCC040D07), Offset(0f, 1.5f), 5f)
            ),
            fontWeight = FontWeight.SemiBold,
            color = CrystalWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AppQuickActionSheetContent(
    app: InstalledAppInfo,
    supportsFreeform: Boolean,
    reduceAnimations: Boolean,
    onOpenFloating: (preferWebCompanion: Boolean, splitAdjacent: Boolean) -> Unit,
    onCreateShortcut: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    val bitmap = app.iconBitmap ?: remember(app.packageName) { app.icon?.toImageBitmapOrNull() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassTouchParticles(reduceAnimations = reduceAnimations, burstCount = 9)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (bitmap != null) {
                Image(bitmap = bitmap, contentDescription = app.label, modifier = Modifier.size(46.dp).clip(CircleShape))
            }
            Column {
                Text(app.label, style = MaterialTheme.typography.titleMedium, color = InkSlate)
                Text(
                    text = if (supportsFreeform) "Dukungan Freeform OS tersedia" else app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }

        HorizontalDivider(color = CrystalIceTint)

        SheetActionRow(
            icon = Icons.AutoMirrored.Filled.OpenInNew,
            label = stringResource(R.string.action_open_floating),
            reduceAnimations = reduceAnimations,
            testTag = "action_open_floating",
            onClick = { onOpenFloating(false, false) }
        )

        SheetActionRow(
            icon = Icons.Default.Language,
            label = "Buka Mode Web Mengambang (${app.label})",
            reduceAnimations = reduceAnimations,
            testTag = "action_open_web_companion",
            onClick = { onOpenFloating(true, false) }
        )

        SheetActionRow(
            icon = Icons.Default.Splitscreen,
            label = "Buka Berdampingan (Split)",
            reduceAnimations = reduceAnimations,
            testTag = "action_open_split",
            onClick = { onOpenFloating(false, true) }
        )

        SheetActionRow(
            icon = Icons.Default.AddHome,
            label = stringResource(R.string.action_create_shortcut),
            reduceAnimations = reduceAnimations,
            testTag = "action_create_shortcut",
            onClick = onCreateShortcut
        )

        SheetActionRow(
            icon = Icons.Default.Info,
            label = stringResource(R.string.action_app_info),
            reduceAnimations = reduceAnimations,
            testTag = "action_app_info",
            onClick = onOpenAppInfo
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    reduceAnimations: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    LiquidGlassCapsule(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        reduceAnimations = reduceAnimations,
        glassOpacity = 0.56f,
        tintColor = CrystalIceTint,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = DeepRefractionTeal, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = InkSlate)
        }
    }
}

private fun miniAppIcon(type: MiniAppType): ImageVector = when (type) {
    MiniAppType.NOTES -> Icons.Default.EditNote
    MiniAppType.BROWSER -> Icons.Default.Language
    MiniAppType.CALCULATOR -> Icons.Default.Calculate
    MiniAppType.STOPWATCH -> Icons.Default.Timer
    MiniAppType.CLIPBOARD -> Icons.Default.ContentPaste
    MiniAppType.SYSTEM_MONITOR -> Icons.Default.Memory
}
