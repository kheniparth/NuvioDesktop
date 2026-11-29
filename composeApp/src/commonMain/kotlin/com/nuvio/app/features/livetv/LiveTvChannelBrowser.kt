package com.nuvio.app.features.livetv

data class LiveTvCategory(
    val key: String,
    val label: String,
)

data class LiveTvNowNext(
    val now: LiveTvEpgProgram?,
    val next: LiveTvEpgProgram?,
)

fun liveTvCategories(
    state: LiveTvUiState,
    allLabel: String,
    favoritesLabel: String,
    recentLabel: String,
    uncategorizedLabel: String,
): List<LiveTvCategory> {
    val recentSet = state.recentChannelIds.toSet()
    val favoriteAndRecentIds = state.favoriteChannelIds + recentSet

    val categoryNames = state.channels
        .mapNotNull { channel -> channel.group?.trim()?.takeIf(String::isNotBlank) }
        .distinctBy { it.lowercase() }
        .filterNot { category ->
            category.equals(allLabel, ignoreCase = true) ||
                category.equals(favoritesLabel, ignoreCase = true) ||
                category.equals(recentLabel, ignoreCase = true) ||
                category.equals(uncategorizedLabel, ignoreCase = true)
        }
        .filter { category ->
            state.channels
                .filter { channel -> channel.group?.trim()?.equals(category, ignoreCase = true) == true }
                .any { channel -> channel.id !in favoriteAndRecentIds }
        }
        .sortedBy { it.lowercase() }

    return buildList {
        add(LiveTvCategory(key = "all", label = allLabel))
        if (state.favoriteChannelIds.isNotEmpty()) {
            add(LiveTvCategory(key = "favorites", label = favoritesLabel))
        }
        if (state.recentChannelIds.isNotEmpty()) {
            add(LiveTvCategory(key = "recent", label = recentLabel))
        }
        add(LiveTvCategory(key = "uncategorized", label = uncategorizedLabel))
        categoryNames.forEach { category ->
            add(LiveTvCategory(key = category, label = category))
        }
    }
}

fun liveTvChannelsFor(
    state: LiveTvUiState,
    categoryKey: String,
    query: String = "",
    uncategorizedLabel: String = "Uncategorised",
): List<LiveTvChannel> {
    val normalizedQuery = query.trim().lowercase()
    val recentOrder = state.recentChannelIds.withIndex().associate { (index, id) -> id to index }

    val filtered = state.channels
        .asSequence()
        .filter { channel ->
            when (categoryKey) {
                "all" -> true
                "favorites" -> channel.id in state.favoriteChannelIds
                "recent" -> channel.id in recentOrder
                "uncategorized" -> categoryNameForChannel(channel, uncategorizedLabel) == uncategorizedLabel
                else -> categoryNameForChannel(channel, uncategorizedLabel).equals(categoryKey, ignoreCase = true)
            }
        }
        .filter { channel ->
            normalizedQuery.isBlank() ||
                channel.name.lowercase().contains(normalizedQuery) ||
                categoryNameForChannel(channel, uncategorizedLabel).lowercase().contains(normalizedQuery) ||
                channel.playlistName.orEmpty().lowercase().contains(normalizedQuery)
        }

    return if (categoryKey == "recent") {
        filtered.sortedBy { recentOrder[it.id] ?: Int.MAX_VALUE }.toList()
    } else {
        filtered.sortedBy { it.name.lowercase() }.toList()
    }
}

fun liveTvNowNext(
    state: LiveTvUiState,
    channel: LiveTvChannel,
    nowMillis: Long,
): LiveTvNowNext {
    val epgKey = channel.epgId?.trim()?.takeIf(String::isNotBlank)?.let { it.lowercase() }
    val programs = if (epgKey != null) {
        state.epgPrograms[epgKey].orEmpty()
    } else {
        state.epgPrograms[channel.id.lowercase()].orEmpty()
    }

    val now = programs.firstOrNull { it.isAiringAt(nowMillis) }
    val next = programs.firstOrNull { it.startMillis >= nowMillis }

    return LiveTvNowNext(now = now, next = next)
}

private fun categoryNameForChannel(
    channel: LiveTvChannel,
    uncategorizedLabel: String,
): String = channel.group?.trim()?.takeIf(String::isNotBlank) ?: uncategorizedLabel
