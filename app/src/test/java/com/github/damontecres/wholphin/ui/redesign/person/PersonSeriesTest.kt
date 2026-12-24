package com.github.damontecres.wholphin.ui.redesign.person

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.redesign.search.Grouped
import com.github.damontecres.wholphin.ui.redesign.search.ItemFetcher
import com.github.damontecres.wholphin.ui.redesign.search.episode
import com.github.damontecres.wholphin.ui.redesign.search.series
import com.github.damontecres.wholphin.util.DataLoadingState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonSeriesTest {
    private val known = listOf("Alfa", "Beta", "Gamma").map(::series)
    private var requests = 0
    private val person =
        PersonSeries(
            ItemFetcher { request ->
                requests++
                known.filter { it.id in request.ids.orEmpty() }
            },
        )

    private fun success(vararg items: BaseItem) = DataLoadingState.Success(items.toList<BaseItem?>())

    private fun entries(): List<Grouped> = (person.state as DataLoadingState.Success).data

    private fun names() = entries().map { it.item.name }

    @Test
    fun `only series, none found through episodes`() =
        runTest {
            person.load(success(series("Alfa")), success())

            assertEquals(listOf("Alfa"), names())
            assertEquals(0, requests)
        }

    @Test
    fun `only episodes`() =
        runTest {
            person.load(success(), success(episode("b2", "Beta", number = 2), episode("b1", "Beta"), episode("c1", "Gamma")))

            assertEquals(listOf("Beta", "Gamma"), names())
            assertEquals(listOf(2, 1), entries().map { it.episodes.size })
            // The most recent: the list of the person is sorted by date
            assertEquals("b2", entries()[0].episode?.name)
            assertEquals(1, requests)
        }

    @Test
    fun `series and episodes of the same series`() =
        runTest {
            person.load(success(series("Alfa")), success(episode("a1", "Alfa"), episode("b1", "Beta")))

            assertEquals(listOf("Alfa", "Beta"), names())
            assertEquals(listOf(0, 1), entries().map { it.episodes.size })
        }

    @Test
    fun `the credited series show while the episodes are still loading`() =
        runTest {
            val series = success(series("Alfa"))
            person.load(series, DataLoadingState.Loading)
            assertEquals(listOf("Alfa"), names())

            person.load(series, success(episode("b1", "Beta")))
            assertEquals(listOf("Alfa", "Beta"), names())
        }

    @Test
    fun `an error is shown only when there is nothing`() =
        runTest {
            person.load(DataLoadingState.Error("offline"), success(episode("b1", "Beta")))
            assertEquals(listOf("Beta"), names())

            person.load(DataLoadingState.Error("offline"), success())
            assertTrue(person.state is DataLoadingState.Error)
        }
}
