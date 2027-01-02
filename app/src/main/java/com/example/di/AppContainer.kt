package com.example.di

import android.content.Context
import com.example.BuildConfig
import com.example.data.preferences.FlowPreferences
import io.github.aedev.flow.applock.AppLock
import io.github.aedev.flow.data.backup.BackupCoordinator
import io.github.aedev.flow.data.backup.SpotifyPlaylistImporter
import io.github.aedev.flow.data.contentfilter.MembersOnlyFilter
import io.github.aedev.flow.data.engagement.HiddenContentStore
import io.github.aedev.flow.data.feed.FeedPrefetchQueue
import io.github.aedev.flow.data.innertube.RssSubscriptionService
import io.github.aedev.flow.data.local.AppDatabase
import io.github.aedev.flow.data.local.AppFontPreferences
import io.github.aedev.flow.data.local.BackupRepository
import io.github.aedev.flow.data.local.HomeFeedCacheRepository
import io.github.aedev.flow.data.local.LikedVideosRepository
import io.github.aedev.flow.data.local.LocalDataManager
import io.github.aedev.flow.data.local.NotificationRepository
import io.github.aedev.flow.data.local.PlayerPreferences
import io.github.aedev.flow.data.local.PlaylistCoverStore
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.local.PrivacyGate
import io.github.aedev.flow.data.local.SearchHistoryRepository
import io.github.aedev.flow.data.local.SubscriptionRepository
import io.github.aedev.flow.data.local.ViewHistory
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.data.paging.ChannelSearch
import io.github.aedev.flow.data.playlist.PlaylistTransfer
import io.github.aedev.flow.data.profile.ActiveProfile
import io.github.aedev.flow.data.profile.AppProfileSwitchSteps
import io.github.aedev.flow.data.profile.PendingWatchLater
import io.github.aedev.flow.data.profile.PostSwitchWork
import io.github.aedev.flow.data.profile.ProfileRegistry
import io.github.aedev.flow.data.profile.ProfileRepository
import io.github.aedev.flow.data.profile.ProfileSwitchSteps
import io.github.aedev.flow.data.profile.ProfileSwitcher
import io.github.aedev.flow.data.profile.ProfileWorkReconciler
import io.github.aedev.flow.data.profile.ShutdownSteps
import io.github.aedev.flow.data.profile.SwitchRefusal
import io.github.aedev.flow.data.recommendation.music.graph.MusicGraphStore
import io.github.aedev.flow.data.stats.RecapReadiness
import io.github.aedev.flow.platform.shortcuts.ProfileShortcuts
import io.github.aedev.flow.player.EnhancedMusicPlayerManager
import io.github.aedev.flow.player.EnhancedPlayerManager
import io.github.aedev.flow.player.GlobalPlayerState
import io.github.aedev.flow.data.recommendation.BlockedChannelNameStore
import io.github.aedev.flow.data.recommendation.BlockedChannelNames
import io.github.aedev.flow.data.recommendation.ChannelMemoryRepository
import io.github.aedev.flow.data.recommendation.FlowNeuroEngine
import io.github.aedev.flow.data.recommendation.NeighbourChannelsRepository
import io.github.aedev.flow.data.recommendation.NeuroNeighbourStore
import io.github.aedev.flow.data.recommendation.OnboardingCompleter
import io.github.aedev.flow.data.recommendation.music.MusicStatsStorage
import io.github.aedev.flow.data.repository.ChannelAvatarRepository
import io.github.aedev.flow.data.repository.DeArrowRepository
import io.github.aedev.flow.data.repository.LiveChatRepository
import io.github.aedev.flow.data.repository.OriginalTitleRepository
import io.github.aedev.flow.data.repository.SponsorBlockRepository
import io.github.aedev.flow.data.repository.WatchVideosLists
import io.github.aedev.flow.data.repository.YouTubePlaylistRepository
import io.github.aedev.flow.data.repository.YouTubeRepository
import io.github.aedev.flow.data.search.SearchSuggestionsRepository
import io.github.aedev.flow.data.shorts.ChannelReelIndex
import io.github.aedev.flow.data.stats.LinkedWatchTime
import io.github.aedev.flow.data.stats.RecapImageResolver
import io.github.aedev.flow.data.stats.VideoStatsRecorder
import io.github.aedev.flow.data.subscriptions.ChannelCollabIndex
import io.github.aedev.flow.data.subscriptions.ChannelRssClient
import io.github.aedev.flow.data.subscriptions.ChannelUploadsClient
import io.github.aedev.flow.data.subscriptions.SubscriptionFeedRepository
import io.github.aedev.flow.data.subscriptions.SubscriptionLengthTopUp
import io.github.aedev.flow.data.update.AppRelease
import io.github.aedev.flow.data.wellbeing.DailyLimitStore
import io.github.aedev.flow.network.AppProxyManager
import io.github.aedev.flow.network.ImageRequestLog
import io.github.aedev.flow.network.SharedConnectionPool
import io.github.aedev.flow.network.VpnStateMonitor
import io.github.aedev.flow.notification.BreakReminderTimer
import io.github.aedev.flow.notification.DailyLimitGuard
import io.github.aedev.flow.notification.SubscriptionInbox
import io.github.aedev.flow.ui.screens.home.HomeFeedSources
import io.github.aedev.flow.ui.screens.home.HomeLaneYieldRecorder
import io.github.aedev.flow.data.audio.eq.EqStateStore
import io.github.aedev.flow.data.audio.eq.EqualizerRepository
import io.github.aedev.flow.data.contentfilter.aislist.AiHideTally
import io.github.aedev.flow.data.contentfilter.aislist.AiListRepository
import io.github.aedev.flow.data.music.artwork.ArtworkChoiceStore
import io.github.aedev.flow.data.playlist.PlaylistTrackDetails
import io.github.aedev.flow.data.profile.ProfileSlices
import io.github.aedev.flow.data.recommendation.music.FavouriteArtistsStore
import io.github.aedev.flow.data.recommendation.music.MusicBrainBackfill
import io.github.aedev.flow.data.recommendation.music.MusicBrainEngine
import io.github.aedev.flow.sync.SyncManager
import io.github.aedev.flow.sync.apply.BrainSyncAccess
import io.github.aedev.flow.sync.apply.SyncApplier
import io.github.aedev.flow.sync.apply.SyncChangeLedgerStore
import io.github.aedev.flow.sync.apply.SyncChangeTracker
import io.github.aedev.flow.sync.apply.SyncDataAccess
import io.github.aedev.flow.sync.identity.DeviceIdentity
import io.github.aedev.flow.sync.merge.BrainCrdtStore
import io.github.aedev.flow.sync.merge.MusicBrainCrdtStore
import io.github.aedev.flow.sync2.changes.LocalChanges
import io.github.aedev.flow.sync2.changes.TableChanges
import io.github.aedev.flow.sync2.data.KeptBatches
import io.github.aedev.flow.sync2.data.LinkedDatabase
import io.github.aedev.flow.sync2.data.LinkedDatabaseProvider
import io.github.aedev.flow.sync2.device.DeviceKeys
import io.github.aedev.flow.sync2.device.StoreCredentials
import io.github.aedev.flow.sync2.lan.LanMet
import io.github.aedev.flow.sync2.lan.LanSync
import io.github.aedev.flow.sync2.live.Handoff
import io.github.aedev.flow.sync2.live.LiveChannel
import io.github.aedev.flow.sync2.live.LiveConsent
import io.github.aedev.flow.sync2.live.LiveDevices
import io.github.aedev.flow.sync2.live.LocalPlayback
import io.github.aedev.flow.sync2.live.NowPlaying
import io.github.aedev.flow.sync2.live.RemoteChoice
import io.github.aedev.flow.sync2.live.RemoteDriver
import io.github.aedev.flow.sync2.live.TrackDetails
import io.github.aedev.flow.sync2.service.AutoSync
import io.github.aedev.flow.sync2.service.LeftOut
import io.github.aedev.flow.sync2.service.LinkedActions
import io.github.aedev.flow.sync2.service.LinkedForeground
import io.github.aedev.flow.sync2.service.LinkedLive
import io.github.aedev.flow.sync2.service.LinkedProfiles
import io.github.aedev.flow.sync2.service.LinkedPush
import io.github.aedev.flow.sync2.service.LinkedReset
import io.github.aedev.flow.sync2.service.LinkedSync
import io.github.aedev.flow.sync2.service.SyncIndicator
import io.github.aedev.flow.sync2.store.LocalStore
import io.github.aedev.flow.ui.utils.AppMotionScale
import io.github.aedev.flow.widget.core.WidgetEntryPoint
import io.github.aedev.flow.widget.core.refresh.WidgetContentSync
import io.github.aedev.flow.widget.downloads.DownloadsSource
import io.github.aedev.flow.widget.nowplaying.NowPlayingWidgetPublisher
import io.github.aedev.flow.widget.onrepeat.OnRepeatSource
import io.github.aedev.flow.widget.playlist.PlaylistWidgetSource
import io.github.aedev.flow.widget.recent.RecentlyPlayedSource
import io.github.aedev.flow.widget.week.WeekSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.Cache
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Lightweight manual dependency injection container for Flow.
 * All heavy components (Room v36, OkHttp/Ktor clients, FlowNeuroEngine, API repos) initialize lazily on first use.
 */
