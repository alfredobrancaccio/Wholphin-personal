package com.github.damontecres.wholphin.ui.playback

import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.ShowNextUpWhen
import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.extensions.inWholeTicks
import org.junit.Assert
import org.junit.Test
import java.util.UUID
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TerminalOutroTest {
    private val itemId = UUID.randomUUID()
    private val duration = 20.minutes

    private fun segment(
        start: Duration,
        end: Duration,
        type: MediaSegmentType = MediaSegmentType.OUTRO,
        item: UUID = itemId,
    ) = MediaSegmentDto(
        id = UUID.randomUUID(),
        itemId = item,
        type = type,
        startTicks = start.inWholeTicks,
        endTicks = end.inWholeTicks,
    )

    private fun find(
        vararg segments: MediaSegmentDto,
        duration: Duration? = this.duration,
    ) = findTerminalOutro(segments.toList(), itemId, duration)

    @Test
    fun `tolerance is 5 seconds`() {
        Assert.assertEquals(5.seconds, TERMINAL_OUTRO_TOLERANCE)
    }

    @Test
    fun `outro ending exactly at the end is terminal`() {
        val outro = segment(18.minutes, duration)
        Assert.assertEquals(outro, find(outro))
    }

    @Test
    fun `outro ending below the threshold is terminal`() {
        val outro = segment(18.minutes, duration - 4.seconds)
        Assert.assertEquals(outro, find(outro))
        val outro2 = segment(18.minutes, duration - 4999.milliseconds)
        Assert.assertEquals(outro2, find(outro2))
    }

    @Test
    fun `outro ending exactly at the threshold is terminal`() {
        val outro = segment(18.minutes, duration - 5.seconds)
        Assert.assertEquals(outro, find(outro))
    }

    @Test
    fun `outro ending above the threshold is not terminal`() {
        Assert.assertNull(find(segment(18.minutes, duration - 5001.milliseconds)))
        Assert.assertNull(find(segment(18.minutes, duration - 6.seconds)))
        Assert.assertNull(find(segment(18.minutes, duration - 2.minutes)))
    }

    @Test
    fun `outro ending slightly after the duration is terminal`() {
        val outro = segment(18.minutes, duration + 3.seconds)
        Assert.assertEquals(outro, find(outro))
        val outro2 = segment(18.minutes, duration + 5.seconds)
        Assert.assertEquals(outro2, find(outro2))
    }

    @Test
    fun `outro ending far after the duration is inconsistent and ignored`() {
        Assert.assertNull(find(segment(18.minutes, duration + 5001.milliseconds)))
        Assert.assertNull(find(segment(18.minutes, duration + 10.minutes)))
    }

    @Test
    fun `unknown or invalid duration`() {
        val outro = segment(18.minutes, duration)
        Assert.assertNull(find(outro, duration = null))
        Assert.assertNull(find(outro, duration = Duration.ZERO))
        Assert.assertNull(find(outro, duration = (-1).seconds))
        Assert.assertNull(find(outro, duration = Duration.INFINITE))
    }

    @Test
    fun `player duration conversion`() {
        Assert.assertNull(playerDurationOrNull(androidx.media3.common.C.TIME_UNSET))
        Assert.assertNull(playerDurationOrNull(0))
        Assert.assertNull(playerDurationOrNull(-5))
        Assert.assertEquals(1500.milliseconds, playerDurationOrNull(1500))
    }

    @Test
    fun `no segments`() {
        Assert.assertNull(findTerminalOutro(emptyList(), itemId, duration))
    }

    @Test
    fun `only other segment types`() {
        val segments =
            MediaSegmentType.entries
                .filter { it != MediaSegmentType.OUTRO }
                .map { segment(18.minutes, duration, it) }
        Assert.assertNull(findTerminalOutro(segments, itemId, duration))
    }

    @Test
    fun `preview at the end is not part of the outro`() {
        val outro = segment(18.minutes, 19.minutes)
        val preview = segment(19.minutes, duration, MediaSegmentType.PREVIEW)
        Assert.assertNull(find(outro, preview))
        // Preview alone is never an outro
        Assert.assertNull(find(preview))
    }

    @Test
    fun `segment for another item is ignored`() {
        Assert.assertNull(find(segment(18.minutes, duration, item = UUID.randomUUID())))
    }

    @Test
    fun `intermediate outro followed by post credits scene`() {
        val outro = segment(15.minutes, 16.minutes)
        Assert.assertNull(find(outro))
    }

    @Test
    fun `multiple outros only the last one reaching the end is terminal`() {
        val first = segment(5.minutes, 6.minutes)
        val second = segment(10.minutes, 11.minutes)
        val last = segment(18.minutes, duration)
        Assert.assertEquals(last, find(first, second, last))
        // Order does not matter
        Assert.assertEquals(last, find(last, first, second))
        Assert.assertEquals(last, find(second, last, first))
        // Without the last one, none are terminal
        Assert.assertNull(find(first, second))
    }

    @Test
    fun `overlapping terminal outros choose the one starting last`() {
        val a = segment(17.minutes, duration)
        val b = segment(18.minutes, duration - 1.seconds)
        Assert.assertEquals(b, find(a, b))
        Assert.assertEquals(b, find(b, a))
    }

    @Test
    fun `invalid timestamps are ignored`() {
        // end before start
        Assert.assertNull(find(segment(duration, 18.minutes)))
        // empty
        Assert.assertNull(find(segment(duration, duration)))
        // negative start
        Assert.assertNull(find(segment((-1).seconds, duration)))
        // starts after the content ends
        Assert.assertNull(find(segment(duration + 1.seconds, duration + 3.seconds)))
        // starts at the end of the content
        Assert.assertNull(find(segment(duration, duration + 3.seconds)))
    }

    @Test
    fun `invalid outro does not hide a valid one`() {
        val valid = segment(18.minutes, duration)
        val invalid = segment(duration, 18.minutes)
        Assert.assertEquals(valid, find(invalid, valid))
        Assert.assertEquals(valid, find(valid, invalid))
    }

    @Test
    fun `next up preference values are stable and displayed with automatic before never`() {
        Assert.assertEquals(0, ShowNextUpWhen.END_OF_PLAYBACK.number)
        Assert.assertEquals(1, ShowNextUpWhen.DURING_CREDITS.number)
        Assert.assertEquals(2, ShowNextUpWhen.NEXT_UP_NEVER.number)
        Assert.assertEquals(3, ShowNextUpWhen.AUTOMATIC.number)

        val pref = AppPreference.ShowNextUpTiming
        Assert.assertEquals(ShowNextUpWhen.AUTOMATIC, pref.defaultValue)
        // Display order: end of playback, credits, automatic, never
        val displayed = (0..3).map { pref.indexToValue(it) }
        Assert.assertEquals(
            listOf(
                ShowNextUpWhen.END_OF_PLAYBACK,
                ShowNextUpWhen.DURING_CREDITS,
                ShowNextUpWhen.AUTOMATIC,
                ShowNextUpWhen.NEXT_UP_NEVER,
            ),
            displayed,
        )
        displayed.forEachIndexed { index, value -> Assert.assertEquals(index, pref.valueToIndex(value)) }
        Assert.assertEquals(0, pref.valueToIndex(ShowNextUpWhen.UNRECOGNIZED))
    }
}
