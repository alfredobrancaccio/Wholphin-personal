package com.github.damontecres.wholphin.ui.playback.personal

import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.extensions.inWholeTicks
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

class WatchedOnNextTest {
    private val duration = 100_000L

    private fun credits(startMs: Long) =
        MediaSegmentDto(
            id = UUID.randomUUID(),
            itemId = UUID.randomUUID(),
            type = MediaSegmentType.OUTRO,
            startTicks = startMs.milliseconds.inWholeTicks,
            endTicks = duration.milliseconds.inWholeTicks,
        )

    @Test
    fun theCreditsDecide() {
        assertFalse(countsAsWatched(59_999, duration, listOf(credits(60_000))))
        assertTrue(countsAsWatched(60_000, duration, listOf(credits(60_000))))
        assertTrue(countsAsWatched(70_000, duration, listOf(credits(90_000), credits(60_000))))
        // 75% does not count with credits later than that
        assertFalse(countsAsWatched(80_000, duration, listOf(credits(95_000))))
    }

    @Test
    fun withoutCreditsBeyondThreeQuarters() {
        assertFalse(countsAsWatched(75_000, duration, emptyList()))
        assertTrue(countsAsWatched(76_000, duration, emptyList()))
        // Credits at the start are not the end of the video
        assertFalse(countsAsWatched(50_000, duration, listOf(credits(10_000))))
        assertTrue(countsAsWatched(76_000, duration, listOf(credits(10_000))))
    }

    @Test
    fun withoutADurationNothing() {
        assertFalse(countsAsWatched(76_000, null, listOf(credits(60_000))))
        assertFalse(countsAsWatched(76_000, 0, emptyList()))
    }
}
