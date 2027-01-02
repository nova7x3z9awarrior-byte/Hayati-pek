package io.github.aedev.flow.data.profile

import android.content.Context
import io.github.aedev.flow.data.local.LocalDataManager
import io.github.aedev.flow.data.local.PlayerPreferences
import io.github.aedev.flow.notification.UpcomingReminder
import io.github.aedev.flow.notification.UpcomingVideoReminderWorker
import io.github.aedev.flow.notification.WellbeingAlarms
import kotlinx.coroutines.flow.first

/** Queues again, once per process, the work a switch cancelled for the profile this process runs as. */
class ProfileWorkReconciler
    constructor(
        private val context: Context,
        private val preferences: PlayerPreferences,
        private val settings: LocalDataManager,
        private val hasPendingScrobbles: suspend () -> Boolean = { false },
        private val enqueueScrobble: () -> Unit = {},
    ) {
        suspend fun reconcile() {
            val (keep, drop) = remindersToRestore(preferences.upcomingReminders.first(), System.currentTimeMillis())
            keep.forEach { UpcomingVideoReminderWorker.restore(context, it) }
            drop.forEach { preferences.setUpcomingVideoReminder(it.videoId, enabled = false) }
            if (hasPendingScrobbles()) {
                enqueueScrobble()
            }
            WellbeingAlarms.arm(context, settings)
        }

        companion object {
            /** A premiere this long past its start is over; a reminder for it would only arrive late. */
            private const val STALE_AFTER_MS = 6 * 60 * 60 * 1000L

            internal fun remindersToRestore(
                reminders: List<UpcomingReminder>,
                nowMs: Long,
            ): Pair<List<UpcomingReminder>, List<UpcomingReminder>> = reminders.partition { it.releaseTimeMs >= nowMs - STALE_AFTER_MS }
        }
    }
