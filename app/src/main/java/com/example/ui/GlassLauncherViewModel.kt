package com.example.ui

import android.app.Application
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.icons.GLASSOS_SETTINGS_COMPONENT
import com.example.icons.GlassifyProcessor
import com.example.icons.IconPackInfo
import com.example.icons.IconPackRepository
import com.example.icons.InstalledAppInfo
import com.example.safety.CrashGuard
import com.example.safety.GlassWidgetType
import com.example.safety.HomeGridItemSpec
import com.example.safety.LauncherPreferencesRepository
import com.example.safety.LauncherPrefsState
import com.example.safety.SafetyStatus
import com.example.ui.glass.BackdropMode
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.GlassPreset
import com.example.wallpaper.VideoWallpaperManager
import com.example.weather.OpenMeteoWeatherClient
import com.example.weather.WeatherLoadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import java.util.UUID

@Immutable
data class AppContextMenuTarget(
    val app: InstalledAppInfo,
    val pageIndex: Int? = null,
    val itemId: String? = null,
    val isDockItem: Boolean = false,
    val anchorBounds: Rect? = null
)

@Immutable
data class LauncherUiState(
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val appsByComponent: Map<String, InstalledAppInfo> = emptyMap(),
    val discoveredIconPacks: List<IconPackInfo> = emptyList(),
    val prefs: LauncherPrefsState = LauncherPrefsState(),
    val weatherState: WeatherLoadState = WeatherLoadState.Loading,
    val safetyStatus: SafetyStatus = SafetyStatus(),
    val isDefaultLauncher: Boolean = false,
    val activeFolderId: String? = null,
    val spotlightOpen: Boolean = false,
    val settingsOpen: Boolean = false,
    val controlCenterOpen: Boolean = false,
    val lockScreenOpen: Boolean = false,
    val jiggleEditMode: Boolean = false,
    val todayEditMode: Boolean = false,
    val widgetGalleryOpen: Boolean = false,
    val widgetGalleryPageIndex: Int = 0,
    val widgetGalleryIsTodayView: Boolean = false,
    val appContextMenuTarget: AppContextMenuTarget? = null,
    val customizingApp: InstalledAppInfo? = null,
    val selectedPackDrawables: List<String> = emptyList(),
    val hasCustomVideoWallpaper: Boolean = false,
    val videoWallpaperVersion: Int = 0,
    val busyImporting: Boolean = false,
    val loadingApps: Boolean = true,
    val toastMessage: String? = null,
    val goToPermanentHomeSignal: Int = 0
)

class GlassLauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    private val prefsRepo = LauncherPreferencesRepository(appContext)
    val iconRepository = IconPackRepository(appContext)
    val glassifyProcessor = GlassifyProcessor(iconRepository)

    private val builtInSettingsApp = InstalledAppInfo(
        packageName = "com.example.glassos",
        activityName = "SettingsPage",
        componentName = GLASSOS_SETTINGS_COMPONENT,
        label = "Settings",
        isSystemApp = false,
        isBuiltInSettings = true
    )

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    @Volatile
    private var pendingGlassConfig: GlassConfig? = null
    private var glassConfigSaveJob: Job? = null
    private var iconPrewarmJob: Job? = null

    init {
        val startupSafety = CrashGuard.onStartupAttempt(appContext)
        _uiState.update { it.copy(safetyStatus = startupSafety) }

        viewModelScope.launch {
            if (startupSafety.safeModeActive) {
                prefsRepo.resetGlassAndModulesToSafeDefaults(isCrashRecovery = true)
            }
        }

        viewModelScope.launch {
            var lastCity: String? = null
            prefsRepo.prefsFlow.collect { prefs ->
                val effectivePrefs = pendingGlassConfig?.let { pending ->
                    prefs.copy(glassConfig = pending)
                } ?: prefs
                _uiState.update { state ->
                    state.copy(
                        prefs = effectivePrefs,
                        controlCenterOpen = if (!effectivePrefs.controlCenterEnabled) false else state.controlCenterOpen,
                        lockScreenOpen = if (!effectivePrefs.lockScreenEnabled) false else state.lockScreenOpen
                    )
                }
                if (effectivePrefs.weatherCity != lastCity) {
                    lastCity = effectivePrefs.weatherCity
                    refreshWeather(effectivePrefs.weatherCity)
                }
            }
        }

        refreshAppsAndPacks()
        refreshDefaultLauncherStatus()
        refreshVideoWallpaperState()

        viewModelScope.launch {
            delay(2_600L)
            CrashGuard.markStartupStable(appContext)
        }
    }

    fun refreshWeather(city: String = _uiState.value.prefs.weatherCity) {
        viewModelScope.launch {
            _uiState.update { it.copy(weatherState = WeatherLoadState.Loading) }
            val result = OpenMeteoWeatherClient.fetchCityWeather(city)
            _uiState.update { it.copy(weatherState = result) }
        }
    }

    fun setWeatherCity(city: String) {
        val clean = city.trim().ifEmpty { "Colombo" }
        viewModelScope.launch {
            prefsRepo.setWeatherCity(clean)
            refreshWeather(clean)
            showToast("Weather city updated to $clean")
        }
    }

    fun refreshVideoWallpaperState() {
        val exists = VideoWallpaperManager.getActiveVideoFile(appContext) != null
        _uiState.update { it.copy(hasCustomVideoWallpaper = exists) }
    }

    fun importVideoWallpaper(uri: android.net.Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyImporting = true) }
            val result = VideoWallpaperManager.importVideoFromUri(appContext, uri)
            result.fold(
                onSuccess = {
                    val updatedGlass = _uiState.value.prefs.glassConfig.copy(
                        backdropMode = BackdropMode.CUSTOM_VIDEO
                    )
                    prefsRepo.updateGlassConfig(updatedGlass)
                    _uiState.update {
                        it.copy(
                            busyImporting = false,
                            hasCustomVideoWallpaper = true,
                            videoWallpaperVersion = it.videoWallpaperVersion + 1
                        )
                    }
                    showToast("Video live wallpaper applied")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(busyImporting = false) }
                    showToast(err.message ?: "Could not import video")
                }
            )
        }
    }

    fun clearVideoWallpaper() {
        VideoWallpaperManager.clearVideoWallpaper(appContext)
        val current = _uiState.value.prefs.glassConfig
        if (current.backdropMode == BackdropMode.CUSTOM_VIDEO) {
            updateGlassConfig(current.copy(backdropMode = BackdropMode.LIVE_WALLPAPER))
        }
        _uiState.update {
            it.copy(
                hasCustomVideoWallpaper = false,
                videoWallpaperVersion = it.videoWallpaperVersion + 1
            )
        }
        showToast("Video wallpaper removed")
    }

    fun importIconPackZip(uri: android.net.Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(busyImporting = true) }
            val result = iconRepository.importIconPackFromZip(uri)
            result.fold(
                onSuccess = { pack ->
                    iconRepository.clearCache()
                    glassifyProcessor.invalidateCache()
                    val packs = iconRepository.discoverIconPacks()
                    prefsRepo.setSelectedIconPack(pack.packageName)
                    _uiState.update {
                        it.copy(
                            busyImporting = false,
                            discoveredIconPacks = packs
                        )
                    }
                    showToast("Imported & applied ${pack.label}")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(busyImporting = false) }
                    showToast(err.message ?: "ZIP icon pack import failed")
                }
            )
        }
    }

    fun importCustomAppIconImage(componentName: String, uri: android.net.Uri) {
        viewModelScope.launch {
            val result = iconRepository.importCustomAppIconImage(uri)
            result.fold(
                onSuccess = { fileSpec ->
                    glassifyProcessor.invalidateCache()
                    prefsRepo.setPerAppIconOverride(componentName, fileSpec)
                    showToast("Custom app icon applied")
                },
                onFailure = { err ->
                    showToast(err.message ?: "Could not load icon image")
                }
            )
        }
    }

    fun refreshAppsAndPacks() {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingApps = true) }
            val systemApps = iconRepository.loadInstalledApps()
            val allApps = (listOf(builtInSettingsApp) + systemApps).sortedBy { it.label.lowercase() }
            val byComponent = allApps.associateBy { it.componentName }
            val packs = iconRepository.discoverIconPacks()

            _uiState.update { state ->
                state.copy(
                    installedApps = allApps,
                    appsByComponent = byComponent,
                    discoveredIconPacks = packs,
                    loadingApps = false
                )
            }

            val currentPrefs = _uiState.value.prefs
            if (!currentPrefs.layoutInitialized && allApps.isNotEmpty()) {
                seedInitialLayout(systemApps)
            } else {
                ensureSettingsIconOnHome(currentPrefs)
            }

            // Pre-warm LRU icon cache off the UI thread so swipes, Spotlight & App Library render at 0ms
            iconPrewarmJob?.cancel()
            iconPrewarmJob = viewModelScope.launch(Dispatchers.Default) {
                val p = _uiState.value.prefs
                allApps.forEachIndexed { idx, app ->
                    glassifyProcessor.resolveAppIcon(
                        app = app,
                        selectedPackPackage = p.selectedIconPackPackage,
                        perAppIconOverride = p.perAppIconOverrides[app.componentName],
                        glassifyEnabled = p.perAppGlassifyOverrides[app.componentName] ?: p.globalGlassifyEnabled,
                        tintColorArgb = p.glassConfig.tintColorArgb
                    )
                    if (idx % 12 == 11) {
                        yield()
                    }
                }
            }
        }
    }

    private suspend fun ensureSettingsIconOnHome(prefs: LauncherPrefsState) {
        val hasSettings = prefs.homePages.flatten().any {
            (it is HomeGridItemSpec.AppShortcut && it.componentName == GLASSOS_SETTINGS_COMPONENT) ||
                (it is HomeGridItemSpec.Folder && it.appComponents.contains(GLASSOS_SETTINGS_COMPONENT))
        } || prefs.dockComponents.contains(GLASSOS_SETTINGS_COMPONENT)

        if (!hasSettings && prefs.homePages.isNotEmpty()) {
            val pages = prefs.homePages.map { it.toMutableList() }.toMutableList()
            pages[0].add(
                0,
                HomeGridItemSpec.AppShortcut(
                    id = "app_glassos_settings",
                    componentName = GLASSOS_SETTINGS_COMPONENT
                )
            )
            prefsRepo.saveHomeLayout(pages, prefs.dockComponents)
        }
    }

    private suspend fun seedInitialLayout(systemApps: List<InstalledAppInfo>) {
        val dockApps = systemApps.take(4).map { it.componentName }
        val remaining = systemApps.drop(4)

        val folderApps = remaining.take(9).map { it.componentName }
        val page1Direct = remaining.drop(9).take(14).map {
            HomeGridItemSpec.AppShortcut(
                id = "app_${it.packageName}_${UUID.randomUUID()}",
                componentName = it.componentName
            )
        }
        val page1 = buildList {
            add(
                HomeGridItemSpec.AppShortcut(
                    id = "app_glassos_settings",
                    componentName = GLASSOS_SETTINGS_COMPONENT
                )
            )
            if (folderApps.isNotEmpty()) {
                add(
                    HomeGridItemSpec.Folder(
                        id = "folder_utilities",
                        title = "Utilities",
                        appComponents = folderApps
                    )
                )
            }
            addAll(page1Direct)
        }

        val page2 = remaining.drop(23).take(16).map {
            HomeGridItemSpec.AppShortcut(
                id = "app_${it.packageName}_${UUID.randomUUID()}",
                componentName = it.componentName
            )
        }

        val pages = if (page2.isNotEmpty()) listOf(page1, page2) else listOf(page1)
        prefsRepo.saveHomeLayout(pages, dockApps)
    }

    fun refreshDefaultLauncherStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            val isDefault = CrashGuard.safeCall("check_default_home", false) {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                val resolved = appContext.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                resolved?.activityInfo?.packageName == appContext.packageName
            }
            _uiState.update { it.copy(isDefaultLauncher = isDefault) }
        }
    }

    fun buildDefaultLauncherIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = appContext.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun updateGlassConfig(config: GlassConfig) {
        pendingGlassConfig = config
        _uiState.update { state ->
            state.copy(prefs = state.prefs.copy(glassConfig = config))
        }
        glassConfigSaveJob?.cancel()
        glassConfigSaveJob = viewModelScope.launch {
            delay(200L)
            prefsRepo.updateGlassConfig(config)
            if (pendingGlassConfig == config) {
                pendingGlassConfig = null
            }
        }
    }

    fun applyGlassPreset(preset: GlassPreset) {
        val updated = _uiState.value.prefs.glassConfig.withPreset(preset)
        pendingGlassConfig = updated
        glassConfigSaveJob?.cancel()
        _uiState.update { state ->
            state.copy(prefs = state.prefs.copy(glassConfig = updated))
        }
        viewModelScope.launch {
            prefsRepo.updateGlassConfig(updated)
            if (pendingGlassConfig == updated) {
                pendingGlassConfig = null
            }
        }
    }

    fun selectIconPack(packageName: String?) {
        viewModelScope.launch {
            glassifyProcessor.invalidateCache()
            prefsRepo.setSelectedIconPack(packageName)
            showToast(
                if (packageName == null) "Reverted to System Icons"
                else "Applied icon pack"
            )
        }
    }

    fun setGlobalGlassify(enabled: Boolean) {
        viewModelScope.launch {
            glassifyProcessor.invalidateCache()
            prefsRepo.setGlobalGlassify(enabled)
        }
    }

    fun setPerAppGlassify(componentName: String, enabled: Boolean?) {
        viewModelScope.launch {
            glassifyProcessor.invalidateCache()
            prefsRepo.setPerAppGlassifyOverride(componentName, enabled)
        }
    }

    fun setPerAppIconOverride(componentName: String, packPackage: String?, drawableName: String?) {
        viewModelScope.launch {
            glassifyProcessor.invalidateCache()
            val spec = if (!packPackage.isNullOrBlank() && !drawableName.isNullOrBlank()) {
                "$packPackage:$drawableName"
            } else {
                null
            }
            prefsRepo.setPerAppIconOverride(componentName, spec)
        }
    }

    fun openAppCustomizer(app: InstalledAppInfo) {
        _uiState.update { it.copy(customizingApp = app, selectedPackDrawables = emptyList()) }
        val packPkg = _uiState.value.prefs.selectedIconPackPackage
            ?: _uiState.value.discoveredIconPacks.firstOrNull()?.packageName
        if (!packPkg.isNullOrBlank()) {
            viewModelScope.launch {
                val mapping = iconRepository.getOrLoadMapping(packPkg)
                _uiState.update { it.copy(selectedPackDrawables = mapping.distinctDrawables.take(120)) }
            }
        }
    }

    fun loadDrawablesForPack(packPackage: String) {
        viewModelScope.launch {
            val mapping = iconRepository.getOrLoadMapping(packPackage)
            _uiState.update { it.copy(selectedPackDrawables = mapping.distinctDrawables.take(120)) }
        }
    }

    fun closeAppCustomizer() {
        _uiState.update { it.copy(customizingApp = null) }
    }

    fun setControlCenterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setControlCenterEnabled(enabled)
        }
    }

    fun setReplaceSystemControlCenter(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setReplaceSystemControlCenter(enabled)
        }
    }

    fun setLockScreenEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setLockScreenEnabled(enabled)
            if (!enabled) {
                _uiState.update { it.copy(lockScreenOpen = false) }
            }
        }
    }

    fun setGridColumns(columns: Int) {
        val clamped = columns.coerceIn(4, 5)
        _uiState.update { it.copy(prefs = it.prefs.copy(gridColumns = clamped)) }
        viewModelScope.launch {
            prefsRepo.setGridColumns(clamped)
        }
    }

    fun setIconSizeDp(sizeDp: Int) {
        val clamped = sizeDp.coerceIn(50, 68)
        _uiState.update { it.copy(prefs = it.prefs.copy(iconSizeDp = clamped)) }
        viewModelScope.launch {
            prefsRepo.setIconSizeDp(clamped)
        }
    }

    fun setShowAppLabels(show: Boolean) {
        _uiState.update { it.copy(prefs = it.prefs.copy(showAppLabels = show)) }
        viewModelScope.launch {
            prefsRepo.setShowAppLabels(show)
        }
    }

    fun setJiggleEditMode(enabled: Boolean) {
        _uiState.update { it.copy(jiggleEditMode = enabled) }
    }

    fun setTodayEditMode(enabled: Boolean) {
        _uiState.update { it.copy(todayEditMode = enabled) }
    }

    fun dismissTestReminder() {
        viewModelScope.launch {
            prefsRepo.dismissTestReminder()
        }
    }

    fun dismissSafeModeBanner() {
        CrashGuard.clearSafeModeBanner(appContext)
        _uiState.update { it.copy(safetyStatus = it.safetyStatus.copy(safeModeActive = false)) }
    }

    fun resetGlassAndModules() {
        viewModelScope.launch {
            glassifyProcessor.invalidateCache()
            prefsRepo.resetGlassAndModulesToSafeDefaults(isCrashRecovery = false)
            CrashGuard.clearSafeModeBanner(appContext)
            _uiState.update {
                it.copy(
                    safetyStatus = it.safetyStatus.copy(safeModeActive = false),
                    controlCenterOpen = false,
                    lockScreenOpen = false
                )
            }
            showToast("Glass & module settings reset to safe defaults")
        }
    }

    fun openSpotlight() {
        _uiState.update {
            it.copy(
                spotlightOpen = true,
                controlCenterOpen = false,
                settingsOpen = false,
                jiggleEditMode = false,
                todayEditMode = false
            )
        }
    }

    fun closeSpotlight() {
        _uiState.update { it.copy(spotlightOpen = false) }
    }

    fun openSettings() {
        _uiState.update {
            it.copy(
                settingsOpen = true,
                controlCenterOpen = false,
                spotlightOpen = false,
                jiggleEditMode = false,
                todayEditMode = false
            )
        }
    }

    fun closeSettings() {
        _uiState.update { it.copy(settingsOpen = false) }
    }

    fun setControlCenterOpen(open: Boolean) {
        if (open && !_uiState.value.prefs.controlCenterEnabled) {
            showToast("Control Center is disabled in Settings")
            return
        }
        _uiState.update { it.copy(controlCenterOpen = open, settingsOpen = false, spotlightOpen = false) }
    }

    fun setLockScreenOpen(open: Boolean) {
        if (open && !_uiState.value.prefs.lockScreenEnabled) {
            showToast("Enable Lock Screen in Settings first")
            return
        }
        _uiState.update {
            it.copy(
                lockScreenOpen = open,
                controlCenterOpen = false,
                spotlightOpen = false,
                settingsOpen = false
            )
        }
    }

    fun openFolder(folderId: String?) {
        _uiState.update { it.copy(activeFolderId = folderId) }
    }

    fun addAppToHome(componentName: String, pageIndex: Int = 0) {
        viewModelScope.launch {
            val pages = _uiState.value.prefs.homePages.map { it.toMutableList() }.toMutableList()
            if (pages.isEmpty()) pages.add(mutableListOf())
            val safeIndex = pageIndex.coerceIn(0, pages.lastIndex)
            val alreadyOnPage = pages[safeIndex].any {
                it is HomeGridItemSpec.AppShortcut && it.componentName == componentName
            }
            if (alreadyOnPage) {
                showToast("Already on Home screen")
                return@launch
            }
            pages[safeIndex].add(
                HomeGridItemSpec.AppShortcut(
                    id = "app_${UUID.randomUUID()}",
                    componentName = componentName
                )
            )
            prefsRepo.saveHomeLayout(pages, _uiState.value.prefs.dockComponents)
            showToast("Added to Home Screen")
        }
    }

    fun removeItemFromHome(pageIndex: Int, itemId: String) {
        val pages = _uiState.value.prefs.homePages.map { it.toMutableList() }.toMutableList()
        if (pageIndex in pages.indices) {
            val page = pages[pageIndex]
            val idx = page.indexOfFirst { it.id == itemId }
            if (idx >= 0) {
                val item = page[idx]
                if (item is HomeGridItemSpec.Widget) {
                    page.removeAt(idx)
                } else {
                    page[idx] = HomeGridItemSpec.EmptySpace(id = "spacer_${UUID.randomUUID()}")
                }
                pages[pageIndex] = trimTrailingSpacers(page).toMutableList()
                val dock = _uiState.value.prefs.dockComponents
                _uiState.update { it.copy(prefs = it.prefs.copy(homePages = pages)) }
                viewModelScope.launch {
                    prefsRepo.saveHomeLayout(pages, dock)
                }
            }
        }
    }

    fun moveOrPlaceItemOnPage(
        sourcePageIndex: Int?,
        sourceItemId: String?,
        sourceDockComponent: String?,
        targetPageIndex: Int,
        targetSlotIndex: Int
    ) {
        val prefs = _uiState.value.prefs
        val pages = prefs.homePages.map { it.toMutableList() }.toMutableList()
        val dock = prefs.dockComponents.toMutableList()
        while (pages.size <= targetPageIndex) {
            pages.add(mutableListOf())
        }

        val movedItem: HomeGridItemSpec = when {
            sourcePageIndex != null && sourceItemId != null -> {
                val srcPage = pages.getOrNull(sourcePageIndex) ?: return
                val srcIdx = srcPage.indexOfFirst { it.id == sourceItemId }
                if (srcIdx < 0) return
                val item = srcPage[srcIdx]
                if (sourcePageIndex == targetPageIndex) {
                    val destPage = pages[targetPageIndex]
                    val clampedTarget = targetSlotIndex.coerceIn(0, 23)
                    if (clampedTarget == srcIdx) return
                    while (destPage.size <= clampedTarget) {
                        destPage.add(HomeGridItemSpec.EmptySpace(id = "spacer_${UUID.randomUUID()}"))
                    }
                    val targetExisting = destPage[clampedTarget]
                    if (targetExisting is HomeGridItemSpec.EmptySpace) {
                        destPage[clampedTarget] = item
                        destPage[srcIdx] = HomeGridItemSpec.EmptySpace(id = "spacer_${UUID.randomUUID()}")
                    } else {
                        destPage.removeAt(srcIdx)
                        val insertAt = clampedTarget.coerceIn(0, destPage.size)
                        destPage.add(insertAt, item)
                    }
                    pages[targetPageIndex] = trimTrailingSpacers(destPage).toMutableList()
                    _uiState.update { it.copy(prefs = it.prefs.copy(homePages = pages, dockComponents = dock)) }
                    viewModelScope.launch {
                        prefsRepo.saveHomeLayout(pages, dock)
                    }
                    return
                } else {
                    srcPage[srcIdx] = HomeGridItemSpec.EmptySpace(id = "spacer_${UUID.randomUUID()}")
                    pages[sourcePageIndex] = trimTrailingSpacers(srcPage).toMutableList()
                    item
                }
            }
            sourceDockComponent != null -> {
                if (!dock.remove(sourceDockComponent)) return
                HomeGridItemSpec.AppShortcut(
                    id = "app_${UUID.randomUUID()}",
                    componentName = sourceDockComponent
                )
            }
            else -> return
        }

        val destPage = pages[targetPageIndex]
        val clampedTarget = targetSlotIndex.coerceIn(0, 23)
        while (destPage.size <= clampedTarget) {
            destPage.add(HomeGridItemSpec.EmptySpace(id = "spacer_${UUID.randomUUID()}"))
        }
        if (destPage[clampedTarget] is HomeGridItemSpec.EmptySpace) {
            destPage[clampedTarget] = movedItem
        } else {
            destPage.add(clampedTarget, movedItem)
        }
        pages[targetPageIndex] = trimTrailingSpacers(destPage).toMutableList()
        _uiState.update { it.copy(prefs = it.prefs.copy(homePages = pages, dockComponents = dock)) }
        viewModelScope.launch {
            prefsRepo.saveHomeLayout(pages, dock)
        }
    }

    fun moveAppToDockFromDrag(
        sourcePageIndex: Int?,
        sourceItemId: String?,
        componentName: String
    ) {
        val prefs = _uiState.value.prefs
        val pages = prefs.homePages.map { it.toMutableList() }.toMutableList()
        val dock = prefs.dockComponents.toMutableList()

        if (sourcePageIndex != null && sourceItemId != null && sourcePageIndex in pages.indices) {
            val srcPage = pages[sourcePageIndex]
            val idx = srcPage.indexOfFirst { it.id == sourceItemId }
            if (idx >= 0) {
                srcPage[idx] = HomeGridItemSpec.EmptySpace(id = "spacer_${UUID.randomUUID()}")
                pages[sourcePageIndex] = trimTrailingSpacers(srcPage).toMutableList()
            }
        }

        dock.remove(componentName)
        if (dock.size >= 4) {
            val displaced = dock.removeAt(dock.lastIndex)
            val mainIdx = prefs.permanentHomePageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
            if (pages.isNotEmpty()) {
                pages[mainIdx].add(
                    HomeGridItemSpec.AppShortcut(
                        id = "app_${UUID.randomUUID()}",
                        componentName = displaced
                    )
                )
            }
        }
        dock.add(componentName)
        _uiState.update { it.copy(prefs = it.prefs.copy(homePages = pages, dockComponents = dock)) }
        viewModelScope.launch {
            prefsRepo.saveHomeLayout(pages, dock)
        }
        showToast("Moved to Dock")
    }

    fun mergeAppsIntoFolder(
        sourcePageIndex: Int?,
        sourceItemId: String?,
        sourceComponent: String,
        targetPageIndex: Int,
        targetItemId: String
    ) {
        val state = _uiState.value
        val prefs = state.prefs
        val pages = prefs.homePages.map { it.toMutableList() }.toMutableList()
        val dock = prefs.dockComponents.toMutableList()
        if (targetPageIndex !in pages.indices) return

        val targetPage = pages[targetPageIndex]
        val targetIdx = targetPage.indexOfFirst { it.id == targetItemId }
        if (targetIdx < 0) return

        val targetItem = targetPage[targetIdx]
        if (targetItem is HomeGridItemSpec.AppShortcut && targetItem.componentName == sourceComponent) {
            return
        }

        if (sourcePageIndex != null && sourceItemId != null && sourcePageIndex in pages.indices) {
            val srcPage = pages[sourcePageIndex]
            val srcIdx = srcPage.indexOfFirst { it.id == sourceItemId }
            if (srcIdx >= 0) {
                srcPage[srcIdx] = HomeGridItemSpec.EmptySpace(id = "spacer_${UUID.randomUUID()}")
            }
        } else {
            dock.remove(sourceComponent)
        }

        var createdFolderId: String? = null
        when (targetItem) {
            is HomeGridItemSpec.AppShortcut -> {
                val targetApp = state.appsByComponent[targetItem.componentName]
                val sourceApp = state.appsByComponent[sourceComponent]
                val folderTitle = if (targetApp != null && sourceApp != null && targetApp.category == sourceApp.category) {
                    targetApp.category.title
                } else {
                    "Folder"
                }
                val folder = HomeGridItemSpec.Folder(
                    id = "folder_${UUID.randomUUID()}",
                    title = folderTitle,
                    appComponents = listOf(targetItem.componentName, sourceComponent).distinct()
                )
                targetPage[targetIdx] = folder
                createdFolderId = folder.id
            }
            is HomeGridItemSpec.Folder -> {
                val updated = if (targetItem.appComponents.contains(sourceComponent)) {
                    targetItem
                } else {
                    targetItem.copy(appComponents = targetItem.appComponents + sourceComponent)
                }
                targetPage[targetIdx] = updated
                showToast("Added to ${targetItem.title}")
            }
            else -> return
        }

        for (i in pages.indices) {
            pages[i] = trimTrailingSpacers(pages[i]).toMutableList()
        }
        _uiState.update { stateNow ->
            stateNow.copy(
                prefs = stateNow.prefs.copy(homePages = pages, dockComponents = dock),
                activeFolderId = createdFolderId ?: stateNow.activeFolderId
            )
        }
        viewModelScope.launch {
            prefsRepo.saveHomeLayout(pages, dock)
        }
    }

    private fun trimTrailingSpacers(items: List<HomeGridItemSpec>): List<HomeGridItemSpec> {
        val lastReal = items.indexOfLast { it !is HomeGridItemSpec.EmptySpace }
        return if (lastReal < 0) emptyList() else items.subList(0, lastReal + 1)
    }

    fun addAppToDock(componentName: String) {
        viewModelScope.launch {
            val dock = _uiState.value.prefs.dockComponents.toMutableList()
            if (dock.contains(componentName)) {
                showToast("Already in Dock")
                return@launch
            }
            if (dock.size >= 4) {
                dock.removeAt(dock.lastIndex)
            }
            dock.add(componentName)
            prefsRepo.saveHomeLayout(_uiState.value.prefs.homePages, dock)
            showToast("Added to Dock")
        }
    }

    fun removeAppFromDock(componentName: String) {
        viewModelScope.launch {
            val dock = _uiState.value.prefs.dockComponents.toMutableList()
            dock.remove(componentName)
            prefsRepo.saveHomeLayout(_uiState.value.prefs.homePages, dock)
        }
    }

    fun createFolderFromApp(pageIndex: Int, sourceItemId: String, firstComponent: String) {
        viewModelScope.launch {
            val pages = _uiState.value.prefs.homePages.map { it.toMutableList() }.toMutableList()
            if (pageIndex !in pages.indices) return@launch
            val idx = pages[pageIndex].indexOfFirst { it.id == sourceItemId }
            if (idx >= 0) {
                val folder = HomeGridItemSpec.Folder(
                    id = "folder_${UUID.randomUUID()}",
                    title = "Folder",
                    appComponents = listOf(firstComponent)
                )
                pages[pageIndex][idx] = folder
                prefsRepo.saveHomeLayout(pages, _uiState.value.prefs.dockComponents)
                _uiState.update { it.copy(activeFolderId = folder.id) }
            }
        }
    }

    fun addAppToFolder(folderId: String, componentName: String) {
        viewModelScope.launch {
            val pages = _uiState.value.prefs.homePages.map { page ->
                page.map { item ->
                    if (item is HomeGridItemSpec.Folder && item.id == folderId) {
                        if (item.appComponents.contains(componentName)) item
                        else item.copy(appComponents = item.appComponents + componentName)
                    } else item
                }
            }
            prefsRepo.saveHomeLayout(pages, _uiState.value.prefs.dockComponents)
        }
    }

    fun removeAppFromFolder(folderId: String, componentName: String) {
        viewModelScope.launch {
            val pages = _uiState.value.prefs.homePages.map { page ->
                page.mapNotNull { item ->
                    if (item is HomeGridItemSpec.Folder && item.id == folderId) {
                        val updated = item.appComponents.filterNot { it == componentName }
                        if (updated.isEmpty()) null else item.copy(appComponents = updated)
                    } else item
                }
            }
            prefsRepo.saveHomeLayout(pages, _uiState.value.prefs.dockComponents)
        }
    }

    fun renameFolder(folderId: String, newTitle: String) {
        viewModelScope.launch {
            val clean = newTitle.trim().ifEmpty { "Folder" }.take(24)
            val pages = _uiState.value.prefs.homePages.map { page ->
                page.map { item ->
                    if (item is HomeGridItemSpec.Folder && item.id == folderId) {
                        item.copy(title = clean)
                    } else item
                }
            }
            prefsRepo.saveHomeLayout(pages, _uiState.value.prefs.dockComponents)
        }
    }

    fun addNewHomePage() {
        viewModelScope.launch {
            val pages = _uiState.value.prefs.homePages.toMutableList()
            pages.add(emptyList())
            prefsRepo.saveHomeLayout(pages, _uiState.value.prefs.dockComponents)
            showToast("Added Home Screen page")
        }
    }

    fun addNewHomePageForDrag(): Int {
        val prefs = _uiState.value.prefs
        val pages = prefs.homePages.toMutableList()
        val newIndex = pages.size
        pages.add(emptyList())
        _uiState.update { state ->
            state.copy(prefs = state.prefs.copy(homePages = pages))
        }
        viewModelScope.launch {
            prefsRepo.saveHomeLayout(pages, prefs.dockComponents)
        }
        return newIndex
    }

    fun setPermanentHomePage(pageIndex: Int) {
        val pages = _uiState.value.prefs.homePages
        if (pageIndex !in pages.indices) return
        viewModelScope.launch {
            prefsRepo.setPermanentHomePageIndex(pageIndex)
            showToast("Page ${pageIndex + 1} set as Permanent Home")
        }
    }

    fun removeExtraHomePage(pageIndex: Int) {
        val prefs = _uiState.value.prefs
        val pages = prefs.homePages.toMutableList()
        if (pages.size <= 1 || pageIndex == prefs.permanentHomePageIndex) {
            showToast("Permanent Home screen cannot be removed")
            return
        }
        if (pageIndex !in pages.indices) return
        val removedItems = pages.removeAt(pageIndex).filter { it !is HomeGridItemSpec.EmptySpace }
        val updatedPermanent = if (pageIndex < prefs.permanentHomePageIndex) {
            (prefs.permanentHomePageIndex - 1).coerceAtLeast(0)
        } else {
            prefs.permanentHomePageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
        }
        if (removedItems.isNotEmpty()) {
            val target = pages[updatedPermanent].toMutableList()
            target.addAll(removedItems)
            pages[updatedPermanent] = target
        }
        viewModelScope.launch {
            prefsRepo.saveHomeLayout(pages, prefs.dockComponents, updatedPermanent)
            showToast(
                if (removedItems.isNotEmpty()) "Page removed — apps moved to Permanent Home"
                else "Removed page"
            )
        }
    }

    fun requestScrollToPermanentHome() {
        _uiState.update { it.copy(goToPermanentHomeSignal = it.goToPermanentHomeSignal + 1) }
    }

    fun launchApp(app: InstalledAppInfo) {
        if (app.isBuiltInSettings) {
            openSettings()
            return
        }
        val launched = CrashGuard.safeCall("launch_${app.packageName}", false) {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            appContext.startActivity(intent)
            true
        }
        if (!launched) {
            showToast("Could not launch ${app.label}")
        }
    }

    fun openAppInfo(app: InstalledAppInfo) {
        if (app.isBuiltInSettings) {
            openSettings()
            return
        }
        val opened = CrashGuard.safeCall("app_info_${app.packageName}", false) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            appContext.startActivity(intent)
            true
        }
        if (!opened) {
            showToast("Unable to open system info for ${app.label}")
        }
    }

    fun rateAppOnPlayStore(app: InstalledAppInfo) {
        val targetPkg = if (app.isBuiltInSettings) appContext.packageName else app.packageName
        val openedMarket = CrashGuard.safeCall("rate_play_market_$targetPkg", false) {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$targetPkg")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            appContext.startActivity(marketIntent)
            true
        }
        if (!openedMarket) {
            val openedWeb = CrashGuard.safeCall("rate_play_web_$targetPkg", false) {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$targetPkg")
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                appContext.startActivity(webIntent)
                true
            }
            if (!openedWeb) {
                showToast("Play Store is unavailable for ${app.label}")
            }
        }
    }

    fun uninstallApp(app: InstalledAppInfo) {
        if (app.isBuiltInSettings) {
            showToast("Built-in GlassOS Settings cannot be uninstalled")
            return
        }
        if (app.isSystemApp) {
            showToast("System apps cannot be uninstalled — opening App Info")
            openAppInfo(app)
            return
        }
        val launched = CrashGuard.safeCall("uninstall_${app.packageName}", false) {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", app.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            appContext.startActivity(intent)
            true
        }
        if (!launched) {
            openAppInfo(app)
        }
    }

    fun openAppContextMenu(target: AppContextMenuTarget?) {
        _uiState.update { it.copy(appContextMenuTarget = target) }
    }

    fun openWidgetGallery(pageIndex: Int = 0, forTodayView: Boolean = false) {
        _uiState.update {
            it.copy(
                widgetGalleryOpen = true,
                widgetGalleryPageIndex = pageIndex,
                widgetGalleryIsTodayView = forTodayView,
                appContextMenuTarget = null
            )
        }
    }

    fun closeWidgetGallery() {
        _uiState.update { it.copy(widgetGalleryOpen = false) }
    }

    fun addWidgetToHome(
        type: GlassWidgetType,
        spanColumns: Int,
        glassifyEnabled: Boolean,
        customTintArgb: Long?,
        pageIndex: Int = _uiState.value.widgetGalleryPageIndex
    ) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.widgetGalleryIsTodayView) {
                val widget = HomeGridItemSpec.Widget(
                    id = "today_${type.name.lowercase()}_${UUID.randomUUID()}",
                    widgetType = type,
                    spanColumns = spanColumns.coerceIn(2, 4),
                    glassifyEnabled = glassifyEnabled,
                    customTintArgb = customTintArgb
                )
                val updated = listOf(widget) + state.prefs.todayViewWidgets
                prefsRepo.saveTodayViewWidgets(updated)
                _uiState.update { it.copy(widgetGalleryOpen = false) }
                showToast("Added ${type.displayName} to Today View")
                return@launch
            }

            val pages = state.prefs.homePages.map { it.toMutableList() }.toMutableList()
            if (pages.isEmpty()) pages.add(mutableListOf())
            val safeIndex = pageIndex.coerceIn(0, pages.lastIndex)
            val widget = HomeGridItemSpec.Widget(
                id = "widget_${type.name.lowercase()}_${UUID.randomUUID()}",
                widgetType = type,
                spanColumns = spanColumns.coerceIn(2, state.prefs.gridColumns),
                glassifyEnabled = glassifyEnabled,
                customTintArgb = customTintArgb
            )
            pages[safeIndex].add(0, widget)
            prefsRepo.saveHomeLayout(pages, state.prefs.dockComponents)
            _uiState.update { it.copy(widgetGalleryOpen = false) }
            showToast("Added ${type.displayName} widget")
        }
    }

    fun removeTodayViewWidget(widgetId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.prefs.todayViewWidgets.filterNot { it.id == widgetId }
            prefsRepo.saveTodayViewWidgets(updated)
        }
    }

    fun resetTodayViewWidgets() {
        viewModelScope.launch {
            val defaults = com.example.safety.defaultTodayViewWidgets()
            prefsRepo.saveTodayViewWidgets(defaults)
            showToast("Restored default Today View widgets")
        }
    }

    fun updateWidgetItem(
        widgetId: String,
        transform: (HomeGridItemSpec.Widget) -> HomeGridItemSpec.Widget
    ) {
        viewModelScope.launch {
            val prefs = _uiState.value.prefs
            var foundInToday = false
            val updatedToday = prefs.todayViewWidgets.map { widget ->
                if (widget.id == widgetId) {
                    foundInToday = true
                    transform(widget)
                } else widget
            }
            if (foundInToday) {
                prefsRepo.saveTodayViewWidgets(updatedToday)
            } else {
                val pages = prefs.homePages.map { page ->
                    page.map { item ->
                        if (item is HomeGridItemSpec.Widget && item.id == widgetId) {
                            transform(item)
                        } else item
                    }
                }
                prefsRepo.saveHomeLayout(pages, prefs.dockComponents)
            }
        }
    }

    fun importWidgetPhoto(widgetId: String, uri: android.net.Uri) {
        viewModelScope.launch {
            val result = iconRepository.importCustomAppIconImage(uri)
            result.fold(
                onSuccess = { fileSpec ->
                    updateWidgetItem(widgetId) { it.copy(photoFileName = fileSpec) }
                    showToast("Updated Glass Photo widget")
                },
                onFailure = {
                    showToast("Could not load selected photo")
                }
            )
        }
    }

    fun cycleGlassPresetFromWidget() {
        val presets = GlassPreset.entries
        val currentName = _uiState.value.prefs.glassConfig.activePresetName
        val idx = presets.indexOfFirst { it.displayName == currentName }
        val next = presets[(idx + 1) % presets.size]
        applyGlassPreset(next)
        showToast("Glass Preset: ${next.displayName}")
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
