package com.nuvio.app.features.livetv

import com.nuvio.app.features.addons.httpGetText
import kotlinx.coroutines.CancellationException
import kotlin.time.Clock

/** Configured Live TV source as the settings screen sees it for a connection test. */
internal sealed interface LiveTvConnectionTarget {
    val key: String

    data class Playlist(val playlist: LiveTvPlaylist) : LiveTvConnectionTarget {
        override val key: String get() = playlist.id
    }

    data class Xtream(val settings: LiveTvXtreamSettings) : LiveTvConnectionTarget {
        override val key: String get() = "xtream"
    }

    data class Stalker(val settings: LiveTvStalkerSettings) : LiveTvConnectionTarget {
        override val key: String get() = "stalker"
    }

    data class Epg(val source: LiveTvEpgSource) : LiveTvConnectionTarget {
        override val key: String get() = source.id
    }
}

internal data class LiveTvConnectionTestState(
    val isTesting: Boolean = false,
    val success: Boolean = false,
    val channelCount: Int? = null,
    val error: String? = null,
)

internal var connectionTestHttpGetText: suspend (String) -> String = { url -> httpGetText(url) }

/**
 * Loads one source and returns how many channels it has. EPG sources have no channels; a successful
 * fetch returns null. Throws with a sanitized reason when the source does not answer.
 */
internal object LiveTvConnectionTester {
    suspend fun channelCount(target: LiveTvConnectionTarget): Int? = try {
        when (target) {
            is LiveTvConnectionTarget.Playlist -> {
                val playlist = target.playlist
                require(playlist.type == LiveTvPlaylistType.Url) {
                    "Only URL playlists can be tested from settings."
                }
                val payload = connectionTestHttpGetText(playlist.source)
                parseM3uPlaylist(payload, playlist).size
            }
            is LiveTvConnectionTarget.Xtream -> fetchXtreamChannels(target.settings).size
            is LiveTvConnectionTarget.Stalker -> fetchStalkerChannels(target.settings).size
            is LiveTvConnectionTarget.Epg -> {
                fetchXmltvGuide(target.source.url, Clock.System.now().toEpochMilliseconds())
                null
            }
        }
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (error: Exception) {
        val raw = error.message?.takeIf { it.isNotBlank() } ?: error::class.simpleName.orEmpty()
        throw LiveTvConnectionTestException(sanitizeLiveTvConnectionError(raw, target.redactedSecrets()))
    }
}

internal class LiveTvConnectionTestException(message: String) : Exception(message)

internal fun LiveTvConnectionTarget.redactedSecrets(): List<String> = when (this) {
    is LiveTvConnectionTarget.Playlist -> listOf(playlist.source)
    is LiveTvConnectionTarget.Xtream -> listOf(
        settings.password,
        settings.username,
        settings.serverUrl,
    )
    is LiveTvConnectionTarget.Stalker -> listOf(
        settings.password,
        settings.username,
        settings.macAddress,
        settings.portalUrl,
    )
    is LiveTvConnectionTarget.Epg -> listOf(source.url)
}

internal fun sanitizeLiveTvConnectionError(
    message: String,
    secrets: Iterable<String> = emptyList(),
): String {
    var sanitized = message
    secrets
        .map(String::trim)
        .filter { it.length >= 3 }
        .sortedByDescending(String::length)
        .forEach { secret -> sanitized = sanitized.replace(secret, "••••") }
    sanitized = sanitized.replace(Regex("""//[^:@/\s]+:[^@/\s]+@"""), "//••••:••••@")
    sanitized = sanitized.replace(Regex("(?i)(password=)[^&\\s#\"]+")) { "${it.groupValues[1]}••••" }
    sanitized = sanitized.replace(Regex("(?i)(username=)[^&\\s#\"]+")) { "${it.groupValues[1]}••••" }
    sanitized = sanitized.replace(Regex("(?i)(token=)[^&\\s#\"]+")) { "${it.groupValues[1]}••••" }
    sanitized = sanitized.replace(Regex("""\b([0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5})\b""")) { "••:••:••:••:••:••" }
    return sanitized
}