package com.nuvio.app.features.player

import com.nuvio.app.features.livetv.LiveTvChannel
import kotlin.test.Test
import kotlin.test.assertEquals

class LiveChannelZapTest {
    private fun testZapIndex(
        channels: List<String>,
        currentId: String?,
        delta: Int,
        expectedId: String?,
    ) {
        val liveChannels = channels.mapIndexed { idx, name ->
            LiveTvChannel(
                id = name,
                name = name,
                streamUrl = "url_$name",
                group = "TestGroup"
            )
        }

        val currentIndex = if (currentId == null) {
            -1
        } else {
            liveChannels.indexOfFirst { it.id == currentId }
        }

        val nextIndex = if (currentIndex < 0) {
            0
        } else {
            ((currentIndex + delta) % liveChannels.size).let {
                if (it < 0) it + liveChannels.size else it
            }
        }

        val nextChannel = liveChannels.getOrNull(nextIndex)
        assertEquals(expectedId, nextChannel?.id)
    }

    @Test
    fun testZapForward() {
        testZapIndex(
            channels = listOf("A", "B", "C", "D"),
            currentId = "A",
            delta = 1,
            expectedId = "B"
        )
    }

    @Test
    fun testZapBackward() {
        testZapIndex(
            channels = listOf("A", "B", "C", "D"),
            currentId = "B",
            delta = -1,
            expectedId = "A"
        )
    }

    @Test
    fun testZapWrapForward() {
        testZapIndex(
            channels = listOf("A", "B", "C", "D"),
            currentId = "D",
            delta = 1,
            expectedId = "A"
        )
    }

    @Test
    fun testZapWrapBackward() {
        testZapIndex(
            channels = listOf("A", "B", "C", "D"),
            currentId = "A",
            delta = -1,
            expectedId = "D"
        )
    }

    @Test
    fun testZapMultipleSteps() {
        testZapIndex(
            channels = listOf("A", "B", "C", "D"),
            currentId = "A",
            delta = 2,
            expectedId = "C"
        )
    }

    @Test
    fun testZapUnknownChannelStartsAtFirst() {
        testZapIndex(
            channels = listOf("A", "B", "C", "D"),
            currentId = null,
            delta = 1,
            expectedId = "A"
        )
    }

    @Test
    fun testZapSingleChannel() {
        testZapIndex(
            channels = listOf("A"),
            currentId = "A",
            delta = 1,
            expectedId = "A"
        )
    }

    @Test
    fun testZapEmptyList() {
        testZapIndex(
            channels = emptyList(),
            currentId = "A",
            delta = 1,
            expectedId = null
        )
    }

    @Test
    fun testZapNotFoundChannelStartsAtFirst() {
        testZapIndex(
            channels = listOf("A", "B", "C"),
            currentId = "X",
            delta = 1,
            expectedId = "A"
        )
    }
}
