package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: what the search page shows, from the results of SearchViewModel. Pure
 * functions, see SearchModelTest
 */

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.ui.search.SearchResult
import org.jellyfin.sdk.model.api.BaseItemKind
import java.util.UUID

/** The state of a row or grid. Null, where one is expected, means there is nothing to search for */
sealed interface Found<out T> {
    data object Searching : Found<Nothing>

    data class Failed(
        val message: String?,
    ) : Found<Nothing>

    data class Items<T>(
        val items: List<T>,
    ) : Found<T>
}

/** A row of separate results */
data class SearchRowModel(
    val type: BaseItemKind,
    val found: Found<Grouped>,
)

/** Everything under the search field: separate [rows] or one [combined] grid */
data class SearchBody(
    val rows: List<SearchRowModel> = emptyList(),
    val combined: Found<Grouped>? = null,
    /** Null when Discover is not searched */
    val discover: Found<DiscoverItem>? = null,
) {
    /** Every row has finished and none has anything */
    val nothingFound: Boolean
        get() =
            combined == null &&
                rows.isNotEmpty() &&
                rows.all { it.found.isEmpty } &&
                (discover == null || discover.isEmpty)
}

private val Found<*>.isEmpty get() = this is Found.Items && items.isEmpty()

private val SearchResult.loaded: List<BaseItem> get() = (this as? SearchResult.Success)?.items?.filterNotNull().orEmpty()

private fun SearchResult.found(removed: Set<UUID>): Found<Grouped>? =
    when (this) {
        SearchResult.NoQuery -> null
        SearchResult.Searching -> Found.Searching
        is SearchResult.Error -> Found.Failed(ex.localizedMessage)
        is SearchResult.Success -> Found.Items(loaded.filter { it.id !in removed }.map { Grouped(it) })
        is SearchResult.SuccessSeerr -> null
    }

/** The rows of the types: the episodes have none, their series go in the one of the series */
fun rowTypes(included: List<BaseItemKind>): List<BaseItemKind> =
    included.map { if (it == BaseItemKind.EPISODE) BaseItemKind.SERIES else it }.distinct()

/**
 * The series found through their episodes. While the series of the episodes are not all known the
 * row has only the ones found by name
 *
 * @param series the series the server gave back, see [SeriesResolver]
 */
private fun seriesRow(
    byName: SearchResult?,
    byEpisode: SearchResult?,
    series: Map<UUID, BaseItem?>,
    removed: Set<UUID>,
): Found<Grouped>? {
    val results = listOfNotNull(byName, byEpisode)
    if (results.isEmpty() || results.all { it == SearchResult.NoQuery }) return null
    // Those found by name come first: nothing is shown before them
    if (byName == SearchResult.Searching) return Found.Searching
    val named = byName?.loaded.orEmpty().filter { it.id !in removed }
    val episodes = byEpisode?.loaded.orEmpty().filter { it.id !in removed && it.data.seriesId !in removed }
    val waiting = byEpisode == SearchResult.Searching || missingSeries(named, episodes).any { it !in series }
    if (waiting) {
        return if (named.isEmpty()) Found.Searching else Found.Items(named.map { Grouped(it) })
    }
    val all = groupSeries(named, episodes, series)
    val error = results.filterIsInstance<SearchResult.Error>().firstOrNull()
    return if (all.isEmpty() && error != null) Found.Failed(error.ex.localizedMessage) else Found.Items(all)
}

private fun combinedGrid(
    result: SearchResult,
    series: Map<UUID, BaseItem?>,
    removed: Set<UUID>,
): Found<Grouped>? {
    if (result !is SearchResult.Success) return result.found(removed)
    val items = result.loaded.filter { it.id !in removed && it.data.seriesId !in removed }
    if (missingInCombined(items).any { it !in series }) return Found.Searching
    return Found.Items(groupMixed(items, series))
}

private fun missingInCombined(items: List<BaseItem>): List<UUID> =
    missingSeries(
        named = items.filter { it.type == BaseItemKind.SERIES },
        episodes = items.filter { it.type == BaseItemKind.EPISODE },
    )

/** The series to ask the server for */
fun seriesToResolve(
    combined: Boolean,
    results: Map<BaseItemKind, SearchResult>,
    combinedResults: SearchResult,
): List<UUID> =
    if (combined) {
        missingInCombined(combinedResults.loaded)
    } else {
        missingSeries(results[BaseItemKind.SERIES]?.loaded.orEmpty(), results[BaseItemKind.EPISODE]?.loaded.orEmpty())
    }

/**
 * @param results the results of each type, only the [included] ones are shown
 * @param discover null when Discover is not searched
 * @param removed deleted from this page
 */
fun searchBody(
    combined: Boolean,
    included: List<BaseItemKind>,
    results: Map<BaseItemKind, SearchResult>,
    combinedResults: SearchResult,
    discover: SearchResult?,
    series: Map<UUID, BaseItem?>,
    removed: Set<UUID> = emptySet(),
): SearchBody {
    val online =
        when (discover) {
            null, SearchResult.NoQuery, is SearchResult.Success -> null
            SearchResult.Searching -> Found.Searching
            is SearchResult.Error -> Found.Failed(discover.ex.localizedMessage)
            is SearchResult.SuccessSeerr -> Found.Items(discover.items)
        }
    if (combined) {
        return SearchBody(combined = combinedGrid(combinedResults, series, removed), discover = online)
    }
    val rows =
        rowTypes(included).mapNotNull { type ->
            val found =
                if (type == BaseItemKind.SERIES) {
                    seriesRow(
                        byName = results[BaseItemKind.SERIES].takeIf { BaseItemKind.SERIES in included },
                        byEpisode = results[BaseItemKind.EPISODE].takeIf { BaseItemKind.EPISODE in included },
                        series = series,
                        removed = removed,
                    )
                } else {
                    (results[type] ?: SearchResult.Searching).found(removed)
                }
            found?.let { SearchRowModel(type, it) }
        }
    return SearchBody(rows = rows, discover = online)
}
