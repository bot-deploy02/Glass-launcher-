package com.example.ui.home

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.icons.GlassAppIcon
import com.example.icons.GlassifyProcessor
import com.example.icons.IconPackRepository
import com.example.icons.InstalledAppInfo
import com.example.safety.CrashGuard
import com.example.safety.GlassWidgetType
import com.example.safety.HomeGridItemSpec
import com.example.safety.LauncherPrefsState
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.GlassTintOption
import com.example.ui.glass.LiquidGlassDivider
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IosSystemBlue
import com.example.ui.theme.IosSystemGreen
import com.example.ui.theme.IosSystemRed
import com.example.ui.theme.IosSystemTeal
import com.example.weather.WeatherLoadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeGlassWidgetCard(
    widget: HomeGridItemSpec.Widget,
    glassConfig: GlassConfig,
    gridColumns: Int,
    jiggleMode: Boolean,
    isBeingDragged: Boolean = false,
    iconRepository: IconPackRepository,
    onUpdateWidget: (String, (HomeGridItemSpec.Widget) -> HomeGridItemSpec.Widget) -> Unit,
    onImportPhoto: (String, Uri) -> Unit,
    onCycleGlassPreset: () -> Unit,
    onRemoveWidget: () -> Unit,
    onDragStartRoot: ((Offset) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bounceScale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "widgetBounce"
    )

    val jiggleAngle = if (jiggleMode) {
        val infinite = rememberInfiniteTransition(label = "widgetJiggle")
        val phase = remember(widget.id) { if (abs(widget.id.hashCode()) % 2 == 0) 1f else -1f }
        val angle by infinite.animateFloat(
            initialValue = -0.9f * phase,
            targetValue = 0.9f * phase,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 150, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "widgetJiggleRot"
        )
        angle
    } else 0f

    var showOptionsDialog by remember { mutableStateOf(false) }
    var showEditNoteDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportPhoto(widget.id, uri)
        }
    }

    val widgetConfig = remember(glassConfig, widget.glassifyEnabled, widget.customTintArgb) {
        val tint = widget.customTintArgb ?: glassConfig.tintColorArgb
        if (widget.glassifyEnabled) {
            glassConfig.copy(
                tintColorArgb = tint,
                refractionIntensity = (glassConfig.refractionIntensity + 0.15f).coerceIn(0f, 1f),
                specularHighlightAlpha = (glassConfig.specularHighlightAlpha + 0.12f).coerceIn(0.2f, 1f)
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

    val onWidgetClick = {
        if (jiggleMode) {
            showOptionsDialog = true
        } else {
            when (widget.widgetType) {
                GlassWidgetType.GLASS_NOTE -> showEditNoteDialog = true
                GlassWidgetType.PHOTO_FRAME -> photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
                GlassWidgetType.STYLE_SWITCHER -> onCycleGlassPreset()
                else -> showOptionsDialog = true
            }
        }
    }

    val haptic = LocalHapticFeedback.current
    var cardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentCardCoords by rememberUpdatedState(cardCoords)
    val currentOnDragStartRoot by rememberUpdatedState(onDragStartRoot)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(146.dp)
            .onGloballyPositioned { cardCoords = it }
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = bounceScale
                rotationZ = if (isBeingDragged) 0f else jiggleAngle
                alpha = if (isBeingDragged) 0.20f else 1f
            }
            .testTag("home_widget_${widget.id}")
    ) {
        LiquidGlassSurface(
            config = widgetConfig,
            shape = RoundedCornerShape(26.dp),
            elevated = widget.glassifyEnabled,
            extraTint = widget.customTintArgb?.let { Color(it) },
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (jiggleMode && onDragStartRoot != null) {
                        Modifier.pointerInput(jiggleMode, widget.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                val downTime = System.currentTimeMillis()
                                val slop = minOf(viewConfiguration.touchSlop * 0.45f, 10f)
                                var dragStarted = false
                                val pointerId = down.id

                                while (true) {
                                    val elapsed = System.currentTimeMillis() - downTime
                                    val remaining = (160L - elapsed).coerceAtLeast(1L)
                                    val event = withTimeoutOrNull(remaining) {
                                        awaitPointerEvent(PointerEventPass.Initial)
                                    }
                                    if (event == null) {
                                        dragStarted = true
                                        val rootPos = currentCardCoords?.localToRoot(down.position)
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
                                            showOptionsDialog = true
                                        }
                                        break
                                    }
                                    val dist = (change.position - down.position).getDistance()
                                    if (dist > slop) {
                                        dragStarted = true
                                        change.consume()
                                        val rootPos = currentCardCoords?.localToRoot(change.position)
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
                            interactionSource = interaction,
                            indication = null,
                            onClick = onWidgetClick,
                            onLongClick = { showOptionsDialog = true }
                        )
                    }
                )
        ) {
            when (widget.widgetType) {
                GlassWidgetType.WEATHER -> WeatherWidgetBody(WeatherLoadState.Unavailable("Weather", "Open Today View for live forecast"))
                GlassWidgetType.CLOCK -> ClockWidgetBody(widgetConfig)
                GlassWidgetType.BATTERY -> BatteryWidgetBody()
                GlassWidgetType.SUGGESTIONS_GRID -> CalendarWidgetBody()
                GlassWidgetType.CALENDAR -> CalendarWidgetBody()
                GlassWidgetType.STORAGE_MEMORY -> TelemetryWidgetBody()
                GlassWidgetType.GLASS_NOTE -> NoteWidgetBody(widget.noteText)
                GlassWidgetType.PHOTO_FRAME -> PhotoWidgetBody(widget.photoFileName, iconRepository)
                GlassWidgetType.STYLE_SWITCHER -> StyleSwitcherWidgetBody(glassConfig)
            }
        }

        if (jiggleMode) {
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

    if (showOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showOptionsDialog = false },
            title = { Text("${widget.widgetType.displayName} Widget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (widget.glassifyEnabled) "Glassify: Enabled (liquid sheen & blur)" else "Glassify: Off (minimal matte)",
                        style = MaterialTheme.typography.bodyMedium
                    )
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
                            val nextSpan = if (widget.spanColumns >= gridColumns) 2 else gridColumns
                            onUpdateWidget(widget.id) { it.copy(spanColumns = nextSpan) }
                            showOptionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (widget.spanColumns >= gridColumns) "Switch to Compact (2-Col)" else "Switch to Wide (Full Row)")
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

@Composable
fun WeatherWidgetBody(
    weatherState: WeatherLoadState,
    onEditCityOrRetry: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (onEditCityOrRetry != null) Modifier.clickable(onClick = onEditCityOrRetry)
                else Modifier
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        when (weatherState) {
            is WeatherLoadState.Loading -> {
                Text("Loading live weather...", style = MaterialTheme.typography.titleSmall, color = FrostWhite)
                Text("Tap to set city", style = MaterialTheme.typography.labelSmall, color = FrostWhite.copy(alpha = 0.72f))
            }
            is WeatherLoadState.Unavailable -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(weatherState.cityName, style = MaterialTheme.typography.titleMedium, color = FrostWhite)
                        Text("--°", style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp), color = FrostWhite)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Icon(Icons.Rounded.Cloud, contentDescription = null, tint = FrostWhite, modifier = Modifier.size(22.dp))
                        Text(weatherState.reason, style = MaterialTheme.typography.labelSmall, color = FrostWhite.copy(alpha = 0.78f))
                    }
                }
                Text(
                    text = "Tap to set city or retry live forecast",
                    style = MaterialTheme.typography.labelSmall,
                    color = FrostWhite.copy(alpha = 0.72f)
                )
            }
            is WeatherLoadState.Ready -> {
                val data = weatherState.data
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = data.cityName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = FrostWhite
                        )
                        Text(
                            text = "${data.currentTempC}°",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Light
                            ),
                            color = FrostWhite
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Icon(
                            imageVector = weatherIconForCode(data.weatherCode),
                            contentDescription = data.conditionText,
                            tint = FrostWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = data.conditionText,
                            style = MaterialTheme.typography.labelMedium,
                            color = FrostWhite
                        )
                        Text(
                            text = "H:${data.highTempC}° L:${data.lowTempC}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = FrostWhite.copy(alpha = 0.85f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    data.hourly.take(6).forEach { point ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = point.hourLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = FrostWhite.copy(alpha = 0.78f)
                            )
                            Icon(
                                imageVector = weatherIconForCode(point.weatherCode),
                                contentDescription = null,
                                tint = FrostWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${point.tempCelsius}°",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = FrostWhite
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun weatherIconForCode(code: Int): ImageVector = when (code) {
    0, 1 -> Icons.Rounded.WbSunny
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> Icons.Rounded.Grain
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.Cloud
}

@Composable
fun IosDialClockWidgetBody() {
    val tzCity = remember {
        TimeZone.getDefault().id.substringAfterLast('/').replace('_', ' ').uppercase()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F6F8))
            .padding(10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val rx = w * 0.45f
            val ry = h * 0.45f
            val tickCount = 60
            for (i in 0 until tickCount) {
                val angle = (i / tickCount.toFloat()) * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
                val cosA = cos(angle)
                val sinA = sin(angle)
                val outerX = cx + rx * cosA
                val outerY = cy + ry * sinA
                val innerRatio = if (i % 5 == 0) 0.86f else 0.90f
                val innerX = cx + rx * innerRatio * cosA
                val innerY = cy + ry * innerRatio * sinA
                drawLine(
                    color = Color(0xFF1C1C1E).copy(alpha = if (i % 5 == 0) 0.85f else 0.45f),
                    start = Offset(innerX, innerY),
                    end = Offset(outerX, outerY),
                    strokeWidth = if (i % 5 == 0) 2.2f else 1.5f,
                    cap = StrokeCap.Round
                )
            }
        }
        IosDialClockReadout(tzCity = tzCity)
    }
}

