package io.github.aedev.flow.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.aedev.flow.applock.AppLockSettings
import io.github.aedev.flow.applock.DEFAULT_APP_LOCK_DELAY_MINUTES
import io.github.aedev.flow.data.music.podcast.MusicPodcasts
import io.github.aedev.flow.data.profile.StoreScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

internal val Context.playerPreferencesDataStore: DataStore<Preferences> by safePreferencesDataStore(
    name = "player_preferences",
    scope = StoreScope.PROFILE_SETTINGS,
)

const val CONTENT_LANGUAGE_FOLLOW_APP = "app"
const val DEFAULT_METERED_WIFI_AS_MOBILE = true
const val DEEP_FLOW_NEVER_EXPIRES_HOURS = 0

enum class HomeFeedColumns(
    val fixedCount: Int?,
) {
    AUTO(null),
    ONE(1),
    TWO(2),
    THREE(3),
}

/** Saved and synced, so they never change: [IGNORE] is "show in seek bar" and [SHOW_TOAST] is "notify". */
enum class SponsorBlockAction {
    SKIP,
    SKIP_ONCE,
    SKIP_BUTTON,
    SHOW_TOAST,
    MUTE,
    IGNORE,
    DISABLED,
    ;

    companion object {
        fun fromString(name: String): SponsorBlockAction = entries.find { it.name == name } ?: SKIP
    }
}

