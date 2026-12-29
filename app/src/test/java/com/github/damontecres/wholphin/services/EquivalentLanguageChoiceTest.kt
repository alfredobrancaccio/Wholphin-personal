package com.github.damontecres.wholphin.services

import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.data.SeriesTrackChoiceDao
import com.github.damontecres.wholphin.data.model.ActivationFlag
import com.github.damontecres.wholphin.data.model.ItemPlayback
import com.github.damontecres.wholphin.data.model.JellyfinUserPreferences
import com.github.damontecres.wholphin.data.model.SeriesTrackChoice
import com.github.damontecres.wholphin.data.model.SeriesTrackChoiceType
import com.github.damontecres.wholphin.data.model.TrackChoiceParentType
import com.github.damontecres.wholphin.data.model.TrackIndex
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import io.mockk.mockk
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.SubtitlePlaybackMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** `it`, `ita` & `it-IT` are one language, but a track with the very same code always comes first */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class EquivalentLanguageChoiceTest {
    private val saved = SavedTracks(ApplicationProvider.getApplicationContext())
    private val prefs = UserPreferences(AppPreferences.getDefaultInstance(), JellyfinUserPreferences())

    private fun service(
        language: String?,
        mode: SubtitlePlaybackMode = SubtitlePlaybackMode.DEFAULT,
        audio: String? = language,
    ) = StreamChoiceService(mockServerRepo(audio, mode, language), mockk<SeriesTrackChoiceDao>(), saved, mockk(relaxed = true))

    private fun choice(
        audio: Int = TrackIndex.UNSPECIFIED,
        subtitle: Int = TrackIndex.UNSPECIFIED,
    ) = ItemPlayback(userId = 1, itemId = UUID(1, 1), sourceId = UUID(2, 2), audioIndex = audio, subtitleIndex = subtitle)

    private fun series(
        language: String?,
        type: SeriesTrackChoiceType = SeriesTrackChoiceType.AUDIO,
        parent: TrackChoiceParentType = TrackChoiceParentType.SERIES,
        activation: ActivationFlag = ActivationFlag.ACTIVATED,
    ) = SeriesTrackChoice(
        userId = 1,
        parentId = UUID(3, 3),
        parentType = parent,
        type = type,
        language = language,
        activation = activation,
    )

    private fun audioFor(
        preferred: String?,
        vararg streams: MediaStream,
        choice: ItemPlayback? = null,
        series: List<SeriesTrackChoice> = emptyList(),
    ) = service(preferred).chooseAudioStream(streams.toList(), choice, series, prefs)

    private fun subtitleFor(
        mode: SubtitlePlaybackMode,
        preferred: String?,
        vararg streams: MediaStream,
        audio: String? = "eng",
        choice: ItemPlayback? = null,
        series: List<SeriesTrackChoice> = emptyList(),
        preferredAudio: String? = preferred,
    ) = service(preferred, mode, preferredAudio)
        .chooseSubtitleStream(audio, streams.toList(), choice, series, prefs)
        .stream
        ?.index

    @Test
    fun `The preferred audio, the same code first`() {
        assertEquals(1, audioFor("it", audio(0, "eng", default = true), audio(1, "ita")).stream?.index)
        val brazil = audio(1, "pt-BR")
        val portugal = audio(2, "pt-PT", default = true)
        assertEquals(1, audioFor("pt-BR", brazil, portugal).stream?.index)
        assertEquals(1, audioFor("pt-BR", portugal, brazil).stream?.index)
        assertEquals(2, audioFor("por", portugal, brazil).stream?.index)
        // An unknown language is not any
        assertEquals(0, audioFor("it", audio(0, "eng", default = true), audio(1, "und"), audio(2, null)).stream?.index)
    }

    @Test
    fun `The choice of the season, then of the series, then the preferences`() {
        val streams = arrayOf(audio(0, "eng", default = true), audio(1, "it"), audio(2, "fra"))
        val season = series("ita", parent = TrackChoiceParentType.SEASON)
        val result = audioFor("eng", *streams, series = listOf(season, series("fra")))
        assertEquals(1, result.stream?.index)
        assertTrue(result.reason is StreamChoiceReason.Season)
        assertEquals(2, audioFor("eng", *streams, series = listOf(series("deu"), series("fre"))).stream?.index)
        // The same code wins over an equivalent one, even if it has everything else for it
        assertEquals(1, audioFor("eng", audio(0, "it", default = true), audio(1, "ita"), series = listOf(series("ita"))).stream?.index)
    }

    @Test
    fun `The subtitles of every mode`() {
        val full = subtitle(1, "ita")
        val forced = subtitle(2, "ita", forced = true)
        val english = subtitle(0, "eng", default = true)
        assertEquals(1, subtitleFor(SubtitlePlaybackMode.ALWAYS, "it", english, full, forced))
        assertEquals(2, subtitleFor(SubtitlePlaybackMode.ONLY_FORCED, "it", english, full, forced))
        assertEquals(2, subtitleFor(SubtitlePlaybackMode.DEFAULT, "it", english, full, forced))
        assertEquals(1, subtitleFor(SubtitlePlaybackMode.SMART, "it", english, full))
        assertNull(subtitleFor(SubtitlePlaybackMode.NONE, "it", english, full, forced))
        // Before one of an unknown language
        assertEquals(1, subtitleFor(SubtitlePlaybackMode.ALWAYS, "it", subtitle(0, "und"), full))
        for (mode in listOf(SubtitlePlaybackMode.ALWAYS, SubtitlePlaybackMode.SMART)) {
            assertEquals(1, subtitleFor(mode, "pt-BR", subtitle(0, "pt-PT"), subtitle(1, "pt-BR")))
            assertEquals(0, subtitleFor(mode, "pt-BR", subtitle(0, "pt-BR"), subtitle(1, "pt-PT")))
        }
    }

    @Test
    fun `Smart does not show the subtitles of the audio which is heard`() {
        val streams = arrayOf(subtitle(0, "ita"), subtitle(1, "ita", forced = true))
        assertEquals(1, subtitleFor(SubtitlePlaybackMode.SMART, "it", *streams, audio = "ita"))
        assertEquals(1, subtitleFor(SubtitlePlaybackMode.SMART, "it", *streams, audio = "ita", preferredAudio = null))
        // As before with an unknown audio
        assertEquals(0, subtitleFor(SubtitlePlaybackMode.SMART, "it", subtitle(0, "ita"), audio = null))
    }

    @Test
    fun `Only forced, of the preferred language, then of the audio`() {
        val only = choice(subtitle = TrackIndex.ONLY_FORCED)
        val english = subtitle(0, "en", forced = true)
        val italian = subtitle(1, "ita", forced = true)
        assertEquals(1, subtitleFor(SubtitlePlaybackMode.DEFAULT, "it", english, italian, choice = only))
        assertEquals(0, subtitleFor(SubtitlePlaybackMode.DEFAULT, "fra", english, italian, choice = only))
        val ofSeries = series(null, SeriesTrackChoiceType.SUBTITLE, activation = ActivationFlag.ONLY_FORCED)
        assertEquals(1, subtitleFor(SubtitlePlaybackMode.DEFAULT, "it", english, italian, series = listOf(ofSeries)))
    }

    @Test
    fun `The track chosen for the title is found with another code`() {
        val chosen = choice(audio = 1)
        val before = listOf(audio(0, "eng", default = true), audio(1, "ita"), audio(2, "ita", title = "Commentary"))
        saved.save(chosen, MediaStreamType.AUDIO, 1, before)
        val after = arrayOf(audio(0, "en", default = true), audio(1, "it", title = "Commentary"), audio(2, "it"))
        assertEquals(2, audioFor("eng", *after, choice = chosen).stream?.index)
        // The same one comes first, wherever an equivalent one is put
        val more = arrayOf(audio(0, "it"), audio(1, "it"), audio(2, "ita"))
        assertEquals(2, audioFor("eng", *more, choice = chosen).stream?.index)
    }

    @Test
    fun `The last subtitles are found with another code, the same one first`() {
        val before = listOf(subtitle(0, "eng"), subtitle(1, "ita"), subtitle(2, "ita", forced = true))
        saved.saveLastSubtitle(1, UUID(4, 4), LastSubtitle(track = TrackIdentity.of(before[1], before)))
        val last = saved.lastSubtitle(1, UUID(4, 4))!!.track!!
        assertEquals(1, last.findIn(before)?.index)
        assertEquals(3, last.findIn(listOf(subtitle(0, "it"), subtitle(1, "it"), subtitle(3, "ita")))?.index)
        assertEquals(1, last.findIn(listOf(subtitle(0, "it", forced = true), subtitle(1, "it", title = "Italiano")))?.index)
        assertNull(last.findIn(listOf(subtitle(0, "eng"), subtitle(1, "und"), subtitle(2, null))))
        // What is saved stays as it was
        assertEquals("ita", saved.lastSubtitle(1, UUID(4, 4))?.track?.language)
    }
}
