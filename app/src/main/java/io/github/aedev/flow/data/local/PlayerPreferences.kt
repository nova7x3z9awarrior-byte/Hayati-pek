package io.github.aedev.flow.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.aedev.flow.applock.AppLockSettings
import io.github.aedev.flow.applock.DEFAULT_APP_LOCK_DELAY_MINUTES
import io.github.aedev.flow.data.music.podcast.MusicPodcasts
import io.github.aedev.flow.data.profile.StoreScope
import io.github.aedev.flow.notification.UpcomingReminder
import io.github.aedev.flow.notification.WaitingVideo
import io.github.aedev.flow.utils.NetworkState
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
        val DEEP_FLOW_SCROBBLE = booleanPreferencesKey("deep_flow_scrobble")
        val DEEP_FLOW_ON_SEARCH = booleanPreferencesKey("deep_flow_on_search")
        val RECAP_SOURCE = stringPreferencesKey("recap_source")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIF_SHORTS_ENABLED = booleanPreferencesKey("notif_shorts_enabled")
        val NOTIF_SCHEDULED_ENABLED = booleanPreferencesKey("notif_scheduled_enabled")
        val NOTIF_REMINDERS_ENABLED = booleanPreferencesKey("notif_reminders_enabled")
        val NOTIF_GENERAL_ENABLED = booleanPreferencesKey("notif_general_enabled")
        val NOTIF_MUTED_SHORTS_CHANNELS = stringSetPreferencesKey("notif_muted_shorts_channels")
        val NOTIF_MUTED_LIVE_CHANNELS = stringSetPreferencesKey("notif_muted_live_channels")
        val SUBSCRIPTION_SHOW_SHORTS = booleanPreferencesKey("subscription_show_shorts")
        val SUBSCRIPTION_CHECK_INTERVAL_MINUTES = intPreferencesKey("subscription_check_interval_minutes")
        val INBOX_FEED_SINCE = longPreferencesKey("inbox_feed_since")
        val INBOX_SOURCE = stringPreferencesKey("inbox_source")
        val AUTO_DOWNLOAD_CHANNELS = stringSetPreferencesKey("auto_download_channels")
        val UPCOMING_VIDEO_REMINDER_IDS = stringSetPreferencesKey("upcoming_video_reminder_ids")
        val UPCOMING_VIDEO_REMINDERS = stringPreferencesKey("upcoming_video_reminders")
        val NOTIF_WAITING_VIDEOS = stringPreferencesKey("notif_waiting_videos")
        val SUBSCRIPTION_COLLABORATIONS_ENABLED = booleanPreferencesKey("subscription_collaborations_enabled")
        val SUBS_GROUPS_ENABLED = booleanPreferencesKey("subs_groups_enabled")
        val SUBS_HIDDEN_GROUPS = stringSetPreferencesKey("subs_hidden_groups")
        val SUBS_GROUPS_OUT_OF_ALL = stringSetPreferencesKey("subs_groups_out_of_all")
        val SUBS_LAST_REFRESH_TIME = longPreferencesKey("subs_last_refresh_time")
        val SUBS_LAST_REFRESHED_COUNT = intPreferencesKey("subs_last_refreshed_count")
        val MUSIC_PLAYER_BACKGROUND_STYLE = stringPreferencesKey("music_player_background_style")
        val AI_LIST_BLOCK_ENABLED = booleanPreferencesKey("ai_list_block_enabled")
        val AI_LIST_WARN_ENABLED = booleanPreferencesKey("ai_list_warn_enabled")
        val AI_LIST_ALLOWED = stringPreferencesKey("ai_list_allowed")
        val AI_LIST_REPORT_ENABLED = booleanPreferencesKey("ai_list_report_enabled")
        val AI_LIST_REPORT_NAME = stringPreferencesKey("ai_list_report_name")
        val AI_MUSIC_BLOCK_ENABLED = booleanPreferencesKey("ai_music_block_enabled")

        internal fun readsWatchedTitles(preferences: Preferences): Boolean =
            preferences[HOME_TITLE_PHRASES] ?: true
    }

    private object DeviceKeys {
        private val names = mutableSetOf<String>()

        private fun <T> device(key: Preferences.Key<T>): Preferences.Key<T> = key.also { names += it.name }

        val THUMBNAIL_QUALITY_WIFI = device(stringPreferencesKey("thumbnail_quality_wifi"))
        val THUMBNAIL_QUALITY_CELLULAR = device(stringPreferencesKey("thumbnail_quality_cellular"))
        val NOTIF_DOWNLOADS_ENABLED = device(booleanPreferencesKey("notif_downloads_enabled"))
        val NOTIF_UPDATES_ENABLED = device(booleanPreferencesKey("notif_updates_enabled"))
        val UPDATE_PAGE_ON_LAUNCH = device(booleanPreferencesKey("update_page_on_launch"))
        val CHANNEL_AUTO_DOWNLOAD_ENABLED = device(booleanPreferencesKey("channel_auto_download_enabled"))
        val CHANNEL_AUTO_DOWNLOAD_SHORTS = device(booleanPreferencesKey("channel_auto_download_shorts"))
        val ANIMATIONS_IGNORE_SYSTEM = device(booleanPreferencesKey("animations_ignore_system"))
        val LINKED_AUTO_SYNC = device(booleanPreferencesKey("linked_auto_sync"))
        val LINKED_LEFT_OUT = device(stringSetPreferencesKey("linked_left_out"))
        val LINKED_TAKEN_BACK = device(stringSetPreferencesKey("linked_taken_back"))
        val AI_LIST_SOURCE_URL = device(stringPreferencesKey("ai_list_source_url"))
        val AI_LIST_SOURCE_KEY = device(stringPreferencesKey("ai_list_source_key"))

        val allNames: Set<String> get() = names
    }

    val deepFlowActive: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.DEEP_FLOW_ACTIVE] ?: false }

    val deepFlowActivatedAt: Flow<Long> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.DEEP_FLOW_ACTIVATED_AT] ?: 0L }

    val deepFlowExpireHours: Flow<Int> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.DEEP_FLOW_EXPIRE_HOURS] ?: 4 }

    val deepFlowSaveToHistory: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.DEEP_FLOW_SAVE_HISTORY] ?: false }

    suspend fun setDeepFlowSaveToHistory(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.DEEP_FLOW_SAVE_HISTORY] = enabled
        }
    }

    suspend fun setDeepFlowScrobble(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.DEEP_FLOW_SCROBBLE] = enabled
        }
    }

    val deepFlowOnSearch: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.DEEP_FLOW_ON_SEARCH] ?: false }

    suspend fun setDeepFlowOnSearch(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.DEEP_FLOW_ON_SEARCH] = enabled
        }
    }

    suspend fun setDeepFlowActive(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.DEEP_FLOW_ACTIVE] = enabled
            if (enabled) {
                preferences[Keys.DEEP_FLOW_ACTIVATED_AT] = System.currentTimeMillis()
            } else {
                preferences[Keys.DEEP_FLOW_ACTIVATED_AT] = 0L
            }
        }
    }

    suspend fun setDeepFlowExpireHours(hours: Int) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.DEEP_FLOW_EXPIRE_HOURS] = hours
        }
    }

    /** The Everything, Videos or Music tab the recap was last left on. */
    val recapSource: Flow<String?> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.RECAP_SOURCE] }

    suspend fun setRecapSource(source: String) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.RECAP_SOURCE] = source
        }
    }

    /** Whether this device syncs linked devices on its own, or only on Sync now. */
    val linkedAutoSync: Flow<Boolean> =
        context.devicePreferencesDataStore.data
            .map { preferences -> preferences[DeviceKeys.LINKED_AUTO_SYNC] ?: true }

    suspend fun setLinkedAutoSync(enabled: Boolean) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[DeviceKeys.LINKED_AUTO_SYNC] = enabled
        }
    }

    /** The linked-devices collections this device leaves out. */
    val linkedLeftOut: Flow<Set<String>> =
        context.devicePreferencesDataStore.data
            .map { preferences -> preferences[DeviceKeys.LINKED_LEFT_OUT].orEmpty() }

    /** Saves what is left out and what was taken back and still has to catch up, together. */
    suspend fun setLinkedLeftOut(
        collections: Set<String>,
        takenBack: Set<String>,
    ) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[DeviceKeys.LINKED_LEFT_OUT] = collections
            preferences[DeviceKeys.LINKED_TAKEN_BACK] = takenBack
        }
    }

    /** Collections taken back that are still catching up from the links' snapshots. */
    val linkedTakenBack: Flow<Set<String>> =
        context.devicePreferencesDataStore.data
            .map { preferences -> preferences[DeviceKeys.LINKED_TAKEN_BACK].orEmpty() }

    suspend fun clearLinkedTakenBack(caughtUp: Set<String>) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[DeviceKeys.LINKED_TAKEN_BACK] = preferences[DeviceKeys.LINKED_TAKEN_BACK].orEmpty() - caughtUp
        }
    }

    val aiListBlockEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.AI_LIST_BLOCK_ENABLED] ?: false }

    suspend fun setAiListBlockEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.AI_LIST_BLOCK_ENABLED] = enabled
        }
    }

    val aiMusicBlockEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.AI_MUSIC_BLOCK_ENABLED] ?: false }

    suspend fun setAiMusicBlockEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.AI_MUSIC_BLOCK_ENABLED] = enabled
        }
    }

    val aiListWarnEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.AI_LIST_WARN_ENABLED] ?: false }

    suspend fun setAiListWarnEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.AI_LIST_WARN_ENABLED] = enabled
        }
    }

    /** The channels shown despite the AI list, as the JSON its repository writes. */
    val aiListAllowed: Flow<String?> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.AI_LIST_ALLOWED] }

    suspend fun updateAiListAllowed(transform: (String?) -> String) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.AI_LIST_ALLOWED] = transform(preferences[Keys.AI_LIST_ALLOWED])
        }
    }

    /** The custom list source as entered, URL then public key; both null means Flow's own mirror. */
    val aiListSource: Flow<Pair<String?, String?>> =
        context.devicePreferencesDataStore.data
            .map { preferences -> preferences[DeviceKeys.AI_LIST_SOURCE_URL] to preferences[DeviceKeys.AI_LIST_SOURCE_KEY] }
            .distinctUntilChanged()

    suspend fun setAiListSource(
        url: String?,
        key: String?,
    ) {
        context.devicePreferencesDataStore.edit { preferences ->
            if (url.isNullOrBlank()) preferences.remove(DeviceKeys.AI_LIST_SOURCE_URL) else preferences[DeviceKeys.AI_LIST_SOURCE_URL] = url
            if (key.isNullOrBlank()) preferences.remove(DeviceKeys.AI_LIST_SOURCE_KEY) else preferences[DeviceKeys.AI_LIST_SOURCE_KEY] = key
        }
    }

    val aiListReportEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.AI_LIST_REPORT_ENABLED] ?: false }

    suspend fun setAiListReportEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.AI_LIST_REPORT_ENABLED] = enabled
        }
    }

    val aiListReportName: Flow<String> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.AI_LIST_REPORT_NAME].orEmpty() }

    suspend fun setAiListReportName(name: String) {
        context.playerPreferencesDataStore.edit { preferences ->
            if (name.isBlank()) preferences.remove(Keys.AI_LIST_REPORT_NAME) else preferences[Keys.AI_LIST_REPORT_NAME] = name.trim()
        }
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

    val notificationsEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.NOTIFICATIONS_ENABLED] ?: true }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    val notifShortsEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.NOTIF_SHORTS_ENABLED] ?: true }

    suspend fun setNotifShortsEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.NOTIF_SHORTS_ENABLED] = enabled
        }
    }

    val notifScheduledEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.NOTIF_SCHEDULED_ENABLED] ?: true }

    suspend fun setNotifScheduledEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.NOTIF_SCHEDULED_ENABLED] = enabled
        }
    }

    val mutedShortsChannels: Flow<Set<String>> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.NOTIF_MUTED_SHORTS_CHANNELS].orEmpty() }

    suspend fun setChannelShortsMuted(
        channelId: String,
        muted: Boolean,
    ) {
        if (channelId.isBlank()) return
        context.playerPreferencesDataStore.edit { preferences ->
            val current = preferences[Keys.NOTIF_MUTED_SHORTS_CHANNELS].orEmpty()
            preferences[Keys.NOTIF_MUTED_SHORTS_CHANNELS] = if (muted) current + channelId else current - channelId
        }
    }

    val mutedLiveChannels: Flow<Set<String>> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.NOTIF_MUTED_LIVE_CHANNELS].orEmpty() }

    suspend fun setChannelLiveMuted(
        channelId: String,
        muted: Boolean,
    ) {
        if (channelId.isBlank()) return
        context.playerPreferencesDataStore.edit { preferences ->
            val current = preferences[Keys.NOTIF_MUTED_LIVE_CHANNELS].orEmpty()
            preferences[Keys.NOTIF_MUTED_LIVE_CHANNELS] = if (muted) current + channelId else current - channelId
        }
    }

    val notifDownloadsEnabled: Flow<Boolean> =
        context.devicePreferencesDataStore.data
            .map { preferences -> preferences[DeviceKeys.NOTIF_DOWNLOADS_ENABLED] ?: true }

    suspend fun setNotifDownloadsEnabled(enabled: Boolean) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[DeviceKeys.NOTIF_DOWNLOADS_ENABLED] = enabled
        }
    }

    val notifRemindersEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.NOTIF_REMINDERS_ENABLED] ?: true }

    suspend fun setNotifRemindersEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.NOTIF_REMINDERS_ENABLED] = enabled
        }
    }

    val notifUpdatesEnabled: Flow<Boolean> =
        context.devicePreferencesDataStore.data
            .map { preferences -> preferences[DeviceKeys.NOTIF_UPDATES_ENABLED] ?: true }

    suspend fun setNotifUpdatesEnabled(enabled: Boolean) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[DeviceKeys.NOTIF_UPDATES_ENABLED] = enabled
        }
    }

    val updatePageOnLaunch: Flow<Boolean> =
        context.devicePreferencesDataStore.data
            .map { preferences -> preferences[DeviceKeys.UPDATE_PAGE_ON_LAUNCH] ?: true }

    suspend fun setUpdatePageOnLaunch(enabled: Boolean) {
        context.devicePreferencesDataStore.edit { preferences ->
            preferences[DeviceKeys.UPDATE_PAGE_ON_LAUNCH] = enabled
        }
    }

    val notifGeneralEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.NOTIF_GENERAL_ENABLED] ?: true }

    suspend fun setNotifGeneralEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.NOTIF_GENERAL_ENABLED] = enabled
        }
    }

    val subscriptionCheckIntervalMinutes: Flow<Int> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SUBSCRIPTION_CHECK_INTERVAL_MINUTES] ?: 360 }

    suspend fun setSubscriptionCheckIntervalMinutes(minutes: Int) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.SUBSCRIPTION_CHECK_INTERVAL_MINUTES] = minutes
        }
    }

    val subscriptionShowShorts: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SUBSCRIPTION_SHOW_SHORTS] ?: true }

    val effectiveSubscriptionShowShorts: Flow<Boolean> =
        combine(shortsContentEnabled, subscriptionShowShorts) { master, own -> master && own }

    suspend fun setSubscriptionShowShorts(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.SUBSCRIPTION_SHOW_SHORTS] = enabled
        }
    }

    suspend fun inboxFeedSince(initial: Long): Long {
        context.playerPreferencesDataStore.data
            .first()[Keys.INBOX_FEED_SINCE]
            ?.let { return it }
        var since = initial
        context.playerPreferencesDataStore.edit { preferences ->
            since = preferences[Keys.INBOX_FEED_SINCE] ?: initial.also { preferences[Keys.INBOX_FEED_SINCE] = it }
        }
        return since
    }

    val inboxSource: Flow<InboxSource> =
        context.playerPreferencesDataStore.data
            .map { preferences ->
                preferences[Keys.INBOX_SOURCE]
                    ?.let { stored -> InboxSource.entries.firstOrNull { it.name == stored } }
                    ?: InboxSource.ALL
            }.distinctUntilChanged()

    suspend fun setInboxSource(source: InboxSource) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.INBOX_SOURCE] = source.name
        }
    }

    val channelAutoDownloadEnabled: Flow<Boolean> =
        context.devicePreferencesDataStore.data.map { it[DeviceKeys.CHANNEL_AUTO_DOWNLOAD_ENABLED] ?: false }

    val channelAutoDownloadShorts: Flow<Boolean> =
        context.devicePreferencesDataStore.data.map { it[DeviceKeys.CHANNEL_AUTO_DOWNLOAD_SHORTS] ?: false }

    val autoDownloadChannels: Flow<Set<String>> =
        context.playerPreferencesDataStore.data.map { it[Keys.AUTO_DOWNLOAD_CHANNELS].orEmpty() }

    val upcomingVideoReminderIds: Flow<Set<String>> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.UPCOMING_VIDEO_REMINDER_IDS].orEmpty() }

    suspend fun setUpcomingVideoReminder(
        videoId: String,
        enabled: Boolean,
    ) {
        if (videoId.isBlank()) return
        context.playerPreferencesDataStore.edit { preferences ->
            val current = preferences[Keys.UPCOMING_VIDEO_REMINDER_IDS].orEmpty()
            preferences[Keys.UPCOMING_VIDEO_REMINDER_IDS] =
                if (enabled) current + videoId else current - videoId
            if (!enabled) preferences.writeReminders(preferences.readReminders().filterNot { it.videoId == videoId })
        }
    }

    val upcomingReminders: Flow<List<UpcomingReminder>> =
        context.playerPreferencesDataStore.data.map { preferences -> preferences.readReminders() }

    suspend fun saveUpcomingReminder(reminder: UpcomingReminder) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences.writeReminders(preferences.readReminders().filterNot { it.videoId == reminder.videoId } + reminder)
        }
    }

    internal val waitingVideos: Flow<List<WaitingVideo>> =
        context.playerPreferencesDataStore.data.map { preferences ->
            preferences[Keys.NOTIF_WAITING_VIDEOS]
                ?.let { runCatching { MusicPodcastsJson.decodeFromString<List<WaitingVideo>>(it) }.getOrNull() }
                .orEmpty()
        }

    internal suspend fun setWaitingVideos(videos: List<WaitingVideo>) {
        context.playerPreferencesDataStore.edit { preferences ->
            if (videos.isEmpty()) {
                preferences.remove(Keys.NOTIF_WAITING_VIDEOS)
            } else {
                preferences[Keys.NOTIF_WAITING_VIDEOS] = MusicPodcastsJson.encodeToString(videos)
            }
        }
    }

    private fun Preferences.readReminders(): List<UpcomingReminder> =
        this[Keys.UPCOMING_VIDEO_REMINDERS]
            ?.let { runCatching { MusicPodcastsJson.decodeFromString<List<UpcomingReminder>>(it) }.getOrNull() }
            .orEmpty()

    private fun MutablePreferences.writeReminders(reminders: List<UpcomingReminder>) {
        if (reminders.isEmpty()) {
            remove(Keys.UPCOMING_VIDEO_REMINDERS)
        } else {
            this[Keys.UPCOMING_VIDEO_REMINDERS] = MusicPodcastsJson.encodeToString(reminders)
        }
    }

    val thumbnailQualityWifi: Flow<ThumbnailQuality> =
        context.devicePreferencesDataStore.data
            .map { preferences -> ThumbnailQuality.fromName(preferences[DeviceKeys.THUMBNAIL_QUALITY_WIFI]) }

    val thumbnailQualityCellular: Flow<ThumbnailQuality> =
        context.devicePreferencesDataStore.data
            .map { preferences -> ThumbnailQuality.fromName(preferences[DeviceKeys.THUMBNAIL_QUALITY_CELLULAR]) }

    suspend fun currentThumbnailQuality(): ThumbnailQuality =
        ThumbnailQuality.effective(NetworkState.isOnWifi(context), thumbnailQualityWifi.first(), thumbnailQualityCellular.first())

    val deepFlowScrobble: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.DEEP_FLOW_SCROBBLE] ?: false }

    val animationsIgnoreSystem: Flow<Boolean> =
        context.devicePreferencesDataStore.data
            .map { preferences -> preferences[DeviceKeys.ANIMATIONS_IGNORE_SYSTEM] ?: false }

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

    val subscriptionCollaborationsEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SUBSCRIPTION_COLLABORATIONS_ENABLED] ?: true }

    val subscriptionGroupsEnabled: Flow<Boolean> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SUBS_GROUPS_ENABLED] ?: true }

    val subscriptionHiddenGroups: Flow<Set<String>> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SUBS_HIDDEN_GROUPS].orEmpty() }

    val subscriptionGroupsOutOfAll: Flow<Set<String>> =
        context.playerPreferencesDataStore.data
            .map { preferences -> preferences[Keys.SUBS_GROUPS_OUT_OF_ALL].orEmpty() }

    suspend fun setSubscriptionLastRefresh(
        timeMillis: Long,
        count: Int,
    ) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.SUBS_LAST_REFRESH_TIME] = timeMillis
            preferences[Keys.SUBS_LAST_REFRESHED_COUNT] = count
        }
    }

    val musicPlayerBackgroundStyle: Flow<MusicPlayerBackgroundStyle> =
        context.playerPreferencesDataStore.data
            .map { preferences ->
                runCatching {
                    MusicPlayerBackgroundStyle.valueOf(
                        preferences[Keys.MUSIC_PLAYER_BACKGROUND_STYLE]
                            ?: MusicPlayerBackgroundStyle.BLUR_GRADIENT.name,
                    )
                }.getOrDefault(MusicPlayerBackgroundStyle.BLUR_GRADIENT)
            }

    suspend fun setMusicPlayerBackgroundStyle(style: MusicPlayerBackgroundStyle) {
        context.playerPreferencesDataStore.edit { preferences ->
            preferences[Keys.MUSIC_PLAYER_BACKGROUND_STYLE] = style.name
        }
    }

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
            DeviceKeys.allNames + setOf(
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
        val DEVICE_KEY_NAMES: Set<String> get() = DeviceKeys.allNames
    }
}

/** Which followed channels fill the notification inbox. */
enum class InboxSource {
    ALL,
    BELLED,
}

enum class MusicPlainControlColors {
    MONOCHROME,
    APP_THEME,
}

enum class MusicPlayerBackgroundStyle {
    BLUR_GRADIENT,
    BLUR,
    GRADIENT,
    IMMERSIVE,
    DEFAULT,
    COLOR,
    COVER_COLOURS,
    MOVING_COLOURS,
    LIQUID,
    SHAPES,
    BLACK,
}
