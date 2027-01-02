package io.github.aedev.flow.data.profile

import android.app.ActivityOptions
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.window.SplashScreen
import io.github.aedev.flow.notification.NotificationHelper
import io.github.aedev.flow.notification.WellbeingAlarms
import io.github.aedev.flow.widget.core.state.clearNowPlayingSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.io.File

/** The switch steps on a device. It only calls the release and save paths the app already has. */
class AppProfileSwitchSteps
    constructor(
        private val context: Context,
        private val shutdown: ShutdownSteps,
        private val slices: () -> ProfileSlices,
        private val isCarConnected: () -> Boolean = { false },
        private val isSyncing: () -> Boolean = { false },
        private val isBackingUp: () -> Boolean = { false },
        private val endExternalPresence: suspend () -> Unit = {},
        private val onWebViewCleared: () -> Unit = {},
    ) : ProfileSwitchSteps,
        ShutdownSteps by shutdown {
        private val registry: ProfileRegistry get() = ActiveProfile.registry(context)

        override suspend fun refusal(target: String): SwitchRefusal? =
            when {
                target == ActiveProfile.get(context).id -> SwitchRefusal.ALREADY_ACTIVE

                // The car shows this profile's library and would drop its connection mid-drive.
                isCarConnected() -> SwitchRefusal.CAR_CONNECTED

                // Both write this profile's data until they finish; the restart would cut them off halfway.
                isSyncing() -> SwitchRefusal.SYNC_RUNNING

                isBackingUp() -> SwitchRefusal.BACKUP_RUNNING

                registry.state
                    .first()
                    .profiles
                    .none { it.id == target } -> SwitchRefusal.UNKNOWN_PROFILE

                else -> null
            }

        private var gateClosedAt = 0L

        override fun closeGate(target: String) {
            gateClosedAt = SystemClock.elapsedRealtime()
            ProfileSwitchGate.close(target)
        }

        override fun reopenGate() {
            ProfileSwitchGate.reopen()
            SwitchIntentQueue.drop()
        }

        override fun holdLink(link: String) = SwitchIntentQueue.hold(context, link)

        override suspend fun writeSlice() = slices().writeSwitchSlice()

        override suspend fun cancelProfileWork() {
            ProfileWork.cancelAll(context)
            WellbeingAlarms.cancel(context)
            NotificationHelper.cancelProfileNotifications(context)
            // The Now Playing widgets would keep this profile's last track until the next one plays something.
            context.clearNowPlayingSnapshot()
            endExternalPresence()
        }

        override suspend fun clearCaches() {
            // The share folders, exports.
            listOf("recap", "lyrics", "playlists").forEach { File(context.cacheDir, it).deleteRecursively() }
            if (ProfileWebView.clearedAtSwitch) onWebViewCleared()
        }

        override suspend fun persistActive(target: String) {
            registry.setActive(target)
        }

        override suspend fun restart() {
            // The switching screen stays long enough to be read rather than flash.
            delay(MIN_SWITCHING_SCREEN_MS - (SystemClock.elapsedRealtime() - gateClosedAt))
            val relaunch = SwitchIntentQueue.relaunchIntent(context)
            // Measured in PR 2.0: a start that does not come from the launcher gets a splash without the icon.
            val options =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ActivityOptions.makeBasic().setSplashScreenStyle(SplashScreen.SPLASH_SCREEN_STYLE_ICON).toBundle()
                } else {
                    null
                }
            context.startActivity(relaunch, options)
            Runtime.getRuntime().exit(0)
        }
    }

private const val MIN_SWITCHING_SCREEN_MS = 500L
