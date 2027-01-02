package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.aedev.flow.applock.hideFromRecentsWhenAsked
import io.github.aedev.flow.data.profile.SwitchIntentQueue
import io.github.aedev.flow.platform.shortcuts.followProfileShortcuts
import io.github.aedev.flow.sync2.service.LinkedSyncWorker
import io.github.aedev.flow.ui.FlowPartOneShell
import io.github.aedev.flow.ui.components.applock.AppLockScreen
import io.github.aedev.flow.ui.components.profiles.ProfileSwitchingOverlay
import io.github.aedev.flow.ui.screens.settings.wellbeing.TimesUpLaunchEffect
import io.github.aedev.flow.ui.screens.settings.wellbeing.TimesUpScreen
import io.github.aedev.flow.ui.theme.FlowFontFamily
import io.github.aedev.flow.ui.theme.FlowTheme
import io.github.aedev.flow.ui.theme.ThemeMode
import io.github.aedev.flow.ui.theme.ThemeVariant
import io.github.aedev.flow.ui.theme.isEffectivelyDark
import io.github.aedev.flow.widget.core.FlowWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as FlowApplication).appContainer
        if (SwitchIntentQueue.holdIfSwitching(this, intent, playlist = null)) {
            finish()
            return
        }
        val localData = container.localDataManager
        val fontPrefs = container.appFontPreferences
        container.appLock.install()
        container.appMotionScale.install(this)
        hideFromRecentsWhenAsked(container.appLock)
        followProfileShortcuts(
            shortcuts = lazy { container.profileShortcuts },
            appLock = container.appLock,
            switchTo = { profileId ->
                lifecycleScope.launch { container.profileSwitcher.switchTo(profileId) }
            },
        )

        lifecycleScope.launch(Dispatchers.Default) {
            launch { FlowWidgets.observeThemeChanges(applicationContext) }
            launch { container.widgetContentSync().startIfPlaced() }
            launch { LinkedSyncWorker.syncOnOpen(applicationContext) }
            container.nowPlayingWidgetPublisher.repairStalePlayback()
        }

        setContent {
            val themeFlow = remember(localData) {
                combine(
                    combine(localData.themeMode, localData.themeVariant, ::Pair),
                    combine(localData.activeCustomTheme, localData.systemLightThemeMode, ::Pair),
                    combine(localData.systemDarkThemeMode, localData.systemDarkThemeVariant, ::Pair),
                ) { (mode, variant), (custom, lightMode), (darkMode, darkVariant) ->
                    Triple(mode to variant, custom to lightMode, darkMode to darkVariant)
                }
            }
            val themeState by themeFlow.collectAsStateWithLifecycle(
                initialValue = Triple(
                    ThemeMode.SYSTEM to ThemeVariant.DARK,
                    null to ThemeMode.DARK,
                    ThemeMode.DARK to ThemeVariant.DARK,
                )
            )
            val fontFamily by fontPrefs.fontFamily.collectAsStateWithLifecycle(
                initialValue = FlowFontFamily
            )
            val (modeVariant, customLight, darkPair) = themeState
            val (themeMode, themeVariant) = modeVariant
            val (customTheme, systemLightMode) = customLight
            val (systemDarkMode, systemDarkVariant) = darkPair
            val scope = rememberCoroutineScope()
            val isDark = themeMode.isEffectivelyDark(
                isSystemDark = isSystemInDarkTheme(),
                themeVariant = themeVariant,
                systemLightThemeMode = systemLightMode,
                systemDarkThemeMode = systemDarkMode,
            )

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }

            val isLocked by container.appLock.locked.collectAsStateWithLifecycle()
            var showTimesUp by rememberSaveable { mutableStateOf(false) }

            FlowTheme(
                themeMode = themeMode,
                themeVariant = themeVariant,
                customTheme = customTheme,
                systemLightThemeMode = systemLightMode,
                systemDarkThemeMode = systemDarkMode,
                systemDarkThemeVariant = systemDarkVariant,
                fontFamily = fontFamily,
            ) {
                TimesUpLaunchEffect(enabled = isLocked != true) {
                    showTimesUp = true
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    FlowPartOneShell(
                        themeMode = themeMode,
                        themeVariant = themeVariant,
                        onSelectThemeMode = { mode -> scope.launch { localData.setThemeMode(mode) } },
                        onSelectThemeVariant = { variant -> scope.launch { localData.setThemeVariant(variant) } },
                    )
                    if (showTimesUp) {
                        TimesUpScreen(onClose = { showTimesUp = false })
                    }
                    if (isLocked == true) {
                        AppLockScreen(appLock = container.appLock)
                    }
                    ProfileSwitchingOverlay(
                        currentTone = themeVariant.name,
                        onSplashTone = { },
                    )
                }
            }
        }
    }
}
