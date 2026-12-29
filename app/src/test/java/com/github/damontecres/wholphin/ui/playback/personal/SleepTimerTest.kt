package com.github.damontecres.wholphin.ui.playback.personal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {
    private var now = 0L
    private val timer = SleepTimer { now }

    private fun at(seconds: Long): Boolean {
        now = seconds * 1000
        return timer.tick()
    }

    private val state get() = timer.state.value

    @Test
    fun countsDownByMinutesThenSeconds() {
        timer.choose(SleepChoice.MINUTES_15)
        assertEquals(15 * 60L, state.secondsShown)
        at(61)
        assertEquals(14 * 60L, state.secondsShown)
        assertFalse(at(15 * 60 - 61))
        assertFalse(state.warning)
        at(15 * 60 - 60)
        assertEquals(60L, state.secondsShown)
        assertTrue(state.warning)
        at(15 * 60 - 1)
        assertEquals(1L, state.secondsShown)
    }

    @Test
    fun endsOnceAndIsThenOff() {
        timer.choose(SleepChoice.MINUTES_30)
        assertTrue(at(30 * 60))
        assertEquals(SleepTimerState(), state)
        assertFalse(timer.tick())
    }

    @Test
    fun moreTimeAndClosedWarning() {
        timer.choose(SleepChoice.MINUTES_15)
        at(14 * 60 + 30)
        timer.closeWarning()
        assertFalse(state.warning)
        at(14 * 60 + 40)
        assertFalse(state.warning)
        timer.addMinutes(15)
        assertEquals(16 * 60L, state.secondsShown)
        at(29 * 60 + 30)
        assertTrue(state.warning)
    }

    @Test
    fun choosingAgainStartsAgain() {
        timer.choose(SleepChoice.MINUTES_15)
        at(10 * 60)
        timer.choose(SleepChoice.MINUTES_15)
        assertEquals(15 * 60L, state.secondsShown)
    }

    @Test
    fun endOfItemHasNoTime() {
        timer.choose(SleepChoice.END_OF_ITEM)
        assertNull(state.secondsShown)
        assertFalse(at(100_000))
        assertEquals(SleepChoice.END_OF_ITEM, state.choice)
        timer.off()
        assertEquals(SleepChoice.OFF, state.choice)
    }
}
