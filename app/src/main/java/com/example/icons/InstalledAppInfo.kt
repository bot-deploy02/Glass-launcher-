package com.example.icons

import androidx.compose.runtime.Immutable

const val GLASSOS_SETTINGS_COMPONENT = "com.example.glassos/SettingsPage"
const val LOCAL_PACK_PREFIX = "local:"
const val FILE_ICON_PREFIX = "file:"

enum class IosAppCategory(val title: String) {
    SUGGESTIONS("Suggestions"),
    PRODUCTIVITY("Productivity & Finance"),
    SOCIAL("Social & Messages"),
    CREATIVITY("Photos & Media"),
    UTILITIES("Utilities & System")
}

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val activityName: String,
    val componentName: String,
    val label: String,
    val isSystemApp: Boolean = false,
    val isBuiltInSettings: Boolean = false
) {
    val category: IosAppCategory = computeCategory(packageName, label, isBuiltInSettings)

    private fun computeCategory(
        pkg: String,
        appLabel: String,
        builtInSettings: Boolean
    ): IosAppCategory {
        if (builtInSettings) return IosAppCategory.UTILITIES
        val hay = "${pkg.lowercase()} ${appLabel.lowercase()}"
        return when {
            hay.contains("msg") || hay.contains("dialer") || hay.contains("phone") ||
                hay.contains("chat") || hay.contains("mail") || hay.contains("contact") ||
                hay.contains("whats") || hay.contains("tele") || hay.contains("discord") ||
                hay.contains("insta") || hay.contains("social") -> IosAppCategory.SOCIAL
            hay.contains("cam") || hay.contains("photo") || hay.contains("gallery") ||
                hay.contains("music") || hay.contains("video") || hay.contains("media") ||
                hay.contains("youtube") || hay.contains("spotify") || hay.contains("play") -> IosAppCategory.CREATIVITY
            hay.contains("cal") || hay.contains("note") || hay.contains("doc") ||
                hay.contains("drive") || hay.contains("chrome") || hay.contains("browser") ||
                hay.contains("clock") || hay.contains("office") || hay.contains("work") -> IosAppCategory.PRODUCTIVITY
            else -> IosAppCategory.UTILITIES
        }
    }
}

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String,
    val mappedCount: Int = 0,
    val isImportedArchive: Boolean = false
)

data class AppFilterMapping(
    val componentToDrawable: Map<String, String> = emptyMap(),
    val iconBacks: List<String> = emptyList(),
    val iconMask: String? = null,
    val iconUpon: String? = null,
    val scaleFactor: Float = 0.86f,
    val extraDrawables: List<String> = emptyList()
) {
    val distinctDrawables: List<String> by lazy {
        (componentToDrawable.values + extraDrawables).distinct().sorted()
    }
}