@Composable
private fun IosDialClockReadout(tzCity: String) {
    val hmFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val secFormat = remember { SimpleDateFormat("s", Locale.getDefault()) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val dateObj = remember(nowMs) { Date(nowMs) }
    val timeText = remember(nowMs / 60_000L) { hmFormat.format(dateObj) }
    val secText = secFormat.format(dateObj)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = tzCity.take(14),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = Color(0xFF1C1C1E),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = timeText,
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color(0xFF1C1C1E)
        )
        Text(
            text = secText,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = Color(0xFF3A3A3C)
        )
    }
}

@Composable
fun CalendarWidgetBody() {
    val now = remember { Date() }
    val weekday = remember(now) { SimpleDateFormat("EEEE", Locale.getDefault()).format(now).uppercase() }
    val dayNum = remember(now) { SimpleDateFormat("d", Locale.getDefault()).format(now) }
    val monthYear = remember(now) { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(now) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = weekday,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = IosSystemRed
            )
            Text(
                text = dayNum,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = FrostWhite
            )
        }
        Text(
            text = monthYear,
            style = MaterialTheme.typography.labelSmall,
            color = FrostWhite.copy(alpha = 0.72f)
        )
    }
}

@Composable
fun Suggestions2x4WidgetBody(
    apps: List<InstalledAppInfo>,
    prefs: LauncherPrefsState,
    processor: GlassifyProcessor,
    onLaunchApp: (InstalledAppInfo) -> Unit
) {
    val gridApps = remember(apps) { apps.take(8) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        for (row in 0 until 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (col in 0 until 4) {
                    val app = gridApps.getOrNull(row * 4 + col)
                    if (app != null) {
                        val effectiveGlassify = prefs.perAppGlassifyOverrides[app.componentName]
                            ?: prefs.globalGlassifyEnabled
                        GlassAppIcon(
                            app = app,
                            processor = processor,
                            selectedPackPackage = prefs.selectedIconPackPackage,
                            perAppIconOverride = prefs.perAppIconOverrides[app.componentName],
                            glassifyEnabled = effectiveGlassify,
                            tintColorArgb = prefs.glassConfig.tintColorArgb,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onLaunchApp(app) }
                        )
                    } else {
                        Spacer(modifier = Modifier.size(50.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ClockWidgetBody(config: GlassConfig) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeText = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs)) }
    val dayText = remember(nowMs) { SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(nowMs)) }
    val dateText = remember(nowMs) { SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(nowMs)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dayText.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = IceCyan
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelMedium,
                color = FrostWhite.copy(alpha = 0.78f)
            )
        }
        Text(
            text = timeText,
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold
            ),
            color = FrostWhite
        )
        Text(
            text = config.activePresetName,
            style = MaterialTheme.typography.labelSmall,
            color = FrostWhite.copy(alpha = 0.65f)
        )
    }
}

