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
import io.github.aedev.flow.data.local.PlayerPreferences
import io.github.aedev.flow.data.local.PlaylistCoverStore
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.local.SearchHistoryRepository
import io.github.aedev.flow.data.local.SubscriptionRepository
import io.github.aedev.flow.data.local.ViewHistory
import io.github.aedev.flow.data.paging.ChannelSearch
import io.github.aedev.flow.data.profile.ActiveProfile
import io.github.aedev.flow.data.profile.PendingWatchLater
import io.github.aedev.flow.data.profile.ProfileRegistry
import io.github.aedev.flow.data.profile.ProfileRepository
import io.github.aedev.flow.data.profile.ProfileSwitchSteps
import io.github.aedev.flow.data.profile.ProfileSwitcher
import io.github.aedev.flow.data.profile.SwitchRefusal
import io.github.aedev.flow.data.recommendation.BlockedChannelNameStore
import io.github.aedev.flow.data.recommendation.BlockedChannelNames
import io.github.aedev.flow.data.recommendation.ChannelMemoryRepository
import io.github.aedev.flow.data.recommendation.FlowNeuroEngine
import io.github.aedev.flow.data.recommendation.NeighbourChannelsRepository
import io.github.aedev.flow.data.recommendation.NeuroNeighbourStore
import io.github.aedev.flow.data.recommendation.OnboardingCompleter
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
import io.github.aedev.flow.data.subscriptions.ChannelRssClient
import io.github.aedev.flow.data.subscriptions.ChannelUploadsClient
import io.github.aedev.flow.network.AppProxyManager
import io.github.aedev.flow.network.ImageRequestLog
import io.github.aedev.flow.network.SharedConnectionPool
import io.github.aedev.flow.network.VpnStateMonitor
import io.github.aedev.flow.ui.screens.home.HomeFeedSources
import io.github.aedev.flow.ui.screens.home.HomeLaneYieldRecorder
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
interface AppContainer {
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
        ProfileRepository(appContext)
    }

    override val profileSwitcher: ProfileSwitcher by lazy {
        ProfileSwitcher(
            steps = object : ProfileSwitchSteps {
                override suspend fun refusal(target: String): SwitchRefusal? =
                    when {
                        target == ActiveProfile.get(appContext).id -> SwitchRefusal.ALREADY_ACTIVE
                        else -> SwitchRefusal.BACKUP_RUNNING
                    }

                override fun closeGate(target: String) = Unit
                override fun reopenGate() = Unit
                override fun holdLink(link: String) = Unit
                override fun finishOpenSessions() = Unit
                override suspend fun saveQueue() = Unit
                override suspend fun stopPlayback() = Unit
                override suspend fun awaitWrites() = Unit
                override suspend fun writeSlice() = Unit
                override suspend fun cancelProfileWork() = Unit
                override suspend fun clearCaches() = Unit
                override suspend fun persistActive(target: String) = Unit
                override suspend fun restart() = Unit
            },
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
