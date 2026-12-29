package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: what holding OK on "Subtitles" turns on, & what is remembered for it. Only the
 * rules, PlaybackViewModel applies them
 */

import android.content.Context
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AudioChangeSubtitles
import com.github.damontecres.wholphin.services.LastSubtitle
import com.github.damontecres.wholphin.services.SubtitlesShown
import com.github.damontecres.wholphin.services.TrackIdentity
import com.github.damontecres.wholphin.services.isForcedOrSigns
import com.github.damontecres.wholphin.util.languageName
import com.github.damontecres.wholphin.util.sameLanguage
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType

private fun List<MediaStream>.of(
    language: String,
    forced: Boolean,
) = filter { isForcedOrSigns(it) == forced && it.language.sameLanguage(language) }
    // The first of the file among equals
    .minWithOrNull(
        compareBy<MediaStream> { !it.language.equals(language, ignoreCase = true) }
            .thenBy { !forced && it.isHearingImpaired }
            .thenBy { !it.isDefault },
    )

private fun TrackIdentity.fullIn(subtitles: List<MediaStream>) = findIn(subtitles)?.takeUnless { isForcedOrSigns(it) }

/**
 * The full subtitles to turn on, null if nothing remembered gives any. After a change of the audio by
 * hand they are those of the setting about it, unless some were chosen with that language since
 *
 * @param audio the language being heard
 * @param preferred the subtitle language of the profile
 */
fun fullSubtitlesToTurnOn(
    last: LastSubtitle?,
    mode: AudioChangeSubtitles,
    audio: String?,
    preferred: String?,
    subtitles: List<MediaStream>,
): MediaStream? {
    val lastFull = last?.track?.fullIn(subtitles)
    if (mode == AudioChangeSubtitles.UNCHANGED || audio == null || last?.changedAudio?.sameLanguage(audio) != true) {
        return lastFull
    }
    last.byAudio.entries
        .firstOrNull { it.key.sameLanguage(audio) }
        ?.value
        ?.fullIn(subtitles)
        ?.let { return it }
    val language = if (mode == AudioChangeSubtitles.FOLLOW_AUDIO) audio else preferred
    return language?.let { subtitles.of(it, forced = false) ?: subtitles.of(it, forced = true) } ?: lastFull
}

/** Whether the subtitles of number [index] are full ones, which the icon of "Subtitles" says */
fun isFullSubtitle(
    streams: List<MediaStream>?,
    index: Int?,
): Boolean =
    streams
        ?.firstOrNull { it.type == MediaStreamType.SUBTITLE && it.index == index }
        ?.let { !isForcedOrSigns(it) } == true

/** [full] are the full ones in use, with [audio] being heard */
fun LastSubtitle.withFull(
    full: MediaStream,
    audio: String?,
    subtitles: List<MediaStream>,
): LastSubtitle {
    val identity = TrackIdentity.of(full, subtitles)
    return copy(
        track = identity,
        byAudio = if (audio == null) byAudio else byAudio.filterKeys { !it.sameLanguage(audio) } + (audio to identity),
    )
}

/** "Subtitles: English", "Subtitles: forced" or "Subtitles: off" */
fun subtitlesMessage(
    context: Context,
    shown: SubtitlesShown,
    language: String?,
): String =
    context.getString(
        R.string.personal_subtitles_now,
        when (shown) {
            SubtitlesShown.OFF -> {
                context.getString(R.string.personal_subtitles_off)
            }

            SubtitlesShown.FORCED -> {
                context.getString(R.string.personal_subtitles_forced)
            }

            SubtitlesShown.FULL -> {
                language
                    ?.takeIf { it.isNotBlank() && it != "und" }
                    ?.let { code -> languageName(code).replaceFirstChar { it.uppercase() } }
                    ?: context.getString(R.string.personal_subtitles_full)
            }
        },
    )
