package com.example.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.format.DateFormat
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.icons.GlassAppIcon
import com.example.icons.GlassifyProcessor
import com.example.icons.IconPackRepository
import com.example.icons.InstalledAppInfo
import com.example.icons.IosAppCategory
import com.example.safety.CrashGuard
import com.example.safety.HomeGridItemSpec
import com.example.safety.LauncherPrefsState
import com.example.ui.AppContextMenuTarget
import com.example.ui.LauncherUiState
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.LiquidGlassPill
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IosSystemBlue
import com.example.ui.theme.IosSystemGreen
import com.example.ui.theme.IosSystemRed
import com.example.ui.theme.WarningAmber
import com.example.weather.WeatherLoadState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt

private data class ActiveHomeDrag(
    val sourcePageIndex: Int?,
    val sourceItemId: String?,
    val item: HomeGridItemSpec,
    val app: InstalledAppInfo?,
    val isFromDock: Boolean
)

private class DragSessionRef(
    var current: ActiveHomeDrag? = null
)

private sealed class HomeDropTarget {
    data object Dock : HomeDropTarget()
    data class MergeIntoFolder(val pageIndex: Int, val targetItemId: String) : HomeDropTarget()
    data class AddToFolder(val pageIndex: Int, val folderId: String, val folderTitle: String) : HomeDropTarget()
    data class PlaceAtSlot(val pageIndex: Int, val slotIndex: Int) : HomeDropTarget()
}