/**
 * Exact Flow-Tube/Flow PlayerPreferences subset required by Parts 2 & 3.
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
        val DEEP_FLOW_SAVE_HISTORY = booleanPreferencesKey("deep_flow_save_history")
        val WATCH_HISTORY_PAUSED = booleanPreferencesKey("watch_history_paused")
        // Return YouTube Dislikes
        val RYTD_ENABLED = booleanPreferencesKey("rytd_enabled")
        val MUSIC_PODCASTS = stringPreferencesKey("music_podcasts")
        val HIDE_MEMBERS_ONLY = booleanPreferencesKey("hide_members_only")
        val SHORTS_CONTENT_ENABLED = booleanPreferencesKey("shorts_content_enabled")
        val HOME_SHORTS_SHELF_ENABLED = booleanPreferencesKey("home_shorts_shelf_enabled")
        val HOME_SUBSCRIPTIONS_ENABLED = booleanPreferencesKey("home_subscriptions_enabled")
        val SHOW_PROFILE_IN_TOP_BAR = booleanPreferencesKey("show_profile_in_top_bar")
        val SETTINGS_IN_PROFILE_MENU = booleanPreferencesKey("settings_in_profile_menu")
        val SHOW_NOTIFICATIONS_IN_TOP_BAR = booleanPreferencesKey("show_notifications_in_top_bar")
        val NOTIF_NEW_VIDEOS_ENABLED = booleanPreferencesKey("notif_new_videos_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_DELAY_MINUTES = intPreferencesKey("app_lock_delay_minutes")
        val APP_LOCK_HIDE_IN_RECENTS = booleanPreferencesKey("app_lock_hide_in_recents")
        val AUTO_BACKUP_FREQUENCY = stringPreferencesKey("auto_backup_frequency")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val AUTO_BACKUP_TYPE = stringPreferencesKey("auto_backup_type")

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

    val watchHistoryPaused: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.WATCH_HISTORY_PAUSED] ?: false }

    suspend fun setWatchHistoryPaused(paused: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.WATCH_HISTORY_PAUSED] = paused
        }
    }

    suspend fun isDeepFlowSaveToHistoryEnabled(): Boolean =
        context.playerPreferencesDataStore.data.first()[Keys.DEEP_FLOW_SAVE_HISTORY] ?: false

    /** Whether a watch may be written to history: paused history and Deep Flow both stop it. */
    suspend fun isWatchHistorySavingBlocked(): Boolean =
        watchHistoryPaused.first() || (isDeepFlowCurrentlyActive() && !isDeepFlowSaveToHistoryEnabled())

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

    // Return YouTube Dislikes
    val rytdEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences ->
                preferences[Keys.RYTD_ENABLED] ?: true
            }

    suspend fun setRytdEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.RYTD_ENABLED] = enabled
        }
    }

    val hideMembersOnly: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.HIDE_MEMBERS_ONLY] ?: false }

    val shortsContentEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SHORTS_CONTENT_ENABLED] ?: true }

    val homeShortsShelfEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.HOME_SHORTS_SHELF_ENABLED] ?: true }

    val effectiveHomeShortsShelfEnabled: Flow<Boolean> =
        combine(shortsContentEnabled, homeShortsShelfEnabled) { master, own -> master && own }

    val homeSubscriptionsEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.HOME_SUBSCRIPTIONS_ENABLED] ?: true }

    val showProfileInTopBar: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SHOW_PROFILE_IN_TOP_BAR] ?: true }

    suspend fun setShowProfileInTopBar(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.SHOW_PROFILE_IN_TOP_BAR] = enabled
        }
    }

    val settingsInProfileMenu: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SETTINGS_IN_PROFILE_MENU] ?: false }

    suspend fun setSettingsInProfileMenu(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.SETTINGS_IN_PROFILE_MENU] = enabled
        }
    }

    val showNotificationsInTopBar: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SHOW_NOTIFICATIONS_IN_TOP_BAR] ?: true }

    suspend fun setShowNotificationsInTopBar(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.SHOW_NOTIFICATIONS_IN_TOP_BAR] = enabled
        }
    }

    val notifNewVideosEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.NOTIF_NEW_VIDEOS_ENABLED] ?: true }

    suspend fun setNotifNewVideosEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.NOTIF_NEW_VIDEOS_ENABLED] = enabled
        }
    }

    val appLockSettings: Flow<AppLockSettings> =
        context.devicePreferencesDataStore.data
            .map { preferences ->
                AppLockSettings(
                    enabled = preferences[Keys.APP_LOCK_ENABLED] ?: false,
                    delayMinutes = preferences[Keys.APP_LOCK_DELAY_MINUTES] ?: DEFAULT_APP_LOCK_DELAY_MINUTES,
                    hideInRecents = preferences[Keys.APP_LOCK_HIDE_IN_RECENTS] ?: false,
                )
            }
            .distinctUntilChanged()

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[Keys.APP_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setAppLockDelayMinutes(minutes: Int) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[Keys.APP_LOCK_DELAY_MINUTES] = minutes
        }
    }

    suspend fun setAppLockHideInRecents(hide: Boolean) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[Keys.APP_LOCK_HIDE_IN_RECENTS] = hide
        }
    }

    val autoBackupFrequency: Flow<LocalDataManager.AutoBackupFrequency> =
        context.devicePreferencesDataStore.data
            .map { preferences ->
                runCatching {
                    LocalDataManager.AutoBackupFrequency.valueOf(
                        preferences[Keys.AUTO_BACKUP_FREQUENCY] ?: LocalDataManager.AutoBackupFrequency.NONE.name,
                    )
                }.getOrDefault(LocalDataManager.AutoBackupFrequency.NONE)
            }

    suspend fun setAutoBackupFrequency(frequency: LocalDataManager.AutoBackupFrequency) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[Keys.AUTO_BACKUP_FREQUENCY] = frequency.name
        }
    }

    val autoBackupFolderUri: Flow<String?> =
        context.devicePreferencesDataStore.data
            .map { preferences -> preferences[Keys.AUTO_BACKUP_FOLDER_URI]?.takeIf { it.isNotBlank() } }

    suspend fun setAutoBackupFolderUri(uri: String?) {
        context.devicePreferencesDataStore.edit { preferences ->
            if (uri != null) {
                preferences[Keys.AUTO_BACKUP_FOLDER_URI] = uri
            } else {
                preferences.remove(Keys.AUTO_BACKUP_FOLDER_URI)
            }
        }
    }

    val autoBackupType: Flow<LocalDataManager.AutoBackupType> =
        context.devicePreferencesDataStore.data
            .map { preferences ->
                runCatching {
                    LocalDataManager.AutoBackupType.valueOf(
                        preferences[Keys.AUTO_BACKUP_TYPE] ?: LocalDataManager.AutoBackupType.APP_DATA.name,
                    )
                }.getOrDefault(LocalDataManager.AutoBackupType.APP_DATA)
            }

    suspend fun setAutoBackupType(type: LocalDataManager.AutoBackupType) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[Keys.AUTO_BACKUP_TYPE] = type.name
        }
    }

    val musicPodcasts: Flow<MusicPodcasts> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences.musicPodcasts() }
            .distinctUntilChanged()

    suspend fun updateMusicPodcasts(change: (MusicPodcasts) -> MusicPodcasts) {
        context.playerPreferencesDataStore.edit { preferences ->
            val current = preferences.musicPodcasts()
            val next = change(current)
            if (next != current) preferences[Keys.MUSIC_PODCASTS] = MusicPodcastsJson.encodeToString(MusicPodcasts.serializer(), next)
        }
    }

    private fun Preferences.musicPodcasts(): MusicPodcasts =
        this[Keys.MUSIC_PODCASTS]?.let { raw ->
            runCatching { MusicPodcastsJson.decodeFromString(MusicPodcasts.serializer(), raw) }.getOrNull()
        } ?: MusicPodcasts()

    suspend fun getExportData(includeDevice: Boolean = true): SettingsBackup {
        val profilePrefs = context.playerPreferencesDataStore.data.first()
        val combined =
            profilePrefs.asMap().mapKeys { (key, _) -> key.name }.let { base ->
                if (includeDevice) {
                    val devicePrefs = context.devicePreferencesDataStore.data.first()
                    base + devicePrefs.asMap().mapKeys { (key, _) -> key.name }
                } else {
                    base
                }
            }
        return settingsBackupOf(combined)
    }

    suspend fun restoreData(
        backup: SettingsBackup,
        ownedElsewhere: Set<String> = emptySet(),
    ) {
        val filtered = backup.filterNames { it !in ownedElsewhere }
        val deviceKeys =
            setOf(
                Keys.APP_LOCK_ENABLED.name,
                Keys.APP_LOCK_DELAY_MINUTES.name,
                Keys.APP_LOCK_HIDE_IN_RECENTS.name,
                Keys.AUTO_BACKUP_FREQUENCY.name,
                Keys.AUTO_BACKUP_FOLDER_URI.name,
                Keys.AUTO_BACKUP_TYPE.name,
            )
        context.playerPreferencesDataStore.edit { prefs ->
            prefs.putAll(filtered.filterNames { it !in deviceKeys })
        }
        context.devicePreferencesDataStore.edit { prefs ->
            prefs.putAll(filtered.filterNames { it in deviceKeys })
        }
    }

    internal companion object {
        val MusicPodcastsJson = Json { ignoreUnknownKeys = true }
        val DEVICE_KEY_NAMES: Set<String> = emptySet()
    }
}