interface AppContainer : WidgetEntryPoint {
    val flowPreferences: FlowPreferences
    val playerPreferences: PlayerPreferences
    val deviceDatabase: AppDatabase
    val profileDatabase: AppDatabase
    val profileRegistry: ProfileRegistry
    val flowNeuroEngine: FlowNeuroEngine

    // Network layer (matching Flow-Tube/Flow NetworkModule)
    val networkIoDispatcher: CoroutineDispatcher
    val okHttpClient: OkHttpClient
    val imageOkHttpClient: OkHttpClient
    val metadataOkHttpClient: OkHttpClient
    val vpnStateMonitor: VpnStateMonitor

    // Local history / likes / subscriptions
    val viewHistory: ViewHistory
    val likedVideosRepository: LikedVideosRepository
    val subscriptionRepository: SubscriptionRepository

    // Content extraction & API repositories
    val youTubeRepository: YouTubeRepository
    val youTubePlaylistRepository: YouTubePlaylistRepository
    val watchVideosLists: WatchVideosLists
    val liveChatRepository: LiveChatRepository
    val sponsorBlockRepository: SponsorBlockRepository
    val deArrowRepository: DeArrowRepository
    val originalTitleRepository: OriginalTitleRepository
    val channelAvatarRepository: ChannelAvatarRepository

