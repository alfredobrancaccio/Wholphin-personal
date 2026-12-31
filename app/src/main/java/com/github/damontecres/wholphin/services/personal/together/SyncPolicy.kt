package com.github.damontecres.wholphin.services.personal.together

/*
 * Wholphin-Personal: adapted from Tally (https://github.com/Scdouglas1999/Tally) by Scdouglas1999,
 * GPL-2.0, "together/SyncPolicy.kt"
 */

import java.time.Duration
import java.time.Instant
import kotlin.math.abs

/**
 * The pure decisions of keeping a player in step with the group. The speeds follow jellyfin-web, so a TV
 * & a browser in the same group correct the same way
 */
object SyncPolicy {
    const val TICKS_PER_MS = 10_000L

    /** Below this nothing is done */
    const val MIN_DRIFT_MS = 80L

    /** Up to this the player catches up by playing a bit faster or slower, above it it jumps */
    const val MAX_SPEED_DRIFT_MS = 2_000L

    /** Without a speed to change, such as with audio passthrough, only jumps: not for less than this */
    const val MIN_JUMP_MS = 1_000L

    const val CATCH_UP_SPEED = 1.1f
    const val SLOW_DOWN_SPEED = 0.9f

    const val CHECK_INTERVAL_MS = 1_000L

    /** Where the group is, for an unpause at [commandPositionMs] effective at [commandWhen] */
    fun expectedPositionMs(
        commandPositionMs: Long,
        commandWhen: Instant,
        serverNow: Instant,
    ): Long = commandPositionMs + Duration.between(commandWhen, serverNow).toMillis().coerceAtLeast(0)

    sealed interface Correction {
        data object None : Correction

        /** Play at [speed] for [forMs], then at 1 again */
        data class Speed(
            val speed: Float,
            val forMs: Long,
        ) : Correction

        data class Seek(
            val toMs: Long,
        ) : Correction
    }

    fun correction(
        actualMs: Long,
        expectedMs: Long,
        canChangeSpeed: Boolean,
    ): Correction {
        val drift = expectedMs - actualMs // > 0: behind
        val size = abs(drift)
        return when {
            size < MIN_DRIFT_MS -> {
                Correction.None
            }

            !canChangeSpeed -> {
                if (size < MIN_JUMP_MS) Correction.None else Correction.Seek(expectedMs)
            }

            size <= MAX_SPEED_DRIFT_MS -> {
                val speed = if (drift > 0) CATCH_UP_SPEED else SLOW_DOWN_SPEED
                Correction.Speed(speed, (size / abs(speed - 1f)).toLong())
            }

            else -> {
                Correction.Seek(expectedMs)
            }
        }
    }
}
