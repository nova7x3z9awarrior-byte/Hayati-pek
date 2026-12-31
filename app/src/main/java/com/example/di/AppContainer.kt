package com.example.di

import android.content.Context
import com.example.BuildConfig
import com.example.data.preferences.FlowPreferences
import io.github.aedev.flow.data.innertube.RssSubscriptionService
import io.github.aedev.flow.data.local.AppDatabase
import io.github.aedev.flow.data.local.LikedVideosRepository
import io.github.aedev.flow.data.local.PlayerPreferences
import io.github.aedev.flow.data.local.SubscriptionRepository
import io.github.aedev.flow.data.local.ViewHistory
import io.github.aedev.flow.data.profile.ActiveProfile
import io.github.aedev.flow.data.profile.ProfileRegistry
import io.github.aedev.flow.data.recommendation.BlockedChannelNameStore
import io.github.aedev.flow.data.recommendation.BlockedChannelNames
import io.github.aedev.flow.data.recommendation.ChannelMemoryRepository
import io.github.aedev.flow.data.recommendation.FlowNeuroEngine
import io.github.aedev.flow.data.recommendation.NeighbourChannelsRepository
import io.github.aedev.flow.data.recommendation.NeuroNeighbourStore
import io.github.aedev.flow.data.repository.ChannelAvatarRepository
import io.github.aedev.flow.data.repository.DeArrowRepository
import io.github.aedev.flow.data.repository.LiveChatRepository
import io.github.aedev.flow.data.repository.OriginalTitleRepository
import io.github.aedev.flow.data.repository.SponsorBlockRepository
import io.github.aedev.flow.data.repository.WatchVideosLists
import io.github.aedev.flow.data.repository.YouTubePlaylistRepository
import io.github.aedev.flow.data.repository.YouTubeRepository
import io.github.aedev.flow.data.shorts.ChannelReelIndex
import io.github.aedev.flow.data.subscriptions.ChannelRssClient
import io.github.aedev.flow.data.subscriptions.ChannelUploadsClient
import io.github.aedev.flow.network.AppProxyManager
import io.github.aedev.flow.network.ImageRequestLog
import io.github.aedev.flow.network.SharedConnectionPool
import io.github.aedev.flow.network.VpnStateMonitor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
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
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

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

    private companion object {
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
