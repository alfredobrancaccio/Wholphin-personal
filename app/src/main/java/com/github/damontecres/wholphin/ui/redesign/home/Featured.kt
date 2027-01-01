package com.github.damontecres.wholphin.ui.redesign.home

/*
 * Which titles the top of the Home shows: films & series just added, not watched yet, with a backdrop
 */

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.ui.HomeItemFields
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withTimeoutOrNull
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import timber.log.Timber
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

internal const val FEATURED_MAX = 6

/** How far into a row titles are looked for */
private const val LOOKED_AT = 30

private val featuredTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES)

internal fun isFeaturable(
    item: BaseItem,
    onlyUnwatched: Boolean = true,
): Boolean = item.type in featuredTypes && !(onlyUnwatched && item.played) && !item.data.backdropImageTags.isNullOrEmpty()

private fun HomeRowLoadingState.isRecentlyAdded() = this is HomeRowLoadingState.Success && rowType is HomeRowConfig.RecentlyAdded

/** The libraries of the "Recently added" rows, in their order */
internal fun recentlyAddedLibraries(rows: List<HomeRowLoadingState>): List<UUID> =
    rows.mapNotNull { ((it as? HomeRowLoadingState.Success)?.rowType as? HomeRowConfig.RecentlyAdded)?.parentId }

/** Whether the Home has no row to take them from */
internal fun needsFeaturedRequest(rows: List<HomeRowLoadingState>): Boolean =
    rows.none { it.isRecentlyAdded() || (it is HomeRowLoadingState.Error) }

/** From the "Recently added" rows, one library after the other, each title once */
internal fun featuredFromRows(
    rows: List<HomeRowLoadingState>,
    count: Int = FEATURED_MAX,
): List<BaseItem> {
    val libraries =
        rows.filter { it.isRecentlyAdded() }.map { row ->
            val items = (row as HomeRowLoadingState.Success).items
            (0 until minOf(items.size, LOOKED_AT)).mapNotNull { items[it] }.filter { isFeaturable(it) }
        }
    return (0 until (libraries.maxOfOrNull { it.size } ?: 0))
        .flatMap { at -> libraries.mapNotNull { it.getOrNull(at) } }
        .distinctBy { it.id }
        .take(count)
}

private const val REQUEST_TIMEOUT_MS = 3000L

/** The rows are already there: a slow server may take longer */
internal const val FILTERED_TIMEOUT_MS = 8000L

/** The titles [filters] have chosen */
data class FilteredTitles(
    val filters: FeaturedFilters,
    val items: List<BaseItem>,
    /** Why each one is there, only with the "Dynamic" order */
    val reasons: Map<UUID, DrawnTitle> = emptyMap(),
    /** When they last changed, in random order */
    val changedAt: Long = 0,
)

