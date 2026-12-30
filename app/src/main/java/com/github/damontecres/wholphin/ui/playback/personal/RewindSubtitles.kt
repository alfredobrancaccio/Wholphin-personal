package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: with the subtitles off, they show while what was skipped back over plays again
 */

import androidx.media3.common.Player
import com.github.damontecres.wholphin.ui.seekBack
import kotlin.time.Duration

/** A shorter step back is not one */
private const val SHORTEST_REWIND_MS = 2_000L

/**
 * Where the subtitles go off again after a seek from [fromMs] to [toMs], null if they are not (or no
 * longer) to be shown. [returnAt] is where that was before the seek
 */
fun rewindReturn(
    returnAt: Long?,
    fromMs: Long,
    toMs: Long,
): Long? =
    when {
        toMs < fromMs && fromMs - toMs >= SHORTEST_REWIND_MS -> maxOf(returnAt ?: fromMs, fromMs)
        returnAt != null && toMs >= returnAt -> null
        else -> returnAt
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

fun Player.seekBackOnResume(duration: Duration) = ResumeStep.run { seekBack(duration) }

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
    seekTo(positionMs)
    SeekCommands.made(this, from, positionMs)
}
