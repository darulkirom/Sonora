package com.sonora.music.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Look of loading and playback progress indicators (M3 Expressive wavy vs classic flat). */
enum class ProgressStyle { WAVY, FLAT }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val amoled: Boolean = false,
    val progressStyle: ProgressStyle = ProgressStyle.WAVY,
)

@Singleton
class AppSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private companion object {
        val THEME_MODE = stringPreferencesKey("app.theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("app.dynamic_color")
        val AMOLED = booleanPreferencesKey("app.amoled")
        val PROGRESS_STYLE = stringPreferencesKey("app.progress_style")
    }

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[THEME_MODE]
                ?.let { name -> runCatching { ThemeMode.valueOf(name) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[DYNAMIC_COLOR] ?: true,
            amoled = prefs[AMOLED] ?: false,
            progressStyle = prefs[PROGRESS_STYLE]
                ?.let { name -> runCatching { ProgressStyle.valueOf(name) }.getOrNull() }
                ?: ProgressStyle.WAVY,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAmoled(enabled: Boolean) {
        dataStore.edit { it[AMOLED] = enabled }
    }

    suspend fun setProgressStyle(style: ProgressStyle) {
        dataStore.edit { it[PROGRESS_STYLE] = style.name }
    }
}
