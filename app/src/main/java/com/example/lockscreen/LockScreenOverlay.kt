package com.example.lockscreen

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.safety.CrashGuard
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.LiquidGlassPill
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IosSystemGreen
import com.example.weather.WeatherLoadState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LockScreenOverlay(
    visible: Boolean,
    glassConfig: GlassConfig,
    weatherState: WeatherLoadState = WeatherLoadState.Loading,
    onUnlock: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = 420f)),
        exit = fadeOut(spring(stiffness = 440f))
    ) {
        BackHandler { onUnlock() }

        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val offsetY = remember { Animatable(0f) }

        var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
        var batteryPct by remember { mutableIntStateOf(readBatteryPct(context)) }
        var torchOn by remember { mutableStateOf(false) }

        LaunchedEffect(visible) {
            offsetY.snapTo(0f)
            while (visible) {
                nowMs = System.currentTimeMillis()
                batteryPct = readBatteryPct(context)
                delay(10_000L)
            }
        }

        val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
        val dateFormatter = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()) }
        val timeText = remember(nowMs) { timeFormatter.format(Date(nowMs)) }
        val dateText = remember(nowMs) { dateFormatter.format(Date(nowMs)) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .graphicsLayer {
                    val dragFactor = (1f + offsetY.value / 700f).coerceIn(0.30f, 1f)
                    alpha = dragFactor
                    val s = 0.96f + 0.04f * dragFactor
                    scaleX = s
                    scaleY = s
                }
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = 0.12f),
                            Color.Black.copy(alpha = 0.34f)
                        )
                    )
                )
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetY.value + dragAmount).coerceAtMost(0f)
                                offsetY.snapTo(next)
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (offsetY.value < -180f) {
                                    onUnlock()
                                } else {
                                    offsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.80f,
                                            stiffness = 440f
                                        )
                                    )
                                }
                            }
                        }
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 14.dp)
                .testTag("lock_screen_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(10.dp))
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = FrostWhite.copy(alpha = 0.92f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = FrostWhite.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 90.sp,
                        lineHeight = 94.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = FrostWhite.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Compact iOS Lock Screen inline widget strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassSurface(
                        config = glassConfig,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryStd,
                                contentDescription = "Battery",
                                tint = IosSystemGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$batteryPct%",
                                style = MaterialTheme.typography.titleSmall,
                                color = FrostWhite
                            )
                        }
                    }
                    if (weatherState is WeatherLoadState.Ready) {
                        LiquidGlassSurface(
                            config = glassConfig,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = "${weatherState.data.cityName} • ${weatherState.data.currentTempC}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostWhite.copy(alpha = 0.92f),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    } else {
                        LiquidGlassSurface(
                            config = glassConfig,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = "GlassOS Lock",
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostWhite.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Authentic iOS Bottom Flashlight & Camera corner circles + Home Indicator bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        config = glassConfig,
                        extraTint = if (torchOn) Color.White.copy(alpha = 0.85f) else null,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .clickable {
                                val next = !torchOn
                                val ok = CrashGuard.safeCall("lock_torch", false) {
                                    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
                                        false
                                    } else {
                                        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                                        val id = cm?.cameraIdList?.firstOrNull()
                                        if (cm != null && id != null) {
                                            cm.setTorchMode(id, next)
                                            true
                                        } else false
                                    }
                                }
                                if (ok) torchOn = next else onShowMessage("Flashlight unavailable")
                            }
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                contentDescription = "Flashlight",
                                tint = if (torchOn) Color.Black else FrostWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    LiquidGlassPill(
                        config = glassConfig,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .clickable {
                                val ok = CrashGuard.safeCall("lock_camera", false) {
                                    val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                    true
                                }
                                if (!ok) onShowMessage("Camera unavailable")
                            }
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Camera",
                                tint = FrostWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onUnlock)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("lock_screen_unlock_pill")
                ) {
                    Text(
                        text = "Swipe up to unlock",
                        style = MaterialTheme.typography.labelSmall,
                        color = FrostWhite.copy(alpha = 0.72f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(136.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(FrostWhite.copy(alpha = 0.90f))
                    )
                }
            }
        }
    }
}

private fun readBatteryPct(context: Context): Int {
    return try {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
    } catch (_: Throwable) {
        100
    }
}
