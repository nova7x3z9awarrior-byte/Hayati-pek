package io.github.aedev.flow.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import io.github.aedev.flow.data.profile.StoreScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal val Context.playerPreferencesDataStore: DataStore<Preferences> by safePreferencesDataStore(
    name = "player_preferences",
    scope = StoreScope.PROFILE_SETTINGS,
)

/**
 * Exact Flow-Tube/Flow PlayerPreferences subset required by FlowNeuroEngine in Part 2.
 * Uses identical DataStore name, scope, keys, and defaults so later parts append directly.
 */
class PlayerPreferences(
    context: Context,
) {
    private val context = context.applicationContext

    object Keys {
        val HOME_TITLE_PHRASES = booleanPreferencesKey("home_title_phrases")
        val HOME_NARROW_TASTE = booleanPreferencesKey("home_narrow_taste")
        val DEEP_FLOW_ACTIVE = booleanPreferencesKey("deep_flow_active")
        val DEEP_FLOW_ACTIVATED_AT = longPreferencesKey("deep_flow_activated_at")
        val DEEP_FLOW_EXPIRE_HOURS = intPreferencesKey("deep_flow_expire_hours")

        internal fun readsWatchedTitles(preferences: Preferences): Boolean =
            preferences[HOME_TITLE_PHRASES] ?: true
    }

    val homeTitlePhrases: Flow<Boolean> =
        context.playerPreferencesDataStore.data.map(Keys::readsWatchedTitles)

    suspend fun setHomeTitlePhrases(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.HOME_TITLE_PHRASES] = enabled
        }
    }

    val homeNarrowTaste: Flow<Boolean> =
        context.playerPreferencesDataStore.data.map { preferences ->
            preferences[Keys.HOME_NARROW_TASTE] ?: false
        }

    suspend fun setHomeNarrowTaste(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.HOME_NARROW_TASTE] = enabled
        }
    }

    suspend fun isDeepFlowCurrentlyActive(): Boolean {
        val prefs = context.playerPreferencesDataStore.data.first()
        val active = prefs[Keys.DEEP_FLOW_ACTIVE] ?: false
        if (!active) return false
        val activatedAt = prefs[Keys.DEEP_FLOW_ACTIVATED_AT] ?: 0L
        val expireHours = prefs[Keys.DEEP_FLOW_EXPIRE_HOURS] ?: 4
        if (expireHours <= 0) return true
        val elapsedMs = System.currentTimeMillis() - activatedAt
        return elapsedMs < expireHours * 3_600_000L
    }
}
