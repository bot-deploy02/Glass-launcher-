package com.example.ui.glass

import android.app.Activity
import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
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
        val targetDp = if (overlayActive) (blurRadiusDp * 1.15f).coerceIn(0f, 36f) else (blurRadiusDp * 0.35f).coerceIn(0f, 18f)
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
    val density = LocalDensity.current

    val animatedAlpha by animateFloatAsState(
        targetValue = (config.translucencyAlpha + if (elevated) 0.08f else 0f).coerceIn(0.08f, 0.78f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassAlpha"
    )
    val animatedTint by animateColorAsState(
        targetValue = extraTint ?: config.tintColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassTint"
    )
    val animatedSpecular by animateFloatAsState(
        targetValue = config.specularHighlightAlpha.coerceIn(0.1f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassSpecular"
    )
    val animatedRefraction by animateFloatAsState(
        targetValue = config.refractionIntensity.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassRefraction"
    )
    val animatedBlurDp by animateDpAsState(
        targetValue = (config.blurRadiusDp * blurMultiplier).coerceIn(0f, 40f).dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassBlurDp"
    )

    val blurPx = with(density) { animatedBlurDp.toPx() }

    val glassRenderEffect = remember(blurPx) {
        if (supportsRenderEffectBlur() && blurPx > 0.75f) {
            CrashGuard.safeCall("render_effect_blur", null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PlatformRenderEffect
                        .createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                        .asComposeRenderEffect()
                } else {
                    null
                }
            }
        } else {
            null
        }
    }

    val borderBrush = remember(animatedSpecular, animatedTint) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.78f * animatedSpecular).coerceIn(0.15f, 0.92f)),
                animatedTint.copy(alpha = (0.35f * animatedSpecular).coerceIn(0.08f, 0.50f)),
                Color.White.copy(alpha = (0.14f * animatedSpecular).coerceIn(0.04f, 0.25f)),
                Color.White.copy(alpha = (0.42f * animatedSpecular).coerceIn(0.10f, 0.55f))
            ),
            start = Offset(0f, 0f),
            end = Offset(600f, 600f)
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
    ) {
        // Under-layer: Hardware-accelerated RenderEffect blur (API 31+) or smooth frosted diffusion fallback
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    if (glassRenderEffect != null) {
                        renderEffect = glassRenderEffect
                    }
                }
                .drawBehind {
                    // Base atmospheric frost so legibility holds over bright or dark live wallpapers
                    drawRect(
                        color = Color(0xFF0A1326).copy(
                            alpha = (animatedAlpha * 0.72f).coerceIn(0.10f, 0.65f)
                        )
                    )
                    // Synchronized liquid tinting
                    drawRect(
                        color = animatedTint.copy(
                            alpha = (animatedAlpha * 0.58f).coerceIn(0.06f, 0.52f)
                        )
                    )
                    // Liquid refraction caustic blooms
                    if (animatedRefraction > 0.02f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.24f * animatedRefraction),
                                    animatedTint.copy(alpha = 0.14f * animatedRefraction),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.18f, size.height * 0.14f),
                                radius = (size.maxDimension * 0.75f).coerceAtLeast(1f)
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.14f),
                            radius = (size.maxDimension * 0.75f).coerceAtLeast(1f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    animatedTint.copy(alpha = 0.18f * animatedRefraction),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.86f, size.height * 0.88f),
                                radius = (size.maxDimension * 0.6f).coerceAtLeast(1f)
                            ),
                            center = Offset(size.width * 0.86f, size.height * 0.88f),
                            radius = (size.maxDimension * 0.6f).coerceAtLeast(1f)
                        )
                    }
                }
        )

        // Crisp specular top sheen (stays sharp, unblurred)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = (0.20f * animatedSpecular).coerceIn(0.02f, 0.28f)),
                        0.28f to Color.White.copy(alpha = (0.05f * animatedSpecular).coerceIn(0.01f, 0.08f)),
                        0.75f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = (0.06f * animatedSpecular).coerceIn(0.01f, 0.10f))
                    )
                )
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
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF040916),
                    Color(0xFF0A1736),
                    Color(0xFF0D2347),
                    Color(0xFF071022)
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xAA29B6F6),
                    Color(0x441A66CC),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.22f, size.height * 0.20f),
                radius = size.maxDimension * 0.55f
            ),
            center = Offset(size.width * 0.22f, size.height * 0.20f),
            radius = size.maxDimension * 0.55f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x993FE0C5),
                    Color(0x331687A7),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.85f, size.height * 0.45f),
                radius = size.maxDimension * 0.50f
            ),
            center = Offset(size.width * 0.85f, size.height * 0.45f),
            radius = size.maxDimension * 0.50f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x886E6BF7),
                    Color(0x223E309E),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.35f, size.height * 0.82f),
                radius = size.maxDimension * 0.52f
            ),
            center = Offset(size.width * 0.35f, size.height * 0.82f),
            radius = size.maxDimension * 0.52f
        )
    }
}
