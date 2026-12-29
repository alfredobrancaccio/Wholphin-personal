package com.github.damontecres.wholphin.ui.playback.personal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RewindSubtitlesTest {
    @Test
    fun oneStepBack() {
        assertEquals(60_000L, rewindReturn(null, 60_000, 50_000))
    }

    @Test
    fun theFurthestPointStays() {
        assertEquals(60_000L, rewindReturn(60_000, 52_000, 42_000))
        assertEquals(70_000L, rewindReturn(60_000, 70_000, 20_000))
    }

    @Test
    fun forwardBeforeAndBeyondThePoint() {
        assertEquals(60_000L, rewindReturn(60_000, 30_000, 45_000))
        assertNull(rewindReturn(60_000, 30_000, 60_000))
        assertNull(rewindReturn(60_000, 30_000, 90_000))
        assertNull(rewindReturn(null, 30_000, 90_000))
    }

    @Test
    fun underTwoSecondsIsNotOne() {
        assertNull(rewindReturn(null, 30_000, 28_500))
        assertEquals(60_000L, rewindReturn(60_000, 30_000, 28_500))
    }
}
