package com.example.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.AppThemeMode
import com.example.core.model.DisplayBackup
import com.example.core.model.PerformanceProfile
import com.example.core.model.RgbMode
import com.example.core.model.UserSettingsState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.xtsDataStore: DataStore<Preferences> by preferencesDataStore(name = "xts_auto_engine_prefs")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val RGB_MODE = stringPreferencesKey("rgb_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_PROFILE = stringPreferencesKey("default_profile")
        val ACTIVE_PROFILE = stringPreferencesKey("active_profile")
        val POINTER_SPEED = intPreferencesKey("pointer_speed_local")
        val X_SENSITIVITY = floatPreferencesKey("x_sensitivity")
        val Y_SENSITIVITY = floatPreferencesKey("y_sensitivity")
        val BACKUP_W = intPreferencesKey("display_backup_w")
        val BACKUP_H = intPreferencesKey("display_backup_h")
        val BACKUP_DPI = intPreferencesKey("display_backup_dpi")
        val BACKUP_TS = longPreferencesKey("display_backup_ts")
        val PREV_ANIM_SCALE = floatPreferencesKey("prev_anim_scale")
        val PINNED_GAMES = stringSetPreferencesKey("pinned_games")
        val RESPONSIBLE_USE = booleanPreferencesKey("responsible_use_accepted")
    }

    val settingsFlow: Flow<UserSettingsState> = context.xtsDataStore.data.map { prefs ->
        UserSettingsState(
            themeMode = AppThemeMode.entries.find { it.id == prefs[Keys.THEME_MODE] }
                ?: AppThemeMode.OLED_BLACK,
            rgbMode = RgbMode.entries.find { it.id == prefs[Keys.RGB_MODE] }
                ?: RgbMode.CRIMSON_PULSE,
            language = AppLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] }
                ?: AppLanguage.EN,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            defaultProfile = PerformanceProfile.entries.find { it.id == prefs[Keys.DEFAULT_PROFILE] }
                ?: PerformanceProfile.BALANCED,
            activeProfile = PerformanceProfile.entries.find { it.id == prefs[Keys.ACTIVE_PROFILE] }
                ?: PerformanceProfile.BALANCED,
            pointerSpeedLocal = (prefs[Keys.POINTER_SPEED] ?: 0).coerceIn(-7, 7),
            xSensitivity = (prefs[Keys.X_SENSITIVITY] ?: 1.0f).coerceIn(0.25f, 3.0f),
            ySensitivity = (prefs[Keys.Y_SENSITIVITY] ?: 1.0f).coerceIn(0.25f, 3.0f),
            displayBackup = DisplayBackup(
                widthPx = prefs[Keys.BACKUP_W] ?: 0,
                heightPx = prefs[Keys.BACKUP_H] ?: 0,
                densityDpi = prefs[Keys.BACKUP_DPI] ?: 0,
                savedAtMs = prefs[Keys.BACKUP_TS] ?: 0L
            ),
            previousAnimScale = prefs[Keys.PREV_ANIM_SCALE] ?: 1.0f,
            pinnedGamePackages = prefs[Keys.PINNED_GAMES] ?: emptySet(),
            responsibleUseAccepted = prefs[Keys.RESPONSIBLE_USE] ?: true
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.xtsDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setRgbMode(mode: RgbMode) {
        context.xtsDataStore.edit { it[Keys.RGB_MODE] = mode.id }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.xtsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.xtsDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setDefaultProfile(profile: PerformanceProfile) {
        context.xtsDataStore.edit { it[Keys.DEFAULT_PROFILE] = profile.id }
    }

    suspend fun setActiveProfile(profile: PerformanceProfile) {
        context.xtsDataStore.edit { it[Keys.ACTIVE_PROFILE] = profile.id }
    }

    suspend fun setTouchConfig(pointerSpeed: Int, xSens: Float, ySens: Float) {
        context.xtsDataStore.edit {
            it[Keys.POINTER_SPEED] = pointerSpeed.coerceIn(-7, 7)
            it[Keys.X_SENSITIVITY] = xSens.coerceIn(0.25f, 3.0f)
            it[Keys.Y_SENSITIVITY] = ySens.coerceIn(0.25f, 3.0f)
        }
    }

    suspend fun saveDisplayBackup(backup: DisplayBackup) {
        context.xtsDataStore.edit {
            it[Keys.BACKUP_W] = backup.widthPx
            it[Keys.BACKUP_H] = backup.heightPx
            it[Keys.BACKUP_DPI] = backup.densityDpi
            it[Keys.BACKUP_TS] = backup.savedAtMs
        }
    }

    suspend fun togglePinnedGame(packageName: String) {
        context.xtsDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_GAMES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.PINNED_GAMES] = current
        }
    }

    suspend fun resetAll() {
        context.xtsDataStore.edit { it.clear() }
    }

    suspend fun exportToJson(): String {
        val state = settingsFlow.first()
        return JSONObject().apply {
            put("app", "Capa Automático V3.0")
            put("themeMode", state.themeMode.id)
            put("rgbMode", state.rgbMode.id)
            put("language", state.language.code)
            put("notificationsEnabled", state.notificationsEnabled)
            put("defaultProfile", state.defaultProfile.id)
            put("activeProfile", state.activeProfile.id)
            put("pointerSpeedLocal", state.pointerSpeedLocal)
            put("xSensitivity", state.xSensitivity.toDouble())
            put("ySensitivity", state.ySensitivity.toDouble())
            put("pinnedGames", JSONArray(state.pinnedGamePackages.toList()))
        }.toString(2)
    }

    suspend fun importFromJson(json: String): Boolean {
        return runCatching {
            val obj = JSONObject(json)
            context.xtsDataStore.edit { prefs ->
                obj.optString("themeMode").takeIf { it.isNotEmpty() }?.let { prefs[Keys.THEME_MODE] = it }
                obj.optString("rgbMode").takeIf { it.isNotEmpty() }?.let { prefs[Keys.RGB_MODE] = it }
                obj.optString("language").takeIf { it.isNotEmpty() }?.let { prefs[Keys.LANGUAGE] = it }
                if (obj.has("notificationsEnabled")) prefs[Keys.NOTIFICATIONS] = obj.getBoolean("notificationsEnabled")
                obj.optString("defaultProfile").takeIf { it.isNotEmpty() }?.let { prefs[Keys.DEFAULT_PROFILE] = it }
                obj.optString("activeProfile").takeIf { it.isNotEmpty() }?.let { prefs[Keys.ACTIVE_PROFILE] = it }
                if (obj.has("pointerSpeedLocal")) prefs[Keys.POINTER_SPEED] = obj.getInt("pointerSpeedLocal").coerceIn(-7, 7)
                if (obj.has("xSensitivity")) prefs[Keys.X_SENSITIVITY] = obj.getDouble("xSensitivity").toFloat().coerceIn(0.25f, 3.0f)
                if (obj.has("ySensitivity")) prefs[Keys.Y_SENSITIVITY] = obj.getDouble("ySensitivity").toFloat().coerceIn(0.25f, 3.0f)
                obj.optJSONArray("pinnedGames")?.let { arr ->
                    val set = mutableSetOf<String>()
                    for (i in 0 until arr.length()) {
                        set.add(arr.getString(i))
                    }
                    prefs[Keys.PINNED_GAMES] = set
                }
            }
            true
        }.getOrDefault(false)
    }
}
