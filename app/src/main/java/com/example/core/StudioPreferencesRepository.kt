package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "studio_3d_gamedev_prefs"
)

data class StudioPreferences(
    val tripoApiKey: String = "",
    val exportFormat: String = "glb"
)

class StudioPreferencesRepository(private val context: Context) {
    private object Keys {
        val TRIPO_API_KEY = stringPreferencesKey("tripo_api_key")
        val EXPORT_FORMAT = stringPreferencesKey("export_format")
    }

    val preferences: Flow<StudioPreferences> = context.studioDataStore.data.map { prefs ->
        StudioPreferences(
            tripoApiKey = prefs[Keys.TRIPO_API_KEY] ?: "",
            exportFormat = prefs[Keys.EXPORT_FORMAT] ?: "glb"
        )
    }

    suspend fun saveTripoApiKey(apiKey: String) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.TRIPO_API_KEY] = apiKey.trim()
        }
    }

    suspend fun saveExportFormat(format: String) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.EXPORT_FORMAT] = format.lowercase()
        }
    }
}
