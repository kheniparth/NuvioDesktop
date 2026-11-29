package com.nuvio.app.features.livetv

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LiveTvGuideWindowTest {
    @Test
    fun windowStartRoundsDownToPriorThirtyMinuteSlot() {
        // 12:17 -> previous slot start at 11:30 (one slot before the floored 12:00)
        val noonish = 12L * 60L * 60L * 1000L + 17L * 60L * 1000L
        val expected = 11L * 60L * 60L * 1000L + 30L * 60L * 1000L
        assertEquals(expected, liveTvGuideWindowStart(noonish))
    }

    @Test
    fun hasProgramsRequiresOverlapWithWindow() {
        val windowStart = 1_000_000L
        val inside = listOf(
            LiveTvEpgProgram(title = "A", startMillis = windowStart + 60_000L, endMillis = windowStart + 120_000L),
        )
        val outside = listOf(
            LiveTvEpgProgram(title = "B", startMillis = windowStart - 120_000L, endMillis = windowStart - 60_000L),
        )
        assertTrue(liveTvGuideHasPrograms(inside, windowStart))
        assertFalse(liveTvGuideHasPrograms(outside, windowStart))
        assertFalse(liveTvGuideHasPrograms(null, windowStart))
    }
}
