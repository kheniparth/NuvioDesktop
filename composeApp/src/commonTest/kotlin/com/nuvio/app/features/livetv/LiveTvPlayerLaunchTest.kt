package com.nuvio.app.features.livetv

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LiveTvPlayerLaunchTest {
    @Test
    fun headersFromChannelAreKept() {
        val channel = LiveTvChannel(
            id = "ch1",
            name = "BBC",
            streamUrl = "http://example.com/stream.m3u8",
            headers = mapOf("X-Custom" to "value"),
        )
        val launch = liveTvPlayerLaunch(channel, profileId = 1)
        assertEquals(mapOf("X-Custom" to "value"), launch.sourceHeaders)
    }

    @Test
    fun emptyHeadersGetVlcUserAgentForHttp() {
        val channel = LiveTvChannel(
            id = "ch1",
            name = "BBC",
            streamUrl = "http://example.com/stream.m3u8",
            headers = emptyMap(),
        )
        val launch = liveTvPlayerLaunch(channel, profileId = 1)
        assertTrue(launch.sourceHeaders.containsKey("User-Agent"))
        assertEquals(LIVE_TV_STREAM_USER_AGENT, launch.sourceHeaders["User-Agent"])
    }

    @Test
    fun emptyHeadersGetVlcUserAgentForHttps() {
        val channel = LiveTvChannel(
            id = "ch1",
            name = "BBC",
            streamUrl = "https://example.com/stream.m3u8",
            headers = emptyMap(),
        )
        val launch = liveTvPlayerLaunch(channel, profileId = 1)
        assertTrue(launch.sourceHeaders.containsKey("User-Agent"))
        assertEquals(LIVE_TV_STREAM_USER_AGENT, launch.sourceHeaders["User-Agent"])
    }

    @Test
    fun emptyHeadersNoneForOtherSchemes() {
        val channel = LiveTvChannel(
            id = "ch1",
            name = "BBC",
            streamUrl = "rtmp://example.com/live/stream",
            headers = emptyMap(),
        )
        val launch = liveTvPlayerLaunch(channel, profileId = 1)
        assertTrue(launch.sourceHeaders.isEmpty())
    }

    @Test
    fun vodLaunchUsesVodContentType() {
        val vod = LiveTvVodPlayback(
            id = "vod:1",
            title = "Movie",
            streamUrl = "http://example.com/movie.mp4",
            headers = emptyMap(),
            streamType = "mp4",
            posterUrl = "http://example.com/poster.jpg",
        )
        val launch = liveTvVodPlayerLaunch(vod, profileId = 1)
        assertEquals("vod", launch.contentType)
        assertEquals(vod.streamUrl, launch.sourceUrl)
        assertEquals(vod.id, launch.parentMetaId)
    }

    @Test
    fun launchHasCorrectMetadata() {
        val channel = LiveTvChannel(
            id = "ch1",
            name = "BBC",
            streamUrl = "http://example.com/stream.m3u8",
            logoUrl = "http://example.com/logo.png",
            group = "Entertainment",
        )
        val launch = liveTvPlayerLaunch(channel, profileId = 1)

        assertEquals(channel.name, launch.title)
        assertEquals(channel.streamUrl, launch.sourceUrl)
        assertEquals(channel.logoUrl, launch.logo)
        assertEquals(channel.name, launch.streamTitle)
        assertEquals(channel.group, launch.streamSubtitle)
        assertEquals("Live TV", launch.providerName)
        assertEquals("live-tv", launch.providerAddonId)
        assertEquals("live", launch.contentType)
        assertEquals(channel.id, launch.videoId)
        assertEquals(channel.id, launch.parentMetaId)
        assertEquals("live", launch.parentMetaType)
    }
}
