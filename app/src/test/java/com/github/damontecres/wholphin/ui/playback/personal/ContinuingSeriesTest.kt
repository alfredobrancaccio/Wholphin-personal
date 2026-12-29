package com.github.damontecres.wholphin.ui.playback.personal

import org.jellyfin.sdk.model.UUID
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.Assert
import org.junit.Test

class ContinuingSeriesTest {
    private val series = UUID.randomUUID()

    private fun episode(
        season: Int?,
        number: Int?,
        end: Int? = null,
        seriesId: UUID = series,
    ) = BaseItemDto(
        id = UUID.randomUUID(),
        type = BaseItemKind.EPISODE,
        seriesId = seriesId,
        parentIndexNumber = season,
        indexNumber = number,
        indexNumberEnd = end,
    )

    @Test
    fun `The episode right after, double ones and the next season`() {
        Assert.assertTrue(followsEpisode(episode(1, 2), episode(1, 3)))
        Assert.assertTrue(followsEpisode(episode(1, 2, end = 3), episode(1, 4)))
        Assert.assertTrue(followsEpisode(episode(1, 10), episode(2, 1)))
        Assert.assertFalse(followsEpisode(episode(1, 2, end = 3), episode(1, 3)))
    }

    @Test
    fun `Anything else does not follow`() {
        Assert.assertFalse(followsEpisode(null, episode(1, 1)))
        Assert.assertFalse(followsEpisode(episode(1, 2), episode(1, 4)))
        Assert.assertFalse(followsEpisode(episode(1, 2), episode(1, 1)))
        Assert.assertFalse(followsEpisode(episode(1, 2), episode(1, 2)))
        Assert.assertFalse(followsEpisode(episode(1, 10), episode(2, 2)))
        Assert.assertFalse(followsEpisode(episode(1, 10), episode(3, 1)))
        Assert.assertFalse(followsEpisode(episode(1, 2), episode(1, 3, seriesId = UUID.randomUUID())))
        // Specials
        Assert.assertFalse(followsEpisode(episode(0, 1), episode(0, 2)))
        Assert.assertFalse(followsEpisode(episode(0, 3), episode(1, 1)))
        // Missing numbers
        Assert.assertFalse(followsEpisode(episode(null, 1), episode(null, 2)))
        Assert.assertFalse(followsEpisode(episode(1, null), episode(1, 2)))
        Assert.assertFalse(followsEpisode(episode(1, 1), episode(1, null)))
    }
}
