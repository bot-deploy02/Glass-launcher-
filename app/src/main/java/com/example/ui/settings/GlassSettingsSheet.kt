package com.example.ui.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.icons.GlassAppIcon
import com.example.icons.GlassifyProcessor
import com.example.icons.InstalledAppInfo
import com.example.ui.LauncherUiState
import com.example.ui.glass.BackdropMode
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.GlassPreset
import com.example.ui.glass.GlassTintOption
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.glass.supportsRenderEffectBlur
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IosGroupedBg
import com.example.ui.theme.IosGroupedCard
import com.example.ui.theme.IosGroupedSeparator
import com.example.ui.theme.IosSystemBlue
import com.example.ui.theme.IosSystemGray
import com.example.ui.theme.IosSystemGreen
import com.example.ui.theme.IosSystemIndigo
import com.example.ui.theme.IosSystemOrange
import com.example.ui.theme.IosSystemRed
import com.example.ui.theme.IosSystemTeal

@Composable
fun GlassSettingsSheet(
    visible: Boolean,
    uiState: LauncherUiState,
    processor: GlassifyProcessor,
    onDismiss: () -> Unit,
    onUpdateGlassConfig: (GlassConfig) -> Unit,
    onApplyPreset: (GlassPreset) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onImportIconPackZip: (Uri) -> Unit,
    onSetGlobalGlassify: (Boolean) -> Unit,
    onRescanAppsAndPacks: () -> Unit,
    onOpenPerAppCustomizer: (InstalledAppInfo) -> Unit,
    onPickVideoWallpaper: (Uri) -> Unit,
    onClearVideoWallpaper: () -> Unit,
    onApplySystemLiveWallpaper: () -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onSetIconSizeDp: (Int) -> Unit,
    onSetShowAppLabels: (Boolean) -> Unit,
    onEnterJiggleMode: () -> Unit,
    onSetControlCenterEnabled: (Boolean) -> Unit,
    onSetReplaceSystemControlCenter: (Boolean) -> Unit,
    onPinQuickSettingsTile: () -> Unit,
    onSetLockScreenEnabled: (Boolean) -> Unit,
    onPreviewControlCenter: () -> Unit,
    onPreviewLockScreen: () -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onResetGlassAndModules: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = spring(dampingRatio = 0.90f, stiffness = 440f)
        ) + fadeIn(spring(stiffness = 440f)),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = spring(stiffness = 480f)
        ) + fadeOut(spring(stiffness = 480f))
    ) {
        BackHandler { onDismiss() }

        val videoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                onPickVideoWallpaper(uri)
            }
        }

        val zipPackPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                onImportIconPackZip(uri)
            }
        }

        val prefs = uiState.prefs
        val glass = prefs.glassConfig
        var confirmResetOpen by remember { mutableStateOf(false) }
        var showAppPickerForCustom by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(IosGroupedBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("glass_settings_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Authentic iOS Top Navigation Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .testTag("settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back to Home",
                            tint = IosSystemBlue,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "Home",
                            style = MaterialTheme.typography.titleMedium,
                            color = IosSystemBlue
                        )
                    }

                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = FrostWhite
                    )

                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = IosSystemBlue
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Large iOS Settings Title + Profile Hero Card
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 34.sp
                                ),
                                color = FrostWhite,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )

                            IosGroupedCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.glassos_icon_fg_1797348399658),
                                        contentDescription = "GlassOS Launcher",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "GlassOS Launcher",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = FrostWhite
                                        )
                                        Text(
                                            text = if (uiState.isDefaultLauncher) {
                                                "Default Home App • Liquid Glass Active"
                                            } else {
                                                "Test Mode • Try features before setting Default"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IosSystemGray
                                        )
                                    }
                                    Icon(
                                        imageVector = if (uiState.isDefaultLauncher) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = if (uiState.isDefaultLauncher) IosSystemGreen else IosSystemGray
                                    )
                                }
                            }
                        }
                    }

                    // Section 1: Liquid Glass & Blur
                    item {
                        IosSettingsSection(header = "LIQUID GLASS & BLUR") {
                            // Real-time Glass Blur Preview Strip
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LiquidGlassSurface(
                                    config = glass,
                                    shape = RoundedCornerShape(22.dp),
                                    elevated = true,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = glass.activePresetName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = FrostWhite
                                            )
                                            Text(
                                                text = if (supportsRenderEffectBlur()) {
                                                    "RenderEffect Blur • ${glass.blurRadiusDp.toInt()}dp"
                                                } else {
                                                    "Frost Diffusion • ${glass.blurRadiusDp.toInt()}dp"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IosSystemTeal
                                            )
                                        }
                                        Text(
                                            text = "${(glass.translucencyAlpha * 100).toInt()}% Alpha",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FrostWhite.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }

                            IosSeparator()

                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Liquid Glass Blur",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = FrostWhite
                                    )
                                    Text(
                                        text = "${glass.blurRadiusDp.toInt()} dp",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IosSystemGray
                                    )
                                }
                                Slider(
                                    value = glass.blurRadiusDp,
                                    onValueChange = {
                                        onUpdateGlassConfig(
                                            glass.copy(blurRadiusDp = it, activePresetName = "Custom")
                                        )
                                    },
                                    valueRange = 0f..32f,
                                    colors = iosSliderColors(),
                                    modifier = Modifier.testTag("liquid_glass_blur_slider")
                                )

                                Text(
                                    text = "Presets",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IosSystemGray
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(GlassPreset.entries) { preset ->
                                        val active = glass.activePresetName == preset.displayName
                                        FilterChip(
                                            selected = active,
                                            onClick = { onApplyPreset(preset) },
                                            label = { Text(preset.displayName) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IosSystemBlue.copy(alpha = 0.25f),
                                                selectedLabelColor = FrostWhite,
                                                containerColor = Color.White.copy(alpha = 0.08f),
                                                labelColor = FrostWhite.copy(alpha = 0.85f)
                                            )
                                        )
                                    }
                                }
                            }

                            IosSeparator()

                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IosSliderRow(
                                    title = "Translucency",
                                    valueText = "${(glass.translucencyAlpha * 100).toInt()}%",
                                    value = glass.translucencyAlpha,
                                    range = 0.08f..0.65f,
                                    onValueChange = {
                                        onUpdateGlassConfig(glass.copy(translucencyAlpha = it, activePresetName = "Custom"))
                                    }
                                )
                                IosSliderRow(
                                    title = "Specular Highlight",
                                    valueText = "${(glass.specularHighlightAlpha * 100).toInt()}%",
                                    value = glass.specularHighlightAlpha,
                                    range = 0.15f..1f,
                                    onValueChange = {
                                        onUpdateGlassConfig(glass.copy(specularHighlightAlpha = it, activePresetName = "Custom"))
                                    }
                                )
                                IosSliderRow(
                                    title = "Refraction Glow",
                                    valueText = "${(glass.refractionIntensity * 100).toInt()}%",
                                    value = glass.refractionIntensity,
                                    range = 0f..1f,
                                    onValueChange = {
                                        onUpdateGlassConfig(glass.copy(refractionIntensity = it, activePresetName = "Custom"))
                                    }
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Liquid Tint",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = FrostWhite
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(GlassTintOption.entries) { option ->
                                        val selected = glass.tintColorArgb == option.argb
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(option.argb))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) FrostWhite else Color.White.copy(alpha = 0.28f),
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    onUpdateGlassConfig(
                                                        glass.copy(tintColorArgb = option.argb, activePresetName = "Custom")
                                                    )
                                                }
                                        )
                                    }
                                }
                            }

                            IosSeparator()

                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IosIconBadge(Icons.Rounded.Wallpaper, IosSystemTeal)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Wallpaper & Video Backdrop",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = FrostWhite
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(BackdropMode.entries) { mode ->
                                        FilterChip(
                                            selected = glass.backdropMode == mode,
                                            onClick = { onUpdateGlassConfig(glass.copy(backdropMode = mode)) },
                                            label = { Text(mode.displayName) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IosSystemBlue.copy(alpha = 0.25f),
                                                selectedLabelColor = FrostWhite,
                                                containerColor = Color.White.copy(alpha = 0.08f),
                                                labelColor = FrostWhite.copy(alpha = 0.8f)
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            videoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        },
                                        enabled = !uiState.busyImporting,
                                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pick_video_wallpaper_button")
                                    ) {
                                        Text(if (uiState.hasCustomVideoWallpaper) "Change Video" else "Choose Any Video")
                                    }

                                    if (uiState.hasCustomVideoWallpaper) {
                                        TextButton(onClick = onClearVideoWallpaper) {
                                            Text("Remove", color = IosSystemRed)
                                        }
                                    }
                                }

                                if (uiState.hasCustomVideoWallpaper) {
                                    TextButton(
                                        onClick = onApplySystemLiveWallpaper,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Text(
                                            text = "Set Video as Android System Live Wallpaper >",
                                            color = IosSystemTeal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section 2: Icons & Glassify
                    item {
                        IosSettingsSection(header = "ICONS & GLASSIFY ENGINE") {
                            IosToggleRow(
                                icon = Icons.Rounded.AutoAwesome,
                                iconColor = IosSystemIndigo,
                                title = "Glassify Icons",
                                subtitle = "iOS squircle glass coat & specular rim",
                                checked = prefs.globalGlassifyEnabled,
                                onCheckedChange = onSetGlobalGlassify,
                                testTag = "global_glassify_switch"
                            )

                            IosSeparator()

                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IosIconBadge(Icons.Rounded.Layers, IosSystemOrange)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "Icon Packs (appfilter.xml)",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = FrostWhite
                                        )
                                    }
                                    TextButton(onClick = onRescanAppsAndPacks) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = IosSystemBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Rescan", color = IosSystemBlue)
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = prefs.selectedIconPackPackage == null,
                                            onClick = { onSelectIconPack(null) },
                                            label = { Text("System Default") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IosSystemBlue.copy(alpha = 0.25f),
                                                selectedLabelColor = FrostWhite,
                                                containerColor = Color.White.copy(alpha = 0.08f),
                                                labelColor = FrostWhite.copy(alpha = 0.8f)
                                            )
                                        )
                                    }
                                    items(uiState.discoveredIconPacks, key = { it.packageName }) { pack ->
                                        FilterChip(
                                            selected = prefs.selectedIconPackPackage == pack.packageName,
                                            onClick = { onSelectIconPack(pack.packageName) },
                                            label = { Text("${pack.label} (${pack.mappedCount})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IosSystemBlue.copy(alpha = 0.25f),
                                                selectedLabelColor = FrostWhite,
                                                containerColor = Color.White.copy(alpha = 0.08f),
                                                labelColor = FrostWhite.copy(alpha = 0.8f)
                                            )
                                        )
                                    }
                                }

                                if (uiState.discoveredIconPacks.isEmpty()) {
                                    Text(
                                        text = "Install any ADW/Nova icon pack APK via Chrome/Play Store (it appears here once installed) or import a .zip icon pack directly below.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IosSystemGray,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        zipPackPicker.launch(
                                            arrayOf(
                                                "application/zip",
                                                "application/x-zip-compressed",
                                                "application/octet-stream"
                                            )
                                        )
                                    },
                                    enabled = !uiState.busyImporting,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C2E)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("import_zip_icon_pack_button")
                                ) {
                                    Text("Import Icon Pack (.zip)", color = IosSystemBlue)
                                }
                            }

                            IosSeparator()

                            IosChevronRow(
                                icon = Icons.Rounded.Palette,
                                iconColor = IosSystemBlue,
                                title = "Per-App Icon & Glassify",
                                valueText = "${prefs.perAppIconOverrides.size + prefs.perAppGlassifyOverrides.size} custom",
                                onClick = { showAppPickerForCustom = true }
                            )
                        }
                    }

                    // Section 3: Home Screen, Control Center & Lock Screen
                    item {
                        IosSettingsSection(header = "HOME SCREEN & MODULES") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IosIconBadge(Icons.Rounded.GridView, IosSystemBlue)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Home Grid Columns",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = FrostWhite
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(4, 5).forEach { cols ->
                                        FilterChip(
                                            selected = prefs.gridColumns == cols,
                                            onClick = { onSetGridColumns(cols) },
                                            label = { Text("${cols}x") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IosSystemBlue.copy(alpha = 0.25f),
                                                selectedLabelColor = FrostWhite,
                                                containerColor = Color.White.copy(alpha = 0.08f),
                                                labelColor = FrostWhite.copy(alpha = 0.8f)
                                            )
                                        )
                                    }
                                }
                            }

                            IosSeparator()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IosIconBadge(Icons.Rounded.Apps, IosSystemTeal)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Icon Size",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = FrostWhite
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("S" to 52, "M" to 60, "L" to 66).forEach { (label, dpVal) ->
                                        FilterChip(
                                            selected = prefs.iconSizeDp == dpVal,
                                            onClick = { onSetIconSizeDp(dpVal) },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IosSystemBlue.copy(alpha = 0.25f),
                                                selectedLabelColor = FrostWhite,
                                                containerColor = Color.White.copy(alpha = 0.08f),
                                                labelColor = FrostWhite.copy(alpha = 0.8f)
                                            ),
                                            modifier = Modifier.testTag("icon_size_${label.lowercase()}_chip")
                                        )
                                    }
                                }
                            }

                            IosSeparator()

                            IosToggleRow(
                                icon = Icons.Rounded.AutoAwesome,
                                iconColor = IosSystemBlue,
                                title = "Show App Labels",
                                subtitle = "Turn off for a clean minimal iOS Home look",
                                checked = prefs.showAppLabels,
                                onCheckedChange = onSetShowAppLabels,
                                testTag = "show_app_labels_switch"
                            )

                            IosSeparator()

                            IosChevronRow(
                                icon = Icons.Rounded.Apps,
                                iconColor = IosSystemGreen,
                                title = "Customize Home Screen",
                                valueText = "Move, Folders & Pages",
                                onClick = {
                                    onDismiss()
                                    onEnterJiggleMode()
                                }
                            )

                            IosSeparator()

                            IosToggleRow(
                                icon = Icons.Rounded.Tune,
                                iconColor = IosSystemGray,
                                title = "Control Center",
                                subtitle = "Swipe down from top-right on Home",
                                checked = prefs.controlCenterEnabled,
                                onCheckedChange = onSetControlCenterEnabled,
                                testTag = "control_center_toggle"
                            )

                            if (prefs.controlCenterEnabled) {
                                IosSeparator()
                                IosToggleRow(
                                    icon = Icons.Rounded.Tune,
                                    iconColor = IosSystemBlue,
                                    title = "Replace Normal Control Center",
                                    subtitle = "Uses iOS top status bar on Home & intercepts top-right pull-down instead of Android's shade",
                                    checked = prefs.replaceSystemControlCenter,
                                    onCheckedChange = onSetReplaceSystemControlCenter,
                                    testTag = "replace_control_center_toggle"
                                )
                                IosSeparator()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onPinQuickSettingsTile)
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .testTag("pin_qs_tile_button"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Add Control Center Quick Tile",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = IosSystemBlue
                                        )
                                        Text(
                                            text = "Access GlassOS Control from Android's shade inside any app",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IosSystemGray
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = IosSystemGray
                                    )
                                }
                                IosSeparator()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onPreviewControlCenter)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Open Control Center",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = IosSystemBlue
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = IosSystemGray
                                    )
                                }
                            }

                            IosSeparator()

                            IosToggleRow(
                                icon = Icons.Rounded.Lock,
                                iconColor = IosSystemRed,
                                title = "Lock Screen Overlay",
                                subtitle = "Off by default. Visual overlay; system biometric/PIN lock remains primary.",
                                checked = prefs.lockScreenEnabled,
                                onCheckedChange = onSetLockScreenEnabled,
                                testTag = "lock_screen_toggle"
                            )

                            if (prefs.lockScreenEnabled) {
                                IosSeparator()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onPreviewLockScreen)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Preview Lock Screen",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = IosSystemBlue
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = IosSystemGray
                                    )
                                }
                            }
                        }
                    }

                    // Section 4: Default Launcher & Crash-Loop Safeguards
                    item {
                        IosSettingsSection(
                            header = "DEFAULT LAUNCHER & SAFEGUARDS",
                            footer = "Test Liquid Glass Blur, App Library, and Control Center before setting GlassOS as your default Android Home app."
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onRequestSetDefaultLauncher)
                                    .padding(horizontal = 16.dp, vertical = 13.dp)
                                    .testTag("set_default_launcher_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IosIconBadge(
                                    Icons.Rounded.Home,
                                    if (uiState.isDefaultLauncher) IosSystemGreen else IosSystemBlue
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (uiState.isDefaultLauncher) "Default Home App (Active)" else "Set as Default Launcher",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = IosSystemBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = IosSystemGray
                                )
                            }

                            IosSeparator()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { confirmResetOpen = true }
                                    .padding(horizontal = 16.dp, vertical = 13.dp)
                                    .testTag("reset_glass_settings_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IosIconBadge(Icons.Rounded.RestartAlt, IosSystemRed)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Reset Glass & Module Settings",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = IosSystemRed,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            IosSeparator()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IosIconBadge(Icons.Rounded.Shield, IosSystemGreen)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Crash-Loop Recovery Guard",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = FrostWhite
                                    )
                                    Text(
                                        text = "Armed • Auto-reverts risky effects if startup fails twice",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IosSystemGray
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }

        if (confirmResetOpen) {
            AlertDialog(
                onDismissRequest = { confirmResetOpen = false },
                title = { Text("Reset Glass & Module Settings?") },
                text = {
                    Text("This restores default Liquid Frosted blur, clears third-party icon pack overrides, and turns off optional Lock Screen overlays. Your home screen layout stays intact.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            confirmResetOpen = false
                            onResetGlassAndModules()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemRed)
                    ) {
                        Text("Reset")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmResetOpen = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showAppPickerForCustom) {
            AlertDialog(
                onDismissRequest = { showAppPickerForCustom = false },
                title = { Text("Customize App Icon") },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(uiState.installedApps, key = { it.componentName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showAppPickerForCustom = false
                                        onOpenPerAppCustomizer(app)
                                    }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassAppIcon(
                                    app = app,
                                    processor = processor,
                                    selectedPackPackage = prefs.selectedIconPackPackage,
                                    perAppIconOverride = prefs.perAppIconOverrides[app.componentName],
                                    glassifyEnabled = prefs.perAppGlassifyOverrides[app.componentName] ?: prefs.globalGlassifyEnabled,
                                    tintColorArgb = glass.tintColorArgb,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAppPickerForCustom = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

@Composable
private fun IosSettingsSection(
    header: String,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                letterSpacing = 0.5.sp
            ),
            color = IosSystemGray,
            modifier = Modifier.padding(start = 16.dp, bottom = 7.dp)
        )
        IosGroupedCard(content = content)
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                color = IosSystemGray,
                modifier = Modifier.padding(start = 16.dp, top = 7.dp, end = 16.dp)
            )
        }
    }
}

@Composable
private fun IosGroupedCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(IosGroupedCard),
        content = content
    )
}

@Composable
private fun IosSeparator() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = IosGroupedSeparator,
        modifier = Modifier.padding(start = 56.dp)
    )
}

@Composable
private fun IosIconBadge(icon: ImageVector, color: Color) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = FrostWhite,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun IosToggleRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IosIconBadge(icon, iconColor)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = FrostWhite
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = IosSystemGray
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = FrostWhite,
                checkedTrackColor = IosSystemGreen,
                uncheckedThumbColor = FrostWhite,
                uncheckedTrackColor = Color(0xFF39393D),
                uncheckedBorderColor = Color.Transparent
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun IosChevronRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    valueText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IosIconBadge(icon, iconColor)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = FrostWhite,
            modifier = Modifier.weight(1f)
        )
        if (valueText.isNotEmpty()) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = IosSystemGray
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = IosSystemGray
        )
    }
}

@Composable
private fun IosSliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = FrostWhite.copy(alpha = 0.9f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = IosSystemGray
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = iosSliderColors()
        )
    }
}

@Composable
private fun iosSliderColors() = SliderDefaults.colors(
    thumbColor = FrostWhite,
    activeTrackColor = IosSystemBlue,
    inactiveTrackColor = Color(0xFF3A3A3C)
)
