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
        end.step(forward = true)
        assertEquals(590_000L, end.previewPositionMs)
    }

    @Test
    fun singlePressMovesOnePreview() {
        val state = scrub(0L, forward = true)
        state.release()
        state.step(forward = true)
        state.step(forward = true)
        assertEquals(30_000L, state.previewPositionMs)
        state.step(forward = false)
        assertEquals(20_000L, state.previewPositionMs)
    }

    /** Frames every 16 ms for [millis], with the key repeating every [repeatMs] */
    private fun ScrubState.holdFor(
        millis: Long,
        repeatMs: Long?,
        forward: Boolean = true,
        fromMs: Long = 0L,
    ) {
        var time = fromMs
        var nextRepeat = fromMs
        while (time <= fromMs + millis) {
            if (repeatMs != null && time >= nextRepeat) {
                hold(forward)
                nextRepeat += repeatMs
            }
            onFrame(time * 1_000_000L)
            time += 16L
        }
    }

    @Test
    fun heldDirectionMovesAbout180SecondsPerSecondWhateverTheRepeatRate() {
        listOf(30L, 50L, 100L).forEach { repeatMs ->
            val state = scrub(0L, forward = true, durationMs = 3_600_000L)
            state.holdFor(1_000L, repeatMs)
            // The first preview, then 4 jumps of 40 s
            assertEquals("every $repeatMs ms", 170_000L, state.previewPositionMs)
            val long = scrub(0L, forward = true, durationMs = 3_600_000L)
            long.holdFor(10_000L, repeatMs)
            // 45 jumps of 40 s in 10 s: exactly 180 s per second
            assertEquals("every $repeatMs ms", 10_000L + 45 * 40_000L, long.previewPositionMs)
        }
    }

    @Test
    fun previewsJumpThenStayStillAndCentered() {
        val state = scrub(0L, forward = true, durationMs = 3_600_000L)
        val jumps = mutableListOf<Long>()
        var moving = 0L
        var position = state.previewPositionMs
        for (time in 0L..2_000L step 10L) {
            state.hold(true)
            state.onFrame(time * 1_000_000L)
            if (state.previewPositionMs != position) {
                assertEquals(40_000L, state.previewPositionMs - position)
                assertEquals(1f, state.shift)
                position = state.previewPositionMs
                jumps.add(time)
                moving = 0L
            } else if (state.shift != 0f) {
                moving += 10L
                assertTrue("still moving ${time - jumps.last()} ms after a jump", time - jumps.last() < SCRUB_SHIFT_MS)
            }
        }
        // Every 222 ms, seen on a 10 ms frame
        assertEquals(listOf(230L, 450L, 670L, 890L, 1_120L, 1_340L, 1_560L, 1_780L, 2_000L), jumps)
    }

    @Test
    fun lateFrameCatchesUpOnAPreview() {
        val state = scrub(0L, forward = true, durationMs = 3_600_000L)
        state.onFrame(0L)
        state.hold(true)
        state.onFrame(700_000_000L)
        // 3 jumps were due
        assertEquals(10_000L + 3 * 40_000L, state.previewPositionMs)
        assertEquals(1f, state.shift)
    }

    @Test
    fun releaseKeepsThePreviewAtTheCenter() {
        val state = scrub(0L, forward = true, durationMs = 3_600_000L)
        state.holdFor(1_000L, 50L)
        state.release(forward = false)
        assertEquals(true, state.holding)
        val shown = state.previewPositionMs
        state.release(forward = true)
        assertEquals(null, state.holding)
        assertEquals(shown, state.previewPositionMs)
        assertEquals(0f, state.shift)
        state.onFrame(5_000_000_000L)
        assertEquals(shown, state.previewPositionMs)
        // A single press is 10 s
        state.step(forward = true)
        assertEquals(shown + 10_000L, state.previewPositionMs)
    }

    @Test
    fun missingKeyUpStopsAfterTheTimeout() {
        val state = scrub(0L, forward = true, durationMs = 3_600_000L)
        state.holdFor(2_000L, repeatMs = null)
        assertEquals(null, state.holding)
        assertTrue(state.previewPositionMs <= 10_000L + SCRUB_RELEASE_TIMEOUT_MS * 180L)
        assertEquals(0L, state.previewPositionMs % 10_000L)
    }

    @Test
    fun heldDirectionStopsAtTheStartAndTheEnd() {
        val end = scrub(500_000L, forward = true)
        end.holdFor(3_000L, 50L)
        assertEquals(590_000L, end.previewPositionMs)
        val start = scrub(100_000L, forward = false)
        start.holdFor(3_000L, 50L, forward = false)
        assertEquals(0L, start.previewPositionMs)
    }

    @Test
    fun fastPreviewsAreAMultipleOfTheStepCloseTo40Seconds() {
        assertEquals(40_000L, scrubFastStepMs(10_000L))
        assertEquals(36_000L, scrubFastStepMs(12_000L))
        assertEquals(45_000L, scrubFastStepMs(15_000L))
        assertEquals(50_000L, scrubFastStepMs(50_000L))
    }

    @Test
    fun atMostThreeSheetsAreKeptIncludingTheNextOne() {
        // Every sheet covers 1000 s
        val info = info(10_000)
        assertEquals(listOf(0), trickplaySheets(500_000L, 10_000L, null, info))
        assertEquals(listOf(1, 2), trickplaySheets(1_500_000L, 10_000L, true, info))
        assertEquals(listOf(1, 0), trickplaySheets(1_500_000L, 10_000L, false, info))
        assertEquals(listOf(1, 2, 0), trickplaySheets(1_010_000L, 10_000L, true, info))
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
