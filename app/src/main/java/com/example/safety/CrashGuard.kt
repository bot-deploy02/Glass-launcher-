package com.example.safety

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import java.util.concurrent.CopyOnWriteArrayList

@Immutable
data class SafetyStatus(
    val safeModeActive: Boolean = false,
    val recoveryReason: String? = null,
    val consecutiveFailures: Int = 0,
    val recentWarnings: List<String> = emptyList()
)

object CrashGuard {
    private const val TAG = "GlassOSCrashGuard"
    private const val PREFS_NAME = "glassos_crash_guard_prefs"
    private const val KEY_PENDING_BOOTS = "pending_boots"
    private const val KEY_LAST_BOOT_MS = "last_boot_ms"
    private const val KEY_UNCAUGHT_CRASH = "uncaught_crash"
    private const val KEY_SAFE_MODE_ACTIVE = "safe_mode_active"
    private const val KEY_SAFE_MODE_REASON = "safe_mode_reason"
    private const val RAPID_BOOT_WINDOW_MS = 25_000L

    private val warnings = CopyOnWriteArrayList<String>()
    private var defaultHandlerInstalled = false

    fun onStartupAttempt(context: Context): SafetyStatus {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastBootMs = prefs.getLong(KEY_LAST_BOOT_MS, 0L)
        val prevPending = prefs.getInt(KEY_PENDING_BOOTS, 0)
        val prevUncaught = prefs.getString(KEY_UNCAUGHT_CRASH, null)

        val rapidRestart = (now - lastBootMs) in 1L..RAPID_BOOT_WINDOW_MS
        val newPending = if (rapidRestart) prevPending + 1 else 1
        val crashLoopDetected = (newPending >= 2 && rapidRestart) || prevUncaught != null
        val alreadySafeMode = prefs.getBoolean(KEY_SAFE_MODE_ACTIVE, false)

        val reason = when {
            prevUncaught != null -> "Recovered from startup exception: $prevUncaught"
            crashLoopDetected -> "Detected $newPending rapid restarts; safe fallback defaults applied."
            alreadySafeMode -> prefs.getString(KEY_SAFE_MODE_REASON, "Safe recovery mode active.")
            else -> null
        }

        prefs.edit()
            .putInt(KEY_PENDING_BOOTS, newPending)
            .putLong(KEY_LAST_BOOT_MS, now)
            .putBoolean(KEY_SAFE_MODE_ACTIVE, crashLoopDetected || alreadySafeMode)
            .putString(KEY_SAFE_MODE_REASON, reason)
            .remove(KEY_UNCAUGHT_CRASH)
            .commit()

        installUncaughtGuard(context.applicationContext)

        return SafetyStatus(
            safeModeActive = crashLoopDetected || alreadySafeMode,
            recoveryReason = reason,
            consecutiveFailures = newPending,
            recentWarnings = warnings.toList()
        )
    }

    fun markStartupStable(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_PENDING_BOOTS, 0)
            .apply()
    }

    fun clearSafeModeBanner(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SAFE_MODE_ACTIVE, false)
            .remove(KEY_SAFE_MODE_REASON)
            .putInt(KEY_PENDING_BOOTS, 0)
            .apply()
    }

    private fun installUncaughtGuard(appContext: Context) {
        if (defaultHandlerInstalled) return
        defaultHandlerInstalled = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs.edit()
                    .putString(
                        KEY_UNCAUGHT_CRASH,
                        "${throwable.javaClass.simpleName}: ${throwable.message ?: "unknown"}"
                    )
                    .commit()
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun recordWarning(area: String, throwable: Throwable) {
        val msg = "[$area] ${throwable.javaClass.simpleName}: ${throwable.message ?: "recoverable error"}"
        Log.w(TAG, msg, throwable)
        if (warnings.size >= 8) {
            warnings.removeAt(0)
        }
        warnings.add(msg)
    }

    fun recentWarnings(): List<String> = warnings.toList()

    inline fun <T> safeCall(area: String, fallback: T, block: () -> T): T {
        return try {
            block()
        } catch (t: Throwable) {
            recordWarning(area, t)
            fallback
        }
    }
}
