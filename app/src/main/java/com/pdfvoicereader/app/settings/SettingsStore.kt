package com.pdfvoicereader.app.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

data class SavedSettings(val rate: Float, val voiceName: String?)

class SettingsStore(private val context: Context) {
    private object Keys {
        val rate = floatPreferencesKey("speech_rate")
        val voiceName = stringPreferencesKey("voice_name")
    }

    val settings: Flow<SavedSettings> = context.settingsDataStore.data.map { preferences: Preferences ->
        SavedSettings(preferences[Keys.rate] ?: SpeedRange.DEFAULT, preferences[Keys.voiceName])
    }

    suspend fun save(rate: Float, voiceName: String?) {
        context.settingsDataStore.edit {
            it[Keys.rate] = SpeedRange.clamp(rate)
            if (voiceName == null) it.remove(Keys.voiceName) else it[Keys.voiceName] = voiceName
        }
    }
}
