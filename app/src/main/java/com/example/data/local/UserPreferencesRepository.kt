package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ironLogDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ironlog_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val DEFAULT_REST_SECONDS = intPreferencesKey("default_rest_seconds")
    }

    val darkModeOverride: Flow<Boolean?> = context.ironLogDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE]
    }

    val defaultRestSeconds: Flow<Int> = context.ironLogDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_REST_SECONDS] ?: 90
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.ironLogDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setDefaultRestSeconds(seconds: Int) {
        context.ironLogDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_REST_SECONDS] = seconds.coerceIn(15, 600)
        }
    }
}
