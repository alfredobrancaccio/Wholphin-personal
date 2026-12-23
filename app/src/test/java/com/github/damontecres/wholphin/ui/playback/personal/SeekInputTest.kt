package com.github.damontecres.wholphin.ui.playback.personal

import org.jellyfin.sdk.model.api.TrickplayInfoDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeekInputTest {
    private val events = mutableListOf<String>()
    private val detector =
        DirectionalPressDetector(
            onShortPress = { events.add("short:$it") },
            onLongPress = { events.add("long:$it") },
        )

    private fun info(intervalMs: Int) =
        TrickplayInfoDto(
            width = 320,
            height = 180,
            tileWidth = 10,
            tileHeight = 10,
            thumbnailCount = 1000,
            interval = intervalMs,
            bandwidth = 0,
        )

    private fun scrub(
        positionMs: Long,
        forward: Boolean,
        durationMs: Long = 600_000L,
    ) = ScrubState().apply {
        assertTrue(start(positionMs, durationMs, 10_000L, forward, wasPlaying = true, controlsWereVisible = false))
    }

    @Test
    fun shortPressFiresOnceOnKeyUp() {
        detector.onKeyDown(true, 0)
        assertEquals(emptyList<String>(), events)
        detector.onKeyUp(true)
        assertEquals(listOf("short:true"), events)
    }

    @Test
    fun longPressFiresOnceAndNeverAlsoShort() {
        detector.onKeyDown(false, 0)
        detector.onKeyDown(false, 1)
        detector.onKeyDown(false, 2)
        detector.onKeyUp(false)
        assertEquals(listOf("long:false"), events)
    }

    @Test
    fun keyUpOrRepeatWithoutKeyDownIsIgnored() {
        detector.onKeyUp(true)
        detector.onKeyDown(true, 3)
        detector.onKeyUp(true)
        assertEquals(emptyList<String>(), events)
    }

    @Test
    fun stepIsAMultipleOfTheTrickplayInterval() {
        assertEquals(10_000L, scrubStepMs(null))
        assertEquals(10_000L, scrubStepMs(info(10_000)))
        assertEquals(10_000L, scrubStepMs(info(2_000)))
        assertEquals(12_000L, scrubStepMs(info(3_000)))
        assertEquals(15_000L, scrubStepMs(info(15_000)))
    }

    @Test
    fun startMovesToTheNextPreviewOfTheGrid() {
        assertEquals(50_000L, scrub(45_000L, forward = true).previewPositionMs)
        assertEquals(40_000L, scrub(45_000L, forward = false).previewPositionMs)
        assertEquals(50_000L, scrub(40_000L, forward = true).previewPositionMs)
        assertEquals(30_000L, scrub(40_000L, forward = false).previewPositionMs)
    }

    @Test
    fun previewStaysInsideTheContent() {
        assertEquals(0L, scrub(0L, forward = false).previewPositionMs)
        val end = scrub(600_000L, forward = true)
        assertEquals(590_000L, end.previewPositionMs)
        end.move(forward = true, repeatCount = 0, eventTimeMs = 1_000L)
        assertEquals(590_000L, end.previewPositionMs)
    }

    @Test
    fun heldKeyIsThrottledButNewPressesAreNot() {
        val state = scrub(0L, forward = true)
        state.move(forward = true, repeatCount = 0, eventTimeMs = 10L)
        state.move(forward = true, repeatCount = 0, eventTimeMs = 11L)
        assertEquals(3, state.index)
        state.move(forward = true, repeatCount = 1, eventTimeMs = 60L)
        assertEquals(3, state.index)
        state.move(forward = true, repeatCount = 2, eventTimeMs = 11L + SCRUB_REPEAT_THROTTLE_MS)
        assertEquals(4, state.index)
    }

    @Test
    fun unknownDurationCannotBeScrubbed() {
        val state = ScrubState()
        assertFalse(state.start(0L, -1L, 10_000L, forward = true, wasPlaying = true, controlsWereVisible = false))
        assertFalse(state.isActive)
    }

    @Test
    fun trickplayTileWithinSheetsAndClampedToTheLastThumbnail() {
        val info = info(10_000)
        assertEquals(TrickplayTile(0, 0, 0), trickplayTile(0L, info))
        assertEquals(TrickplayTile(1, 3, 2), trickplayTile(1_230_000L, info))
        assertEquals(TrickplayTile(9, 9, 9), trickplayTile(Long.MAX_VALUE / 2, info))
    }
}
