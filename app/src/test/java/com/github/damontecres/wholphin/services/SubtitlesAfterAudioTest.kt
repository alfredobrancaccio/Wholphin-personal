package com.github.damontecres.wholphin.services

import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AudioChangeSubtitles
import org.jellyfin.sdk.model.api.MediaStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SubtitlesAfterAudioTest {
    private fun full(
        index: Int,
        language: String?,
        default: Boolean = false,
        hearingImpaired: Boolean = false,
    ) = subtitle(index, language, default).copy(isHearingImpaired = hearingImpaired)

    private fun forced(
        index: Int,
        language: String?,
    ) = subtitle(index, language, forced = true)

    private fun after(
        vararg tracks: MediaStream,
        mode: AudioChangeSubtitles = AudioChangeSubtitles.FOLLOW_AUDIO,
        fullWhenOff: Boolean = false,
        before: SubtitlesShown = SubtitlesShown.FULL,
        oldAudio: String? = "ita",
        newAudio: String? = "eng",
        preferred: String? = "ita",
    ) = subtitlesAfterAudio(mode, fullWhenOff, before, oldAudio, newAudio, preferred, tracks.toList())

    /**
     * Before, the switch, what the language has: both, only full, only forced, none. Written by hand
     */
    private val table =
        """
        FULL   off  FULL FULL FORCED OFF
        FULL   on   FULL FULL FORCED OFF
        FORCED off  FORCED OFF FORCED OFF
        FORCED on   FULL FULL FORCED OFF
        OFF    off  FORCED OFF FORCED OFF
        OFF    on   FULL FULL FORCED OFF
        """

    @Test
    fun `Every state, switch and content, in both modes`() {
        val rows = table.trim().lines().map { it.trim().split(Regex(" +")) }
        var cases = 0
        listOf(
            AudioChangeSubtitles.FOLLOW_AUDIO to "eng",
            AudioChangeSubtitles.PREFERRED_LANGUAGE to "fre",
        ).forEach { (mode, language) ->
            val contents =
                listOf(
                    listOf(full(0, language), forced(1, language)),
                    listOf(full(0, language)),
                    listOf(forced(1, language)),
                    emptyList(),
                )
            rows.forEach { row ->
                contents.forEachIndexed { i, content ->
                    val expected = SubtitlesShown.valueOf(row[2 + i])
                    // Tracks of the other languages never count
                    val others = listOf(full(7, "ger"), forced(8, "ger"), full(9, null))
                    val result =
                        after(
                            *(others + content).toTypedArray(),
                            mode = mode,
                            fullWhenOff = row[1] == "on",
                            before = SubtitlesShown.valueOf(row[0]),
                            preferred = "fre",
                        )!!
                    val name = "$mode ${row[0]} ${row[1]} $i"
                    assertEquals(name, expected, result.shown)
                    val index =
                        when (expected) {
                            SubtitlesShown.FULL -> 0
                            SubtitlesShown.FORCED -> 1
                            SubtitlesShown.OFF -> null
                        }
                    assertEquals(name, index, result.track?.index)
                    assertEquals(name, language, result.language)
                    cases++
                }
            }
        }
        assertEquals(48, cases)
    }

    @Test
    fun `Unchanged, the subtitles stay in the three states`() {
        SubtitlesShown.entries.forEach {
            assertNull(after(full(0, "eng"), mode = AudioChangeSubtitles.UNCHANGED, before = it))
        }
    }

    @Test
    fun `Without the languages nothing applies`() {
        assertNull(after(full(0, "ita"), mode = AudioChangeSubtitles.PREFERRED_LANGUAGE, preferred = null))
        assertNull(after(full(0, "ita"), mode = AudioChangeSubtitles.PREFERRED_LANGUAGE, preferred = ""))
        listOf(null, "", "und").forEach {
            assertNull(after(full(0, "eng"), oldAudio = it))
            assertNull(after(full(0, "eng"), newAudio = it))
        }
        // The same language, written in two ways
        assertNull(after(full(0, "ita"), oldAudio = "it", newAudio = "ita"))
    }

    @Test
    fun `A track of signs without the forced flag is forced`() {
        val signs = subtitle(2, "eng", title = "Signs & Songs")
        assertEquals(SubtitlesShown.FORCED, after(signs, before = SubtitlesShown.OFF)?.shown)
        assertEquals(2, after(signs, full(3, "eng"), before = SubtitlesShown.OFF)?.track?.index)
        assertEquals(3, after(signs, full(3, "eng"))?.track?.index)
    }

    @Test
    fun `Among more tracks`() {
        // The same code before an equivalent one, the only equivalent one counts
        assertEquals(1, after(full(0, "en", default = true), full(1, "eng"))?.track?.index)
        assertEquals(0, after(full(0, "en"))?.track?.index)
        // Not for the hard of hearing, then the default, then the order of the file
        assertEquals(1, after(full(0, "eng", default = true, hearingImpaired = true), full(1, "eng"))?.track?.index)
        assertEquals(2, after(full(1, "eng"), full(2, "eng", default = true))?.track?.index)
        assertEquals(1, after(full(1, "eng"), full(2, "eng"))?.track?.index)
    }

    @Test
    fun `What is shown now`() {
        assertEquals(SubtitlesShown.OFF, subtitlesShown(null, onlyForced = false))
        assertEquals(SubtitlesShown.FORCED, subtitlesShown(null, onlyForced = true))
        assertEquals(SubtitlesShown.FORCED, subtitlesShown(forced(0, "ita"), onlyForced = false))
        assertEquals(SubtitlesShown.FULL, subtitlesShown(full(0, "ita"), onlyForced = false))
    }

    @Test
    fun `Saved preferences without the fields follow the audio, the switch off`() {
        val playback = AppPreferences.getDefaultInstance().playbackPreferences
        assertEquals(AudioChangeSubtitles.FOLLOW_AUDIO, playback.subtitlesAfterAudioChange)
        assertFalse(playback.fullSubtitlesAfterAudioChange)
    }
}
