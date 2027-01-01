@file:UseSerializers(UUIDSerializer::class)

package com.github.damontecres.wholphin.ui.redesign.home

/*
 * Which titles the user wants at the top of the Home. The server filters them, with the same filters
 * as the libraries: one request for each library at most
 */

import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.filter.AudioLanguageFilter
import com.github.damontecres.wholphin.data.filter.CommunityRatingFilter
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.data.filter.GenreFilter
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
import com.github.damontecres.wholphin.data.filter.OfficialRatingFilter
import com.github.damontecres.wholphin.data.filter.PlayedFilter
import com.github.damontecres.wholphin.data.filter.SubtitleLanguageFilter
import com.github.damontecres.wholphin.data.filter.YearFilter
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.services.FilterOptionCache
import com.github.damontecres.wholphin.services.KeyValueService
import com.github.damontecres.wholphin.services.NavDrawerService
import com.github.damontecres.wholphin.services.languageOptions
import com.github.damontecres.wholphin.ui.HomeItemFields
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.imageApi
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.yearApi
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
import kotlin.random.Random

/** How long each title is shown before the next one, in seconds */
internal const val FEATURED_SECONDS = 8

/** They are changed only with the keys */
internal const val FEATURED_NEVER = 0

@Serializable
enum class FeaturedType { ALL, MOVIES, SERIES }

/**
 * The least quality of the films, lowest first, as the labels of the app tell them apart: a film is of
 * a class if it is as wide as [minWidth] or as tall as [minHeight], so that wide screens & 4:3 both
 * count. The names are those saved: HD is now 720p & UHD 4K
 */
@Serializable
enum class FeaturedQuality(
    val minWidth: Int? = null,
    val minHeight: Int? = null,
) {
    ANY,
    SD480(721, 405),
    SD576(961, 545),
    HD(1025, 577),
    FULL_HD(1281, 963),
    QHD(1921, 1081),
    UHD(2561, 1441),
    UHD8K(5121, 4321),
}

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
    /** The server's codes of the languages, any of which a title may have, none for any */
    val audioLanguages: Set<String> = emptySet(),
    val subtitleLanguages: Set<String> = emptySet(),
    /** How long each title stays, [FEATURED_NEVER] not to move on. Only how it looks, see [chosen] */
    val seconds: Int = FEATURED_SECONDS,
    /** The age classifications of the server, any of which a title has, none for any */
    val ratings: Set<String> = emptySet(),
    /** Of the image shown behind the title, not of the video as [quality] */
    val backdrop: BackdropQuality = BackdropQuality.ANY,
    /** How often the random titles change. Only when, see [chosen] */
    val refresh: FeaturedRefresh = FeaturedRefresh.HOURS_4,
) {
    /** What decides which titles: to compare, & to ask for them */
    val chosen: FeaturedFilters
        get() = copy(showReason = false, seconds = FEATURED_SECONDS, refresh = FeaturedRefresh.HOURS_4)

    /** The rows of the Home have what the defaults ask, also for another number of titles */
    val asksServer: Boolean get() = chosen.copy(count = FEATURED_MAX) != FeaturedFilters()
}

/** From a small answer: only what the server cannot leave out */
private const val CHECKED_HERE = 30
private const val SIMILAR_ASKED = 12

/** From a library in random order, so that some of them were not shown yet */
private const val RANDOM_POOL = 100

/** From a library, when some are to be left out for their image */
private const val BACKDROP_CANDIDATES = 60

private val filmsAndSeries = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES)

