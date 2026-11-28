package com.nuvio.app.features.livetv

import com.nuvio.app.features.addons.RawHttpResponse
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LiveTvConnectionTesterTest {

    private var previousHttpGet: (suspend (String) -> String)? = null
    private var previousStalkerHttpGet: (suspend (String, Map<String, String>) -> RawHttpResponse)? = null

    @BeforeTest
    fun captureSeams() {
        previousHttpGet = connectionTestHttpGetText
        previousStalkerHttpGet = stalkerHttpGet
        clearCachedStalkerSession()
    }

    @AfterTest
    fun restoreSeams() {
        previousHttpGet?.let { connectionTestHttpGetText = it }
        previousHttpGet = null
        previousStalkerHttpGet?.let { stalkerHttpGet = it }
        previousStalkerHttpGet = null
        clearCachedStalkerSession()
    }

    @Test
    fun `m3u playlist test returns channel count from fetched payload`() = runTest {
        connectionTestHttpGetText = { _ ->
            """
            #EXTM3U
            #EXTINF:-1,One
            http://stream.example/1.ts
            #EXTINF:-1,Two
            http://stream.example/2.ts
            """.trimIndent()
        }
        val playlist = LiveTvPlaylist(
            id = "p1",
            name = "Test",
            type = LiveTvPlaylistType.Url,
            source = "http://example.com/list.m3u",
        )

        assertEquals(
            2,
            LiveTvConnectionTester.channelCount(LiveTvConnectionTarget.Playlist(playlist)),
        )
    }

    @Test
    fun `m3u fetch failure surfaces sanitized error without playlist url`() = runTest {
        val secretUrl = "http://user:sekret@example.com/list.m3u"
        connectionTestHttpGetText = { _ -> error("Request failed for $secretUrl") }
        val playlist = LiveTvPlaylist(
            id = "p2",
            name = "Secret",
            type = LiveTvPlaylistType.Url,
            source = secretUrl,
        )

        val failure = assertFailsWith<LiveTvConnectionTestException> {
            LiveTvConnectionTester.channelCount(LiveTvConnectionTarget.Playlist(playlist))
        }
        assertTrue(failure.message.orEmpty().contains("••••"))
        assertTrue(!failure.message.orEmpty().contains("sekret"))
    }

    @Test
    fun `stalker path succeeds against fake portal`() = runTest {
        val settings = LiveTvStalkerSettings(
            portalUrl = "http://portal.example/c/",
            macAddress = "00:1A:79:11:22:33",
        )
        stalkerHttpGet = { url, _ ->
            when {
                "action=handshake" in url -> stalkerTestResponse(url, """{"js":{"token":"tok1"}}""")
                "action=get_genres" in url -> stalkerTestResponse(url, """{"js":{"data":[]}}""")
                "action=get_ordered_list" in url -> stalkerTestResponse(url, """{"js":{"data":[]}}""")
                else -> error("unexpected $url")
            }
        }

        assertEquals(0, LiveTvConnectionTester.channelCount(LiveTvConnectionTarget.Stalker(settings)))
    }

    @Test
    fun `sanitize strips mac addresses and query credentials`() {
        val raw = "Bad login for 00:1A:79:AA:BB:CC at password=sekret&username=bob"
        val sanitized = sanitizeLiveTvConnectionError(raw)
        assertTrue(sanitized.contains("password=••••"))
        assertTrue(sanitized.contains("username=••••"))
        assertTrue(sanitized.contains("••:••:••:••:••:••"))
        assertTrue(!sanitized.contains("sekret"))
        assertTrue(!sanitized.contains("00:1A:79"))
    }

    private fun stalkerTestResponse(url: String, body: String): RawHttpResponse =
        RawHttpResponse(
            status = 200,
            statusText = "OK",
            url = url,
            body = body,
            headers = emptyMap(),
        )
}