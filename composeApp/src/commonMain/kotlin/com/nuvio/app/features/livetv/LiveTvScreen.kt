package com.nuvio.app.features.livetv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlin.time.Clock

@Composable
fun LiveTvScreen(onChannelClick: (LiveTvChannel) -> Unit) {
    LaunchedEffect(Unit) {
        LiveTvRepository.ensureChannelsLoaded()
    }

    val uiState by LiveTvRepository.uiState.collectAsState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryKey by rememberSaveable { mutableStateOf("all") }
    var selectedChannelId by rememberSaveable { mutableStateOf<String?>(null) }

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

    LaunchedEffect(selectedCategoryKey) {
        selectedChannelId = null
        searchQuery = ""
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
            Row(modifier = Modifier.fillMaxSize()) {
                CategoriesColumn(
                    categories = categories,
                    selectedCategory = selectedCategoryKey,
                    onCategoryClick = { selectedCategoryKey = it.key },
                    modifier = Modifier
                        .width(240.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                )

                ChannelsColumn(
                    channels = selectedChannels,
                    uiState = uiState,
                    selectedChannelId = selectedChannelId,
                    onChannelClick = { channel ->
                        selectedChannelId = channel.id
                        LiveTvRepository.markChannelWatched(channel)
                        onChannelClick(channel)
                    },
                    onChannelSelect = { channel -> selectedChannelId = channel.id },
                    onToggleFavorite = { LiveTvRepository.toggleFavoriteChannel(it.id) },
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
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
