package com.hridoy.presence.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "presence_settings")

data class PresencePreferences(
    val manualPriority: Boolean = true,
    val automaticSwitching: Boolean = false,
    val detectionPaused: Boolean = false,
    val theme: String = "dark"
)

class SettingsStore(private val context: Context) {
    val preferences: Flow<PresencePreferences> = context.settingsStore.data.map { values ->
        PresencePreferences(
            manualPriority = values[MANUAL_PRIORITY] ?: true,
            automaticSwitching = values[AUTO_SWITCHING] ?: false,
            detectionPaused = values[DETECTION_PAUSED] ?: false,
            theme = "dark"
        )
    }

    suspend fun setManualPriority(enabled: Boolean) {
        context.settingsStore.edit { it[MANUAL_PRIORITY] = enabled }
    }

    suspend fun setAutomaticSwitching(enabled: Boolean) {
        context.settingsStore.edit { it[AUTO_SWITCHING] = enabled }
    }

    suspend fun setDetectionPaused(enabled: Boolean) {
        context.settingsStore.edit { it[DETECTION_PAUSED] = enabled }
    }

    private companion object {
        val MANUAL_PRIORITY = booleanPreferencesKey("manual_priority")
        val AUTO_SWITCHING = booleanPreferencesKey("automatic_switching")
        val DETECTION_PAUSED = booleanPreferencesKey("detection_paused")
    }
}
