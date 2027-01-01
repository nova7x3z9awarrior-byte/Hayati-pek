package io.github.aedev.flow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.example.FlowApplication
import com.example.R
import io.github.aedev.flow.data.contentfilter.withoutMembersOnly
import io.github.aedev.flow.data.local.ExploreStartCategory
import io.github.aedev.flow.data.local.HomeFeedCacheFilters
import io.github.aedev.flow.data.local.SearchFilter
import io.github.aedev.flow.data.local.SearchHistoryItem
import io.github.aedev.flow.data.local.SearchHistoryScope
import io.github.aedev.flow.data.local.SearchType
import io.github.aedev.flow.data.local.WatchedThreshold
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.data.paging.FeedTabPagingSource
import io.github.aedev.flow.data.paging.SearchPagingSource
import io.github.aedev.flow.data.paging.SearchResultItem
import io.github.aedev.flow.data.paging.WatchedVideoLookup
import io.github.aedev.flow.data.shorts.withoutShorts
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.innertube.pages.channel.ChannelTabKind
import io.github.aedev.flow.innertube.pages.explore.ExploreDestination
import io.github.aedev.flow.innertube.pages.explore.ExploreSectionKind
import io.github.aedev.flow.innertube.pages.renderer.FeedItem
import io.github.aedev.flow.innertube.pages.renderer.FeedShelf
import io.github.aedev.flow.innertube.pages.search.SearchCorrection
import io.github.aedev.flow.innertube.pages.search.SearchSuggestion
import io.github.aedev.flow.ui.components.categories.CategorySubTabMenu
import io.github.aedev.flow.ui.components.categories.CategoryTabBar
import io.github.aedev.flow.ui.components.search.SearchCorrectionRow
import io.github.aedev.flow.ui.components.search.SearchFilterBar
import io.github.aedev.flow.ui.components.search.SearchFilterDialog
import io.github.aedev.flow.ui.components.search.SearchSuggestionsPanel
import io.github.aedev.flow.ui.components.search.SearchTopBar
import io.github.aedev.flow.ui.components.search.SearchTopBarActions
import io.github.aedev.flow.ui.components.search.rememberSearchHistoryRemoval
import io.github.aedev.flow.ui.components.shared.ChartRankBadge
import io.github.aedev.flow.ui.components.shared.FlowEmptyState
import io.github.aedev.flow.ui.components.shared.FlowErrorState
import io.github.aedev.flow.ui.components.shared.MediaRow
import io.github.aedev.flow.ui.components.shared.VideoStatusBadge
import io.github.aedev.flow.ui.screens.categories.CATEGORY_TABS
import io.github.aedev.flow.ui.screens.categories.CategorySubTab
import io.github.aedev.flow.ui.screens.categories.exploreStartDestination
import io.github.aedev.flow.ui.screens.home.chips.ChipFeed
import io.github.aedev.flow.ui.screens.home.chips.HomeChip
import io.github.aedev.flow.ui.screens.home.chips.HomeChipsState
import io.github.aedev.flow.ui.screens.home.chips.HomeChipRow
import io.github.aedev.flow.ui.screens.home.chips.interestQueries
import io.github.aedev.flow.ui.screens.home.chips.liveQueries
import io.github.aedev.flow.ui.screens.home.chips.visibleChips
import io.github.aedev.flow.ui.screens.home.filterRecentHomeSuggestion
import io.github.aedev.flow.ui.screens.home.filterValid
import io.github.aedev.flow.utils.LoadErrorKind
import io.github.aedev.flow.utils.formatSubscriberCount
import io.github.aedev.flow.utils.formatViewCount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun HomePartFourPane(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as FlowApplication).appContainer
    }
    val hideMembersOnly by appContainer.membersOnlyFilter.hides.collectAsStateWithLifecycle(false)
    val hidden by appContainer.hiddenContentStore.hidden.collectAsStateWithLifecycle()
    val homeFeedEnabled by appContainer.playerPreferences.homeSubscriptionsEnabled.collectAsStateWithLifecycle(true)

    var reloadTrigger by remember { mutableIntStateOf(0) }
    var selectedChipKey by remember { mutableStateOf(HomeChip.All.key) }
    var chips by remember { mutableStateOf(HomeChipsState().chips) }
    var feedVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var chipFeed by remember { mutableStateOf<ChipFeed?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reloadTrigger, selectedChipKey, hideMembersOnly, hidden) {
        if (!homeFeedEnabled) {
            isLoading = false
            return@LaunchedEffect
        }
        errorMessage = null
        val interests = runCatching { appContainer.flowNeuroEngine.interestChips(System.currentTimeMillis()) }.getOrDefault(emptyList())
        val availableChips = visibleChips(
            interests = interests,
            emptyKeys = emptySet(),
            hasMixSeeds = false,
            hasWatched = false,
            selected = selectedChipKey,
        )
        chips = availableChips

        val selectedChip = availableChips.firstOrNull { it.key == selectedChipKey } ?: HomeChip.All
        if (selectedChip == HomeChip.All) {
            val cached = runCatching {
                appContainer.homeFeedCacheRepository.loadLastFeed(
                    HomeFeedCacheFilters(exclusions = hidden.asExclusions()),
                )
            }.getOrDefault(emptyList())
            if (cached.isNotEmpty()) {
                feedVideos = cached
                isLoading = false
            } else {
                isLoading = true
            }
            chipFeed = null

            val queries = runCatching { appContainer.flowNeuroEngine.generateDiscoveryQueries() }.getOrDefault(emptyList())
                .ifEmpty { listOf("technology", "music", "science") }
                .take(2)
            val fetched = runCatching {
                queries.flatMap { query ->
                    appContainer.youTubeRepository.searchVideos(query).first
                }
            }
            fetched.onSuccess { raw ->
                val filtered = raw.filterValid()
                    .filterRecentHomeSuggestion(System.currentTimeMillis())
                    .filterNot { video ->
                        hidden.hides(video) || (hideMembersOnly && video.membersOnlyText != null)
                    }
                    .distinctBy { it.id }
                val finalList = if (filtered.isNotEmpty()) filtered else cached
                feedVideos = finalList
                isLoading = false
                if (finalList.isEmpty()) {
                    errorMessage = context.getString(R.string.error_no_videos_for_category)
                } else {
                    runCatching { appContainer.homeFeedCacheRepository.saveLastFeed(finalList) }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                isLoading = false
                if (feedVideos.isEmpty()) {
                    errorMessage = context.getString(LoadErrorKind.of(err).messageRes(R.string.error_failed_to_load_videos))
                }
            }
        } else {
            chipFeed = ChipFeed.Loading
            val query = when (selectedChip) {
                is HomeChip.Interest -> interestQueries(selectedChip.interest, max = 1).firstOrNull() ?: selectedChip.interest.label
                HomeChip.Live -> liveQueries(interests).firstOrNull() ?: "live"
                HomeChip.NewToYou -> "documentary deep dive"
                HomeChip.RecentlyUploaded -> "new today"
                HomeChip.Watched, HomeChip.Mixes, HomeChip.All -> "recommended"
            }
            runCatching { appContainer.youTubeRepository.searchVideos(query).first }
                .onSuccess { raw ->
                    val filtered = raw.filterValid()
                        .filterNot { hidden.hides(it) || (hideMembersOnly && it.membersOnlyText != null) }
                        .distinctBy { it.id }
                    chipFeed = if (filtered.isEmpty()) ChipFeed.Empty else ChipFeed.Videos(filtered)
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    chipFeed = ChipFeed.Failed
                }
        }
    }

    val chipsState = remember(chips, selectedChipKey, chipFeed) {
        HomeChipsState(chips = chips, selected = selectedChipKey, feed = chipFeed)
    }

    Column(modifier = modifier.fillMaxSize()) {
        HomeChipRow(
            state = chipsState,
            onSelect = { selectedChipKey = it },
            modifier = Modifier.testTag("home_chip_row"),
        )
        when {
            selectedChipKey != HomeChip.All.key -> {
                when (val state = chipFeed) {
                    null, ChipFeed.Loading -> CenteredSpinner()
                    ChipFeed.Empty -> FlowEmptyState(title = stringResource(R.string.error_no_videos_for_category))
                    ChipFeed.Failed -> FlowErrorState(
                        error = stringResource(R.string.error_failed_to_load_videos),
                        onRetry = { reloadTrigger++ },
                    )
                    is ChipFeed.Videos -> VideoFeedList(videos = state.videos)
                    is ChipFeed.Mixes -> VideoFeedList(videos = state.mixes.flatMap { listOf(it.seed) + it.videos })
                }
            }
            isLoading && feedVideos.isEmpty() -> CenteredSpinner()
            errorMessage != null && feedVideos.isEmpty() -> FlowErrorState(
                error = errorMessage ?: stringResource(R.string.error_failed_to_load_videos),
                onRetry = { reloadTrigger++ },
            )
            feedVideos.isEmpty() -> FlowEmptyState(title = stringResource(R.string.error_no_videos_for_category))
            else -> VideoFeedList(videos = feedVideos)
        }
    }
}

