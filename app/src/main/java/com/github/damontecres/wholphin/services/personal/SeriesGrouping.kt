package com.github.damontecres.wholphin.services.personal

/*
 * Wholphin-Personal: an episode or a season is never shown on its own, its series is in its place.
 * Each series appears once in a row, where its most recent element was
 */

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.HomeItemFields
import com.github.damontecres.wholphin.util.BlockingList
import com.github.damontecres.wholphin.util.ExceptionHandler
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import java.util.UUID
import java.util.function.Predicate

/** A row asks for its items at most this many times, to make up for the ones grouped together */
private const val MAX_REQUESTS = 3

/** So the address of the request for the series stays short */
private const val IDS_PER_REQUEST = 100

private val BaseItemDto.isPartOfSeries
    get() = (type == BaseItemKind.EPISODE || type == BaseItemKind.SEASON) && seriesId != null

/** What may appear only once in a row. An episode without a series stands for itself */
val BaseItemDto.seriesKey: UUID get() = if (isPartOfSeries) seriesId!! else id

/** One card a series, the first one: for Continue watching & Next up, which keep their episodes */
fun List<BaseItem>.onePerSeries(): List<BaseItem> = distinctBy { it.data.seriesKey }

/** Puts the series in the place of their episodes & seasons */
class SeriesGrouping(
    private val api: ApiClient,
    private val userId: UUID,
    private val useSeriesForPrimary: Boolean,
) {
    private val known = mutableMapOf<UUID, BaseItemDto>()

    /**
     * [items] with their series. The ones not yet known are asked for all together. A series which
     * the server does not give leaves its episode, so nothing is hidden
     */
    private suspend fun withSeries(
        items: List<BaseItemDto>,
        seen: List<BaseItemDto> = items,
    ): List<BaseItemDto> {
        seen.filter { it.type == BaseItemKind.SERIES }.forEach { known[it.id] = it }
        items
            .filter { it.isPartOfSeries && it.seriesKey !in known }
            .map { it.seriesKey }
            .distinct()
            .chunked(IDS_PER_REQUEST)
            .forEach { ids ->
                val request = GetItemsRequest(userId = userId, ids = ids, fields = HomeItemFields)
                GetItemsRequestHandler
                    .execute(api, request)
                    .content.items
                    .forEach { known[it.id] = it }
            }
        return items.map { if (it.isPartOfSeries) known[it.seriesKey] ?: it else it }
    }

    private fun item(dto: BaseItemDto) = BaseItem(dto, useSeriesForPrimary)

    /**
     * A row of at most [limit] cards
     *
     * @param first what the row's own request gave, asked for [limit]
     * @param more the items from a position on, null if the row cannot be asked for more
     * @return the row & whether there is more than it shows
     */
    suspend fun row(
        first: List<BaseItemDto>,
        limit: Int,
        more: (suspend (start: Int, count: Int) -> List<BaseItemDto>)? = null,
    ): Pair<List<BaseItem>, Boolean> {
        var all = first
        var requests = 1
        var ended = more == null || first.size < limit
        while (!ended && requests < MAX_REQUESTS && all.distinctBy { it.seriesKey }.size < limit) {
            val next = more!!(all.size, limit)
            requests++
            all = all + next
            ended = next.size < limit
        }
        val once = all.distinctBy { it.seriesKey }
        val row = withSeries(once.take(limit), all).map(::item)
        return row to (once.size > limit || !ended)
    }

    /** As [row], for a row whose items come from a request which can be asked page by page */
    suspend fun row(
        request: GetItemsRequest,
        limit: Int,
    ): Pair<List<BaseItem>, Boolean> = row(page(request, 0, limit), limit) { start, count -> page(request, start, count) }

    /** All of a row, loaded as it is scrolled: for "View more" */
    suspend fun paged(
        request: GetItemsRequest,
        scope: CoroutineScope,
        initialSize: Int = 0,
        pageSize: Int = 50,
    ): GroupedSeriesList = GroupedSeriesList(scope, pageSize, ::refetch) { start -> load(request, start, pageSize) }.init(initialSize)

    private suspend fun page(
        request: GetItemsRequest,
        start: Int,
        count: Int,
    ): List<BaseItemDto> =
        GetItemsRequestHandler
            .execute(api, GetItemsRequestHandler.prepare(request, start, count, false))
            .content.items

    private suspend fun load(
        request: GetItemsRequest,
        start: Int,
        count: Int,
    ): GroupedPage {
        val items = page(request, start, count)
        return GroupedPage(items, items.size < count) { fresh -> withSeries(fresh, items).map(::item) }
    }

    private suspend fun refetch(itemId: UUID): BaseItem = item(api.libraryApi.getItem(itemId).content)
}

/** A page from the server, before the series already in the list are left out of it */
internal class GroupedPage(
    val items: List<BaseItemDto>,
    val last: Boolean,
    val group: suspend (List<BaseItemDto>) -> List<BaseItem>,
)

/**
 * A row without doubles across its pages. Its size grows as it is read towards the end: the total is
 * only known once everything has been seen
 */
class GroupedSeriesList internal constructor(
    private val scope: CoroutineScope,
    private val pageSize: Int,
    private val refetch: suspend (UUID) -> BaseItem,
    private val load: suspend (start: Int) -> GroupedPage,
) : AbstractList<BaseItem?>(),
    BlockingList<BaseItem?> {
    private val shown = mutableStateListOf<BaseItem>()
    private val keys = mutableSetOf<UUID>()
    private val mutex = Mutex()
    private var start = 0
    private var ended by mutableStateOf(false)

    @Volatile
    private var loading = false

    override val size: Int get() = shown.size

    internal suspend fun init(initialSize: Int): GroupedSeriesList {
        loadUntil(maxOf(pageSize, initialSize + 1))
        return this
    }

    private suspend fun loadUntil(count: Int) =
        mutex.withLock {
            while (shown.size < count && !ended) {
                val page = load(start)
                val fresh = page.items.distinctBy { it.seriesKey }.filter { it.seriesKey !in keys }
                // Nothing is kept of a page whose series could not be read: it is asked for again
                val items = page.group(fresh)
                keys += fresh.map { it.seriesKey }
                start += page.items.size
                ended = page.last
                shown.addAll(items)
            }
        }

    override fun get(index: Int): BaseItem? {
        val item = shown[index]
        val wanted = index + pageSize / 2
        if (wanted >= shown.size && !ended && !loading) {
            loading = true
            scope.launch(ExceptionHandler() + WholphinDispatchers.IO) {
                try {
                    loadUntil(wanted + 1)
                } finally {
                    loading = false
                }
            }
        }
        return item
    }

    override suspend fun getBlocking(index: Int): BaseItem? {
        loadUntil(index + 1)
        return shown[index]
    }

    override suspend fun indexOfBlocking(predicate: Predicate<BaseItem?>): Int {
        var index = 0
        while (true) {
            loadUntil(index + 1)
            if (index >= shown.size) return -1
            if (predicate.test(shown[index])) return index
            index++
        }
    }

    /** Asked for again after it changed, it keeps its place */
    suspend fun refreshItem(
        position: Int,
        itemId: UUID,
    ) {
        if (shown.getOrNull(position)?.id != itemId) return
        val item = refetch(itemId)
        if (shown.getOrNull(position)?.id == itemId) shown[position] = item
    }
}
