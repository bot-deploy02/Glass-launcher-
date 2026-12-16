package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.icons.IconPackRepository
import com.example.safety.CrashGuard
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.GlassPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches GlassOS Launcher`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("GlassOS Launcher", appName)
    }

    @Test
    fun `glass presets update config blur and tint`() {
        val initial = GlassConfig()
        val obsidian = initial.withPreset(GlassPreset.DEEP_OBSIDIAN)
        assertEquals(GlassPreset.DEEP_OBSIDIAN.blurRadiusDp, obsidian.blurRadiusDp)
        assertEquals(GlassPreset.DEEP_OBSIDIAN.tintColorArgb, obsidian.tintColorArgb)
    }

    @Test
    fun `appfilter component normalization strips ComponentInfo wrapper`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = IconPackRepository(context)
        val normalized = repo.normalizeComponentInfo("ComponentInfo{com.Foo.Bar/com.Foo.Bar.MainActivity}")
        assertEquals("com.foo.bar/com.foo.bar.mainactivity", normalized)
    }

    @Test
    fun `crash guard detects rapid consecutive startup failures`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        CrashGuard.clearSafeModeBanner(context)
        val first = CrashGuard.onStartupAttempt(context)
        assertFalse(first.safeModeActive)

        val second = CrashGuard.onStartupAttempt(context)
        assertTrue(second.safeModeActive)

        CrashGuard.markStartupStable(context)
        CrashGuard.clearSafeModeBanner(context)
    }
}
