package com.github.damontecres.wholphin.services

import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.data.SeriesTrackChoiceDao
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.ItemPlayback
import com.github.damontecres.wholphin.data.model.JellyfinUserPreferences
import com.github.damontecres.wholphin.data.model.SeriesTrackChoice
import com.github.damontecres.wholphin.data.model.SeriesTrackChoiceType
import com.github.damontecres.wholphin.data.model.TrackChoiceParentType
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** With "Audio in the original language" on */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class OriginalLanguageAudioTest {
    private val seriesId = UUID(5, 5)
    private val library = mockk<LibraryApi>()
    private val api = mockk<ApiClient>(relaxed = true) { every { libraryApi } returns library }
    private val repository: ServerRepository = mockServerRepo("ita", null, null).also { every { it.currentUser } returns null }
    private val original = OriginalLanguage(api, repository)
    private val service =
        StreamChoiceService(
            repository,
            mockk<SeriesTrackChoiceDao>(),
            SavedTracks(ApplicationProvider.getApplicationContext()),
            original,
        )

    private fun prefs(on: Boolean = true) =
        UserPreferences(
            AppPreferences.getDefaultInstance().updatePlaybackPreferences { originalLanguageAudio = on },
            JellyfinUserPreferences(),
        )

    private val italian = audio(0, "ita", default = true)
    private val japanese = audio(1, "jpn")

    private fun film(language: String?) = BaseItemDto(id = UUID(1, 1), type = BaseItemKind.MOVIE, originalLanguage = language)

    private val episode = BaseItemDto(id = UUID(2, 2), type = BaseItemKind.EPISODE, seriesId = seriesId)

    private fun seriesIs(language: String?) {
        val response =
            mockk<Response<BaseItemDto>> {
                every { content } returns
                    BaseItemDto(id = seriesId, type = BaseItemKind.SERIES, originalLanguage = language)
            }
        coEvery { library.getItem(seriesId) } returns response
    }

    private suspend fun chosen(
        item: BaseItemDto,
        vararg streams: MediaStream,
        on: Boolean = true,
        choice: ItemPlayback? = null,
        series: List<SeriesTrackChoice> = emptyList(),
    ) = service
        .chooseAudioStream(
            MediaSourceInfo(
                protocol = org.jellyfin.sdk.model.api.MediaProtocol.FILE,
                type = org.jellyfin.sdk.model.api.MediaSourceType.DEFAULT,
                mediaStreams = streams.toList(),
                isRemote = false,
                readAtNativeFramerate = false,
                ignoreDts = false,
                ignoreIndex = false,
                genPtsInput = false,
                supportsTranscoding = true,
                supportsDirectStream = true,
                supportsDirectPlay = true,
                isInfiniteStream = false,
                requiresOpening = false,
                requiresClosing = false,
                requiresLooping = false,
                supportsProbing = true,
                transcodingSubProtocol = org.jellyfin.sdk.model.api.MediaStreamProtocol.HTTP,
                hasSegments = false,
                useMostCompatibleTranscodingProfile = false,
            ),
            item,
            choice,
            series,
            prefs(on),
        )?.stream
        ?.index

    @Test
    fun `Off, as before and nothing read`() =
        runTest {
            assertEquals(0, chosen(film("ja"), italian, japanese, on = false))
            assertEquals(0, chosen(episode, italian, japanese, on = false))
            coVerify(exactly = 0) { library.getItem(any()) }
        }

    @Test
    fun `A film, also with another form of the code`() =
        runTest {
            assertEquals(1, chosen(film("ja"), italian, japanese))
        }

    @Test
    fun `An episode takes the language of its series, read once`() =
        runTest {
            seriesIs("ja")
            assertEquals(1, chosen(episode, italian, japanese))
            assertEquals(1, chosen(episode, italian, japanese))
            coVerify(exactly = 1) { library.getItem(seriesId) }
        }

    @Test
    fun `A choice made by hand for the series wins`() =
        runTest {
            val italianForSeries =
                SeriesTrackChoice(
                    userId = 1,
                    parentId = seriesId,
                    parentType = TrackChoiceParentType.SERIES,
                    type = SeriesTrackChoiceType.AUDIO,
                    language = "ita",
                )
            assertEquals(0, chosen(film("ja"), italian, japanese, series = listOf(italianForSeries)))
        }

    @Test
    fun `A name, no track or nothing known leaves the usual choice`() =
        runTest {
            assertEquals(0, chosen(film("English"), italian, audio(1, "eng")))
            assertEquals(0, chosen(film("fr"), italian, japanese))
            assertEquals(0, chosen(film(null), italian, japanese))
            assertEquals(0, chosen(film("und"), italian, japanese))
        }

    @Test
    fun `A commentary is never the one, the original and the default come first`() =
        runTest {
            assertEquals(0, chosen(film("ja"), italian, audio(1, "jpn", title = "Director's commentary")))
            // The helper marks every track as the original one
            val plain = audio(1, "jpn").copy(isOriginal = false)
            val byDefault = audio(2, "jpn", default = true).copy(isOriginal = false)
            val commentary = audio(3, "jpn", default = true, title = "Commento del regista")
            assertEquals(1, chosen(film("ja"), italian, plain, commentary))
            assertEquals(2, chosen(film("ja"), italian, plain, byDefault))
            assertEquals(4, chosen(film("ja"), italian, byDefault, audio(4, "jpn")))
        }

    @Test
    fun `A failed read is asked for again`() =
        runTest {
            coEvery { library.getItem(seriesId) } throws IllegalStateException("offline")
            assertEquals(0, chosen(episode, italian, japanese))
            coEvery { library.getItem(seriesId) } coAnswers { awaitCancellation() }
            assertEquals(0, chosen(episode, italian, japanese))
            seriesIs("ja")
            assertEquals(1, chosen(episode, italian, japanese))
        }

    @Test
    fun `A preference saved without it is off`() {
        assertFalse(AppPreferences.getDefaultInstance().playbackPreferences.originalLanguageAudio)
    }
}
