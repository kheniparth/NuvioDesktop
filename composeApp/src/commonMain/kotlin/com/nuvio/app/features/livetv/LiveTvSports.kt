package com.nuvio.app.features.livetv

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.touchlab.kermit.Logger
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.NuvioTokens
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.addons.httpGetTextWithHeaders
import kotlin.coroutines.coroutineContext
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.live_tv_sports_broadcast
import nuvio.composeapp.generated.resources.live_tv_sports_empty_message
import nuvio.composeapp.generated.resources.live_tv_sports_empty_title
import nuvio.composeapp.generated.resources.live_tv_sports_live_badge
import nuvio.composeapp.generated.resources.live_tv_sports_load_failed
import nuvio.composeapp.generated.resources.live_tv_sports_no_channels
import org.jetbrains.compose.resources.stringResource

// ---------------------------------------------------------------------------------------------
// Models
// ---------------------------------------------------------------------------------------------

/** One ESPN scoreboard feed. Public, keyless endpoints, so this works the same on every desktop OS. */
data class LiveTvSportsLeague(
    val id: String,
    val label: String,
    val path: String,
)

internal val liveTvSportsLeagues = listOf(
    LiveTvSportsLeague("eng.1", "Premier League", "soccer/eng.1"),
    LiveTvSportsLeague("esp.1", "LaLiga", "soccer/esp.1"),
    LiveTvSportsLeague("ita.1", "Serie A", "soccer/ita.1"),
    LiveTvSportsLeague("ger.1", "Bundesliga", "soccer/ger.1"),
    LiveTvSportsLeague("fra.1", "Ligue 1", "soccer/fra.1"),
    LiveTvSportsLeague("uefa.champions", "Champions League", "soccer/uefa.champions"),
    LiveTvSportsLeague("uefa.europa", "Europa League", "soccer/uefa.europa"),
    LiveTvSportsLeague("idn.1", "Liga 1 Indonesia", "soccer/idn.1"),
    LiveTvSportsLeague("nba", "NBA", "basketball/nba"),
    LiveTvSportsLeague("nfl", "NFL", "football/nfl"),
    LiveTvSportsLeague("nhl", "NHL", "hockey/nhl"),
    LiveTvSportsLeague("mlb", "MLB", "baseball/mlb"),
    LiveTvSportsLeague("ufc", "UFC", "mma/ufc"),
)

enum class LiveTvSportsState { Upcoming, Live, Finished }

data class LiveTvSportsCompetitor(
    val name: String,
    val shortName: String,
    val abbreviation: String,
    val logoUrl: String?,
    val score: String?,
    val isHome: Boolean,
    val isWinner: Boolean,
)

data class LiveTvSportsEvent(
    val id: String,
    val league: LiveTvSportsLeague,
    val name: String,
    val startMillis: Long,
    val state: LiveTvSportsState,
    val statusDetail: String,
    val competitors: List<LiveTvSportsCompetitor>,
    val broadcasts: List<String>,
)

data class LiveTvSportsUiState(
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,
    val errorMessage: String? = null,
    val events: List<LiveTvSportsEvent> = emptyList(),
    val updatedAtMillis: Long = 0L,
)

// ---------------------------------------------------------------------------------------------
// Repository
// ---------------------------------------------------------------------------------------------

/**
 * ESPN scores for the Sports section. Self-contained (own uiState) and only reads the channel list
 * that [LiveTvScreen] already collected from [LiveTvRepository].
 */
object LiveTvSportsRepository {
    private val log = Logger.withTag("LiveTvSports")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val headers = mapOf(
        "Accept" to "application/json",
        "User-Agent" to "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36",
    )
    private val _uiState = MutableStateFlow(LiveTvSportsUiState())
    val uiState: StateFlow<LiveTvSportsUiState> = _uiState.asStateFlow()
    private var refreshJob: Job? = null
    private var fetchJob: Deferred<Result<SportsFetchOutcome>>? = null

