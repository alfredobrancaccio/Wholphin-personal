package com.github.damontecres.wholphin.ui.playback

import androidx.compose.ui.text.intl.Locale
import androidx.media3.common.Player
import androidx.media3.common.text.Cue
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.ItemPlayback
import com.github.damontecres.wholphin.data.model.Playlist
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.ui.formatBitrate
import com.github.damontecres.wholphin.util.LoadingState
import io.github.peerless2012.ass.media.AssHandler
import org.jellyfin.sdk.model.api.MediaSegmentDto

data class PlaybackState(
    val loading: LoadingState = LoadingState.Loading,
    val currentMediaInfo: CurrentMediaInfo = CurrentMediaInfo.EMPTY,
    val currentPlayback: CurrentPlayback? = null,
    val currentItemPlayback: ItemPlayback? = null,
    val currentSegment: MediaSegmentState? = null,
    val analyticsState: AnalyticsState = AnalyticsState(),
    val subtitleCues: List<Cue> = emptyList(),
    val nextUp: BaseItem? = null,
    /** Wholphin-Personal: [nextUp] asks whether someone is still watching, nothing starts by itself */
    val askStillWatching: Boolean = false,
    /** Wholphin-Personal: [nextUp] waits to be chosen, the sleep timer was reached */
    val nextUpHeld: Boolean = false,
    /** Wholphin-Personal: in a group, [nextUp] shown during the credits: nothing starts until the video ends */
    val nextUpBeforeEnd: Boolean = false,
    /** Wholphin-Personal: subtitles on only while what was skipped back over plays again */
    val rewindSubtitles: Boolean = false,
    val playlistIndex: Int = 0,
    val playlist: Playlist = Playlist(emptyList()),
    val maxBitrate: Long = -1L,
) {
    val hasNext: Boolean get() = (playlistIndex + 1) < playlist.items.size
    val hasPrevious: Boolean get() = playlistIndex > 0
    val upcomingItems: List<PlaylistItem>
        get() =
            playlist.items.subList(
                (playlistIndex + 1).coerceAtMost(playlist.items.size),
                playlist.items.size,
            )

    fun nextItem(): PlaylistItem? = playlist.items.getOrNull(playlistIndex + 1)
}

/** Wholphin-Personal: what happens to the next video */
enum class NextUpStart {
    /** It starts by itself */
    AUTO,

    /** It would, but the remote has not been touched for long: asked first */
    ASK,

    /** Only when chosen */
    MANUAL,
}

data class PlayerInstance(
    val player: Player,
    val backend: PlayerBackend,
    val assHandler: AssHandler?,
)

data class MediaSegmentState(
    val segment: MediaSegmentDto,
    val interacted: Boolean,
)

data class AnalyticsState(
    val bitrate: String = formatBitrate(0),
    val bitrateEstimate: String = formatBitrate(0),
    val droppedFrames: Int = 0,
)

data class SubtitleSearchState(
    val status: SubtitleSearchStatus = SubtitleSearchStatus.Inactive,
    val language: String = Locale.current.language,
)
