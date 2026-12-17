package com.example.ui.home

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.icons.GlassifyProcessor
import com.example.icons.IconPackRepository
import com.example.icons.InstalledAppInfo
import com.example.safety.GlassWidgetType
import com.example.safety.HomeGridItemSpec
import com.example.ui.LauncherUiState
import com.example.ui.glass.GlassTintOption
import com.example.ui.glass.LiquidGlassPill
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IosSystemBlue
import com.example.ui.theme.IosSystemRed
import kotlin.math.abs

@Composable
fun TodayViewPage(
    uiState: LauncherUiState,
    processor: GlassifyProcessor,
    iconRepository: IconPackRepository,
    todayEditMode: Boolean,
    onSetTodayEditMode: (Boolean) -> Unit,
    onOpenWidgetGallery: () -> Unit,
    onUpdateWidget: (String, (HomeGridItemSpec.Widget) -> HomeGridItemSpec.Widget) -> Unit,
    onImportWidgetPhoto: (String, Uri) -> Unit,
    onRemoveTodayWidget: (String) -> Unit,
    onResetTodayWidgets: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onSetWeatherCity: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onCycleGlassPreset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.prefs
    val widgets = prefs.todayViewWidgets
    var showCityDialog by remember { mutableStateOf(false) }

    val suggestedApps = remember(uiState.installedApps, prefs.dockComponents) {
        val nonSettings = uiState.installedApps.filterNot { it.isBuiltInSettings }
        val dockApps = prefs.dockComponents.mapNotNull { uiState.appsByComponent[it] }
        (dockApps + nonSettings).distinctBy { it.componentName }.take(8)
    }

    if (todayEditMode) {
        BackHandler { onSetTodayEditMode(false) }
    }

    val sharedTodayJiggle = if (todayEditMode) {
        val infinite = rememberInfiniteTransition(label = "sharedTodayJiggle")
        val phase by infinite.animateFloat(
            initialValue = -1.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 145, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sharedTodayJiggleAngle"
        )
        phase
    } else 0f

    CompositionLocalProvider(LocalJigglePhase provides sharedTodayJiggle) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = todayEditMode,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPill(
                        config = prefs.glassConfig,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onOpenWidgetGallery() }
                            .testTag("today_add_widget_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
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
                            .clickable { showCityDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Set City",
                                tint = FrostWhite,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "City",
                                style = MaterialTheme.typography.labelMedium,
                                color = FrostWhite
                            )
                        }
                    }

                    LiquidGlassPill(
                        config = prefs.glassConfig,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onResetTodayWidgets() }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Restore Default Today View",
                            tint = FrostWhite,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .size(16.dp)
                        )
                    }
                }

                LiquidGlassPill(
                    config = prefs.glassConfig,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onSetTodayEditMode(false) }
                        .testTag("today_edit_done_button")
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = FrostWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(
                items = widgets,
                key = { it.id },
                span = { widget -> GridItemSpan(widget.spanColumns.coerceIn(2, 4)) }
            ) { widget ->
                Box(
                    modifier = Modifier.animateItem(
                        placementSpec = spring(dampingRatio = 0.82f, stiffness = 360f)
                    )
                ) {
                    TodayViewWidgetTile(
                        widget = widget,
                        uiState = uiState,
                        suggestedApps = suggestedApps,
                        processor = processor,
                        iconRepository = iconRepository,
                        editMode = todayEditMode,
                        onLaunchApp = onLaunchApp,
                        onUpdateWidget = onUpdateWidget,
                        onImportWidgetPhoto = onImportWidgetPhoto,
                        onRemoveWidget = { onRemoveTodayWidget(widget.id) },
                        onOpenCityDialog = { showCityDialog = true },
                        onRefreshWeather = onRefreshWeather,
                        onOpenControlCenter = onOpenControlCenter,
                        onCycleGlassPreset = onCycleGlassPreset
                    )
                }
            }

            item(span = { GridItemSpan(4) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassPill(
                        config = prefs.glassConfig,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSetTodayEditMode(!todayEditMode) }
                            .testTag("today_view_edit_button")
                    ) {
                        Text(
                            text = if (todayEditMode) "Done" else "Edit",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            color = FrostWhite,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
    }

    if (showCityDialog) {
        var cityDraft by remember(prefs.weatherCity) { mutableStateOf(prefs.weatherCity) }
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Weather Location") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cityDraft,
                        onValueChange = { cityDraft = it.take(40) },
                        label = { Text("City name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Powered by live Open-Meteo forecasts (no API key required).",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSetWeatherCity(cityDraft)
                    showCityDialog = false
                }) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCityDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodayViewWidgetTile(
    widget: HomeGridItemSpec.Widget,
    uiState: LauncherUiState,
    suggestedApps: List<InstalledAppInfo>,
    processor: GlassifyProcessor,
    iconRepository: IconPackRepository,
    editMode: Boolean,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onUpdateWidget: (String, (HomeGridItemSpec.Widget) -> HomeGridItemSpec.Widget) -> Unit,
    onImportWidgetPhoto: (String, Uri) -> Unit,
    onRemoveWidget: () -> Unit,
    onOpenCityDialog: () -> Unit,
    onRefreshWeather: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onCycleGlassPreset: () -> Unit
) {
    val prefs = uiState.prefs
    val glassConfig = prefs.glassConfig
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bounceScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "todayWidgetBounce"
    )

    val sharedJiggle = LocalJigglePhase.current
    val jiggleDir = remember(widget.id) { if (abs(widget.id.hashCode()) % 2 == 0) 1f else -1f }
    val jiggleAngle = if (editMode) sharedJiggle * 0.55f * jiggleDir else 0f

    var showOptionsDialog by remember { mutableStateOf(false) }
    var showEditNoteDialog by remember { mutableStateOf(false) }
    var showHabitConfigDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportWidgetPhoto(widget.id, uri)
        }
    }

    val cardHeight = remember(widget.widgetType, widget.spanColumns) {
        when (widget.widgetType) {
            GlassWidgetType.WEATHER -> 178.dp
            GlassWidgetType.SUGGESTIONS_GRID -> 150.dp
            GlassWidgetType.CLOCK,
            GlassWidgetType.BATTERY,
            GlassWidgetType.CALENDAR,
            GlassWidgetType.PHOTO_FRAME,
            GlassWidgetType.STYLE_SWITCHER,
            GlassWidgetType.FOCUS_TIMER,
            GlassWidgetType.HABIT_COUNTER -> 156.dp
            GlassWidgetType.STORAGE_MEMORY,
            GlassWidgetType.GLASS_NOTE,
            GlassWidgetType.WORLD_CLOCK,
            GlassWidgetType.QUICK_TOOLS,
            GlassWidgetType.MEDIA_PLAYER -> 148.dp
        }
    }

    val widgetConfig = remember(glassConfig, widget.glassifyEnabled, widget.customTintArgb) {
        val tint = widget.customTintArgb ?: glassConfig.tintColorArgb
        if (widget.glassifyEnabled) {
            glassConfig.copy(
                tintColorArgb = tint,
                refractionIntensity = (glassConfig.refractionIntensity + 0.14f).coerceIn(0f, 1f),
                specularHighlightAlpha = (glassConfig.specularHighlightAlpha + 0.14f).coerceIn(0.24f, 1f)
            )
        } else {
            glassConfig.copy(
                blurRadiusDp = 0f,
                translucencyAlpha = 0.56f,
                tintColorArgb = 0xFF1C1C1E,
                refractionIntensity = 0f,
                specularHighlightAlpha = 0.18f
            )
        }
    }

    val handleWidgetClick: () -> Unit = {
        if (editMode) {
            showOptionsDialog = true
        } else {
            when (widget.widgetType) {
                GlassWidgetType.WEATHER -> onOpenCityDialog()
                GlassWidgetType.GLASS_NOTE -> showEditNoteDialog = true
                GlassWidgetType.HABIT_COUNTER -> showHabitConfigDialog = true
                GlassWidgetType.PHOTO_FRAME -> photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
                GlassWidgetType.STYLE_SWITCHER -> onCycleGlassPreset()
                else -> showOptionsDialog = true
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = bounceScale
                rotationZ = jiggleAngle
            }
            .testTag("today_widget_${widget.id}")
    ) {
        val useCrispDialCard = widget.widgetType == GlassWidgetType.CLOCK &&
            widget.customTintArgb == null &&
            widget.glassifyEnabled

        if (useCrispDialCard) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFFF6F6F8),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = handleWidgetClick,
                        onLongClick = { showOptionsDialog = true }
                    )
            ) {
                IosDialClockWidgetBody()
            }
        } else {
            LiquidGlassSurface(
                config = widgetConfig,
                shape = RoundedCornerShape(26.dp),
                elevated = widget.glassifyEnabled,
                extraTint = widget.customTintArgb?.let { Color(it) },
                modifier = Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = handleWidgetClick,
                        onLongClick = { showOptionsDialog = true }
                    )
            ) {
                when (widget.widgetType) {
                    GlassWidgetType.WEATHER -> WeatherWidgetBody(
                        weatherState = uiState.weatherState,
                        onEditCityOrRetry = {
                            if (editMode) showOptionsDialog = true else onOpenCityDialog()
                        }
                    )
                    GlassWidgetType.CLOCK -> ClockWidgetBody(widgetConfig)
                    GlassWidgetType.BATTERY -> BatteryWidgetBody()
                    GlassWidgetType.SUGGESTIONS_GRID -> Suggestions2x4WidgetBody(
                        apps = suggestedApps,
                        prefs = prefs,
                        processor = processor,
                        onLaunchApp = { app ->
                            if (editMode) showOptionsDialog = true else onLaunchApp(app)
                        }
                    )
                    GlassWidgetType.CALENDAR -> CalendarWidgetBody()
                    GlassWidgetType.STORAGE_MEMORY -> TelemetryWidgetBody()
                    GlassWidgetType.GLASS_NOTE -> NoteWidgetBody(widget.noteText)
                    GlassWidgetType.PHOTO_FRAME -> PhotoWidgetBody(widget.photoFileName, iconRepository)
                    GlassWidgetType.STYLE_SWITCHER -> StyleSwitcherWidgetBody(glassConfig)
                    GlassWidgetType.FOCUS_TIMER -> FocusTimerWidgetBody()
                    GlassWidgetType.WORLD_CLOCK -> WorldClockWidgetBody()
                    GlassWidgetType.QUICK_TOOLS -> QuickToolsWidgetBody(onOpenControlCenter = onOpenControlCenter)
                    GlassWidgetType.MEDIA_PLAYER -> MediaPlayerWidgetBody()
                    GlassWidgetType.HABIT_COUNTER -> HabitCounterWidgetBody(
                        widget = widget,
                        onIncrement = {
                            onUpdateWidget(widget.id) { cur ->
                                cur.copy(counterValue = (cur.counterValue + 1).coerceAtMost(99))
                            }
                        },
                        onDecrement = {
                            onUpdateWidget(widget.id) { cur ->
                                cur.copy(counterValue = (cur.counterValue - 1).coerceAtLeast(0))
                            }
                        }
                    )
                }
            }
        }

        if (editMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-4).dp, y = (-4).dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD9D9DE))
                    .border(0.5.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                    .clickable { onRemoveWidget() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Remove ${widget.widgetType.displayName}",
                    tint = Color.Black.copy(alpha = 0.88f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }

    if (showEditNoteDialog) {
        var draft by remember(widget.noteText) { mutableStateOf(widget.noteText) }
        AlertDialog(
            onDismissRequest = { showEditNoteDialog = false },
            title = { Text("Edit Glass Note") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(140) },
                    label = { Text("Pinned Note") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateWidget(widget.id) { it.copy(noteText = draft.ifBlank { "Tap to edit note" }) }
                    showEditNoteDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNoteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showHabitConfigDialog) {
        var titleDraft by remember(widget.counterTitle) { mutableStateOf(widget.counterTitle) }
        var goalDraft by remember(widget.counterGoal) { mutableStateOf(widget.counterGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showHabitConfigDialog = false },
            title = { Text("Daily Counter Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it.take(18) },
                        label = { Text("Habit Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = goalDraft,
                        onValueChange = { next -> goalDraft = next.filter { it.isDigit() }.take(2) },
                        label = { Text("Daily Target (1–99)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val goal = goalDraft.toIntOrNull()?.coerceIn(1, 99) ?: 8
                    onUpdateWidget(widget.id) {
                        it.copy(
                            counterTitle = titleDraft.trim().ifBlank { "Hydration" },
                            counterGoal = goal
                        )
                    }
                    showHabitConfigDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        onUpdateWidget(widget.id) { it.copy(counterValue = 0) }
                        showHabitConfigDialog = false
                    }) {
                        Text("Reset Count")
                    }
                    TextButton(onClick = { showHabitConfigDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    if (showOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showOptionsDialog = false },
            title = { Text("${widget.widgetType.displayName} Widget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (widget.widgetType == GlassWidgetType.WEATHER) {
                        Button(
                            onClick = {
                                showOptionsDialog = false
                                onOpenCityDialog()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Change Weather City")
                        }
                        Button(
                            onClick = {
                                showOptionsDialog = false
                                onRefreshWeather()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Refresh Forecast")
                        }
                    }

                    Button(
                        onClick = {
                            onUpdateWidget(widget.id) { it.copy(glassifyEnabled = !it.glassifyEnabled) }
                            showOptionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (widget.glassifyEnabled) "Turn Off Glassify" else "Enable Glassify")
                    }

                    Button(
                        onClick = {
                            val nextSpan = if (widget.spanColumns >= 4) 2 else 4
                            onUpdateWidget(widget.id) { it.copy(spanColumns = nextSpan) }
                            showOptionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (widget.spanColumns >= 4) "Switch to Half Width (2-Col)" else "Switch to Full Width (4-Col)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassTintOption.entries.forEach { option ->
                            val selected = widget.customTintArgb == option.argb
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(option.argb))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) FrostWhite else Color.Gray,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdateWidget(widget.id) { it.copy(customTintArgb = option.argb, glassifyEnabled = true) }
                                        showOptionsDialog = false
                                    }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showOptionsDialog = false
                    onRemoveWidget()
                }) {
                    Text("Remove Widget", color = IosSystemRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOptionsDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}