    /** Refreshes when stale: every minute while something is live, otherwise every five minutes. */
    fun refreshIfStale() {
        val state = _uiState.value
        if (state.isLoading) return
        // A failed load stays failed until the user hits Retry: no background retry loop offline.
        if (state.errorMessage != null && state.events.isEmpty()) return
        val now = Clock.System.now().toEpochMilliseconds()
        val maxAge = if (state.events.any { it.state == LiveTvSportsState.Live }) 60_000L else 5 * 60_000L
        if (state.hasLoaded && now - state.updatedAtMillis < maxAge) return
        refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        fetchJob?.cancel()
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        // The fetch is not a child of the timed coroutine: a blocking HTTP call on desktop cannot
        // hold the UI past the budget, and cancelling it at the timeout leaves the UI responsive.
        val fetch = scope.async {
            try {
                Result.success(fetchAll(nowMillis))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                Result.failure(error)
            }
        }
        fetchJob = fetch
        refreshJob = scope.launch {
            val result = withTimeoutOrNull(SPORTS_LOAD_TIMEOUT_MILLIS) { fetch.await() }
            if (result == null) {
                fetch.cancel()
                log.w { "ESPN scores timed out after ${SPORTS_LOAD_TIMEOUT_MILLIS}ms" }
                _uiState.value = LiveTvSportsUiState(
                    isLoading = false,
                    hasLoaded = true,
                    errorMessage = "Couldn't load scores",
                    events = _uiState.value.events,
                    updatedAtMillis = nowMillis,
                )
                return@launch
            }
            result.fold(
                onSuccess = { outcome ->
                    val allFailed = outcome.failures.size == liveTvSportsLeagues.size
                    log.i {
                        "ESPN refresh: ${outcome.events.size} shown, ${outcome.rawCount} parsed, " +
                            "${outcome.failures.size} leagues failed"
                    }
                    _uiState.value = LiveTvSportsUiState(
                        isLoading = false,
                        hasLoaded = true,
                        errorMessage = when {
                            outcome.events.isNotEmpty() -> null
                            outcome.failures.isNotEmpty() -> outcome.failures.take(3).joinToString("\n")
                            else -> null
                        },
                        events = if (allFailed) _uiState.value.events else outcome.events,
                        updatedAtMillis = nowMillis,
                    )
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    log.w { "ESPN scores failed: ${error.message ?: error::class.simpleName}" }
                    _uiState.value = LiveTvSportsUiState(
                        isLoading = false,
                        hasLoaded = true,
                        errorMessage = error.message ?: "Couldn't load scores",
                        events = _uiState.value.events,
                        updatedAtMillis = nowMillis,
                    )
                },
            )
        }
    }

