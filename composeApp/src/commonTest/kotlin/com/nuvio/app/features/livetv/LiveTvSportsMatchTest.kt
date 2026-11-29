package com.nuvio.app.features.livetv

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class LiveTvSportsMatchTest {

    @Test
    fun `normalize removes separators case and quality tokens`() {
        assertEquals("lal bos", normalizeSportsName("LAL @ BOS"))
        assertEquals("arsenal vs manchester city", normalizeSportsName("Arsenal  vs.  Manchester City [HD]"))
        assertEquals("sky sports f1", normalizeSportsName("Sky Sports F1 HD"))
        assertEquals("", normalizeSportsName("1080p 4K"))
    }

    @Test
    fun `nba matches full short and abbreviated team names`() {
        val event = event(
            "nba",
            "NBA",
            side("Los Angeles Lakers", "Lakers", "LAL"),
            side("Boston Celtics", "Celtics", "BOS"),
        )
        assertEquals(
            listOf("LAL @ BOS", "Lakers vs Celtics HD", "Los Angeles Lakers vs Boston Celtics"),
            names(event, listOf("Lakers vs Celtics HD", "LAL @ BOS", "Los Angeles Lakers vs Boston Celtics", "Lakers only", "News")),
        )
    }

    @Test
    fun `two letter abbreviations match nfl teams`() {
        val event = event(
            "nfl",
            "NFL",
            side("Kansas City Chiefs", "Chiefs", "KC"),
            side("Buffalo Bills", "Bills", "BUF"),
        )
        assertEquals(
            listOf("KC at BUF", "Chiefs at Bills"),
            names(event, listOf("Chiefs at Bills", "KC at BUF", "Chiefs only", "PACKERS")),
        )
    }

    @Test
    fun `soccer matches full short and abbreviated team names`() {
        val event = event(
            "eng.1",
            "Premier League",
            side("Arsenal", "Arsenal", "ARS"),
            side("Manchester City", "Man City", "MCI"),
        )
        assertEquals(
            listOf("ARS vs MCI", "Man City vs Arsenal", "Arsenal vs Manchester City"),
            names(event, listOf("Arsenal vs Manchester City", "Man City vs Arsenal", "ARS vs MCI", "Arsenal highlights")),
        )
    }

    @Test
    fun `broadcaster name matches when the teams do not`() {
        val event = event(
            "nba",
            "NBA",
            side("Los Angeles Lakers", "Lakers", "LAL"),
            side("Boston Celtics", "Celtics", "BOS"),
        ).copy(broadcasts = listOf("ESPN"))
        assertEquals(
            listOf("LAL @ BOS", "ESPN HD"),
            names(event, listOf("ESPN HD", "LAL @ BOS", "Weather")),
        )
    }

    @Test
    fun `noise tokens are ignored when matching a broadcaster`() {
        val event = event(
            "eng.1",
            "Premier League",
            side("Fulham", "Fulham", "FUL"),
            side("Everton", "Everton", "EVE"),
        ).copy(broadcasts = listOf("Sky Sports F1"))
        assertEquals(
            listOf("Sky Sports F1 HD"),
            names(event, listOf("Sky Sports F1 HD", "Weather")),
        )
    }

    @Test
    fun `visible events keep live upcoming within 48 hours and recent finished`() {
        val now = 1_700_000_000_000L
        val live = event("nba", "NBA", side("A", "Aaa", "AAA"), side("B", "Bbb", "BBB"))
            .copy(id = "live", state = LiveTvSportsState.Live, startMillis = now)
        val soon = live.copy(id = "soon", state = LiveTvSportsState.Upcoming, startMillis = now + 3_600_000)
        val later = live.copy(id = "later", state = LiveTvSportsState.Upcoming, startMillis = now + 72 * 3_600_000)
        val recentFinished = live.copy(id = "done", state = LiveTvSportsState.Finished, startMillis = now - 3_600_000)
        val oldFinished = live.copy(id = "old", state = LiveTvSportsState.Finished, startMillis = now - 20 * 3_600_000)
        assertEquals(
            listOf("live", "soon", "done"),
            visibleSportsEvents(listOf(oldFinished, later, recentFinished, soon, live), now).map { it.id },
        )
    }

    @Test
    fun `espn dates are requested one day at a time in us eastern`() {
        // 2026-11-17T02:00Z is still 2026-11-16 in New York.
        assertEquals(listOf("20261116", "20261117"), espnScoreboardDates(1_794_880_800_000L))
        // 2026-11-17T05:00Z is 2026-11-17 00:00 in New York.
        assertEquals(listOf("20261117", "20261118"), espnScoreboardDates(1_794_891_600_000L))
    }

    @Test
    fun `categories list All Live and only the leagues present in the events`() {
        val nba = event("nba", "NBA", side("A", "Aaa", "AAA"), side("B", "Bbb", "BBB"))
        val premier = event("eng.1", "Premier League", side("C", "Ccc", "CCC"), side("D", "Ddd", "DDD"))
            .copy(state = LiveTvSportsState.Upcoming)
        val categories = liveTvSportsCategories(listOf(nba, premier), allLabel = "All", liveLabel = "Live")
        assertEquals(listOf("all", "live", "eng.1", "nba"), categories.map { it.key })
        assertEquals(
            listOf("nba"),
            liveTvSportsFilteredEvents(listOf(nba, premier), "live").map { it.league.id },
        )
    }

    @Test
    fun `one matching pass returns a channel list per event`() = runTest {
        val nba = event("nba", "NBA", side("Los Angeles Lakers", "Lakers", "LAL"), side("Boston Celtics", "Celtics", "BOS"))
        val nfl = event("nfl", "NFL", side("Kansas City Chiefs", "Chiefs", "KC"), side("Buffalo Bills", "Bills", "BUF"))
            .copy(id = "2")
        val channels = listOf(
            channel("LAL @ BOS"),
            channel("KC at BUF"),
            channel("Weather"),
        )
        val matched = matchSportsChannelsOnce(listOf(nba, nfl), channels)
        assertEquals(listOf("LAL @ BOS"), matched[0].map { it.name })
        assertEquals(listOf("KC at BUF"), matched[1].map { it.name })
        assertTrue(matched.flatten().none { it.name == "Weather" })
    }

    private fun names(event: LiveTvSportsEvent, channelNames: List<String>) =
        matchSportsChannels(event, channelNames.map(::channel)).map { it.name }

    private fun channel(name: String) = LiveTvChannel(id = name, name = name, streamUrl = "http://x/$name")

    private fun side(name: String, shortName: String, abbreviation: String) = LiveTvSportsCompetitor(
        name = name,
        shortName = shortName,
        abbreviation = abbreviation,
        logoUrl = null,
        score = null,
        isHome = false,
        isWinner = false,
    )

    private fun event(
        leagueId: String,
        label: String,
        away: LiveTvSportsCompetitor,
        home: LiveTvSportsCompetitor,
    ) = LiveTvSportsEvent(
        id = "1",
        league = LiveTvSportsLeague(leagueId, label, leagueId),
        name = "${away.name} vs ${home.name}",
        startMillis = 0L,
        state = LiveTvSportsState.Live,
        statusDetail = "",
        competitors = listOf(away, home.copy(isHome = true)),
        broadcasts = emptyList(),
    )
}
