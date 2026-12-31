package com.github.damontecres.wholphin.services.personal.together

/*
 * Wholphin-Personal: the commands the user gives, from the remote or from a device controlling this TV,
 * go through these. In a group they are asked to the server, out of it they are the player's as always.
 * Pauses decided by the system never come here
 */

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util

interface GroupControls {
    /** Whether [player] is in step with a group now */
    fun controls(player: Player): Boolean

    fun play()

    fun pause()

    fun seekTo(positionMs: Long)

    /** This TV looks elsewhere for a while (scrubbing, searching subtitles): nothing moves it */
    fun hold()

    /** Back to where the group is */
    fun release()
}

object PlayerCommands {
    var group: GroupControls? = null

    fun of(player: Player): GroupControls? = group?.takeIf { it.controls(player) }
}

val Player.inGroup: Boolean get() = PlayerCommands.of(this) != null

fun Player.userPlay() {
    val group = PlayerCommands.of(this)
    if (group != null) group.play() else play()
}

fun Player.userPause() {
    val group = PlayerCommands.of(this)
    if (group != null) group.pause() else pause()
}

@OptIn(UnstableApi::class)
fun Player.userPlayPause() {
    val group = PlayerCommands.of(this)
    when {
        group == null -> Util.handlePlayPauseButtonAction(this)
        Util.shouldShowPlayButton(this) -> group.play()
        else -> group.pause()
    }
}

fun Player.userSeekTo(positionMs: Long) {
    val group = PlayerCommands.of(this)
    if (group != null) group.seekTo(positionMs) else seekTo(positionMs)
}

/** @return false out of a group, where the caller pauses as always */
fun Player.groupHold(): Boolean {
    val group = PlayerCommands.of(this) ?: return false
    group.hold()
    return true
}

/** @return false out of a group, where the caller resumes as always */
fun Player.groupRelease(): Boolean {
    val group = PlayerCommands.of(this) ?: return false
    group.release()
    return true
}
