package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: with the subtitles off, they show while what was skipped back over plays again
 */

import androidx.media3.common.Player
import com.github.damontecres.wholphin.services.personal.together.inGroup
import com.github.damontecres.wholphin.services.personal.together.userSeekTo
import com.github.damontecres.wholphin.ui.seekBack
import kotlin.time.Duration

/** A shorter step back is not one */
private const val SHORTEST_REWIND_MS = 2_000L

/** A seek starts a moment after the position it is worked out from: not to fail the exact value */
private const val SLACK_MS = 500L

/** Seeks closer than this to each other are one */
private const val ONE_SKIP_MS = 3_000L

/**
 * Where the subtitles of a rewind go off. What counts is how far back the arrival is from the
 * furthest point left, also over more presses: too far & they do not show
 */
class RewindSkips {
    private var left: Long? = null
    private var lastAt = 0L

    fun reset() {
        left = null
    }

    /**
     * Where the subtitles go off again after a seek from [fromMs] to [toMs] made at [nowMs], null if
     * they are not (or no longer) to be shown. [returnAt] is where that was before the seek
     */
    fun after(
        returnAt: Long?,
        fromMs: Long,
        toMs: Long,
        nowMs: Long,
        maxMs: Long,
    ): Long? {
        val recent = left?.takeIf { nowMs - lastAt < ONE_SKIP_MS }
        if (toMs < fromMs) {
            val from = listOfNotNull(recent, returnAt, fromMs).max()
            left = from
            lastAt = nowMs
            val back = from - toMs
            return from.takeIf { back <= maxMs + SLACK_MS && (returnAt != null || back >= SHORTEST_REWIND_MS) }
        }
        if (recent != null) {
            if (toMs >= recent) left = null else lastAt = nowMs
        }
        return returnAt?.takeIf { toMs < it }
    }
}

/** Whether the seek being made is the small step back on resuming from a pause */
object ResumeStep {
    var inProgress = false
        private set

    fun run(seek: () -> Unit) {
        inProgress = true
        try {
            seek()
        } finally {
            inProgress = false
        }
    }
}

fun Player.seekBackOnResume(duration: Duration) {
    // Not in a group: it would move everyone
    if (!inGroup) ResumeStep.run { seekBack(duration) }
}

/**
 * The seeks asked by the app's own controls. MPV says nothing when the position jumps, unlike
 * ExoPlayer, so for it this is how a rewind is known
 */
object SeekCommands {
    var listener: ((player: Player, fromMs: Long, toMs: Long) -> Unit)? = null

    fun made(
        player: Player,
        fromMs: Long,
        toMs: Long,
    ) {
        if (toMs >= 0) listener?.invoke(player, fromMs, toMs)
    }
}

/** A [Player.seekTo] which may go back */
fun Player.jumpTo(positionMs: Long) {
    val from = currentPosition
    userSeekTo(positionMs)
    SeekCommands.made(this, from, positionMs)
}
