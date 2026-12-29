@file:UseSerializers(UUIDSerializer::class)

package com.github.damontecres.wholphin.ui.redesign.home

/*
 * Which titles the user wants at the top of the Home. The server filters them, with the same filters
 * as the libraries: one request for each library at most
 */

import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.filter.CommunityRatingFilter
import com.github.damontecres.wholphin.data.filter.FilterVideoType
import com.github.damontecres.wholphin.data.filter.GenreFilter
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
import com.github.damontecres.wholphin.data.filter.PlayedFilter
import com.github.damontecres.wholphin.data.filter.VideoTypeFilter
import com.github.damontecres.wholphin.data.filter.YearFilter
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.services.FilterOptionCache
import com.github.damontecres.wholphin.services.KeyValueService
import com.github.damontecres.wholphin.services.NavDrawerService
import com.github.damontecres.wholphin.ui.HomeItemFields
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.jellyfin.sdk.model.serializer.UUIDSerializer
import timber.log.Timber
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
enum class FeaturedType { ALL, MOVIES, SERIES }

@Serializable
enum class FeaturedQuality { ANY, HD, UHD }

@Serializable
enum class FeaturedDistribution { BALANCED, PROPORTIONAL, NONE }

@Serializable
enum class FeaturedOrder { RECENT, RATING, RANDOM, DYNAMIC }

/**
 * As the user left them, saved for each user of each server. The defaults are the titles of always
 *
 * @param libraries none for all of them, as [genres]
 */
@Serializable
data class FeaturedFilters(
    val libraries: Set<UUID> = emptySet(),
    val type: FeaturedType = FeaturedType.ALL,
    val minRating: Int? = null,
    val quality: FeaturedQuality = FeaturedQuality.ANY,
    val genres: Set<UUID> = emptySet(),
    val fromYear: Int? = null,
    val onlyUnwatched: Boolean = true,
    val order: FeaturedOrder = FeaturedOrder.RECENT,
    val count: Int = FEATURED_MAX,
    val distribution: FeaturedDistribution = FeaturedDistribution.BALANCED,
    val excludedGenres: Set<UUID> = emptySet(),
    /** Says why each title is there, with the "Dynamic" order. Only how it looks, see [chosen] */
    val showReason: Boolean = false,
) {
    /** What decides which titles: to compare, & to ask for them */
    val chosen: FeaturedFilters get() = copy(showReason = false)

    /** The rows of the Home have what the defaults ask, also for another number of titles */
    val asksServer: Boolean get() = chosen.copy(count = FEATURED_MAX) != FeaturedFilters()
}

/** From a small answer: only what a library of both films & series cannot ask */
private const val CHECKED_HERE = 30
private const val SIMILAR_ASKED = 12
private const val HD_WIDTH = 1200
private const val UHD_WIDTH = 3800

private val filmsAndSeries = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES)

/** The libraries which may have featured titles: of films, of series & those of both */
internal fun List<Library>.withFeatured(): List<Library> =
    filter {
        !it.isRecordingFolder &&
            it.collectionType in setOf(CollectionType.MOVIES, CollectionType.TVSHOWS, CollectionType.UNKNOWN)
    }

/** What a library has, null if both */
private val Library.onlyKind: BaseItemKind?
    get() =
        when (collectionType) {
            CollectionType.MOVIES -> BaseItemKind.MOVIE
            CollectionType.TVSHOWS -> BaseItemKind.SERIES
            else -> null
        }

/**
 * The requests for [filters], never more than the libraries. A chosen library which is gone is ignored
 *
 * @param libraries those [withFeatured]
 * @param homeLibraries those with a "Recently added" row on the Home, in its order
 */
