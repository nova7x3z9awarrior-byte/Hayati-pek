package io.github.aedev.flow.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.FlowApplication
import com.example.R
import io.github.aedev.flow.data.local.DEFAULT_NAV_TAB_ORDER
import io.github.aedev.flow.player.DeepFlowManager
import io.github.aedev.flow.ui.components.layout.LocalFlowSnackbarHostState
import io.github.aedev.flow.ui.components.profiles.ProfileSwitchSheet
import io.github.aedev.flow.ui.components.profiles.SwitchRefusals
import io.github.aedev.flow.ui.components.profiles.sharedProfileSwitchViewModel
import io.github.aedev.flow.ui.components.settings.SettingsDestination
import io.github.aedev.flow.ui.components.settings.SettingsTarget
import io.github.aedev.flow.ui.screens.sync.linked.LinkedSyncAlerts
import io.github.aedev.flow.ui.components.layout.navigation.FlowTab
import io.github.aedev.flow.ui.components.layout.navigation.NavigationVisibility
import io.github.aedev.flow.ui.components.layout.navigation.icon
import io.github.aedev.flow.ui.components.layout.navigation.visibleFlowTabs
import io.github.aedev.flow.ui.components.layout.topbar.FlowTopBar
import io.github.aedev.flow.ui.components.layout.topbar.ProvideFlowGlobalActions
import io.github.aedev.flow.ui.components.layout.topbar.TopBarAccountSettings
import io.github.aedev.flow.ui.screens.home.FlowHeaderLogoIcon
import io.github.aedev.flow.ui.theme.Dimensions
import io.github.aedev.flow.ui.theme.FlowPalettes
import io.github.aedev.flow.ui.theme.NavigationMotion
import io.github.aedev.flow.ui.theme.ThemeCatalog
import io.github.aedev.flow.ui.theme.ThemeMode
import io.github.aedev.flow.ui.theme.ThemeVariant
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Part 1 host shell wired directly with Flow-Tube/Flow's real ThemeEngine,
 * FlowHeaderLogoIcon, FlowTopBar, FlowGlobalActions, FlowTab, and NavigationMotion.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowPartOneShell(
    themeMode: ThemeMode,
    themeVariant: ThemeVariant,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemeVariant: (ThemeVariant) -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val tabs = remember { visibleFlowTabs(DEFAULT_NAV_TAB_ORDER, NavigationVisibility()) }
    var settingsTarget by remember { mutableStateOf<SettingsTarget?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as FlowApplication).appContainer
    }
    val deepFlowActive by appContainer.playerPreferences.deepFlowActive.collectAsStateWithLifecycle(initialValue = false)
    val profileSwitchVm = sharedProfileSwitchViewModel()
    val profileRegistryState by profileSwitchVm.state.collectAsStateWithLifecycle()

    val unreadNotifications = remember { MutableStateFlow(0) }
    val accountSettings = remember {
        MutableStateFlow<TopBarAccountSettings?>(
            TopBarAccountSettings(
                showProfile = true,
                settingsInProfileMenu = false,
                showNotifications = true,
            )
        )
    }

    fun openTab(tab: FlowTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    CompositionLocalProvider(LocalFlowSnackbarHostState provides snackbarHostState) {
        LinkedSyncAlerts(snackbarHostState)
        SwitchRefusals(profileSwitchVm)
        androidx.compose.runtime.LaunchedEffect(snackbarHostState) {
            DeepFlowManager.messages.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }
        ProvideFlowGlobalActions(
            unreadNotifications = unreadNotifications,
            account = accountSettings,
            onOpenNotifications = { },
            onOpenSettings = { settingsTarget = SettingsTarget(SettingsDestination.HOME) },
            profileAction = { _ ->
                IconButton(
                    onClick = { showProfileSheet = true },
                    modifier = Modifier.testTag("top_bar_profile_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = stringResource(R.string.settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.systemBars,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = WindowInsets.navigationBars,
                            modifier = Modifier.testTag("flow_navigation_bar"),
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == tab.route
                                } == true
                                val label = stringResource(tab.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { openTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon(selected),
                                            contentDescription = label,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .testTag("flow_navigation_rail"),
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route == tab.route
                                } == true
                                val label = stringResource(tab.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { openTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon(selected),
                                            contentDescription = label,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    },
                                    label = { Text(text = label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = FlowTab.Home.route,
                            enterTransition = { fadeIn(NavigationMotion.TabFadeIn) },
                            exitTransition = { fadeOut(NavigationMotion.TabFadeOut) },
                            popEnterTransition = { fadeIn(NavigationMotion.TabFadeIn) },
                            popExitTransition = { fadeOut(NavigationMotion.TabFadeOut) },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp),
                        ) {
                            composable(FlowTab.Home.route) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    FlowTopBar(
                                        title = {
                                            Text(
                                                stringResource(R.string.app_name_uppercase),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 1.sp,
                                                ),
                                            )
                                        },
                                        leading = {
                                            FlowHeaderLogoIcon(
                                                isDeepFlowActive = deepFlowActive,
                                                modifier = Modifier
                                                    .padding(start = Dimensions.ContentPaddingHorizontal)
                                                    .size(32.dp),
                                            )
                                        },
                                        actions = {
                                            IconButton(
                                                onClick = { openTab(FlowTab.Explore) },
                                                modifier = Modifier.testTag("home_explore_button"),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Explore,
                                                    contentDescription = stringResource(R.string.nav_explore),
                                                )
                                            }
                                            IconButton(
                                                onClick = { openTab(FlowTab.Search) },
                                                modifier = Modifier.testTag("home_search_button"),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Search,
                                                    contentDescription = stringResource(R.string.search),
                                                )
                                            }
                                        },
                                    )
                                    HomePartFourPane(modifier = Modifier.weight(1f))
                                }
                            }
                            tabs.filter { it != FlowTab.Home && it != FlowTab.Explore && it != FlowTab.Search }.forEach { tab ->
                                composable(tab.route) {
                                    FlowTabShellPage(
                                        topBar = {
                                            FlowTopBar(
                                                title = stringResource(tab.labelRes),
                                            )
                                        },
                                        tab = tab,
                                        themeMode = themeMode,
                                        themeVariant = themeVariant,
                                        onOpenThemePicker = { settingsTarget = SettingsTarget(SettingsDestination.HOME) },
                                    )
                                }
                            }
                            composable(FlowTab.Explore.route) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    FlowTopBar(
                                        title = stringResource(FlowTab.Explore.labelRes),
                                        actions = {
                                            IconButton(
                                                onClick = { openTab(FlowTab.Search) },
                                                modifier = Modifier.testTag("categories_search_button"),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Search,
                                                    contentDescription = stringResource(R.string.search),
                                                )
                                            }
                                        },
                                    )
                                    CategoriesPartFourPane(modifier = Modifier.weight(1f))
                                }
                            }
                            composable(FlowTab.Search.route) {
                                SearchPartFourPane(
                                    onBack = { navController.popBackStack() },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showProfileSheet) {
        val registryState = profileRegistryState
        if (registryState != null) {
            ProfileSwitchSheet(
                profiles = registryState.profiles,
                runningId = profileSwitchVm.runningId,
                onSwitch = { id ->
                    showProfileSheet = false
                    profileSwitchVm.switchTo(id)
                },
                onAdd = {
                    showProfileSheet = false
                    settingsTarget = SettingsTarget(SettingsDestination.PROFILE_EDIT)
                },
                onManage = {
                    showProfileSheet = false
                    settingsTarget = SettingsTarget(SettingsDestination.PROFILES)
                },
                onDismiss = { showProfileSheet = false },
                onOpenSettings = {
                    showProfileSheet = false
                    settingsTarget = SettingsTarget(SettingsDestination.HOME)
                },
            )
        } else {
            showProfileSheet = false
            settingsTarget = SettingsTarget(SettingsDestination.PROFILES)
        }
    }

    settingsTarget?.let { target ->
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            PartFiveSettingsHost(
                initialTarget = target,
                onClose = { settingsTarget = null },
            )
        }
    }
}