    // RSS & channel uploads
    val channelRssClient: ChannelRssClient
    val channelUploadsClient: ChannelUploadsClient
    val channelReelIndex: ChannelReelIndex
    val rssSubscriptionService: RssSubscriptionService

    // Deferred Part 2 recommendation repositories
    val blockedChannelNames: BlockedChannelNames
    val neighbourChannelsRepository: NeighbourChannelsRepository
    val channelMemoryRepository: ChannelMemoryRepository

    // Part 4: Home feed, Explore/Categories, Search, and Playlist stores
    val applicationScope: CoroutineScope
    val playlistCoverStore: PlaylistCoverStore
    val playlistRepository: PlaylistRepository
    val homeFeedCacheRepository: HomeFeedCacheRepository
    val searchHistoryRepository: SearchHistoryRepository
    val searchSuggestionsRepository: SearchSuggestionsRepository
    val hiddenContentStore: HiddenContentStore
    val feedPrefetchQueue: FeedPrefetchQueue
    val membersOnlyFilter: MembersOnlyFilter
    val homeFeedSources: HomeFeedSources
    val homeLaneYieldRecorder: HomeLaneYieldRecorder

    // Part 5 (First Half): Settings, appearance, fonts & profiles
    val localDataManager: LocalDataManager
    val appFontPreferences: AppFontPreferences
    val profileRepository: ProfileRepository
    val profileSwitcher: ProfileSwitcher
    val pendingWatchLater: PendingWatchLater

    // Part 5 (Second Half): Backup/Importers, Onboarding & Security/App Lock
    val appLock: AppLock
    val backupRepository: BackupRepository
    val spotifyPlaylistImporter: SpotifyPlaylistImporter
    val backupCoordinator: BackupCoordinator
    val channelSearch: ChannelSearch
    val onboardingCompleter: OnboardingCompleter

    // Part 6 (First Half): Notifications, Digital Wellbeing & Jetpack Glance Widgets
    val notificationRepository: NotificationRepository
    val privacyGate: PrivacyGate
    val subscriptionInbox: SubscriptionInbox
    val channelCollabIndex: ChannelCollabIndex
    val subscriptionFeedRepository: SubscriptionFeedRepository
    val dailyLimitStore: DailyLimitStore
    val dailyLimitGuard: DailyLimitGuard
    val breakReminderTimer: BreakReminderTimer
    val videoStatsRecorder: VideoStatsRecorder
    val musicStatsProvider: suspend () -> MusicStatsStorage.SerializableStats
    val linkedWatchTime: LinkedWatchTime
    val recapImageResolver: RecapImageResolver
    val nowPlayingWidgetPublisher: NowPlayingWidgetPublisher
    val appMotionScale: AppMotionScale
    val checkAppUpdateRelease: suspend () -> AppRelease?
    val onChannelAutoDownloads: suspend (List<Video>) -> Unit

    // Device Sync (Part 1): Database & data layer (one copy per device)
    val linkedStoreDir: File
    val linkedDatabase: LinkedDatabase
    val keptBatches: KeptBatches