private val FeaturedType.kinds: List<BaseItemKind>
    get() =
        when (this) {
            FeaturedType.ALL -> filmsAndSeries
            FeaturedType.MOVIES -> listOf(BaseItemKind.MOVIE)
            FeaturedType.SERIES -> listOf(BaseItemKind.SERIES)
        }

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
    val wanted = filters.type.kinds
    val chosen =
        libraries
            .filter { it.itemId in filters.libraries }
            .ifEmpty { homeLibraries.mapNotNull { id -> libraries.find { it.itemId == id } } }
    val proportional = filters.distribution == FeaturedDistribution.PROPORTIONAL

    fun request(
        parentId: UUID?,
        kinds: List<BaseItemKind>,
    ): GetItemsRequest {
        // The server cannot leave genres out: some more are asked for, see [withoutGenres]
        val more = filters.excludedGenres.isNotEmpty()
        return filters
            .itemsFilter(thisYear)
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
                    fields = HomeItemFields + ItemFields.DATE_CREATED,
                    limit =
                        when {
                            filters.backdrop != BackdropQuality.ANY -> maxOf(BACKDROP_CANDIDATES, filters.count * 3)
                            more -> maxOf(CHECKED_HERE, filters.count * 3)
                            else -> filters.count
                        },
                ),
                overwriteIncludeTypes = false,
            )
    }

    // Series have no quality. The server cannot ask for "as wide or as tall": films twice, on their own
    fun requests(
        parentId: UUID?,
        kinds: List<BaseItemKind>,
    ): List<GetItemsRequest> {
        if (filters.quality == FeaturedQuality.ANY || BaseItemKind.MOVIE !in kinds) {
            return listOf(request(parentId, kinds))
        }
        val films = request(parentId, listOf(BaseItemKind.MOVIE))
        val others = kinds - BaseItemKind.MOVIE
        return listOfNotNull(others.takeIf { it.isNotEmpty() }?.let { request(parentId, it) }) +
            films.copy(minWidth = filters.quality.minWidth) +
            films.copy(minHeight = filters.quality.minHeight)
    }

    // One for each library, unless they are all one
    val each = chosen.ifEmpty { if (filters.distribution == FeaturedDistribution.NONE) emptyList() else libraries }
    if (each.isNotEmpty()) {
        return each.flatMap { library ->
            val kinds = wanted.filter { library.onlyKind == null || library.onlyKind == it }
            if (kinds.isEmpty()) emptyList() else requests(library.itemId, kinds)
        }
    }
    return requests(null, wanted)
}

