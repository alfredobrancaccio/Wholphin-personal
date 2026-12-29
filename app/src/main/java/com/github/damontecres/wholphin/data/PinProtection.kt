package com.github.damontecres.wholphin.data

/*
 * Wholphin-Personal: the PIN of a profile is kept encrypted, in its own column, & after 5 wrong ones in
 * a row there is a wait which grows. The count is kept outside of the database, whose schema is upstream's
 */

import android.content.Context
import androidx.core.content.edit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** A PIN saved before it was encrypted is read as it is. One which can no longer be read matches nothing */
fun pinMatches(
    saved: String?,
    typed: String,
): Boolean = saved != null && decryptIfNeeded(saved) == typed

private const val PIN_SHORTEST = 4
private const val FREE_ERRORS = 4
private val FIRST_WAIT = 30.seconds
private val LONGEST_WAIT = 15.minutes

/** The wait after [errors] wrong PINs in a row: none for the first four, then doubling */
fun pinWait(errors: Int): Duration =
    if (errors <= FREE_ERRORS) {
        Duration.ZERO
    } else {
        (FIRST_WAIT * (1 shl (errors - FREE_ERRORS - 1).coerceAtMost(10))).coerceAtMost(LONGEST_WAIT)
    }

sealed interface PinResult {
    data object Right : PinResult

    /** Not the PIN, or not all of it yet */
    data object NotYet : PinResult

    data class Wait(
        val time: Duration,
    ) : PinResult
}

/**
 * One for each time the PIN is asked. What is typed is checked at every sign, so one asking tries one
 * PIN: it counts as wrong as soon as it has the signs of the shortest one without being right
 */
class PinAsking(
    context: Context,
    private val userRowId: Int,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val saved = context.getSharedPreferences("personal_pin_attempts", Context.MODE_PRIVATE)
    private var counted = false

    private fun errors() = saved.getInt("errors/$userRowId", 0)

    /** How long before the PIN can be typed. Never more than the whole wait, if the clock was moved back */
    fun waitLeft(): Duration =
        (saved.getLong("until/$userRowId", 0) - now())
            .milliseconds
            .coerceIn(Duration.ZERO, pinWait(errors()))

    fun check(
        savedPin: String?,
        typed: String,
    ): PinResult {
        // One already counted can be finished: the right PIN may be longer
        if (!counted) {
            val wait = waitLeft()
            if (wait > Duration.ZERO) return PinResult.Wait(wait)
        }
        if (pinMatches(savedPin, typed)) {
            saved.edit {
                remove("errors/$userRowId")
                remove("until/$userRowId")
            }
            return PinResult.Right
        }
        if (!counted && typed.length >= PIN_SHORTEST) {
            counted = true
            val errors = errors() + 1
            saved.edit(commit = true) {
                putInt("errors/$userRowId", errors)
                putLong("until/$userRowId", now() + pinWait(errors).inWholeMilliseconds)
            }
        }
        return PinResult.NotYet
    }
}
