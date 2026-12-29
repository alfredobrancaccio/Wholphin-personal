package com.github.damontecres.wholphin.services

/*
 * Wholphin-Personal: what the subtitles become when the audio is changed to another language.
 * Only the rules: ui/playback/personal/SubtitlesOnAudioChange.kt applies them (card M of GUIDA_FUNZIONI.md)
 */

import com.github.damontecres.wholphin.preferences.AudioChangeSubtitles
import com.github.damontecres.wholphin.util.sameLanguage
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType

/** What is shown: the whole dialogue, only signs & forced lines, or nothing */
enum class SubtitlesShown {
    FULL,
    FORCED,
    OFF,
}

/** [onlyForced]: "Only forced" is the choice, whatever track it found, also none */
fun subtitlesShown(
    active: MediaStream?,
    onlyForced: Boolean,
): SubtitlesShown =
    when {
        onlyForced -> SubtitlesShown.FORCED
        active == null -> SubtitlesShown.OFF
        isForcedOrSigns(active) -> SubtitlesShown.FORCED
        else -> SubtitlesShown.FULL
    }

/** [track] is null only when [shown] is [SubtitlesShown.OFF] */
data class SubtitlesForAudio(
    val shown: SubtitlesShown,
    val track: MediaStream?,
    /** The language the subtitles were looked for in */
    val language: String,
)

/**
 * Null when the rule does not apply: the subtitles stay as the app already leaves them.
 *
 * @param preferredLanguage the subtitle language of the profile, see [getPreferredLanguage]
 */
fun subtitlesAfterAudio(
    mode: AudioChangeSubtitles,
    fullWhenOff: Boolean,
    before: SubtitlesShown,
    oldAudio: String?,
    newAudio: String?,
    preferredLanguage: String?,
    tracks: List<MediaStream>,
): SubtitlesForAudio? {
    // An unknown language is the same as no other, not even itself
    if (!oldAudio.isKnown() || !newAudio.isKnown() || oldAudio.sameLanguage(newAudio!!)) return null
    val language =
        when (mode) {
            AudioChangeSubtitles.FOLLOW_AUDIO -> newAudio
            AudioChangeSubtitles.PREFERRED_LANGUAGE -> preferredLanguage?.takeIf { it.isKnown() }
            else -> null
        } ?: return null
    val wanted =
        if (before == SubtitlesShown.FULL || fullWhenOff) {
            listOf(SubtitlesShown.FULL, SubtitlesShown.FORCED)
        } else {
            listOf(SubtitlesShown.FORCED)
        }
    val subtitles = tracks.filter { it.type == MediaStreamType.SUBTITLE && it.language.sameLanguage(language) }
    wanted.forEach { shown ->
        subtitles
            .filter { isForcedOrSigns(it) == (shown == SubtitlesShown.FORCED) }
            // The first of the file among equals
            .minWithOrNull(
                compareBy<MediaStream> { !it.language.equals(language, ignoreCase = true) }
                    .thenBy { shown == SubtitlesShown.FULL && it.isHearingImpaired }
                    .thenBy { !it.isDefault },
            )?.let { return SubtitlesForAudio(shown, it, language) }
    }
    return SubtitlesForAudio(SubtitlesShown.OFF, null, language)
}

private fun String?.isKnown() = this != null && sameLanguage(this)
