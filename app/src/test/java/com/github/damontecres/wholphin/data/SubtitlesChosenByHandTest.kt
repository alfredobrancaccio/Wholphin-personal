package com.github.damontecres.wholphin.data

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.ItemPlayback
import com.github.damontecres.wholphin.data.model.TrackIndex
import com.github.damontecres.wholphin.services.SavedTracks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaStreamType
import org.junit.Test
import java.util.UUID

/** Wholphin-Personal: subtitles chosen by hand, anywhere, leave nothing to go back to */
class SubtitlesChosenByHandTest {
    private val savedTracks = mockk<SavedTracks>(relaxed = true)
    private val dao = mockk<ItemPlaybackDao>(relaxed = true) { coEvery { saveItem(any<ItemPlayback>()) } returns 1L }
    private val serverRepository =
        mockk<ServerRepository>(relaxed = true) {
            every { current.value } returns mockk(relaxed = true)
        }
    private val repository =
        ItemPlaybackRepository(serverRepository, dao, mockk(relaxed = true), mockk(relaxed = true), savedTracks)
    private val seriesId = UUID(5, 5)
    private val sourceId = UUID(2, 2)
    private val item =
        BaseItem(
            BaseItemDto(
                id = UUID(1, 1),
                type = BaseItemKind.EPISODE,
                seriesId = seriesId,
                mediaSources = listOf(mockk(relaxed = true) { every { id } returns sourceId.toString() }),
            ),
        )
    private val choice = ItemPlayback(userId = 1, itemId = UUID(1, 1), sourceId = sourceId)

    @Test
    fun `Only a choice of subtitles forgets the way back`() =
        runTest {
            repository.saveTrackSelection(item, choice, 1, MediaStreamType.AUDIO)
            verify(exactly = 0) { savedTracks.forgetSubtitlesBefore(any(), any()) }
            repository.saveTrackSelection(item, choice, TrackIndex.DISABLED, MediaStreamType.SUBTITLE)
            verify(exactly = 1) { savedTracks.forgetSubtitlesBefore(1, seriesId) }
        }
}
