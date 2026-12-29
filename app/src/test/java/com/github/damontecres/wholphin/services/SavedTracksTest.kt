package com.github.damontecres.wholphin.services

import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.data.SeriesTrackChoiceDao
import com.github.damontecres.wholphin.data.model.ItemPlayback
import com.github.damontecres.wholphin.data.model.SeriesTrackChoice
import com.github.damontecres.wholphin.data.model.SeriesTrackChoiceType
import com.github.damontecres.wholphin.data.model.TrackChoiceParentType
import com.github.damontecres.wholphin.data.model.TrackIndex
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import io.mockk.mockk
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** Upstream issue 2029: the external subtitles come first, so a new one moves the numbers of all the tracks */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class SavedTracksTest {
    private val saved = SavedTracks(ApplicationProvider.getApplicationContext())
    private val service =
        StreamChoiceService(
            mockServerRepo("eng", null, "eng"),
            mockk<SeriesTrackChoiceDao>(),
            saved,
            mockk(relaxed = true),
        )
    private val prefs = UserPreferences(AppPreferences.getDefaultInstance(), null)

    private val italian = "ita"
    private val before =
        listOf(
            audio(1, "eng", default = true),
            audio(2, italian),
            audio(3, italian, title = "Commentary"),
            subtitle(4, "eng"),
            subtitle(5, italian),
        )

    /** Two subtitles added by Bazarr */
    private val after =
        listOf(
            subtitle(0, italian, external = true).copy(path = "/media/film.it.srt"),
            subtitle(1, "fra", external = true).copy(path = "/media/film.fr.srt"),
        ) + before.map { it.copy(index = it.index + 2) }

    private fun choice(
        audio: Int = TrackIndex.UNSPECIFIED,
        subtitle: Int = TrackIndex.UNSPECIFIED,
    ) = ItemPlayback(userId = 1, itemId = UUID(1, 1), sourceId = UUID(2, 2), audioIndex = audio, subtitleIndex = subtitle)

    private fun audioOf(
        choice: ItemPlayback?,
        streams: List<MediaStream>,
        series: List<SeriesTrackChoice> = emptyList(),
    ) = service.chooseAudioStream(streams.filter { it.type == MediaStreamType.AUDIO }, choice, series, prefs)

    private fun subtitleOf(
        choice: ItemPlayback?,
        streams: List<MediaStream>,
    ) = service.chooseSubtitleStream("eng", streams.filter { it.type == MediaStreamType.SUBTITLE }, choice, emptyList(), prefs)

    @Test
    fun theLastSubtitlesDoNotChangeTheChoiceOfTheItem() {
        val chosen = choice(subtitle = 5)
        service.saveTrack(chosen, MediaStreamType.SUBTITLE, 5, before)
        val title = UUID(3, 3)
        assertNull(saved.lastSubtitle(1, title))
        saved.saveLastSubtitle(1, title, LastSubtitle(track = TrackIdentity.of(before[3], before)))
        assertEquals(5, subtitleOf(chosen, before).stream?.index)
        assertEquals("eng", saved.lastSubtitle(1, title)?.track?.language)
        assertNull(saved.lastSubtitle(2, title))
        // Forgetting what was chosen for the item keeps them
        saved.forget(chosen)
        assertEquals("eng", saved.lastSubtitle(1, title)?.track?.language)
        saved.saveLastSubtitle(1, title, LastSubtitle(onlyForced = true))
        assertEquals(LastSubtitle(onlyForced = true), saved.lastSubtitle(1, title))
    }

    @Test
    fun theChosenAudioIsTheSameTrack() {
        val chosen = choice(audio = 2)
        service.saveTrack(chosen, MediaStreamType.AUDIO, 2, before)
        assertEquals(2, audioOf(chosen, before).stream?.index)
        // By its number it would be nothing, or with one more subtitle the English one
        val result = audioOf(chosen, after)
        assertEquals(4, result.stream?.index)
        assertTrue(result.reason is StreamChoiceReason.Item)
        // & back, when they are removed
        assertEquals(2, audioOf(chosen, before).stream?.index)
    }

    @Test
    fun tracksOfTheSameLanguageAreToldApart() {
        val chosen = choice(audio = 3)
        service.saveTrack(chosen, MediaStreamType.AUDIO, 3, before)
        assertEquals("Commentary", audioOf(chosen, after).stream?.title)
    }

    @Test
    fun theChosenSubtitleIsTheSameTrack() {
        val embedded = choice(subtitle = 5)
        service.saveTrack(embedded, MediaStreamType.SUBTITLE, 5, before)
        assertEquals(7, subtitleOf(embedded, after).stream?.index)

        val external = choice(subtitle = 1)
        service.saveTrack(external, MediaStreamType.SUBTITLE, 1, after)
        val more =
            listOf(subtitle(0, "deu", external = true).copy(path = "/media/film.de.srt")) + after.map { it.copy(index = it.index + 1) }
        assertEquals("/media/film.fr.srt", subtitleOf(external, more).stream?.path)
    }

    @Test
    fun withoutTheTrackItIsAsIfNothingWasChosen() {
        val external = choice(subtitle = 1)
        service.saveTrack(external, MediaStreamType.SUBTITLE, 1, after)
        assertEquals(subtitleOf(null, before).stream, subtitleOf(external, before).stream)
        // Disabled is not a track
        assertNull(subtitleOf(choice(subtitle = TrackIndex.DISABLED), after).stream)
    }

    @Test
    fun aNumberSavedBeforeIsKeptAndThenFollowsItsTrack() {
        val chosen = choice(audio = 2)
        assertEquals(2, audioOf(chosen, before).stream?.index)
        assertEquals(4, audioOf(chosen, after).stream?.index)
    }

    @Test
    fun theChoiceOfTheSeriesAndTheAutomaticOneDoNotDependOnTheNumbers() {
        val series =
            listOf(
                SeriesTrackChoice(
                    userId = 1,
                    parentId = UUID(3, 3),
                    parentType = TrackChoiceParentType.SERIES,
                    type = SeriesTrackChoiceType.AUDIO,
                    language = italian,
                ),
            )
        assertEquals(2, audioOf(null, before, series).stream?.index)
        assertEquals(4, audioOf(null, after, series).stream?.index)
        assertEquals(1, audioOf(null, before).stream?.index)
        assertEquals(3, audioOf(null, after).stream?.index)
    }

    @Test
    fun whatToGoBackToDoesNotChangeTheOtherKeys() {
        val chosen = choice(audio = 2, subtitle = 5)
        saved.save(chosen, MediaStreamType.SUBTITLE, 5, before)
        val last = LastSubtitle(onlyForced = true)
        saved.saveLastSubtitle(1, UUID(1, 1), last)
        val way = SubtitlesBefore("eng", SubtitlesShown.FULL, track = TrackIdentity.of(before[3], before))
        saved.saveSubtitlesBefore(1, UUID(1, 1), way)

        assertEquals(way, saved.subtitlesBefore(1, UUID(1, 1)))
        assertNull(saved.subtitlesBefore(2, UUID(1, 1)))
        saved.forgetSubtitlesBefore(1, UUID(1, 1))
        assertNull(saved.subtitlesBefore(1, UUID(1, 1)))
        assertEquals(last, saved.lastSubtitle(1, UUID(1, 1)))
        assertEquals(7, saved.find(chosen, MediaStreamType.SUBTITLE, after.filter { it.type == MediaStreamType.SUBTITLE })?.index)
    }
}
