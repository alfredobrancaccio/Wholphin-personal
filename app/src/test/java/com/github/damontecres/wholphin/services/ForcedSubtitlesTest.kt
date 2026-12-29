package com.github.damontecres.wholphin.services

import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.data.SeriesTrackChoiceDao
import com.github.damontecres.wholphin.data.model.JellyfinUserPreferences
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.SubtitlePlaybackMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class ForcedSubtitlesTest {
    private fun track(
        title: String? = null,
        file: String? = null,
        marked: Boolean = false,
        type: MediaStreamType = MediaStreamType.SUBTITLE,
    ) = mockk<MediaStream> {
        every { this@mockk.title } returns title
        every { displayTitle } returns null
        every { path } returns file
        every { isExternal } returns (file != null)
        every { isForced } returns marked
        every { this@mockk.type } returns type
    }

    private fun check(
        forced: Boolean,
        titles: List<String>,
    ) = titles.forEach { assertEquals(it, forced, track(it).isForcedSubtitle) }

    @Test
    fun whatTheTitleSays() =
        check(
            true,
            listOf(
                "Forced",
                "ITA FORCED",
                "Italiano [Forzati]",
                "forzato",
                "English (Foreign Parts)",
                "foreign_parts",
                "Signs",
                "Signs & Songs",
                "Cartelli",
                "Français forcés",
                "Forzados",
                "Forçado",
                "Erzwungen",
                "中文强制",
                "SDH forced",
            ),
        )

    @Test
    fun fullOnesAndFalseAlarms() =
        check(
            false,
            listOf(
                "Italiano",
                "English SDH",
                "CC",
                "Non udenti",
                "English for the hearing impaired",
                "Full",
                "Full Signs",
                "Complete (signs included)",
                "Dialogue",
                "Completi",
                "Integrali",
                "Unforced",
                "Non forced",
                "Non-Forced",
                "Non forzati",
                "Songs",
                "Reinforced",
                "Designs",
                "Forceful",
                "For",
                "FRC",
                "Enforced narrative",
            ),
        )

    @Test
    fun theMarkOfTheFileAlwaysWins() {
        assertEquals(true, track("Full", marked = true).isForcedSubtitle)
        assertEquals(false, track("Signs", type = MediaStreamType.AUDIO).isForcedSubtitle)
    }

    @Test
    fun theNameOfAnExternalFile() {
        fun named(name: String) = track(file = "/media/films/$name").isForcedSubtitle
        assertEquals(true, named("Movie (2002).it.forced.srt"))
        assertEquals(true, named("Movie.forced.it.srt"))
        assertEquals(true, named("Movie (2002).Signs & Songs.en.srt"))
        assertEquals(true, named("Movie.en-forced.srt"))
        assertEquals(false, named("Signs (2002).en.srt"))
        assertEquals(false, named("Signs.srt"))
        assertEquals(false, named("Star.Wars.The.Force.Awakens.en.srt"))
        assertEquals(false, named("Movie.full.en.srt"))
        assertEquals(false, named("Movie.non forced.en.srt"))
    }

    private fun chosen(
        mode: SubtitlePlaybackMode,
        language: String,
        audio: String,
        vararg streams: MediaStream,
    ) = StreamChoiceService(
        mockServerRepo(language, mode, language),
        mockk<SeriesTrackChoiceDao>(),
        SavedTracks(ApplicationProvider.getApplicationContext()),
        mockk(relaxed = true),
    ).chooseSubtitleStream(
        audio,
        streams.toList(),
        null,
        emptyList(),
        UserPreferences(AppPreferences.getDefaultInstance(), JellyfinUserPreferences()),
    ).stream
        ?.index

    @Test
    fun everyModeFindsTheForcedOnesByTheirTitle() {
        listOf(
            Triple("ita", "Italiano", "Italiano [Forzati]"),
            Triple("eng", "English", "English (Signs & Songs)"),
        ).forEach { (language, plain, marked) ->
            // The forced ones first, so that their place is not what chooses the full ones
            val tracks = arrayOf(subtitle(1, language, title = marked), subtitle(2, language, title = plain))
            val other = if (language == "ita") "eng" else "ita"
            assertEquals(2, chosen(SubtitlePlaybackMode.ALWAYS, language, other, *tracks))
            assertEquals(1, chosen(SubtitlePlaybackMode.ONLY_FORCED, language, other, *tracks))
            assertEquals(1, chosen(SubtitlePlaybackMode.DEFAULT, language, other, *tracks))
            assertEquals(2, chosen(SubtitlePlaybackMode.SMART, language, other, *tracks))
            assertEquals(1, chosen(SubtitlePlaybackMode.SMART, language, language, *tracks))
            assertNull(chosen(SubtitlePlaybackMode.NONE, language, other, *tracks))
        }
    }

    @Test
    fun aFalseAlarmIsNotChosenAsForced() {
        listOf("ita" to "Non forzati", "eng" to "Full (signs included)", "eng" to "Reinforced SDH").forEach { (language, title) ->
            assertNull(title, chosen(SubtitlePlaybackMode.ONLY_FORCED, language, language, subtitle(1, language, title = title)))
        }
    }
}