    /** Cancels score loading when the Sports section is left, so nothing keeps running in the background. */
    fun cancel() {
        refreshJob?.cancel()
        fetchJob?.cancel()
        refreshJob = null
        fetchJob = null
        if (_uiState.value.isLoading) {
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    private suspend fun fetchAll(nowMillis: Long): SportsFetchOutcome {
        val days = espnScoreboardDates(nowMillis)
        val results = coroutineScope {
            liveTvSportsLeagues.map { league -> async { fetchLeagueResult(league, days) } }.awaitAll()
        }
        val failures = results.mapIndexedNotNull { index, result ->
            result.exceptionOrNull()?.let { error ->
                "${liveTvSportsLeagues[index].label}: ${error.message ?: error::class.simpleName}"
            }
        }
        val rawEvents = results.flatMap { it.getOrNull().orEmpty() }
        return SportsFetchOutcome(
            events = visibleSportsEvents(rawEvents, nowMillis),
            failures = failures,
            rawCount = rawEvents.size,
        )
    }

    private suspend fun fetchLeagueResult(
        league: LiveTvSportsLeague,
        days: List<String>,
    ): Result<List<LiveTvSportsEvent>> = try {
        Result.success(fetchLeague(league, days))
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        log.w { "ESPN ${league.id} failed: ${error.message ?: error::class.simpleName}" }
        Result.failure(error)
    }

    /**
     * One ESPN request per day: the site API rejects an `a-b` date range with HTTP 400, and two
     * days cover the 48 h upcoming window without fanning out past the load budget.
     */
    private suspend fun fetchLeague(
        league: LiveTvSportsLeague,
        days: List<String>,
    ): List<LiveTvSportsEvent> = coroutineScope {
        val base = "https://site.api.espn.com/apis/site/v2/sports/${league.path}/scoreboard"
        val results = days.map { day -> async { fetchDay(league, "$base?dates=$day") } }.awaitAll()
        if (results.all { it == null }) error("No scoreboard for ${league.label}")
        results.filterNotNull().flatten().distinctBy { it.id }
    }

    private suspend fun fetchDay(league: LiveTvSportsLeague, url: String): List<LiveTvSportsEvent>? = try {
        withTimeout(SPORTS_REQUEST_TIMEOUT_MILLIS) { fetchScoreboard(league, url) }
    } catch (error: TimeoutCancellationException) {
        log.w { "ESPN ${league.id} timed out after ${SPORTS_REQUEST_TIMEOUT_MILLIS}ms" }
        null
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        log.w { "ESPN ${league.id} failed: ${error.message ?: error::class.simpleName}" }
        null
    }

    private suspend fun fetchScoreboard(league: LiveTvSportsLeague, url: String): List<LiveTvSportsEvent> {
        val text = httpGetTextWithHeaders(url, headers)
        val root = json.parseToJsonElement(text) as? JsonObject ?: return emptyList()
        val raw = root.arr("events")
        var firstFailure: String? = null
        val parsed = raw.mapNotNull { element ->
            val event = element as? JsonObject ?: return@mapNotNull null
            runCatching { parseEvent(event, league) }
                .onFailure { if (firstFailure == null) firstFailure = it.message ?: it::class.simpleName }
                .getOrNull()
        }
        if (raw.isNotEmpty() && parsed.isEmpty()) {
            error("0 of ${raw.size} events readable (${firstFailure ?: "unknown"})")
        }
        return parsed
    }

    private fun parseEvent(event: JsonObject, league: LiveTvSportsLeague): LiveTvSportsEvent? {
        val id = event.str("id") ?: return null
        val rawDate = event.str("date")
        val startMillis = rawDate?.let(::parseEspnDate) ?: error("unreadable date: $rawDate")
        val statusType = (event.obj("status") ?: event.arr("competitions").firstObj()?.obj("status"))?.obj("type")
        val state = when (statusType?.str("state")) {
            "in" -> LiveTvSportsState.Live
            "post" -> LiveTvSportsState.Finished
            else -> LiveTvSportsState.Upcoming
        }
        val competitions = event.arr("competitions").mapNotNull { it as? JsonObject }
        val competition = if (league.id == "ufc") competitions.lastOrNull() else competitions.firstOrNull()
        val competitors = competition?.arr("competitors").orEmpty().mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val team = item.obj("team")
            val athlete = item.obj("athlete")
            val name = team?.str("displayName") ?: athlete?.str("displayName") ?: return@mapNotNull null
            LiveTvSportsCompetitor(
                name = name,
                shortName = team?.str("shortDisplayName") ?: athlete?.str("shortName") ?: name,
                abbreviation = team?.str("abbreviation") ?: team?.str("shortDisplayName") ?: name,
                logoUrl = team?.str("logo") ?: athlete?.obj("flag")?.str("href"),
                score = item.str("score"),
                isHome = item.str("homeAway") == "home",
                isWinner = (item["winner"] as? JsonPrimitive)?.contentOrNull == "true",
            )
        }.sortedBy { if (it.isHome) 1 else 0 }
        val broadcasts = buildList {
            competitions.forEach { comp ->
                comp.arr("broadcasts").forEach { broadcast ->
                    (broadcast as? JsonObject)?.arr("names")?.forEach { name ->
                        (name as? JsonPrimitive)?.contentOrNull?.let(::add)
                    }
                }
                comp.arr("geoBroadcasts").forEach { broadcast ->
                    (broadcast as? JsonObject)?.obj("media")?.str("shortName")?.let(::add)
                }
            }
        }.map(String::trim).filter(String::isNotBlank).distinctBy(String::lowercase)
        return LiveTvSportsEvent(
            id = id,
            league = league,
            name = event.str("name") ?: event.str("shortName") ?: competitors.joinToString(" vs ") { it.name },
            startMillis = startMillis,
            state = state,
            statusDetail = statusType?.str("shortDetail") ?: statusType?.str("detail").orEmpty(),
            competitors = competitors,
            broadcasts = broadcasts,
        )
    }
}

internal const val SPORTS_REQUEST_TIMEOUT_MILLIS = 10_000L
internal const val SPORTS_LOAD_TIMEOUT_MILLIS = 15_000L

private const val HOUR_MILLIS = 60L * 60L * 1000L
private const val UPCOMING_WINDOW_MILLIS = 48L * HOUR_MILLIS
private const val FINISHED_WINDOW_MILLIS = 18L * HOUR_MILLIS

private data class SportsFetchOutcome(
    val events: List<LiveTvSportsEvent>,
    val failures: List<String>,
    val rawCount: Int,
)

private val liveTvSportsEventOrder = Comparator<LiveTvSportsEvent> { a, b ->
    val rank = { event: LiveTvSportsEvent ->
        when (event.state) {
            LiveTvSportsState.Live -> 0
            LiveTvSportsState.Upcoming -> 1
            LiveTvSportsState.Finished -> 2
        }
    }
    val byRank = rank(a).compareTo(rank(b))
    when {
        byRank != 0 -> byRank
        a.state == LiveTvSportsState.Finished -> b.startMillis.compareTo(a.startMillis)
        else -> a.startMillis.compareTo(b.startMillis)
    }
}

/** Live events, upcoming ones within 48 h and finished ones from the last 18 h. */
internal fun visibleSportsEvents(
    events: List<LiveTvSportsEvent>,
    nowMillis: Long,
): List<LiveTvSportsEvent> = events
    .filter { event ->
        when (event.state) {
            LiveTvSportsState.Live -> true
            LiveTvSportsState.Upcoming -> event.startMillis - nowMillis <= UPCOMING_WINDOW_MILLIS
            LiveTvSportsState.Finished -> nowMillis - event.startMillis <= FINISHED_WINDOW_MILLIS
        }
    }
    .distinctBy { "${it.league.id}:${it.id}" }
    .sortedWith(liveTvSportsEventOrder)

/** Today plus tomorrow, keyed by ESPN's US Eastern calendar day. */
internal fun espnScoreboardDates(nowMillis: Long): List<String> {
    val zone = TimeZone.of("America/New_York")
    fun ymd(millis: Long): String {
        val date = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date
        return "${date.year}${date.monthNumber.toString().padStart(2, '0')}${date.dayOfMonth.toString().padStart(2, '0')}"
    }
    return (0..1).map { offset -> ymd(nowMillis + offset * 24 * HOUR_MILLIS) }
}

private val espnDateRegex = Regex("""(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2}))?""")

private fun parseEspnDate(value: String): Long? {
    val match = espnDateRegex.find(value) ?: return null
    val g = match.groupValues
    val year = g[1].toInt()
    val month = g[2].toInt()
    val day = g[3].toInt()
    val hour = g[4].toInt()
    val minute = g[5].toInt()
    val second = g.getOrNull(6)?.toIntOrNull() ?: 0
    val y = if (month <= 2) year - 1 else year
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val mp = if (month > 2) month - 3 else month + 9
    val doy = (153 * mp + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    val days = era * 146097L + doe - 719468L
    return ((days * 24 + hour) * 60 + minute) * 60_000L + second * 1000L
}

private fun JsonObject.str(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotBlank)
private fun JsonObject.obj(key: String) = this[key] as? JsonObject
private fun JsonObject.arr(key: String): List<JsonElement> = (this[key] as? JsonArray)?.toList().orEmpty()
private fun List<JsonElement>.firstObj() = firstOrNull() as? JsonObject

// ---------------------------------------------------------------------------------------------
// Channel matching
// ---------------------------------------------------------------------------------------------

private val sportsNameSeparators = Regex("[^\\p{L}\\p{N}]+")

private val channelNoiseTokens = setOf(
    "hd", "fhd", "uhd", "sd", "4k", "8k", "hevc", "h265", "h264", "1080p", "720p", "50fps", "60fps",
    "raw", "vip", "backup", "live", "tv",
)

internal fun normalizeSportsName(value: String): String =
    value.lowercase()
        .replace(sportsNameSeparators, " ")
        .split(' ')
        .filter { it.isNotBlank() && it !in channelNoiseTokens }
        .joinToString(" ")

/** Left-column filters: All, Live (when something is live) and the leagues present in the events. */
internal fun liveTvSportsCategories(
    events: List<LiveTvSportsEvent>,
    allLabel: String,
    liveLabel: String,
): List<LiveTvCategory> = buildList {
    add(LiveTvCategory(key = LIVE_TV_SPORTS_FILTER_ALL, label = allLabel))
    if (events.any { it.state == LiveTvSportsState.Live }) {
        add(LiveTvCategory(key = LIVE_TV_SPORTS_FILTER_LIVE, label = liveLabel))
    }
    liveTvSportsLeagues
        .filter { league -> events.any { it.league.id == league.id } }
        .forEach { league -> add(LiveTvCategory(key = league.id, label = league.label)) }
}

internal fun liveTvSportsFilteredEvents(
    events: List<LiveTvSportsEvent>,
    filterKey: String,
): List<LiveTvSportsEvent> = when (filterKey) {
    LIVE_TV_SPORTS_FILTER_ALL -> events
    LIVE_TV_SPORTS_FILTER_LIVE -> events.filter { it.state == LiveTvSportsState.Live }
    else -> events.filter { it.league.id == filterKey }
}

internal const val LIVE_TV_SPORTS_FILTER_ALL = "all"
internal const val LIVE_TV_SPORTS_FILTER_LIVE = "live"

/**
 * Channels named for both teams (full name, short name or abbreviation) rank first, then
 * channels whose name is one of the broadcaster names. Channel names are normalized once per
 * call so a long guide is not rescanned per event.
 */
internal suspend fun matchSportsChannelsOnce(
    events: List<LiveTvSportsEvent>,
    channels: List<LiveTvChannel>,
    limit: Int = 8,
): List<List<LiveTvChannel>> {
    val prepared = ArrayList<Pair<LiveTvChannel, String>>(channels.size)
    for (channel in channels) {
        coroutineContext.ensureActive()
        prepared.add(channel to normalizeSportsName(channel.name))
    }
    return events.map { event ->
        coroutineContext.ensureActive()
        matchPreparedSportsChannels(event, prepared, limit)
    }
}

internal fun matchSportsChannels(
    event: LiveTvSportsEvent,
    channels: List<LiveTvChannel>,
    limit: Int = 8,
): List<LiveTvChannel> = matchPreparedSportsChannels(
    event,
    channels.map { it to normalizeSportsName(it.name) },
    limit,
)

private fun matchPreparedSportsChannels(
    event: LiveTvSportsEvent,
    channels: List<Pair<LiveTvChannel, String>>,
    limit: Int,
): List<LiveTvChannel> {
    val teamKeys = event.competitors.map(::sportsTeamKeys).filter { it.isNotEmpty() }
    val broadcastKeys = event.broadcasts.map(::normalizeSportsName).filter { it.length >= 3 }
    if (teamKeys.size < 2 && broadcastKeys.isEmpty()) return emptyList()
    return channels.mapNotNull { (channel, normalized) ->
        if (normalized.isEmpty()) return@mapNotNull null
        val padded = " $normalized "
        val bothTeams = teamKeys.size >= 2 && teamKeys.all { keys -> keys.any { padded.contains(" $it ") } }
        val score = when {
            bothTeams -> 3
            broadcastKeys.any { it == normalized } -> 2
            broadcastKeys.any { padded.contains(" $it ") } -> 1
            else -> 0
        }
        if (score == 0) null else channel to score
    }
        .sortedWith(compareByDescending<Pair<LiveTvChannel, Int>> { it.second }.thenBy { it.first.name.length })
        .take(limit)
        .map { it.first }
}

private fun sportsTeamKeys(competitor: LiveTvSportsCompetitor): List<String> = listOf(
    competitor.name to 3,
    competitor.shortName to 3,
    competitor.abbreviation to 2,
).mapNotNull { (raw, minLength) -> normalizeSportsName(raw).takeIf { it.length >= minLength } }.distinct()

// ---------------------------------------------------------------------------------------------
// UI
// ---------------------------------------------------------------------------------------------

@Composable
internal fun SportsColumn(
    state: LiveTvSportsUiState,
    events: List<LiveTvSportsEvent>,
    matchedChannels: Map<String, List<LiveTvChannel>>,
    nowMillis: Long,
    onChannelClick: (LiveTvChannel) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        events.isEmpty() && (state.isLoading || !state.hasLoaded) -> SportsLoadingState(modifier)
        events.isEmpty() && state.errorMessage != null -> SportsEmptyState(
            title = stringResource(Res.string.live_tv_sports_load_failed),
            message = state.errorMessage,
            onRetry = onRetry,
            modifier = modifier,
        )
        events.isEmpty() -> SportsEmptyState(
            title = stringResource(Res.string.live_tv_sports_empty_title),
            message = stringResource(Res.string.live_tv_sports_empty_message),
            modifier = modifier,
        )
        else -> LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(events, key = { "sports:${it.league.id}:${it.id}" }) { event ->
                LiveTvSportsEventCard(
                    event = event,
                    channels = matchedChannels["${event.league.id}:${event.id}"].orEmpty(),
                    nowMillis = nowMillis,
                    onChannelClick = onChannelClick,
                )
            }
        }
    }
}

