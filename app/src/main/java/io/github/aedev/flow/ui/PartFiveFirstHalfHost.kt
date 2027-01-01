package io.github.aedev.flow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Style
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.FlowApplication
import com.example.R
import io.github.aedev.flow.ui.components.settings.SettingsDestination
import io.github.aedev.flow.ui.components.settings.SettingsPage
import io.github.aedev.flow.ui.components.settings.SettingsTarget
import io.github.aedev.flow.ui.components.settings.nav
import io.github.aedev.flow.ui.screens.settings.about.AboutScreen
import io.github.aedev.flow.ui.screens.settings.appearance.FontScreen
import io.github.aedev.flow.ui.screens.settings.appearance.FontViewModel
import io.github.aedev.flow.ui.screens.settings.appearance.theme.CustomThemeEditorScreen
import io.github.aedev.flow.ui.screens.settings.appearance.theme.CustomThemesScreen
import io.github.aedev.flow.ui.screens.settings.appearance.theme.CustomThemesViewModel
import io.github.aedev.flow.ui.screens.settings.appearance.theme.ThemeScreen
import io.github.aedev.flow.ui.screens.settings.appearance.theme.ThemeViewModel
import io.github.aedev.flow.ui.screens.settings.index.DestinationIndex
import io.github.aedev.flow.ui.screens.settings.profiles.ProfileEditScreen
import io.github.aedev.flow.ui.screens.settings.profiles.ProfilesScreen
import io.github.aedev.flow.ui.screens.settings.profiles.ProfilesViewModel

/**
 * In-shell host for Part 5 (First Half): upstream Flow Settings hub routing to
 * Appearance (Theme, Custom Themes & Editor, Font), Multi-Profile management, and About.
 * Only implemented destinations are exposed so there are no dead-end rows.
 */
@Composable
fun PartFiveSettingsHost(
    initialTarget: SettingsTarget = SettingsTarget(SettingsDestination.HOME),
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as FlowApplication).appContainer
    }

    val themeViewModel: ThemeViewModel = viewModel {
        ThemeViewModel(context.applicationContext, appContainer.localDataManager)
    }
    val customThemesViewModel: CustomThemesViewModel = viewModel {
        CustomThemesViewModel(context.applicationContext, appContainer.localDataManager)
    }
    val fontViewModel: FontViewModel = viewModel {
        FontViewModel(appContainer.appFontPreferences)
    }
    val profilesViewModel: ProfilesViewModel = viewModel {
        ProfilesViewModel(
            context = context.applicationContext,
            profiles = appContainer.profileRepository,
            switcher = appContainer.profileSwitcher,
        )
    }

    val stack = remember { mutableStateListOf(initialTarget) }
    val current = stack.lastOrNull() ?: SettingsTarget(SettingsDestination.HOME)

    val navigate: (SettingsTarget) -> Unit = { target ->
        when (target.destination) {
            SettingsDestination.HOME,
            SettingsDestination.THEME,
            SettingsDestination.CUSTOM_THEME,
            SettingsDestination.CUSTOM_THEME_EDIT,
            SettingsDestination.FONT,
            SettingsDestination.PROFILES,
            SettingsDestination.PROFILE_EDIT,
            SettingsDestination.ABOUT,
            -> stack.add(target)

            else -> Unit
        }
    }

    val goBack: () -> Unit = {
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        } else {
            onClose()
        }
    }

    BackHandler(onBack = goBack)

    when (current.destination) {
        SettingsDestination.THEME -> {
            ThemeScreen(
                onBack = goBack,
                highlight = current.highlight,
                onNavigate = navigate,
                viewModel = themeViewModel,
            )
        }

        SettingsDestination.CUSTOM_THEME -> {
            CustomThemesScreen(
                onBack = goBack,
                highlight = current.highlight,
                onNavigate = navigate,
                viewModel = customThemesViewModel,
            )
        }

        SettingsDestination.CUSTOM_THEME_EDIT -> {
            CustomThemeEditorScreen(
                themeId = current.tab,
                onBack = goBack,
                highlight = current.highlight,
                viewModel = customThemesViewModel,
            )
        }

        SettingsDestination.FONT -> {
            FontScreen(
                onBack = goBack,
                highlight = current.highlight,
                viewModel = fontViewModel,
            )
        }

        SettingsDestination.PROFILES -> {
            ProfilesScreen(
                onBack = goBack,
                highlight = current.highlight,
                onNavigate = navigate,
                viewModel = profilesViewModel,
            )
        }

        SettingsDestination.PROFILE_EDIT -> {
            ProfileEditScreen(
                profileId = current.tab,
                onBack = goBack,
                highlight = current.highlight,
                viewModel = profilesViewModel,
            )
        }

        SettingsDestination.ABOUT -> {
            AboutScreen(
                onBack = goBack,
                highlight = current.highlight,
                onNavigate = navigate,
            )
        }

        else -> {
            SettingsPage(
                title = stringResource(R.string.settings_title),
                onBack = goBack,
                highlight = current.highlight,
            ) {
                group(key = "settings.appearance", header = R.string.appearance_title) {
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.THEME),
                        icon = Icons.Outlined.Palette,
                        onClick = { navigate(SettingsTarget(SettingsDestination.THEME)) },
                    )
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.CUSTOM_THEME),
                        icon = Icons.Outlined.Style,
                        onClick = { navigate(SettingsTarget(SettingsDestination.CUSTOM_THEME)) },
                    )
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.FONT),
                        icon = Icons.Outlined.FontDownload,
                        onClick = { navigate(SettingsTarget(SettingsDestination.FONT)) },
                    )
                }
                group(key = "settings.profiles", header = R.string.profiles_title) {
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.PROFILES),
                        icon = Icons.Outlined.People,
                        onClick = { navigate(SettingsTarget(SettingsDestination.PROFILES)) },
                    )
                }
                group(key = "settings.about", header = R.string.section_app) {
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.ABOUT),
                        icon = Icons.Outlined.Info,
                        onClick = { navigate(SettingsTarget(SettingsDestination.ABOUT)) },
                    )
                }
            }
        }
    }
}
