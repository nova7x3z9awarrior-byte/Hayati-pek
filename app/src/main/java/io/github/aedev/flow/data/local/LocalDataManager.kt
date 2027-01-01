package io.github.aedev.flow.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.aedev.flow.data.profile.StoreScope

val Context.dataStore: DataStore<Preferences> by safePreferencesDataStore(
    name = "flow_preferences",
    scope = StoreScope.PROFILE_SETTINGS,
)

class LocalDataManager(
    @Suppress("unused") private val context: Context,
) {
    enum class AutoBackupFrequency { NONE, DAILY, WEEKLY, MONTHLY }

    enum class AutoBackupType { APP_DATA, BRAIN, MASTER }

    companion object {
        private val LAST_UPDATE_CHECK = stringPreferencesKey("last_update_check")
        private val UPDATE_SKIPPED_VERSION = stringPreferencesKey("update_skipped_version")
        private val UPDATE_NOTIFIED_VERSION = stringPreferencesKey("update_notified_version")
        val AUTO_BACKUP_LAST_RUN = longPreferencesKey("auto_backup_last_run")

        internal val DEVICE_KEY_NAMES =
            setOf(
                LAST_UPDATE_CHECK.name,
                UPDATE_SKIPPED_VERSION.name,
                UPDATE_NOTIFIED_VERSION.name,
                AUTO_BACKUP_LAST_RUN.name,
            )
    }
}
