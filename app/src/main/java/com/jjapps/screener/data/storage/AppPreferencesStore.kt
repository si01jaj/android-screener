package com.jjapps.screener.data.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

private val Context.screenerPreferencesDataStore by preferencesDataStore(name = "screener_prefs")

enum class AppLanguage {
    SYSTEM,
    ES,
    EN,
}

enum class AppThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

data class AppPreferences(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
)

interface AppPreferencesStore {
    val preferences: Flow<AppPreferences>
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setThemeMode(themeMode: AppThemeMode)
}

class DataStoreAppPreferencesStore(context: Context) : AppPreferencesStore {

    private val appContext = context.applicationContext

    override val preferences: Flow<AppPreferences> =
        appContext.screenerPreferencesDataStore.data.map { prefs ->
            val lang = prefs[KEY_LANGUAGE]
                ?.let { raw -> runCatching { AppLanguage.valueOf(raw) }.getOrNull() }
                ?: AppLanguage.SYSTEM
            val theme = prefs[KEY_THEME_MODE]
                ?.let { raw -> runCatching { AppThemeMode.valueOf(raw) }.getOrNull() }
                ?: AppThemeMode.DARK
            AppPreferences(language = lang, themeMode = theme)
        }

    override suspend fun setLanguage(language: AppLanguage) {
        appContext.screenerPreferencesDataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.name
        }
    }

    override suspend fun setThemeMode(themeMode: AppThemeMode) {
        appContext.screenerPreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = themeMode.name
        }
    }

    private companion object {
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_THEME_MODE = stringPreferencesKey("app_theme_mode")
    }
}

class InMemoryAppPreferencesStore(
    initial: AppPreferences = AppPreferences(),
) : AppPreferencesStore {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<AppPreferences> = state.asStateFlow()

    override suspend fun setLanguage(language: AppLanguage) {
        state.value = state.value.copy(language = language)
    }

    override suspend fun setThemeMode(themeMode: AppThemeMode) {
        state.value = state.value.copy(themeMode = themeMode)
    }
}
