package com.example

import com.example.safety.GlassWidgetType
import com.example.safety.LauncherPrefsState
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.GlassPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun glass_presets_update_blur_and_tint() {
        val initial = GlassConfig()
        val obsidian = initial.withPreset(GlassPreset.DEEP_OBSIDIAN)
        assertEquals(GlassPreset.DEEP_OBSIDIAN.blurRadiusDp, obsidian.blurRadiusDp)
        assertEquals(GlassPreset.DEEP_OBSIDIAN.tintColorArgb, obsidian.tintColorArgb)

        val amber = initial.withPreset(GlassPreset.SOLAR_AMBER)
        assertEquals("Solar Amber", amber.activePresetName)
        assertEquals(GlassPreset.SOLAR_AMBER.tintColorArgb, amber.tintColorArgb)
    }

    @Test
    fun safe_fallback_disables_heavy_blur() {
        val fallback = GlassConfig.safeFallback()
        assertEquals(0f, fallback.blurRadiusDp)
        assertTrue(fallback.translucencyAlpha > 0.3f)
    }

    @Test
    fun launcher_prefs_and_widgets_have_expected_defaults() {
        val prefs = LauncherPrefsState()
        assertEquals(60, prefs.iconSizeDp)
        assertTrue(prefs.showAppLabels)
        assertTrue(GlassWidgetType.entries.contains(GlassWidgetType.MEDIA_PLAYER))
        assertTrue(GlassWidgetType.entries.contains(GlassWidgetType.HABIT_COUNTER))
    }
}