@Composable
private fun SportsLoadingState(modifier: Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp))
            Text("Loading scores...", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SportsEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    Box(modifier = modifier.padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (onRetry != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRetry) { Text("Retry") }
            }
        }
    }
}

@Composable
private fun LiveTvSportsEventCard(
    event: LiveTvSportsEvent,
    channels: List<LiveTvChannel>,
    nowMillis: Long,
    onChannelClick: (LiveTvChannel) -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = tokens.colors.surface,
        shape = tokens.shapes.compactCard,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = event.league.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.colors.textMuted,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LiveTvSportsStatus(event = event, nowMillis = nowMillis)
            }
            if (event.competitors.size >= 2) {
                event.competitors.forEach { competitor ->
                    LiveTvSportsCompetitorRow(
                        competitor = competitor,
                        showScore = event.state != LiveTvSportsState.Upcoming,
                        dimmed = event.state == LiveTvSportsState.Finished &&
                            event.competitors.any { it.isWinner } && !competitor.isWinner,
                    )
                }
            } else {
                Text(
                    text = event.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (event.broadcasts.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.live_tv_sports_broadcast, event.broadcasts.joinToString(", ")),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (channels.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(NuvioTokens.Space.s8),
                ) {
                    channels.forEach { channel ->
                        LiveTvSportsChannelChip(channel = channel, onClick = { onChannelClick(channel) })
                    }
                }
            } else if (event.state != LiveTvSportsState.Finished) {
                Text(
                    text = stringResource(Res.string.live_tv_sports_no_channels),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.colors.textMuted.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun LiveTvSportsStatus(event: LiveTvSportsEvent, nowMillis: Long) {
    val tokens = MaterialTheme.nuvio
    when (event.state) {
        LiveTvSportsState.Live -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(Res.string.live_tv_sports_live_badge),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFE53935))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            if (event.statusDetail.isNotBlank()) {
                Text(
                    text = event.statusDetail,
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.colors.textSecondary,
                    maxLines = 1,
                )
            }
        }

        LiveTvSportsState.Upcoming -> Text(
            text = formatSportsStart(event.startMillis, nowMillis),
            style = MaterialTheme.typography.labelMedium,
            color = tokens.colors.accent,
            fontWeight = FontWeight.SemiBold,
        )

        LiveTvSportsState.Finished -> Text(
            text = event.statusDetail.ifBlank { formatSportsStart(event.startMillis, nowMillis) },
            style = MaterialTheme.typography.labelMedium,
            color = tokens.colors.textMuted,
        )
    }
}

