package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.themePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_theme_prefs"
)

/**
 * Manages client-only appearance preferences using Jetpack DataStore Preferences.
 * Emits null when the user has not explicitly selected a mode so the app can follow
 * the device system theme by default.
 */
class ThemePreferencesManager(private val context: Context) {

    val isDarkModeFlow: Flow<Boolean?> = context.themePreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[KEY_IS_DARK_MODE]
        }

    suspend fun setDarkMode(enabled: Boolean) {
        context.themePreferencesDataStore.edit { preferences ->
            preferences[KEY_IS_DARK_MODE] = enabled
        }
    }

    companion object {
        val KEY_IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    }
}
