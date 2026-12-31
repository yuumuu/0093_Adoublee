package com.example.adoublee.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ServerMode {
    AUTO,
    CLOUD,
    LOCAL
}

interface AppPreferencesStore {
    val themeMode: Flow<ThemeMode>
    val serverMode: Flow<ServerMode>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setServerMode(mode: ServerMode)
}

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "adoublee_app_preferences"
)

class DataStoreAppPreferences(
    private val context: Context
) : AppPreferencesStore {

    override val themeMode: Flow<ThemeMode> = context.appPreferencesDataStore.data.map { prefs ->
        val raw = prefs[KEY_THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    override val serverMode: Flow<ServerMode> = context.appPreferencesDataStore.data.map { prefs ->
        val raw = prefs[KEY_SERVER_MODE]
        ServerMode.entries.firstOrNull { it.name == raw } ?: ServerMode.AUTO
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    override suspend fun setServerMode(mode: ServerMode) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[KEY_SERVER_MODE] = mode.name
        }
    }

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_SERVER_MODE = stringPreferencesKey("server_mode")
    }
}
