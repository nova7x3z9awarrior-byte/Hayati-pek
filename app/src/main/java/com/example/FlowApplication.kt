package com.example

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.example.di.AppContainer
import com.example.di.DefaultAppContainer
import io.github.aedev.flow.notification.AutoBackupWorker
import io.github.aedev.flow.notification.BackgroundCheckScheduler
import io.github.aedev.flow.notification.NotificationHelper
import io.github.aedev.flow.player.DeepFlowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okio.Path.Companion.toOkioPath

/**
 * Lightweight Application entry point.
 * Avoids synchronous main-thread I/O and bounds Coil caches to protect low-RAM devices.
 */
class FlowApplication : Application(), SingletonImageLoader.Factory {

    val appContainer: AppContainer by lazy {
        DefaultAppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        NotificationHelper.createNotificationChannels(this)
        val container = appContainer
        container.breakReminderTimer.install()
        container.dailyLimitGuard.install()
        container.linkedForeground.install()
        DeepFlowManager.initialize(this)
        container.applicationScope.launch(Dispatchers.IO) {
            launch { container.postSwitchWork.runIfSwitched() }
            launch { container.profileWorkReconciler.reconcile() }
            launch { AutoBackupWorker.keepScheduled(this@FlowApplication) }
            launch {
                BackgroundCheckScheduler.follow(
                    context = this@FlowApplication,
                    preferences = container.playerPreferences,
                    subscriptions = container.subscriptionRepository.getAllSubscriptions(),
                )
            }
        }
    }

    companion object {
        lateinit var appContext: Context
            private set
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(
                    OkHttpNetworkFetcherFactory(
                        callFactory = { appContainer.imageOkHttpClient },
                    ),
                )
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("flow_image_cache").toOkioPath())
                    .maxSizeBytes(40L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
