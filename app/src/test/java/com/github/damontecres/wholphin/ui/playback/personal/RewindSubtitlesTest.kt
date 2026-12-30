package com.github.damontecres.wholphin.ui.playback.personal

import com.github.damontecres.wholphin.preferences.rewindMaxChoices
import com.github.damontecres.wholphin.preferences.rewindMaxLabel
import com.github.damontecres.wholphin.preferences.rewindMaxSeconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val MAX = 60_000L

class RewindSubtitlesTest {
    private val skips = RewindSkips()

    private fun seek(
        returnAt: Long?,
        from: Long,
        to: Long,
        at: Long = 0,
    ) = skips.after(returnAt, from, to, at, MAX)

    @Test
    fun upToTheLongestIncluded() {
        assertEquals(200_000L, seek(null, 200_000, 140_000))
        skips.reset()
        assertNull(seek(null, 200_000, 139_400))
    }

    @Test
    fun morePressesAreAddedUp() {
        assertEquals(200_000L, seek(null, 200_000, 170_000))
        // Still on long after: what counts is the furthest point left
        assertEquals(200_000L, seek(200_000, 175_000, 145_000, at = 10_000))
        assertNull(seek(200_000, 145_000, 115_000, at = 20_000))
    }

    @Test
    fun onceTooFarTheNextPressDoesNotBringThemBack() {
        assertNull(seek(null, 200_000, 100_000))
        assertNull(seek(null, 100_000, 90_000, at = 2_999))
        assertNull(seek(null, 91_000, 81_000, at = 5_998))
        // Three seconds without one: a new skip
        assertEquals(82_000L, seek(null, 82_000, 72_000, at = 8_998))
    }

    @Test
    fun forwardBeforeAndBeyondThePoint() {
        assertEquals(60_000L, seek(60_000, 30_000, 45_000))
        assertNull(seek(60_000, 30_000, 60_000))
        assertNull(seek(60_000, 30_000, 90_000))
        assertNull(seek(null, 30_000, 90_000))
    }

    @Test
    fun beyondThePointLeftTheSkipStartsAgain() {
        assertNull(seek(null, 200_000, 100_000))
        assertNull(seek(null, 100_000, 210_000, at = 1_000))
        assertEquals(210_000L, seek(null, 210_000, 200_000, at = 2_000))
    }

    @Test
    fun underTwoSecondsIsNotOne() {
        assertNull(seek(null, 30_000, 28_500))
        skips.reset()
        assertEquals(60_000L, seek(60_000, 30_000, 28_500))
    }

    private fun values(skip: Int) = rewindMaxChoices(skip * 1000L)

    @Test
    fun theValuesAreMultiplesOfSkipBack() {
        val base = listOf(5, 10, 15, 20, 25, 30, 40, 50, 60, 90, 120, 150, 180, 210, 240, 270, 300)
        assertEquals(base, values(5))
        assertEquals(base.filter { it % 10 == 0 }, values(10))
        assertEquals(listOf(15, 30, 45, 60, 90, 120, 150, 180, 210, 240, 270, 300), values(15))
        assertEquals((20..300 step 20).toList(), values(20))
        assertEquals((25..300 step 25).toList(), values(25))
        assertEquals(listOf(30, 60, 90, 120, 150, 180, 210, 240, 270, 300), values(30))
        (5..300 step 5).forEach { skip ->
            assert(values(skip).all { it % skip == 0 }) { "not a multiple of $skip" }
            assert(values(skip).size <= 17)
        }
    }

    @Test
    fun theValueInForce() {
        // Nothing saved: one minute, or the nearest
        assertEquals(60, rewindMaxSeconds(0, 30_000))
        assertEquals(90, rewindMaxSeconds(0, 90_000))
        // One saved which is not offered any more
        assertEquals(30, rewindMaxSeconds(15, 30_000))
        assertEquals("1:30", rewindMaxLabel(90))
    }
}
