package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AspectMode
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vPlayDataStore: DataStore<Preferences> by preferencesDataStore(name = "vplay_settings")

data class PlayerPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val defaultAspectMode: AspectMode = AspectMode.FIT,
    val defaultSpeed: Float = 1.0f,
    val seekIncrementSec: Int = 10,
    val autoResume: Boolean = true,
    val gesturesEnabled: Boolean = true,
    val autoEnterPip: Boolean = true,
    val subtitleFontSizeSp: Float = 18f
)

class PlayerPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DEFAULT_ASPECT = stringPreferencesKey("default_aspect")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val SEEK_INCREMENT = intPreferencesKey("seek_increment")
        val AUTO_RESUME = booleanPreferencesKey("auto_resume")
        val GESTURES_ENABLED = booleanPreferencesKey("gestures_enabled")
        val AUTO_PIP = booleanPreferencesKey("auto_pip")
        val SUBTITLE_FONT_SIZE = floatPreferencesKey("subtitle_font_size")
    }

    val preferencesFlow: Flow<PlayerPreferences> = context.vPlayDataStore.data.map { prefs ->
        PlayerPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            defaultAspectMode = prefs[Keys.DEFAULT_ASPECT]?.let { runCatching { AspectMode.valueOf(it) }.getOrNull() }
                ?: AspectMode.FIT,
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            seekIncrementSec = prefs[Keys.SEEK_INCREMENT] ?: 10,
            autoResume = prefs[Keys.AUTO_RESUME] ?: true,
            gesturesEnabled = prefs[Keys.GESTURES_ENABLED] ?: true,
            autoEnterPip = prefs[Keys.AUTO_PIP] ?: true,
            subtitleFontSizeSp = prefs[Keys.SUBTITLE_FONT_SIZE] ?: 18f
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vPlayDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.vPlayDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDefaultAspectMode(mode: AspectMode) {
        context.vPlayDataStore.edit { it[Keys.DEFAULT_ASPECT] = mode.name }
    }

    suspend fun setDefaultSpeed(speed: Float) {
        context.vPlayDataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    }

    suspend fun setSeekIncrementSec(seconds: Int) {
        context.vPlayDataStore.edit { it[Keys.SEEK_INCREMENT] = seconds }
    }

    suspend fun setAutoResume(enabled: Boolean) {
        context.vPlayDataStore.edit { it[Keys.AUTO_RESUME] = enabled }
    }

    suspend fun setGesturesEnabled(enabled: Boolean) {
        context.vPlayDataStore.edit { it[Keys.GESTURES_ENABLED] = enabled }
    }

    suspend fun setAutoEnterPip(enabled: Boolean) {
        context.vPlayDataStore.edit { it[Keys.AUTO_PIP] = enabled }
    }

    suspend fun setSubtitleFontSizeSp(sizeSp: Float) {
        context.vPlayDataStore.edit { it[Keys.SUBTITLE_FONT_SIZE] = sizeSp }
    }
}
