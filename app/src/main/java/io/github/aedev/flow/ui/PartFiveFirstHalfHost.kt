package io.github.aedev.flow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.FlowApplication
import com.example.R
import io.github.aedev.flow.data.recommendation.music.FavouriteArtistCatalog
import io.github.aedev.flow.data.recommendation.music.FavouriteArtistsStore
import io.github.aedev.flow.ui.components.settings.SettingsDestination
import io.github.aedev.flow.ui.components.settings.SettingsPage
import io.github.aedev.flow.ui.components.settings.SettingsTarget
import io.github.aedev.flow.ui.components.settings.nav
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.screens.onboarding.OnboardingScreen
import io.github.aedev.flow.ui.screens.onboarding.OnboardingViewModel
import io.github.aedev.flow.ui.screens.settings.about.AboutScreen
import io.github.aedev.flow.ui.screens.settings.appearance.FontScreen
import io.github.aedev.flow.ui.screens.settings.appearance.FontViewModel
import io.github.aedev.flow.ui.screens.settings.appearance.theme.CustomThemeEditorScreen
import io.github.aedev.flow.ui.screens.settings.appearance.theme.CustomThemesScreen
import io.github.aedev.flow.ui.screens.settings.appearance.theme.CustomThemesViewModel
import io.github.aedev.flow.ui.screens.settings.appearance.theme.ThemeScreen
import io.github.aedev.flow.ui.screens.settings.appearance.theme.ThemeViewModel
import io.github.aedev.flow.ui.screens.settings.backup.BackupScreen
import io.github.aedev.flow.ui.screens.settings.backup.BackupViewModel
import io.github.aedev.flow.ui.screens.settings.index.DestinationIndex
import io.github.aedev.flow.ui.screens.settings.notifications.NotificationSettingsScreen
import io.github.aedev.flow.ui.screens.settings.profiles.ProfileEditScreen
import io.github.aedev.flow.ui.screens.settings.profiles.ProfilesScreen
import io.github.aedev.flow.ui.screens.settings.profiles.ProfilesViewModel
import io.github.aedev.flow.ui.screens.settings.security.SecurityScreen
import io.github.aedev.flow.ui.screens.settings.security.SecurityViewModel
import io.github.aedev.flow.ui.screens.settings.wellbeing.WellbeingScreen
import io.github.aedev.flow.data.stats.RecapPeriod
import io.github.aedev.flow.player.DeepFlowManager
import io.github.aedev.flow.ui.components.shared.FlowSwitchRow
import io.github.aedev.flow.ui.screens.recap.RecapScreen
import io.github.aedev.flow.ui.screens.recap.RecapSource
import io.github.aedev.flow.ui.screens.recap.story.RecapStoryScreen
import io.github.aedev.flow.ui.screens.settings.widgets.WidgetsSettingsScreen
import io.github.aedev.flow.ui.screens.sync.SyncScreen
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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
    val linkedIdsFlow = remember(appContainer) {
        appContainer.linkedProfiles.choices.map { choices ->
            choices.local.filter { it.link != null }.mapTo(HashSet()) { it.id }
        }
    }
    val profilesViewModel: ProfilesViewModel = viewModel {
        ProfilesViewModel(
            context = context.applicationContext,
            profiles = appContainer.profileRepository,
            switcher = appContainer.profileSwitcher,
            linkedIds = linkedIdsFlow,
            canPinShortcut = { appContainer.profileShortcuts.canPin() },
            pinShortcut = { profile -> appContainer.profileShortcuts.pin(profile) },
        )
    }
    val scope = rememberCoroutineScope()
    val deepFlowActive by appContainer.playerPreferences.deepFlowActive.collectAsStateWithLifecycle(initialValue = false)
    var showRecap by remember { mutableStateOf(false) }
    var activeStory by remember { mutableStateOf<Pair<RecapPeriod, RecapSource>?>(null) }
    val backupViewModel: BackupViewModel = viewModel {
        BackupViewModel(
            context = context.applicationContext,
            coordinator = appContainer.backupCoordinator,
            preferences = appContainer.playerPreferences,
            localDataManager = appContainer.localDataManager,
            profiles = appContainer.profileRepository,
        )
    }
    val securityViewModel: SecurityViewModel = viewModel {
        SecurityViewModel(
            preferences = appContainer.playerPreferences,
            appLock = appContainer.appLock,
        )
    }
    var showOnboarding by remember { mutableStateOf(false) }

    if (showOnboarding) {
        val onboardingViewModel: OnboardingViewModel = viewModel {
            OnboardingViewModel(
                savedState = SavedStateHandle(),
                subscriptions = appContainer.subscriptionRepository,
                backup = appContainer.backupCoordinator,
                channelSearch = appContainer.channelSearch,
                completer = appContainer.onboardingCompleter,
                preferences = appContainer.playerPreferences,
                favouriteArtists = FavouriteArtistsStore(context.applicationContext),
                artistCatalog = FavouriteArtistCatalog(),
                context = context.applicationContext,
                profiles = appContainer.profileRepository,
            )
        }
        BackHandler {
            if (!onboardingViewModel.back()) showOnboarding = false
        }
        OnboardingScreen(
            onComplete = { showOnboarding = false },
            viewModel = onboardingViewModel,
        )
        return
    }

    activeStory?.let { (period, source) ->
        BackHandler { activeStory = null }
        RecapStoryScreen(
            period = period,
            source = source,
            onClose = { activeStory = null },
        )
        return
    }

    if (showRecap) {
        BackHandler { showRecap = false }
        RecapScreen(
            onBack = { showRecap = false },
            onPlayStory = { period, source -> activeStory = period to source },
            startAt = null,
        )
        return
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
            SettingsDestination.WIDGETS,
            SettingsDestination.PROFILES,
            SettingsDestination.PROFILE_EDIT,
            SettingsDestination.BACKUP,
            SettingsDestination.NOTIFICATIONS,
            SettingsDestination.WELLBEING,
            SettingsDestination.SECURITY,
            SettingsDestination.SYNC,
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

        SettingsDestination.BACKUP -> {
            BackupScreen(
                onBack = goBack,
                highlight = current.highlight,
                tab = current.tab,
                viewModel = backupViewModel,
            )
        }

        SettingsDestination.SECURITY -> {
            SecurityScreen(
                onBack = goBack,
                highlight = current.highlight,
                viewModel = securityViewModel,
            )
        }

        SettingsDestination.NOTIFICATIONS -> {
            NotificationSettingsScreen(
                onBack = goBack,
                highlight = current.highlight,
            )
        }

        SettingsDestination.WELLBEING -> {
            WellbeingScreen(
                onBack = goBack,
                highlight = current.highlight,
            )
        }

        SettingsDestination.WIDGETS -> {
            WidgetsSettingsScreen(
                onBack = goBack,
                highlight = current.highlight,
            )
        }

        SettingsDestination.SYNC -> {
            SyncScreen(onBack = goBack)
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
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.WIDGETS),
                        icon = Icons.Outlined.Widgets,
                        onClick = { navigate(SettingsTarget(SettingsDestination.WIDGETS)) },
                    )
                }
                group(key = "settings.profiles", header = R.string.profiles_title) {
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.PROFILES),
                        icon = Icons.Outlined.People,
                        onClick = { navigate(SettingsTarget(SettingsDestination.PROFILES)) },
                    )
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.BACKUP),
                        icon = Icons.Outlined.Backup,
                        onClick = { navigate(SettingsTarget(SettingsDestination.BACKUP)) },
                    )
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.NOTIFICATIONS),
                        icon = Icons.Outlined.Notifications,
                        onClick = { navigate(SettingsTarget(SettingsDestination.NOTIFICATIONS)) },
                    )
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.WELLBEING),
                        icon = Icons.Outlined.HourglassTop,
                        onClick = { navigate(SettingsTarget(SettingsDestination.WELLBEING)) },
                    )
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.SECURITY),
                        icon = Icons.Outlined.Lock,
                        onClick = { navigate(SettingsTarget(SettingsDestination.SECURITY)) },
                    )
                    nav(
                        entry = DestinationIndex.entry(SettingsDestination.SYNC),
                        icon = Icons.Outlined.Sync,
                        onClick = { navigate(SettingsTarget(SettingsDestination.SYNC)) },
                    )
                    row(key = "settings_recap") { shape ->
                        FlowNavRow(
                            title = stringResource(R.string.recap_title),
                            supportingText = null,
                            leadingIcon = Icons.Outlined.BarChart,
                            shape = shape,
                            onClick = { showRecap = true },
                        )
                    }
                    row(key = "settings_deep_flow") { shape ->
                        FlowSwitchRow(
                            title = stringResource(R.string.deep_flow_mode_title),
                            supportingText = stringResource(R.string.deep_flow_mode_subtitle),
                            checked = deepFlowActive,
                            leadingIcon = Icons.Outlined.VisibilityOff,
                            shape = shape,
                            onCheckedChange = { enabled ->
                                scope.launch { DeepFlowManager.setEnabled(context, enabled) }
                            },
                        )
                    }
                }
                group(key = "settings.about", header = R.string.section_app) {
                    row(key = "settings_setup_guide") { shape ->
                        FlowNavRow(
                            title = stringResource(R.string.onboarding_welcome_title),
                            supportingText = stringResource(R.string.onboarding_welcome_subtitle),
                            leadingIcon = Icons.Outlined.Explore,
                            shape = shape,
                            onClick = { showOnboarding = true },
                        )
                    }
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