/** One request for a Home without "Recently added" rows, or those of the user's filters */
@HiltViewModel
class FeaturedViewModel
    @Inject
    constructor(
        private val api: ApiClient,
        private val serverRepository: ServerRepository,
        private val titles: FeaturedTitles,
        visits: FeaturedVisits,
    ) : ViewModel() {
        /** Null until it is read, see [FeaturedVisits] */
        val visit: StateFlow<Int?> = visits.number.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** Null until they are read */
        val filters: StateFlow<FeaturedFilters?> = titles.filters.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        private val _filtered = MutableStateFlow<FilteredTitles?>(null)

        /** Null until the first answer. Those of other filters are not to be shown */
        val filtered: StateFlow<FilteredTitles?> = _filtered

        /** Those the user asked for, see [FeaturedTitles.redraw] */
        val redraws: StateFlow<Redrawn?> = titles.redrawn

        private var filtering: Job? = null
        private var filteredFor: List<Any>? = null

        private var entries = 0

        /** The last entry into the Home & opening of the app when it was seen whether they are due */
        private var judged: Pair<Int, Int>? = null

        /** Once each time the Home comes on screen, see [loadFiltered] */
        fun enter(): Int = ++entries

        private val _items = MutableStateFlow<List<BaseItem>?>(null)

        /** Null until the answer */
        val items: StateFlow<List<BaseItem>?> = _items

        init {
            // Asked for in the settings while this Home is behind them: already here when it comes back
            viewModelScope.launchIO {
                titles.redrawn.drop(1).filterNotNull().collect {
                    filtering?.cancel()
                    _filtered.value = it.titles
                }
            }
        }

        private var askedCount = 0
        private var starting: Job? = null

        /**
         * Once for each load of the Home. Random titles are kept, also for the next start of the app,
         * until the filters change or [refresh] says so: only those just watched leave & others take
         * their place. The time is looked at once for each [entry] into the Home & opening of the app
         * ([visit]), never while it stays on screen
         *
         * @param rows the rows of that load
         */
        fun loadFiltered(
            filters: FeaturedFilters,
            rows: List<HomeRowLoadingState>,
            visit: Int = 0,
            entry: Int = 0,
            refresh: FeaturedRefresh = FeaturedRefresh.HOURS_4,
        ) {
            val asked = filteredFor
            if (asked != null && asked[0] == filters && asked[1] === rows && asked[2] == visit && asked[3] == entry) return
            filteredFor = listOf(filters, rows, visit, entry)
            filtering?.cancel()
            filtering =
                viewModelScope.launchIO {
                    val shown = _filtered.value?.takeIf { it.filters == filters }
                    val occasion = judged != entry to visit
                    val new =
                        try {
                            withTimeoutOrNull(FILTERED_TIMEOUT_MS) {
                                when (filters.order) {
                                    FeaturedOrder.RANDOM, FeaturedOrder.DYNAMIC -> {
                                        kept(filters, recentlyAddedLibraries(rows), visit, refresh.takeIf { occasion })
                                    }

                                    else -> {
                                        FilteredTitles(filters, titles.find(filters, recentlyAddedLibraries(rows)))
                                    }
                                }
                            }
                        } catch (ex: CancellationException) {
                            throw ex
                        } catch (ex: Exception) {
                            Timber.w(ex, "No featured titles")
                            null
                        }
                    // Also without an answer: tried again at the next occasion, not while on screen
                    judged = entry to visit
                    // Without an answer those on screen stay
                    _filtered.value = new ?: shown ?: withoutServer(filters, rows)
                }
        }

        /** With the "Dynamic" order, those of the last time, else those just added */
        private suspend fun withoutServer(
            filters: FeaturedFilters,
            rows: List<HomeRowLoadingState>,
        ): FilteredTitles {
            if (filters.order != FeaturedOrder.DYNAMIC) return FilteredTitles(filters, emptyList())
            val before = titles.drawn()?.takeIf { it.filters == filters && it.items.isNotEmpty() }
            return if (before == null) {
                // The rows know nothing of the age nor of the size of the image: then none
                val unchecked = filters.ratings.isEmpty() && filters.backdrop == BackdropQuality.ANY
                FilteredTitles(filters, if (unchecked) featuredFromRows(rows, filters.count) else emptyList())
            } else {
                FilteredTitles(
                    filters,
                    before.items.map { BaseItem(it, false) },
                    before.titles.associateBy { it.id },
                    before.changedAt,
                )
            }
        }

        /** @param refresh how often they change, null if this is no occasion for it */
        private suspend fun kept(
            filters: FeaturedFilters,
            homeLibraries: List<UUID>,
            visit: Int,
            refresh: FeaturedRefresh?,
        ): FilteredTitles {
            val dynamic = filters.order == FeaturedOrder.DYNAMIC
            val last = titles.drawn()
            val now = System.currentTimeMillis()
            val before =
                last?.takeIf {
                    it.filters == filters && it.titles.isNotEmpty() &&
                        refresh?.due(it.changedAt, it.visit, visit, now, ZoneId.systemDefault()) != true
                }
            val draw =
                if (before == null) {
                    titles.draw(filters, homeLibraries, last)
                } else {
                    val good =
                        if (dynamic) {
                            titles.stillGood(before.titles)
                        } else {
                            titles.refresh(before.titles.map { it.id }, filters)
                        }
                    // An image may have been changed since
                    val still = titles.stillWide(good, filters)
                    if (still.size >= before.titles.size) {
                        Draw(still, before.titles.associateBy { it.id })
                    } else {
                        // Spare ones, as some of the new draw are on screen already
                        val new = titles.draw(filters.copy(count = filters.count * 2), homeLibraries, before)
                        filledUp(before.titles, still, new, filters.count)
                    }
                }
            val drawn = draw.items.map { draw.titles[it.id] ?: DrawnTitle(it.id) }
            val items = if (dynamic) draw.items.map { it.data } else emptyList()
            val changedAt = before?.changedAt ?: now
            titles.keep(DrawnTitles(filters, visit, drawn, items, homeLibraries, changedAt))
            titles.noteShown(drawn, now)
            val reasons = if (dynamic) drawn.associateBy { it.id } else emptyMap()
            return FilteredTitles(filters, draw.items, reasons, changedAt)
        }

        /** @param count how many, for a Home which asks for no more than that */
        fun load(count: Int = FEATURED_MAX) {
            if (askedCount == count) return
            askedCount = count
            viewModelScope.launchIO {
                _items.value =
                    try {
                        withTimeoutOrNull(REQUEST_TIMEOUT_MS) { request(count) }.orEmpty()
                    } catch (ex: Exception) {
                        Timber.w(ex, "No featured titles")
                        emptyList()
                    }
            }
        }

        /** A series starts from the episode to watch now, as from its page. Without one its page opens */
        fun play(
            item: BaseItem,
            navigate: (Destination) -> Unit,
        ) {
            if (item.type != BaseItemKind.SERIES) {
                navigate(Destination.Playback(item))
                return
            }
            if (starting?.isActive == true) return
            starting =
                viewModelScope.launchIO {
                    val episode =
                        try {
                            withTimeoutOrNull(REQUEST_TIMEOUT_MS) { episodeOf(item.id) }
                        } catch (ex: CancellationException) {
                            throw ex
                        } catch (ex: Exception) {
                            Timber.w(ex, "No episode to play of %s", item.id)
                            null
                        }
                    navigate(episode?.let { Destination.Playback(it) } ?: item.destination())
                }
        }

        private suspend fun episodeOf(seriesId: UUID): BaseItem? =
            (
                api.showApi
                    .getNextUp(seriesId = seriesId)
                    .content.items
                    .firstOrNull()
                    ?: api.showApi
                        .getEpisodes(seriesId, limit = 1)
                        .content.items
                        .firstOrNull()
            )?.let { BaseItem(it) }

        private suspend fun request(count: Int): List<BaseItem> =
            GetItemsRequestHandler
                .execute(
                    api,
                    GetItemsRequest(
                        userId = serverRepository.currentUser?.id,
                        includeItemTypes = featuredTypes,
                        recursive = true,
                        sortBy = listOf(ItemSortBy.DATE_CREATED),
                        sortOrder = listOf(SortOrder.DESCENDING),
                        isPlayed = false,
                        imageTypes = listOf(ImageType.BACKDROP),
                        fields = HomeItemFields,
                        limit = count,
                    ),
                ).content.items
                .map { BaseItem(it, false) }
                .filter { isFeaturable(it) }
    }
