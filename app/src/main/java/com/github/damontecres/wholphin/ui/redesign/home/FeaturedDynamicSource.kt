package com.github.damontecres.wholphin.ui.redesign.home

/*
 * What the server is asked for the "Dynamic" order: two requests for each library, a few for all of
 * them & one more for each library to filter what those found
 */

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.HomeItemFields
import com.github.damontecres.wholphin.ui.main.settings.Library
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemFilter
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import timber.log.Timber
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID

private const val NEW_DAYS = 14L
private const val SEEN_DAYS = 30L
private const val OLD_DAYS = 90L
private const val GOOD_RATING = 7f
private const val NEW_ASKED = 30
private const val RANDOM_ASKED = 60
private const val EPISODES_ASKED = 60
private const val SEEDS = 3

/** How the server is asked */
internal interface DynamicServer {
    suspend fun answer(
        filters: FeaturedFilters,
        request: GetItemsRequest,
    ): FeaturedAnswer

    suspend fun items(request: GetItemsRequest): List<BaseItemDto>

    suspend fun similar(id: UUID): List<BaseItemDto>
}

internal class DynamicFound(
    val candidates: List<Candidate>,
    val totals: Map<UUID?, Int>,
)

private val BaseItemDto.added: Long get() = dateCreated?.toEpochSecond(ZoneOffset.UTC) ?: 0

internal val BaseItem.started: Boolean
    get() =
        data.userData?.let {
            it.played || it.playbackPositionTicks > 0 || (type == BaseItemKind.SERIES && (it.playedPercentage ?: 0.0) > 0)
        } == true

/** Nothing, rather than no titles at all, if this kind cannot be found */
private suspend fun <T> optional(
    what: String,
    block: suspend () -> List<T>,
): List<T> =
    try {
        block()
    } catch (ex: CancellationException) {
        throw ex
    } catch (ex: Exception) {
        Timber.w(ex, "No featured titles: %s", what)
        emptyList()
    }

