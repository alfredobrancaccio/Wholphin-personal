package com.github.damontecres.wholphin.services.personal.together

/*
 * Wholphin-Personal: after the tests of Tally (https://github.com/Scdouglas1999/Tally) by Scdouglas1999,
 * GPL-2.0
 */

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class SyncPolicyTest {
    private val start = Instant.parse("2026-01-01T20:00:00Z")

    @Test
    fun theGroupMovesOnFromTheOrder() {
        assertEquals(65_000L, SyncPolicy.expectedPositionMs(60_000, start, start.plusSeconds(5)))
        // An order not yet due
        assertEquals(60_000L, SyncPolicy.expectedPositionMs(60_000, start, start.minusSeconds(1)))
    }

    @Test
    fun smallDriftsChangeTheSpeedLargeOnesJump() {
        assertEquals(SyncPolicy.Correction.None, SyncPolicy.correction(10_000, 10_050, true))
        assertEquals(SyncPolicy.CATCH_UP_SPEED, (SyncPolicy.correction(10_000, 10_500, true) as SyncPolicy.Correction.Speed).speed)
        assertEquals(SyncPolicy.SLOW_DOWN_SPEED, (SyncPolicy.correction(10_500, 10_000, true) as SyncPolicy.Correction.Speed).speed)
        assertEquals(SyncPolicy.Correction.Seek(20_000), SyncPolicy.correction(10_000, 20_000, true))
    }

    @Test
    fun withoutASpeedToChangeOnlyWorthwhileJumps() {
        assertEquals(SyncPolicy.Correction.None, SyncPolicy.correction(10_000, 10_500, false))
        assertEquals(SyncPolicy.Correction.Seek(11_500), SyncPolicy.correction(10_000, 11_500, false))
    }

    @Test
    fun theQuickestExchangeGivesTheClock() {
        val clock = ServerClock()

        fun sample(
            out: Long,
            back: Long,
        ) = ClockSample(
            sentAt = start,
            serverReceived = start.plusMillis(5_000 + out),
            serverSent = start.plusMillis(5_000 + out),
            receivedAt = start.plusMillis(out + back),
        )
        clock.add(sample(400, 100))
        clock.add(sample(10, 10))
        assertEquals(5_000L, clock.offset.toMillis())
        assertEquals(20L, clock.pingMs)
    }
}