@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    processor: GlassifyProcessor,
    iconRepository: IconPackRepository,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenContextMenu: (AppContextMenuTarget) -> Unit,
    onOpenSpotlight: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onRemoveHomeItem: (pageIndex: Int, itemId: String) -> Unit,
    onUpdateWidget: (String, (HomeGridItemSpec.Widget) -> HomeGridItemSpec.Widget) -> Unit,
    onImportWidgetPhoto: (String, Uri) -> Unit,
    onCycleGlassPreset: () -> Unit,
    onOpenWidgetGallery: (pageIndex: Int, forTodayView: Boolean) -> Unit,
    onAddNewPage: () -> Unit,
    onAddNewPageForDrag: () -> Int,
    onSetPermanentHomePage: (Int) -> Unit,
    onRemoveExtraHomePage: (Int) -> Unit,
    onCustomizeApp: (InstalledAppInfo) -> Unit,
    onMoveOrPlaceItem: (sourcePageIndex: Int?, sourceItemId: String?, sourceDockComponent: String?, targetPageIndex: Int, targetSlotIndex: Int) -> Unit,
    onMoveAppToDock: (sourcePageIndex: Int?, sourceItemId: String?, componentName: String) -> Unit,
    onMergeAppsIntoFolder: (sourcePageIndex: Int?, sourceItemId: String?, sourceComponent: String, targetPageIndex: Int, targetItemId: String) -> Unit,
    onSetJiggleMode: (Boolean) -> Unit,
    onSetTodayEditMode: (Boolean) -> Unit,
    onRemoveTodayWidget: (String) -> Unit,
    onResetTodayWidgets: () -> Unit,
    onSetWeatherCity: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    onDismissSafeMode: () -> Unit,
    onResetSafeDefaults: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val prefs = uiState.prefs
    val pages = prefs.homePages.ifEmpty { listOf(emptyList()) }
    val todayViewPageIndex = 0
    val totalPages = pages.size + 2
    val appLibraryPageIndex = totalPages - 1
    val pagerState = rememberPagerState(
        initialPage = 1 + prefs.permanentHomePageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0)),
        pageCount = { totalPages }
    )

    val dockApps = remember(prefs.dockComponents, uiState.appsByComponent) {
        prefs.dockComponents.mapNotNull { uiState.appsByComponent[it] }
    }

    val suggestedHomeApps = remember(uiState.installedApps, prefs.dockComponents) {
        val nonSettings = uiState.installedApps.filterNot { it.isBuiltInSettings }
        (dockApps + nonSettings).distinctBy { it.componentName }.take(8)
    }

    if (uiState.jiggleEditMode) {
        BackHandler { onSetJiggleMode(false) }
    }

    LaunchedEffect(uiState.goToPermanentHomeSignal) {
        if (uiState.goToPermanentHomeSignal > 0) {
            val target = prefs.permanentHomePageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
            pagerState.animateScrollToPage(1 + target)
        }
    }

    val overlayBusy = uiState.appContextMenuTarget != null ||
        uiState.widgetGalleryOpen ||
        uiState.activeFolderId != null ||
        uiState.spotlightOpen ||
        uiState.controlCenterOpen ||
        uiState.lockScreenOpen ||
        uiState.settingsOpen

    val replaceControlCenterActive = prefs.controlCenterEnabled && prefs.replaceSystemControlCenter

    var homeRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var homeRootWidthPx by remember { mutableFloatStateOf(1f) }
    var activeDrag by remember { mutableStateOf<ActiveHomeDrag?>(null) }
    var dragPointerInRoot by remember { mutableStateOf(Offset.Zero) }
    val dragSessionRef = remember { DragSessionRef() }
    val itemBoundsInRoot = remember { HashMap<String, Rect>() }
    val cellBoundsInRoot = remember { HashMap<String, Rect>() }
    val pageSlotCounts = remember { HashMap<Int, Int>() }
    var dockBoundsInRoot by remember { mutableStateOf<Rect?>(null) }

    val startDragSession: (ActiveHomeDrag, Offset) -> Unit = { drag, pointerInRoot ->
        dragPointerInRoot = pointerInRoot
        dragSessionRef.current = drag
        activeDrag = drag
    }
    val cancelDragSession: () -> Unit = {
        dragSessionRef.current = null
        activeDrag = null
    }

    val currentPagerPage = pagerState.currentPage
    val currentHomePageIndex: Int? = if (currentPagerPage in 1..pages.size) {
        currentPagerPage - 1
    } else {
        null
    }

    LaunchedEffect(currentPagerPage) {
        if (currentPagerPage != todayViewPageIndex && uiState.todayEditMode) {
            onSetTodayEditMode(false)
        }
        if (currentHomePageIndex == null && uiState.jiggleEditMode && activeDrag == null) {
            onSetJiggleMode(false)
        }
    }

    val currentHoverTarget by remember(pages) {
        derivedStateOf {
            val drag = activeDrag ?: return@derivedStateOf null
            val homeIdx = if (pagerState.currentPage in 1..pages.size) pagerState.currentPage - 1 else return@derivedStateOf null
            computeDropTarget(
                drag = drag,
                pointer = dragPointerInRoot,
                currentPage = homeIdx,
                pageItems = pages.getOrElse(homeIdx) { emptyList() },
                itemBoundsInRoot = itemBoundsInRoot,
                cellBoundsInRoot = cellBoundsInRoot,
                dockBoundsInRoot = dockBoundsInRoot,
                slotCount = pageSlotCounts[homeIdx]
            )
        }
    }

    val edgeThresholdPx = with(density) { 24.dp.toPx() }
    val nearLeftEdge by remember(edgeThresholdPx, pages.size) {
        derivedStateOf {
            val homeIdx = if (pagerState.currentPage in 1..pages.size) pagerState.currentPage - 1 else 0
            activeDrag != null &&
                homeIdx > 0 &&
                (dragPointerInRoot.x - homeRootOrigin.x) < edgeThresholdPx
        }
    }
    val nearRightEdge by remember(edgeThresholdPx, pages.size) {
        derivedStateOf {
            val homeIdx = if (pagerState.currentPage in 1..pages.size) pagerState.currentPage - 1 else null
            activeDrag != null &&
                homeIdx != null &&
                (dragPointerInRoot.x - homeRootOrigin.x) > (homeRootWidthPx - edgeThresholdPx)
        }
    }

    // Auto-flip page or create a brand-new page when dragging an item into a corner/edge
    LaunchedEffect(activeDrag != null, nearLeftEdge, nearRightEdge, currentHomePageIndex, pages.size) {
        if (activeDrag == null) return@LaunchedEffect
        val homeIdx = currentHomePageIndex ?: return@LaunchedEffect
        if (nearLeftEdge && homeIdx > 0) {
            delay(640L)
            if (dragSessionRef.current != null || activeDrag != null) {
                vibrateForEditMode(context, 25L)
                pagerState.animateScrollToPage(1 + (homeIdx - 1))
            }
        } else if (nearRightEdge) {
            delay(640L)
            if (dragSessionRef.current != null || activeDrag != null) {
                vibrateForEditMode(context, 30L)
                if (homeIdx < pages.lastIndex) {
                    pagerState.animateScrollToPage(1 + homeIdx + 1)
                } else {
                    val newIdx = onAddNewPageForDrag()
                    delay(45L)
                    pagerState.animateScrollToPage(1 + newIdx)
                }
            }
        }
    }

    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    var dragStartX by remember { mutableFloatStateOf(0f) }

    val finishActiveDragDrop: () -> Unit = {
        val finished = dragSessionRef.current ?: activeDrag
        val finalPointer = dragPointerInRoot
        val activeHomeIdx = currentHomePageIndex
        val target = if (finished != null && activeHomeIdx != null) {
            computeDropTarget(
                drag = finished,
                pointer = finalPointer,
                currentPage = activeHomeIdx,
                pageItems = pages.getOrElse(activeHomeIdx) { emptyList() },
                itemBoundsInRoot = itemBoundsInRoot,
                cellBoundsInRoot = cellBoundsInRoot,
                dockBoundsInRoot = dockBoundsInRoot,
                slotCount = pageSlotCounts[activeHomeIdx]
            )
        } else {
            null
        }
        dragSessionRef.current = null
        activeDrag = null
        if (finished != null && target != null) {
            when (target) {
                is HomeDropTarget.Dock -> {
                    finished.app?.let { app ->
                        onMoveAppToDock(finished.sourcePageIndex, finished.sourceItemId, app.componentName)
                    }
                }
                is HomeDropTarget.MergeIntoFolder -> {
                    finished.app?.let { app ->
                        onMergeAppsIntoFolder(
                            finished.sourcePageIndex,
                            finished.sourceItemId,
                            app.componentName,
                            target.pageIndex,
                            target.targetItemId
                        )
                    }
                }
                is HomeDropTarget.AddToFolder -> {
                    finished.app?.let { app ->
                        onMergeAppsIntoFolder(
                            finished.sourcePageIndex,
                            finished.sourceItemId,
                            app.componentName,
                            target.pageIndex,
                            target.folderId
                        )
                    }
                }
                is HomeDropTarget.PlaceAtSlot -> {
                    onMoveOrPlaceItem(
                        finished.sourcePageIndex,
                        finished.sourceItemId,
                        if (finished.isFromDock) finished.app?.componentName else null,
                        target.pageIndex,
                        target.slotIndex
                    )
                }
            }
        }
    }

    val currentHomeRootOrigin by rememberUpdatedState(homeRootOrigin)
    val currentFinishDragDrop by rememberUpdatedState(finishActiveDragDrop)

    val sharedHomeJiggle = if (uiState.jiggleEditMode) {
        val jiggleTransition = rememberInfiniteTransition(label = "homeJiggleClock")
        val phase by jiggleTransition.animateFloat(
            initialValue = -1.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 125, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "homeJigglePhase"
        )
        phase
    } else {
        0f
    }

    val dragPickupScale by animateFloatAsState(
        targetValue = if (activeDrag != null) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "dragPickupScale"
    )

    CompositionLocalProvider(LocalJigglePhase provides sharedHomeJiggle) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                homeRootOrigin = coords.positionInRoot()
                homeRootWidthPx = coords.size.width.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val drag = dragSessionRef.current
                        if (drag != null) {
                            val pressedChange = event.changes.firstOrNull { it.pressed }
                            if (pressedChange != null) {
                                pressedChange.consume()
                                dragPointerInRoot = currentHomeRootOrigin + pressedChange.position
                            } else {
                                currentFinishDragDrop()
                            }
                        }
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (replaceControlCenterActive) {
                        Modifier.displayCutoutPadding()
                    } else {
                        Modifier.statusBarsPadding()
                    }
                )
                // 3-second blank-screen hold gesture with haptic vibration to enter Edit Mode + Add Widgets
                .pointerInput(uiState.jiggleEditMode, overlayBusy, pagerState.currentPage, pages.size) {
                    if (uiState.jiggleEditMode || overlayBusy) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                        if (pagerState.currentPage !in 1..pages.size) return@awaitEachGesture
                        val startPos = down.position
                        val slop = viewConfiguration.touchSlop * 2.5f
                        var releasedOrMoved = false

                        val holdJob = scope.launch {
                            delay(2_800L)
                            if (!releasedOrMoved) {
                                vibrateForEditMode(context)
                                onSetJiggleMode(true)
                            }
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    releasedOrMoved = true
                                    break
                                }
                                val dx = abs(change.position.x - startPos.x)
                                val dy = abs(change.position.y - startPos.y)
                                if (dx > slop || dy > slop) {
                                    releasedOrMoved = true
                                    break
                                }
                            }
                        } finally {
                            holdJob.cancel()
                        }
                    }
                }
                .pointerInput(prefs.controlCenterEnabled, prefs.replaceSystemControlCenter, prefs.lockScreenEnabled, uiState.jiggleEditMode) {
                    if (uiState.jiggleEditMode) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            dragAccumulator = 0f
                            dragStartX = offset.x
                        },
                        onVerticalDrag = { _, dragAmount ->
                            dragAccumulator += dragAmount
                        },
                        onDragEnd = {
                            if (dragAccumulator > 85f) {
                                val rightThreshold = if (prefs.replaceSystemControlCenter) 0.50f else 0.58f
                                val isRightCorner = dragStartX > size.width * rightThreshold
                                val isLeftCorner = dragStartX < size.width * 0.30f
                                when {
                                    isRightCorner && prefs.controlCenterEnabled -> onOpenControlCenter()
                                    isLeftCorner && prefs.lockScreenEnabled -> onOpenLockScreen()
                                    else -> onOpenSpotlight()
                                }
                            } else if (dragAccumulator < -110f) {
                                onOpenSpotlight()
                            }
                            dragAccumulator = 0f
                        }
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        if (replaceControlCenterActive) {
            IosHomeStatusBarStrip(
                glassConfig = prefs.glassConfig,
                weatherState = uiState.weatherState,
                onTapControlCenter = onOpenControlCenter,
                onOpenSettings = onOpenSettings
            )
        }
        // Safe Recovery Alert Banner (only visible if CrashGuard intervened)
        AnimatedVisibility(
            visible = uiState.safetyStatus.safeModeActive,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            LiquidGlassSurface(
                config = prefs.glassConfig,
                extraTint = WarningAmber.copy(alpha = 0.4f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.safe_mode_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = FrostWhite
                        )
                        Text(
                            text = uiState.safetyStatus.recoveryReason ?: stringResource(R.string.safe_mode_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = FrostWhite.copy(alpha = 0.85f)
                        )
                    }
                    TextButton(onClick = onResetSafeDefaults) {
                        Text("Reset", color = WarningAmber)
                    }
                    IconButton(onClick = onDismissSafeMode) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = FrostWhite
                        )
                    }
                }
            }
        }

        // Authentic iOS Edit Mode Top Bar: Top-left Add Widget (+) + Top-right Done + Permanent Home controls
        AnimatedVisibility(
            visible = uiState.jiggleEditMode && currentHomePageIndex != null,
            enter = expandVertically(spring(dampingRatio = 0.88f, stiffness = 420f)) +
                fadeIn(spring(stiffness = 420f)),
            exit = shrinkVertically(spring(stiffness = 440f)) +
                fadeOut(spring(stiffness = 440f))
        ) {
            val activeHomeIdx = currentHomePageIndex ?: 0
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassPill(
                            config = prefs.glassConfig,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    onOpenWidgetGallery(activeHomeIdx, false)
                                }
                                .testTag("add_widget_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add Widget",
                                    tint = FrostWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Add Widget",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = FrostWhite
                                )
                            }
                        }

                        LiquidGlassPill(
                            config = prefs.glassConfig,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    scope.launch {
                                        val newIdx = onAddNewPageForDrag()
                                        delay(40L)
                                        pagerState.animateScrollToPage(1 + newIdx)
                                    }
                                }
                        ) {
                            Text(
                                text = "+ Page",
                                style = MaterialTheme.typography.labelMedium,
                                color = FrostWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    LiquidGlassPill(
                        config = prefs.glassConfig,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSetJiggleMode(false) }
                            .testTag("jiggle_done_button")
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = FrostWhite,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                }

                val isPermanentPage = activeHomeIdx == prefs.permanentHomePageIndex
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        config = prefs.glassConfig,
                        extraTint = if (isPermanentPage) IosSystemGreen.copy(alpha = 0.25f) else null,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                if (!isPermanentPage) {
                                    onSetPermanentHomePage(activeHomeIdx)
                                }
                            }
                            .testTag("permanent_home_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPermanentPage) Icons.Rounded.Home else Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (isPermanentPage) IosSystemGreen else IosSystemBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isPermanentPage) "Permanent Home" else "Set as Permanent Home",
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostWhite
                            )
                        }
                    }

                    if (!isPermanentPage && pages.size > 1) {
                        LiquidGlassPill(
                            config = prefs.glassConfig,
                            extraTint = IosSystemRed.copy(alpha = 0.22f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    onRemoveExtraHomePage(activeHomeIdx)
                                    scope.launch {
                                        pagerState.animateScrollToPage(1 + (activeHomeIdx - 1).coerceAtLeast(0))
                                    }
                                }
                                .testTag("remove_extra_page_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove Page",
                                    tint = IosSystemRed,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Delete Page",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FrostWhite
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Drag anywhere to move • Drop on app for folder • Drag to corner for new page • Tap icon to change",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = FrostWhite.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Home Pages + Final App Library Page
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
        ) {
            if (uiState.loadingApps && uiState.installedApps.isEmpty()) {
                CircularProgressIndicator(
                    color = IosSystemBlue,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = activeDrag == null,
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapPositionalThreshold = 0.35f,
                        snapAnimationSpec = spring(
                            dampingRatio = 0.90f,
                            stiffness = 420f
                        )
                    ),
                    modifier = Modifier.fillMaxSize()
                ) { pagerIndex ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset = abs(
                                    (pagerState.currentPage - pagerIndex) + pagerState.currentPageOffsetFraction
                                ).coerceIn(0f, 1f)
                                val pageScale = 1f - (0.025f * pageOffset)
                                scaleX = pageScale
                                scaleY = pageScale
                                alpha = 1f - (0.14f * pageOffset)
                            }
                    ) {
                        if (pagerIndex == todayViewPageIndex) {
                            TodayViewPage(
                                uiState = uiState,
                                processor = processor,
                                iconRepository = iconRepository,
                                todayEditMode = uiState.todayEditMode,
                                onSetTodayEditMode = onSetTodayEditMode,
                                onOpenWidgetGallery = { onOpenWidgetGallery(0, true) },
                                onUpdateWidget = onUpdateWidget,
                                onImportWidgetPhoto = onImportWidgetPhoto,
                                onRemoveTodayWidget = onRemoveTodayWidget,
                                onResetTodayWidgets = onResetTodayWidgets,
                                onLaunchApp = onLaunchApp,
                                onSetWeatherCity = onSetWeatherCity,
                                onRefreshWeather = onRefreshWeather,
                                onOpenControlCenter = onOpenControlCenter,
                                onCycleGlassPreset = onCycleGlassPreset
                            )
                        } else if (pagerIndex == appLibraryPageIndex) {
                            IosAppLibraryPage(
                                uiState = uiState,
                                processor = processor,
                                onOpenSpotlight = onOpenSpotlight,
                                onLaunchApp = onLaunchApp,
                                onOpenContextMenu = onOpenContextMenu
                            )
                        } else {
                            val pageIndex = pagerIndex - 1
                            val pageItems = pages.getOrElse(pageIndex) { emptyList() }
                            val occupiedCells = pageItems.sumOf { item ->
                                if (item is HomeGridItemSpec.Widget) item.spanColumns.coerceIn(1, prefs.gridColumns) else 1
                            }
                            val minTotalCells = prefs.gridColumns * 5
                            val extraDropCells = if (uiState.jiggleEditMode) {
                                (minTotalCells - occupiedCells).coerceAtLeast(0)
                            } else {
                                0
                            }
                            val displaySlots: List<HomeGridItemSpec> = remember(pageItems, extraDropCells, pageIndex) {
                                pageItems + List(extraDropCells) { idx ->
                                    HomeGridItemSpec.EmptySpace(id = "drop_tail_${pageIndex}_${pageItems.size + idx}")
                                }
                            }
                            pageSlotCounts[pageIndex] = displaySlots.size

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(prefs.gridColumns),
                                userScrollEnabled = activeDrag == null,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(
                                    items = displaySlots,
                                    key = { _, item -> item.id },
                                    span = { _, item ->
                                        when (item) {
                                            is HomeGridItemSpec.Widget -> GridItemSpan(
                                                item.spanColumns.coerceIn(1, prefs.gridColumns)
                                            )
                                            else -> GridItemSpan(1)
                                        }
                                    }
                                ) { slotIndex, item ->
                                    val cellKey = "$pageIndex:$slotIndex"
                                    val itemKey = "$pageIndex:${item.id}"
                                    val hoverTarget = currentHoverTarget
                                    val isSlotHovered = hoverTarget is HomeDropTarget.PlaceAtSlot &&
                                        hoverTarget.pageIndex == pageIndex &&
                                        hoverTarget.slotIndex == slotIndex
                                    val itemPlaceAnim = Modifier.animateItem(
                                        placementSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = 360f
                                        )
                                    )

                                    when (item) {
                                        is HomeGridItemSpec.EmptySpace -> {
                                            Box(
                                                modifier = itemPlaceAnim
                                                    .height(84.dp)
                                                    .fillMaxWidth()
                                                    .onGloballyPositioned { coords ->
                                                        cellBoundsInRoot[cellKey] = coords.boundsInRoot()
                                                    }
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .then(
                                                        if (activeDrag != null) {
                                                            Modifier
                                                                .background(
                                                                    Color.White.copy(
                                                                        alpha = if (isSlotHovered) 0.22f else 0.06f
                                                                    )
                                                                )
                                                                .border(
                                                                    width = if (isSlotHovered) 1.5.dp else 0.75.dp,
                                                                    color = if (isSlotHovered) {
                                                                        IosSystemBlue.copy(alpha = 0.85f)
                                                                    } else {
                                                                        Color.White.copy(alpha = 0.16f)
                                                                    },
                                                                    shape = RoundedCornerShape(18.dp)
                                                                )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                            )
                                        }
                                        is HomeGridItemSpec.Widget -> {
                                            val isDraggingThis = activeDrag?.sourceItemId == item.id &&
                                                activeDrag?.sourcePageIndex == pageIndex
                                            Box(
                                                modifier = itemPlaceAnim.onGloballyPositioned { coords ->
                                                    val rect = coords.boundsInRoot()
                                                    cellBoundsInRoot[cellKey] = rect
                                                    itemBoundsInRoot[itemKey] = rect
                                                }
                                            ) {
                                                HomeGlassWidgetCard(
                                                    widget = item,
                                                    prefs = prefs,
                                                    weatherState = uiState.weatherState,
                                                    suggestedApps = suggestedHomeApps,
                                                    processor = processor,
                                                    jiggleMode = uiState.jiggleEditMode,
                                                    isBeingDragged = isDraggingThis,
                                                    iconRepository = iconRepository,
                                                    onLaunchApp = onLaunchApp,
                                                    onUpdateWidget = onUpdateWidget,
                                                    onImportPhoto = onImportWidgetPhoto,
                                                    onSetWeatherCity = onSetWeatherCity,
                                                    onRefreshWeather = onRefreshWeather,
                                                    onOpenControlCenter = onOpenControlCenter,
                                                    onCycleGlassPreset = onCycleGlassPreset,
                                                    onRemoveWidget = { onRemoveHomeItem(pageIndex, item.id) },
                                                    onDragStartRoot = { rootPos ->
                                                        startDragSession(
                                                            ActiveHomeDrag(
                                                                sourcePageIndex = pageIndex,
                                                                sourceItemId = item.id,
                                                                item = item,
                                                                app = null,
                                                                isFromDock = false
                                                            ),
                                                            rootPos
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                        is HomeGridItemSpec.AppShortcut -> {
                                            val app = uiState.appsByComponent[item.componentName]
                                            if (app != null) {
                                                val inDock = prefs.dockComponents.contains(app.componentName)
                                                val isDraggingThis = activeDrag?.sourceItemId == item.id &&
                                                    activeDrag?.sourcePageIndex == pageIndex
                                                val isFolderMergeTarget = hoverTarget is HomeDropTarget.MergeIntoFolder &&
                                                    hoverTarget.pageIndex == pageIndex &&
                                                    hoverTarget.targetItemId == item.id
                                                val isPlaceTarget = activeDrag != null && isSlotHovered && !isDraggingThis && !isFolderMergeTarget

                                                SpringAppIconTile(
                                                    app = app,
                                                    prefs = prefs,
                                                    processor = processor,
                                                    iconSize = prefs.iconSizeDp.dp,
                                                    showLabel = prefs.showAppLabels,
                                                    jiggleMode = uiState.jiggleEditMode,
                                                    isBeingDragged = isDraggingThis,
                                                    isFolderMergeTarget = isFolderMergeTarget,
                                                    onLaunch = { onLaunchApp(app) },
                                                    onTapInJiggleMode = { onCustomizeApp(app) },
                                                    onLongPressMenu = {
                                                        onOpenContextMenu(
                                                            AppContextMenuTarget(
                                                                app = app,
                                                                pageIndex = pageIndex,
                                                                itemId = item.id,
                                                                isDockItem = inDock,
                                                                anchorBounds = itemBoundsInRoot[itemKey]
                                                            )
                                                        )
                                                    },
                                                    onRemoveFromHome = {
                                                        onRemoveHomeItem(pageIndex, item.id)
                                                    },
                                                    dragKey = itemKey,
                                                    onDragStartRoot = { rootPos ->
                                                        startDragSession(
                                                            ActiveHomeDrag(
                                                                sourcePageIndex = pageIndex,
                                                                sourceItemId = item.id,
                                                                item = item,
                                                                app = app,
                                                                isFromDock = false
                                                            ),
                                                            rootPos
                                                        )
                                                    },
                                                    onDragEnd = { currentFinishDragDrop() },
                                                    onDragCancel = { cancelDragSession() },
                                                    modifier = itemPlaceAnim
                                                        .then(
                                                            if (isPlaceTarget) {
                                                                Modifier.border(
                                                                    width = 1.5.dp,
                                                                    color = IosSystemBlue.copy(alpha = 0.72f),
                                                                    shape = RoundedCornerShape(18.dp)
                                                                )
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                        .onGloballyPositioned { coords ->
                                                            val rect = coords.boundsInRoot()
                                                            cellBoundsInRoot[cellKey] = rect
                                                            itemBoundsInRoot[itemKey] = rect
                                                        }
                                                )
                                            }
                                        }
                                        is HomeGridItemSpec.Folder -> {
                                            val isDraggingThis = activeDrag?.sourceItemId == item.id &&
                                                activeDrag?.sourcePageIndex == pageIndex
                                            val isDropFolderTarget = hoverTarget is HomeDropTarget.AddToFolder &&
                                                hoverTarget.pageIndex == pageIndex &&
                                                hoverTarget.folderId == item.id
                                            val isPlaceTarget = activeDrag != null && isSlotHovered && !isDraggingThis && !isDropFolderTarget

                                            GlassFolderTile(
                                                folder = item,
                                                appsByComponent = uiState.appsByComponent,
                                                prefs = prefs,
                                                processor = processor,
                                                iconSize = prefs.iconSizeDp.dp,
                                                showLabel = prefs.showAppLabels,
                                                jiggleMode = uiState.jiggleEditMode,
                                                isBeingDragged = isDraggingThis,
                                                isDropTarget = isDropFolderTarget,
                                                onEnterJiggleMode = { onSetJiggleMode(true) },
                                                onOpen = { onOpenFolder(item.id) },
                                                onRemoveFolder = { onRemoveHomeItem(pageIndex, item.id) },
                                                dragKey = itemKey,
                                                onDragStartRoot = { rootPos ->
                                                    startDragSession(
                                                        ActiveHomeDrag(
                                                            sourcePageIndex = pageIndex,
                                                            sourceItemId = item.id,
                                                            item = item,
                                                            app = null,
                                                            isFromDock = false
                                                        ),
                                                        rootPos
                                                    )
                                                },
                                                onDragEnd = { currentFinishDragDrop() },
                                                onDragCancel = { cancelDragSession() },
                                                modifier = itemPlaceAnim
                                                    .then(
                                                        if (isPlaceTarget) {
                                                            Modifier.border(
                                                                width = 1.5.dp,
                                                                color = IosSystemBlue.copy(alpha = 0.72f),
                                                                shape = RoundedCornerShape(18.dp)
                                                            )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .onGloballyPositioned { coords ->
                                                        val rect = coords.boundsInRoot()
                                                        cellBoundsInRoot[cellKey] = rect
                                                        itemBoundsInRoot[itemKey] = rect
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Edge/Corner Drag Pills when dragging near screen borders
            if (activeDrag != null && currentHomePageIndex != null) {
                if (currentHomePageIndex > 0) {
                    LiquidGlassPill(
                        config = prefs.glassConfig,
                        extraTint = if (nearLeftEdge) IosSystemBlue.copy(alpha = 0.40f) else null,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                    ) {
                        Text(
                            text = "< P${currentHomePageIndex}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FrostWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                val isNewPageEdge = currentHomePageIndex == pages.lastIndex
                LiquidGlassPill(
                    config = prefs.glassConfig,
                    extraTint = if (nearRightEdge) IosSystemBlue.copy(alpha = 0.45f) else null,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                ) {
                    Text(
                        text = if (isNewPageEdge) "+ New Page" else "P${currentHomePageIndex + 2} >",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = FrostWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Authentic iOS Page Dots + Centered Frosted Search Pill + Floating Dock
        AnimatedVisibility(
            visible = currentHomePageIndex != null,
            enter = fadeIn(spring(stiffness = 420f)),
            exit = fadeOut(spring(stiffness = 420f))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { scope.launch { pagerState.animateScrollToPage(todayViewPageIndex) } }
                            .padding(horizontal = 5.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = "Today View",
                            tint = FrostWhite.copy(alpha = if (currentPagerPage == todayViewPageIndex) 1f else 0.42f),
                            modifier = Modifier.size(11.dp)
                        )
                    }

                    repeat(pages.size) { homeIdx ->
                        val active = currentHomePageIndex == homeIdx
                        val dotAlpha by animateFloatAsState(
                            targetValue = if (active) 1f else 0.40f,
                            animationSpec = spring(stiffness = 420f),
                            label = "iosDotAlpha"
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { scope.launch { pagerState.animateScrollToPage(1 + homeIdx) } }
                                .padding(horizontal = 5.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (homeIdx == prefs.permanentHomePageIndex) {
                                Icon(
                                    imageVector = Icons.Rounded.Home,
                                    contentDescription = "Permanent Home Page",
                                    tint = FrostWhite.copy(alpha = if (active) 1f else 0.55f),
                                    modifier = Modifier.size(11.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(FrostWhite.copy(alpha = dotAlpha))
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { scope.launch { pagerState.animateScrollToPage(appLibraryPageIndex) } }
                            .padding(horizontal = 5.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "App Library",
                            tint = FrostWhite.copy(alpha = if (currentPagerPage == appLibraryPageIndex) 1f else 0.40f),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }

                IosHomeSearchPill(
                    glassConfig = prefs.glassConfig,
                    onClick = onOpenSpotlight,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                LiquidGlassDock(
                    dockApps = dockApps,
                    prefs = prefs,
                    processor = processor,
                    jiggleMode = uiState.jiggleEditMode,
                    isDragHovering = currentHoverTarget is HomeDropTarget.Dock,
                    draggingDockComponent = if (activeDrag?.isFromDock == true) activeDrag?.app?.componentName else null,
                    onLaunchApp = onLaunchApp,
                    onTapAppInJiggleMode = onCustomizeApp,
                    onLongPressApp = { app, dockBounds ->
                        onOpenContextMenu(
                            AppContextMenuTarget(
                                app = app,
                                pageIndex = null,
                                itemId = null,
                                isDockItem = true,
                                anchorBounds = dockBounds
                            )
                        )
                    },
                    onStartDockAppDrag = { app, rootPos ->
                        startDragSession(
                            ActiveHomeDrag(
                                sourcePageIndex = null,
                                sourceItemId = null,
                                item = HomeGridItemSpec.AppShortcut("dock_${app.componentName}", app.componentName),
                                app = app,
                                isFromDock = true
                            ),
                            rootPos
                        )
                    },
                    onEndDockAppDrag = { currentFinishDragDrop() },
                    onCancelDockAppDrag = { cancelDragSession() },
                    onOpenSpotlight = onOpenSpotlight,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .onGloballyPositioned { coords ->
                            dockBoundsInRoot = coords.boundsInRoot()
                        }
                )
            }
        }
        }

        // Floating dragged icon/folder preview under the finger
        activeDrag?.let { drag ->
            val previewHalfPx = with(density) { 40.dp.toPx() }
            val statusBadge = when (val target = currentHoverTarget) {
                is HomeDropTarget.MergeIntoFolder -> "Create Folder"
                is HomeDropTarget.AddToFolder -> "Add to ${target.folderTitle}"
                is HomeDropTarget.Dock -> "Move to Dock"
                else -> if (nearRightEdge && currentHomePageIndex == pages.lastIndex) "+ New Page" else null
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .zIndex(50f)
                    .offset {
                        val ptr = dragPointerInRoot
                        IntOffset(
                            ((ptr.x - homeRootOrigin.x) - previewHalfPx).roundToInt(),
                            ((ptr.y - homeRootOrigin.y) - previewHalfPx).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = dragPickupScale
                        scaleY = dragPickupScale
                        alpha = 0.96f
                    }
            ) {
                if (drag.app != null) {
                    GlassAppIcon(
                        app = drag.app,
                        processor = processor,
                        selectedPackPackage = prefs.selectedIconPackPackage,
                        perAppIconOverride = prefs.perAppIconOverrides[drag.app.componentName],
                        glassifyEnabled = prefs.perAppGlassifyOverrides[drag.app.componentName] ?: prefs.globalGlassifyEnabled,
                        tintColorArgb = prefs.glassConfig.tintColorArgb,
                        modifier = Modifier.size(66.dp)
                    )
                } else {
                    val dragItem = drag.item
                    LiquidGlassSurface(
                        config = prefs.glassConfig,
                        shape = RoundedCornerShape(18.dp),
                        elevated = true,
                        modifier = Modifier.size(66.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (dragItem) {
                                    is HomeGridItemSpec.Folder -> Icons.Rounded.Folder
                                    is HomeGridItemSpec.Widget -> Icons.Rounded.Widgets
                                    else -> Icons.Rounded.Apps
                                },
                                contentDescription = null,
                                tint = FrostWhite,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
                if (statusBadge != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LiquidGlassPill(
                        config = prefs.glassConfig,
                        extraTint = IosSystemBlue.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = FrostWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun IosHomeStatusBarStrip(
    glassConfig: GlassConfig,
    weatherState: WeatherLoadState,
    onTapControlCenter: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    var batteryPct by remember { mutableIntStateOf(88) }
    var charging by remember { mutableStateOf(false) }
    var islandExpanded by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var isMusicActive by remember { mutableStateOf(audioManager?.isMusicActive == true) }

    DisposableEffect(context) {
        val updateBattery: (Intent?) -> Unit = { info ->
            val level = info?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = info?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            if (level >= 0 && scale > 0) {
                batteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
            }
            val status = info?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        }

        val initialBattery = CrashGuard.safeCall("ios_bar_init_battery", null as Intent?) {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }
        updateBattery(initialBattery)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> updateBattery(intent)
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED -> {
                        now = Date()
                        isMusicActive = audioManager?.isMusicActive == true
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
        }
        CrashGuard.safeCall("ios_bar_register", Unit) {
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            CrashGuard.safeCall("ios_bar_unregister", Unit) {
                context.unregisterReceiver(receiver)
            }
        }
    }

    val timeLabel = remember(now) {
        DateFormat.getTimeFormat(context).format(now).replace(" AM", "").replace(" PM", "")
    }

    val dispatchMediaKey: (Int) -> Unit = { keyCode ->
        CrashGuard.safeCall("island_media_key", Unit) {
            audioManager?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                isMusicActive = !isMusicActive
            }
        }
    }

    if (islandExpanded) {
        BackHandler { islandExpanded = false }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = 420f
                )
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = FrostWhite,
                modifier = Modifier.widthIn(min = 48.dp)
            )

            // Interactive GlassOS Dynamic Island Capsule
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF0A0B0F).copy(alpha = 0.92f))
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = if (islandExpanded) 0.32f else 0.16f),
                        shape = CircleShape
                    )
                    .clickable {
                        isMusicActive = audioManager?.isMusicActive == true
                        islandExpanded = !islandExpanded
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("dynamic_island_pill"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isMusicActive) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Now Playing",
                            tint = IosSystemGreen,
                            modifier = Modifier.size(13.dp)
                        )
                    } else if (charging) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = "Charging",
                            tint = IosSystemGreen,
                            modifier = Modifier.size(13.dp)
                        )
                    } else if (weatherState is WeatherLoadState.Ready) {
                        Icon(
                            imageVector = if (weatherState.data.weatherCode <= 1) Icons.Rounded.WbSunny else Icons.Rounded.Cloud,
                            contentDescription = null,
                            tint = IceCyan,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1D2230))
                                .border(0.7.dp, Color(0xFF3E4A6B), CircleShape)
                        )
                    }

                    val islandText = when {
                        isMusicActive -> "Playing"
                        charging -> "$batteryPct%"
                        weatherState is WeatherLoadState.Ready -> "${weatherState.data.currentTempC}°"
                        else -> "GlassOS"
                    }
                    Text(
                        text = islandText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = FrostWhite.copy(alpha = 0.94f),
                        maxLines = 1
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onTapControlCenter)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("ios_status_bar_cc_trigger")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SignalCellularAlt,
                        contentDescription = "Signal",
                        tint = FrostWhite,
                        modifier = Modifier.size(14.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = "Wi-Fi",
                        tint = FrostWhite,
                        modifier = Modifier.size(14.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(3.5.dp))
                            .background(FrostWhite.copy(alpha = 0.25f))
                            .padding(1.5.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((batteryPct / 100f).coerceIn(0.12f, 1f))
                                .height(9.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (charging) IosSystemGreen else FrostWhite)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(FrostWhite.copy(alpha = 0.55f))
                )
            }
        }

        AnimatedVisibility(
            visible = islandExpanded,
            enter = expandVertically(spring(dampingRatio = 0.80f, stiffness = 420f)) +
                fadeIn(spring(stiffness = 420f)),
            exit = shrinkVertically(spring(stiffness = 460f)) +
                fadeOut(spring(stiffness = 460f))
        ) {
            LiquidGlassSurface(
                config = glassConfig,
                shape = RoundedCornerShape(28.dp),
                elevated = true,
                blurMultiplier = 1.25f,
                extraTint = Color(0xFF0A0F1D).copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("dynamic_island_expanded")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(IosSystemBlue.copy(alpha = 0.28f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = FrostWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isMusicActive) "Live Audio Playing" else "Media Controller",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = FrostWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitleText = when (weatherState) {
                                    is WeatherLoadState.Ready ->
                                        "${weatherState.data.cityName} ${weatherState.data.currentTempC}° • Battery $batteryPct%"
                                    else -> "Battery $batteryPct%" + if (charging) " (Charging)" else ""
                                }
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FrostWhite.copy(alpha = 0.74f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous Track", tint = FrostWhite)
                            }
                            IconButton(onClick = { dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
                                Icon(
                                    imageVector = if (isMusicActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isMusicActive) "Pause" else "Play",
                                    tint = FrostWhite
                                )
                            }
                            IconButton(onClick = { dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next Track", tint = FrostWhite)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(
                            config = glassConfig,
                            extraTint = if (torchOn) Color(0xFFFFD60A).copy(alpha = 0.35f) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable {
                                    val next = !torchOn
                                    val toggled = CrashGuard.safeCall("island_torch", false) {
                                        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
                                            false
                                        } else {
                                            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                                            val camId = cm?.cameraIdList?.firstOrNull()
                                            if (cm != null && camId != null) {
                                                cm.setTorchMode(camId, next)
                                                true
                                            } else false
                                        }
                                    }
                                    if (toggled) torchOn = next
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                    contentDescription = "Torch",
                                    tint = if (torchOn) Color(0xFFFFD60A) else FrostWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Torch", style = MaterialTheme.typography.labelMedium, color = FrostWhite)
                            }
                        }

                        LiquidGlassPill(
                            config = glassConfig,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable {
                                    islandExpanded = false
                                    onTapControlCenter()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Control Center", tint = FrostWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Controls", style = MaterialTheme.typography.labelMedium, color = FrostWhite)
                            }
                        }

                        LiquidGlassPill(
                            config = glassConfig,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    islandExpanded = false
                                    onOpenSettings()
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Launcher Settings",
                                tint = FrostWhite,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .size(16.dp)
                            )
                        }

                        LiquidGlassPill(
                            config = glassConfig,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { islandExpanded = false }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Collapse Dynamic Island",
                                tint = FrostWhite,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun computeDropTarget(
    drag: ActiveHomeDrag,
    pointer: Offset,
    currentPage: Int,
    pageItems: List<HomeGridItemSpec>,
    itemBoundsInRoot: Map<String, Rect>,
    cellBoundsInRoot: Map<String, Rect>,
    dockBoundsInRoot: Rect?,
    slotCount: Int? = null
): HomeDropTarget? {
    if (drag.app != null && dockBoundsInRoot != null && dockBoundsInRoot.contains(pointer)) {
        return HomeDropTarget.Dock
    }

    pageItems.forEachIndexed { slotIndex, targetItem ->
        val isSameItem = drag.sourcePageIndex == currentPage && drag.sourceItemId == targetItem.id
        if (isSameItem) return@forEachIndexed
        val bounds = itemBoundsInRoot["$currentPage:${targetItem.id}"] ?: return@forEachIndexed
        if (bounds.contains(pointer)) {
            when (targetItem) {
                is HomeGridItemSpec.AppShortcut -> {
                    if (drag.app != null && targetItem.componentName != drag.app.componentName) {
                        val center = bounds.center
                        val innerHalfW = bounds.width * 0.25f
                        val innerHalfH = bounds.height * 0.25f
                        if (abs(pointer.x - center.x) <= innerHalfW && abs(pointer.y - center.y) <= innerHalfH) {
                            return HomeDropTarget.MergeIntoFolder(currentPage, targetItem.id)
                        }
                    }
                    return HomeDropTarget.PlaceAtSlot(currentPage, slotIndex)
                }
                is HomeGridItemSpec.Folder -> {
                    if (drag.app != null) {
                        return HomeDropTarget.AddToFolder(currentPage, targetItem.id, targetItem.title)
                    }
                    return HomeDropTarget.PlaceAtSlot(currentPage, slotIndex)
                }
                else -> return HomeDropTarget.PlaceAtSlot(currentPage, slotIndex)
            }
        }
    }

    val pageCellPrefix = "$currentPage:"
    val maxIdx = slotCount ?: Int.MAX_VALUE
    val matchingCells = cellBoundsInRoot.entries
        .filter { it.key.startsWith(pageCellPrefix) }
        .mapNotNull { entry ->
            val idx = entry.key.removePrefix(pageCellPrefix).toIntOrNull() ?: return@mapNotNull null
            if (idx !in 0 until maxIdx) return@mapNotNull null
            idx to entry.value
        }

    matchingCells.firstOrNull { (_, rect) -> rect.contains(pointer) }?.let { (idx, _) ->
        return HomeDropTarget.PlaceAtSlot(currentPage, idx)
    }

    val nearest = matchingCells.minByOrNull { (_, rect) ->
        val dx = pointer.x - rect.center.x
        val dy = pointer.y - rect.center.y
        dx * dx + dy * dy
    }
    return nearest?.let { (idx, _) -> HomeDropTarget.PlaceAtSlot(currentPage, idx) }
}

private fun vibrateForEditMode(context: Context, durationMs: Long = 50L) {
    CrashGuard.safeCall("edit_mode_vibrate", Unit) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }
}

@Composable
private fun IosAppLibraryPage(
    uiState: LauncherUiState,
    processor: GlassifyProcessor,
    onOpenSpotlight: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenContextMenu: (AppContextMenuTarget) -> Unit
) {
    val prefs = uiState.prefs
    var expandedCategory by remember { mutableStateOf<IosAppCategory?>(null) }

    val grouped = remember(uiState.installedApps) {
        val map = uiState.installedApps.groupBy { it.category }.toMutableMap()
        if (uiState.installedApps.isNotEmpty()) {
            map[IosAppCategory.SUGGESTIONS] = uiState.installedApps.take(4)
        }
        IosAppCategory.entries.mapNotNull { cat ->
            val items = map[cat].orEmpty()
            if (items.isEmpty()) null else cat to items
        }
    }

    if (expandedCategory != null) {
        BackHandler { expandedCategory = null }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassPill(
            config = prefs.glassConfig,
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .clickable(onClick = onOpenSpotlight)
                .testTag("app_library_search_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = FrostWhite.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "App Library",
                    style = MaterialTheme.typography.titleMedium,
                    color = FrostWhite.copy(alpha = 0.78f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(
            targetState = expandedCategory,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.93f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                ) + fadeIn(spring(stiffness = 420f))) togetherWith
                    (scaleOut(
                        targetScale = 0.95f,
                        animationSpec = spring(stiffness = 460f)
                    ) + fadeOut(spring(stiffness = 460f)))
            },
            label = "appLibraryCategoryTransition",
            modifier = Modifier.weight(1f)
        ) { currentCat ->
            if (currentCat != null) {
                val catApps = grouped.firstOrNull { it.first == currentCat }?.second.orEmpty()
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentCat.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = FrostWhite
                        )
                        TextButton(onClick = { expandedCategory = null }) {
                            Text("Back", color = IosSystemBlue)
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(catApps, key = { it.componentName }) { app ->
                            var libItemBounds by remember(app.componentName) { mutableStateOf<Rect?>(null) }
                            SpringAppIconTile(
                                app = app,
                                prefs = prefs,
                                processor = processor,
                                iconSize = prefs.iconSizeDp.dp,
                                onLaunch = { onLaunchApp(app) },
                                onLongPressMenu = {
                                    onOpenContextMenu(
                                        AppContextMenuTarget(
                                            app = app,
                                            isDockItem = prefs.dockComponents.contains(app.componentName),
                                            anchorBounds = libItemBounds
                                        )
                                    )
                                },
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    libItemBounds = coords.boundsInRoot()
                                }
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(grouped, key = { it.first.name }) { (category, apps) ->
                        IosCategoryFolderCard(
                            title = category.title,
                            apps = apps,
                            prefs = prefs,
                            processor = processor,
                            onLaunchApp = onLaunchApp,
                            onExpandCategory = { expandedCategory = category }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IosCategoryFolderCard(
    title: String,
    apps: List<InstalledAppInfo>,
    prefs: LauncherPrefsState,
    processor: GlassifyProcessor,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onExpandCategory: () -> Unit
) {
    val cardInteraction = remember { MutableInteractionSource() }
    val cardPressed by cardInteraction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (cardPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 480f),
        label = "categoryCardScale"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LiquidGlassSurface(
            config = prefs.glassConfig,
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(162.dp)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = onExpandCategory
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppLibrarySlot(apps.getOrNull(0), prefs, processor, onLaunchApp, Modifier.weight(1f))
                    AppLibrarySlot(apps.getOrNull(1), prefs, processor, onLaunchApp, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppLibrarySlot(apps.getOrNull(2), prefs, processor, onLaunchApp, Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onExpandCategory)
                            .padding(2.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MiniLibraryThumb(apps.getOrNull(3), prefs, processor, Modifier.weight(1f))
                                MiniLibraryThumb(apps.getOrNull(4), prefs, processor, Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MiniLibraryThumb(apps.getOrNull(5), prefs, processor, Modifier.weight(1f))
                                MiniLibraryThumb(apps.getOrNull(6), prefs, processor, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = FrostWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AppLibrarySlot(
    app: InstalledAppInfo?,
    prefs: LauncherPrefsState,
    processor: GlassifyProcessor,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (app != null) {
            val slotInteraction = remember { MutableInteractionSource() }
            val pressed by slotInteraction.collectIsPressedAsState()
            val slotScale by animateFloatAsState(
                targetValue = if (pressed) 0.88f else 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
                label = "appLibrarySlotScale"
            )
            GlassAppIcon(
                app = app,
                processor = processor,
                selectedPackPackage = prefs.selectedIconPackPackage,
                perAppIconOverride = prefs.perAppIconOverrides[app.componentName],
                glassifyEnabled = prefs.perAppGlassifyOverrides[app.componentName] ?: prefs.globalGlassifyEnabled,
                tintColorArgb = prefs.glassConfig.tintColorArgb,
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        scaleX = slotScale
                        scaleY = slotScale
                    }
                    .clickable(
                        interactionSource = slotInteraction,
                        indication = null,
                        onClick = { onLaunchApp(app) }
                    )
            )
        }
    }
}

@Composable
private fun MiniLibraryThumb(
    app: InstalledAppInfo?,
    prefs: LauncherPrefsState,
    processor: GlassifyProcessor,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (app != null) {
            GlassAppIcon(
                app = app,
                processor = processor,
                selectedPackPackage = prefs.selectedIconPackPackage,
                perAppIconOverride = prefs.perAppIconOverrides[app.componentName],
                glassifyEnabled = prefs.perAppGlassifyOverrides[app.componentName] ?: prefs.globalGlassifyEnabled,
                tintColorArgb = prefs.glassConfig.tintColorArgb,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