internal fun featuredRequests(
    filters: FeaturedFilters,
    libraries: List<Library>,
    userId: UUID?,
    thisYear: Int = LocalDate.now().year,
    homeLibraries: List<UUID> = emptyList(),
): List<GetItemsRequest> {
    val wanted =
        when (filters.type) {
            FeaturedType.ALL -> filmsAndSeries
            FeaturedType.MOVIES -> listOf(BaseItemKind.MOVIE)
            FeaturedType.SERIES -> listOf(BaseItemKind.SERIES)
        }
    val chosen =
        libraries
            .filter { it.itemId in filters.libraries }
            .ifEmpty { homeLibraries.mapNotNull { id -> libraries.find { it.itemId == id } } }
    val proportional = filters.distribution == FeaturedDistribution.PROPORTIONAL

    // Series have no quality: only with films alone the server can be asked for it
    fun request(
        parentId: UUID?,
        kinds: List<BaseItemKind>,
    ): GetItemsRequest {
        val checkedHere = filters.quality != FeaturedQuality.ANY && kinds.size > 1
        // The server cannot leave genres out: some more are asked for, see [withoutGenres]
        val more = filters.excludedGenres.isNotEmpty()
        return filters
            .itemsFilter(withQuality = kinds == listOf(BaseItemKind.MOVIE), thisYear = thisYear)
            .applyTo(
                GetItemsRequest(
                    userId = userId,
                    parentId = parentId,
                    includeItemTypes = kinds,
                    recursive = true,
                    sortBy =
                        listOf(
                            when (filters.order) {
                                FeaturedOrder.RECENT, FeaturedOrder.DYNAMIC -> ItemSortBy.DATE_CREATED
                                FeaturedOrder.RATING -> ItemSortBy.COMMUNITY_RATING
                                FeaturedOrder.RANDOM -> ItemSortBy.RANDOM
                            },
                        ),
                    sortOrder = listOf(SortOrder.DESCENDING),
                    imageTypes = listOf(ImageType.BACKDROP),
                    // A library which shows its collections would answer with them
                    collapseBoxSetItems = false,
                    fields =
                        HomeItemFields + ItemFields.DATE_CREATED +
                            if (checkedHere) listOf(ItemFields.WIDTH) else emptyList(),
                    limit =
                        when {
                            more -> maxOf(CHECKED_HERE, filters.count * 3)
                            checkedHere -> CHECKED_HERE
                            else -> filters.count
                        },
                ),
                overwriteIncludeTypes = false,
            )
    }

    // One for each library, unless they are all one
    val each = chosen.ifEmpty { if (filters.distribution == FeaturedDistribution.NONE) emptyList() else libraries }
    if (each.isNotEmpty()) {
        return each.flatMap { library ->
            val kinds = wanted.filter { library.onlyKind == null || library.onlyKind == it }
            when {
                kinds.isEmpty() -> emptyList()

                // To count what each one has, the server is asked for its quality: films on their own
                proportional && filters.quality != FeaturedQuality.ANY -> kinds.map { request(library.itemId, listOf(it)) }

                else -> listOf(request(library.itemId, kinds))
            }
        }
    }
    // All of them at once, or films & series on their own when each has its libraries
    val apart =
        filters.quality != FeaturedQuality.ANY && wanted.size > 1 && libraries.isNotEmpty() &&
            libraries.none { it.onlyKind == null }
    return if (apart) {
        wanted.filter { kind -> libraries.any { it.onlyKind == kind } }.map { request(null, listOf(it)) }
    } else {
        listOf(request(null, wanted))
    }
}

private fun FeaturedFilters.itemsFilter(
    withQuality: Boolean,
    thisYear: Int,
): GetItemsFilter {
    fun <T> GetItemsFilter.with(
        by: ItemFilterBy<T>,
        value: T?,
    ) = by.set(value, this)
    return GetItemsFilter()
        .with(GenreFilter, genres.toList().takeIf { it.isNotEmpty() })
        .with(CommunityRatingFilter, minRating)
        .with(PlayedFilter, false.takeIf { onlyUnwatched })
        // What is about to come out has next year's date
        .with(YearFilter, fromYear?.let { (it..maxOf(it, thisYear + 1)).toList() })
        .with(
            VideoTypeFilter,
            when (quality) {
                FeaturedQuality.ANY -> null
                FeaturedQuality.HD -> listOf(FilterVideoType.HD)
                FeaturedQuality.UHD -> listOf(FilterVideoType.FOUR_K)
            }?.takeIf { withQuality },
        )
}

/** The films of a small answer whose quality the server could not be asked for. Series have none */
internal fun List<BaseItem>.withQuality(
    filters: FeaturedFilters,
    request: GetItemsRequest,
): List<BaseItem> {
    if (request.fields?.contains(ItemFields.WIDTH) != true) return this
    val minWidth = if (filters.quality == FeaturedQuality.UHD) UHD_WIDTH else HD_WIDTH
    return filter { it.type != BaseItemKind.MOVIE || (it.data.width ?: 0) >= minWidth }
}

