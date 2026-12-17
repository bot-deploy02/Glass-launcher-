package com.example.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

enum class GlassPreset(
    val displayName: String,
    val subtitle: String,
    val blurRadiusDp: Float,
    val translucencyAlpha: Float,
    val tintColorArgb: Long,
    val refractionIntensity: Float,
    val specularHighlightAlpha: Float,
    val cornerRadiusDp: Float
) {
    LIQUID_FROSTED(
        displayName = "Liquid Frosted",
        subtitle = "Balanced iOS refraction & sheen",
        blurRadiusDp = 18f,
        translucencyAlpha = 0.24f,
        tintColorArgb = 0xFF8EC5FF,
        refractionIntensity = 0.65f,
        specularHighlightAlpha = 0.72f,
        cornerRadiusDp = 26f
    ),
    CLEAR_MIST(
        displayName = "Clear Mist",
        subtitle = "Ultra-sheer over live wallpaper",
        blurRadiusDp = 10f,
        translucencyAlpha = 0.14f,
        tintColorArgb = 0xFFEAF4FF,
        refractionIntensity = 0.45f,
        specularHighlightAlpha = 0.85f,
        cornerRadiusDp = 26f
    ),
    DEEP_OBSIDIAN(
        displayName = "Deep Obsidian",
        subtitle = "High-contrast smoked glass",
        blurRadiusDp = 24f,
        translucencyAlpha = 0.46f,
        tintColorArgb = 0xFF101C36,
        refractionIntensity = 0.50f,
        specularHighlightAlpha = 0.52f,
        cornerRadiusDp = 24f
    ),
    AURORA_TINT(
        displayName = "Aurora Mint",
        subtitle = "Cool cyan-emerald prism tint",
        blurRadiusDp = 22f,
        translucencyAlpha = 0.26f,
        tintColorArgb = 0xFF5CF2D6,
        refractionIntensity = 0.82f,
        specularHighlightAlpha = 0.76f,
        cornerRadiusDp = 28f
    ),
    CRYSTAL_LIGHT(
        displayName = "Crystal Ice",
        subtitle = "Bright frosted specular edges",
        blurRadiusDp = 16f,
        translucencyAlpha = 0.32f,
        tintColorArgb = 0xFFF5FAFF,
        refractionIntensity = 0.72f,
        specularHighlightAlpha = 0.92f,
        cornerRadiusDp = 28f
    ),
    SOLAR_AMBER(
        displayName = "Solar Amber",
        subtitle = "Warm sunset gold liquid glow",
        blurRadiusDp = 20f,
        translucencyAlpha = 0.28f,
        tintColorArgb = 0xFFFFB74D,
        refractionIntensity = 0.78f,
        specularHighlightAlpha = 0.80f,
        cornerRadiusDp = 26f
    ),
    ROSE_QUARTZ(
        displayName = "Rose Quartz",
        subtitle = "Soft iridescent coral-rose glass",
        blurRadiusDp = 20f,
        translucencyAlpha = 0.26f,
        tintColorArgb = 0xFFFF80AB,
        refractionIntensity = 0.76f,
        specularHighlightAlpha = 0.82f,
        cornerRadiusDp = 28f
    )
}

enum class GlassTintOption(val displayName: String, val argb: Long) {
    ICE_BLUE("Ice Blue", 0xFF8EC5FF),
    PURE_FROST("Pure Frost", 0xFFF5FAFF),
    DEEP_NAVY("Obsidian", 0xFF101C36),
    AURORA_MINT("Aurora", 0xFF5CF2D6),
    VIOLET_PRISM("Prism Violet", 0xFFB89CFF),
    AMBER_GOLD("Solar Amber", 0xFFFFB74D),
    ROSE_QUARTZ("Rose Quartz", 0xFFFF80AB)
}

enum class BackdropMode(val displayName: String) {
    LIVE_WALLPAPER("System Live Wallpaper"),
    CUSTOM_VIDEO("Video Wallpaper"),
    DEMO_AURORA("Built-in Aurora Preview")
}

@Immutable
data class GlassConfig(
    val blurRadiusDp: Float = GlassPreset.LIQUID_FROSTED.blurRadiusDp,
    val translucencyAlpha: Float = GlassPreset.LIQUID_FROSTED.translucencyAlpha,
    val tintColorArgb: Long = GlassPreset.LIQUID_FROSTED.tintColorArgb,
    val refractionIntensity: Float = GlassPreset.LIQUID_FROSTED.refractionIntensity,
    val specularHighlightAlpha: Float = GlassPreset.LIQUID_FROSTED.specularHighlightAlpha,
    val cornerRadiusDp: Float = GlassPreset.LIQUID_FROSTED.cornerRadiusDp,
    val backdropMode: BackdropMode = BackdropMode.LIVE_WALLPAPER,
    val activePresetName: String = GlassPreset.LIQUID_FROSTED.displayName
) {
    val tintColor: Color
        get() = Color(tintColorArgb)

    fun withPreset(preset: GlassPreset): GlassConfig = copy(
        blurRadiusDp = preset.blurRadiusDp,
        translucencyAlpha = preset.translucencyAlpha,
        tintColorArgb = preset.tintColorArgb,
        refractionIntensity = preset.refractionIntensity,
        specularHighlightAlpha = preset.specularHighlightAlpha,
        cornerRadiusDp = preset.cornerRadiusDp,
        activePresetName = preset.displayName
    )

    companion object {
        fun safeFallback(): GlassConfig = GlassConfig(
            blurRadiusDp = 0f,
            translucencyAlpha = 0.42f,
            tintColorArgb = 0xFF101C36,
            refractionIntensity = 0.25f,
            specularHighlightAlpha = 0.45f,
            cornerRadiusDp = 24f,
            backdropMode = BackdropMode.LIVE_WALLPAPER,
            activePresetName = "Safe Fallback"
        )
    }
}

val LocalGlassConfig = compositionLocalOf { GlassConfig() }
