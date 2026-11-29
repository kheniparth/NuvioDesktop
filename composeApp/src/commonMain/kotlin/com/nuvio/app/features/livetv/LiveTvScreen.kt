package com.nuvio.app.features.livetv

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.home.components.HomeEmptyStateCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_retry
import nuvio.composeapp.generated.resources.live_tv_guide_empty_message
import nuvio.composeapp.generated.resources.live_tv_guide_empty_title
import nuvio.composeapp.generated.resources.live_tv_no_matching_channels_message
import nuvio.composeapp.generated.resources.live_tv_no_matching_channels_title
import nuvio.composeapp.generated.resources.live_tv_on_demand_empty_message
import nuvio.composeapp.generated.resources.live_tv_on_demand_empty_title
import nuvio.composeapp.generated.resources.live_tv_on_demand_load_failed
import nuvio.composeapp.generated.resources.live_tv_on_demand_movies
import nuvio.composeapp.generated.resources.live_tv_on_demand_search_placeholder
import nuvio.composeapp.generated.resources.live_tv_on_demand_series
import nuvio.composeapp.generated.resources.live_tv_on_demand_unavailable_message
import nuvio.composeapp.generated.resources.live_tv_on_demand_unavailable_title
import nuvio.composeapp.generated.resources.live_tv_section_channels
import nuvio.composeapp.generated.resources.live_tv_section_guide
import nuvio.composeapp.generated.resources.live_tv_section_on_demand
import nuvio.composeapp.generated.resources.live_tv_section_sports
import nuvio.composeapp.generated.resources.live_tv_sports_filter_live
import nuvio.composeapp.generated.resources.live_tv_settings_epg_loading
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

private enum class LiveTvSection(val label: StringResource) {
    Channels(Res.string.live_tv_section_channels),
    Guide(Res.string.live_tv_section_guide),
    Sports(Res.string.live_tv_section_sports),
    OnDemand(Res.string.live_tv_section_on_demand),
}

private val LiveTvOnDemandGridGap = 10.dp

