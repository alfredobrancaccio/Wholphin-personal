package com.github.damontecres.wholphin.ui.redesign

import android.content.res.Resources
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ChosenStreams
import com.github.damontecres.wholphin.ui.playback.audioStreamCount
import com.github.damontecres.wholphin.ui.playback.embeddedSubtitleCount
import com.github.damontecres.wholphin.ui.playback.externalSubtitlesCount
import com.github.damontecres.wholphin.ui.util.StreamFormatting.concatWithSpace
import com.github.damontecres.wholphin.ui.util.StreamFormatting.formatAudioCodec
import com.github.damontecres.wholphin.ui.util.StreamFormatting.formatSubtitleCodec
import com.github.damontecres.wholphin.ui.util.StreamFormatting.formatVideoRange
import com.github.damontecres.wholphin.ui.util.StreamFormatting.resolutionString
import com.github.damontecres.wholphin.util.languageName

/**
 * The same data as [VideoStreamDetails][com.github.damontecres.wholphin.ui.components.VideoStreamDetails]:
 * video, codec, audio & subtitles of the chosen source, with how many others there are
 */
fun streamBadges(
    resources: Resources,
    chosenStreams: ChosenStreams?,
    numberOfVersions: Int,
): List<Badge> =
    buildList {
        val source = chosenStreams?.source
        val video = chosenStreams?.videoStream
        if (video != null) {
            val width = video.width
            val height = video.height
            val resolution =
                if (width != null && height != null) {
                    resolutionString(width, height, video.isInterlaced)
                } else {
                    null
                }
            val range = formatVideoRange(resources, video.videoRange, video.videoRangeType, video.videoDoViTitle)
            resolution.concatWithSpace(range)?.let { add(Badge(it.withOthers(numberOfVersions - 1))) }
            video.codec?.uppercase()?.let { add(Badge(it)) }
        }

        val audio = chosenStreams?.audioStream?.stream
        val audioCount = source?.audioStreamCount ?: 0
        val audioText =
            if (audioCount == 0 || audio == null) {
                resources.getString(R.string.none)
            } else {
                listOfNotNull(
                    languageName(audio.language),
                    formatAudioCodec(resources, audio.codec, audio.profile),
                    audio.channelLayout,
                ).joinToString(" ")
            }
        add(Badge(audioText.withOthers(audioCount - 1), R.string.fa_volume_high))

        val subtitle = chosenStreams?.subtitleStream?.stream
        val subtitleCount = (source?.embeddedSubtitleCount ?: 0) + (source?.externalSubtitlesCount ?: 0)
        if (subtitleCount > 0 && subtitle == null) {
            add(Badge(resources.getString(R.string.none).withOthers(subtitleCount), R.string.fa_closed_captioning))
        } else if (subtitleCount > 0 && subtitle != null) {
            val text =
                listOfNotNull(
                    languageName(subtitle.language),
                    "SDH".takeIf { subtitle.isHearingImpaired },
                    formatSubtitleCodec(subtitle.codec),
                ).joinToString(" ")
            add(Badge(text.withOthers(subtitleCount - 1), R.string.fa_closed_captioning))
        }
    }

/** What matters of the chosen source, in a few words: the picture, the sound & its language */
fun streamLine(
    resources: Resources,
    chosenStreams: ChosenStreams?,
): String? {
    val video = chosenStreams?.videoStream
    val width = video?.width
    val height = video?.height
    val resolution = if (width != null && height != null) resolutionString(width, height, video.isInterlaced) else null
    val range = video?.let { formatVideoRange(resources, it.videoRange, it.videoRangeType, it.videoDoViTitle) }
    val audio = chosenStreams?.audioStream?.stream
    return listOfNotNull(
        resolution.concatWithSpace(range),
        audio?.let {
            listOfNotNull(formatAudioCodec(resources, it.codec, it.profile), it.channelLayout)
                .joinToString(" ")
                .takeIf { text -> text.isNotBlank() }
        },
        audio?.language?.let { languageName(it) },
    ).joinToString(DATA_SEPARATOR).takeIf { it.isNotBlank() }
}

/** [streamLine] as under the data of an episode: quality, sound & subtitles */
fun episodeStreamLine(
    resources: Resources,
    chosenStreams: ChosenStreams?,
): String? {
    val video = chosenStreams?.videoStream
    val width = video?.width
    val height = video?.height
    val resolution = if (width != null && height != null) resolutionString(width, height, video.isInterlaced) else null
    val range = video?.let { formatVideoRange(resources, it.videoRange, it.videoRangeType, it.videoDoViTitle) }
    val audio = chosenStreams?.audioStream?.stream
    val subtitle = chosenStreams?.subtitleStream?.stream
    return listOfNotNull(
        resolution.concatWithSpace(range),
        audio?.let {
            listOfNotNull(languageName(it.language), it.channelLayout)
                .joinToString(" ")
                .takeIf { text -> text.isNotBlank() }
        },
        subtitle?.language?.let { languageName(it) }?.let { resources.getString(R.string.personal_subtitles_line, it) },
    ).joinToString(DATA_SEPARATOR).takeIf { it.isNotBlank() }
}

private fun String.withOthers(others: Int) = if (others > 0) "$this (+$others)" else this
