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
    fun everyPreviewIsShownInTurnAtTheCenter() {
        listOf(30L, 50L, 100L).forEach { repeatMs ->
            val state = scrub(0L, forward = true, durationMs = 3_600_000L)
            val shown = mutableListOf(state.index)
            var nextRepeat = 0L
            for (time in 0L..3_000L step 16L) {
                if (time >= nextRepeat) {
                    state.hold(true)
                    nextRepeat += repeatMs
                }
                state.onFrame(time * 1_000_000L)
                if (state.index != shown.last()) shown.add(state.index)

                val center = filmstripCenter(state.holding != null, false, state.index, scrolled = 0f)
                val offsets = mutableMapOf<Int, Float>()
                forEachThumbnail(center, state.maxIndex) { i, offset -> offsets[i] = offset }
                assertEquals(0f, offsets[state.index])
                offsets.forEach { (i, offset) -> assertEquals((i - state.index).toFloat(), offset) }
            }
            // The one of the long press, then 18 a second: none is skipped
            assertEquals("every $repeatMs ms", (1..54).toList(), shown)
        }
    }

    @Test
    fun lateFramesCatchUpOnePreviewPerFrame() {
        val state = scrub(0L, forward = true, durationMs = 3_600_000L)
        state.onFrame(0L)
        state.hold(true)
        // 9 previews are due after half a second without frames
        state.onFrame(500_000_000L)
        assertEquals(20_000L, state.previewPositionMs)
        state.hold(true)
        for (frame in 1..8) state.onFrame(500_000_000L + frame * 1_000_000L)
        assertEquals(100_000L, state.previewPositionMs)
        state.onFrame(509_000_000L)
        assertEquals(100_000L, state.previewPositionMs)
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
        // Before the animation of the filmstrip has run
        assertEquals(state.index.toFloat(), filmstripCenter(false, true, state.index, scrolled = 0f))
        state.onFrame(5_000_000_000L)
        assertEquals(shown, state.previewPositionMs)
        // A single press is one preview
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
    fun atMostThreeSheetsAreKeptIncludingTheNextOne() {
        // Every sheet covers 1000 s
        val info = info(10_000)
        assertEquals(listOf(0, 1), trickplaySheets(500_000L, 10_000L, true, info))
        assertEquals(listOf(1, 2), trickplaySheets(1_500_000L, 10_000L, true, info))
        assertEquals(listOf(1, 0), trickplaySheets(1_500_000L, 10_000L, false, info))
        assertEquals(listOf(1, 2, 0), trickplaySheets(1_010_000L, 10_000L, true, info))
        assertEquals(listOf(1, 0, 2), trickplaySheets(1_990_000L, 10_000L, false, info))
        assertEquals(listOf(9), trickplaySheets(9_900_000L, 10_000L, true, info))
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