/** The exclusion wins over the inclusion */
internal fun List<BaseItem>.withoutGenres(excluded: Set<UUID>): List<BaseItem> =
    if (excluded.isEmpty()) {
        this
    } else {
        filter { item ->
            item.data.genreItems
                .orEmpty()
                .none { it.id in excluded }
        }
    }

/** What the server answered to [request] */
internal data class FeaturedAnswer(
    val request: GetItemsRequest,
    val items: List<BaseItem>,
    val total: Int = items.size,
)

/** The answers as one list, each title once, shared between the libraries as [filters] say */
internal fun featuredFromAnswers(
    answers: List<FeaturedAnswer>,
    filters: FeaturedFilters,
): List<BaseItem> {
    fun List<FeaturedAnswer>.titles(): List<BaseItem> {
        val items =
            flatMap { it.items }
                .distinctBy { it.id }
                .filter { isFeaturable(it, filters.onlyUnwatched) }
        return when {
            size < 2 -> items
            filters.order == FeaturedOrder.RECENT -> items.sortedByDescending { it.data.dateCreated }
            filters.order == FeaturedOrder.RATING -> items.sortedByDescending { it.data.communityRating ?: 0f }
            else -> items.shuffled()
        }
    }
    if (filters.distribution == FeaturedDistribution.NONE) return answers.titles().take(filters.count)
    val pools =
        answers
            .groupBy { it.request.parentId }
            .values
            .map { library -> Pool(library.titles(), library.sumOf { it.total }) }
    return featuredShared(pools, filters.count, filters.distribution == FeaturedDistribution.PROPORTIONAL) { it.id }
}

/** A title drawn for the Home & the library it takes the place of */
@Serializable
data class DrawnTitle(
    val id: UUID,
    val library: UUID? = null,
    // The rest only with the "Dynamic" order
    val kind: DynamicKind? = null,
    val about: String? = null,
    val fresh: Long = 0,
    val newSeason: Boolean = false,
    val episodes: List<UUID> = emptyList(),
)

/** The titles on the Home, kept for the next time */
@Serializable
data class DrawnTitles(
    val filters: FeaturedFilters,
    val visit: Int,
    val titles: List<DrawnTitle> = emptyList(),
    // With the "Dynamic" order, to show them when the server does not answer
    val items: List<BaseItemDto> = emptyList(),
)

/** A new draw of the titles */
data class Draw(
    val items: List<BaseItem>,
    val titles: Map<UUID, DrawnTitle> = emptyMap(),
)

/**
 * Those [kept], each place left free taken by a title of the same library, else of any
 *
 * @param places those of before, with the titles which are gone
 */
internal fun filledUp(
    places: List<DrawnTitle>,
    kept: List<BaseItem>,
    new: Draw,
    count: Int,
): Draw {
    val stay = kept.associateBy { it.id }
    val spare = new.items.filter { it.id !in stay }.toMutableList()

    fun take(library: UUID?): BaseItem? =
        (spare.firstOrNull { new.titles[it.id]?.library == library } ?: spare.firstOrNull())?.also { spare.remove(it) }
    val titles = mutableMapOf<UUID, DrawnTitle>()

    fun known(item: BaseItem) = new.titles[item.id] ?: DrawnTitle(item.id)
    val items =
        places
            .mapNotNull { place ->
                val old = stay[place.id]
                val item = old ?: take(place.library)
                item?.also { titles[it.id] = if (old != null) place else known(it) }
            }.toMutableList()
    while (items.size < count) {
        val item = take(null) ?: break
        items.add(item)
        titles[item.id] = known(item)
    }
    return Draw(items.take(count), titles)
}

