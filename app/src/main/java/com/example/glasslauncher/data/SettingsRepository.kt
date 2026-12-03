package com.example.glasslauncher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.glasslauncher.glass.DebugViewMode
import com.example.glasslauncher.glass.GlassQualityMode
import com.example.glasslauncher.glass.GlassSettings
import com.example.glasslauncher.glass.SwipeDownAction
import com.example.glasslauncher.glass.WallpaperSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "glass_launcher_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val REFRACTION = floatPreferencesKey("refraction")
        val FROST = floatPreferencesKey("frost")
        val THICKNESS = floatPreferencesKey("thickness")
        val DISPERSION = booleanPreferencesKey("dispersion")
        val HIGHLIGHTS = booleanPreferencesKey("highlights")
        val DARK_GLASS = booleanPreferencesKey("dark_glass")
        val ANTI_ALIASING = floatPreferencesKey("anti_aliasing")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val DEBUG_MODE = booleanPreferencesKey("debug_mode")
        val DEBUG_VIEW = stringPreferencesKey("debug_view")
        val COLUMNS = intPreferencesKey("columns")
        val ROWS = intPreferencesKey("rows")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val DOCK_SIZE = intPreferencesKey("dock_size")
        val WALLPAPER_SOURCE = stringPreferencesKey("wallpaper_source")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val REDUCE_TRANSPARENCY = booleanPreferencesKey("reduce_transparency")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val DEFAULT_HOME_DISMISSED = booleanPreferencesKey("default_home_dismissed")
        val PLAYGROUND_PIECES = intPreferencesKey("playground_pieces")
    }

    val settingsFlow: Flow<GlassSettings> = context.settingsDataStore.data.map { prefs ->
        GlassSettings(
            refraction = prefs[Keys.REFRACTION] ?: 0.6f,
            frost = prefs[Keys.FROST] ?: 0.0f,
            thickness = prefs[Keys.THICKNESS] ?: 0.5f,
            dispersion = prefs[Keys.DISPERSION] ?: true,
            highlights = prefs[Keys.HIGHLIGHTS] ?: true,
            darkGlass = prefs[Keys.DARK_GLASS] ?: false,
            antiAliasing = prefs[Keys.ANTI_ALIASING] ?: 0.8f,
            performanceMode = parseEnum(prefs[Keys.PERFORMANCE_MODE], GlassQualityMode.AUTO),
            debugMode = prefs[Keys.DEBUG_MODE] ?: false,
            debugViewMode = parseEnum(prefs[Keys.DEBUG_VIEW], DebugViewMode.NONE),
            columns = (prefs[Keys.COLUMNS] ?: 5).coerceIn(4, 6),
            rows = (prefs[Keys.ROWS] ?: 6).coerceIn(4, 7),
            iconSizeDp = (prefs[Keys.ICON_SIZE_DP] ?: 54).coerceIn(44, 68),
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            dockSize = (prefs[Keys.DOCK_SIZE] ?: 4).coerceIn(4, 5),
            wallpaperSource = parseEnum(prefs[Keys.WALLPAPER_SOURCE], WallpaperSource.BUNDLED_AURORA),
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
            reduceTransparency = prefs[Keys.REDUCE_TRANSPARENCY] ?: false,
            swipeDownAction = parseEnum(prefs[Keys.SWIPE_DOWN_ACTION], SwipeDownAction.SEARCH),
            defaultHomePromptDismissed = prefs[Keys.DEFAULT_HOME_DISMISSED] ?: false,
            playgroundPieceCount = (prefs[Keys.PLAYGROUND_PIECES] ?: 5).coerceIn(1, 8)
        )
    }

    suspend fun update(transform: (GlassSettings) -> GlassSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = GlassSettings(
                refraction = prefs[Keys.REFRACTION] ?: 0.6f,
                frost = prefs[Keys.FROST] ?: 0.0f,
                thickness = prefs[Keys.THICKNESS] ?: 0.5f,
                dispersion = prefs[Keys.DISPERSION] ?: true,
                highlights = prefs[Keys.HIGHLIGHTS] ?: true,
                darkGlass = prefs[Keys.DARK_GLASS] ?: false,
                antiAliasing = prefs[Keys.ANTI_ALIASING] ?: 0.8f,
                performanceMode = parseEnum(prefs[Keys.PERFORMANCE_MODE], GlassQualityMode.AUTO),
                debugMode = prefs[Keys.DEBUG_MODE] ?: false,
                debugViewMode = parseEnum(prefs[Keys.DEBUG_VIEW], DebugViewMode.NONE),
                columns = (prefs[Keys.COLUMNS] ?: 5).coerceIn(4, 6),
                rows = (prefs[Keys.ROWS] ?: 6).coerceIn(4, 7),
                iconSizeDp = (prefs[Keys.ICON_SIZE_DP] ?: 54).coerceIn(44, 68),
                showLabels = prefs[Keys.SHOW_LABELS] ?: true,
                dockSize = (prefs[Keys.DOCK_SIZE] ?: 4).coerceIn(4, 5),
                wallpaperSource = parseEnum(prefs[Keys.WALLPAPER_SOURCE], WallpaperSource.BUNDLED_AURORA),
                customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
                reduceTransparency = prefs[Keys.REDUCE_TRANSPARENCY] ?: false,
                swipeDownAction = parseEnum(prefs[Keys.SWIPE_DOWN_ACTION], SwipeDownAction.SEARCH),
                defaultHomePromptDismissed = prefs[Keys.DEFAULT_HOME_DISMISSED] ?: false,
                playgroundPieceCount = (prefs[Keys.PLAYGROUND_PIECES] ?: 5).coerceIn(1, 8)
            )
            val updated = transform(current)
            prefs[Keys.REFRACTION] = updated.refraction
            prefs[Keys.FROST] = updated.frost
            prefs[Keys.THICKNESS] = updated.thickness
            prefs[Keys.DISPERSION] = updated.dispersion
            prefs[Keys.HIGHLIGHTS] = updated.highlights
            prefs[Keys.DARK_GLASS] = updated.darkGlass
            prefs[Keys.ANTI_ALIASING] = updated.antiAliasing
            prefs[Keys.PERFORMANCE_MODE] = updated.performanceMode.name
            prefs[Keys.DEBUG_MODE] = updated.debugMode
            prefs[Keys.DEBUG_VIEW] = updated.debugViewMode.name
            prefs[Keys.COLUMNS] = updated.columns
            prefs[Keys.ROWS] = updated.rows
            prefs[Keys.ICON_SIZE_DP] = updated.iconSizeDp
            prefs[Keys.SHOW_LABELS] = updated.showLabels
            prefs[Keys.DOCK_SIZE] = updated.dockSize
            prefs[Keys.WALLPAPER_SOURCE] = updated.wallpaperSource.name
            if (updated.customWallpaperUri != null) {
                prefs[Keys.CUSTOM_WALLPAPER_URI] = updated.customWallpaperUri
            } else {
                prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
            }
            prefs[Keys.REDUCE_TRANSPARENCY] = updated.reduceTransparency
            prefs[Keys.SWIPE_DOWN_ACTION] = updated.swipeDownAction.name
            prefs[Keys.DEFAULT_HOME_DISMISSED] = updated.defaultHomePromptDismissed
            prefs[Keys.PLAYGROUND_PIECES] = updated.playgroundPieceCount
        }
    }

    suspend fun resetToDefaults() {
        val defaults = GlassSettings()
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.REFRACTION] = defaults.refraction
            prefs[Keys.FROST] = defaults.frost
            prefs[Keys.THICKNESS] = defaults.thickness
            prefs[Keys.DISPERSION] = defaults.dispersion
            prefs[Keys.HIGHLIGHTS] = defaults.highlights
            prefs[Keys.DARK_GLASS] = defaults.darkGlass
            prefs[Keys.ANTI_ALIASING] = defaults.antiAliasing
            prefs[Keys.PERFORMANCE_MODE] = defaults.performanceMode.name
            prefs[Keys.DEBUG_MODE] = defaults.debugMode
            prefs[Keys.DEBUG_VIEW] = defaults.debugViewMode.name
            prefs[Keys.PLAYGROUND_PIECES] = defaults.playgroundPieceCount
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw == null) return fallback
        return try {
            enumValueOf<T>(raw)
        } catch (_: IllegalArgumentException) {
            fallback
        }
    }
}
