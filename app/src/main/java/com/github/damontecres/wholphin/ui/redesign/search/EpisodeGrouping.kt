package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: an episode is never listed on its own, its series takes its place.
 * Used by the search page & the person page. Pure functions, see EpisodeGroupingTest
 */

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.detail.CardGridItem
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.playable
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import java.util.UUID

/**
 * One card: [item] is what it shows. A series listed because of its episodes has them in [episodes],
 * the first one being the one it opens on
 */
data class Grouped(
    val item: BaseItem,
    val episodes: List<BaseItem> = emptyList(),
) : CardGridItem {
    val episode: BaseItem? get() = episodes.firstOrNull()

    override val gridId: String get() = item.gridId
    override val playable: Boolean get() = episode != null || item.type.playable
    override val sortName: String get() = item.sortName

    /** A series found through an episode opens on it */
    fun destination(): Destination = episode?.takeIf { it.data.seasonId != null }?.destination() ?: item.destination()

    /** What the Play key of the remote plays */
    val playTarget: BaseItem get() = episode ?: item
}

/** The series of an episode, null for anything else and for an episode which has none */
private val BaseItem.episodeSeriesId: UUID? get() = data.seriesId.takeIf { type == BaseItemKind.EPISODE }

/** Used when the server did not give the series back: what the episode knows of it */
private fun seriesFromEpisode(episode: BaseItem) =
    BaseItem(
        BaseItemDto(
            id = episode.data.seriesId!!,
            type = BaseItemKind.SERIES,
            name = episode.data.seriesName,
        ),
    )

/** The series to ask the server for: the ones of the [episodes] which are not among [named] */
fun missingSeries(
    named: List<BaseItem>,
    episodes: List<BaseItem>,
): List<UUID> {
    val known = named.mapTo(mutableSetOf()) { it.id }
    return episodes.mapNotNull { it.episodeSeriesId }.distinct().filter { it !in known }
}

/**
 * The list of series: first [named], as they are, then one for each other series of the [episodes],
 * in the order of their first episode, last the episodes without a series.
 *
 * [episodes] come already sorted: by relevance when searching, the most recent first for a person
 *
 * @param series the series the server gave back, by id
 */
fun groupSeries(
    named: List<BaseItem>,
    episodes: List<BaseItem>,
    series: Map<UUID, BaseItem?>,
): List<Grouped> {
    val plain = named.distinctBy { it.id }
    val known = plain.mapTo(mutableSetOf()) { it.id }
    val bySeries = episodes.filter { it.episodeSeriesId != null }.groupBy { it.episodeSeriesId!! }
    val found =
        bySeries
            .filterKeys { it !in known }
            .map { (id, list) -> Grouped(series[id] ?: seriesFromEpisode(list.first()), list) }
    val orphans = episodes.filter { it.episodeSeriesId == null }.map { Grouped(it) }
    return plain.map { Grouped(it) } + found + orphans
}

/**
 * A mixed list, such as the combined search results: a series takes the place of its first episode,
 * unless it is in the list by itself
 */
fun groupMixed(
    items: List<BaseItem>,
    series: Map<UUID, BaseItem?>,
): List<Grouped> {
    val named = items.filter { it.type == BaseItemKind.SERIES }.mapTo(mutableSetOf()) { it.id }
    val bySeries = items.filter { it.episodeSeriesId != null }.groupBy { it.episodeSeriesId!! }
    val added = mutableSetOf<UUID>()
    return items.mapNotNull { item ->
        val id = item.episodeSeriesId
        when {
            id == null -> Grouped(item).takeIf { item.type != BaseItemKind.SERIES || added.add(item.id) }
            id in named || !added.add(id) -> null
            else -> Grouped(series[id] ?: seriesFromEpisode(item), bySeries.getValue(id))
        }
    }
}

/** Which episode a series was found by, such as "S5 E14 · Ozymandias" */
fun episodeLine(episode: BaseItem): String {
    val number =
        listOfNotNull(
            episode.data.parentIndexNumber?.let { "S$it" },
            episode.data.indexNumber?.let { "E$it" },
        ).joinToString(" ")
    return listOfNotNull(number.ifEmpty { null }, episode.name?.ifBlank { null }).joinToString(" · ")
}