@Composable
fun LiveTvScreen(
    onChannelClick: (LiveTvChannel) -> Unit,
    onVodClick: (LiveTvVodPlayback) -> Unit = {},
) {
    LaunchedEffect(Unit) {
        LiveTvRepository.ensureChannelsLoaded()
    }

    val uiState by LiveTvRepository.uiState.collectAsState()
    var section by rememberSaveable { mutableStateOf(LiveTvSection.Channels) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryKey by rememberSaveable { mutableStateOf("all") }
    var selectedChannelId by rememberSaveable { mutableStateOf<String?>(null) }
    var guideSheetChannelId by rememberSaveable { mutableStateOf<String?>(null) }
    var sportsFilterKey by rememberSaveable { mutableStateOf(LIVE_TV_SPORTS_FILTER_ALL) }
    var vodKind by rememberSaveable { mutableStateOf(LiveTvVodKind.Movies) }
    var vodCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var seriesSheetItemId by rememberSaveable { mutableStateOf<String?>(null) }

    val onDemandState by LiveTvOnDemandRepository.uiState.collectAsState()
    val hasVodProvider = uiState.xtreamSettings.isEnabled && uiState.xtreamSettings.isConfigured

    val epgNowMillis = rememberLiveTvEpgNowMillis()
    val guideScrollState = rememberScrollState()
    val guideDensity = LocalDensity.current
    val guideWindowStart = remember(epgNowMillis / LIVE_TV_GUIDE_SLOT_MILLIS) {
        liveTvGuideWindowStart(epgNowMillis)
    }

    val categories = remember(uiState) {
        liveTvCategories(
            uiState,
            allLabel = "All",
            favoritesLabel = "Favourites",
            recentLabel = "Recent",
            uncategorizedLabel = "Uncategorised",
        )
    }

    val selectedChannels = remember(uiState, selectedCategoryKey, searchQuery) {
        liveTvChannelsFor(
            uiState,
            selectedCategoryKey,
            searchQuery,
            uncategorizedLabel = "Uncategorised",
        )
    }

    val guideChannels = remember(
        selectedChannels,
        uiState.epgPrograms,
        guideWindowStart,
        uiState.favoriteChannelIds,
    ) {
        selectedChannels
            .filter { liveTvGuideHasPrograms(uiState.epgPrograms[it.id], guideWindowStart) }
            .sortedByDescending { it.id in uiState.favoriteChannelIds }
    }

    LaunchedEffect(selectedCategoryKey) {
        selectedChannelId = null
        searchQuery = ""
    }

    LaunchedEffect(section, vodKind, hasVodProvider) {
        if (section == LiveTvSection.OnDemand && hasVodProvider) {
            LiveTvOnDemandRepository.ensureLoaded(vodKind)
        }
    }

    LaunchedEffect(section) {
        if (section != LiveTvSection.OnDemand) {
            LiveTvOnDemandRepository.cancelActiveLoads()
        }
    }

    val vodCatalog = onDemandState.catalog(vodKind)
    val visibleVod = remember(vodCatalog.catalog.items, vodCategoryId, searchQuery) {
        filterLiveTvVodItems(vodCatalog.catalog.items, vodCategoryId, searchQuery)
    }

    val seriesSheetItem = remember(seriesSheetItemId, vodCatalog.catalog.items) {
        seriesSheetItemId?.let { id -> vodCatalog.catalog.items.firstOrNull { it.id == id } }
    }

    LaunchedEffect(section, guideWindowStart, guideChannels.isNotEmpty()) {
        if (section != LiveTvSection.Guide || guideChannels.isEmpty()) return@LaunchedEffect
        withTimeoutOrNull(3_000L) {
            snapshotFlow { guideScrollState.maxValue }.first { it in 1 until Int.MAX_VALUE }
        }
        val minutesBeforeNow = ((epgNowMillis - guideWindowStart) / 60_000L - 15L).coerceAtLeast(0L)
        val target = with(guideDensity) {
            (LiveTvGuideDpPerMinute * minutesBeforeNow.toFloat()).roundToPx()
        }
        guideScrollState.scrollTo(target)
    }

    val sportsState by LiveTvSportsRepository.uiState.collectAsState()

    // Scores load only while the Sports section is visible; the poll refreshes live events and
    // stops (cancelling in-flight work) as soon as the section is left.
    LaunchedEffect(section) {
        if (section != LiveTvSection.Sports) {
            LiveTvSportsRepository.cancel()
            return@LaunchedEffect
        }
        while (true) {
            LiveTvSportsRepository.refreshIfStale()
            delay(30_000L)
        }
    }
    DisposableEffect(Unit) {
        onDispose { LiveTvSportsRepository.cancel() }
    }

    val sportsMatches by produceState(
        initialValue = emptyMap<String, List<LiveTvChannel>>(),
        sportsState.events,
        uiState.channels,
        section == LiveTvSection.Sports,
    ) {
        if (section != LiveTvSection.Sports) return@produceState
        value = withContext(Dispatchers.Default) {
            val events = sportsState.events
            val matched = matchSportsChannelsOnce(events, uiState.channels)
            events.mapIndexed { index, event -> "${event.league.id}:${event.id}" to matched[index] }.toMap()
        }
    }
    val sportsLiveLabel = stringResource(Res.string.live_tv_sports_filter_live)
    val sportsCategories = remember(sportsState.events, sportsLiveLabel) {
        liveTvSportsCategories(sportsState.events, allLabel = "All", liveLabel = sportsLiveLabel)
    }
    val visibleSports = remember(sportsState.events, sportsFilterKey) {
        liveTvSportsFilteredEvents(sportsState.events, sportsFilterKey)
    }
    LaunchedEffect(sportsCategories) {
        if (sportsCategories.none { it.key == sportsFilterKey }) {
            sportsFilterKey = LIVE_TV_SPORTS_FILTER_ALL
        }
    }

    val playChannel: (LiveTvChannel) -> Unit = { channel ->
        selectedChannelId = channel.id
        LiveTvRepository.markChannelWatched(channel)
        onChannelClick(channel)
    }

    val guideSheetChannel = remember(guideSheetChannelId, uiState.channels) {
        guideSheetChannelId?.let { id -> uiState.channels.firstOrNull { it.id == id } }
    }

    when {
        uiState.isLoading && uiState.channels.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading channels...")
            }
        }
        uiState.errorMessage != null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp),
                ) {
                    Text(uiState.errorMessage!!)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { LiveTvRepository.refresh() }) {
                        Text("Retry")
                    }
                }
            }
        }
        else -> {
            Column(modifier = Modifier.fillMaxSize()) {
                LiveTvSectionTabs(
                    selected = section,
                    onSelected = { selected ->
                        if (selected != section) {
                            searchQuery = ""
                            section = selected
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    when {
                        section == LiveTvSection.OnDemand && hasVodProvider -> {
                            VodLeftColumn(
                                vodKind = vodKind,
                                onKindSelected = { kind ->
                                    if (kind != vodKind) {
                                        vodKind = kind
                                        vodCategoryId = null
                                    }
                                },
                                categories = vodCatalog.catalog.categories,
                                selectedCategoryId = vodCategoryId,
                                onCategorySelected = { vodCategoryId = it },
                                moviesLabel = stringResource(Res.string.live_tv_on_demand_movies),
                                seriesLabel = stringResource(Res.string.live_tv_on_demand_series),
                                allLabel = "All",
                                modifier = Modifier
                                    .width(240.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                        }

                        section == LiveTvSection.Sports -> {
                            CategoriesColumn(
                                categories = sportsCategories,
                                selectedCategory = sportsFilterKey,
                                onCategoryClick = { sportsFilterKey = it.key },
                                modifier = Modifier
                                    .width(240.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                        }

                        section == LiveTvSection.Channels || section == LiveTvSection.Guide -> {
                            CategoriesColumn(
                                categories = categories,
                                selectedCategory = selectedCategoryKey,
                                onCategoryClick = { selectedCategoryKey = it.key },
                                modifier = Modifier
                                    .width(240.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                        }
                    }

                    when (section) {
                        LiveTvSection.Channels -> {
                            ChannelsColumn(
                                channels = selectedChannels,
                                uiState = uiState,
                                selectedChannelId = selectedChannelId,
                                onChannelClick = playChannel,
                                onChannelSelect = { channel -> selectedChannelId = channel.id },
                                onToggleFavorite = { LiveTvRepository.toggleFavoriteChannel(it.id) },
                                searchQuery = searchQuery,
                                onSearchChange = { searchQuery = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                        LiveTvSection.Guide -> {
                            GuideColumn(
                                channels = guideChannels,
                                uiState = uiState,
                                selectedChannelsEmpty = selectedChannels.isEmpty(),
                                scrollState = guideScrollState,
                                windowStart = guideWindowStart,
                                nowMillis = epgNowMillis,
                                onChannelClick = playChannel,
                                onProgramClick = { channel, program ->
                                    if (program.isAiringAt(epgNowMillis)) {
                                        playChannel(channel)
                                    } else {
                                        guideSheetChannelId = channel.id
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(end = 12.dp),
                            )
                        }
                        LiveTvSection.Sports -> {
                            SportsColumn(
                                state = sportsState,
                                events = visibleSports,
                                matchedChannels = sportsMatches,
                                nowMillis = epgNowMillis,
                                onChannelClick = playChannel,
                                onRetry = { LiveTvSportsRepository.refresh() },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                        LiveTvSection.OnDemand -> {
                            OnDemandColumn(
                                hasVodProvider = hasVodProvider,
                                vodCatalog = vodCatalog,
                                visibleVod = visibleVod,
                                searchQuery = searchQuery,
                                onSearchChange = { searchQuery = it },
                                onRetry = { LiveTvOnDemandRepository.refresh(vodKind) },
                                onItemClick = { item ->
                                    when (item.kind) {
                                        LiveTvVodKind.Movies ->
                                            LiveTvOnDemandRepository.moviePlayback(item)?.let(onVodClick)
                                        LiveTvVodKind.Series -> seriesSheetItemId = item.id
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }

            seriesSheetItem?.let { series ->
                LiveTvSeriesSheet(
                    series = series,
                    onEpisodeClick = { episode ->
                        seriesSheetItemId = null
                        onVodClick(LiveTvOnDemandRepository.episodePlayback(series, episode))
                    },
                    onDismiss = { seriesSheetItemId = null },
                )
            }

            guideSheetChannel?.let { channel ->
                LiveTvEpgGuideSheet(
                    channel = channel,
                    programs = uiState.epgPrograms[channel.id].orEmpty(),
                    nowMillis = epgNowMillis,
                    onPlayClick = {
                        guideSheetChannelId = null
                        playChannel(channel)
                    },
                    onDismiss = { guideSheetChannelId = null },
                )
            }
        }
    }
}

@Composable
private fun LiveTvSectionTabs(
    selected: LiveTvSection,
    onSelected: (LiveTvSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(top = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiveTvSection.entries.forEach { item ->
            val isSelected = item == selected
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelected(item) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(item.label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) tokens.colors.textPrimary else tokens.colors.textMuted,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isSelected) tokens.colors.accent else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun GuideColumn(
    channels: List<LiveTvChannel>,
    uiState: LiveTvUiState,
    selectedChannelsEmpty: Boolean,
    scrollState: ScrollState,
    windowStart: Long,
    nowMillis: Long,
    onChannelClick: (LiveTvChannel) -> Unit,
    onProgramClick: (LiveTvChannel, LiveTvEpgProgram) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(top = 4.dp)) {
        when {
            channels.isNotEmpty() -> {
                LiveTvGuideTimeRuler(
                    scrollState = scrollState,
                    windowStart = windowStart,
                    nowMillis = nowMillis,
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    liveTvGuideRows(
                        channels = channels,
                        epgPrograms = uiState.epgPrograms,
                        scrollState = scrollState,
                        windowStart = windowStart,
                        nowMillis = nowMillis,
                        onChannelClick = onChannelClick,
                        onProgramClick = onProgramClick,
                    )
                }
            }
            uiState.isEpgLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(Res.string.live_tv_settings_epg_loading))
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(
                                if (selectedChannelsEmpty) {
                                    Res.string.live_tv_no_matching_channels_title
                                } else {
                                    Res.string.live_tv_guide_empty_title
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                if (selectedChannelsEmpty) {
                                    Res.string.live_tv_no_matching_channels_message
                                } else {
                                    Res.string.live_tv_guide_empty_message
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionPlaceholder(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VodLeftColumn(
    vodKind: LiveTvVodKind,
    onKindSelected: (LiveTvVodKind) -> Unit,
    categories: List<LiveTvVodCategory>,
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
    moviesLabel: String,
    seriesLabel: String,
    allLabel: String,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            CategoryRow(
                category = LiveTvCategory("kind:movies", moviesLabel),
                isSelected = vodKind == LiveTvVodKind.Movies,
                onClick = { onKindSelected(LiveTvVodKind.Movies) },
            )
        }
        item {
            CategoryRow(
                category = LiveTvCategory("kind:series", seriesLabel),
                isSelected = vodKind == LiveTvVodKind.Series,
                onClick = { onKindSelected(LiveTvVodKind.Series) },
            )
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item {
            CategoryRow(
                category = LiveTvCategory("cat:all", allLabel),
                isSelected = selectedCategoryId == null,
                onClick = { onCategorySelected(null) },
            )
        }
        items(categories, key = { it.id }) { category ->
            CategoryRow(
                category = LiveTvCategory("cat:${category.id}", category.name),
                isSelected = selectedCategoryId == category.id,
                onClick = { onCategorySelected(category.id) },
            )
        }
    }
}

@Composable
private fun OnDemandColumn(
    hasVodProvider: Boolean,
    vodCatalog: LiveTvVodCatalogState,
    visibleVod: List<LiveTvVodItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onRetry: () -> Unit,
    onItemClick: (LiveTvVodItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        !hasVodProvider -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                HomeEmptyStateCard(
                    title = stringResource(Res.string.live_tv_on_demand_unavailable_title),
                    message = stringResource(Res.string.live_tv_on_demand_unavailable_message),
                )
            }
        }

        vodCatalog.catalog.items.isEmpty() && (vodCatalog.isLoading || !vodCatalog.hasLoaded) -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        vodCatalog.catalog.items.isEmpty() && vodCatalog.errorMessage != null -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                HomeEmptyStateCard(
                    title = stringResource(Res.string.live_tv_on_demand_load_failed),
                    message = vodCatalog.errorMessage.orEmpty(),
                    actionLabel = stringResource(Res.string.action_retry),
                    onActionClick = onRetry,
                )
            }
        }

        visibleVod.isEmpty() -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                HomeEmptyStateCard(
                    title = stringResource(Res.string.live_tv_on_demand_empty_title),
                    message = stringResource(Res.string.live_tv_on_demand_empty_message),
                )
            }
        }

        else -> {
            BoxWithConstraints(modifier = modifier) {
                val vodColumns = ((maxWidth - 24.dp) / LiveTvVodMinCellWidth)
                    .toInt()
                    .coerceIn(3, 8)
                Column {
                    SearchField(
                        query = searchQuery,
                        onQueryChange = onSearchChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        placeholder = stringResource(Res.string.live_tv_on_demand_search_placeholder),
                    )
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(LiveTvOnDemandGridGap),
                    ) {
                        liveTvVodGrid(
                            items = visibleVod,
                            columns = vodColumns,
                            gap = LiveTvOnDemandGridGap,
                            onItemClick = onItemClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriesColumn(
    categories: List<LiveTvCategory>,
    selectedCategory: String,
    onCategoryClick: (LiveTvCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lazyListState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(selectedCategory) {
        val index = categories.indexOfFirst { it.key == selectedCategory }
        if (index >= 0) {
            lazyListState.animateScrollToItem(index)
        }
    }

    LazyColumn(
        state = lazyListState,
        modifier = modifier
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> {
                        val current = categories.indexOfFirst { it.key == selectedCategory }
                        if (current < categories.size - 1) {
                            onCategoryClick(categories[current + 1])
                        }
                        true
                    }
                    Key.DirectionUp -> {
                        val current = categories.indexOfFirst { it.key == selectedCategory }
                        if (current > 0) {
                            onCategoryClick(categories[current - 1])
                        }
                        true
                    }
                    else -> false
                }
            },
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(categories) { category ->
            CategoryRow(
                category = category,
                isSelected = category.key == selectedCategory,
                onClick = { onCategoryClick(category) },
            )
        }
    }
}

@Composable
private fun CategoryRow(
    category: LiveTvCategory,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isHovered -> MaterialTheme.colorScheme.surfaceContainerHigh
                    else -> Color.Transparent
                },
            )
            .clickable(interactionSource = interactionSource, indication = null) { onClick() },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = category.label,
            modifier = Modifier.padding(start = 12.dp),
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun ChannelsColumn(
    channels: List<LiveTvChannel>,
    uiState: LiveTvUiState,
    selectedChannelId: String?,
    onChannelClick: (LiveTvChannel) -> Unit,
    onChannelSelect: (LiveTvChannel) -> Unit,
    onToggleFavorite: (LiveTvChannel) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lazyListState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }
    var focusedIndex by remember { mutableStateOf(0) }

    LaunchedEffect(channels, selectedChannelId) {
        val index = channels.indexOfFirst { it.id == selectedChannelId }
        if (index >= 0) {
            lazyListState.animateScrollToItem(index)
            focusedIndex = index
        } else if (channels.isNotEmpty()) {
            focusedIndex = 0
        }
    }

    Column(modifier = modifier) {
        SearchField(
            query = searchQuery,
            onQueryChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            focusRequester = searchFocusRequester,
        )

        if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text("No channels found")
            }
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .focusable()
                    .onKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                        when (event.key) {
                            Key.DirectionDown -> {
                                if (focusedIndex < channels.size - 1) {
                                    focusedIndex++
                                    onChannelSelect(channels[focusedIndex])
                                }
                                true
                            }
                            Key.DirectionUp -> {
                                if (focusedIndex > 0) {
                                    focusedIndex--
                                    onChannelSelect(channels[focusedIndex])
                                }
                                true
                            }
                            Key.Enter -> {
                                if (focusedIndex in channels.indices) {
                                    onChannelClick(channels[focusedIndex])
                                }
                                true
                            }
                            else -> false
                        }
                    },
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(channels, key = { it.id }) { channel ->
                    ChannelRow(
                        channel = channel,
                        uiState = uiState,
                        isSelected = channel.id == selectedChannelId,
                        isFocused = channel.id == channels.getOrNull(focusedIndex)?.id,
                        onClick = { onChannelClick(channel) },
                        onSelect = { onChannelSelect(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    placeholder: String = "Search channels",
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )

            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Clear search",
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onQueryChange("") },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChannelRow(
    channel: LiveTvChannel,
    uiState: LiveTvUiState,
    isSelected: Boolean,
    isFocused: Boolean,
    onClick: () -> Unit,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val nowNext = remember(uiState, channel) {
        liveTvNowNext(uiState, channel, Clock.System.now().toEpochMilliseconds())
    }
    val isFavorite = channel.id in uiState.favoriteChannelIds

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isSelected || isFocused -> MaterialTheme.colorScheme.primaryContainer
                    isHovered -> MaterialTheme.colorScheme.surfaceContainerHigh
                    else -> MaterialTheme.colorScheme.surfaceContainer
                },
            )
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(interactionSource = interactionSource, indication = null) {
                onSelect()
                onClick()
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChannelLogo(
                channel = channel,
                modifier = Modifier.size(56.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (nowNext.now != null || nowNext.next != null) {
                    Text(
                        text = buildString {
                            if (nowNext.now != null) {
                                append("Now: ${nowNext.now.title}")
                            }
                            if (nowNext.next != null) {
                                if (isNotEmpty()) append(" • ")
                                append("Next: ${nowNext.next.title}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Icon(
                imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                modifier = Modifier
                    .size(20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        onToggleFavorite()
                    },
                tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ChannelLogo(
    channel: LiveTvChannel,
    modifier: Modifier = Modifier.size(64.dp),
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (!channel.logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = channel.logoUrl,
                contentDescription = channel.name,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Tv,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
