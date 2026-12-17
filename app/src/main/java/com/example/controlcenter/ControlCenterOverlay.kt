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
import android.app.NotificationManager
import android.provider.AlarmClock
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
        enter = fadeIn(spring(dampingRatio = 0.92f, stiffness = 420f)),
        exit = fadeOut(spring(stiffness = 460f))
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
        var lastAppliedVolumeStep by remember(visible) {
            mutableIntStateOf(audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVolume / 2))
        }

        val canWriteSystemSettings = remember(visible) {
            Settings.System.canWrite(context)
        }
        val initialSysBrightness = remember(visible) {
            CrashGuard.safeCall("read_brightness", 170) {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 170)
            }
        }
        var brightnessFraction by remember(visible) {
            mutableFloatStateOf((initialSysBrightness / 255f).coerceIn(0.05f, 1f))
        }
        var lastAppliedSysBrightness by remember(visible) {
            mutableIntStateOf(initialSysBrightness)
        }

        var torchOn by remember { mutableStateOf(false) }
        var isPlayingMedia by remember(visible) { mutableStateOf(audioManager?.isMusicActive == true) }

        val airplaneOn = remember(visible) {
            CrashGuard.safeCall("cc_airplane_state", false) {
                Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
            }
        }
        val wifiOn = remember(visible) {
            CrashGuard.safeCall("cc_wifi_state", true) {
                Settings.Global.getInt(context.contentResolver, "wifi_on", 1) != 0
            }
        }
        val bluetoothOn = remember(visible) {
            CrashGuard.safeCall("cc_bt_state", true) {
                Settings.Global.getInt(context.contentResolver, "bluetooth_on", 0) != 0
            }
        }
        val dndActive = remember(visible) {
            CrashGuard.safeCall("cc_dnd_state", false) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
                filter != NotificationManager.INTERRUPTION_FILTER_ALL
            }
        }
        var autoRotateEnabled by remember(visible) {
            mutableStateOf(
                CrashGuard.safeCall("cc_rotate_state", true) {
                    Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) != 0
                }
            )
        }
        var ringerMode by remember(visible) {
            mutableIntStateOf(
                CrashGuard.safeCall("cc_ringer_state", AudioManager.RINGER_MODE_NORMAL) {
                    audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
                }
            )
        }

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
                    .animateEnterExit(
                        enter = slideInVertically(
                            initialOffsetY = { -it / 5 },
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                        ) + scaleIn(
                            initialScale = 0.95f,
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                        ),
                        exit = slideOutVertically(
                            targetOffsetY = { -it / 5 },
                            animationSpec = spring(stiffness = 460f)
                        ) + scaleOut(
                            targetScale = 0.95f,
                            animationSpec = spring(stiffness = 460f)
                        )
                    )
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
                                    circleColor = if (airplaneOn) IosSystemOrange else Color.White.copy(alpha = 0.22f),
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
                                    circleColor = if (!airplaneOn) IosSystemGreen else Color.White.copy(alpha = 0.22f),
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
                                    circleColor = if (wifiOn) IosSystemBlue else Color.White.copy(alpha = 0.22f),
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
                                    circleColor = if (bluetoothOn) IosSystemBlue else Color.White.copy(alpha = 0.22f),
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
                                        dispatchMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous Track",
                                        tint = FrostWhite,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        dispatchMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                        isPlayingMedia = !isPlayingMedia
                                    },
                                    modifier = Modifier.size(40.dp)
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
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next Track",
                                        tint = FrostWhite,
                                        modifier = Modifier.size(24.dp)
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
                            extraTint = if (dndActive) IosSystemIndigo.copy(alpha = 0.42f) else null,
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
                                        .background(
                                            if (dndActive) IosSystemIndigo else IosSystemIndigo.copy(alpha = 0.28f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = "Focus",
                                        tint = if (dndActive) FrostWhite else IosSystemIndigo,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = if (dndActive) "DND On" else "Focus",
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
                                applyWindowBrightnessSafely(activity, value)
                                if (canWriteSystemSettings) {
                                    val sysVal = (value * 255).toInt().coerceIn(10, 255)
                                    if (kotlin.math.abs(sysVal - lastAppliedSysBrightness) >= 4 || sysVal == 10 || sysVal == 255) {
                                        lastAppliedSysBrightness = sysVal
                                        applySystemBrightnessSafely(context, sysVal)
                                    }
                                }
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
                                val target = (value * maxVolume).toInt().coerceIn(0, maxVolume)
                                if (target != lastAppliedVolumeStep) {
                                    lastAppliedVolumeStep = target
                                    CrashGuard.safeCall("set_volume", Unit) {
                                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Row 3: Flashlight, Rotation Lock, Silent/Vibrate, System Settings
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
                    val rotationLocked = !autoRotateEnabled
                    IosSquareTile(
                        icon = if (rotationLocked) Icons.Rounded.ScreenLockRotation else Icons.Rounded.ScreenRotation,
                        contentDescription = "Rotation Lock",
                        tint = if (rotationLocked) IosSystemOrange else FrostWhite,
                        active = rotationLocked,
                        glassConfig = glassConfig,
                        modifier = Modifier
                            .weight(1f)
                            .height(71.dp),
                        onClick = {
                            if (canWriteSystemSettings) {
                                val nextAuto = !autoRotateEnabled
                                val saved = CrashGuard.safeCall("toggle_rotation", false) {
                                    Settings.System.putInt(
                                        context.contentResolver,
                                        Settings.System.ACCELEROMETER_ROTATION,
                                        if (nextAuto) 1 else 0
                                    )
                                }
                                if (saved) {
                                    autoRotateEnabled = nextAuto
                                    onShowMessage(if (nextAuto) "Auto-rotate on" else "Orientation locked")
                                }
                            } else {
                                launchSettingsIntentSafely(
                                    context,
                                    Intent(Settings.ACTION_DISPLAY_SETTINGS),
                                    "Display Settings",
                                    onShowMessage
                                )
                            }
                        }
                    )
                    val isSilentOrVibrate = ringerMode != AudioManager.RINGER_MODE_NORMAL
                    IosSquareTile(
                        icon = if (isSilentOrVibrate) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
                        contentDescription = "Ringer Mode",
                        tint = if (isSilentOrVibrate) IosSystemOrange else FrostWhite,
                        active = isSilentOrVibrate,
                        glassConfig = glassConfig,
                        modifier = Modifier
                            .weight(1f)
                            .height(71.dp),
                        onClick = {
                            val nextMode = if (ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                                AudioManager.RINGER_MODE_VIBRATE
                            } else {
                                AudioManager.RINGER_MODE_NORMAL
                            }
                            val updated = CrashGuard.safeCall("toggle_ringer", false) {
                                audioManager?.ringerMode = nextMode
                                true
                            }
                            if (updated) {
                                ringerMode = audioManager?.ringerMode ?: nextMode
                                onShowMessage(if (ringerMode == AudioManager.RINGER_MODE_NORMAL) "Sound mode" else "Vibrate mode")
                            } else {
                                launchSettingsIntentSafely(
                                    context,
                                    Intent(Settings.ACTION_SOUND_SETTINGS),
                                    "Sound Settings",
                                    onShowMessage
                                )
                            }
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
                }

                // Row 4: Quick App Utilities (Camera, Clock/Timer, Calculator, Battery Saver)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    IosSquareTile(
                        icon = Icons.Rounded.CameraAlt,
                        contentDescription = "Camera",
                        tint = FrostWhite,
                        glassConfig = glassConfig,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        onClick = {
                            onDismiss()
                            launchSettingsIntentSafely(
                                context,
                                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                                "Camera",
                                onShowMessage
                            )
                        }
                    )
                    IosSquareTile(
                        icon = Icons.Rounded.Timer,
                        contentDescription = "Alarms & Timer",
                        tint = FrostWhite,
                        glassConfig = glassConfig,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        onClick = {
                            onDismiss()
                            launchSettingsIntentSafely(
                                context,
                                Intent(AlarmClock.ACTION_SHOW_ALARMS),
                                "Clock",
                                onShowMessage
                            )
                        }
                    )
                    IosSquareTile(
                        icon = Icons.Rounded.Calculate,
                        contentDescription = "Calculator",
                        tint = FrostWhite,
                        glassConfig = glassConfig,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        onClick = {
                            onDismiss()
                            val calcIntent = Intent.makeMainSelectorActivity(
                                Intent.ACTION_MAIN,
                                Intent.CATEGORY_APP_CALCULATOR
                            )
                            launchSettingsIntentSafely(context, calcIntent, "Calculator", onShowMessage)
                        }
                    )
                    IosSquareTile(
                        icon = Icons.Rounded.BatterySaver,
                        contentDescription = "Battery",
                        tint = IosSystemGreen,
                        glassConfig = glassConfig,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        onClick = {
                            launchSettingsIntentSafely(
                                context,
                                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                                "Battery Settings",
                                onShowMessage
                            )
                        }
                    )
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
    val currentFraction by rememberUpdatedState(fraction)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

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
                    currentOnValueChange((currentFraction + delta).coerceIn(0.02f, 1f))
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val clamped = fraction.coerceIn(0.04f, 1f)
                    val barHeight = size.height * clamped
                    drawRect(
                        color = Color.White.copy(alpha = 0.88f),
                        topLeft = Offset(0f, size.height - barHeight),
                        size = Size(size.width, barHeight)
                    )
                }
        ) {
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

private fun applyWindowBrightnessSafely(
    activity: Activity?,
    fraction: Float
) {
    CrashGuard.safeCall("apply_window_brightness", Unit) {
        activity?.window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = fraction.coerceIn(0.05f, 1f)
            win.attributes = lp
        }
    }
}

private fun applySystemBrightnessSafely(
    context: Context,
    sysVal: Int
) {
    CrashGuard.safeCall("apply_system_brightness", Unit) {
        Settings.System.putInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            sysVal
        )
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
