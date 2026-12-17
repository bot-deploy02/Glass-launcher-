package com.example.safety

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.glass.BackdropMode
import com.example.ui.glass.GlassConfig
import com.example.ui.glass.GlassPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "glassos_launcher_prefs"
)

enum class GlassWidgetType(val displayName: String, val description: String, val defaultSpan: Int) {
    WEATHER("Live Weather", "Hourly forecast & temperature card", 4),
    CLOCK("Liquid Clock", "iOS dial clock & city time", 2),
    BATTERY("Battery Ring", "Live battery charge & status", 2),
    SUGGESTIONS_GRID("App Suggestions", "2x4 quick-launch app grid", 4),
    CALENDAR("Calendar", "Today's weekday & date card", 2),
    STORAGE_MEMORY("Device Telemetry", "Available RAM & internal storage", 4),
    GLASS_NOTE("Glass Note", "Editable pinned reminder card", 4),
    PHOTO_FRAME("Glass Photo", "Pin any photo in liquid glass", 2),
    STYLE_SWITCHER("Glass Preset", "Tap on Home to cycle blur styles", 2),
    FOCUS_TIMER("Focus Timer", "Interactive countdown timer (5/15/25m)", 2),
    WORLD_CLOCK("World Clock", "Live London, Tokyo & New York time", 4),
    QUICK_TOOLS("Quick Actions", "Torch, Wi-Fi, Camera & Control Center", 4),
    MEDIA_PLAYER("Now Playing", "Interactive playback & live audio controls", 4),
    HABIT_COUNTER("Daily Counter", "Tap-to-track hydration & daily habit ring", 2)
}

@Immutable
sealed class HomeGridItemSpec {
    abstract val id: String

    @Immutable
    data class AppShortcut(
        override val id: String,
        val componentName: String
    ) : HomeGridItemSpec()

    @Immutable
    data class Folder(
        override val id: String,
        val title: String,
        val appComponents: List<String>
    ) : HomeGridItemSpec()

    @Immutable
    data class Widget(
        override val id: String,
        val widgetType: GlassWidgetType,
        val spanColumns: Int = widgetType.defaultSpan,
        val glassifyEnabled: Boolean = true,
        val customTintArgb: Long? = null,
        val noteText: String = "Tap to edit note",
        val photoFileName: String? = null,
        val counterTitle: String = "Hydration",
        val counterValue: Int = 0,
        val counterGoal: Int = 8
    ) : HomeGridItemSpec()

    @Immutable
    data class EmptySpace(
        override val id: String
    ) : HomeGridItemSpec()
}

@Immutable
data class LauncherPrefsState(
    val glassConfig: GlassConfig = GlassConfig(),
    val selectedIconPackPackage: String? = null,
    val globalGlassifyEnabled: Boolean = true,
    val perAppIconOverrides: Map<String, String> = emptyMap(),
    val perAppGlassifyOverrides: Map<String, Boolean> = emptyMap(),
    val controlCenterEnabled: Boolean = true,
    val replaceSystemControlCenter: Boolean = true,
    val lockScreenEnabled: Boolean = false,
    val homePages: List<List<HomeGridItemSpec>> = emptyList(),
    val todayViewWidgets: List<HomeGridItemSpec.Widget> = defaultTodayViewWidgets(),
    val weatherCity: String = "Colombo",
    val permanentHomePageIndex: Int = 0,
    val dockComponents: List<String> = emptyList(),
    val layoutInitialized: Boolean = false,
    val gridColumns: Int = 4,
    val iconSizeDp: Int = 60,
    val showAppLabels: Boolean = true,
    val testReminderDismissed: Boolean = false
)