private fun formatSportsStart(startMillis: Long, nowMillis: Long): String {
    val zone = TimeZone.currentSystemDefault()
    val start = Instant.fromEpochMilliseconds(startMillis).toLocalDateTime(zone)
    val today = Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(zone).date
    val time = formatLiveTvEpgTime(startMillis)
    return if (start.date == today) {
        time
    } else {
        "${start.dayOfMonth.toString().padStart(2, '0')}/${start.monthNumber.toString().padStart(2, '0')} $time"
    }
}

@Composable
private fun LiveTvSportsCompetitorRow(
    competitor: LiveTvSportsCompetitor,
    showScore: Boolean,
    dimmed: Boolean,
) {
    val tokens = MaterialTheme.nuvio
    val textColor = if (dimmed) tokens.colors.textMuted else tokens.colors.textPrimary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier.size(26.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (!competitor.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = competitor.logoUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.SportsSoccer,
                    contentDescription = null,
                    tint = tokens.colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Text(
            text = competitor.name,
            style = MaterialTheme.typography.titleSmall,
            color = textColor,
            fontWeight = if (competitor.isWinner) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (showScore && !competitor.score.isNullOrBlank()) {
            Text(
                text = competitor.score,
                style = MaterialTheme.typography.titleMedium,
                color = textColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun LiveTvSportsChannelChip(
    channel: LiveTvChannel,
    onClick: () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    Row(
        modifier = Modifier
            .clip(tokens.shapes.chip)
            .background(tokens.colors.overlaySelected)
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(tokens.colors.surfaceCard),
            contentAlignment = Alignment.Center,
        ) {
            if (!channel.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = channel.logoUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp),
                    contentScale = ContentScale.Fit,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = tokens.colors.accent,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = channel.name,
            style = MaterialTheme.typography.labelLarge,
            color = tokens.colors.accent,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
