package io.github.aedev.flow.widget.config

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.FlowApplication
import io.github.aedev.flow.ui.screens.widgets.PlaylistConfigScreen
import io.github.aedev.flow.ui.screens.widgets.QuickActionsConfigScreen
import io.github.aedev.flow.ui.theme.FlowFontFamily
import io.github.aedev.flow.ui.theme.FlowTheme
import io.github.aedev.flow.ui.theme.ThemeMode
import io.github.aedev.flow.ui.theme.ThemeVariant
import io.github.aedev.flow.widget.playlist.PlaylistWidgetReceiver
import io.github.aedev.flow.widget.quickactions.QuickActionsWidgetReceiver
import kotlinx.coroutines.flow.combine

/**
 * The launcher opens this when a configurable widget is placed or long-pressed to reconfigure.
 * Every choice is saved as it is made, so leaving always reports success.
 */
class WidgetConfigActivity : ComponentActivity() {
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appWidgetId =
            intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED, result())
        val provider =
            AppWidgetManager
                .getInstance(this)
                .getAppWidgetInfo(appWidgetId)
                ?.provider
                ?.className
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || provider == null) {
            finish()
            return
        }
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId)
        val container = (application as FlowApplication).appContainer
        val localData = container.localDataManager
        val fontPrefs = container.appFontPreferences
        container.appMotionScale.install(this)

        setContent {
            val themeFlow =
                remember(localData) {
                    combine(
                        combine(localData.themeMode, localData.themeVariant, ::Pair),
                        combine(localData.activeCustomTheme, localData.systemLightThemeMode, ::Pair),
                        combine(localData.systemDarkThemeMode, localData.systemDarkThemeVariant, ::Pair),
                    ) { (mode, variant), (custom, lightMode), (darkMode, darkVariant) ->
                        Triple(mode to variant, custom to lightMode, darkMode to darkVariant)
                    }
                }
            val themeState by
                themeFlow.collectAsStateWithLifecycle(
                    initialValue =
                        Triple(
                            ThemeMode.SYSTEM to ThemeVariant.DARK,
                            null to ThemeMode.DARK,
                            ThemeMode.DARK to ThemeVariant.DARK,
                        ),
                )
            val fontFamily by fontPrefs.fontFamily.collectAsStateWithLifecycle(initialValue = FlowFontFamily)
            val (modeVariant, customLight, darkPair) = themeState

            FlowTheme(
                themeMode = modeVariant.first,
                themeVariant = modeVariant.second,
                customTheme = customLight.first,
                systemLightThemeMode = customLight.second,
                systemDarkThemeMode = darkPair.first,
                systemDarkThemeVariant = darkPair.second,
                fontFamily = fontFamily,
            ) {
                when (provider) {
                    QuickActionsWidgetReceiver::class.java.name -> QuickActionsConfigScreen(glanceId, onDone = ::done)
                    PlaylistWidgetReceiver::class.java.name -> PlaylistConfigScreen(glanceId, onDone = ::done)
                    else -> done()
                }
            }
        }
    }

    private fun done() {
        setResult(RESULT_OK, result())
        finish()
    }

    private fun result() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}