fun defaultTodayViewWidgets(): List<HomeGridItemSpec.Widget> = listOf(
    HomeGridItemSpec.Widget(
        id = "today_weather",
        widgetType = GlassWidgetType.WEATHER,
        spanColumns = 4,
        glassifyEnabled = true
    ),
    HomeGridItemSpec.Widget(
        id = "today_battery",
        widgetType = GlassWidgetType.BATTERY,
        spanColumns = 2,
        glassifyEnabled = true
    ),
    HomeGridItemSpec.Widget(
        id = "today_clock",
        widgetType = GlassWidgetType.CLOCK,
        spanColumns = 2,
        glassifyEnabled = true
    ),
    HomeGridItemSpec.Widget(
        id = "today_suggestions",
        widgetType = GlassWidgetType.SUGGESTIONS_GRID,
        spanColumns = 4,
        glassifyEnabled = true
    ),
    HomeGridItemSpec.Widget(
        id = "today_calendar",
        widgetType = GlassWidgetType.CALENDAR,
        spanColumns = 2,
        glassifyEnabled = true
    )
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val BLUR_RADIUS = floatPreferencesKey("blur_radius_dp")
        val TRANSLUCENCY = floatPreferencesKey("translucency_alpha")
        val TINT_ARGB = longPreferencesKey("tint_color_argb")
        val REFRACTION = floatPreferencesKey("refraction_intensity")
        val SPECULAR = floatPreferencesKey("specular_highlight")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")
        val BACKDROP_MODE = stringPreferencesKey("backdrop_mode")
        val PRESET_NAME = stringPreferencesKey("preset_name")

        val ICON_PACK_PKG = stringPreferencesKey("selected_icon_pack_pkg")
        val GLOBAL_GLASSIFY = booleanPreferencesKey("global_glassify_enabled")
        val PER_APP_ICON_OVERRIDES = stringPreferencesKey("per_app_icon_overrides_json")
        val PER_APP_GLASSIFY_OVERRIDES = stringPreferencesKey("per_app_glassify_overrides_json")

        val CONTROL_CENTER_ENABLED = booleanPreferencesKey("control_center_enabled")
        val REPLACE_SYSTEM_CONTROL_CENTER = booleanPreferencesKey("replace_system_control_center")
        val LOCK_SCREEN_ENABLED = booleanPreferencesKey("lock_screen_enabled")

        val HOME_PAGES_JSON = stringPreferencesKey("home_pages_json")
        val TODAY_WIDGETS_JSON = stringPreferencesKey("today_widgets_json")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val PERMANENT_HOME_PAGE_INDEX = intPreferencesKey("permanent_home_page_index")
        val DOCK_JSON = stringPreferencesKey("dock_json")
        val LAYOUT_INITIALIZED = booleanPreferencesKey("layout_initialized")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val TEST_REMINDER_DISMISSED = booleanPreferencesKey("test_reminder_dismissed")
    }

    val prefsFlow: Flow<LauncherPrefsState> = context.launcherDataStore.data
        .catch { e ->
            if (e is IOException) {
                CrashGuard.recordWarning("datastore_read", e)
                emit(emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs ->
            val defaultGlass = GlassConfig()
            val backdrop = CrashGuard.safeCall("backdrop_enum", BackdropMode.LIVE_WALLPAPER) {
                prefs[Keys.BACKDROP_MODE]?.let { BackdropMode.valueOf(it) }
                    ?: BackdropMode.LIVE_WALLPAPER
            }
            val glass = GlassConfig(
                blurRadiusDp = prefs[Keys.BLUR_RADIUS] ?: defaultGlass.blurRadiusDp,
                translucencyAlpha = prefs[Keys.TRANSLUCENCY] ?: defaultGlass.translucencyAlpha,
                tintColorArgb = prefs[Keys.TINT_ARGB] ?: defaultGlass.tintColorArgb,
                refractionIntensity = prefs[Keys.REFRACTION] ?: defaultGlass.refractionIntensity,
                specularHighlightAlpha = prefs[Keys.SPECULAR] ?: defaultGlass.specularHighlightAlpha,
                cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: defaultGlass.cornerRadiusDp,
                backdropMode = backdrop,
                activePresetName = prefs[Keys.PRESET_NAME] ?: defaultGlass.activePresetName
            )
            val parsedPages = parseHomePages(prefs[Keys.HOME_PAGES_JSON])
            val parsedTodayWidgets = parseTodayWidgets(prefs[Keys.TODAY_WIDGETS_JSON])
            val safePermanentIndex = (prefs[Keys.PERMANENT_HOME_PAGE_INDEX] ?: 0)
                .coerceIn(0, (parsedPages.lastIndex).coerceAtLeast(0))
            LauncherPrefsState(
                glassConfig = glass,
                selectedIconPackPackage = prefs[Keys.ICON_PACK_PKG]?.takeIf { it.isNotBlank() },
                globalGlassifyEnabled = prefs[Keys.GLOBAL_GLASSIFY] ?: true,
                perAppIconOverrides = parseStringMap(prefs[Keys.PER_APP_ICON_OVERRIDES]),
                perAppGlassifyOverrides = parseBooleanMap(prefs[Keys.PER_APP_GLASSIFY_OVERRIDES]),
                controlCenterEnabled = prefs[Keys.CONTROL_CENTER_ENABLED] ?: true,
                replaceSystemControlCenter = prefs[Keys.REPLACE_SYSTEM_CONTROL_CENTER] ?: true,
                lockScreenEnabled = prefs[Keys.LOCK_SCREEN_ENABLED] ?: false,
                homePages = parsedPages,
                todayViewWidgets = parsedTodayWidgets,
                weatherCity = prefs[Keys.WEATHER_CITY]?.takeIf { it.isNotBlank() } ?: "Colombo",
                permanentHomePageIndex = safePermanentIndex,
                dockComponents = parseStringList(prefs[Keys.DOCK_JSON]),
                layoutInitialized = prefs[Keys.LAYOUT_INITIALIZED] ?: false,
                gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
                iconSizeDp = (prefs[Keys.ICON_SIZE_DP] ?: 60).coerceIn(50, 68),
                showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
                testReminderDismissed = prefs[Keys.TEST_REMINDER_DISMISSED] ?: false
            )
        }

    suspend fun updateGlassConfig(config: GlassConfig) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.BLUR_RADIUS] = config.blurRadiusDp
            prefs[Keys.TRANSLUCENCY] = config.translucencyAlpha
            prefs[Keys.TINT_ARGB] = config.tintColorArgb
            prefs[Keys.REFRACTION] = config.refractionIntensity
            prefs[Keys.SPECULAR] = config.specularHighlightAlpha
            prefs[Keys.CORNER_RADIUS] = config.cornerRadiusDp
            prefs[Keys.BACKDROP_MODE] = config.backdropMode.name
            prefs[Keys.PRESET_NAME] = config.activePresetName
        }
    }

    suspend fun setSelectedIconPack(packageName: String?) {
        context.launcherDataStore.edit { prefs ->
            if (packageName.isNullOrBlank()) {
                prefs.remove(Keys.ICON_PACK_PKG)
            } else {
                prefs[Keys.ICON_PACK_PKG] = packageName
            }
        }
    }

    suspend fun setGlobalGlassify(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.GLOBAL_GLASSIFY] = enabled
        }
    }

    suspend fun setPerAppIconOverride(componentName: String, iconSpec: String?) {
        context.launcherDataStore.edit { prefs ->
            val current = parseStringMap(prefs[Keys.PER_APP_ICON_OVERRIDES]).toMutableMap()
            if (iconSpec.isNullOrBlank()) {
                current.remove(componentName)
            } else {
                current[componentName] = iconSpec
            }
            prefs[Keys.PER_APP_ICON_OVERRIDES] = serializeStringMap(current)
        }
    }

    suspend fun setPerAppGlassifyOverride(componentName: String, enabled: Boolean?) {
        context.launcherDataStore.edit { prefs ->
            val current = parseBooleanMap(prefs[Keys.PER_APP_GLASSIFY_OVERRIDES]).toMutableMap()
            if (enabled == null) {
                current.remove(componentName)
            } else {
                current[componentName] = enabled
            }
            prefs[Keys.PER_APP_GLASSIFY_OVERRIDES] = serializeBooleanMap(current)
        }
    }

    suspend fun setControlCenterEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.CONTROL_CENTER_ENABLED] = enabled
        }
    }

    suspend fun setReplaceSystemControlCenter(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.REPLACE_SYSTEM_CONTROL_CENTER] = enabled
        }
    }

    suspend fun setLockScreenEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.LOCK_SCREEN_ENABLED] = enabled
        }
    }

    suspend fun setGridColumns(columns: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.GRID_COLUMNS] = columns.coerceIn(4, 5)
        }
    }

    suspend fun setIconSizeDp(sizeDp: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ICON_SIZE_DP] = sizeDp.coerceIn(50, 68)
        }
    }

    suspend fun setShowAppLabels(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_APP_LABELS] = show
        }
    }

    suspend fun dismissTestReminder() {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.TEST_REMINDER_DISMISSED] = true
        }
    }

    suspend fun saveHomeLayout(
        pages: List<List<HomeGridItemSpec>>,
        dock: List<String>,
        permanentHomePageIndex: Int? = null
    ) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HOME_PAGES_JSON] = serializeHomePages(pages)
            prefs[Keys.DOCK_JSON] = serializeStringList(dock)
            if (permanentHomePageIndex != null) {
                prefs[Keys.PERMANENT_HOME_PAGE_INDEX] = permanentHomePageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
            }
            prefs[Keys.LAYOUT_INITIALIZED] = true
        }
    }

    suspend fun setPermanentHomePageIndex(pageIndex: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.PERMANENT_HOME_PAGE_INDEX] = pageIndex.coerceAtLeast(0)
        }
    }

    suspend fun saveTodayViewWidgets(widgets: List<HomeGridItemSpec.Widget>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.TODAY_WIDGETS_JSON] = serializeTodayWidgets(widgets)
        }
    }

    suspend fun setWeatherCity(city: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.WEATHER_CITY] = city.trim().ifEmpty { "Colombo" }
        }
    }

    suspend fun resetGlassAndModulesToSafeDefaults(isCrashRecovery: Boolean = false) {
        val targetGlass = if (isCrashRecovery) GlassConfig.safeFallback() else GlassConfig().withPreset(GlassPreset.LIQUID_FROSTED)
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.BLUR_RADIUS] = targetGlass.blurRadiusDp
            prefs[Keys.TRANSLUCENCY] = targetGlass.translucencyAlpha
            prefs[Keys.TINT_ARGB] = targetGlass.tintColorArgb
            prefs[Keys.REFRACTION] = targetGlass.refractionIntensity
            prefs[Keys.SPECULAR] = targetGlass.specularHighlightAlpha
            prefs[Keys.CORNER_RADIUS] = targetGlass.cornerRadiusDp
            prefs[Keys.BACKDROP_MODE] = targetGlass.backdropMode.name
            prefs[Keys.PRESET_NAME] = targetGlass.activePresetName
            prefs.remove(Keys.ICON_PACK_PKG)
            prefs[Keys.GLOBAL_GLASSIFY] = !isCrashRecovery
            prefs.remove(Keys.PER_APP_ICON_OVERRIDES)
            prefs.remove(Keys.PER_APP_GLASSIFY_OVERRIDES)
            prefs[Keys.CONTROL_CENTER_ENABLED] = !isCrashRecovery
            prefs[Keys.REPLACE_SYSTEM_CONTROL_CENTER] = !isCrashRecovery
            prefs[Keys.LOCK_SCREEN_ENABLED] = false
        }
    }

    private fun parseStringMap(json: String?): Map<String, String> =
        CrashGuard.safeCall("parse_string_map", emptyMap()) {
            if (json.isNullOrBlank()) return@safeCall emptyMap()
            val obj = JSONObject(json)
            val result = mutableMapOf<String, String>()
            obj.keys().forEach { key ->
                result[key] = obj.optString(key)
            }
            result
        }

    private fun serializeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun parseBooleanMap(json: String?): Map<String, Boolean> =
        CrashGuard.safeCall("parse_bool_map", emptyMap()) {
            if (json.isNullOrBlank()) return@safeCall emptyMap()
            val obj = JSONObject(json)
            val result = mutableMapOf<String, Boolean>()
            obj.keys().forEach { key ->
                result[key] = obj.optBoolean(key)
            }
            result
        }

    private fun serializeBooleanMap(map: Map<String, Boolean>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun parseStringList(json: String?): List<String> =
        CrashGuard.safeCall("parse_string_list", emptyList()) {
            if (json.isNullOrBlank()) return@safeCall emptyList()
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i)?.takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }

    private fun serializeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun parseHomePages(json: String?): List<List<HomeGridItemSpec>> =
        CrashGuard.safeCall("parse_home_pages", emptyList()) {
            if (json.isNullOrBlank()) return@safeCall emptyList()
            val pagesArr = JSONArray(json)
            buildList {
                for (p in 0 until pagesArr.length()) {
                    val pageArr = pagesArr.optJSONArray(p) ?: continue
                    val pageItems = buildList {
                        for (i in 0 until pageArr.length()) {
                            val obj = pageArr.optJSONObject(i) ?: continue
                            val type = obj.optString("type")
                            val id = obj.optString("id")
                            if (type == "folder") {
                                val title = obj.optString("title", "Folder")
                                val appsArr = obj.optJSONArray("apps") ?: JSONArray()
                                val apps = buildList {
                                    for (j in 0 until appsArr.length()) {
                                        appsArr.optString(j)?.takeIf { it.isNotBlank() }?.let(::add)
                                    }
                                }
                                add(HomeGridItemSpec.Folder(id = id, title = title, appComponents = apps))
                            } else if (type == "app") {
                                val comp = obj.optString("component")
                                if (comp.isNotBlank()) {
                                    add(HomeGridItemSpec.AppShortcut(id = id, componentName = comp))
                                }
                            } else if (type == "widget") {
                                val rawType = obj.optString("widgetType")
                                val wType = GlassWidgetType.entries.firstOrNull { it.name == rawType }
                                    ?: GlassWidgetType.CLOCK
                                val span = obj.optInt("spanColumns", wType.defaultSpan).coerceIn(2, 5)
                                val glassify = obj.optBoolean("glassifyEnabled", true)
                                val tint = if (obj.has("customTintArgb") && !obj.isNull("customTintArgb")) {
                                    obj.optLong("customTintArgb")
                                } else null
                                val note = obj.optString("noteText", "Tap to edit note")
                                val photo = obj.optString("photoFileName", "").takeIf { it.isNotBlank() }
                                val counterTitle = obj.optString("counterTitle", "Hydration").ifBlank { "Hydration" }
                                val counterValue = obj.optInt("counterValue", 0).coerceAtLeast(0)
                                val counterGoal = obj.optInt("counterGoal", 8).coerceIn(1, 99)
                                add(
                                    HomeGridItemSpec.Widget(
                                        id = id,
                                        widgetType = wType,
                                        spanColumns = span,
                                        glassifyEnabled = glassify,
                                        customTintArgb = tint,
                                        noteText = note,
                                        photoFileName = photo,
                                        counterTitle = counterTitle,
                                        counterValue = counterValue,
                                        counterGoal = counterGoal
                                    )
                                )
                            } else if (type == "spacer") {
                                add(HomeGridItemSpec.EmptySpace(id = id))
                            }
                        }
                    }
                    add(pageItems)
                }
            }
        }

    private fun serializeHomePages(pages: List<List<HomeGridItemSpec>>): String {
        val pagesArr = JSONArray()
        pages.forEach { page ->
            val pageArr = JSONArray()
            page.forEach { item ->
                val obj = JSONObject()
                when (item) {
                    is HomeGridItemSpec.AppShortcut -> {
                        obj.put("type", "app")
                        obj.put("id", item.id)
                        obj.put("component", item.componentName)
                    }
                    is HomeGridItemSpec.Folder -> {
                        obj.put("type", "folder")
                        obj.put("id", item.id)
                        obj.put("title", item.title)
                        val appsArr = JSONArray()
                        item.appComponents.forEach { appsArr.put(it) }
                        obj.put("apps", appsArr)
                    }
                    is HomeGridItemSpec.Widget -> {
                        obj.put("type", "widget")
                        obj.put("id", item.id)
                        obj.put("widgetType", item.widgetType.name)
                        obj.put("spanColumns", item.spanColumns)
                        obj.put("glassifyEnabled", item.glassifyEnabled)
                        if (item.customTintArgb != null) {
                            obj.put("customTintArgb", item.customTintArgb)
                        }
                        obj.put("noteText", item.noteText)
                        if (!item.photoFileName.isNullOrBlank()) {
                            obj.put("photoFileName", item.photoFileName)
                        }
                        obj.put("counterTitle", item.counterTitle)
                        obj.put("counterValue", item.counterValue)
                        obj.put("counterGoal", item.counterGoal)
                    }
                    is HomeGridItemSpec.EmptySpace -> {
                        obj.put("type", "spacer")
                        obj.put("id", item.id)
                    }
                }
                pageArr.put(obj)
            }
            pagesArr.put(pageArr)
        }
        return pagesArr.toString()
    }

    private fun parseTodayWidgets(json: String?): List<HomeGridItemSpec.Widget> =
        CrashGuard.safeCall("parse_today_widgets", defaultTodayViewWidgets()) {
            if (json.isNullOrBlank()) return@safeCall defaultTodayViewWidgets()
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val rawType = obj.optString("widgetType")
                    val wType = GlassWidgetType.entries.firstOrNull { it.name == rawType } ?: continue
                    add(
                        HomeGridItemSpec.Widget(
                            id = obj.optString("id", "today_${wType.name}_$i"),
                            widgetType = wType,
                            spanColumns = obj.optInt("spanColumns", wType.defaultSpan).coerceIn(2, 4),
                            glassifyEnabled = obj.optBoolean("glassifyEnabled", true),
                            customTintArgb = if (obj.has("customTintArgb") && !obj.isNull("customTintArgb")) {
                                obj.optLong("customTintArgb")
                            } else null,
                            noteText = obj.optString("noteText", "Tap to edit note"),
                            photoFileName = obj.optString("photoFileName", "").takeIf { it.isNotBlank() },
                            counterTitle = obj.optString("counterTitle", "Hydration").ifBlank { "Hydration" },
                            counterValue = obj.optInt("counterValue", 0).coerceAtLeast(0),
                            counterGoal = obj.optInt("counterGoal", 8).coerceIn(1, 99)
                        )
                    )
                }
            }
        }

    private fun serializeTodayWidgets(widgets: List<HomeGridItemSpec.Widget>): String {
        val arr = JSONArray()
        widgets.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("widgetType", item.widgetType.name)
            obj.put("spanColumns", item.spanColumns)
            obj.put("glassifyEnabled", item.glassifyEnabled)
            if (item.customTintArgb != null) {
                obj.put("customTintArgb", item.customTintArgb)
            }
            obj.put("noteText", item.noteText)
            if (!item.photoFileName.isNullOrBlank()) {
                obj.put("photoFileName", item.photoFileName)
            }
            obj.put("counterTitle", item.counterTitle)
            obj.put("counterValue", item.counterValue)
            obj.put("counterGoal", item.counterGoal)
            arr.put(obj)
        }
        return arr.toString()
    }
}
