package com.glassapp.overlay.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.glassapp.overlay.data.AppLaunchOutcome
import com.glassapp.overlay.data.GlassPreferencesRepository
import com.glassapp.overlay.data.InstalledAppInfo
import com.glassapp.overlay.data.InstalledAppsRepository
import com.glassapp.overlay.data.MiniAppType
import com.glassapp.overlay.data.OverlayPreferences
import com.glassapp.overlay.data.PermissionStatus
import com.glassapp.overlay.service.FloatingOverlayService
import com.glassapp.overlay.service.PermissionHelper
import com.glassapp.overlay.shortcuts.ShortcutHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CompanionUiState(
    val permissions: PermissionStatus = PermissionStatus(),
    val preferences: OverlayPreferences = OverlayPreferences(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val searchQuery: String = "",
    val isLoadingApps: Boolean = true,
    val supportsFreeform: Boolean = false
) {
    val filteredApps: List<InstalledAppInfo>
        get() = if (searchQuery.isBlank()) {
            installedApps
        } else {
            installedApps.filter {
                it.label.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }

    val recentApps: List<InstalledAppInfo>
        get() = preferences.recentPackages.mapNotNull { pkg ->
            installedApps.find { it.packageName == pkg }
        }
}

class GlassMainViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val prefsRepo = GlassPreferencesRepository(context)
    private val appsRepo = InstalledAppsRepository(context)

    private val _permissions = MutableStateFlow(
        PermissionHelper.checkPermissions(context, FloatingOverlayService.isRunning.value)
    )
    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    private val _isLoadingApps = MutableStateFlow(true)

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages = _toastMessages.asSharedFlow()

    val uiState: StateFlow<CompanionUiState> = combine(
        _permissions,
        prefsRepo.preferencesFlow,
        _installedApps,
        _searchQuery,
        _isLoadingApps
    ) { perms, prefs, apps, query, loading ->
        CompanionUiState(
            permissions = perms,
            preferences = prefs,
            installedApps = apps,
            searchQuery = query,
            isLoadingApps = loading,
            supportsFreeform = appsRepo.supportsFreeformWindows()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CompanionUiState()
    )

    init {
        refreshApps()
        viewModelScope.launch {
            FloatingOverlayService.isRunning.collect { running ->
                _permissions.value = PermissionHelper.checkPermissions(context, running)
            }
        }
    }

    fun refreshPermissions() {
        val updated = PermissionHelper.checkPermissions(
            context,
            FloatingOverlayService.isRunning.value
        )
        _permissions.value = updated
        if (updated.canDrawOverlays &&
            uiState.value.preferences.launcherBubbleEnabled &&
            !updated.serviceRunning
        ) {
            FloatingOverlayService.startOrb(context)
        }
        if (_installedApps.value.isEmpty() && !_isLoadingApps.value) {
            refreshApps()
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = appsRepo.loadInstalledApps()
            _isLoadingApps.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setLauncherBubbleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setLauncherBubbleEnabled(enabled)
            if (enabled) {
                if (_permissions.value.canDrawOverlays) {
                    FloatingOverlayService.startOrb(context)
                    _toastMessages.tryEmit("Garis bilah sisi kaca aktif di tepi layar.")
                } else {
                    _toastMessages.tryEmit("Aktifkan izin Tampilkan di atas aplikasi lain terlebih dahulu.")
                }
            } else {
                FloatingOverlayService.stop(context)
                _toastMessages.tryEmit("Bilah sisi kaca dinonaktifkan.")
            }
        }
    }

    fun setChatBubblesEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setChatBubblesEnabled(enabled) }
    }

    fun setReduceAnimations(reduce: Boolean) {
        viewModelScope.launch { prefsRepo.setReduceAnimations(reduce) }
    }

    fun setEnableWindowBlur(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setEnableWindowBlur(enabled) }
    }

    fun setSidebarOnLeft(onLeft: Boolean) {
        viewModelScope.launch { prefsRepo.setSidebarOnLeft(onLeft) }
    }

    fun setGlassOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.setGlassOpacity(opacity) }
    }

    fun launchMiniApp(type: MiniAppType) {
        if (!_permissions.value.canDrawOverlays) {
            _toastMessages.tryEmit("Aktifkan izin Tampilkan di atas aplikasi lain untuk membuka jendela mengambang.")
            return
        }
        FloatingOverlayService.openMiniApp(context, type)
    }

    fun launchAppInFloatingOrFreeform(app: InstalledAppInfo, preferWebCompanion: Boolean = false) {
        viewModelScope.launch { prefsRepo.recordRecentPackage(app.packageName) }
        val webUrl = app.suggestedWebUrl
        val shouldUseWeb = (preferWebCompanion || !appsRepo.supportsFreeformWindows()) &&
            webUrl != null &&
            _permissions.value.canDrawOverlays
        if (shouldUseWeb) {
            FloatingOverlayService.openWebCompanion(context, app.label, app.packageName, webUrl)
            return
        }

        if (_permissions.value.canDrawOverlays && !FloatingOverlayService.isRunning.value) {
            FloatingOverlayService.startOrb(context)
        }

        when (val outcome = appsRepo.launchAppInFreeformOrAdjacent(app.packageName)) {
            is AppLaunchOutcome.LaunchedFreeform -> {
                _toastMessages.tryEmit("${app.label} dibuka dalam mode Freeform.")
            }
            is AppLaunchOutcome.LaunchedStandard -> {
                if (app.suggestedWebUrl != null) {
                    _toastMessages.tryEmit("Perangkat membatasi freeform OS; gunakan Mode Web Mengambang untuk overlay penuh.")
                } else {
                    _toastMessages.tryEmit("${app.label} dibuka. Gunakan ikon + mengambang untuk mini-app.")
                }
            }
            is AppLaunchOutcome.Failed -> {
                _toastMessages.tryEmit(outcome.reason)
            }
        }
    }

    fun createHomeShortcut(app: InstalledAppInfo) {
        val requested = ShortcutHelper.pinInstalledAppShortcut(context, app)
        _toastMessages.tryEmit(
            if (requested) "Permintaan pintasan ${app.label} dikirim ke layar utama."
            else "Launcher perangkat tidak mendukung pintasan tersemat."
        )
    }

    fun openAppInfo(app: InstalledAppInfo) {
        appsRepo.openAppInfo(app.packageName)
    }

    fun closeAllFloatingWindows() {
        FloatingOverlayService.activeController?.closeAllWindows()
        _toastMessages.tryEmit("Semua jendela mengambang ditutup.")
    }

    fun handleShortcutLaunch(miniAppName: String?, targetPackage: String?) {
        if (!miniAppName.isNullOrBlank()) {
            val type = MiniAppType.entries.find { it.name == miniAppName }
            if (type != null) launchMiniApp(type)
            return
        }
        if (!targetPackage.isNullOrBlank()) {
            val found = _installedApps.value.find { it.packageName == targetPackage }
            if (found != null) {
                launchAppInFloatingOrFreeform(found, preferWebCompanion = found.suggestedWebUrl != null && !appsRepo.supportsFreeformWindows())
            } else {
                appsRepo.launchAppInFreeformOrAdjacent(targetPackage)
            }
        }
    }
}
