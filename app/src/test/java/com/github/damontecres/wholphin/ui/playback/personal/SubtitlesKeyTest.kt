package com.github.damontecres.wholphin.ui.playback.personal

import com.github.damontecres.wholphin.preferences.AudioChangeSubtitles
import com.github.damontecres.wholphin.services.LastSubtitle
import com.github.damontecres.wholphin.services.TrackIdentity
import com.github.damontecres.wholphin.services.subtitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What holding OK on "Subtitles" turns on */
class SubtitlesKeyTest {
    private val english = subtitle(1, "eng")
    private val italian = subtitle(2, "ita")
    private val italianForced = subtitle(3, "ita", forced = true)
    private val french = subtitle(4, "fre")
    private val all = listOf(english, italian, italianForced, french)

    private fun identity(index: Int) = TrackIdentity.of(all.first { it.index == index }, all)

    private fun turnOn(
        last: LastSubtitle?,
        mode: AudioChangeSubtitles,
        audio: String?,
        preferred: String? = "fre",
        tracks: List<org.jellyfin.sdk.model.api.MediaStream> = all,
    ) = fullSubtitlesToTurnOn(last, mode, audio, preferred, tracks)?.index

    /** English subtitles with Italian audio, then the audio changed to English */
    private val changed = LastSubtitle(track = identity(1), changedAudio = "eng", byAudio = mapOf("ita" to identity(1)))

    @Test
    fun withoutAChangeOfAudioTheLastOnes() {
        for (mode in AudioChangeSubtitles.entries) {
            assertEquals(1, turnOn(LastSubtitle(track = identity(1)), mode, "ita"))
            assertNull(turnOn(null, mode, "ita"))
        }
    }

    @Test
    fun afterAChangeOfAudioAsTheSettingSays() {
        val last = changed.copy(changedAudio = "ita", byAudio = emptyMap())
        assertEquals(2, turnOn(last, AudioChangeSubtitles.FOLLOW_AUDIO, "ita"))
        assertEquals(4, turnOn(last, AudioChangeSubtitles.PREFERRED_LANGUAGE, "ita"))
        assertEquals(1, turnOn(last, AudioChangeSubtitles.UNCHANGED, "ita"))
    }

    @Test
    fun chosenByHandWithThatLanguageComesFirst() {
        val byHand = changed.withFull(french, "eng", all)
        assertEquals(4, turnOn(byHand, AudioChangeSubtitles.FOLLOW_AUDIO, "eng"))
        // Back to the language of the start, what there was with it
        assertEquals(1, turnOn(byHand.copy(changedAudio = "ita"), AudioChangeSubtitles.FOLLOW_AUDIO, "ita"))
    }

    @Test
    fun withoutFullOnesTheForcedThenTheLast() {
        val last = changed.copy(changedAudio = "ita", byAudio = emptyMap())
        assertEquals(3, turnOn(last, AudioChangeSubtitles.FOLLOW_AUDIO, "ita", tracks = listOf(english, italianForced)))
        assertEquals(1, turnOn(last, AudioChangeSubtitles.FOLLOW_AUDIO, "ita", tracks = listOf(english)))
        assertNull(turnOn(last, AudioChangeSubtitles.FOLLOW_AUDIO, "ita", tracks = listOf(french)))
    }

    @Test
    fun theIconIsFilledOnlyWithFullOnes() {
        assertEquals(true, isFullSubtitle(all, 2))
        assertEquals(false, isFullSubtitle(all, 3))
        // Off, "Only forced" & no video yet
        assertEquals(false, isFullSubtitle(all, -1))
        assertEquals(false, isFullSubtitle(all, -2))
        assertEquals(false, isFullSubtitle(null, null))
    }
}
