package com.github.damontecres.wholphin.ui.playback.personal

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.CurrentPlayback
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.util.StreamFormatting
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.VideoRange

/**
 * What is being played
 *
 * [badges] describe the stream which reaches the player; [source] the file, only when the video is being converted
 */
data class TechnicalInfo(
    val badges: List<String>,
    val method: PlayMethod?,
    val source: String?,
)

/**
 * Builds the info from the actual session. Anything unknown is left out rather than guessed.
 */
fun technicalInfo(
    resources: Resources,
    playback: CurrentPlayback,
): TechnicalInfo {
    val streams = playback.mediaSourceInfo.mediaStreams.orEmpty()
    val video = streams.firstOrNull { it.type == MediaStreamType.VIDEO }
    val audio =
        streams.firstOrNull { it.type == MediaStreamType.AUDIO && it.index == playback.audioIndex }
            ?: streams.firstOrNull { it.type == MediaStreamType.AUDIO }
    val transcoding = playback.playMethod == PlayMethod.TRANSCODE
    val info = playback.transcodeInfo
    val videoDirect = !transcoding || info?.isVideoDirect == true
    val audioDirect = !transcoding || info?.isAudioDirect == true

    fun resolution(
        width: Int?,
        height: Int?,
        interlaced: Boolean,
    ) = if (width != null && height != null) StreamFormatting.resolutionString(width, height, interlaced) else null

    val sourceResolution = video?.let { resolution(it.width, it.height, it.isInterlaced) }
    val badges =
        buildList {
            if (videoDirect) {
                sourceResolution?.let(::add)
                video?.let {
                    if (it.videoRange == VideoRange.SDR) {
                        add("SDR")
                    } else {
                        StreamFormatting
                            .formatVideoRange(resources, it.videoRange, it.videoRangeType, it.videoDoViTitle)
                            ?.let(::add)
                    }
                }
            } else {
                // The range of a converted video is not reported, so it is not shown
                resolution(info?.width, info?.height, false)?.let(::add)
                info?.videoCodec?.let { add(it.uppercase()) }
            }
            if (audioDirect) {
                audio?.let {
                    StreamFormatting.formatAudioCodec(resources, it.codec, it.profile)?.let(::add)
                    (it.channelLayout ?: it.channels?.let { count -> "$count ch" })?.let(::add)
                }
            } else {
                info?.audioCodec?.let { StreamFormatting.formatAudioCodec(resources, it, null)?.let(::add) }
                info?.audioChannels?.let { add("$it ch") }
            }
        }
    val source =
        if (videoDirect) {
            null
        } else {
            listOfNotNull(sourceResolution, video?.codec?.uppercase()).joinToString(" ").ifBlank { null }
        }
    return TechnicalInfo(badges, playback.playMethod, source)
}

/** One discreet line, bottom left */
@Composable
fun TechnicalInfoRow(
    playback: CurrentPlayback?,
    modifier: Modifier = Modifier,
) {
    if (playback == null) return
    val resources = LocalResources.current
    val info = remember(playback, resources) { technicalInfo(resources, playback) }
    val method =
        when (info.method) {
            PlayMethod.TRANSCODE -> stringResource(R.string.transcoding)
            PlayMethod.DIRECT_STREAM -> stringResource(R.string.direct_stream)
            PlayMethod.DIRECT_PLAY -> stringResource(R.string.direct_play)
            null -> null
        }
    val source = info.source?.let { stringResource(R.string.player_source_value, it) }
    Text(
        text = (info.badges + listOfNotNull(method, source)).joinToString(DATA_SEPARATOR),
        color = PlayerTheme.Content.copy(alpha = .65f),
        fontSize = AppText.Note,
        lineHeight = AppText.NoteLine,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.testTag("technical_info"),
    )
}
