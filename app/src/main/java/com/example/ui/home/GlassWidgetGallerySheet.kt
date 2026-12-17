package com.example.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.safety.GlassWidgetType
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.GlassTintOption
import com.example.ui.glass.LiquidGlassDivider
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IosSystemBlue
import com.example.ui.theme.IosSystemGreen

@Composable
fun GlassWidgetGallerySheet(
    visible: Boolean,
    glassConfig: GlassConfig,
    gridColumns: Int,
    onAddWidget: (type: GlassWidgetType, spanColumns: Int, glassifyEnabled: Boolean, customTintArgb: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = 440f)),
        exit = fadeOut(spring(stiffness = 480f))
    ) {
        BackHandler { onDismiss() }

        var glassifyWidgets by remember { mutableStateOf(true) }
        var selectedTint by remember { mutableStateOf<Long?>(null) }
        var selectedSpan by remember(gridColumns) { mutableIntStateOf(2) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 48.dp, start = 12.dp, end = 12.dp, bottom = 10.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            LiquidGlassSurface(
                config = glassConfig,
                shape = RoundedCornerShape(32.dp),
                elevated = true,
                blurMultiplier = 1.25f,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .animateEnterExit(
                        enter = slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                        ),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = spring(stiffness = 480f)
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("widget_gallery_sheet")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Add Widgets",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = FrostWhite
                            )
                            Text(
                                text = "Configure Glassify style, size & liquid tint",
                                style = MaterialTheme.typography.labelMedium,
                                color = FrostWhite.copy(alpha = 0.72f)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Widget Gallery",
                                tint = FrostWhite
                            )
                        }
                    }

                    // Glassify & Size controls bar
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = IosSystemBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Glassify Widget Surface",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FrostWhite
                                )
                            }
                            Switch(
                                checked = glassifyWidgets,
                                onCheckedChange = { glassifyWidgets = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = FrostWhite,
                                    checkedTrackColor = IosSystemGreen
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectedSpan == 2,
                                    onClick = { selectedSpan = 2 },
                                    label = { Text("Small (2x)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = IosSystemBlue.copy(alpha = 0.25f),
                                        selectedLabelColor = FrostWhite
                                    )
                                )
                                FilterChip(
                                    selected = selectedSpan >= gridColumns,
                                    onClick = { selectedSpan = gridColumns },
                                    label = { Text("Wide (${gridColumns}x)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = IosSystemBlue.copy(alpha = 0.25f),
                                        selectedLabelColor = FrostWhite
                                    )
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GlassTintOption.entries.take(4).forEach { option ->
                                    val active = selectedTint == option.argb
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(option.argb))
                                            .border(
                                                width = if (active) 2.dp else 1.dp,
                                                color = if (active) FrostWhite else Color.White.copy(alpha = 0.3f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                selectedTint = if (active) null else option.argb
                                            }
                                    )
                                }
                            }
                        }
                    }

                    LiquidGlassDivider()

                    LazyColumn(
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(GlassWidgetType.entries) { widgetType ->
                            val effectiveConfig = if (glassifyWidgets) {
                                glassConfig.copy(
                                    tintColorArgb = selectedTint ?: glassConfig.tintColorArgb
                                )
                            } else {
                                glassConfig.copy(
                                    blurRadiusDp = 0f,
                                    translucencyAlpha = 0.56f,
                                    tintColorArgb = 0xFF1C1C1E
                                )
                            }
                            LiquidGlassSurface(
                                config = effectiveConfig,
                                shape = RoundedCornerShape(24.dp),
                                elevated = glassifyWidgets,
                                extraTint = selectedTint?.let { Color(it) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = widgetType.displayName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = FrostWhite
                                        )
                                        Text(
                                            text = widgetType.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FrostWhite.copy(alpha = 0.78f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Button(
                                        onClick = {
                                            val spanToUse = if (selectedSpan >= gridColumns) gridColumns else widgetType.defaultSpan.coerceAtMost(gridColumns)
                                            onAddWidget(widgetType, spanToUse, glassifyWidgets, selectedTint)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("add_widget_${widgetType.name.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add")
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
