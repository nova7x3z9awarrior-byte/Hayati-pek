package io.github.aedev.flow.notification

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.example.FlowApplication
import io.github.aedev.flow.data.local.ChannelSubscription
import io.github.aedev.flow.data.local.SubscriptionRepository
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.data.profile.ProfileWork
import io.github.aedev.flow.data.subscriptions.SubscriptionPlayerLookup
import io.github.aedev.flow.data.subscriptions.fetchSubscriptionPlayerMetadata
import io.github.aedev.flow.data.subscriptions.withCheckLookup
import io.github.aedev.flow.utils.PerformanceDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker that checks for new videos from subscribed channels using lightweight RSS
 * feeds, and seeds whatever it finds into the subscription feed cache.
 */
class SubscriptionCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    private val container by lazy {
        (applicationContext as FlowApplication).appContainer
    }

    companion object {
        const val WORK_NAME = "subscription_check_work_v2"
        private const val LEGACY_WORK_NAME = "subscription_check_work"
        private const val IMMEDIATE_WORK_NAME = "subscription_check_work_now"
        private const val TAG = "SubscriptionCheckWorker"
        private const val CHANNEL_CHUNK_SIZE = 10
        private const val LOOKUP_TIMEOUT_MS = 5_000L

        suspend fun schedulePeriodicCheck(
            context: Context,
            intervalMinutes: Long,
            reschedule: Boolean,
        ) {
            val leftByOther =
                WorkManager
                    .getInstance(context)
                    .getWorkInfosForUniqueWorkFlow(WORK_NAME)
                    .first()
                    .any { !it.state.isFinished && ProfileWork.queuedByOther(context, it.tags) }
            val constraints =
                Constraints
                    .Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            val workRequest =
                PeriodicWorkRequestBuilder<SubscriptionCheckWorker>(
                    intervalMinutes,
                    TimeUnit.MINUTES,
                ).setConstraints(constraints)
                    .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        WorkRequest.MIN_BACKOFF_MILLIS,
                        TimeUnit.MILLISECONDS,
                    ).setInputData(ProfileWork.data(context))
                    .addTag(ProfileWork.tag(context))
                    .build()
            WorkManager.getInstance(context).apply {
                cancelUniqueWork(LEGACY_WORK_NAME)
                enqueueUniquePeriodicWork(
                    WORK_NAME,
                    if (leftByOther) ExistingPeriodicWorkPolicy.REPLACE else periodicWorkPolicy(reschedule),
                    workRequest,
                )
            }
            Log.d(TAG, "Scheduled periodic subscription check every $intervalMinutes minutes")
        }

        fun cancelScheduledChecks(context: Context) {
            WorkManager.getInstance(context).apply {
                cancelUniqueWork(WORK_NAME)
                cancelUniqueWork(LEGACY_WORK_NAME)
            }
            Log.d(TAG, "Cancelled scheduled subscription checks")
        }

        fun runImmediateCheck(context: Context) {
            val workRequest =
                OneTimeWorkRequestBuilder<SubscriptionCheckWorker>()
                    .setConstraints(
                        Constraints
                            .Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build(),
                    ).setInputData(ProfileWork.data(context))
                    .addTag(ProfileWork.tag(context))
                    .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                workRequest,
            )
            Log.d(TAG, "Started immediate subscription check")
        }
    }

    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            if (!ProfileWork.belongsHere(this@SubscriptionCheckWorker)) return@withContext Result.success()
            Log.d(TAG, "Starting subscription check via RSS...")
            val preferences = container.playerPreferences
            val alertsWanted =
                BackgroundCheckScheduler.alertsWanted(
                    preferences.notificationsEnabled.first(),
                    preferences.notifNewVideosEnabled.first(),
                )
            val autoEnabled = preferences.channelAutoDownloadEnabled.first()
            val autoChannels = preferences.autoDownloadChannels.first()
            val autoWanted = BackgroundCheckScheduler.autoDownloadWanted(autoEnabled, autoChannels)
            if (!BackgroundCheckScheduler.subscriptionCheckWanted(alertsWanted, autoWanted)) {
                Log.d(TAG, "New video notifications and automatic downloads are off, skipping subscription check")
                return@withContext Result.success()
            }
            try {
                val plan =
                    SubscriptionCheckPlan(
                        alertsWanted = alertsWanted,
                        announceReelsInFeed = preferences.effectiveSubscriptionShowShorts.first(),
                        notifyShorts = preferences.notifShortsEnabled.first(),
                        notifyScheduled = preferences.notifScheduledEnabled.first(),
                        mutedShorts = preferences.mutedShortsChannels.first(),
                        mutedLive = preferences.mutedLiveChannels.first(),
                        autoDownloadEnabled = autoEnabled,
                        autoChannels = autoChannels,
                        includeShorts = preferences.channelAutoDownloadShorts.first(),
                    )
                val subscriptionRepository = container.subscriptionRepository
                val subscriptions = plan.channelsToPoll(subscriptionRepository.getAllSubscriptions().first())
                if (subscriptions.isEmpty()) {
                    Log.d(TAG, "No subscriptions with notifications or automatic downloads to check")
                    return@withContext Result.success()
                }
                Log.d(TAG, "Checking ${subscriptions.size} subscriptions")
                val newVideos = mutableListOf<CheckedEntry>()
                subscriptions.chunked(CHANNEL_CHUNK_SIZE).forEach { chunk ->
                    coroutineScope {
                        chunk
                            .map { sub -> async { checkChannel(sub, subscriptionRepository) } }
                            .awaitAll()
                            .forEach { newVideos.addAll(it) }
                    }
                }
                val now = System.currentTimeMillis()
                val storedWaiting = preferences.waitingVideos.first()
                newVideos.addAll(waitingEntries(storedWaiting, subscriptions, now))
                val alerts = newVideos.filter(plan::alert)
                val downloads = newVideos.filter(plan::download).distinctBy { it.video.videoId }
                val lookups =
                    lookUpNewVideos(
                        (alerts + downloads).map { it.video }.distinctBy { it.videoId },
                        PerformanceDispatcher.networkIO,
                        ::lookUp,
                    )
                val classified = lookups.videos
                val lookedUp = lookups.found.mapNotNull { (id, lookup) -> lookup.enriched?.let { id to it } }.toMap()
                val streamIds = lookups.found.filterValues { it.isStream }.keys
                val waiting = plan.waiting(alerts, answered = lookups.found.keys, now = now)
                val nowWaiting = waiting.map { WaitingVideo.of(it, now) }
                if (nowWaiting != storedWaiting) preferences.setWaitingVideos(nowWaiting)
                if (waiting.isNotEmpty()) Log.d(TAG, "No answer about ${waiting.size} new video(s), leaving them for the next check")
                foldLookupsIntoFeed(lookedUp.values)
                val (covered, muted) = (alerts - waiting.toSet()).partition { plan.covers(it, isStream = it.video.videoId in streamIds) }
                val alertChannels = covered.associate { it.video.videoId to it.channelId }
                container.notificationRepository.removeVideos(muted.mapTo(HashSet()) { it.video.videoId } - alertChannels.keys)
                val (uniqueVideos, heldVideos) =
                    classified.filter { it.videoId in alertChannels }.partition { plan.announces(it.kind) }
                queueStartAlerts(heldVideos.mapNotNull { plan.startAlert(alertChannels.getValue(it.videoId), it) })
                if (uniqueVideos.isNotEmpty()) {
                    SubscriptionNotifications.showSubscriptionUpdates(
                        applicationContext,
                        uniqueVideos,
                        container.notificationRepository,
                    )
                }
                if (autoWanted) {
                    val kinds = classified.associate { it.videoId to it.kind }
                    val videosToDownload = downloads.mapNotNull { entry ->
                        downloadable(entry, kinds[entry.video.videoId], lookedUp[entry.video.videoId])
                    }
                    container.onChannelAutoDownloads(videosToDownload)
                }
                Log.d(TAG, "Subscription check complete. Found ${newVideos.size} new videos.")
                Result.success()
            } catch (e: Exception) {
                Log.e(TAG, "Error during subscription check", e)
                Result.retry()
            }
        }

    private suspend fun queueStartAlerts(reminders: List<UpcomingReminder>) {
        if (reminders.isEmpty()) return
        val preferences = container.playerPreferences
        val setByUser = preferences.upcomingVideoReminderIds.first()
        reminders.filterNot { it.videoId in setByUser }.forEach { reminder ->
            preferences.saveUpcomingReminder(reminder)
            UpcomingVideoReminderWorker.schedule(applicationContext, reminder)
        }
    }

    private fun downloadable(
        entry: CheckedEntry,
        kind: NewVideoKind?,
        row: Video?,
    ): Video? {
        if (kind == null || !SubscriptionCheckPlan.downloadsKind(kind, lookedUp = row != null) || row == null) {
            Log.d(TAG, "Not downloading ${entry.video.videoId}: $kind, looked up ${row != null}")
            return null
        }
        return row.copy(
            title = row.title.ifBlank { entry.video.videoTitle },
            channelId = row.channelId.ifBlank { entry.channelId },
            channelName = row.channelName.ifBlank { entry.video.channelName },
            thumbnailUrl = row.thumbnailUrl.ifBlank { entry.video.thumbnailUrl.orEmpty() },
            isShort = row.isShort || entry.isShort,
        )
    }

    private suspend fun foldLookupsIntoFeed(found: Collection<Video>) {
        val feed = container.subscriptionFeedRepository
        try {
            feed.updateEnrichedMetadata(found.mapNotNull { row -> feed.cachedVideo(row.id)?.withCheckLookup(row) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not write looked-up metadata to the feed: ${e.message}")
        }
    }

    private suspend fun lookUp(entry: SubscriptionNotifications.NewVideoEntry): SubscriptionPlayerLookup? =
        fetchSubscriptionPlayerMetadata(
            Video(
                id = entry.videoId,
                title = entry.videoTitle,
                channelName = entry.channelName,
                channelId = "",
                thumbnailUrl = entry.thumbnailUrl.orEmpty(),
                duration = 0,
                viewCount = 0,
                uploadDate = "",
                timestamp = 0L,
            ),
            LOOKUP_TIMEOUT_MS,
        )

    private suspend fun checkChannel(
        subscription: ChannelSubscription,
        repository: SubscriptionRepository,
    ): List<CheckedEntry> {
        val feed =
            container.channelRssClient.fetch(subscription.channelId).getOrElse { error ->
                Log.w(TAG, "Failed to check RSS for ${subscription.channelName}: ${error.message}")
                return emptyList()
            }
        val latestVideo = feed.entries.firstOrNull() ?: return emptyList()
        if (subscription.lastVideoId == latestVideo.videoId) return emptyList()
        val linkedReelIds = feed.entries.filter { it.isShort == true }.mapTo(HashSet()) { it.videoId }
        val reelVideoIds =
            if (feed.entries.all { it.isShort != null }) {
                linkedReelIds
            } else {
                linkedReelIds + container.channelReelIndex.reelIds(subscription.channelId).orEmpty()
            }
        container.subscriptionFeedRepository.seedFromNotificationCheck(
            channelId = subscription.channelId,
            channelName = feed.channelName ?: subscription.channelName,
            entries = feed.entries,
            reelVideoIds = reelVideoIds,
        )
        val newEntries = io.github.aedev.flow.data.subscriptions.ChannelRssParser.newEntriesSince(
            feed.entries,
            subscription.lastVideoId,
            subscription.lastCheckTime,
        )
        if (io.github.aedev.flow.data.subscriptions.ChannelRssParser.movesPointer(
                feed.entries,
                subscription.lastVideoId,
                newEntries,
            )
        ) {
            repository.updateChannelLatestVideo(subscription.channelId, latestVideo.videoId)
        }
        if (newEntries.isNotEmpty()) {
            Log.d(TAG, "${newEntries.size} new video(s) for ${subscription.channelName}")
        }
        return newEntries.map { video ->
            CheckedEntry(
                channelId = subscription.channelId,
                belled = subscription.isNotificationEnabled,
                isShort = video.videoId in reelVideoIds,
                video =
                    SubscriptionNotifications.NewVideoEntry(
                        channelName = subscription.channelName,
                        videoTitle = video.title,
                        videoId = video.videoId,
                        thumbnailUrl = video.thumbnailUrl,
                    ),
            )
        }
    }
}
