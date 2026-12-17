package com.example.ui.glass

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.safety.CrashGuard

fun supportsRenderEffectBlur(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

fun applyWindowBackgroundBlurSafely(
    activity: Activity?,
    blurRadiusDp: Float,
    overlayActive: Boolean
) {
    if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    CrashGuard.safeCall("window_blur", Unit) {
        val density = activity.resources.displayMetrics.density
        val targetDp = if (overlayActive) (blurRadiusDp * 1.1f).coerceIn(0f, 32f) else 0f
        val px = (targetDp * density).toInt()
        activity.window?.setBackgroundBlurRadius(px)
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    config: GlassConfig = LocalGlassConfig.current,
    shape: Shape = RoundedCornerShape(config.cornerRadiusDp.dp),
    blurMultiplier: Float = 1f,
    extraTint: Color? = null,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val effectiveAlpha = (config.translucencyAlpha + if (elevated) 0.08f else 0f).coerceIn(0.08f, 0.78f)
    val effectiveTint = extraTint ?: config.tintColor
    val effectiveSpecular = config.specularHighlightAlpha.coerceIn(0.1f, 1f)
    val effectiveRefraction = config.refractionIntensity.coerceIn(0f, 1f)
    val blurFactor = ((config.blurRadiusDp * blurMultiplier) / 22f).coerceIn(0.15f, 1.35f)

    val borderBrush = remember(effectiveSpecular, effectiveTint) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.78f * effectiveSpecular).coerceIn(0.15f, 0.92f)),
                effectiveTint.copy(alpha = (0.35f * effectiveSpecular).coerceIn(0.08f, 0.50f)),
                Color.White.copy(alpha = (0.14f * effectiveSpecular).coerceIn(0.04f, 0.25f)),
                Color.White.copy(alpha = (0.42f * effectiveSpecular).coerceIn(0.10f, 0.55f))
            ),
            start = Offset(0f, 0f),
            end = Offset(600f, 600f)
        )
    }

    val topSheenBrush = remember(effectiveSpecular) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = (0.20f * effectiveSpecular).coerceIn(0.02f, 0.28f)),
            0.28f to Color.White.copy(alpha = (0.05f * effectiveSpecular).coerceIn(0.01f, 0.08f)),
            0.75f to Color.Transparent,
            1.0f to Color.White.copy(alpha = (0.06f * effectiveSpecular).coerceIn(0.01f, 0.10f))
        )
    }

    val frostScale = (0.68f + 0.34f * blurFactor).coerceIn(0.55f, 1.18f)
    val baseFrostColor = Color(0xFF0A1326).copy(
        alpha = (effectiveAlpha * 0.72f * frostScale).coerceIn(0.10f, 0.72f)
    )
    val tintFillColor = effectiveTint.copy(
        alpha = (effectiveAlpha * 0.58f * frostScale).coerceIn(0.06f, 0.58f)
    )

    Box(
        modifier = modifier
            .clip(shape)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val hasRefraction = effectiveRefraction > 0.02f
                    val primaryCenter = Offset(size.width * 0.18f, size.height * 0.14f)
                    val primaryRadius = (size.maxDimension * 0.78f).coerceAtLeast(1f)
                    val primaryBrush = if (hasRefraction) {
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f * effectiveRefraction),
                                effectiveTint.copy(alpha = 0.14f * effectiveRefraction),
                                Color.Transparent
                            ),
                            center = primaryCenter,
                            radius = primaryRadius
                        )
                    } else null

                    val secondaryCenter = Offset(size.width * 0.86f, size.height * 0.88f)
                    val secondaryRadius = (size.maxDimension * 0.62f).coerceAtLeast(1f)
                    val secondaryBrush = if (hasRefraction) {
                        Brush.radialGradient(
                            colors = listOf(
                                effectiveTint.copy(alpha = 0.18f * effectiveRefraction),
                                Color.Transparent
                            ),
                            center = secondaryCenter,
                            radius = secondaryRadius
                        )
                    } else null

                    onDrawBehind {
                        drawRect(color = baseFrostColor)
                        drawRect(color = tintFillColor)
                        if (primaryBrush != null) {
                            drawCircle(brush = primaryBrush, center = primaryCenter, radius = primaryRadius)
                        }
                        if (secondaryBrush != null) {
                            drawCircle(brush = secondaryBrush, center = secondaryCenter, radius = secondaryRadius)
                        }
                        drawRect(brush = topSheenBrush)
                    }
                }
        )

        // Foreground crisp content
        content()
    }
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    config: GlassConfig = LocalGlassConfig.current,
    extraTint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassSurface(
        modifier = modifier,
        config = config,
        shape = CircleShape,
        extraTint = extraTint,
        blurMultiplier = 0.9f,
        content = content
    )
}

@Composable
fun LiquidGlassDivider(
    modifier: Modifier = Modifier,
    alpha: Float = 0.18f
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = alpha),
                        Color.Transparent
                    )
                )
            )
    )
}

@Composable
fun DemoAuroraBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF040916),
                        Color(0xFF0A1736),
                        Color(0xFF0D2347),
                        Color(0xFF071022)
                    )
                )
                val c1 = Offset(size.width * 0.22f, size.height * 0.20f)
                val r1 = (size.maxDimension * 0.55f).coerceAtLeast(1f)
                val b1 = Brush.radialGradient(
                    colors = listOf(Color(0xAA29B6F6), Color(0x441A66CC), Color.Transparent),
                    center = c1,
                    radius = r1
                )
                val c2 = Offset(size.width * 0.85f, size.height * 0.45f)
                val r2 = (size.maxDimension * 0.50f).coerceAtLeast(1f)
                val b2 = Brush.radialGradient(
                    colors = listOf(Color(0x993FE0C5), Color(0x331687A7), Color.Transparent),
                    center = c2,
                    radius = r2
                )
                val c3 = Offset(size.width * 0.35f, size.height * 0.82f)
                val r3 = (size.maxDimension * 0.52f).coerceAtLeast(1f)
                val b3 = Brush.radialGradient(
                    colors = listOf(Color(0x886E6BF7), Color(0x223E309E), Color.Transparent),
                    center = c3,
                    radius = r3
                )
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawCircle(brush = b1, center = c1, radius = r1)
                    drawCircle(brush = b2, center = c2, radius = r2)
                    drawCircle(brush = b3, center = c3, radius = r3)
                }
            }
    )
}
