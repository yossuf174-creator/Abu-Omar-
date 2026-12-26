package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.ThemePreferencesManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Holds and persists the app-wide dark/light theme preference via DataStore.
 */
class ThemeViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesManager = ThemePreferencesManager(application.applicationContext)

    /**
     * Null until the user chooses a mode explicitly (defaults to system dark/light theme).
     */
    val darkModeOverride: StateFlow<Boolean?> = preferencesManager.isDarkModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(enabled)
        }
    }
}
