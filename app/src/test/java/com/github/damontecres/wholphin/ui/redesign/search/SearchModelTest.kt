package com.github.damontecres.wholphin.ui.redesign.search

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.search.SearchResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchModelTest {
    private val types = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES, BaseItemKind.EPISODE, BaseItemKind.PERSON)

    private val found = mapOf(idOf("Beta") to series("Beta"))

    private fun success(vararg items: BaseItem) = SearchResult.Success(items.toList())

    private fun body(
        results: Map<BaseItemKind, SearchResult>,
        included: List<BaseItemKind> = types,
        combinedResults: SearchResult = SearchResult.NoQuery,
        combined: Boolean = false,
        discover: SearchResult? = null,
        series: Map<java.util.UUID, BaseItem?> = found,
    ) = searchBody(combined, included, results, combinedResults, discover, series)

    private fun SearchBody.row(type: BaseItemKind) = rows.firstOrNull { it.type == type }?.found

    private fun Found<Grouped>?.names() = (this as Found.Items).items.map { it.item.name }

    @Test
    fun `no row for the episodes, their series join the series`() {
        val body =
            body(
                mapOf(
                    BaseItemKind.MOVIE to success(movie("Film")),
                    BaseItemKind.SERIES to success(series("Alfa")),
                    BaseItemKind.EPISODE to success(episode("b1", "Beta"), episode("a1", "Alfa")),
                    BaseItemKind.PERSON to success(),
                ),
            )

        assertEquals(listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES, BaseItemKind.PERSON), body.rows.map { it.type })
        assertEquals(listOf("Alfa", "Beta"), body.row(BaseItemKind.SERIES).names())
    }

    @Test
    fun `series excluded but not episodes, only those found by episode`() {
        val body =
            body(
                mapOf(
                    BaseItemKind.SERIES to success(series("Alfa")),
                    BaseItemKind.EPISODE to success(episode("b1", "Beta")),
                ),
                included = listOf(BaseItemKind.EPISODE),
            )

        assertEquals(listOf("Beta"), body.row(BaseItemKind.SERIES).names())
    }

    @Test
    fun `found by name first, the episodes when their series are known`() {
        val results =
            mapOf(
                BaseItemKind.SERIES to success(series("Alfa")),
                BaseItemKind.EPISODE to success(episode("b1", "Beta")),
            )
        val included = listOf(BaseItemKind.SERIES, BaseItemKind.EPISODE)

        assertEquals(listOf("Alfa"), body(results, included, series = emptyMap()).row(BaseItemKind.SERIES).names())
        assertEquals(listOf("Beta"), seriesToResolve(false, results, SearchResult.NoQuery).map { "Beta" })
        assertEquals(
            Found.Searching,
            body(results + (BaseItemKind.SERIES to SearchResult.Searching), included).row(BaseItemKind.SERIES),
        )
    }

    @Test
    fun `no query, nothing`() {
        val body = body(types.associateWith { SearchResult.NoQuery })

        assertTrue(body.rows.isEmpty())
        assertNull(body.discover)
        assertTrue(!body.nothingFound)
    }

    @Test
    fun `nothing found only when everything has finished`() {
        val empty = types.associateWith { success() }

        assertTrue(body(empty).nothingFound)
        assertTrue(!body(empty + (BaseItemKind.MOVIE to SearchResult.Searching)).nothingFound)
        assertTrue(!body(empty, discover = SearchResult.Searching).nothingFound)
        assertTrue(body(empty, discover = SearchResult.SuccessSeerr(emptyList())).nothingFound)
    }

    @Test
    fun `a failed search keeps its message`() {
        val body = body(mapOf(BaseItemKind.MOVIE to SearchResult.Error(IllegalStateException("offline"))), listOf(BaseItemKind.MOVIE))

        assertEquals(Found.Failed("offline"), body.row(BaseItemKind.MOVIE))
    }

    @Test
    fun `combined, the series takes the place of the episode`() {
        val results = success(movie("Film"), episode("b1", "Beta"))
        val body = body(emptyMap(), combined = true, combinedResults = results)

        assertEquals(listOf("Film", "Beta"), body.combined.names())
        assertEquals(
            Found.Searching,
            body(emptyMap(), combined = true, combinedResults = results, series = emptyMap()).combined,
        )
    }
}