private fun FeaturedFilters.itemsFilter(thisYear: Int): GetItemsFilter {
    fun <T> GetItemsFilter.with(
        by: ItemFilterBy<T>,
        value: T?,
    ) = by.set(value, this)
    return GetItemsFilter()
        .with(GenreFilter, genres.toList().takeIf { it.isNotEmpty() })
        .with(CommunityRatingFilter, minRating)
        .with(OfficialRatingFilter, ratings.sorted().takeIf { it.isNotEmpty() })
        .with(PlayedFilter, false.takeIf { onlyUnwatched })
        .with(AudioLanguageFilter, audioLanguages.sorted().takeIf { it.isNotEmpty() })
        .with(SubtitleLanguageFilter, subtitleLanguages.sorted().takeIf { it.isNotEmpty() })
        // What is about to come out has next year's date
        .with(YearFilter, fromYear?.let { (it..maxOf(it, thisYear + 1)).toList() })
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
    /** The same one gives the same order, also without some of the titles */
    seed: Long = Random.nextLong(),
    /** When each title was last shown: the lowest come first */
    shown: Map<UUID, Long> = emptyMap(),
): List<BaseItem> {
    fun List<FeaturedAnswer>.titles(): List<BaseItem> {
        val items =
            flatMap { it.items }
                .distinctBy { it.id }
                .filter { isFeaturable(it, filters.onlyUnwatched) }
        val sorted =
            when {
                size < 2 -> items
                filters.order == FeaturedOrder.RECENT -> items.sortedByDescending { it.data.dateCreated }
                filters.order == FeaturedOrder.RATING -> items.sortedByDescending { it.data.communityRating ?: 0f }
                else -> items.sortedBy { Random(seed + it.id.leastSignificantBits).nextInt() }
            }
        return if (shown.isEmpty()) sorted else sorted.sortedBy { shown[it.id] ?: 0L }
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
    /** Those of the "Recently added" rows then, to draw again without the Home */
    val homeLibraries: List<UUID> = emptyList(),
    /** When they last changed, but for one watched which leaves its place */
    val changedAt: Long = 0,
)

/** Titles drawn because the user asked, [number] one more each time */
data class Redrawn(
    val number: Int,
    val titles: FilteredTitles,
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

/**
 * Up to [count] titles: those not to [avoid] first, the others only for the places left
 *
 * @param pick from those to avoid, or from the others
 */
private fun <T> avoiding(
    avoid: Set<UUID>,
    count: Int,
    pick: (avoided: Boolean, places: Int) -> List<T>,
): List<T> {
    val first = pick(false, count)
    return if (avoid.isEmpty() || first.size >= count) first else first + pick(true, count - first.size)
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
                            // A genre saved both as wanted & as left out is left out
                            .map { it.copy(genres = it.genres - it.excludedGenres) }
                    }
                }.distinctUntilChanged()

        /** Known since the user came in: nothing is asked for them */
        val libraries: Flow<List<Library>> =
            navDrawerService.state.map { it.allLibraries.withFeatured() }.distinctUntilChanged()

        private val _redrawn = MutableStateFlow<Redrawn?>(null)

        /** The last ones the user asked for, see [redraw] */
        val redrawn: StateFlow<Redrawn?> = _redrawn

        /**
         * New titles at once, those shown longest ago or never first. Kept as those of any draw.
         * Throws if the server does not answer, & those of before stay
         */
        suspend fun redraw(
            filters: FeaturedFilters,
            visit: Int,
        ) {
            val before = drawn()
            val homeLibraries = before?.homeLibraries.orEmpty()
            val draw = draw(filters, homeLibraries, before)
            val dynamic = filters.order == FeaturedOrder.DYNAMIC
            val drawn = draw.items.map { draw.titles[it.id] ?: DrawnTitle(it.id) }
            val items = if (dynamic) draw.items.map { it.data } else emptyList()
            val now = System.currentTimeMillis()
            keep(DrawnTitles(filters, visit, drawn, items, homeLibraries, now))
            noteShown(drawn, now)
            val reasons = if (dynamic) drawn.associateBy { it.id } else emptyMap()
            val titles = FilteredTitles(filters, draw.items, reasons, now)
            _redrawn.value = Redrawn((_redrawn.value?.number ?: 0) + 1, titles)
        }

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
         * The languages of the chosen libraries, as the filters of the libraries offer them, empty if
         * the server does not answer
         */
        suspend fun languages(
            filter: ItemFilterBy<List<String>>,
            chosen: Set<UUID>,
            type: FeaturedType,
        ): List<FilterValueOption> {
            val parents: Collection<UUID?> = chosen.ifEmpty { setOf(null) }
            val codes =
                parents.flatMap { parent ->
                    filterOptionCache
                        .getFilterOptionValues(parent, filter, type.kinds)
                        .flatMap { option -> (option.value as? List<*>).orEmpty().filterIsInstance<String>() }
                }
            return languageOptions(codes.distinct())
        }

        /**
         * The age classifications of the chosen libraries & type, as the filters of the libraries
         * offer them, empty if the server does not answer
         */
        suspend fun ratings(
            chosen: Set<UUID>,
            type: FeaturedType,
        ): List<String> {
            val parents: Collection<UUID?> = chosen.ifEmpty { setOf(null) }
            return parents
                .flatMap { filterOptionCache.getFilterOptionValues(it, OfficialRatingFilter, type.kinds, ratingsOfKinds = true) }
                .distinctBy { it.name }
                .sortedWith(compareBy({ it.value as? Int ?: 0 }, { it.name }))
                .map { it.name }
        }

        private suspend fun backdropSizes(): BackdropSizes {
            val current = serverRepository.current.value ?: return BackdropSizes()
            return try {
                keyValueService.get(current.user.id, sizesKey(current.server.id), BackdropSizes()).first()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "Cannot read the sizes of the images")
                BackdropSizes()
            }
        }

        /** What [pick] chooses, without the images too small for [filters], see [wideBackdrops] */
        private suspend fun withBackdrops(
            filters: FeaturedFilters,
            pick: (rejected: Set<UUID>) -> List<BaseItem>,
        ): List<BaseItem> {
            val minWidth = filters.backdrop.minWidth ?: return pick(emptySet())
            return wideBackdrops(
                minWidth = minWidth,
                known = backdropSizes(),
                images = { api.imageApi.getItemImageInfos(it).content },
                keep = { new ->
                    serverRepository.current.value?.let {
                        keyValueService.save(it.user.id, sizesKey(it.server.id), backdropSizes().with(new))
                    }
                },
                pick = pick,
            )
        }

        /** [items] without those whose image is now too small */
        suspend fun stillWide(
            items: List<BaseItem>,
            filters: FeaturedFilters,
        ): List<BaseItem> = withBackdrops(filters) { rejected -> items.filter { it.id !in rejected } }

        /**
         * Throws if the server does not answer
         *
         * @param homeLibraries see [featuredRequests]
         */
        suspend fun find(
            filters: FeaturedFilters,
            homeLibraries: List<UUID> = emptyList(),
        ): List<BaseItem> = draw(filters, homeLibraries).items

        /**
         * As [find], knowing the library of each title. In random order those never shown come first,
         * then those shown longest ago
         *
         * @param before those on the Home now
         */
        suspend fun draw(
            filters: FeaturedFilters,
            homeLibraries: List<UUID>,
            before: DrawnTitles? = null,
        ): Draw {
            val libraries =
                navDrawerService.state
                    .first { it.allLibraries.isNotEmpty() }
                    .allLibraries
                    .withFeatured()
            val random = filters.order == FeaturedOrder.RANDOM || filters.order == FeaturedOrder.DYNAMIC
            val shown = if (random) lastShown(before ?: drawn()) else emptyMap()
            if (filters.order == FeaturedOrder.DYNAMIC) return mix(filters, libraries, homeLibraries, shown)
            val found = ask(filters, libraries, homeLibraries, shown)
            if (found.items.isNotEmpty() || filters.genres.isEmpty()) return found
            // Nothing: maybe the chosen genres are gone. The page of the filters forgets them
            val known = genres().keys
            val left = filters.genres.filterTo(mutableSetOf()) { it in known }
            if (known.isEmpty() || left.size == filters.genres.size) return found
            return ask(filters.copy(genres = left), libraries, homeLibraries, shown)
        }

        /** How many titles [request] has, with [genres] in place of its own */
        private suspend fun total(
            request: GetItemsRequest,
            genres: Collection<UUID>?,
        ): Int =
            GetItemsRequestHandler
                .execute(
                    api,
                    request.copy(genreIds = genres?.takeIf { it.isNotEmpty() }?.toList(), limit = 0, enableTotalRecordCount = true),
                ).content.totalRecordCount

        /** As [total], without the films already counted by the request for their width */
        private suspend fun own(
            filters: FeaturedFilters,
            request: GetItemsRequest,
            genres: Collection<UUID>?,
        ): Int {
            val all = total(request, genres)
            if (request.minHeight == null) return all
            return all - total(request.copy(minWidth = filters.quality.minWidth), genres)
        }

        /**
         * Exactly how many titles [request] has: the server cannot leave genres out, but those with a
         * chosen or a left out one, less those with a left out one, are the same
         */
        private suspend fun exact(
            filters: FeaturedFilters,
            request: GetItemsRequest,
        ): Int {
            val excluded = filters.excludedGenres
            if (excluded.isEmpty()) return own(filters, request, request.genreIds)
            val either = if (filters.genres.isEmpty()) null else filters.genres + excluded
            return maxOf(0, own(filters, request, either) - own(filters, request, excluded))
        }

        /** How many titles have what [filters] ask. Throws if the server does not answer */
        suspend fun count(filters: FeaturedFilters): Int =
            coroutineScope {
                val libraries =
                    navDrawerService.state
                        .first { it.allLibraries.isNotEmpty() }
                        .allLibraries
                        .withFeatured()
                val all = filters.copy(distribution = FeaturedDistribution.NONE, order = FeaturedOrder.RECENT)
                featuredRequests(all, libraries, serverRepository.currentUser?.id)
                    .map { request -> async { exact(filters, request) } }
                    .awaitAll()
                    .sum()
            }

        /** The years with titles in the chosen libraries. Throws if the server does not answer */
        suspend fun years(
            chosen: Set<UUID>,
            type: FeaturedType,
        ): Set<Int> =
            coroutineScope {
                val kinds = type.kinds
                val libraries =
                    navDrawerService.state
                        .first { it.allLibraries.isNotEmpty() }
                        .allLibraries
                        .withFeatured()
                libraries
                    .filter { it.itemId in chosen }
                    .map { it.itemId }
                    .ifEmpty { libraries.map { it.itemId } }
                    .map { id ->
                        async {
                            api.yearApi
                                .getYears(
                                    parentId = id,
                                    userId = serverRepository.currentUser?.id,
                                    includeItemTypes = kinds,
                                    recursive = true,
                                ).content.items
                                .mapNotNull { it.name?.toIntOrNull() }
                        }
                    }.awaitAll()
                    .flatten()
                    .toSet()
            }

        /** The qualities of the films of the chosen libraries. Throws if the server does not answer */
        suspend fun qualities(chosen: Set<UUID>): List<FeaturedQuality> =
            coroutineScope {
                val atLeast =
                    FeaturedQuality.entries
                        .filter { it != FeaturedQuality.ANY }
                        .map { quality ->
                            async {
                                count(
                                    FeaturedFilters(
                                        libraries = chosen,
                                        type = FeaturedType.MOVIES,
                                        quality = quality,
                                        onlyUnwatched = false,
                                    ),
                                )
                            }
                        }.awaitAll()
                // Those which have films of their own, not only of the higher ones
                FeaturedQuality.entries
                    .filter { it != FeaturedQuality.ANY }
                    .filterIndexed { index, _ -> atLeast[index] > (atLeast.getOrNull(index + 1) ?: 0) }
            }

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
            shown: Map<UUID, Long>,
        ): Draw {
            val found =
                dynamicCandidates(
                    server,
                    filters,
                    libraries,
                    serverRepository.currentUser?.id,
                    homeLibraries,
                    lastAbout = shownBefore().about,
                )
            val candidates = inRotation(found.candidates, shown, filters.count)
            var chosen = emptyList<Candidate>()
            val items =
                withBackdrops(filters) { rejected ->
                    chosen =
                        dynamicPick(
                            candidates.filter { it.item.id !in rejected },
                            filters.count,
                            filters.distribution,
                            found.totals,
                        )
                    chosen.map { it.item }
                }
            return Draw(
                items,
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

        /** Those [before] on the Home count as shown, also if nothing else says so */
        private suspend fun lastShown(before: DrawnTitles?): Map<UUID, Long> =
            before?.titles.orEmpty().associate { it.id to maxOf(before?.changedAt ?: 0, 1) } + shownBefore().titles

        suspend fun noteShown(
            titles: List<DrawnTitle>,
            at: Long = System.currentTimeMillis(),
        ) {
            val current = serverRepository.current.value ?: return
            keyValueService.save(current.user.id, shownKey(current.server.id), shownBefore().shown(titles, at))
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
            shown: Map<UUID, Long>,
        ): Draw =
            coroutineScope {
                val random = filters.order == FeaturedOrder.RANDOM
                val answers =
                    featuredRequests(filters, libraries, serverRepository.currentUser?.id, homeLibraries = homeLibraries)
                        .map { if (random) it.copy(limit = maxOf(it.limit ?: 0, RANDOM_POOL)) else it }
                        .map { request -> async { counted(filters, request) } }
                        .awaitAll()
                val seed = Random.nextLong()
                val items =
                    withBackdrops(filters) { rejected ->
                        avoiding(shown.keys, filters.count) { avoided, places ->
                            featuredFromAnswers(
                                answers.map { answer ->
                                    answer.copy(items = answer.items.filter { it.id !in rejected && (it.id in shown) == avoided })
                                },
                                filters.copy(count = places),
                                seed,
                                shown,
                            )
                        }
                    }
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
            val items = result.items.map { BaseItem(it, false) }.withoutGenres(filters.excludedGenres)
            val total =
                when {
                    !count -> items.size

                    // The films of both requests are counted once
                    filters.excludedGenres.isEmpty() && request.minHeight == null -> result.totalRecordCount

                    else -> maxOf(0, exact(filters, request))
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

        private fun shownKey(serverId: UUID) = "featured_seen_$serverId"

        private fun sizesKey(serverId: UUID) = "featured_backdrops_$serverId"
    }
