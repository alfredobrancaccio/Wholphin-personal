package com.github.damontecres.wholphin.ui.playback

import android.content.res.Resources
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.services.isForcedSubtitle
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.util.StreamFormatting
import com.github.damontecres.wholphin.ui.util.StreamFormatting.mediaStreamDisplayTitle
import com.github.damontecres.wholphin.util.languageName
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType

/**
 * A slimmer [MediaStream] with minimal data for UI purposes
 *
 * @see SimpleVideoStream
 */
data class SimpleMediaStream(
    val index: Int,
    val streamTitle: String?,
    val displayTitle: String,
    /** Language name, when the server knows it */
    val language: String? = null,
    /** Format, channels & flags, only what the server reports */
    val details: String? = null,
) {
    companion object {
        fun from(
            resources: Resources,
            mediaStream: MediaStream,
            includeFlags: Boolean = true,
        ): SimpleMediaStream =
            SimpleMediaStream(
                index = mediaStream.index,
                streamTitle = mediaStream.title?.takeIf { it.isNotNullOrBlank() },
                displayTitle = mediaStreamDisplayTitle(resources, mediaStream, includeFlags),
                language =
                    mediaStream.language
                        ?.takeIf { it.isNotNullOrBlank() && it != "und" }
                        ?.let { code -> languageName(code).replaceFirstChar { it.uppercase() } },
                details = mediaStreamDetails(resources, mediaStream),
            )

        private fun mediaStreamDetails(
            resources: Resources,
            stream: MediaStream,
        ): String? =
            buildList {
                if (stream.type == MediaStreamType.AUDIO) {
                    add(StreamFormatting.formatAudioCodec(resources, stream.codec, stream.profile))
                    add(stream.channelLayout ?: stream.channels?.let { "$it ch" })
                } else {
                    add(StreamFormatting.formatSubtitleCodec(stream.codec))
                    if (stream.isHearingImpaired) add("SDH")
                    if (stream.isForcedSubtitle) add(stream.localizedForced ?: resources.getString(R.string.forced_track))
                }
                if (stream.isDefault) add(stream.localizedDefault)
                if (stream.isExternal) add(stream.localizedExternal)
            }.filterNotNull().joinToString(" · ").ifBlank { null }
    }
}

data class SimpleVideoStream(
    val index: Int,
    val hdr: Boolean,
    val is4k: Boolean,
)