    // Device Sync (Part 2): Engine, Pairing, LAN, Live, Services & UI
    val localStore: LocalStore
    val deviceIdentity: DeviceIdentity
    val deviceKeys: DeviceKeys
    val storeCredentials: StoreCredentials
    val syncChangeLedgerStore: SyncChangeLedgerStore
    val syncManager: SyncManager
    val linkedSync: LinkedSync
    val lanSync: LanSync
    val linkedReset: LinkedReset
    val linkedActions: LinkedActions
    val linkedProfiles: LinkedProfiles
    val linkedLive: LinkedLive
    val linkedForeground: LinkedForeground
    val linkedPush: LinkedPush
    val autoSync: AutoSync
    val leftOut: LeftOut
    val syncIndicator: SyncIndicator
    val liveChannel: LiveChannel
    val liveConsent: LiveConsent
    val liveDevices: LiveDevices
    val nowPlaying: NowPlaying
    val handoff: Handoff
    val remoteDriver: RemoteDriver
    val aiListRepository: AiListRepository
    val musicBrainEngine: MusicBrainEngine
    val musicGraphStore: MusicGraphStore
    val profileSlices: ProfileSlices
    val profileShortcuts: ProfileShortcuts
    val profileWorkReconciler: ProfileWorkReconciler
    val postSwitchWork: PostSwitchWork
    val playlistTransfer: PlaylistTransfer
    val playlistTrackDetails: PlaylistTrackDetails
    val recapReadiness: RecapReadiness
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    override val applicationScope: CoroutineScope by lazy {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    override val flowPreferences: FlowPreferences by lazy {
        FlowPreferences(appContext)
    }

    override val playerPreferences: PlayerPreferences by lazy {
        PlayerPreferences(appContext)
    }

    override val deviceDatabase: AppDatabase by lazy {
        AppDatabase.device(appContext)
    }

    override val profileDatabase: AppDatabase by lazy {
        AppDatabase.profile(appContext)
    }

    override val profileRegistry: ProfileRegistry by lazy {
        ActiveProfile.registry(appContext)
    }

    override val flowNeuroEngine: FlowNeuroEngine by lazy {
        FlowNeuroEngine(appContext)
    }

    override val networkIoDispatcher: CoroutineDispatcher by lazy {
        Dispatchers.IO.limitedParallelism(MAX_REQUESTS_TOTAL)
    }

    override val okHttpClient: OkHttpClient by lazy {
        val cache = Cache(File(appContext.cacheDir, "http_cache"), CACHE_SIZE_BYTES)
        val dispatcher = Dispatcher().apply {
            maxRequests = MAX_REQUESTS_TOTAL
            maxRequestsPerHost = MAX_REQUESTS_PER_HOST
        }
        AppProxyManager.buildLive(
            OkHttpClient.Builder()
                .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
                .connectionPool(SharedConnectionPool.pool)
                .dispatcher(dispatcher)
                .cache(cache)
                .connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
                .writeTimeout(WRITE_TIMEOUT_S, TimeUnit.SECONDS)
                .callTimeout(CALL_TIMEOUT_S, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true),
        )
    }

    override val imageOkHttpClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .cache(null)
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = IMAGE_MAX_REQUESTS
                    maxRequestsPerHost = IMAGE_MAX_REQUESTS_PER_HOST
                },
            )
            .apply { if (BuildConfig.DEBUG) addInterceptor(ImageRequestLog) }
            .build()
    }

    override val metadataOkHttpClient: OkHttpClient by lazy {
        AppProxyManager.buildLive(
            OkHttpClient.Builder()
                .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
                .connectionPool(SharedConnectionPool.pool)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true),
        )
    }

    override val vpnStateMonitor: VpnStateMonitor by lazy {
        VpnStateMonitor(appContext)
    }

    override val viewHistory: ViewHistory by lazy {
        ViewHistory.getInstance(appContext)
    }

    override val likedVideosRepository: LikedVideosRepository by lazy {
        LikedVideosRepository.getInstance(appContext)
    }

    override val subscriptionRepository: SubscriptionRepository by lazy {
        SubscriptionRepository.getInstance(appContext)
    }

    override val youTubeRepository: YouTubeRepository by lazy {
        YouTubeRepository(playerPreferences)
    }

    override val youTubePlaylistRepository: YouTubePlaylistRepository by lazy {
        YouTubePlaylistRepository(appContext)
    }

    override val watchVideosLists: WatchVideosLists by lazy {
        WatchVideosLists(metadataOkHttpClient)
    }

    override val liveChatRepository: LiveChatRepository by lazy {
        LiveChatRepository(youTubeRepository)
    }

    override val sponsorBlockRepository: SponsorBlockRepository by lazy {
        SponsorBlockRepository()
    }

    override val deArrowRepository: DeArrowRepository by lazy {
        DeArrowRepository(okHttpClient, networkIoDispatcher)
    }

    override val originalTitleRepository: OriginalTitleRepository by lazy {
        OriginalTitleRepository(okHttpClient, networkIoDispatcher)
    }

    override val channelAvatarRepository: ChannelAvatarRepository by lazy {
        ChannelAvatarRepository(
            homeFeedCacheDao = profileDatabase.homeFeedCacheDao(),
            videoDao = profileDatabase.videoDao(),
            networkDispatcher = networkIoDispatcher,
        )
    }

    override val channelRssClient: ChannelRssClient by lazy {
        ChannelRssClient()
    }

    override val channelUploadsClient: ChannelUploadsClient by lazy {
        ChannelUploadsClient()
    }

    override val channelReelIndex: ChannelReelIndex by lazy {
        ChannelReelIndex()
    }

    override val rssSubscriptionService: RssSubscriptionService by lazy {
        RssSubscriptionService(
            rssClient = channelRssClient,
            channelReelIndex = channelReelIndex,
            channelUploads = channelUploadsClient,
        )
    }

    override val blockedChannelNames: BlockedChannelNames by lazy {
        BlockedChannelNames(
            store = BlockedChannelNameStore(appContext),
            subscriptions = subscriptionRepository,
            videoDao = profileDatabase.videoDao(),
            cacheDao = profileDatabase.cacheDao(),
            rss = channelRssClient,
        )
    }

    override val neighbourChannelsRepository: NeighbourChannelsRepository by lazy {
        NeighbourChannelsRepository(
            store = NeuroNeighbourStore(appContext),
            uploadsClient = channelUploadsClient,
        )
    }

    override val channelMemoryRepository: ChannelMemoryRepository by lazy {
        ChannelMemoryRepository(
            viewHistory = viewHistory,
            likedVideos = likedVideosRepository,
            subscriptions = subscriptionRepository,
            uploadsClient = channelUploadsClient,
        )
    }

    override val playlistCoverStore: PlaylistCoverStore by lazy {
        PlaylistCoverStore(appContext)
    }

    override val playlistRepository: PlaylistRepository by lazy {
        PlaylistRepository(
            playlistDao = profileDatabase.playlistDao(),
            videoDao = profileDatabase.videoDao(),
            covers = playlistCoverStore,
        )
    }

    override val homeFeedCacheRepository: HomeFeedCacheRepository by lazy {
        HomeFeedCacheRepository(appContext)
    }

    override val searchHistoryRepository: SearchHistoryRepository by lazy {
        SearchHistoryRepository(appContext)
    }

    override val searchSuggestionsRepository: SearchSuggestionsRepository by lazy {
        SearchSuggestionsRepository()
    }

    override val hiddenContentStore: HiddenContentStore by lazy {
        HiddenContentStore(applicationScope)
    }

    override val feedPrefetchQueue: FeedPrefetchQueue by lazy {
        FeedPrefetchQueue(
            prefetchAheadItemCount = HOME_PREFETCH_AHEAD_ITEMS,
            triggerRemainingItems = HOME_PREFETCH_TRIGGER_ITEMS,
        )
    }

    override val membersOnlyFilter: MembersOnlyFilter by lazy {
        MembersOnlyFilter(playerPreferences, applicationScope)
    }

    override val homeFeedSources: HomeFeedSources by lazy {
        HomeFeedSources(
            repository = youTubeRepository,
            homeFeedCache = homeFeedCacheRepository,
            viewHistory = viewHistory,
            likedVideosRepository = likedVideosRepository,
            playlistRepository = playlistRepository,
            neuroEngine = flowNeuroEngine,
            lateScope = applicationScope,
        )
    }

    override val homeLaneYieldRecorder: HomeLaneYieldRecorder by lazy {
        HomeLaneYieldRecorder(
            store = NeuroNeighbourStore(appContext),
            playerPreferences = playerPreferences,
        )
    }

    override val localDataManager: LocalDataManager by lazy {
        LocalDataManager(appContext)
    }

    override val appFontPreferences: AppFontPreferences by lazy {
        AppFontPreferences(appContext)
    }

    override val profileRepository: ProfileRepository by lazy {
        ProfileRepository(
            context = appContext,
            writeSeed = { id, parts -> profileSlices.writeSeed(id, parts) },
        )
    }

    override val profileShortcuts: ProfileShortcuts by lazy {
        ProfileShortcuts(appContext, profileRepository)
    }

    override val profileWorkReconciler: ProfileWorkReconciler by lazy {
        ProfileWorkReconciler(
            context = appContext,
            preferences = playerPreferences,
            settings = localDataManager,
        )
    }

    override val postSwitchWork: PostSwitchWork by lazy {
        PostSwitchWork(appContext, widgetContentSyncInstance)
    }

    override val playlistTransfer: PlaylistTransfer by lazy {
        PlaylistTransfer(
            context = appContext,
            playlists = playlistRepository,
            likes = likedVideosRepository,
        )
    }

    override val profileSwitcher: ProfileSwitcher by lazy {
        val shutdown = object : ShutdownSteps {
            override fun finishOpenSessions() = Unit
            override suspend fun saveQueue() = Unit
            override suspend fun stopPlayback() {
                EnhancedMusicPlayerManager.pause()
                EnhancedPlayerManager.getInstance().stop()
                GlobalPlayerState.hideMiniPlayer()
            }
            override suspend fun awaitWrites() = Unit
        }
        ProfileSwitcher(
            steps = AppProfileSwitchSteps(
                context = appContext,
                shutdown = shutdown,
                slices = { profileSlices },
            ),
        )
    }

    override val pendingWatchLater: PendingWatchLater by lazy {
        PendingWatchLater(
            context = appContext,
            playlists = { playlistRepository },
        )
    }

    override val appLock: AppLock by lazy {
        AppLock(
            context = appContext,
            preferences = playerPreferences,
            scope = applicationScope,
        )
    }

    override val backupRepository: BackupRepository by lazy {
        BackupRepository(context = appContext)
    }

    override val spotifyPlaylistImporter: SpotifyPlaylistImporter by lazy {
        SpotifyPlaylistImporter(
            context = appContext,
            playlists = playlistRepository,
        )
    }

    override val backupCoordinator: BackupCoordinator by lazy {
        BackupCoordinator(
            context = appContext,
            repository = backupRepository,
            localDataManager = localDataManager,
            spotifyImporter = spotifyPlaylistImporter,
        )
    }

    override val channelSearch: ChannelSearch by lazy {
        ChannelSearch()
    }

    override val onboardingCompleter: OnboardingCompleter by lazy {
        OnboardingCompleter(
            context = appContext,
        )
    }

    // ===== Part 6 (First Half): Notifications, Wellbeing, Stats & Widgets =====

    override val notificationRepository: NotificationRepository by lazy {
        NotificationRepository(profileDatabase.notificationDao())
    }

    override val privacyGate: PrivacyGate by lazy {
        PrivacyGate(playerPreferences)
    }

    override val subscriptionInbox: SubscriptionInbox by lazy {
        SubscriptionInbox(
            inbox = notificationRepository,
            preferences = playerPreferences,
            subscriptions = subscriptionRepository,
        )
    }

    override val channelCollabIndex: ChannelCollabIndex by lazy {
        ChannelCollabIndex()
    }

    override val subscriptionFeedRepository: SubscriptionFeedRepository by lazy {
        SubscriptionFeedRepository(
            subscriptionRepository = subscriptionRepository,
            rssSubscriptionService = rssSubscriptionService,
            cacheDao = profileDatabase.cacheDao(),
            database = profileDatabase,
            playerPreferences = playerPreferences,
            collabIndex = channelCollabIndex,
            subscriptionGroupDao = profileDatabase.subscriptionGroupDao(),
            inbox = subscriptionInbox,
            lengthTopUp = SubscriptionLengthTopUp(channelUploadsClient),
        )
    }

    override val dailyLimitStore: DailyLimitStore by lazy {
        DailyLimitStore(appContext)
    }

    override val dailyLimitGuard: DailyLimitGuard by lazy {
        DailyLimitGuard(
            context = appContext,
            store = dailyLimitStore,
            scope = applicationScope,
        )
    }

    override val breakReminderTimer: BreakReminderTimer by lazy {
        BreakReminderTimer(
            context = appContext,
            settings = localDataManager,
            scope = applicationScope,
        )
    }

    override val videoStatsRecorder: VideoStatsRecorder by lazy {
        VideoStatsRecorder(
            appContext = appContext,
            watchHistoryDao = profileDatabase.watchHistoryDao(),
            privacyGate = privacyGate,
        )
    }

    override val musicStatsProvider: suspend () -> MusicStatsStorage.SerializableStats by lazy {
        { musicBrainEngine.listeningStats() }
    }

    override val linkedWatchTime: LinkedWatchTime by lazy {
        LinkedWatchTime(
            appContext = appContext,
            videoStats = videoStatsRecorder,
            musicStatsProvider = musicStatsProvider,
        )
    }

    override val recapImageResolver: RecapImageResolver by lazy {
        RecapImageResolver(
            context = appContext,
            subscriptions = subscriptionRepository,
            repository = youTubeRepository,
            networkDispatcher = networkIoDispatcher,
            artistArtworkProvider = { musicBrainEngine.artistArtwork() },
        )
    }

    override val recapReadiness: RecapReadiness by lazy {
        RecapReadiness(appContext, videoStatsRecorder, musicBrainEngine)
    }

    private val recentlyPlayedSourceInstance: RecentlyPlayedSource by lazy {
        RecentlyPlayedSource(viewHistory)
    }

    private val downloadsSourceInstance: DownloadsSource by lazy {
        DownloadsSource(deviceDatabase.downloadDao())
    }

    private val onRepeatSourceInstance: OnRepeatSource by lazy {
        OnRepeatSource()
    }

    private val playlistWidgetSourceInstance: PlaylistWidgetSource by lazy {
        PlaylistWidgetSource(
            context = appContext,
            playlists = playlistRepository,
            remotePlaylists = youTubePlaylistRepository,
        )
    }

    private val weekSourceInstance: WeekSource by lazy {
        WeekSource(
            videoStats = videoStatsRecorder,
            images = recapImageResolver,
            musicStatsProvider = musicStatsProvider,
        )
    }

    private val widgetContentSyncInstance: WidgetContentSync by lazy {
        WidgetContentSync(
            context = appContext,
            recentlyPlayed = recentlyPlayedSourceInstance,
            downloads = downloadsSourceInstance,
            onRepeat = onRepeatSourceInstance,
            playlists = playlistWidgetSourceInstance,
            week = weekSourceInstance,
        )
    }

    override fun recentlyPlayedSource(): RecentlyPlayedSource = recentlyPlayedSourceInstance

    override fun downloadsSource(): DownloadsSource = downloadsSourceInstance

    override fun onRepeatSource(): OnRepeatSource = onRepeatSourceInstance

    override fun playlistWidgetSource(): PlaylistWidgetSource = playlistWidgetSourceInstance

    override fun weekSource(): WeekSource = weekSourceInstance

    override fun widgetContentSync(): WidgetContentSync = widgetContentSyncInstance

    override val nowPlayingWidgetPublisher: NowPlayingWidgetPublisher by lazy {
        NowPlayingWidgetPublisher(context = appContext)
    }

    override val appMotionScale: AppMotionScale by lazy {
        AppMotionScale(preferences = playerPreferences)
    }

    override val checkAppUpdateRelease: suspend () -> AppRelease? = { null }

    override val onChannelAutoDownloads: suspend (List<Video>) -> Unit = { }

    // ===== Device Sync (Part 1): Database & data layer =====

    override val linkedStoreDir: File by lazy {
        LinkedDatabaseProvider.store(appContext)
    }

    override val linkedDatabase: LinkedDatabase by lazy {
        LinkedDatabaseProvider.provideLinkedDatabase(appContext)
    }

    override val keptBatches: KeptBatches by lazy {
        LinkedDatabaseProvider.provideKeptBatches(appContext, linkedDatabase)
    }

    // ===== Device Sync (Part 2): Engine, Pairing, LAN, Live & Services =====

    override val localStore: LocalStore by lazy {
        LocalStore(linkedStoreDir, linkedDatabase.held())
    }

    override val deviceIdentity: DeviceIdentity by lazy {
        DeviceIdentity(appContext)
    }

    override val deviceKeys: DeviceKeys by lazy {
        DeviceKeys(appContext)
    }

    override val storeCredentials: StoreCredentials by lazy {
        StoreCredentials(appContext)
    }

    override val syncChangeLedgerStore: SyncChangeLedgerStore by lazy {
        SyncChangeLedgerStore(appContext)
    }

    private val eqStateStore: EqStateStore by lazy {
        EqStateStore(appContext)
    }

    private val equalizerRepository: EqualizerRepository by lazy {
        EqualizerRepository(eqStateStore)
    }

    override val playlistTrackDetails: PlaylistTrackDetails by lazy {
        PlaylistTrackDetails(youTubeRepository, playlistRepository)
    }

    private val musicBrainBackfill: MusicBrainBackfill by lazy {
        MusicBrainBackfill(profileDatabase.watchHistoryDao(), io.github.aedev.flow.data.music.PlaylistRepository(appContext))
    }

    private val aiHideTally: AiHideTally by lazy {
        AiHideTally(
            file = { File(appContext.filesDir, "ai_hide_tally.json") },
            scope = applicationScope,
            io = Dispatchers.IO,
            clock = System::currentTimeMillis,
        )
    }

    override val aiListRepository: AiListRepository by lazy {
        AiListRepository(
            context = appContext,
            preferences = playerPreferences,
            subscriptions = subscriptionRepository,
            client = metadataOkHttpClient,
            hideTally = aiHideTally,
            scope = applicationScope,
        )
    }

    override val musicGraphStore: MusicGraphStore by lazy {
        MusicGraphStore(profileDatabase.musicGraphDao())
    }

    override val musicBrainEngine: MusicBrainEngine by lazy {
        MusicBrainEngine(appContext, musicBrainBackfill, aiListRepository)
    }

    private val brainCrdtStore: BrainCrdtStore by lazy {
        BrainCrdtStore(appContext)
    }

    private val musicBrainCrdtStore: MusicBrainCrdtStore by lazy {
        MusicBrainCrdtStore(appContext)
    }

    private val brainSyncAccess: BrainSyncAccess by lazy {
        BrainSyncAccess(appContext, brainCrdtStore, musicBrainCrdtStore, musicBrainEngine)
    }

    private val syncDataAccess: SyncDataAccess by lazy {
        SyncDataAccess(
            context = appContext,
            watchHistoryDao = profileDatabase.watchHistoryDao(),
            playlistDao = profileDatabase.playlistDao(),
            videoDao = profileDatabase.videoDao(),
            subscriptionGroupDao = profileDatabase.subscriptionGroupDao(),
            noteDao = profileDatabase.noteDao(),
            subscriptions = subscriptionRepository,
            equalizer = equalizerRepository,
            playlistCovers = playlistCoverStore,
        )
    }

    private val syncChangeTracker: SyncChangeTracker by lazy {
        SyncChangeTracker(syncDataAccess, syncChangeLedgerStore, deviceIdentity)
    }

    override val profileSlices: ProfileSlices by lazy {
        ProfileSlices(
            context = appContext,
            repository = backupRepository,
            musicBrain = musicBrainEngine,
            videoStats = videoStatsRecorder,
            linkedWatchTime = linkedWatchTime,
            favouriteArtists = FavouriteArtistsStore(appContext),
            artworkChoices = ArtworkChoiceStore(appContext),
            linkedReset = linkedReset,
        )
    }

    private val syncApplier: SyncApplier by lazy {
        SyncApplier(
            context = appContext,
            db = profileDatabase,
            dataAccess = syncDataAccess,
            tracker = syncChangeTracker,
            brains = brainSyncAccess,
            syncLogDao = profileDatabase.syncLogDao(),
            syncPeerDao = profileDatabase.syncPeerDao(),
            deviceIdentity = deviceIdentity,
            slices = profileSlices,
            watchTime = linkedWatchTime,
        )
    }

    override val syncManager: SyncManager by lazy {
        SyncManager(appContext, okHttpClient, deviceIdentity, syncApplier, profileRepository)
    }

    private val tableChanges: TableChanges by lazy {
        TableChanges(profileDatabase)
    }

    private val localChanges: LocalChanges by lazy {
        LocalChanges(tableChanges, likedVideosRepository, subscriptionRepository)
    }

    private val lanMet: LanMet by lazy {
        LanMet(appContext)
    }

    override val autoSync: AutoSync by lazy {
        AutoSync(appContext)
    }

    override val leftOut: LeftOut by lazy {
        LeftOut(appContext)
    }

    override val syncIndicator: SyncIndicator by lazy {
        SyncIndicator(appContext)
    }

    override val linkedProfiles: LinkedProfiles by lazy {
        LinkedProfiles(appContext, linkedDatabase, profileRepository, deviceIdentity, keptBatches)
    }

    override val linkedReset: LinkedReset by lazy {
        LinkedReset(
            context = appContext,
            db = linkedDatabase,
            local = localStore,
            ledger = syncChangeLedgerStore,
            keys = deviceKeys,
            credentials = storeCredentials,
            sync = { linkedSync },
            lan = { lanSync },
        )
    }

    override val linkedSync: LinkedSync by lazy {
        LinkedSync(
            context = appContext,
            db = linkedDatabase,
            keys = deviceKeys,
            applier = syncApplier,
            identity = deviceIdentity,
            local = localStore,
            indicator = syncIndicator,
            reset = linkedReset,
            credentials = storeCredentials,
            tables = tableChanges,
            profiles = linkedProfiles,
            kept = keptBatches,
            leaving = leftOut,
            lanMet = lanMet,
        )
    }

    override val liveChannel: LiveChannel by lazy {
        LiveChannel(appContext, linkedDatabase, deviceKeys, localStore)
    }

    override val liveConsent: LiveConsent by lazy {
        LiveConsent(linkedDatabase)
    }

    override val liveDevices: LiveDevices by lazy {
        LiveDevices()
    }

    private val remoteChoice: RemoteChoice by lazy {
        RemoteChoice()
    }

    private val trackDetails: TrackDetails by lazy {
        TrackDetails(youTubeRepository, playlistTrackDetails)
    }

    private val localPlayback: LocalPlayback by lazy {
        LocalPlayback(appContext, remoteChoice, trackDetails, applicationScope)
    }

    override val nowPlaying: NowPlaying by lazy {
        NowPlaying(appContext, liveChannel, linkedDatabase)
    }

    override val handoff: Handoff by lazy {
        Handoff(liveChannel, liveDevices, liveConsent, localPlayback, nowPlaying)
    }

    override val remoteDriver: RemoteDriver by lazy {
        RemoteDriver(remoteChoice, handoff, liveDevices, trackDetails, applicationScope)
    }

    override val lanSync: LanSync by lazy {
        LanSync(
            context = appContext,
            db = linkedDatabase,
            keys = deviceKeys,
            local = localStore,
            sync = linkedSync,
            live = liveChannel,
            devices = liveDevices,
            autoSync = autoSync,
            met = lanMet,
            scope = applicationScope,
        )
    }

    override val linkedLive: LinkedLive by lazy {
        LinkedLive(
            db = linkedDatabase,
            keys = deviceKeys,
            sync = linkedSync,
            live = liveChannel,
            devices = liveDevices,
            autoSync = autoSync,
            scope = applicationScope,
        )
    }

    override val linkedPush: LinkedPush by lazy {
        LinkedPush(linkedSync, localChanges, tableChanges, liveDevices, deviceKeys, leftOut)
    }

    override val linkedForeground: LinkedForeground by lazy {
        LinkedForeground(
            context = appContext,
            db = linkedDatabase,
            live = linkedLive,
            lan = lanSync,
            now = nowPlaying,
            handoff = handoff,
            remote = remoteDriver,
            push = linkedPush,
            autoSync = autoSync,
            scope = applicationScope,
        )
    }

    override val linkedActions: LinkedActions by lazy {
        LinkedActions(
            context = appContext,
            db = linkedDatabase,
            keys = deviceKeys,
            sync = linkedSync,
            identity = deviceIdentity,
            local = localStore,
            lan = lanSync,
            lanMet = lanMet,
            reset = linkedReset,
            credentials = storeCredentials,
            profiles = linkedProfiles,
            scope = applicationScope,
        )
    }

    private companion object {
        const val HOME_PREFETCH_AHEAD_ITEMS = 12
        const val HOME_PREFETCH_TRIGGER_ITEMS = 6
        const val CACHE_SIZE_BYTES = 100L * 1024L * 1024L
        const val CONNECT_TIMEOUT_S = 15L
        const val READ_TIMEOUT_S = 30L
        const val WRITE_TIMEOUT_S = 30L
        const val CALL_TIMEOUT_S = 60L
        const val MAX_REQUESTS_TOTAL = 32
        const val MAX_REQUESTS_PER_HOST = 5
        const val IMAGE_MAX_REQUESTS = 32
        const val IMAGE_MAX_REQUESTS_PER_HOST = 16
    }
}
