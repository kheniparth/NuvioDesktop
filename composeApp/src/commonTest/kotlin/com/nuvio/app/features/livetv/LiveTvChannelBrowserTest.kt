package com.nuvio.app.features.livetv

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LiveTvChannelBrowserTest {

    private val channel1 = LiveTvChannel(
        id = "ch1",
        name = "Channel One",
        streamUrl = "http://stream1",
        group = "Sports",
        epgId = "ch1-epg",
    )

    private val channel2 = LiveTvChannel(
        id = "ch2",
        name = "Channel Two",
        streamUrl = "http://stream2",
        group = "News",
    )

    private val channel3 = LiveTvChannel(
        id = "ch3",
        name = "Channel Three",
        streamUrl = "http://stream3",
        group = null,
    )

    private val channel4 = LiveTvChannel(
        id = "ch4",
        name = "Channel Four",
        streamUrl = "http://stream4",
        group = "Sports",
    )

    private val channel5 = LiveTvChannel(
        id = "ch5",
        name = "Alpha Channel",
        streamUrl = "http://stream5",
        group = "Movies",
    )

    private val program1 = LiveTvEpgProgram(
        title = "Program 1",
        startMillis = 1000L,
        endMillis = 2000L,
    )

    private val program2 = LiveTvEpgProgram(
        title = "Program 2",
        startMillis = 2000L,
        endMillis = 3000L,
    )

    private val program3 = LiveTvEpgProgram(
        title = "Program 3",
        startMillis = 3000L,
        endMillis = 4000L,
    )

    @Test
    fun categoriesOrderCorrectly() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
            favoriteChannelIds = setOf("ch1", "ch2"),
            recentChannelIds = listOf("ch3"),
        )

        val categories = liveTvCategories(
            state = state,
            allLabel = "All",
            favoritesLabel = "Favourites",
            recentLabel = "Recent",
            uncategorizedLabel = "Uncategorised",
        )

        assertEquals(6, categories.size)
        assertEquals("all", categories[0].key)
        assertEquals("All", categories[0].label)
        assertEquals("favorites", categories[1].key)
        assertEquals("Favourites", categories[1].label)
        assertEquals("recent", categories[2].key)
        assertEquals("Recent", categories[2].label)
        assertEquals("uncategorized", categories[3].key)
        assertEquals("Uncategorised", categories[3].label)
        assertEquals("Movies", categories[4].label)
        assertEquals("Sports", categories[5].label)
    }

    @Test
    fun categoriesExcludeEmptyFavoritesAndRecents() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2),
            favoriteChannelIds = emptySet(),
            recentChannelIds = emptyList(),
        )

        val categories = liveTvCategories(
            state = state,
            allLabel = "All",
            favoritesLabel = "Favourites",
            recentLabel = "Recent",
            uncategorizedLabel = "Uncategorised",
        )

        assertEquals(4, categories.size)
        assertEquals("all", categories[0].key)
        assertEquals("uncategorized", categories[1].key)
        assertEquals("News", categories[2].label)
        assertEquals("Sports", categories[3].label)
    }

    @Test
    fun categoriesFilterDuplicatesByCase() {
        val state = LiveTvUiState(
            channels = listOf(
                channel1.copy(group = "Sports"),
                channel2.copy(group = "sports"),
                channel3.copy(group = "SPORTS"),
            ),
        )

        val categories = liveTvCategories(
            state = state,
            allLabel = "All",
            favoritesLabel = "Favourites",
            recentLabel = "Recent",
            uncategorizedLabel = "Uncategorised",
        )

        val sportsCat = categories.find { it.label == "Sports" || it.label.lowercase() == "sports" }
        assertEquals(1, categories.filter { it.label.lowercase() == "sports" }.size)
    }

    @Test
    fun channelsFilterAllCategory() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "all",
        )

        assertEquals(5, channels.size)
    }

    @Test
    fun channelsFilterByFavorite() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
            favoriteChannelIds = setOf("ch1", "ch4"),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "favorites",
        )

        assertEquals(2, channels.size)
        assertTrue(channels.all { it.id in listOf("ch1", "ch4") })
    }

    @Test
    fun channelsFilterByRecent() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
            recentChannelIds = listOf("ch3", "ch1", "ch2"),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "recent",
        )

        assertEquals(3, channels.size)
        assertEquals("ch3", channels[0].id)
        assertEquals("ch1", channels[1].id)
        assertEquals("ch2", channels[2].id)
    }

    @Test
    fun channelsRecentMaintainsOrder() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
            recentChannelIds = listOf("ch5", "ch2", "ch1"),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "recent",
        )

        assertEquals(3, channels.size)
        assertEquals("ch5", channels[0].id)
        assertEquals("ch2", channels[1].id)
        assertEquals("ch1", channels[2].id)
    }

    @Test
    fun channelsFilterByUncategorized() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "uncategorized",
            uncategorizedLabel = "Uncategorised",
        )

        assertEquals(1, channels.size)
        assertEquals("ch3", channels[0].id)
    }

    @Test
    fun channelsFilterByCategory() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "Sports",
        )

        assertEquals(2, channels.size)
        assertTrue(channels.all { it.group == "Sports" })
    }

    @Test
    fun channelsFilterByCategoryIgnoresCase() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "SPORTS",
        )

        assertEquals(2, channels.size)
        assertTrue(channels.all { it.group == "Sports" })
    }

    @Test
    fun channelsSearchByName() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "all",
            query = "One",
        )

        assertEquals(1, channels.size)
        assertEquals("ch1", channels[0].id)
    }

    @Test
    fun channelsSearchByNameCaseInsensitive() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "all",
            query = "CHANNEL",
        )

        assertEquals(5, channels.size)
    }

    @Test
    fun channelsSearchByCategory() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "all",
            query = "Sports",
        )

        assertEquals(2, channels.size)
    }

    @Test
    fun channelsSearchByPlaylistName() {
        val state = LiveTvUiState(
            channels = listOf(
                channel1.copy(playlistName = "SportsList"),
                channel2,
            ),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "all",
            query = "SportsList",
        )

        assertEquals(1, channels.size)
        assertEquals("ch1", channels[0].id)
    }

    @Test
    fun channelsSearchWhitespace() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "all",
            query = "   ",
        )

        assertEquals(3, channels.size)
    }

    @Test
    fun channelsAllResultsAreSorted() {
        val state = LiveTvUiState(
            channels = listOf(channel5, channel1, channel3, channel2, channel4),
        )

        val channels = liveTvChannelsFor(
            state = state,
            categoryKey = "all",
        )

        assertEquals("Alpha Channel", channels[0].name)
        assertEquals("Channel Four", channels[1].name)
        assertEquals("Channel One", channels[2].name)
        assertEquals("Channel Three", channels[3].name)
        assertEquals("Channel Two", channels[4].name)
    }

    @Test
    fun nowNextLookupByEpgId() {
        val state = LiveTvUiState(
            channels = listOf(channel1),
            epgPrograms = mapOf(
                "ch1-epg" to listOf(program1, program2, program3),
            ),
        )

        val nowNext = liveTvNowNext(
            state = state,
            channel = channel1,
            nowMillis = 1500L,
        )

        assertEquals("Program 1", nowNext.now?.title)
        assertEquals("Program 2", nowNext.next?.title)
    }

    @Test
    fun nowNextLookupByChannelId() {
        val chNoEpgId = channel2.copy(epgId = null)
        val state = LiveTvUiState(
            channels = listOf(chNoEpgId),
            epgPrograms = mapOf(
                "ch2" to listOf(program1, program2, program3),
            ),
        )

        val nowNext = liveTvNowNext(
            state = state,
            channel = chNoEpgId,
            nowMillis = 2500L,
        )

        assertEquals("Program 2", nowNext.now?.title)
        assertEquals("Program 3", nowNext.next?.title)
    }

    @Test
    fun nowNextNoEpgData() {
        val state = LiveTvUiState(
            channels = listOf(channel1),
            epgPrograms = emptyMap(),
        )

        val nowNext = liveTvNowNext(
            state = state,
            channel = channel1,
            nowMillis = 1500L,
        )

        assertNull(nowNext.now)
        assertNull(nowNext.next)
    }

    @Test
    fun nowNextAtBoundaries() {
        val state = LiveTvUiState(
            channels = listOf(channel1),
            epgPrograms = mapOf(
                "ch1-epg" to listOf(program1, program2, program3),
            ),
        )

        val beforeStart = liveTvNowNext(
            state = state,
            channel = channel1,
            nowMillis = 500L,
        )

        assertNull(beforeStart.now)
        assertEquals("Program 1", beforeStart.next?.title)

        val atStart = liveTvNowNext(
            state = state,
            channel = channel1,
            nowMillis = 1000L,
        )

        assertEquals("Program 1", atStart.now?.title)

        val afterEnd = liveTvNowNext(
            state = state,
            channel = channel1,
            nowMillis = 4000L,
        )

        assertNull(afterEnd.now)
        assertNull(afterEnd.next)
    }

    @Test
    fun channelBlankGroupTreatedAsUncategorized() {
        val chBlank = channel1.copy(group = "   ")
        val state = LiveTvUiState(
            channels = listOf(chBlank, channel2, channel3),
        )

        val uncategorized = liveTvChannelsFor(
            state = state,
            categoryKey = "uncategorized",
            uncategorizedLabel = "Uncategorised",
        )

        assertEquals(2, uncategorized.size)
        assertTrue(uncategorized.any { it.id == "ch1" })
        assertTrue(uncategorized.any { it.id == "ch3" })
    }

    @Test
    fun channelGroupWithWhitespaceTrimed() {
        val chWhitespace = channel1.copy(group = "  Sports  ")
        val state = LiveTvUiState(
            channels = listOf(chWhitespace, channel4),
        )

        val categories = liveTvCategories(
            state = state,
            allLabel = "All",
            favoritesLabel = "Favourites",
            recentLabel = "Recent",
            uncategorizedLabel = "Uncategorised",
        )

        val sportsCategories = categories.filter { it.label == "Sports" }
        assertEquals(1, sportsCategories.size)
    }

    @Test
    fun favoritesAndRecentsWithSearchQuery() {
        val state = LiveTvUiState(
            channels = listOf(channel1, channel2, channel3, channel4, channel5),
            favoriteChannelIds = setOf("ch1", "ch2", "ch5"),
            recentChannelIds = listOf("ch1", "ch3"),
        )

        val favoriteChannels = liveTvChannelsFor(
            state = state,
            categoryKey = "favorites",
            query = "Channel",
        )

        assertEquals(3, favoriteChannels.size)

        val recentChannels = liveTvChannelsFor(
            state = state,
            categoryKey = "recent",
            query = "Three",
        )

        assertEquals(1, recentChannels.size)
        assertEquals("ch3", recentChannels[0].id)
    }
}
