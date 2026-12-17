package com.example.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.icons.GlassAppIcon
import com.example.icons.GlassifyProcessor
import com.example.icons.InstalledAppInfo
import com.example.safety.HomeGridItemSpec
import com.example.safety.LauncherPrefsState
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.LiquidGlassPill
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IosSystemBlue
import kotlin.math.abs

val LocalJigglePhase = compositionLocalOf { 0f }

private val IosLabelShadow = Shadow(
    color = Color.Black.copy(alpha = 0.55f),
    offset = Offset(0f, 1.5f),
    blurRadius = 5f
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpringAppIconTile(
    app: InstalledAppInfo,
    prefs: LauncherPrefsState,
    processor: GlassifyProcessor,
    iconSize: Dp = 60.dp,
    showLabel: Boolean = true,
    jiggleMode: Boolean = false,
    isBeingDragged: Boolean = false,
    isFolderMergeTarget: Boolean = false,
    onLaunch: () -> Unit,
    onTapInJiggleMode: (() -> Unit)? = null,
    onLongPressMenu: () -> Unit,
    onRemoveFromHome: (() -> Unit)? = null,
    dragKey: Any? = null,
    onDragStartRoot: ((Offset) -> Unit)? = null,
    onDragDelta: ((Offset) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bounceScale by animateFloatAsState(
        targetValue = when {
            isFolderMergeTarget -> 1.12f
            pressed -> 0.87f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "iosIconBounce"
    )

    val sharedJiggle = LocalJigglePhase.current
    val jiggleDir = remember(app.componentName) { if (abs(app.componentName.hashCode()) % 2 == 0) 1f else -1f }

    val effectiveGlassify = prefs.perAppGlassifyOverrides[app.componentName] ?: prefs.globalGlassifyEnabled
    val overrideSpec = prefs.perAppIconOverrides[app.componentName]
    var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentTileCoords by rememberUpdatedState(tileCoords)
    val currentOnDragStartRoot by rememberUpdatedState(onDragStartRoot)
    val currentOnTapInJiggle by rememberUpdatedState(onTapInJiggleMode)

    Box(
        modifier = modifier
            .onGloballyPositioned { tileCoords = it },
        contentAlignment = Alignment.Center
    ) {
        Box {
            if (isFolderMergeTarget) {
                LiquidGlassSurface(
                    config = prefs.glassConfig,
                    shape = RoundedCornerShape(20.dp),
                    elevated = true,
                    extraTint = IosSystemBlue.copy(alpha = 0.30f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(iconSize + 14.dp)
                ) {}
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = bounceScale
                        scaleY = bounceScale
                        rotationZ = if (jiggleMode && !isBeingDragged) sharedJiggle * jiggleDir else 0f
                        alpha = if (isBeingDragged) 0.18f else 1f
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (jiggleMode && onDragStartRoot != null) {
                            Modifier.pointerInput(jiggleMode, dragKey, app.componentName) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial
                                    )
                                    val downTime = System.currentTimeMillis()
                                    val slop = minOf(viewConfiguration.touchSlop * 0.35f, 8f)
                                    var dragStarted = false
                                    val pointerId = down.id

                                    while (true) {
                                        val elapsed = System.currentTimeMillis() - downTime
                                        val remaining = (115L - elapsed).coerceAtLeast(1L)
                                        val event = withTimeoutOrNull(remaining) {
                                            awaitPointerEvent(PointerEventPass.Initial)
                                        }
                                        if (event == null) {
                                            dragStarted = true
                                            val rootPos = currentTileCoords?.localToRoot(down.position)
                                                ?: down.position
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            currentOnDragStartRoot?.invoke(rootPos)
                                            break
                                        }
                                        val change = event.changes.firstOrNull { it.id == pointerId }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) {
                                            if (!dragStarted) {
                                                change?.consume()
                                                currentOnTapInJiggle?.invoke()
                                            }
                                            break
                                        }
                                        val dist = (change.position - down.position).getDistance()
                                        if (dist > slop) {
                                            dragStarted = true
                                            change.consume()
                                            val rootPos = currentTileCoords?.localToRoot(change.position)
                                                ?: change.position
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            currentOnDragStartRoot?.invoke(rootPos)
                                            break
                                        }
                                    }

                                    if (dragStarted) {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            event.changes.forEach { it.consume() }
                                            if (event.changes.none { it.pressed }) {
                                                break
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Modifier.combinedClickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    if (jiggleMode) {
                                        onTapInJiggleMode?.invoke()
                                    } else {
                                        onLaunch()
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressMenu()
                                }
                            )
                        }
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("app_tile_${app.packageName}")
            ) {
                GlassAppIcon(
                    app = app,
                    processor = processor,
                    selectedPackPackage = prefs.selectedIconPackPackage,
                    perAppIconOverride = overrideSpec,
                    glassifyEnabled = effectiveGlassify,
                    tintColorArgb = prefs.glassConfig.tintColorArgb,
                    modifier = Modifier.size(iconSize)
                )
                if (showLabel) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = if (isFolderMergeTarget) "Folder" else app.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = IosLabelShadow
                        ),
                        color = FrostWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 76.dp)
                    )
                }
            }

            if (jiggleMode && !isBeingDragged && onRemoveFromHome != null && !app.isBuiltInSettings) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD9D9DE))
                        .border(0.5.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                        .clickable { onRemoveFromHome() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Remove ${app.label}",
                        tint = Color.Black.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassFolderTile(
    folder: HomeGridItemSpec.Folder,
    appsByComponent: Map<String, InstalledAppInfo>,
    prefs: LauncherPrefsState,
    processor: GlassifyProcessor,
    iconSize: Dp = 60.dp,
    showLabel: Boolean = true,
    jiggleMode: Boolean = false,
    isBeingDragged: Boolean = false,
    isDropTarget: Boolean = false,
    onEnterJiggleMode: () -> Unit = {},
    onOpen: () -> Unit,
    onRemoveFolder: () -> Unit,
    dragKey: Any? = null,
    onDragStartRoot: ((Offset) -> Unit)? = null,
    onDragDelta: ((Offset) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bounceScale by animateFloatAsState(
        targetValue = when {
            isDropTarget -> 1.12f
            pressed -> 0.88f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 500f),
        label = "iosFolderBounce"
    )
    val sharedJiggle = LocalJigglePhase.current
    val jiggleDir = remember(folder.id) { if (abs(folder.id.hashCode()) % 2 == 0) 1f else -1f }

    var menuExpanded by remember { mutableStateOf(false) }
    var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentTileCoords by rememberUpdatedState(tileCoords)
    val currentOnDragStartRoot by rememberUpdatedState(onDragStartRoot)
    val currentOnOpen by rememberUpdatedState(onOpen)

    val previewApps = remember(folder.appComponents, appsByComponent) {
        folder.appComponents.mapNotNull { appsByComponent[it] }.take(9)
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { tileCoords = it },
        contentAlignment = Alignment.Center
    ) {
        Box {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = bounceScale
                        scaleY = bounceScale
                        rotationZ = if (jiggleMode && !isBeingDragged) sharedJiggle * 0.9f * jiggleDir else 0f
                        alpha = if (isBeingDragged) 0.18f else 1f
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (jiggleMode && onDragStartRoot != null) {
                            Modifier.pointerInput(jiggleMode, dragKey, folder.id) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial
                                    )
                                    val downTime = System.currentTimeMillis()
                                    val slop = minOf(viewConfiguration.touchSlop * 0.35f, 8f)
                                    var dragStarted = false
                                    val pointerId = down.id

                                    while (true) {
                                        val elapsed = System.currentTimeMillis() - downTime
                                        val remaining = (115L - elapsed).coerceAtLeast(1L)
                                        val event = withTimeoutOrNull(remaining) {
                                            awaitPointerEvent(PointerEventPass.Initial)
                                        }
                                        if (event == null) {
                                            dragStarted = true
                                            val rootPos = currentTileCoords?.localToRoot(down.position)
                                                ?: down.position
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            currentOnDragStartRoot?.invoke(rootPos)
                                            break
                                        }
                                        val change = event.changes.firstOrNull { it.id == pointerId }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) {
                                            if (!dragStarted) {
                                                change?.consume()
                                                currentOnOpen()
                                            }
                                            break
                                        }
                                        val dist = (change.position - down.position).getDistance()
                                        if (dist > slop) {
                                            dragStarted = true
                                            change.consume()
                                            val rootPos = currentTileCoords?.localToRoot(change.position)
                                                ?: change.position
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            currentOnDragStartRoot?.invoke(rootPos)
                                            break
                                        }
                                    }

                                    if (dragStarted) {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            event.changes.forEach { it.consume() }
                                            if (event.changes.none { it.pressed }) {
                                                break
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Modifier.combinedClickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = onOpen,
                                onLongClick = { menuExpanded = true }
                            )
                        }
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("folder_tile_${folder.id}")
            ) {
                // Authentic iOS 3x3 mini icon grid inside squircle glass folder
                LiquidGlassSurface(
                    config = prefs.glassConfig,
                    shape = RoundedCornerShape(16.dp),
                    elevated = true,
                    extraTint = if (isDropTarget) IosSystemBlue.copy(alpha = 0.35f) else null,
                    modifier = Modifier.size(iconSize)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (row in 0 until 3) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                for (col in 0 until 3) {
                                    val idx = row * 3 + col
                                    MiniFolderIconSlot(
                                        app = previewApps.getOrNull(idx),
                                        prefs = prefs,
                                        processor = processor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
                if (showLabel) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = folder.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = IosLabelShadow
                        ),
                        color = FrostWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 76.dp)
                    )
                }
            }

            if (jiggleMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD9D9DE))
                        .clickable { onRemoveFolder() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Delete ${folder.title}",
                        tint = Color.Black.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Rename Folder") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onOpen()
                }
            )
            DropdownMenuItem(
                text = { Text("Customize Home Screen") },
                onClick = {
                    menuExpanded = false
                    onEnterJiggleMode()
                }
            )
            DropdownMenuItem(
                text = { Text("Remove Folder") },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onRemoveFolder()
                }
            )
        }
    }
}