internal suspend fun dynamicCandidates(
    server: DynamicServer,
    filters: FeaturedFilters,
    libraries: List<Library>,
    userId: UUID?,
    homeLibraries: List<UUID>,
    now: LocalDateTime = LocalDateTime.now(),
    /** The title seen of the last "Because you watched": the next one comes first */
    lastAbout: String? = null,
): DynamicFound =
    coroutineScope {
        fun requests(of: FeaturedFilters) = featuredRequests(of, libraries, userId, homeLibraries = homeLibraries)

        suspend fun answers(of: FeaturedFilters) = requests(of).map { request -> async { server.answer(of, request) } }.awaitAll()

        val new = async { answers(filters.copy(order = FeaturedOrder.RECENT, onlyUnwatched = true, count = NEW_ASKED)) }
        val random =
            async { answers(filters.copy(order = FeaturedOrder.RANDOM, onlyUnwatched = true, count = RANDOM_ASKED)) }

        fun history(
            kinds: List<BaseItemKind>,
            sort: ItemSortBy,
            limit: Int,
            played: Boolean? = null,
            resumable: Boolean = false,
        ) = GetItemsRequest(
            userId = userId,
            includeItemTypes = kinds,
            recursive = true,
            sortBy = listOf(sort),
            sortOrder = listOf(SortOrder.DESCENDING),
            isPlayed = played,
            filters = if (resumable) listOf(ItemFilter.IS_RESUMABLE) else null,
            fields = listOf(ItemFields.DATE_CREATED),
            limit = limit,
        )
        val episode = listOf(BaseItemKind.EPISODE)
        val latest =
            async {
                optional("new episodes") {
                    server.items(history(episode, ItemSortBy.DATE_CREATED, EPISODES_ASKED, played = false))
                }
            }
        val resumed =
            async {
                optional("episodes to resume") {
                    server.items(history(episode, ItemSortBy.DATE_PLAYED, EPISODES_ASKED, resumable = true))
                }
            }
        val seen =
            async {
                optional("watched") {
                    server.items(
                        history(
                            listOf(BaseItemKind.MOVIE, BaseItemKind.EPISODE),
                            ItemSortBy.DATE_PLAYED,
                            EPISODES_ASKED,
                            played = true,
                        ),
                    )
                }
            }

        // New episodes of each series
        val added =
            latest
                .await()
                .filter { it.dateCreated?.isAfter(now.minusDays(NEW_DAYS)) == true }
                .groupBy { it.seriesId }
        val watched = seen.await()
        val startedSeries = (watched + resumed.await()).mapNotNull { it.seriesId }.toSet()
        // The titles seen lately, each once
        val seeds =
            watched
                .filter { it.userData?.lastPlayedDate?.isAfter(now.minusDays(SEEN_DAYS)) == true }
                .mapNotNull { item ->
                    val id = if (item.type == BaseItemKind.EPISODE) item.seriesId else item.id
                    val name = if (item.type == BaseItemKind.EPISODE) item.seriesName else item.name
                    if (id == null || name == null) null else id to name
                }.distinctBy { it.first }
                .take(SEEDS)
        val next = (seeds.indexOfFirst { it.second == lastAbout } + 1).takeIf { it > 0 } ?: 0
        // In the server's order, the most similar first
        val similar =
            (seeds.drop(next) + seeds.take(next))
                .map { (id, name) -> async { optional("similar") { server.similar(id) }.map { it.id to name } } }
                .awaitAll()
                .flatten()
                .distinctBy { it.first }
                .toMap()
        val likeness = similar.keys.withIndex().associate { it.value to it.index }

        // What those found has to pass the filters too
        val wanted = (added.keys.filterNotNull() + similar.keys).distinct()
        val filtered =
            if (wanted.isEmpty()) {
                emptyList()
            } else {
                optional("filtered") {
                    val any = filters.copy(order = FeaturedOrder.RECENT, onlyUnwatched = false, count = wanted.size)
                    requests(any)
                        .map { request -> async { server.answer(any, request.copy(ids = wanted, limit = null)) } }
                        .awaitAll()
                }
            }

        val newAnswers = new.await()
        val randomAnswers = random.await()
        val candidates = mutableListOf<Candidate>()

        fun add(
            answer: FeaturedAnswer,
            of: (BaseItem) -> Candidate?,
        ) = answer.items
            .filter { isFeaturable(it, onlyUnwatched = false) }
            .forEach { item -> of(item)?.let { candidates.add(it) } }

        fun unseen(item: BaseItem) = !item.started && item.id !in startedSeries

        filtered.forEach { answer ->
            val library = answer.request.parentId
            add(answer) { item ->
                val episodes = added[item.id]
                if (episodes != null && item.type == BaseItemKind.SERIES && !unseen(item)) {
                    Candidate(
                        item,
                        library,
                        DynamicKind.FOLLOWED,
                        fresh = episodes.maxOf { it.added },
                        newSeason = episodes.any { it.indexNumber == 1 && (it.parentIndexNumber ?: 0) > 1 },
                        episodes = episodes.map { it.id },
                    )
                } else {
                    similar[item.id]
                        ?.takeIf { unseen(item) }
                        ?.let {
                            val order = likeness.getValue(item.id)
                            Candidate(item, library, DynamicKind.FOR_YOU, about = it, fresh = item.data.added, order = order)
                        }
                }
            }
        }
        newAnswers.forEach { answer ->
            add(answer) { item ->
                item
                    .takeIf { unseen(it) && it.data.dateCreated?.isAfter(now.minusDays(NEW_DAYS)) == true }
                    ?.let { Candidate(it, answer.request.parentId, DynamicKind.NEW, fresh = it.data.added) }
            }
        }
        randomAnswers.forEach { answer ->
            add(answer) { item ->
                item.takeIf { unseen(it) }?.let {
                    val old =
                        (it.data.communityRating ?: 0f) >= GOOD_RATING &&
                            it.data.dateCreated?.isBefore(now.minusDays(OLD_DAYS)) == true
                    val kind = if (old) DynamicKind.REDISCOVER else DynamicKind.SURPRISE
                    Candidate(it, answer.request.parentId, kind, fresh = it.data.added)
                }
            }
        }
        val totals =
            randomAnswers
                .groupBy { it.request.parentId }
                .mapValues { library -> library.value.sumOf { it.total } }
        // The same film may answer to two requests, see [featuredRequests]
        DynamicFound(candidates.distinctBy { it.item.id to it.kind }, totals)
    }

/** Fields of a title which is shown */
internal val dynamicFields = HomeItemFields + ItemFields.DATE_CREATED
