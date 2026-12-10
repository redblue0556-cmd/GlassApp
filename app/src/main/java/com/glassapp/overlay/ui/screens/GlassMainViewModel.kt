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

    private val prefsRepo = GlassPreferencesRepository(application)
    private val appsRepo = InstalledAppsRepository(application)

    private val _permissions = MutableStateFlow(
        PermissionHelper.checkPermissions(application, FloatingOverlayService.isRunning.value)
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
                _permissions.value = PermissionHelper.checkPermissions(getApplication(), running)
            }
        }
    }

    fun refreshPermissions() {
        val app = getApplication<Application>()
        val updated = PermissionHelper.checkPermissions(
            app,
            FloatingOverlayService.isRunning.value
        )
        _permissions.value = updated
        if (updated.canDrawOverlays &&
            uiState.value.preferences.launcherBubbleEnabled &&
            !updated.serviceRunning
        ) {
            FloatingOverlayService.startOrb(app)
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
        val app = getApplication<Application>()
        viewModelScope.launch {
            prefsRepo.setLauncherBubbleEnabled(enabled)
            if (enabled) {
                if (_permissions.value.canDrawOverlays) {
                    FloatingOverlayService.startOrb(app)
                    _toastMessages.tryEmit("Garis bilah sisi kaca aktif di tepi layar.")
                } else {
                    _toastMessages.tryEmit("Aktifkan izin Tampilkan di atas aplikasi lain terlebih dahulu.")
                }
            } else {
                FloatingOverlayService.stop(app)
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

    fun setPreferNativeFreeform(prefer: Boolean) {
        viewModelScope.launch { prefsRepo.setPreferNativeFreeform(prefer) }
    }

    fun openDeveloperMultiWindowSettings() {
        val opened = appsRepo.openDeveloperMultiWindowSettings()
        if (!opened) {
            _toastMessages.tryEmit("Buka Setelan > Tentang Ponsel > ketuk Nomor Build 7x untuk mengaktifkan Opsi Pengembang.")
        }
    }

    fun setGlassOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.setGlassOpacity(opacity) }
    }

    fun launchMiniApp(type: MiniAppType) {
        val app = getApplication<Application>()
        if (!_permissions.value.canDrawOverlays) {
            _toastMessages.tryEmit("Aktifkan izin Tampilkan di atas aplikasi lain untuk membuka jendela mengambang.")
            return
        }
        FloatingOverlayService.openMiniApp(app, type)
    }

    fun launchAppInFloatingOrFreeform(
        appInfo: InstalledAppInfo,
        preferWebCompanion: Boolean = false,
        forceSplitAdjacent: Boolean = false
    ) {
        val app = getApplication<Application>()
        viewModelScope.launch { prefsRepo.recordRecentPackage(appInfo.packageName) }
        val slotIndex = FloatingOverlayService.activeController?.windows?.value?.size ?: 0
        val forceFreeform = uiState.value.preferences.preferNativeFreeform

        if (preferWebCompanion && _permissions.value.canDrawOverlays) {
            val url = appsRepo.resolveUniversalWebUrl(appInfo.label, appInfo.packageName)
            FloatingOverlayService.openWebCompanion(app, appInfo.label, appInfo.packageName, url)
            return
        }

        if (forceSplitAdjacent) {
            if (_permissions.value.canDrawOverlays && !FloatingOverlayService.isRunning.value) {
                FloatingOverlayService.startOrb(app)
            }
            when (val outcome = appsRepo.launchAppInFreeformOrAdjacent(appInfo.packageName, forceSplitAdjacent = true, slotIndex = slotIndex)) {
                is AppLaunchOutcome.LaunchedFreeform -> _toastMessages.tryEmit("${appInfo.label} dibuka dalam mode berdampingan.")
                is AppLaunchOutcome.LaunchedStandard -> _toastMessages.tryEmit("${appInfo.label} dibuka berdampingan.")
                is AppLaunchOutcome.Failed -> _toastMessages.tryEmit(outcome.reason)
            }
            return
        }

        if (!_permissions.value.canDrawOverlays) {
            _toastMessages.tryEmit("Aktifkan izin overlay agar ${appInfo.label} dapat dibuka di jendela mengambang.")
            appsRepo.launchAppInFreeformOrAdjacent(appInfo.packageName, slotIndex = slotIndex, forceFreeformMode = forceFreeform)
            return
        }

        if (!FloatingOverlayService.isRunning.value) {
            FloatingOverlayService.startOrb(app)
        }

        if (appsRepo.supportsFreeformWindows() || forceFreeform) {
            when (val outcome = appsRepo.launchAppInFreeformOrAdjacent(appInfo.packageName, slotIndex = slotIndex, forceFreeformMode = forceFreeform)) {
                is AppLaunchOutcome.LaunchedFreeform -> {
                    _toastMessages.tryEmit("${appInfo.label} dibuka dalam jendela Freeform OS.")
                }
                is AppLaunchOutcome.LaunchedStandard -> {
                    if (appInfo.suggestedWebUrl != null) {
                        FloatingOverlayService.openWebCompanion(app, appInfo.label, appInfo.packageName, appInfo.suggestedWebUrl)
                    } else {
                        FloatingOverlayService.openAppPortal(app, appInfo.label, appInfo.packageName, null)
                    }
                }
                is AppLaunchOutcome.Failed -> {
                    FloatingOverlayService.openAppPortal(app, appInfo.label, appInfo.packageName, appInfo.suggestedWebUrl)
                    _toastMessages.tryEmit(outcome.reason)
                }
            }
        } else if (appInfo.suggestedWebUrl != null) {
            FloatingOverlayService.openWebCompanion(app, appInfo.label, appInfo.packageName, appInfo.suggestedWebUrl)
        } else {
            FloatingOverlayService.openAppPortal(app, appInfo.label, appInfo.packageName, null)
        }
    }

    fun createHomeShortcut(appInfo: InstalledAppInfo) {
        val requested = ShortcutHelper.pinInstalledAppShortcut(getApplication(), appInfo)
        _toastMessages.tryEmit(
            if (requested) "Permintaan pintasan ${appInfo.label} dikirim ke layar utama."
            else "Launcher perangkat tidak mendukung pintasan tersemat."
        )
    }

    fun openAppInfo(appInfo: InstalledAppInfo) {
        appsRepo.openAppInfo(appInfo.packageName)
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
            } else if (_permissions.value.canDrawOverlays) {
                FloatingOverlayService.openAppPortal(getApplication(), targetPackage, targetPackage, null)
            } else {
                appsRepo.launchAppInFreeformOrAdjacent(targetPackage)
            }
        }
    }
}