@Composable
internal fun CategoriesPartFourPane(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as FlowApplication).appContainer
    }
    val hideMembersOnly by appContainer.membersOnlyFilter.hides.collectAsStateWithLifecycle(false)
    val shortsEnabled by appContainer.playerPreferences.shortsContentEnabled.collectAsStateWithLifecycle(true)

    var selectedDestination by remember {
        mutableStateOf(exploreStartDestination(ExploreStartCategory.LAST, null))
    }
    var subTabs by remember { mutableStateOf<List<CategorySubTab>>(emptyList()) }
    var selectedSubTab by remember { mutableStateOf<String?>(null) }
    var shelves by remember { mutableStateOf<List<FeedShelf>>(emptyList()) }
    var chartEntries by remember { mutableStateOf<List<Video>>(emptyList()) }
    var chartTitle by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadTrigger by remember { mutableIntStateOf(0) }

    val activeParams = subTabs.firstOrNull { it.title == selectedSubTab }?.params ?: selectedDestination.params

    LaunchedEffect(selectedDestination, selectedSubTab, reloadTrigger) {
        isLoading = true
        errorMessage = null
        when (selectedDestination.kind) {
            ExploreSectionKind.SHELVES -> {
                shelves = emptyList()
                runCatching {
                    YouTube.exploreDestination(selectedDestination.browseId, activeParams).collect { page ->
                        shelves = page.shelves
                        if (selectedDestination.hasSubTabs && page.tabs.isNotEmpty()) {
                            subTabs = page.tabs.map { CategorySubTab(it.title, it.params) }
                            if (selectedSubTab == null) {
                                selectedSubTab = page.tabs.firstOrNull { it.selected }?.title
                            }
                        } else if (!selectedDestination.hasSubTabs) {
                            subTabs = emptyList()
                        }
                        if (page.shelves.isNotEmpty()) isLoading = false
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    errorMessage = context.getString(LoadErrorKind.of(err).messageRes(R.string.error_failed_to_load_videos))
                }
                isLoading = false
            }
            ExploreSectionKind.CHART -> {
                subTabs = emptyList()
                chartEntries = emptyList()
                YouTube.musicVideoChart("US")
                    .onSuccess { chart ->
                        chartEntries = chart.entries
                        chartTitle = chart.title.takeIf(String::isNotBlank)
                        if (chart.entries.isEmpty()) {
                            errorMessage = context.getString(R.string.error_no_videos_for_category)
                        }
                    }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        errorMessage = context.getString(LoadErrorKind.of(err).messageRes(R.string.error_failed_to_load_videos))
                    }
                isLoading = false
            }
            ExploreSectionKind.GRID -> {
                subTabs = emptyList()
                isLoading = false
            }
        }
    }

    val visibleShelves = remember(shelves, shortsEnabled, hideMembersOnly) {
        val withShorts = if (shortsEnabled) shelves else shelves.withoutShorts()
        if (hideMembersOnly) withShorts.withoutMembersOnly() else withShorts
    }

    Column(modifier = modifier.fillMaxSize()) {
        CategoryTabBar(
            selected = selectedDestination,
            onSelect = { dest ->
                if (dest != selectedDestination) {
                    selectedDestination = dest
                    selectedSubTab = null
                    subTabs = emptyList()
                }
            },
            modifier = Modifier.testTag("categories_tab_bar"),
        )
        CategorySubTabMenu(
            subTabs = subTabs,
            selected = selectedSubTab,
            onSelect = { selectedSubTab = it.title },
            modifier = Modifier.padding(top = 4.dp),
        )

        when (selectedDestination.kind) {
            ExploreSectionKind.GRID -> {
                val params = selectedDestination.params
                if (params != null) {
                    val pager = remember(selectedDestination.browseId, params, hideMembersOnly) {
                        Pager(
                            config = PagingConfig(pageSize = 20, prefetchDistance = 6, enablePlaceholders = false),
                            pagingSourceFactory = {
                                FeedTabPagingSource(
                                    browseId = selectedDestination.browseId,
                                    params = params,
                                    kind = ChannelTabKind.Videos,
                                    hideMembersOnly = hideMembersOnly,
                                )
                            },
                        ).flow
                    }.collectAsLazyPagingItems()
                    PagingFeedList(items = pager)
                }
            }
            ExploreSectionKind.CHART -> {
                when {
                    isLoading && chartEntries.isEmpty() -> CenteredSpinner()
                    errorMessage != null && chartEntries.isEmpty() -> FlowErrorState(
                        error = errorMessage!!,
                        onRetry = { reloadTrigger++ },
                    )
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            chartTitle?.let { heading ->
                                item(key = "chart_title") {
                                    Text(
                                        text = heading,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    )
                                }
                            }
                            items(chartEntries.size, key = { chartEntries[it].id }) { idx ->
                                val video = chartEntries[idx]
                                VideoCompactMediaRow(
                                    video = video,
                                    leading = { ChartRankBadge(position = idx + 1) },
                                )
                            }
                        }
                    }
                }
            }
            ExploreSectionKind.SHELVES -> {
                when {
                    isLoading && visibleShelves.isEmpty() -> CenteredSpinner()
                    errorMessage != null && visibleShelves.isEmpty() -> FlowErrorState(
                        error = errorMessage!!,
                        onRetry = { reloadTrigger++ },
                    )
                    visibleShelves.isEmpty() -> FlowEmptyState(
                        title = stringResource(R.string.error_no_videos_for_category),
                        icon = Icons.Outlined.Explore,
                    )
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            visibleShelves.forEach { shelf ->
                                shelf.title?.let { title ->
                                    item(key = "header:${shelf.id}") {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                                val shelfVideos = shelf.items.mapNotNull { item ->
                                    when (item) {
                                        is FeedItem.VideoItem -> item.video
                                        is FeedItem.ShortItem -> item.video
                                        else -> null
                                    }
                                }
                                items(shelfVideos, key = { "${shelf.id}:${it.id}" }) { video ->
                                    VideoCompactMediaRow(video = video)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchPartFourPane(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appContainer = remember(context) {
        (context.applicationContext as FlowApplication).appContainer
    }
    val scope = rememberCoroutineScope()
    val textFieldState = remember { TextFieldState() }
    val history by appContainer.searchHistoryRepository
        .getSearchHistoryFlow(SearchHistoryScope.VIDEO)
        .collectAsStateWithLifecycle(emptyList())
    val hidden by appContainer.hiddenContentStore.hidden.collectAsStateWithLifecycle()
    val shortsEnabled by appContainer.playerPreferences.shortsContentEnabled.collectAsStateWithLifecycle(true)

    var submittedQuery by remember { mutableStateOf<String?>(null) }
    var exactQuery by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(SearchFilter.DEFAULT) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var isGridMode by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf<List<SearchSuggestion>>(emptyList()) }
    var correction by remember { mutableStateOf<SearchCorrection?>(null) }

    LaunchedEffect(Unit) {
        runCatching { appContainer.searchSuggestionsRepository.warm() }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { current ->
            if (submittedQuery == null || current != submittedQuery) {
                delay(180)
                val loaded = runCatching { appContainer.searchSuggestionsRepository.suggestions(current) }.getOrNull()
                if (loaded != null) suggestions = loaded
            }
        }
    }

    val removeHistoryItem = rememberSearchHistoryRemoval(
        onDelete = { item ->
            scope.launch { appContainer.searchHistoryRepository.deleteSearchItem(item.id, SearchHistoryScope.VIDEO) }
        },
        onRestore = { item ->
            scope.launch { appContainer.searchHistoryRepository.importSearches(listOf(item), SearchHistoryScope.VIDEO) }
        },
    )

    fun submitSearch(
        query: String,
        exact: Boolean = false,
        type: SearchType = SearchType.TEXT,
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        textFieldState.setTextAndPlaceCursorAtEnd(trimmed)
        submittedQuery = trimmed
        exactQuery = exact
        correction = null
        scope.launch {
            appContainer.searchHistoryRepository.saveSearchQuery(trimmed, type = type, scope = SearchHistoryScope.VIDEO, filters = filter.takeUnless { it.isDefault })
        }
    }

    BackHandler(enabled = submittedQuery != null) {
        submittedQuery = null
    }

    Column(modifier = modifier.fillMaxSize()) {
        SearchTopBar(
            textFieldState = textFieldState,
            onSearch = { submitSearch(it) },
            onBack = {
                if (submittedQuery != null) {
                    submittedQuery = null
                } else {
                    onBack()
                }
            },
            onVoiceSearch = null,
            onFieldFocused = { },
            actions =
                if (submittedQuery != null) {
                    {
                        SearchTopBarActions(
                            activeFilterCount = filter.activeCount,
                            isGridMode = isGridMode,
                            onOpenFilters = { showFilterDialog = true },
                            onToggleGridMode = { isGridMode = !isGridMode },
                        )
                    }
                } else {
                    null
                },
            modifier = Modifier.testTag("search_top_bar"),
        )

        val activeQuery = submittedQuery
        if (activeQuery == null) {
            SearchSuggestionsPanel(
                query = textFieldState.text.toString(),
                history = history,
                suggestions = suggestions,
                onSubmit = { submitSearch(it, type = SearchType.SUGGESTION) },
                onHistorySelect = { item ->
                    item.filters?.let { filter = it }
                    submitSearch(item.query, type = item.type)
                },
                onFill = { text -> textFieldState.setTextAndPlaceCursorAtEnd(text) },
                onDeleteHistoryItem = removeHistoryItem,
                onClearHistory = {
                    scope.launch { appContainer.searchHistoryRepository.clearSearchHistory(SearchHistoryScope.VIDEO) }
                },
            )
        } else {
            SearchFilterBar(
                filter = filter,
                shortsEnabled = shortsEnabled,
                onFilterChange = { filter = it },
            )
            correction?.let { corr ->
                SearchCorrectionRow(
                    correction = corr,
                    onSearchExactly = { submitSearch(it, exact = true) },
                    onSearchCorrected = { submitSearch(it, exact = false) },
                )
            }

            val watchedLookup = remember(appContainer) {
                WatchedVideoLookup { videos ->
                    val ids = videos.map { it.id }
                    if (ids.isEmpty()) emptySet()
                    else {
                        appContainer.viewHistory
                            .readProgressRows(ids)
                            .filter { WatchedThreshold.PERCENT_90.isWatched(it.position, it.duration) }
                            .mapTo(HashSet()) { it.videoId }
                    }
                }
            }
            val searchFlow = remember(activeQuery, filter, exactQuery, shortsEnabled) {
                Pager(
                    config = PagingConfig(pageSize = 20, prefetchDistance = 6, enablePlaceholders = false),
                    pagingSourceFactory = {
                        SearchPagingSource(
                            query = activeQuery,
                            filter = filter,
                            shortsEnabled = shortsEnabled,
                            onHeader = { header -> correction = header.correction },
                            watchedVideos = watchedLookup,
                            exactQuery = exactQuery,
                            exclusions = { hidden.asExclusions() },
                        )
                    },
                ).flow
            }
            val results = searchFlow.collectAsLazyPagingItems()
            when (val refresh = results.loadState.refresh) {
                is LoadState.Loading -> CenteredSpinner()
                is LoadState.Error -> FlowErrorState(
                    error = stringResource(LoadErrorKind.of(refresh.error).messageRes(R.string.error_failed_to_load_videos)),
                    onRetry = { results.retry() },
                )
                is LoadState.NotLoading -> {
                    if (results.itemCount == 0) {
                        FlowEmptyState(
                            title = stringResource(R.string.search_empty_prompt),
                            icon = Icons.Outlined.Search,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            items(results.itemCount) { index ->
                                when (val item = results[index]) {
                                    is SearchResultItem.VideoResult -> VideoCompactMediaRow(video = item.video)
                                    is SearchResultItem.ChannelResult -> {
                                        MediaRow(
                                            title = item.channel.name,
                                            subtitle = if (item.channel.subscriberCount > 0) {
                                                formatSubscriberCount(item.channel.subscriberCount)
                                            } else {
                                                item.channel.handle.takeIf(String::isNotBlank)
                                            },
                                        ) {
                                            AsyncImage(
                                                model = item.channel.thumbnailUrl,
                                                contentDescription = item.channel.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(56.dp).clip(CircleShape),
                                            )
                                        }
                                    }
                                    is SearchResultItem.PlaylistResult -> {
                                        MediaRow(
                                            title = item.playlist.name,
                                            subtitle = "${item.playlist.videoCount} videos",
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(120.dp)
                                                    .aspectRatio(16f / 9f)
                                                    .clip(MaterialTheme.shapes.small)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                AsyncImage(
                                                    model = item.playlist.thumbnailUrl,
                                                    contentDescription = item.playlist.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                    }
                                    is SearchResultItem.ShelfResult -> {
                                        item.title?.let { title ->
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                            )
                                        }
                                        if (item.videos.isNotEmpty()) {
                                            LazyRow(
                                                contentPadding = PaddingValues(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                items(item.videos, key = { "${item.id}:${it.id}" }) { vid ->
                                                    Column(modifier = Modifier.width(160.dp)) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .aspectRatio(16f / 9f)
                                                                .clip(MaterialTheme.shapes.small)
                                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                                        ) {
                                                            AsyncImage(
                                                                model = vid.thumbnailUrl,
                                                                contentDescription = vid.title,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize(),
                                                            )
                                                            VideoStatusBadge(
                                                                isLive = vid.isLive,
                                                                isUpcoming = vid.isUpcoming,
                                                                durationSeconds = vid.duration,
                                                                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                                                            )
                                                        }
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = vid.title,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    null -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterDialog) {
        SearchFilterDialog(
            filter = filter,
            shortsEnabled = shortsEnabled,
            onApply = { updated ->
                filter = updated
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false },
        )
    }
}

@Composable
private fun PagingFeedList(items: androidx.paging.compose.LazyPagingItems<FeedItem>) {
    when (val refresh = items.loadState.refresh) {
        is LoadState.Loading -> CenteredSpinner()
        is LoadState.Error -> FlowErrorState(
            error = stringResource(LoadErrorKind.of(refresh.error).messageRes(R.string.error_failed_to_load_videos)),
            onRetry = { items.retry() },
        )
        is LoadState.NotLoading -> {
            if (items.itemCount == 0) {
                FlowEmptyState(title = stringResource(R.string.error_no_videos_for_category))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(items.itemCount) { index ->
                        when (val feedItem = items[index]) {
                            is FeedItem.VideoItem -> VideoCompactMediaRow(video = feedItem.video)
                            is FeedItem.ShortItem -> VideoCompactMediaRow(video = feedItem.video)
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoFeedList(videos: List<Video>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(videos, key = { it.id }) { video ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    VideoStatusBadge(
                        isLive = video.isLive,
                        isUpcoming = video.isUpcoming,
                        durationSeconds = video.duration,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = video.channelThumbnailUrl.ifBlank { null },
                        contentDescription = video.channelName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        val meta = buildList {
                            if (video.channelName.isNotBlank()) add(video.channelName)
                            if (video.viewCount > 0) add(formatViewCount(video.viewCount))
                            if (video.uploadDate.isNotBlank()) add(video.uploadDate)
                        }.joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoCompactMediaRow(
    video: Video,
    leading: (@Composable () -> Unit)? = null,
) {
    val meta = buildList {
        if (video.channelName.isNotBlank()) add(video.channelName)
        if (video.viewCount > 0) add(formatViewCount(video.viewCount))
        if (video.uploadDate.isNotBlank()) add(video.uploadDate)
    }.joinToString(" · ").takeIf { it.isNotBlank() }

    MediaRow(
        title = video.title,
        subtitle = meta,
        leading = leading,
    ) {
        Box(
            modifier = Modifier
                .width(140.dp)
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            VideoStatusBadge(
                isLive = video.isLive,
                isUpcoming = video.isUpcoming,
                durationSeconds = video.duration,
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
            )
        }
    }
}

@Composable
private fun CenteredSpinner() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}