/** The filters of the current user & the titles they choose, for the Home & for the page which sets them */
@Singleton
class FeaturedTitles
    @Inject
    constructor(
        private val api: ApiClient,
        private val serverRepository: ServerRepository,
        private val keyValueService: KeyValueService,
        private val navDrawerService: NavDrawerService,
        private val filterOptionCache: FilterOptionCache,
    ) {
        @OptIn(ExperimentalCoroutinesApi::class)
        val filters: Flow<FeaturedFilters> =
            serverRepository.current
                .map { current -> current?.let { it.user.id to it.server.id } }
                .distinctUntilChanged()
                .flatMapLatest { ids ->
                    if (ids == null) {
                        flowOf(FeaturedFilters())
                    } else {
                        keyValueService
                            .get(ids.first, key(ids.second), FeaturedFilters())
                            .catch {
                                Timber.w(it, "Cannot read the featured filters")
                                emit(FeaturedFilters())
                            }
                    }
                }.distinctUntilChanged()

        /** Known since the user came in: nothing is asked for them */
        val libraries: Flow<List<Library>> =
            navDrawerService.state.map { it.allLibraries.withFeatured() }.distinctUntilChanged()

        suspend fun save(filters: FeaturedFilters) {
            val current = serverRepository.current.value ?: return
            keyValueService.save(current.user.id, key(current.server.id), filters)
        }

        /** The names of the genres of the server by their ID, empty if it does not answer */
        suspend fun genres(): Map<UUID, String> =
            filterOptionCache
                .getFilterOptionValues(null, GenreFilter)
                .mapNotNull { option -> (option.value as? UUID)?.let { it to option.name } }
                .toMap()

        /**
         * Throws if the server does not answer
         *
         * @param homeLibraries see [featuredRequests]
         */
        suspend fun find(
            filters: FeaturedFilters,
            homeLibraries: List<UUID> = emptyList(),
        ): List<BaseItem> = draw(filters, homeLibraries).items

        /** As [find], knowing the library of each title */
        suspend fun draw(
            filters: FeaturedFilters,
            homeLibraries: List<UUID>,
        ): Draw {
            val libraries =
                navDrawerService.state
                    .first { it.allLibraries.isNotEmpty() }
                    .allLibraries
                    .withFeatured()
            if (filters.order == FeaturedOrder.DYNAMIC) return mix(filters, libraries, homeLibraries)
            val found = ask(filters, libraries, homeLibraries)
            if (found.items.isNotEmpty() || filters.genres.isEmpty()) return found
            // Nothing: maybe the chosen genres are gone. The page of the filters forgets them
            val known = genres().keys
            val left = filters.genres.filterTo(mutableSetOf()) { it in known }
            if (known.isEmpty() || left.size == filters.genres.size) return found
            return ask(filters.copy(genres = left), libraries, homeLibraries)
        }

        /** How many titles of [request] have one of [genres] */
        private suspend fun countOf(
            request: GetItemsRequest,
            genres: Set<UUID>,
        ): Int =
            GetItemsRequestHandler
                .execute(api, request.copy(genreIds = genres.toList(), limit = 0, enableTotalRecordCount = true))
                .content.totalRecordCount

        private val server =
            object : DynamicServer {
                override suspend fun answer(
                    filters: FeaturedFilters,
                    request: GetItemsRequest,
                ) = counted(filters, request)

                override suspend fun items(request: GetItemsRequest) = GetItemsRequestHandler.execute(api, request).content.items

                override suspend fun similar(id: UUID) =
                    api.libraryApi
                        .getSimilarItems(
                            itemId = id,
                            userId = serverRepository.currentUser?.id,
                            limit = SIMILAR_ASKED,
                        ).content.items
            }

        private suspend fun mix(
            filters: FeaturedFilters,
            libraries: List<Library>,
            homeLibraries: List<UUID>,
        ): Draw {
            val found =
                dynamicCandidates(server, filters, libraries, serverRepository.currentUser?.id, homeLibraries)
            val today = LocalDate.now().toEpochDay()
            val chosen =
                dynamicPick(
                    found.candidates,
                    filters.count,
                    filters.distribution,
                    found.totals,
                    shownBefore().resting(found.candidates, today),
                )
            return Draw(
                chosen.map { it.item },
                chosen.associate {
                    it.item.id to
                        DrawnTitle(it.item.id, it.library, it.kind, it.about, it.fresh, it.newSeason, it.episodes)
                },
            )
        }

        /** The titles of [drawn] which may stay: those not watched since, nor their new episodes */
        suspend fun stillGood(drawn: List<DrawnTitle>): List<BaseItem> {
            if (drawn.isEmpty()) return emptyList()
            val now =
                answer(
                    GetItemsRequest(
                        userId = serverRepository.currentUser?.id,
                        ids = drawn.flatMap { listOf(it.id) + it.episodes },
                        fields = dynamicFields,
                    ),
                ).associateBy { it.id }
            return drawn.mapNotNull { title ->
                val item = now[title.id] ?: return@mapNotNull null
                val good =
                    if (title.kind == DynamicKind.FOLLOWED) {
                        title.episodes.any { now[it]?.played == false }
                    } else {
                        !item.started
                    }
                item.takeIf { good && isFeaturable(it, onlyUnwatched = false) }
            }
        }

        private suspend fun shownBefore(): ShownTitles {
            val current = serverRepository.current.value ?: return ShownTitles()
            return try {
                keyValueService.get(current.user.id, shownKey(current.server.id), ShownTitles()).first()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "Cannot read the titles shown")
                ShownTitles()
            }
        }

        suspend fun noteShown(titles: List<DrawnTitle>) {
            val current = serverRepository.current.value ?: return
            val new = shownBefore().shown(titles.map { it.id to it.fresh }, LocalDate.now().toEpochDay())
            keyValueService.save(current.user.id, shownKey(current.server.id), new)
        }

        suspend fun noteOpened(id: UUID) {
            val current = serverRepository.current.value ?: return
            keyValueService.save(current.user.id, shownKey(current.server.id), shownBefore().opened(id))
        }

        /** Those kept from the last time, null before the first one */
        suspend fun drawn(): DrawnTitles? {
            val current = serverRepository.current.value ?: return null
            return try {
                keyValueService.get<DrawnTitles?>(current.user.id, drawnKey(current.server.id), null).first()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "Cannot read the titles of the last time")
                null
            }
        }

        suspend fun keep(titles: DrawnTitles) {
            val current = serverRepository.current.value ?: return
            keyValueService.save(current.user.id, drawnKey(current.server.id), titles)
        }

        private suspend fun ask(
            filters: FeaturedFilters,
            libraries: List<Library>,
            homeLibraries: List<UUID>,
        ): Draw =
            coroutineScope {
                val answers =
                    featuredRequests(filters, libraries, serverRepository.currentUser?.id, homeLibraries = homeLibraries)
                        .map { request -> async { counted(filters, request) } }
                        .awaitAll()
                val items = featuredFromAnswers(answers, filters)
                val of = answers.flatMap { answer -> answer.items.map { it.id to answer.request.parentId } }.toMap()
                Draw(items, items.associate { it.id to DrawnTitle(it.id, of[it.id]) })
            }

        private suspend fun counted(
            filters: FeaturedFilters,
            request: GetItemsRequest,
        ): FeaturedAnswer {
            val count = filters.distribution == FeaturedDistribution.PROPORTIONAL
            val result =
                GetItemsRequestHandler
                    .execute(api, if (count) request.copy(enableTotalRecordCount = true) else request)
                    .content
            val fetched = result.items.map { BaseItem(it, false) }.withQuality(filters, request)
            val items = fetched.withoutGenres(filters.excludedGenres)
            val total =
                when {
                    !count -> {
                        items.size
                    }

                    filters.excludedGenres.isEmpty() -> {
                        result.totalRecordCount
                    }

                    // Those of the genres left out can be counted only without chosen ones
                    filters.genres.isEmpty() -> {
                        maxOf(items.size, result.totalRecordCount - countOf(request, filters.excludedGenres))
                    }

                    // Else as many as in the part which was fetched
                    else -> {
                        if (fetched.isEmpty()) 0 else (result.totalRecordCount.toLong() * items.size / fetched.size).toInt()
                    }
                }
            return FeaturedAnswer(request, items, total)
        }

        /** The same titles in the same order, as they are now, without those just watched */
        suspend fun refresh(
            ids: List<UUID>,
            filters: FeaturedFilters,
        ): List<BaseItem> {
            if (ids.isEmpty()) return emptyList()
            val now =
                answer(
                    GetItemsRequest(
                        userId = serverRepository.currentUser?.id,
                        ids = ids,
                        fields = HomeItemFields,
                    ),
                ).associateBy { it.id }
            return ids.mapNotNull { now[it] }.filter { isFeaturable(it, filters.onlyUnwatched) }
        }

        private suspend fun answer(request: GetItemsRequest): List<BaseItem> =
            GetItemsRequestHandler
                .execute(api, request)
                .content.items
                .map { BaseItem(it, false) }

        private fun key(serverId: UUID) = "featured_$serverId"

        private fun drawnKey(serverId: UUID) = "featured_drawn_$serverId"

        private fun shownKey(serverId: UUID) = "featured_shown_$serverId"
    }
