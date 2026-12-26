package com.example.ui.electrical

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ToolboxManager private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("electrical_toolbox_prefs", Context.MODE_PRIVATE)

    private val _ownedToolIds = MutableStateFlow<Set<String>>(emptySet())
    val ownedToolIds: StateFlow<Set<String>> = _ownedToolIds.asStateFlow()

    private val _projectNotes = MutableStateFlow(prefs.getString("project_notes", "") ?: "")
    val projectNotes: StateFlow<String> = _projectNotes.asStateFlow()

    init {
        val saved = prefs.getStringSet("owned_tools", null)
        if (saved != null) {
            _ownedToolIds.value = saved.toSet()
        } else {
            // Default essential tools pre-checked for great initial experience
            val initial = setOf("dmm_multimeter", "ncvt_detector", "vde_screwdrivers", "insulated_pliers")
            _ownedToolIds.value = initial
            prefs.edit().putStringSet("owned_tools", initial).apply()
        }
    }

    fun toggleToolOwned(toolId: String) {
        val current = _ownedToolIds.value.toMutableSet()
        if (current.contains(toolId)) {
            current.remove(toolId)
        } else {
            current.add(toolId)
        }
        _ownedToolIds.value = current
        prefs.edit().putStringSet("owned_tools", current).apply()
    }

    fun isToolOwned(toolId: String): Boolean {
        return _ownedToolIds.value.contains(toolId)
    }

    fun saveProjectNotes(notes: String) {
        _projectNotes.value = notes
        prefs.edit().putString("project_notes", notes).apply()
    }

    companion object {
        @Volatile
        private var instance: ToolboxManager? = null

        fun getInstance(context: Context): ToolboxManager {
            return instance ?: synchronized(this) {
                instance ?: ToolboxManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
