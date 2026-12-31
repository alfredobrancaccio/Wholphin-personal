package com.github.damontecres.wholphin.ui.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.github.damontecres.wholphin.preferences.PlaybackPreferences
import com.github.damontecres.wholphin.preferences.skipBackOnResume
import com.github.damontecres.wholphin.services.personal.together.PlayerCommands
import com.github.damontecres.wholphin.ui.playback.personal.SeekCommands
import com.github.damontecres.wholphin.ui.playback.personal.jumpTo
import com.github.damontecres.wholphin.ui.playback.personal.seekBackOnResume
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import timber.log.Timber

@OptIn(UnstableApi::class)
class MediaSessionPlayer(
    private val player: Player,
    private val playbackPreferences: PlaybackPreferences,
) : ForwardingSimpleBasePlayer(player) {
    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        Timber.v("handleSetPlayWhenReady: playWhenReady=$playWhenReady")
        // Wholphin-Personal: in a group it is asked to the group
        PlayerCommands.of(player)?.let {
            if (playWhenReady) it.play() else it.pause()
            return Futures.immediateVoidFuture()
        }
        if (playWhenReady) {
            playbackPreferences.skipBackOnResume?.let {
                player.seekBackOnResume(it)
            }
        }
        return super.handleSetPlayWhenReady(playWhenReady)
    }

    // Wholphin-Personal: the seeks of the remote's media keys count as rewinds too
    override fun handleSeek(
        mediaItemIndex: Int,
        positionMs: Long,
        seekCommand: Int,
    ): ListenableFuture<*> {
        PlayerCommands.of(player)?.let {
            if (positionMs != C.TIME_UNSET) player.jumpTo(positionMs)
            return Futures.immediateVoidFuture()
        }
        val from = player.currentPosition
        val result = super.handleSeek(mediaItemIndex, positionMs, seekCommand)
        SeekCommands.made(player, from, positionMs)
        return result
    }
}
