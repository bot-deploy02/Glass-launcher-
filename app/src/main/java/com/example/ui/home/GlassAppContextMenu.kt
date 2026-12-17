package com.example.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.safety.LauncherPrefsState
import com.example.ui.AppContextMenuTarget
import com.example.ui.glass.LiquidGlassDivider
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IosSystemRed
import kotlin.math.roundToInt

@Composable
fun GlassAppContextMenuOverlay(
    target: AppContextMenuTarget?,
    prefs: LauncherPrefsState,
    onDismiss: () -> Unit,
    onEditHomeScreen: () -> Unit,
    onCustomizeIcon: () -> Unit,
    onToggleDock: () -> Unit,
    onAddToHome: (() -> Unit)?,
    onCreateFolder: (() -> Unit)?,
    onRateOnPlayStore: () -> Unit,
    onAppInfo: () -> Unit,
    onRemoveFromHome: (() -> Unit)?,
    onUninstallApp: () -> Unit
) {
    val anchor = target?.anchorBounds
    val originY = if (anchor != null && anchor.top > 900f) 1f else 0f

    AnimatedVisibility(
        visible = target != null,
        enter = fadeIn(spring(stiffness = 460f)),
        exit = fadeOut(spring(stiffness = 480f))
    ) {
        if (target == null) return@AnimatedVisibility
        BackHandler { onDismiss() }

        val app = target.app
        val density = LocalDensity.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.14f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            val screenWidthPx = with(density) { maxWidth.toPx() }
            val screenHeightPx = with(density) { maxHeight.toPx() }
            val menuWidthDp = 236.dp
            val menuWidthPx = with(density) { menuWidthDp.toPx() }
            val marginPx = with(density) { 14.dp.toPx() }
            val gapPx = with(density) { 8.dp.toPx() }

            val visibleRowCount = 5 +
                (if (onAddToHome != null) 1 else 0) +
                (if (onCreateFolder != null) 1 else 0) +
                (if (onRemoveFromHome != null && !app.isBuiltInSettings) 1 else 0) +
                (if (!app.isBuiltInSettings && !app.isSystemApp) 1 else 0)
            val estMenuHeightPx = with(density) { (visibleRowCount * 42 + 12).dp.toPx() }

            val offset = if (anchor != null) {
                val alignLeft = anchor.left
                val clampedX = alignLeft.coerceIn(marginPx, (screenWidthPx - menuWidthPx - marginPx).coerceAtLeast(marginPx))
                val spaceBelow = screenHeightPx - anchor.bottom - marginPx
                val yPos = if (spaceBelow >= estMenuHeightPx + gapPx) {
                    anchor.bottom + gapPx
                } else {
                    (anchor.top - estMenuHeightPx - gapPx).coerceAtLeast(marginPx)
                }
                IntOffset(clampedX.roundToInt(), yPos.roundToInt())
            } else {
                IntOffset(
                    ((screenWidthPx - menuWidthPx) / 2f).roundToInt(),
                    ((screenHeightPx - estMenuHeightPx) / 2f).roundToInt()
                )
            }

            LiquidGlassSurface(
                config = prefs.glassConfig,
                shape = RoundedCornerShape(18.dp),
                elevated = true,
                blurMultiplier = 1.25f,
                modifier = Modifier
                    .offset { offset }
                    .width(menuWidthDp)
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.82f,
                            transformOrigin = TransformOrigin(0.5f, originY),
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 440f)
                        ) + fadeIn(spring(stiffness = 440f)),
                        exit = scaleOut(
                            targetScale = 0.88f,
                            transformOrigin = TransformOrigin(0.5f, originY),
                            animationSpec = spring(stiffness = 480f)
                        ) + fadeOut(spring(stiffness = 480f))
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("glass_app_context_menu")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GlassContextMenuRow(
                        label = "Edit Home Screen",
                        icon = Icons.Rounded.Apps,
                        onClick = {
                            onDismiss()
                            onEditHomeScreen()
                        }
                    )
                    LiquidGlassDivider(alpha = 0.14f)

                    GlassContextMenuRow(
                        label = "Change App Icon",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            onDismiss()
                            onCustomizeIcon()
                        }
                    )
                    LiquidGlassDivider(alpha = 0.14f)

                    if (onAddToHome != null) {
                        GlassContextMenuRow(
                            label = "Add to Home Screen",
                            icon = Icons.Rounded.AddToHomeScreen,
                            onClick = {
                                onDismiss()
                                onAddToHome()
                            }
                        )
                        LiquidGlassDivider(alpha = 0.14f)
                    }

                    GlassContextMenuRow(
                        label = if (target.isDockItem) "Remove from Dock" else "Move to Dock",
                        icon = Icons.Rounded.PushPin,
                        onClick = {
                            onDismiss()
                            onToggleDock()
                        }
                    )
                    LiquidGlassDivider(alpha = 0.14f)

                    if (onCreateFolder != null) {
                        GlassContextMenuRow(
                            label = "New Folder",
                            icon = Icons.Rounded.CreateNewFolder,
                            onClick = {
                                onDismiss()
                                onCreateFolder()
                            }
                        )
                        LiquidGlassDivider(alpha = 0.14f)
                    }

                    GlassContextMenuRow(
                        label = "Rate on Play Store",
                        icon = Icons.Rounded.StarRate,
                        onClick = {
                            onDismiss()
                            onRateOnPlayStore()
                        }
                    )
                    LiquidGlassDivider(alpha = 0.14f)

                    GlassContextMenuRow(
                        label = "App Info",
                        icon = Icons.Rounded.Info,
                        onClick = {
                            onDismiss()
                            onAppInfo()
                        }
                    )

                    if (onRemoveFromHome != null && !app.isBuiltInSettings) {
                        LiquidGlassDivider(alpha = 0.14f)
                        GlassContextMenuRow(
                            label = "Remove from Home",
                            icon = Icons.Rounded.RemoveCircleOutline,
                            tint = IosSystemRed,
                            onClick = {
                                onDismiss()
                                onRemoveFromHome()
                            }
                        )
                    }

                    if (!app.isBuiltInSettings && !app.isSystemApp) {
                        LiquidGlassDivider(alpha = 0.14f)
                        GlassContextMenuRow(
                            label = "Uninstall App",
                            icon = Icons.Rounded.DeleteForever,
                            tint = IosSystemRed,
                            onClick = {
                                onDismiss()
                                onUninstallApp()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassContextMenuRow(
    label: String,
    icon: ImageVector,
    tint: Color = FrostWhite,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            ),
            color = tint
        )
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint.copy(alpha = 0.90f),
            modifier = Modifier.size(18.dp)
        )
    }
}