@Composable
private fun MiniFolderIconSlot(
    app: InstalledAppInfo?,
    prefs: LauncherPrefsState,
    processor: GlassifyProcessor,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (app != null) {
            val effectiveGlassify = prefs.perAppGlassifyOverrides[app.componentName] ?: prefs.globalGlassifyEnabled
            GlassAppIcon(
                app = app,
                processor = processor,
                selectedPackPackage = prefs.selectedIconPackPackage,
                perAppIconOverride = prefs.perAppIconOverrides[app.componentName],
                glassifyEnabled = effectiveGlassify,
                tintColorArgb = prefs.glassConfig.tintColorArgb,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun ExpandedGlassFolderOverlay(
    folder: HomeGridItemSpec.Folder?,
    installedApps: List<InstalledAppInfo>,
    appsByComponent: Map<String, InstalledAppInfo>,
    prefs: LauncherPrefsState,
    processor: GlassifyProcessor,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onAddAppToFolder: (String, String) -> Unit,
    onRemoveAppFromFolder: (String, String) -> Unit,
    onOpenContextMenu: (InstalledAppInfo) -> Unit
) {
    AnimatedVisibility(
        visible = folder != null,
        enter = fadeIn(spring(stiffness = 440f)),
        exit = fadeOut(spring(stiffness = 480f))
    ) {
        if (folder == null) return@AnimatedVisibility
        BackHandler { onDismiss() }

        val focusManager = LocalFocusManager.current
        var draftTitle by remember(folder.id) { mutableStateOf(folder.title) }
        var showAddPicker by remember(folder.id) { mutableStateOf(false) }
        var editFolderApps by remember(folder.id) { mutableStateOf(false) }

        val folderApps = remember(folder.appComponents, appsByComponent) {
            folder.appComponents.mapNotNull { appsByComponent[it] }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.84f,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 440f)
                        ) + fadeIn(spring(stiffness = 440f)),
                        exit = scaleOut(
                            targetScale = 0.88f,
                            animationSpec = spring(stiffness = 480f)
                        ) + fadeOut(spring(stiffness = 480f))
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                // Authentic iOS Folder: Editable glass pill title floating above the folder container
                LiquidGlassPill(
                    config = prefs.glassConfig,
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .testTag("folder_rename_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicTextField(
                            value = draftTitle,
                            onValueChange = { next ->
                                draftTitle = next
                                if (next.isNotBlank()) {
                                    onRenameFolder(folder.id, next)
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (draftTitle.isBlank()) {
                                        draftTitle = "Folder"
                                    }
                                    onRenameFolder(folder.id, draftTitle)
                                    focusManager.clearFocus()
                                }
                            ),
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                color = FrostWhite,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(IosSystemBlue),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.Center) {
                                    if (draftTitle.isEmpty()) {
                                        Text(
                                            text = "Folder Name",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = FrostWhite.copy(alpha = 0.45f)
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier.widthIn(min = 90.dp, max = 230.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename Folder",
                            tint = FrostWhite.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                LiquidGlassSurface(
                    config = prefs.glassConfig,
                    shape = RoundedCornerShape(36.dp),
                    elevated = true,
                    blurMultiplier = 1.3f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showAddPicker) {
                            val candidates = remember(installedApps, folder.appComponents) {
                                installedApps.filterNot { folder.appComponents.contains(it.componentName) }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Add to ${folder.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FrostWhite
                                )
                                TextButton(onClick = { showAddPicker = false }) {
                                    Text("Done", color = IosSystemBlue)
                                }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(candidates, key = { it.componentName }) { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .clickable {
                                                onAddAppToFolder(folder.id, app.componentName)
                                                showAddPicker = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GlassAppIcon(
                                            app = app,
                                            processor = processor,
                                            selectedPackPackage = prefs.selectedIconPackPackage,
                                            perAppIconOverride = prefs.perAppIconOverrides[app.componentName],
                                            glassifyEnabled = prefs.perAppGlassifyOverrides[app.componentName] ?: prefs.globalGlassifyEnabled,
                                            tintColorArgb = prefs.glassConfig.tintColorArgb,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = FrostWhite
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { editFolderApps = !editFolderApps }) {
                                    Text(
                                        text = if (editFolderApps) "Done" else "Remove Apps",
                                        color = IosSystemBlue
                                    )
                                }
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 220.dp, max = 320.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 6.dp)
                            ) {
                                items(folderApps, key = { it.componentName }) { app ->
                                    SpringAppIconTile(
                                        app = app,
                                        prefs = prefs,
                                        processor = processor,
                                        iconSize = 58.dp,
                                        jiggleMode = editFolderApps,
                                        onLaunch = {
                                            onDismiss()
                                            onLaunchApp(app)
                                        },
                                        onTapInJiggleMode = {
                                            editFolderApps = false
                                        },
                                        onLongPressMenu = {
                                            onDismiss()
                                            onOpenContextMenu(app)
                                        },
                                        onRemoveFromHome = {
                                            onRemoveAppFromFolder(folder.id, app.componentName)
                                        }
                                    )
                                }
                                item {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { showAddPicker = true }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color.White.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "Add app",
                                                tint = FrostWhite,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = "Add",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = FrostWhite.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IosHomeSearchPill(
    glassConfig: GlassConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "iosSearchPillScale"
    )
    LiquidGlassPill(
        config = glassConfig,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag("home_search_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.cd_search_apps),
                tint = FrostWhite.copy(alpha = 0.92f),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Search",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = FrostWhite.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
fun LiquidGlassDock(
    dockApps: List<InstalledAppInfo>,
    prefs: LauncherPrefsState,
    processor: GlassifyProcessor,
    jiggleMode: Boolean,
    isDragHovering: Boolean = false,
    draggingDockComponent: String? = null,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onTapAppInJiggleMode: ((InstalledAppInfo) -> Unit)? = null,
    onLongPressApp: (InstalledAppInfo, Rect?) -> Unit,
    onStartDockAppDrag: ((InstalledAppInfo, Offset) -> Unit)? = null,
    onDragDockApp: ((Offset) -> Unit)? = null,
    onEndDockAppDrag: (() -> Unit)? = null,
    onCancelDockAppDrag: (() -> Unit)? = null,
    onOpenSpotlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        config = prefs.glassConfig,
        shape = RoundedCornerShape(32.dp),
        elevated = true,
        blurMultiplier = 1.15f,
        extraTint = if (isDragHovering) IosSystemBlue.copy(alpha = 0.25f) else null,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .then(
                if (isDragHovering) {
                    Modifier.border(1.5.dp, IosSystemBlue.copy(alpha = 0.85f), RoundedCornerShape(32.dp))
                } else {
                    Modifier
                }
            )
            .testTag("home_glass_dock")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dockApps.isEmpty()) {
                TextButton(onClick = onOpenSpotlight) {
                    Text("Drag or long-press an app to Dock", color = FrostWhite.copy(alpha = 0.85f))
                }
            } else {
                dockApps.take(4).forEach { app ->
                    var dockBounds by remember(app.componentName) { mutableStateOf<Rect?>(null) }
                    SpringAppIconTile(
                        app = app,
                        prefs = prefs,
                        processor = processor,
                        iconSize = prefs.iconSizeDp.coerceIn(52, 64).dp,
                        showLabel = false,
                        jiggleMode = jiggleMode,
                        isBeingDragged = draggingDockComponent == app.componentName,
                        onLaunch = { onLaunchApp(app) },
                        onTapInJiggleMode = onTapAppInJiggleMode?.let { cb -> { cb(app) } },
                        onLongPressMenu = { onLongPressApp(app, dockBounds) },
                        dragKey = "dock_${app.componentName}",
                        onDragStartRoot = onStartDockAppDrag?.let { cb -> { pos -> cb(app, pos) } },
                        onDragDelta = onDragDockApp,
                        onDragEnd = onEndDockAppDrag,
                        onDragCancel = onCancelDockAppDrag,
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { dockBounds = it.boundsInRoot() }
                    )
                }
            }
        }
    }
}
