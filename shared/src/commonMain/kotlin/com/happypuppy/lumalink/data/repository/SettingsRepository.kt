package com.happypuppy.lumalink.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.happypuppy.lumalink.domain.model.GameSettings
import com.happypuppy.lumalink.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SettingsRepository {
    val settings: Flow<GameSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setColorBlindMode(enabled: Boolean)
    suspend fun setReducedMotionEnabled(enabled: Boolean)
    suspend fun setLastPlayed(packId: String, levelIndex: Int)
}

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val COLORBLIND_MODE = booleanPreferencesKey("colorblind_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val LAST_PACK_ID = stringPreferencesKey("last_pack_id")
        val LAST_LEVEL_INDEX = intPreferencesKey("last_level_index")
    }

    override val settings: Flow<GameSettings> = dataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE]
        val themeMode = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        GameSettings(
            themeMode = themeMode,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            colorBlindMode = prefs[Keys.COLORBLIND_MODE] ?: false,
            reducedMotionEnabled = prefs[Keys.REDUCED_MOTION] ?: false,
            lastPackId = prefs[Keys.LAST_PACK_ID] ?: "pack_5x5",
            lastLevelIndex = prefs[Keys.LAST_LEVEL_INDEX] ?: 0,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    override suspend fun setColorBlindMode(enabled: Boolean) {
        dataStore.edit { it[Keys.COLORBLIND_MODE] = enabled }
    }

    override suspend fun setReducedMotionEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    override suspend fun setLastPlayed(packId: String, levelIndex: Int) {
        dataStore.edit {
            it[Keys.LAST_PACK_ID] = packId
            it[Keys.LAST_LEVEL_INDEX] = levelIndex
        }
    }
}
