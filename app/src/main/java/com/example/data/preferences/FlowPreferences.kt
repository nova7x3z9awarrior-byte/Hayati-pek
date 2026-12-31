package com.example.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.aedev.flow.ui.theme.ThemeMode
import io.github.aedev.flow.ui.theme.ThemeVariant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.flowPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "flow_preferences"
)

@Immutable
data class FlowThemePreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val themeVariant: ThemeVariant = ThemeVariant.DARK,
)

class FlowPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_VARIANT = stringPreferencesKey("theme_variant")
    }

    val themeFlow: Flow<FlowThemePreferences> =
        context.flowPreferencesDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(androidx.datastore.preferences.core.emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                val rawMode = prefs[Keys.THEME_MODE]
                val mode = ThemeMode.fromStored(rawMode) ?: ThemeMode.DARK
                val variant = prefs[Keys.THEME_VARIANT]
                    ?.let { raw -> ThemeVariant.entries.firstOrNull { it.name == raw } }
                    ?: ThemeVariant.DARK
                FlowThemePreferences(themeMode = mode, themeVariant = variant)
            }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.flowPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setThemeVariant(variant: ThemeVariant) {
        context.flowPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_VARIANT] = variant.name
        }
    }
}
