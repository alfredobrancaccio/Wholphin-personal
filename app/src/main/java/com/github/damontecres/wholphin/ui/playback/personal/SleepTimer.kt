package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: pauses the video after a while, or does not go past the one playing. It lives
 * as long as the player & is not saved
 */

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class SleepChoice(
    val minutes: Int? = null,
) {
    OFF,
    MINUTES_15(15),
    MINUTES_30(30),
    MINUTES_45(45),
    MINUTES_60(60),
    MINUTES_90(90),
    END_OF_ITEM,
}

/** The last minute, when the warning shows & the time left counts the seconds */
private const val LAST_SECONDS = 60L

data class SleepTimerState(
    val choice: SleepChoice = SleepChoice.OFF,
    /** What is shown as left, whole minutes until the last one, null without a time to reach */
    val secondsShown: Long? = null,
    /** The last minute, unless the warning was closed */
    val warning: Boolean = false,
)

/**
 * @param now milliseconds which also pass while the video is paused
 */
class SleepTimer(
    private val now: () -> Long,
) {
    private var deadline: Long? = null
    private var warningClosed = false
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state

    /** Choosing the one in use starts it again */
    fun choose(choice: SleepChoice) {
        deadline = choice.minutes?.let { now() + it * 60_000L }
        warningClosed = false
        _state.value = SleepTimerState(choice)
        update()
    }

    fun off() = choose(SleepChoice.OFF)

    fun addMinutes(minutes: Int) {
        deadline = deadline?.plus(minutes * 60_000L) ?: return
        warningClosed = false
        update()
    }

    fun closeWarning() {
        warningClosed = true
        update()
    }

    /** @return true once, when the time is over: the timer is then off */
    fun tick(): Boolean {
        val end = deadline ?: return false
        if (now() >= end) {
            off()
            return true
        }
        update()
        return false
    }

    private fun update() {
        val end = deadline ?: return
        // Rounded up: a second left is not nothing left
        val seconds = (end - now() + 999) / 1000
        _state.value =
            _state.value.copy(
                secondsShown = if (seconds > LAST_SECONDS) (seconds + 59) / 60 * 60 else seconds,
                warning = seconds <= LAST_SECONDS && !warningClosed,
            )
    }
}
