package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the subtitles to go with an audio chosen by hand, with the way back to what
 * there was before the first change
 */

import android.content.Context
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.TrackIndex
import com.github.damontecres.wholphin.preferences.AudioChangeSubtitles
import com.github.damontecres.wholphin.services.SubtitlesBefore
import com.github.damontecres.wholphin.services.SubtitlesShown
import com.github.damontecres.wholphin.services.TrackIdentity
import com.github.damontecres.wholphin.services.subtitlesAfterAudio
import com.github.damontecres.wholphin.services.subtitlesShown
import com.github.damontecres.wholphin.util.languageName
import com.github.damontecres.wholphin.util.sameLanguage
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType

/**
 * @param subtitleIndex to choose, also [TrackIndex.DISABLED] or [TrackIndex.ONLY_FORCED]
 * @param before to remember for the way back, null to forget it
 */
data class SubtitlePlan(
    val subtitleIndex: Int,
    val shown: SubtitlesShown,
    val before: SubtitlesBefore?,
)

/** Null when the rule does not apply & the app goes on as it always has */
fun planSubtitles(
    mode: AudioChangeSubtitles,
    fullWhenOff: Boolean,
    oldAudio: String?,
    newAudio: String?,
    preferredLanguage: String?,
    streams: List<MediaStream>,
    active: MediaStream?,
    onlyForced: Boolean,
    remembered: SubtitlesBefore?,
): SubtitlePlan? {
    val subtitles = streams.filter { it.type == MediaStreamType.SUBTITLE }

    fun table(before: SubtitlesShown) = subtitlesAfterAudio(mode, fullWhenOff, before, oldAudio, newAudio, preferredLanguage, subtitles)

    val current = subtitlesShown(active, onlyForced)
    val applies = table(current) ?: return null
    // With the audio of then playing, what there is now is where one starts from
    val start = remembered?.takeUnless { it.audio.sameLanguage(oldAudio) }
    if (start != null && start.audio.sameLanguage(newAudio)) {
        val index =
            when {
                start.onlyForced -> TrackIndex.ONLY_FORCED
                start.shown == SubtitlesShown.OFF -> TrackIndex.DISABLED
                else -> start.track?.findIn(subtitles)?.index
            }
        if (index != null) return SubtitlePlan(index, start.shown, before = null)
    }
    val result = if (start == null) applies else table(start.shown) ?: return null
    return SubtitlePlan(
        subtitleIndex = result.track?.index ?: TrackIndex.DISABLED,
        shown = result.shown,
        // Back to the language of then, without its track: forgotten all the same
        before =
            if (start != null) {
                start.takeUnless { it.audio.sameLanguage(newAudio) }
            } else {
                SubtitlesBefore(
                    audio = oldAudio!!,
                    shown = current,
                    onlyForced = onlyForced,
                    track = active?.takeUnless { onlyForced }?.let { TrackIdentity.of(it, subtitles) },
                )
            },
    )
}

/** «Audio: English · Subtitles: Italian, forced», the language of the subtitles only if another one */
fun audioChangedMessage(
    context: Context,
    audio: String?,
    shown: SubtitlesShown,
    subtitle: String?,
): String {
    val state =
        context.getString(
            when (shown) {
                SubtitlesShown.FULL -> R.string.personal_subtitles_full
                SubtitlesShown.FORCED -> R.string.personal_subtitles_forced
                SubtitlesShown.OFF -> R.string.personal_subtitles_off
            },
        )
    val subtitles =
        if (shown != SubtitlesShown.OFF && subtitle != null && !subtitle.sameLanguage(audio)) {
            "${languageName(subtitle)}, $state"
        } else {
            state
        }
    return context.getString(R.string.personal_audio_subtitles_changed, languageName(audio), subtitles)
}