@Composable
fun BatteryWidgetBody() {
    val context = LocalContext.current
    var batteryPct by remember { mutableIntStateOf(100) }
    var charging by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            CrashGuard.safeCall("battery_widget", Unit) {
                val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            }
            delay(20_000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = if (batteryPct > 20) IosSystemGreen else IosSystemRed,
                    startAngle = -90f,
                    sweepAngle = (batteryPct / 100f) * 360f,
                    useCenter = false,
                    style = stroke
                )
            }
            Icon(
                imageVector = if (charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = null,
                tint = FrostWhite,
                modifier = Modifier.size(24.dp)
            )
        }

        Text(
            text = "$batteryPct%",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 28.sp
            ),
            color = FrostWhite
        )
    }
}

@Composable
fun TelemetryWidgetBody() {
    val context = LocalContext.current
    var ramUsedFraction by remember { mutableStateOf(0.45f) }
    var ramLabel by remember { mutableStateOf("RAM") }
    var storageUsedFraction by remember { mutableStateOf(0.50f) }
    var storageLabel by remember { mutableStateOf("Storage") }

    LaunchedEffect(Unit) {
        CrashGuard.safeCall("telemetry_widget", Unit) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val memInfo = ActivityManager.MemoryInfo()
                am.getMemoryInfo(memInfo)
                val totalGb = memInfo.totalMem / (1024f * 1024f * 1024f)
                val availGb = memInfo.availMem / (1024f * 1024f * 1024f)
                val used = (totalGb - availGb).coerceAtLeast(0f)
                ramUsedFraction = if (totalGb > 0f) (used / totalGb).coerceIn(0f, 1f) else 0.5f
                ramLabel = String.format(Locale.US, "%.1f / %.1f GB free", availGb, totalGb)
            }
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalStorage = stat.totalBytes.toFloat()
            val availStorage = stat.availableBytes.toFloat()
            storageUsedFraction = if (totalStorage > 0f) ((totalStorage - availStorage) / totalStorage).coerceIn(0f, 1f) else 0.5f
            storageLabel = String.format(Locale.US, "%.0f GB free", availStorage / (1024f * 1024f * 1024f))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "DEVICE TELEMETRY",
            style = MaterialTheme.typography.labelSmall,
            color = IosSystemTeal
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Memory, contentDescription = null, tint = FrostWhite, modifier = Modifier.size(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Memory", style = MaterialTheme.typography.labelMedium, color = FrostWhite)
                        Text(ramLabel, style = MaterialTheme.typography.labelSmall, color = FrostWhite.copy(alpha = 0.72f))
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { ramUsedFraction },
                        color = IosSystemBlue,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Storage, contentDescription = null, tint = FrostWhite, modifier = Modifier.size(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Storage", style = MaterialTheme.typography.labelMedium, color = FrostWhite)
                        Text(storageLabel, style = MaterialTheme.typography.labelSmall, color = FrostWhite.copy(alpha = 0.72f))
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { storageUsedFraction },
                        color = IosSystemGreen,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun NoteWidgetBody(noteText: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = null,
                tint = Color(0xFFFFD60A),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "NOTES",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFFD60A)
            )
        }
        LiquidGlassDivider(alpha = 0.16f)
        Text(
            text = noteText,
            style = MaterialTheme.typography.bodyLarge,
            color = FrostWhite,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PhotoWidgetBody(photoFileName: String?, iconRepository: IconPackRepository) {
    var bmp by remember(photoFileName) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photoFileName) {
        bmp = if (photoFileName.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            iconRepository.loadCustomFileIconBitmap(photoFileName)
        }
    }

    val loaded = bmp
    if (loaded != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = "Pinned Glass Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("Photos", style = MaterialTheme.typography.labelSmall, color = FrostWhite)
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = IceCyan,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap to Pick Photo",
                style = MaterialTheme.typography.labelMedium,
                color = FrostWhite.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
fun StyleSwitcherWidgetBody(glassConfig: GlassConfig) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = IceCyan,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "GLASSIFY",
                style = MaterialTheme.typography.labelSmall,
                color = IceCyan
            )
        }
        Column {
            Text(
                text = glassConfig.activePresetName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = FrostWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Tap to cycle blur",
                style = MaterialTheme.typography.labelSmall,
                color = FrostWhite.copy(alpha = 0.72f)
            )
        }
    }
}
