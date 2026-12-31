package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.FlowThemePreferences
import io.github.aedev.flow.ui.FlowPartOneShell
import io.github.aedev.flow.ui.theme.FlowTheme
import io.github.aedev.flow.ui.theme.isEffectivelyDark
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = (application as FlowApplication).appContainer.flowPreferences

        setContent {
            val themeState by prefs.themeFlow.collectAsStateWithLifecycle(
                initialValue = FlowThemePreferences()
            )
            val scope = rememberCoroutineScope()
            val isDark = themeState.themeMode.isEffectivelyDark(
                isSystemDark = isSystemInDarkTheme(),
                themeVariant = themeState.themeVariant,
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

            FlowTheme(
                themeMode = themeState.themeMode,
                themeVariant = themeState.themeVariant,
            ) {
                FlowPartOneShell(
                    themeMode = themeState.themeMode,
                    themeVariant = themeState.themeVariant,
                    onSelectThemeMode = { mode -> scope.launch { prefs.setThemeMode(mode) } },
                    onSelectThemeVariant = { variant -> scope.launch { prefs.setThemeVariant(variant) } },
                )
            }
        }
    }
}
