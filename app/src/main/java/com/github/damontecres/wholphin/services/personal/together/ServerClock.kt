package com.github.damontecres.wholphin.services.personal.together

/*
 * Wholphin-Personal: adapted from Tally (https://github.com/Scdouglas1999/Tally) by Scdouglas1999,
 * GPL-2.0, "together/ServerClock.kt"
 */

import java.time.Duration
import java.time.Instant

/** One NTP-like exchange with the server: local readings around the request & the server's own two */
data class ClockSample(
    val sentAt: Instant,
    val serverReceived: Instant,
    val serverSent: Instant,
    val receivedAt: Instant,
) {
    /** Network time only */
    val roundTrip: Duration
        get() = Duration.between(sentAt, receivedAt).minus(Duration.between(serverReceived, serverSent))

    /** Server clock − local clock */
    val offset: Duration
        get() = Duration.between(sentAt, serverReceived).plus(Duration.between(receivedAt, serverSent)).dividedBy(2)
}

/** The server's clock as best known: the quickest of the last exchanges bounds the error best */
class ServerClock {
    private val samples = ArrayDeque<ClockSample>()

    fun add(sample: ClockSample) {
        samples.addLast(sample)
        while (samples.size > WINDOW) samples.removeFirst()
    }

    val offset: Duration get() = samples.minByOrNull { it.roundTrip }?.offset ?: Duration.ZERO

    val pingMs: Long get() = samples.minByOrNull { it.roundTrip }?.roundTrip?.toMillis() ?: 0L

    fun serverNow(localNow: Instant): Instant = localNow.plus(offset)

    fun toLocal(serverTime: Instant): Instant = serverTime.minus(offset)

    companion object {
        const val WINDOW = 8
        const val INTERVAL_MS = 10_000L
    }
}
