package com.example.ui.settings

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.icons.GlassAppIcon
import com.example.icons.GlassifyProcessor
import com.example.icons.IconPackInfo
import com.example.icons.IconPackRepository
import com.example.icons.InstalledAppInfo
import com.example.safety.LauncherPrefsState
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IceCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PerAppIconCustomizerDialog(
    app: InstalledAppInfo?,
    prefs: LauncherPrefsState,
    discoveredPacks: List<IconPackInfo>,
    selectedPackDrawables: List<String>,
    iconRepository: IconPackRepository,
    processor: GlassifyProcessor,
    onLoadDrawablesForPack: (String) -> Unit,
    onSetPerAppGlassify: (componentName: String, enabled: Boolean?) -> Unit,
    onSetPerAppIcon: (componentName: String, packPackage: String?, drawableName: String?) -> Unit,
    onImportCustomIconImage: (componentName: String, uri: Uri) -> Unit,
    onDismiss: () -> Unit
) {
    if (app == null) return

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportCustomIconImage(app.componentName, uri)
        }
    }

    var activePackPkg by remember(app.componentName, prefs.selectedIconPackPackage) {
        mutableStateOf(
            prefs.selectedIconPackPackage ?: discoveredPacks.firstOrNull()?.packageName
        )
    }

    LaunchedEffect(activePackPkg) {
        activePackPkg?.let { onLoadDrawablesForPack(it) }
    }

    val perAppGlassify = prefs.perAppGlassifyOverrides[app.componentName]
    val effectiveGlassify = perAppGlassify ?: prefs.globalGlassifyEnabled
    val currentOverride = prefs.perAppIconOverrides[app.componentName]

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            config = prefs.glassConfig,
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            blurMultiplier = 1.25f,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GlassAppIcon(
                            app = app,
                            processor = processor,
                            selectedPackPackage = prefs.selectedIconPackPackage,
                            perAppIconOverride = currentOverride,
                            glassifyEnabled = effectiveGlassify,
                            tintColorArgb = prefs.glassConfig.tintColorArgb,
                            modifier = Modifier.size(54.dp)
                        )
                        Column {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = FrostWhite
                            )
                            Text(
                                text = if (currentOverride != null) "Custom Icon Active" else "Default / Pack Icon",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceCyan
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = FrostWhite
                        )
                    }
                }

                // Per-App Glassify 3-way selector
                Text(
                    text = "Per-App Glassify Processor",
                    style = MaterialTheme.typography.titleSmall,
                    color = FrostWhite
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        null to "Global",
                        true to "Glass On",
                        false to "Glass Off"
                    )
                    modes.forEach { (value, label) ->
                        val selected = perAppGlassify == value
                        FilterChip(
                            selected = selected,
                            onClick = { onSetPerAppGlassify(app.componentName, value) },
                            label = { Text(label) },
                            leadingIcon = if (value == true) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IceCyan.copy(alpha = 0.25f),
                                selectedLabelColor = FrostWhite,
                                containerColor = Color.White.copy(alpha = 0.08f),
                                labelColor = FrostWhite.copy(alpha = 0.8f)
                            )
                        )
                    }
                }

                // Per-App Icon Pack Override Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Override Icon from Pack",
                        style = MaterialTheme.typography.titleSmall,
                        color = FrostWhite
                    )
                    if (currentOverride != null || perAppGlassify != null) {
                        TextButton(onClick = {
                            onSetPerAppIcon(app.componentName, null, null)
                            onSetPerAppGlassify(app.componentName, null)
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = IceCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Revert App", color = IceCyan)
                        }
                    }
                }

                if (discoveredPacks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "No installed or imported icon packs yet. You can still pick any PNG/image from your device below or import a .zip pack in Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FrostWhite.copy(alpha = 0.78f)
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(discoveredPacks, key = { it.packageName }) { pack ->
                            FilterChip(
                                selected = activePackPkg == pack.packageName,
                                onClick = { activePackPkg = pack.packageName },
                                label = { Text(pack.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IceCyan.copy(alpha = 0.25f),
                                    selectedLabelColor = FrostWhite,
                                    containerColor = Color.White.copy(alpha = 0.08f),
                                    labelColor = FrostWhite.copy(alpha = 0.8f)
                                )
                            )
                        }
                    }

                    val packPkg = activePackPkg
                    if (packPkg != null && selectedPackDrawables.isNotEmpty()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                        ) {
                            items(selectedPackDrawables, key = { "$packPkg:$it" }) { drawableName ->
                                PackDrawableThumb(
                                    packPackage = packPkg,
                                    drawableName = drawableName,
                                    selected = currentOverride == "$packPkg:$drawableName",
                                    iconRepository = iconRepository,
                                    onClick = {
                                        onSetPerAppIcon(app.componentName, packPkg, drawableName)
                                    }
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pick Custom PNG / Photo from Device",
                        color = IceCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PackDrawableThumb(
    packPackage: String,
    drawableName: String,
    selected: Boolean,
    iconRepository: IconPackRepository,
    onClick: () -> Unit
) {
    var bmp by remember(packPackage, drawableName) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(packPackage, drawableName) {
        bmp = withContext(Dispatchers.IO) {
            iconRepository.loadPackDrawableBitmap(packPackage, drawableName, 96)
        }
    }

    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = if (selected) 0.22f else 0.08f))
            .border(
                width = if (selected) 1.5.dp else 0.5.dp,
                color = if (selected) IceCyan else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bmp
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = drawableName,
                modifier = Modifier.size(40.dp)
            )
        } else {
            Text(
                text = drawableName.take(2).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = FrostWhite.copy(alpha = 0.7f)
            )
        }
    }
}
