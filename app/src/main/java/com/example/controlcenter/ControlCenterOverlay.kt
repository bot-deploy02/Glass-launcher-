package com.example.controlcenter

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.safety.CrashGuard
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.LiquidGlassPill
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IosSystemBlue
import com.example.ui.theme.IosSystemGreen
import com.example.ui.theme.IosSystemIndigo
import com.example.ui.theme.IosSystemOrange

@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    glassConfig: GlassConfig,
    lockScreenEnabled: Boolean,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { -it / 4 },
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f)
        ) + scaleIn(
            initialScale = 0.94f,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f)
        ) + fadeIn(spring(dampingRatio = 0.9f, stiffness = 340f)),
        exit = slideOutVertically(
            targetOffsetY = { -it / 4 },
            animationSpec = spring(dampingRatio = 0.9f, stiffness = 380f)
        ) + scaleOut(targetScale = 0.95f) + fadeOut(spring(stiffness = 380f))
    ) {
        BackHandler { onDismiss() }

        val context = LocalContext.current
        val activity = context as? Activity
        val audioManager = remember(context) {
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }
        val maxVolume = remember(audioManager) {
            audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        }
        var volumeFraction by remember(visible) {
            val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVolume / 2)
            mutableFloatStateOf(current.toFloat() / maxVolume.toFloat())
        }

        val canWriteSystemSettings = remember(visible) {
            Settings.System.canWrite(context)
        }
        var brightnessFraction by remember(visible) {
            val sysVal = CrashGuard.safeCall("read_brightness", 170) {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 170)
            }
            mutableFloatStateOf((sysVal / 255f).coerceIn(0.05f, 1f))
        }

        var torchOn by remember { mutableStateOf(false) }
        var isPlayingMedia by remember { mutableStateOf(audioManager?.isMusicActive == true) }

        var dismissDrag by remember { mutableStateOf(0f) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f))
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dismissDrag = 0f },
                        onVerticalDrag = { _, dragAmount -> dismissDrag += dragAmount },
                        onDragEnd = {
                            if (dismissDrag < -85f) {
                                onDismiss()
                            }
                            dismissDrag = 0f
                        }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp)
                .testTag("control_center_overlay"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 2.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(FrostWhite.copy(alpha = 0.45f))
                )
                // Row 1: 2x2 Connectivity Cluster + 2x2 Media Card (authentic iOS layout)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LiquidGlassSurface(
                        config = glassConfig,
                        shape = RoundedCornerShape(28.dp),
                        elevated = true,
                        blurMultiplier = 1.25f,
                        modifier = Modifier
                            .weight(1f)
                            .height(156.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IosCircleGlyph(
                                    icon = Icons.Rounded.AirplanemodeActive,
                                    contentDescription = "Airplane Mode",
                                    circleColor = IosSystemOrange,
                                    onClick = {
                                        launchSettingsIntentSafely(
                                            context,
                                            Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS),
                                            "Airplane Mode",
                                            onShowMessage
                                        )
                                    }
                                )
                                IosCircleGlyph(
                                    icon = Icons.Rounded.CellTower,
                                    contentDescription = "Cellular",
                                    circleColor = IosSystemGreen,
                                    onClick = {
                                        launchSettingsIntentSafely(
                                            context,
                                            Intent(Settings.ACTION_WIRELESS_SETTINGS),
                                            "Cellular",
                                            onShowMessage
                                        )
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IosCircleGlyph(
                                    icon = Icons.Rounded.Wifi,
                                    contentDescription = "Wi-Fi",
                                    circleColor = IosSystemBlue,
                                    onClick = {
                                        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                                        } else {
                                            Intent(Settings.ACTION_WIFI_SETTINGS)
                                        }
                                        launchSettingsIntentSafely(context, intent, "Wi-Fi", onShowMessage)
                                    }
                                )
                                IosCircleGlyph(
                                    icon = Icons.Rounded.Bluetooth,
                                    contentDescription = "Bluetooth",
                                    circleColor = IosSystemBlue,
                                    onClick = {
                                        launchSettingsIntentSafely(
                                            context,
                                            Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                                            "Bluetooth",
                                            onShowMessage
                                        )
                                    }
                                )
                            }
                        }
                    }

                    LiquidGlassSurface(
                        config = glassConfig,
                        shape = RoundedCornerShape(28.dp),
                        elevated = true,
                        blurMultiplier = 1.25f,
                        modifier = Modifier
                            .weight(1f)
                            .height(156.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = "Now Playing",
                                tint = FrostWhite.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.End)
                            )
                            Text(
                                text = if (isPlayingMedia) "Playing" else "Not Playing",
                                style = MaterialTheme.typography.titleSmall,
                                color = FrostWhite.copy(alpha = 0.85f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        dispatchMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                        isPlayingMedia = !isPlayingMedia
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingMedia) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play Pause",
                                        tint = FrostWhite,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        dispatchMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_NEXT)
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next Track",
                                        tint = FrostWhite,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Row 2: Left 2x2 Quick Tiles + Right Dual Vertical Pill Sliders (Brightness & Volume)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            IosSquareTile(
                                icon = Icons.Rounded.Palette,
                                contentDescription = "Glass Settings",
                                tint = FrostWhite,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(71.dp),
                                glassConfig = glassConfig,
                                onClick = {
                                    onDismiss()
                                    onOpenSettings()
                                }
                            )
                            IosSquareTile(
                                icon = Icons.Rounded.Lock,
                                contentDescription = "Lock Screen",
                                tint = if (lockScreenEnabled) IosSystemIndigo else FrostWhite.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(71.dp),
                                glassConfig = glassConfig,
                                onClick = {
                                    if (lockScreenEnabled) {
                                        onDismiss()
                                        onOpenLockScreen()
                                    } else {
                                        onShowMessage("Enable Lock Screen in Settings")
                                    }
                                }
                            )
                        }

                        LiquidGlassSurface(
                            config = glassConfig,
                            shape = RoundedCornerShape(24.dp),
                            elevated = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(71.dp)
                                .clickable {
                                    launchSettingsIntentSafely(
                                        context,
                                        Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS),
                                        "Focus",
                                        onShowMessage
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(IosSystemIndigo.copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = "Focus",
                                        tint = IosSystemIndigo,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = "Focus",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FrostWhite
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(156.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        IosVerticalGlassSlider(
                            fraction = brightnessFraction,
                            icon = Icons.Rounded.Brightness6,
                            contentDescription = "Brightness",
                            glassConfig = glassConfig,
                            onValueChange = { value ->
                                brightnessFraction = value
                                applyBrightnessSafely(context, activity, value, canWriteSystemSettings)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        IosVerticalGlassSlider(
                            fraction = volumeFraction,
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Volume",
                            glassConfig = glassConfig,
                            onValueChange = { value ->
                                volumeFraction = value
                                CrashGuard.safeCall("set_volume", Unit) {
                                    val target = (value * maxVolume).toInt().coerceIn(0, maxVolume)
                                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Row 3: 4 Bottom Circular Quick Glass Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    IosSquareTile(
                        icon = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = "Flashlight",
                        tint = if (torchOn) Color(0xFFFFD60A) else FrostWhite,
                        active = torchOn,
                        glassConfig = glassConfig,
                        modifier = Modifier
                            .weight(1f)
                            .height(71.dp),
                        onClick = {
                            val next = !torchOn
                            if (toggleFlashlightSafely(context, next)) {
                                torchOn = next
                            } else {
                                onShowMessage("Flashlight unavailable")
                            }
                        }
                    )
                    IosSquareTile(
                        icon = Icons.Rounded.CameraAlt,
                        contentDescription = "Camera",
                        tint = FrostWhite,
                        glassConfig = glassConfig,
                        modifier = Modifier
                            .weight(1f)
                            .height(71.dp),
                        onClick = {
                            launchSettingsIntentSafely(
                                context,
                                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                                "Camera",
                                onShowMessage
                            )
                        }
                    )
                    IosSquareTile(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Android Settings",
                        tint = FrostWhite,
                        glassConfig = glassConfig,
                        modifier = Modifier
                            .weight(1f)
                            .height(71.dp),
                        onClick = {
                            launchSettingsIntentSafely(
                                context,
                                Intent(Settings.ACTION_SETTINGS),
                                "System Settings",
                                onShowMessage
                            )
                        }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (!canWriteSystemSettings) {
                    LiquidGlassPill(
                        config = glassConfig,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(CircleShape)
                            .clickable {
                                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                launchSettingsIntentSafely(context, intent, "Write Settings", onShowMessage)
                            }
                    ) {
                        Text(
                            text = "Allow system-wide brightness access",
                            style = MaterialTheme.typography.labelSmall,
                            color = FrostWhite.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IosCircleGlyph(
    icon: ImageVector,
    contentDescription: String,
    circleColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(circleColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = FrostWhite,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun IosSquareTile(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    glassConfig: GlassConfig,
    active: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        config = glassConfig,
        shape = RoundedCornerShape(24.dp),
        elevated = true,
        extraTint = if (active) Color.White.copy(alpha = 0.85f) else null,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) Color.Black else tint,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun IosVerticalGlassSlider(
    fraction: Float,
    icon: ImageVector,
    contentDescription: String,
    glassConfig: GlassConfig,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var heightPx by remember { mutableFloatStateOf(1f) }

    LiquidGlassSurface(
        config = glassConfig,
        shape = RoundedCornerShape(26.dp),
        elevated = true,
        modifier = modifier
            .fillMaxHeight()
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = -dragAmount / heightPx
                    onValueChange((fraction + delta).coerceIn(0.02f, 1f))
                }
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(fraction.coerceIn(0.04f, 1f))
                    .background(Color.White.copy(alpha = 0.88f))
            )
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (fraction > 0.25f) Color(0xFF1C1C1E) else FrostWhite,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .size(24.dp)
            )
        }
    }
}

private fun dispatchMediaKey(audioManager: AudioManager?, keyCode: Int) {
    CrashGuard.safeCall("media_key_$keyCode", Unit) {
        audioManager?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}

private fun applyBrightnessSafely(
    context: Context,
    activity: Activity?,
    fraction: Float,
    canWriteSystem: Boolean
) {
    CrashGuard.safeCall("apply_brightness", Unit) {
        activity?.window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = fraction.coerceIn(0.05f, 1f)
            win.attributes = lp
        }
        if (canWriteSystem) {
            val sysVal = (fraction * 255).toInt().coerceIn(10, 255)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                sysVal
            )
        }
    }
}

private fun toggleFlashlightSafely(context: Context, enable: Boolean): Boolean {
    return CrashGuard.safeCall("flashlight_toggle", false) {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            return@safeCall false
        }
        val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return@safeCall false
        val cameraId = camManager.cameraIdList.firstOrNull() ?: return@safeCall false
        camManager.setTorchMode(cameraId, enable)
        true
    }
}

private fun launchSettingsIntentSafely(
    context: Context,
    intent: Intent,
    label: String,
    onShowMessage: (String) -> Unit
) {
    val launched = CrashGuard.safeCall("cc_intent_$label", false) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }
    if (!launched) {
        onShowMessage("$label unavailable")
    }
}