@Composable
private fun FlowTabShellPage(
    topBar: @Composable () -> Unit,
    tab: FlowTab,
    themeMode: ThemeMode,
    themeVariant: ThemeVariant,
    onOpenThemePicker: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        topBar()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimensions.SectionSpacing),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenThemePicker)
                    .testTag("open_theme_picker_card"),
            ) {
                Column(
                    modifier = Modifier.padding(Dimensions.SectionSpacing),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${stringResource(ThemeCatalog.nameRes(themeMode))} · ${themeVariant.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.theme_desc_classic_dark),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlowThemePickerSheet(
    selectedMode: ThemeMode,
    selectedVariant: ThemeVariant,
    onSelectMode: (ThemeMode) -> Unit,
    onSelectVariant: (ThemeVariant) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemeVariant.entries.forEachIndexed { index, variant ->
                    SegmentedButton(
                        selected = variant == selectedVariant,
                        onClick = { onSelectVariant(variant) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ThemeVariant.entries.size,
                        ),
                    ) {
                        Text(variant.name)
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(
                    items = ThemeCatalog.palettes,
                    key = { it.mode.name },
                ) { entry ->
                    val colors = FlowPalettes.forMode(entry.mode).colorsFor(selectedVariant)
                    val isSelected = entry.mode == selectedMode
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMode(entry.mode) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(entry.nameRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(entry.descriptionRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
