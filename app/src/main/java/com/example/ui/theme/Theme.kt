package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val GlassDarkColorScheme = darkColorScheme(
    primary = IceCyan,
    onPrimary = DeepObsidian,
    primaryContainer = Color(0xFF143154),
    onPrimaryContainer = FrostWhite,
    secondary = AuroraMint,
    onSecondary = DeepObsidian,
    secondaryContainer = Color(0xFF133840),
    onSecondaryContainer = FrostWhite,
    tertiary = LiquidSapphire,
    onTertiary = FrostWhite,
    background = Color.Transparent,
    onBackground = FrostWhite,
    surface = MidnightNavy,
    onSurface = FrostWhite,
    surfaceVariant = Color(0xFF192642),
    onSurfaceVariant = MistSlate,
    outline = Color(0x55FFFFFF),
    error = DangerCoral,
    onError = DeepObsidian
)

private val GlassLightColorScheme = lightColorScheme(
    primary = LiquidSapphire,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E9FF),
    onPrimaryContainer = DeepObsidian,
    secondary = Color(0xFF0B8A77),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFF7EE),
    onSecondaryContainer = DeepObsidian,
    tertiary = IceCyan,
    onTertiary = DeepObsidian,
    background = Color.Transparent,
    onBackground = FrostWhite,
    surface = Color(0xFFF3F7FF),
    onSurface = DeepObsidian,
    surfaceVariant = Color(0xFFE1EAF8),
    onSurfaceVariant = Color(0xFF394A68),
    outline = Color(0x44FFFFFF),
    error = DangerCoral,
    onError = Color.White
)

@Composable
fun GlassOSLauncherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            dynamic.copy(background = Color.Transparent)
        }
        darkTheme -> GlassDarkColorScheme
        else -> GlassLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GlassTypography,
        content = content
    )
}
