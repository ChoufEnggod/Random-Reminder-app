package com.feng.randomreminder.ui.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.themePreferencesDataStore by preferencesDataStore(
    name = "theme_preferences"
)

class ThemePreferenceStore(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.themePreferencesDataStore)

    private val preferences: Flow<Preferences> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }

    val themeMode: Flow<ThemeMode> = preferences
        .map { preferences ->
            ThemeMode.fromPreference(preferences[ThemeModePreferenceKey])
        }

    val themeColor: Flow<ThemeColor> = preferences
        .map { preferences ->
            ThemeColor.fromPreference(preferences[ThemeColorPreferenceKey])
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[ThemeModePreferenceKey] = mode.preferenceValue
        }
    }

    suspend fun setThemeColor(color: ThemeColor) {
        dataStore.edit { preferences ->
            preferences[ThemeColorPreferenceKey] = color.preferenceValue
        }
    }

    companion object {
        val ThemeModePreferenceKey = stringPreferencesKey("theme_mode")
        val ThemeColorPreferenceKey = stringPreferencesKey("theme_color")
    }
}
