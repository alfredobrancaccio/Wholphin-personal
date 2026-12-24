package com.github.damontecres.wholphin.ui.redesign.search

import com.github.damontecres.wholphin.ui.nav.Destination
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EpisodeGroupingTest {
    private fun List<Grouped>.names() = map { it.item.name }

    @Test
    fun `an episode found is shown as its series, which opens on it`() {
        val found = episode("Ozymandias", "Breaking Bad", season = 5, number = 14)
        val result = groupSeries(emptyList(), listOf(found), mapOf(idOf("Breaking Bad") to series("Breaking Bad")))

        assertEquals(listOf("Breaking Bad"), result.names())
        assertEquals("S5 E14 · Ozymandias", episodeLine(result[0].episode!!))
        val destination = result[0].destination() as Destination.SeriesOverview
        assertEquals(idOf("Breaking Bad"), destination.itemId)
        assertEquals(found.id, destination.seasonEpisode?.episodeId)
        assertEquals(found, result[0].playTarget)
    }

    @Test
    fun `series found by name come first and behave as usual, each series once`() {
        val named = listOf(series("Alfa"))
        val episodes =
            listOf(
                episode("a1", "Alfa"),
                episode("b1", "Beta", number = 1),
                episode("b2", "Beta", number = 2),
                episode("b3", "Beta", number = 3),
            )
        val result = groupSeries(named, episodes, mapOf(idOf("Beta") to series("Beta")))

        assertEquals(listOf("Alfa", "Beta"), result.names())
        assertNull(result[0].episode)
        assertTrue(result[0].destination() is Destination.MediaItem)
        assertEquals(3, result[1].episodes.size)
        // The most relevant one, the first of the list
        assertEquals("b1", result[1].episode?.name)
        assertEquals(listOf(idOf("Beta")), missingSeries(named, episodes))
    }

    @Test
    fun `an episode without a series stays as it is`() {
        val result = groupSeries(emptyList(), listOf(episode("Alone", null)), emptyMap())

        assertEquals(listOf("Alone"), result.names())
        assertTrue(result[0].episodes.isEmpty())
    }

    @Test
    fun `a series the server does not give back is made from its episode`() {
        val result = groupSeries(emptyList(), listOf(episode("x", "Gamma")), emptyMap())

        assertEquals(listOf("Gamma"), result.names())
        assertEquals(idOf("Gamma"), result[0].item.id)
    }

    @Test
    fun `combined results, the series takes the place of its first episode`() {
        val items =
            listOf(
                movie("Film"),
                episode("b1", "Beta"),
                series("Alfa"),
                episode("a1", "Alfa"),
                episode("b2", "Beta"),
            )
        val result = groupMixed(items, mapOf(idOf("Beta") to series("Beta")))

        assertEquals(listOf("Film", "Beta", "Alfa"), result.names())
        assertEquals("b1", result[1].episode?.name)
        assertNull(result[2].episode)
    }

    @Test
    fun `the series are asked all together, a failure leaves them out`() =
        runTest {
            val requests = mutableListOf<Int>()
            val fetcher =
                ItemFetcher { request ->
                    requests += request.ids!!.size
                    listOf(series("Alfa"), series("Beta"))
                }
            val found = fetcher.series(listOf(idOf("Alfa"), idOf("Beta"), idOf("Gamma")))

            assertEquals(listOf(3), requests)
            assertEquals("Beta", found[idOf("Beta")]?.name)
            assertNull(found[idOf("Gamma")])

            val broken = ItemFetcher { error("offline") }
            assertNull(broken.series(listOf(idOf("Alfa")))[idOf("Alfa")])
        }
}
