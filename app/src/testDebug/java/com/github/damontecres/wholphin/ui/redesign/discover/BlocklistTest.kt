package com.github.damontecres.wholphin.ui.redesign.discover

import android.content.Context
import com.github.damontecres.wholphin.api.seerr.BlocklistApi
import com.github.damontecres.wholphin.api.seerr.BlocklistApi.MediaTypeBlocklistTmdbIdDelete
import com.github.damontecres.wholphin.api.seerr.model.Blocklist
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.services.SeerrServerRepository
import com.github.damontecres.wholphin.services.SeerrService
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverViewModel
import com.github.damontecres.wholphin.ui.detail.discover.toggleBlocklist
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Movies & series share TMDB numbers: the blocklist must be told which of the two it gets */
class BlocklistTest {
    private val blocklist = mockk<BlocklistApi>(relaxed = true)

    private val model =
        object : DiscoverViewModel {
            override val seerrService = mockk<SeerrService> { every { api.blocklistApi } returns blocklist }
            override val seerrServerRepository = mockk<SeerrServerRepository> { every { currentUserId } returns flowOf(7) }
        }

    @Test
    fun addingSendsTheTypeOfTheTitle() =
        runTest {
            val sent = mutableListOf<Blocklist>()
            model.toggleBlocklist(mockk<Context>(), 1, SeerrAvailability.UNKNOWN, series = false)
            model.toggleBlocklist(mockk<Context>(), 2, SeerrAvailability.UNKNOWN, series = true)
            coVerify { blocklist.blocklistPost(capture(sent)) }
            assertEquals(
                listOf(1 to Blocklist.MediaType.MOVIE, 2 to Blocklist.MediaType.TV),
                sent.map { it.tmdbId to it.mediaType },
            )
        }

    @Test
    fun removingSendsTheTypeOfTheTitle() =
        runTest {
            model.toggleBlocklist(mockk<Context>(), 1, SeerrAvailability.BLOCKLISTED, series = false)
            coVerify { blocklist.blocklistTmdbIdDelete("1", MediaTypeBlocklistTmdbIdDelete.MOVIE) }
            model.toggleBlocklist(mockk<Context>(), 2, SeerrAvailability.BLOCKLISTED, series = true)
            coVerify { blocklist.blocklistTmdbIdDelete("2", MediaTypeBlocklistTmdbIdDelete.TV) }
        }
}
