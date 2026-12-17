package com.example

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.controlcenter.ControlCenterOverlay
import com.example.controlcenter.GlassControlCenterTileService
import com.example.lockscreen.LockScreenOverlay
import com.example.safety.CrashGuard
import com.example.safety.HomeGridItemSpec
import com.example.ui.AppContextMenuTarget
import com.example.ui.GlassLauncherViewModel
import com.example.ui.drawer.AppDrawerSheet
import com.example.ui.glass.BackdropMode
import com.example.ui.glass.DemoAuroraBackdrop
import com.example.ui.glass.LiquidGlassPill
import com.example.ui.glass.LocalGlassConfig
import com.example.ui.glass.applyWindowBackgroundBlurSafely
import com.example.ui.home.ExpandedGlassFolderOverlay
import com.example.ui.home.GlassAppContextMenuOverlay
import com.example.ui.home.GlassWidgetGallerySheet
import com.example.ui.home.HomeScreen
import com.example.ui.settings.GlassSettingsSheet
import com.example.ui.settings.PerAppIconCustomizerDialog
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassOSLauncherTheme
import com.example.wallpaper.VideoWallpaperBackdrop
import com.example.wallpaper.VideoWallpaperManager
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: GlassLauncherViewModel by viewModels()

    private val defaultLauncherResult = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDefaultLauncherStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        handleLaunchIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val glassConfig = uiState.prefs.glassConfig
            val overlayActive = uiState.spotlightOpen ||
                uiState.settingsOpen ||
                uiState.controlCenterOpen ||
                uiState.lockScreenOpen ||
                uiState.widgetGalleryOpen ||
                uiState.activeFolderId != null

            LaunchedEffect(glassConfig.blurRadiusDp, overlayActive) {
                applyWindowBackgroundBlurSafely(
                    activity = this@MainActivity,
                    blurRadiusDp = glassConfig.blurRadiusDp,
                    overlayActive = overlayActive
                )
            }

            LaunchedEffect(uiState.toastMessage) {
                if (uiState.toastMessage != null) {
                    delay(2_400L)
                    viewModel.clearToast()
                }
            }

            val activeFolder = remember(uiState.activeFolderId, uiState.prefs.homePages) {
                val id = uiState.activeFolderId ?: return@remember null
                uiState.prefs.homePages.flatten()
                    .filterIsInstance<HomeGridItemSpec.Folder>()
                    .firstOrNull { it.id == id }
            }

            val replaceControlCenter = uiState.prefs.controlCenterEnabled &&
                uiState.prefs.replaceSystemControlCenter &&
                !uiState.settingsOpen

            LaunchedEffect(replaceControlCenter) {
                CrashGuard.safeCall("system_status_bar_toggle", Unit) {
                    val controller = WindowInsetsControllerCompat(window, window.decorView)
                    if (replaceControlCenter) {
                        controller.systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsetsCompat.Type.statusBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.statusBars())
                    }
                }
            }

            GlassOSLauncherTheme {
                CompositionLocalProvider(LocalGlassConfig provides glassConfig) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(
                                uiState.prefs.controlCenterEnabled,
                                uiState.prefs.replaceSystemControlCenter,
                                overlayActive,
                                uiState.jiggleEditMode,
                                uiState.todayEditMode
                            ) {
                                if (!uiState.prefs.controlCenterEnabled ||
                                    !uiState.prefs.replaceSystemControlCenter ||
                                    overlayActive ||
                                    uiState.jiggleEditMode ||
                                    uiState.todayEditMode
                                ) {
                                    return@pointerInput
                                }
                                awaitPointerEventScope {
                                    val topEdgePx = 110.dp.toPx()
                                    val triggerDragPx = 34.dp.toPx()
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                                        if (down != null &&
                                            down.position.y <= topEdgePx &&
                                            down.position.x >= size.width * 0.48f
                                        ) {
                                            val startY = down.position.y
                                            while (true) {
                                                val moveEvent = awaitPointerEvent(PointerEventPass.Initial)
                                                val move = moveEvent.changes.firstOrNull { it.id == down.id }
                                                    ?: break
                                                if (!move.pressed) break
                                                if (move.position.y - startY > triggerDragPx) {
                                                    move.consume()
                                                    viewModel.setControlCenterOpen(true)
                                                    break
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        when (glassConfig.backdropMode) {
                            BackdropMode.DEMO_AURORA -> DemoAuroraBackdrop()
                            BackdropMode.CUSTOM_VIDEO -> VideoWallpaperBackdrop(
                                videoVersion = uiState.videoWallpaperVersion
                            )
                            BackdropMode.LIVE_WALLPAPER -> Unit
                        }

                        HomeScreen(
                            uiState = uiState,
                            processor = viewModel.glassifyProcessor,
                            iconRepository = viewModel.iconRepository,
                            onLaunchApp = viewModel::launchApp,
                            onOpenContextMenu = viewModel::openAppContextMenu,
                            onOpenSpotlight = viewModel::openSpotlight,
                            onOpenControlCenter = { viewModel.setControlCenterOpen(true) },
                            onOpenLockScreen = { viewModel.setLockScreenOpen(true) },
                            onOpenFolder = viewModel::openFolder,
                            onRemoveHomeItem = viewModel::removeItemFromHome,
                            onUpdateWidget = viewModel::updateWidgetItem,
                            onImportWidgetPhoto = viewModel::importWidgetPhoto,
                            onCycleGlassPreset = viewModel::cycleGlassPresetFromWidget,
                            onOpenWidgetGallery = viewModel::openWidgetGallery,
                            onAddNewPage = viewModel::addNewHomePage,
                            onAddNewPageForDrag = viewModel::addNewHomePageForDrag,
                            onSetPermanentHomePage = viewModel::setPermanentHomePage,
                            onRemoveExtraHomePage = viewModel::removeExtraHomePage,
                            onCustomizeApp = viewModel::openAppCustomizer,
                            onMoveOrPlaceItem = viewModel::moveOrPlaceItemOnPage,
                            onMoveAppToDock = viewModel::moveAppToDockFromDrag,
                            onMergeAppsIntoFolder = viewModel::mergeAppsIntoFolder,
                            onSetJiggleMode = viewModel::setJiggleEditMode,
                            onSetTodayEditMode = viewModel::setTodayEditMode,
                            onRemoveTodayWidget = viewModel::removeTodayViewWidget,
                            onResetTodayWidgets = viewModel::resetTodayViewWidgets,
                            onSetWeatherCity = viewModel::setWeatherCity,
                            onRefreshWeather = { viewModel.refreshWeather() },
                            onDismissSafeMode = viewModel::dismissSafeModeBanner,
                            onResetSafeDefaults = viewModel::resetGlassAndModules,
                            onOpenSettings = viewModel::openSettings
                        )

                        ExpandedGlassFolderOverlay(
                            folder = activeFolder,
                            installedApps = uiState.installedApps,
                            appsByComponent = uiState.appsByComponent,
                            prefs = uiState.prefs,
                            processor = viewModel.glassifyProcessor,
                            onDismiss = { viewModel.openFolder(null) },
                            onLaunchApp = viewModel::launchApp,
                            onRenameFolder = viewModel::renameFolder,
                            onAddAppToFolder = viewModel::addAppToFolder,
                            onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                            onOpenContextMenu = { app ->
                                viewModel.openAppContextMenu(
                                    AppContextMenuTarget(
                                        app = app,
                                        isDockItem = uiState.prefs.dockComponents.contains(app.componentName)
                                    )
                                )
                            }
                        )

                        AppDrawerSheet(
                            visible = uiState.spotlightOpen,
                            uiState = uiState,
                            processor = viewModel.glassifyProcessor,
                            onDismiss = viewModel::closeSpotlight,
                            onLaunchApp = viewModel::launchApp,
                            onOpenContextMenu = { app ->
                                viewModel.openAppContextMenu(
                                    AppContextMenuTarget(
                                        app = app,
                                        isDockItem = uiState.prefs.dockComponents.contains(app.componentName)
                                    )
                                )
                            }
                        )

                        GlassWidgetGallerySheet(
                            visible = uiState.widgetGalleryOpen,
                            glassConfig = glassConfig,
                            gridColumns = uiState.prefs.gridColumns,
                            onAddWidget = viewModel::addWidgetToHome,
                            onDismiss = viewModel::closeWidgetGallery
                        )

                        val menuTarget = uiState.appContextMenuTarget
                        GlassAppContextMenuOverlay(
                            target = menuTarget,
                            prefs = uiState.prefs,
                            onDismiss = { viewModel.openAppContextMenu(null) },
                            onEditHomeScreen = { viewModel.setJiggleEditMode(true) },
                            onCustomizeIcon = {
                                menuTarget?.app?.let(viewModel::openAppCustomizer)
                            },
                            onToggleDock = {
                                menuTarget?.app?.componentName?.let { comp ->
                                    if (uiState.prefs.dockComponents.contains(comp)) {
                                        viewModel.removeAppFromDock(comp)
                                    } else {
                                        viewModel.addAppToDock(comp)
                                    }
                                }
                            },
                            onAddToHome = if (menuTarget?.pageIndex == null && menuTarget != null) {
                                { viewModel.addAppToHome(menuTarget.app.componentName) }
                            } else null,
                            onCreateFolder = if (menuTarget?.pageIndex != null && menuTarget.itemId != null) {
                                {
                                    viewModel.createFolderFromApp(
                                        menuTarget.pageIndex,
                                        menuTarget.itemId,
                                        menuTarget.app.componentName
                                    )
                                }
                            } else null,
                            onRateOnPlayStore = {
                                menuTarget?.app?.let(viewModel::rateAppOnPlayStore)
                            },
                            onAppInfo = {
                                menuTarget?.app?.let(viewModel::openAppInfo)
                            },
                            onRemoveFromHome = if (menuTarget?.pageIndex != null && menuTarget.itemId != null) {
                                {
                                    viewModel.removeItemFromHome(menuTarget.pageIndex, menuTarget.itemId)
                                }
                            } else null,
                            onUninstallApp = {
                                menuTarget?.app?.let(viewModel::uninstallApp)
                            }
                        )

                        ControlCenterOverlay(
                            visible = uiState.controlCenterOpen && uiState.prefs.controlCenterEnabled,
                            glassConfig = glassConfig,
                            lockScreenEnabled = uiState.prefs.lockScreenEnabled,
                            onDismiss = { viewModel.setControlCenterOpen(false) },
                            onOpenSettings = viewModel::openSettings,
                            onOpenLockScreen = { viewModel.setLockScreenOpen(true) },
                            onShowMessage = viewModel::showToast
                        )

                        GlassSettingsSheet(
                            visible = uiState.settingsOpen,
                            uiState = uiState,
                            processor = viewModel.glassifyProcessor,
                            onDismiss = viewModel::closeSettings,
                            onUpdateGlassConfig = viewModel::updateGlassConfig,
                            onApplyPreset = viewModel::applyGlassPreset,
                            onSelectIconPack = viewModel::selectIconPack,
                            onImportIconPackZip = viewModel::importIconPackZip,
                            onSetGlobalGlassify = viewModel::setGlobalGlassify,
                            onRescanAppsAndPacks = viewModel::refreshAppsAndPacks,
                            onOpenPerAppCustomizer = viewModel::openAppCustomizer,
                            onPickVideoWallpaper = viewModel::importVideoWallpaper,
                            onClearVideoWallpaper = viewModel::clearVideoWallpaper,
                            onApplySystemLiveWallpaper = {
                                val launched = CrashGuard.safeCall("system_live_wallpaper_picker", false) {
                                    startActivity(VideoWallpaperManager.buildSystemLiveWallpaperIntent(this@MainActivity))
                                    true
                                }
                                if (!launched) {
                                    viewModel.showToast("Open Android Wallpaper settings to select GlassOS Live Video")
                                }
                            },
                            onSetGridColumns = viewModel::setGridColumns,
                            onSetIconSizeDp = viewModel::setIconSizeDp,
                            onSetShowAppLabels = viewModel::setShowAppLabels,
                            onEnterJiggleMode = { viewModel.setJiggleEditMode(true) },
                            onSetControlCenterEnabled = viewModel::setControlCenterEnabled,
                            onSetReplaceSystemControlCenter = viewModel::setReplaceSystemControlCenter,
                            onPinQuickSettingsTile = { requestPinControlCenterTile() },
                            onSetLockScreenEnabled = viewModel::setLockScreenEnabled,
                            onPreviewControlCenter = {
                                viewModel.closeSettings()
                                viewModel.setControlCenterOpen(true)
                            },
                            onPreviewLockScreen = { viewModel.setLockScreenOpen(true) },
                            onRequestSetDefaultLauncher = {
                                val launched = CrashGuard.safeCall("default_launcher_intent", false) {
                                    defaultLauncherResult.launch(viewModel.buildDefaultLauncherIntent())
                                    true
                                }
                                if (!launched) {
                                    viewModel.showToast("Open Android Settings > Apps > Default Home App")
                                }
                            },
                            onResetGlassAndModules = viewModel::resetGlassAndModules
                        )

                        PerAppIconCustomizerDialog(
                            app = uiState.customizingApp,
                            prefs = uiState.prefs,
                            discoveredPacks = uiState.discoveredIconPacks,
                            selectedPackDrawables = uiState.selectedPackDrawables,
                            iconRepository = viewModel.iconRepository,
                            processor = viewModel.glassifyProcessor,
                            onLoadDrawablesForPack = viewModel::loadDrawablesForPack,
                            onSetPerAppGlassify = viewModel::setPerAppGlassify,
                            onSetPerAppIcon = viewModel::setPerAppIconOverride,
                            onImportCustomIconImage = viewModel::importCustomAppIconImage,
                            onDismiss = viewModel::closeAppCustomizer
                        )

                        LockScreenOverlay(
                            visible = uiState.lockScreenOpen && uiState.prefs.lockScreenEnabled,
                            glassConfig = glassConfig,
                            weatherState = uiState.weatherState,
                            onUnlock = { viewModel.setLockScreenOpen(false) },
                            onShowMessage = viewModel::showToast
                        )

                        AnimatedVisibility(
                            visible = uiState.toastMessage != null,
                            enter = slideInVertically { -it } + fadeIn(),
                            exit = slideOutVertically { -it } + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 12.dp)
                        ) {
                            uiState.toastMessage?.let { msg ->
                                LiquidGlassPill(config = glassConfig) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FrostWhite,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDefaultLauncherStatus()
        viewModel.refreshAppsAndPacks()
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.action == GlassControlCenterTileService.ACTION_OPEN_CONTROL_CENTER) {
            viewModel.setControlCenterOpen(true)
        } else if (intent?.categories?.contains(Intent.CATEGORY_HOME) == true) {
            viewModel.requestScrollToPermanentHome()
        }
    }

    private fun requestPinControlCenterTile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val statusBarManager = getSystemService(StatusBarManager::class.java)
            if (statusBarManager != null) {
                CrashGuard.safeCall("pin_qs_tile", Unit) {
                    statusBarManager.requestAddTileService(
                        ComponentName(this, GlassControlCenterTileService::class.java),
                        getString(R.string.qs_tile_control_center),
                        Icon.createWithResource(this, R.mipmap.ic_launcher),
                        mainExecutor
                    ) { result ->
                        when (result) {
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                                viewModel.showToast("Added GlassOS Control to Quick Settings")
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                                viewModel.showToast("GlassOS Control tile is already in Quick Settings")
                            else ->
                                viewModel.showToast("Edit Android Quick Settings to add GlassOS Control")
                        }
                    }
                }
                return
            }
        }
        viewModel.showToast("Swipe down Android's shade, tap Edit, and drag GlassOS Control to top")
    }
}
