package com.github.damontecres.wholphin.ui.redesign.home

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.github.damontecres.wholphin.data.CurrentUser
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.data.filter.GenreFilter
import com.github.damontecres.wholphin.data.filter.OfficialRatingFilter
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.services.FilterOptionCache
import com.github.damontecres.wholphin.services.KeyValueService
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.services.NavDrawerService
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.ui.util.StreamFormatting
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.WholphinDispatchers
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.api.client.extensions.imageApi
import org.jellyfin.sdk.api.operations.ImageApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ImageInfo
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.NameGuidPair
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID

/** What the filters of the featured titles ask the server. Only made up data */
@OptIn(ExperimentalCoroutinesApi::class)
@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class FeaturedFiltersTest {
    private fun uuid(name: String): UUID = UUID.nameUUIDFromBytes(name.toByteArray())

    private fun library(
        name: String,
        type: CollectionType,
        recordings: Boolean = false,
    ) = Library(uuid(name), name, BaseItemKind.COLLECTION_FOLDER, type, recordings)

    private val films = library("Film", CollectionType.MOVIES)
    private val series = library("Serie", CollectionType.TVSHOWS)
    private val mixed = library("Mista", CollectionType.UNKNOWN)

    private fun title(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
        added: Int = 1,
        rating: Float? = null,
        width: Int? = null,
    ) = BaseItemDto(
        id = uuid(name),
        type = type,
        name = name,
        backdropImageTags = listOf("tag"),
        dateCreated = LocalDateTime.of(2026, 1, added, 0, 0),
        communityRating = rating,
        width = width,
    )

    private fun ask(
        filters: FeaturedFilters,
        libraries: List<Library> = listOf(films, series),
    ) = featuredRequests(filters, libraries, null, thisYear = 2026)

    @Test
    fun showingTheReasonAsksForNothing() {
        assertFalse(FeaturedFilters().showReason)
        assertFalse(FeaturedFilters(showReason = true).asksServer)
        val dynamic = FeaturedFilters(order = FeaturedOrder.DYNAMIC)
        assertEquals(dynamic, dynamic.copy(showReason = true).chosen)
    }

    @Test
    fun theDefaultsAreTheTitlesOfAlways() {
        assertFalse(FeaturedFilters().asksServer)
        // The rows have enough for another number
        assertFalse(FeaturedFilters(count = 10).asksServer)
        assertTrue(FeaturedFilters(minRating = 7).asksServer)
        assertTrue(FeaturedFilters(onlyUnwatched = false).asksServer)
        assertTrue(FeaturedFilters(order = FeaturedOrder.RANDOM).asksServer)
    }

    @Test
    fun oneRequestForAllTheLibraries() {
        val genre = uuid("Fantascienza")
        val request =
            ask(
                FeaturedFilters(
                    minRating = 7,
                    genres = setOf(genre),
                    fromYear = 2024,
                    order = FeaturedOrder.RATING,
                    count = 8,
                    distribution = FeaturedDistribution.NONE,
                ),
            ).single()
        assertNull(request.parentId)
        assertEquals(listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES), request.includeItemTypes?.toList())
        assertEquals(7.0, request.minCommunityRating)
        assertEquals(listOf(genre), request.genreIds?.toList())
        assertEquals(listOf(2024, 2025, 2026, 2027), request.years?.toList())
        assertEquals(false, request.isPlayed)
        assertEquals(listOf(ItemSortBy.COMMUNITY_RATING), request.sortBy?.toList())
        assertEquals(listOf(ImageType.BACKDROP), request.imageTypes?.toList())
        assertEquals(8, request.limit)
        assertNull(ask(FeaturedFilters(onlyUnwatched = false)).first().isPlayed)
    }

    @Test
    fun oneRequestForEachChosenLibraryAndNoneForThoseGone() {
        val filters = FeaturedFilters(libraries = setOf(films.itemId, series.itemId, uuid("Tolta")))
        assertEquals(
            listOf(films.itemId to listOf(BaseItemKind.MOVIE), series.itemId to listOf(BaseItemKind.SERIES)),
            ask(filters).map { it.parentId to it.includeItemTypes?.toList() },
        )
        assertEquals(listOf(series.itemId), ask(filters.copy(type = FeaturedType.SERIES)).map { it.parentId })
        // All of those chosen are gone: as if none had been
        val gone = FeaturedFilters(libraries = setOf(uuid("Tolta")))
        assertNull(ask(gone.copy(distribution = FeaturedDistribution.NONE)).single().parentId)
        assertEquals(listOf(films.itemId, series.itemId), ask(gone).map { it.parentId })
    }

    @Test
    fun theLibrariesOfTheHomeWhenNoneIsChosen() {
        fun parents(
            filters: FeaturedFilters,
            home: List<UUID>,
        ) = featuredRequests(filters, listOf(films, series, mixed), null, homeLibraries = home).map { it.parentId }
        val home = listOf(mixed.itemId, uuid("Musica"), films.itemId)
        listOf(FeaturedOrder.RATING, FeaturedOrder.RANDOM).forEach {
            assertEquals(listOf(mixed.itemId, films.itemId), parents(FeaturedFilters(order = it), home))
        }
        assertEquals(listOf(series.itemId), parents(FeaturedFilters(libraries = setOf(series.itemId)), home))
        assertEquals(listOf(films.itemId, series.itemId, mixed.itemId), parents(FeaturedFilters(), emptyList()))
    }

    @Test
    fun filtersSavedBeforeTheNewChoicesStayAsTheyWere() {
        val saved = Json.decodeFromString<FeaturedFilters>("""{"minRating":7,"order":"RANDOM","count":4}""")
        assertEquals(FeaturedFilters(minRating = 7, order = FeaturedOrder.RANDOM, count = 4), saved)
        assertEquals(FeaturedDistribution.BALANCED, saved.distribution)
        // HD is now 720p & UHD 4K
        assertEquals(1025, Json.decodeFromString<FeaturedFilters>("""{"quality":"HD"}""").quality.minWidth)
        assertEquals(2561, Json.decodeFromString<FeaturedFilters>("""{"quality":"UHD"}""").quality.minWidth)
    }

    @Test
    fun theQualityIsForFilmsOnly() {
        // The server cannot ask for "as wide or as tall": the films twice, the series as they are
        val asked = ask(FeaturedFilters(quality = FeaturedQuality.UHD))
        assertEquals(
            listOf(Triple(films.itemId, 2561, null), Triple(films.itemId, null, 1441), Triple(series.itemId, null, null)),
            asked.map { Triple(it.parentId, it.minWidth, it.minHeight) },
        )
        // Both kinds in one library are asked apart
        val both = ask(FeaturedFilters(quality = FeaturedQuality.HD, libraries = setOf(mixed.itemId)), listOf(mixed))
        assertEquals(
            listOf(listOf(BaseItemKind.SERIES), listOf(BaseItemKind.MOVIE), listOf(BaseItemKind.MOVIE)),
            both.map { it.includeItemTypes?.toList() },
        )
    }

    @Test
    fun theQualitiesAreThoseOfTheLabels() {
        fun of(
            width: Int,
            height: Int,
        ) = FeaturedQuality.entries.last {
            it == FeaturedQuality.ANY || width >= it.minWidth!! || height >= it.minHeight!!
        }
        // Wide screens & 4:3, as the labels say
        listOf(1920 to 800, 1440 to 1080, 3840 to 1600, 1280 to 544, 720 to 480, 720 to 576, 7680 to 3200).forEach {
            val label = StreamFormatting.resolutionString(it.first, it.second, false)
            val quality = of(it.first, it.second)
            val name =
                when (quality) {
                    FeaturedQuality.UHD8K -> "8K"
                    FeaturedQuality.UHD -> "4K"
                    FeaturedQuality.QHD -> "1440p"
                    FeaturedQuality.FULL_HD -> "1080p"
                    FeaturedQuality.HD -> "720p"
                    FeaturedQuality.SD576 -> "576p"
                    FeaturedQuality.SD480 -> if (label.startsWith("540")) "540p" else "480p"
                    FeaturedQuality.ANY -> ""
                }
            assertEquals("$it", label.removeSuffix("p"), name.removeSuffix("p"))
        }
    }

    /** Films of the given sizes, counted as the server does */
    private fun sizes(vararg sizes: Pair<Int, Int>) {
        coEvery { GetItemsRequestHandler.execute(any(), any()) } answers {
            val request = secondArg<GetItemsRequest>()
            val found =
                sizes.count { (width, height) ->
                    (request.minWidth == null || width >= request.minWidth!!) &&
                        (request.minHeight == null || height >= request.minHeight!!)
                }
            Response(
                BaseItemDtoQueryResult(
                    emptyList(),
                    if (request.parentId in
                        listOf(null, films.itemId)
                    ) {
                        found
                    } else {
                        0
                    },
                    0,
                ),
                200,
                emptyMap(),
            )
        }
    }

    @Test
    fun onlyTheQualitiesThereAre() =
        runBlocking {
            sizes(720 to 480, 1920 to 800, 1440 to 1080)
            assertEquals(listOf(FeaturedQuality.SD480, FeaturedQuality.FULL_HD), titles().qualities(emptySet()))
            sizes(3840 to 1600, 1280 to 720)
            assertEquals(listOf(FeaturedQuality.HD, FeaturedQuality.UHD), titles().qualities(emptySet()))
            // Another library, without films
            assertTrue(titles().qualities(setOf(series.itemId)).isEmpty())
        }

    @Test
    fun aFilmWideAndTallEnoughIsCountedOnce() =
        runBlocking {
            sizes(3840 to 2160, 3840 to 1600, 1440 to 1080)
            assertEquals(3, titles().count(FeaturedFilters(type = FeaturedType.MOVIES, quality = FeaturedQuality.FULL_HD)))
            assertEquals(2, titles().count(FeaturedFilters(type = FeaturedType.MOVIES, quality = FeaturedQuality.UHD)))
        }

    /** The server cannot leave genres out: those with a chosen or left out one, less those left out */
    @Test
    fun theCountWithGenresIsExact() =
        runBlocking {
            val action = uuid("Azione")
            val horror = uuid("Horror")
            val titles = List(10) { setOf(action) } + List(3) { setOf(action, horror) } + List(5) { setOf(horror) } + List(7) { emptySet() }
            coEvery { GetItemsRequestHandler.execute(any(), any()) } answers {
                val request = secondArg<GetItemsRequest>()
                asked += request
                val asked = request.genreIds.orEmpty()
                val found = titles.count { of -> asked.isEmpty() || of.any { it in asked } }
                Response(BaseItemDtoQueryResult(emptyList(), found, 0), 200, emptyMap())
            }
            val one = FeaturedFilters(libraries = setOf(films.itemId))
            assertEquals(10, titles().count(one.copy(genres = setOf(action), excludedGenres = setOf(horror))))
            assertEquals(17, titles().count(one.copy(excludedGenres = setOf(horror))))
            assertEquals(13, titles().count(one.copy(genres = setOf(action))))
            assertTrue(asked.all { it.limit == 0 })
        }

    @Test
    fun onlyLibrariesOfFilmsAndSeries() {
        val all =
            listOf(
                films,
                series,
                mixed,
                library("Musica", CollectionType.MUSIC),
                library("Registrazioni", CollectionType.TVSHOWS, recordings = true),
            )
        assertEquals(listOf(films, series, mixed), all.withFeatured())
    }

    @Test
    fun theAnswersBecomeOneList() {
        val first = listOf(title("A", added = 5, rating = 6f), title("B", added = 1, rating = 9f)).map { BaseItem(it, false) }
        val second =
            listOf(title("C", BaseItemKind.SERIES, added = 3, rating = 8f), title("A", added = 5), title("Puntata", BaseItemKind.EPISODE))
                .map { BaseItem(it, false) }

        fun names(filters: FeaturedFilters) =
            featuredFromAnswers(
                listOf(first, second).map { FeaturedAnswer(GetItemsRequest(), it) },
                filters.copy(distribution = FeaturedDistribution.NONE),
            ).map { it.name }
        assertEquals(listOf("A", "C", "B"), names(FeaturedFilters()))
        assertEquals(listOf("B", "C", "A"), names(FeaturedFilters(order = FeaturedOrder.RATING)))
        assertEquals(setOf("A", "B", "C"), names(FeaturedFilters(order = FeaturedOrder.RANDOM)).toSet())
        assertEquals(2, names(FeaturedFilters(count = 2)).size)
    }

    @Test
    fun theyAreKeptAsTheyWere() {
        val filters =
            FeaturedFilters(
                libraries = setOf(films.itemId),
                type = FeaturedType.MOVIES,
                minRating = 8,
                quality = FeaturedQuality.UHD,
                genres = setOf(uuid("Giallo")),
                fromYear = 2000,
                onlyUnwatched = false,
                order = FeaturedOrder.RANDOM,
                count = 3,
            )
        assertEquals(filters, Json.decodeFromString<FeaturedFilters>(Json.encodeToString(filters)))
    }

    // The requests as they go out

    private val asked = mutableListOf<GetItemsRequest>()
    private var answer: (GetItemsRequest) -> List<BaseItemDto> = { emptyList() }
    private val genres = mockk<FilterOptionCache>()

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        WholphinDispatchers.IO = UnconfinedTestDispatcher()
        mockkObject(GetItemsRequestHandler)
        coEvery { GetItemsRequestHandler.execute(any(), any()) } answers {
            val request = secondArg<GetItemsRequest>()
            asked += request
            val items = answer(request)
            Response(BaseItemDtoQueryResult(items, items.size, 0), 200, emptyMap())
        }
        coEvery { genres.getFilterOptionValues(null, GenreFilter) } returns listOf(FilterValueOption("Giallo", uuid("Giallo")))
    }

    @After
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
        WholphinDispatchers.IO = Dispatchers.IO
    }

    /** The rows of a new load of the Home */
    private fun load(): List<HomeRowLoadingState> = ArrayList()

    /** What the app keeps, only in memory */
    private val store =
        object : DataStore<Preferences> {
            override val data = MutableStateFlow(emptyPreferences())

            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                transform(data.value).also { data.value = it }
        }

    private fun viewModel() = FeaturedViewModel(mockk(), mockk(relaxed = true), titles(), FeaturedVisits(KeyValueService(store)))

    private fun titles(api: ApiClient = mockk(relaxed = true)): FeaturedTitles {
        val server =
            mockk<ServerRepository>(relaxed = true) {
                every { current } returns
                    MutableStateFlow<CurrentUser?>(
                        mockk {
                            every { user.id } returns uuid("utente")
                            every { server.id } returns uuid("server")
                        },
                    )
                every { currentUser } returns null
            }
        val drawer =
            mockk<NavDrawerService> {
                every { state } returns MutableStateFlow(NavDrawerItemState(allLibraries = listOf(films, series)))
            }
        return FeaturedTitles(api, server, KeyValueService(store), drawer, genres)
    }

    @Test
    fun aGenreWhichIsGoneIsIgnored() =
        runBlocking {
            answer = { if (uuid("Tolto") in it.genreIds.orEmpty()) emptyList() else listOf(title("A")) }
            val found = titles().find(FeaturedFilters(genres = setOf(uuid("Tolto"))))
            assertEquals(listOf("A"), found.map { it.name })
            // One which exists is what the user wants, also with nothing in it
            asked.clear()
            answer = { emptyList() }
            assertTrue(titles().find(FeaturedFilters(genres = setOf(uuid("Giallo")))).isEmpty())
            // One for each library
            assertEquals(2, asked.size)
        }

    @Test
    fun randomTitlesStayUntilAnotherVisit() {
        val filters = FeaturedFilters(order = FeaturedOrder.RANDOM, distribution = FeaturedDistribution.NONE, count = 3)
        val pool = listOf("A", "B", "C", "D", "E").map { title(it) }
        val seen = mutableSetOf<UUID>()
        answer = { request ->
            val ids = request.ids
            pool
                .filter { it.id !in seen }
                .let { left -> if (ids == null) left.shuffled().take(request.limit!!) else left.filter { it.id in ids }.reversed() }
        }

        fun home() = viewModel()

        fun FeaturedViewModel.shown() = filtered.value!!.items.map { it.id }
        val home = home()
        val rows = load()
        home.loadFiltered(filters, rows)
        val first = home.shown()
        assertEquals(3, first.size)

        // Looked at again without a new load: nothing is asked
        home.loadFiltered(filters, rows)
        assertEquals(1, asked.size)

        // Back from a film just watched: the others stay where they were & one takes its place
        seen += first[1]
        home.loadFiltered(filters, load())
        val after = home.shown()
        assertEquals(listOf(first[0], first[2]), listOf(after[0], after[2]))
        assertEquals(3, after.distinct().size)
        assertFalse(first[1] in after)

        // Also after the app was closed
        asked.clear()
        val again = home()
        again.loadFiltered(filters, load())
        assertEquals(after, again.shown())
        assertEquals(1, asked.size)

        // The app opened again, with titles which change each time: a new draw
        again.loadFiltered(filters, load(), visit = 1, refresh = FeaturedRefresh.OPENING)
        assertEquals(listOf(ItemSortBy.RANDOM), asked.last().sortBy?.toList())
    }

    @Test
    fun theDurationAsksForNothing() {
        assertEquals(8, Json.decodeFromString<FeaturedFilters>("{}").seconds)
        assertEquals(8, Json.decodeFromString<FeaturedFilters>("""{"minRating":7}""").seconds)
        val changed = FeaturedFilters(order = FeaturedOrder.RANDOM, seconds = 20)
        assertEquals(FeaturedFilters(order = FeaturedOrder.RANDOM), changed.chosen)
        assertFalse(FeaturedFilters(seconds = FEATURED_NEVER).asksServer)
        assertEquals(changed, Json.decodeFromString<FeaturedFilters>(Json.encodeToString(changed)))
    }

    /** [names] on the server, which gives them in any order */
    private fun pool(vararg names: String) {
        val all = names.map { title(it) }
        answer = { request ->
            val ids = request.ids
            if (ids == null) all.shuffled().take(request.limit!!) else all.filter { it.id in ids }
        }
    }

    @Test
    fun newTitlesLeaveThoseShownWhenThereAreOthers() =
        runBlocking {
            val filters = FeaturedFilters(order = FeaturedOrder.RANDOM, distribution = FeaturedDistribution.NONE, count = 3)
            pool("A", "B", "C", "D", "E", "F", "G", "H")
            val home = viewModel()
            home.loadFiltered(filters, load())
            val first =
                home.filtered.value!!
                    .items
                    .map { it.id }
            val titles = titles()
            titles.redraw(filters, 0)
            val new =
                titles.redrawn.value!!
                    .titles.items
                    .map { it.id }
            assertEquals(3, new.size)
            assertTrue(new.none { it in first })
            // Kept, also for the next start of the app
            val again = viewModel()
            again.loadFiltered(filters, load())
            assertEquals(
                new,
                again.filtered.value!!
                    .items
                    .map { it.id },
            )
        }

    @Test
    fun withFewTitlesThoseShownComeBackAfterTheOthers() =
        runBlocking {
            val filters = FeaturedFilters(order = FeaturedOrder.RANDOM, distribution = FeaturedDistribution.NONE, count = 3)
            pool("A", "B", "C", "D")
            val titles = titles()
            titles.redraw(filters, 0)
            val first =
                titles.redrawn.value!!
                    .titles.items
                    .map { it.id }
            titles.redraw(filters, 0)
            val new =
                titles.redrawn.value!!
                    .titles.items
                    .map { it.id }
            assertEquals(3, new.distinct().size)
            // The only other one is there, first
            assertFalse(new.first() in first)
            assertEquals(2, titles.redrawn.value!!.number)
        }

    @Test
    fun newDynamicTitlesLeaveThoseShown() =
        runBlocking {
            val filters = FeaturedFilters(order = FeaturedOrder.DYNAMIC, distribution = FeaturedDistribution.NONE, count = 2)
            val all = listOf("A", "B", "C", "D").map { title(it) }
            answer = { request -> if (request.includeItemTypes?.size == 2 && request.ids == null) all else emptyList() }
            val titles = titles()
            titles.redraw(filters, 0)
            val first =
                titles.redrawn.value!!
                    .titles.items
                    .map { it.id }
            titles.redraw(filters, 0)
            val new =
                titles.redrawn.value!!
                    .titles.items
            assertEquals(2, new.size)
            assertTrue(new.none { it.id in first })
            assertEquals(
                2,
                titles.redrawn.value!!
                    .titles.reasons.size,
            )
        }

    @Test
    fun withoutTheServerTheTitlesOfBeforeStay() =
        runBlocking {
            val filters = FeaturedFilters(order = FeaturedOrder.RANDOM, distribution = FeaturedDistribution.NONE, count = 2)
            pool("A", "B")
            val titles = titles()
            titles.redraw(filters, 0)
            val kept = titles.drawn()
            answer = { error("offline") }
            assertTrue(runCatching { titles.redraw(filters, 0) }.isFailure)
            assertEquals(kept, titles.drawn())
            assertEquals(1, titles.redrawn.value!!.number)
        }

    @Test
    fun theHomeBehindTheSettingsHasTheNewTitlesAtOnce() =
        runBlocking {
            val filters = FeaturedFilters(order = FeaturedOrder.RANDOM, distribution = FeaturedDistribution.NONE, count = 2)
            pool("A", "B", "C", "D")
            val titles = titles()
            val home = FeaturedViewModel(mockk(), mockk(relaxed = true), titles, FeaturedVisits(KeyValueService(store)))
            home.loadFiltered(filters, load())
            val first =
                home.filtered.value!!
                    .items
                    .map { it.id }
            titles.redraw(filters, 0)
            val now =
                home.filtered.value!!
                    .items
                    .map { it.id }
            assertTrue(now.none { it in first })
            assertEquals(
                now,
                titles.redrawn.value!!
                    .titles.items
                    .map { it.id },
            )
        }

    @Test
    fun theAgeGoesToTheServerWithEveryOrderAndCounts() =
        runBlocking {
            val one = FeaturedFilters(ratings = setOf("T"))
            assertTrue(one.asksServer)
            FeaturedOrder.entries.forEach { order ->
                ask(one.copy(order = order, ratings = setOf("T", "6+"))).forEach {
                    assertEquals(listOf("6+", "T"), it.officialRatings?.toList())
                }
            }
            assertNull(ask(FeaturedFilters()).first().officialRatings)
            // The server leaves out those without one
            titles().count(one)
            titles().find(one.copy(order = FeaturedOrder.DYNAMIC))
            assertTrue(asked.filter { it.parentId != null }.all { it.officialRatings?.toList() == listOf("T") })
        }

    @Test
    fun theAgesAreThoseOfTheChosenLibrariesAndType() =
        runBlocking {
            val movies = listOf(BaseItemKind.MOVIE)
            coEvery { genres.getFilterOptionValues(films.itemId, OfficialRatingFilter, movies, true) } returns
                listOf(FilterValueOption("14+", 14), FilterValueOption("T", 0))
            coEvery { genres.getFilterOptionValues(series.itemId, OfficialRatingFilter, movies, true) } returns
                listOf(FilterValueOption("6+", 6), FilterValueOption("T", 0))
            val chosen = setOf(films.itemId, series.itemId)
            assertEquals(listOf("T", "6+", "14+"), titles().ratings(chosen, FeaturedType.MOVIES))
        }

    @Test
    fun filtersSavedBeforeHaveNeitherAgeNorBackdrop() {
        val saved = Json.decodeFromString<FeaturedFilters>("""{"minRating":7,"order":"RANDOM","quality":"UHD"}""")
        assertEquals(emptySet<String>(), saved.ratings)
        assertEquals(BackdropQuality.ANY, saved.backdrop)
        assertEquals(7, saved.minRating)
        val all = FeaturedFilters(ratings = setOf("T"), backdrop = BackdropQuality.QHD)
        assertEquals(all, Json.decodeFromString<FeaturedFilters>(Json.encodeToString(all)))
    }

    @Test
    fun withoutTheServerTheRowsDoNotStandInForAnAge() {
        answer = { error("offline") }
        val rows =
            listOf(
                HomeRowLoadingState.Success(
                    StringStringProvider("Riga"),
                    listOf(BaseItem(title("B"), false)),
                    rowType = HomeRowConfig.RecentlyAdded(films.itemId, HomeRowViewOptions()),
                ),
            )
        val home = viewModel()
        home.loadFiltered(FeaturedFilters(order = FeaturedOrder.DYNAMIC, ratings = setOf("T")), rows)
        assertTrue(
            home.filtered.value!!
                .items
                .isEmpty(),
        )
    }

    @Test
    fun theSizesAreAskedOnlyWithALeastQuality() =
        runBlocking {
            val api = mockk<ApiClient>(relaxed = true)
            mockkStatic("org.jellyfin.sdk.api.client.extensions.ApiClientExtensionsKt")
            val images = mockk<ImageApi>()
            every { api.imageApi } returns images
            val widths = mapOf(uuid("A") to 3840, uuid("B") to 1280)
            coEvery { images.getItemImageInfos(any()) } answers {
                val width = widths.getValue(firstArg())
                val info = ImageInfo(imageType = ImageType.BACKDROP, imageIndex = 0, imageTag = "tag", width = width, size = 1)
                Response(listOf(info), 200, emptyMap())
            }
            answer = { listOf(title("A"), title("B")) }
            val filters = FeaturedFilters(distribution = FeaturedDistribution.NONE, order = FeaturedOrder.RATING)
            assertEquals(2, titles(api).find(filters).size)
            coVerify(exactly = 0) { images.getItemImageInfos(any()) }
            FeaturedOrder.entries.forEach { order ->
                val found = titles(api).find(filters.copy(order = order, backdrop = BackdropQuality.FULL_HD))
                assertEquals(order.name, listOf("A"), found.map { it.name })
            }
            // Kept on the device: one request for each title
            coVerify(exactly = 2) { images.getItemImageInfos(any()) }
        }

    @Test
    fun theGenresLeftOutWin() =
        runBlocking {
            val horror = uuid("Horror")

            fun of(name: String) = title(name).copy(genreItems = listOf(NameGuidPair(name, horror)))
            answer = { listOf(of("Paura"), title("Calma")) }
            val filters = FeaturedFilters(genres = setOf(horror), excludedGenres = setOf(horror), count = 3)
            assertTrue(filters.asksServer)
            assertEquals(listOf("Calma"), titles().find(filters).map { it.name })
            // More are asked for, as some are left out here
            assertEquals(30, asked.first().limit)
        }

    @Test
    fun theTitlesAreDueAsOftenAsChosen() {
        val zone = ZoneOffset.UTC

        fun at(
            day: Int,
            hour: Int,
        ) = LocalDateTime.of(2026, 1, day, hour, 0).toInstant(zone).toEpochMilli()

        fun FeaturedRefresh.after(
            changed: Long,
            now: Long,
        ) = due(changed, drawnVisit = 7, visit = 7, now = now, zone = zone)
        assertFalse(FeaturedRefresh.HOURS_4.after(at(1, 10), at(1, 13)))
        assertTrue(FeaturedRefresh.HOURS_4.after(at(1, 10), at(1, 14)))
        assertFalse(FeaturedRefresh.DAY.after(at(1, 0), at(1, 23)))
        assertTrue(FeaturedRefresh.DAY.after(at(1, 23), at(2, 0)))
        assertFalse(FeaturedRefresh.WEEK.after(at(1, 0), at(7, 23)))
        assertTrue(FeaturedRefresh.WEEK.after(at(1, 23), at(8, 0)))
        assertFalse(FeaturedRefresh.MANUAL.after(0, at(20, 0)))
        assertFalse(FeaturedRefresh.OPENING.after(0, at(20, 0)))
        assertTrue(FeaturedRefresh.OPENING.due(at(1, 0), drawnVisit = 7, visit = 8, now = at(1, 0), zone = zone))
        // Each time the app is left & opened again, and when it starts
        assertEquals(FeaturedVisit(number = 8), FeaturedVisit(leftAt = 5, number = 7).arrived())
        assertEquals(FeaturedVisit(number = 8), FeaturedVisit(number = 7).arrived(started = true))
        assertEquals(FeaturedVisit(number = 7), FeaturedVisit(number = 7).arrived())
    }

    @Test
    fun theTitlesDueChangeOnlyWhenTheHomeIsComeBackTo() =
        runBlocking {
            val filters = FeaturedFilters(order = FeaturedOrder.RANDOM, distribution = FeaturedDistribution.NONE, count = 3)
            pool("A", "B", "C", "D", "E", "F")
            val titles = titles()
            val home = FeaturedViewModel(mockk(), mockk(relaxed = true), titles, FeaturedVisits(KeyValueService(store)))

            fun shown() =
                home.filtered.value!!
                    .items
                    .map { it.id }
            home.loadFiltered(filters, load())
            val first = shown()
            titles.keep(titles.drawn()!!.copy(changedAt = System.currentTimeMillis() - 5 * 60 * 60 * 1000L))
            // The rows load again while the Home is on screen
            home.loadFiltered(filters, load())
            assertEquals(first, shown())
            home.loadFiltered(filters, load(), entry = 1)
            assertTrue(shown().none { it in first })
        }

    @Test
    fun eachTitleIsShownBeforeOneComesBack() =
        runBlocking {
            val filters = FeaturedFilters(order = FeaturedOrder.RANDOM, distribution = FeaturedDistribution.NONE, count = 3)
            pool("A", "B", "C", "D", "E", "F", "G", "H", "I")
            val titles = titles()
            val seen =
                List(3) {
                    titles.redraw(filters, 0)
                    titles.redrawn.value!!
                        .titles.items
                        .map { it.id }
                }
            assertEquals(9, seen.flatten().distinct().size)
        }

    @Test
    fun dynamicTitlesComeBackWhenTheServerDoesNot() {
        val filters = FeaturedFilters(order = FeaturedOrder.DYNAMIC, distribution = FeaturedDistribution.NONE)
        answer = { request -> if (request.includeItemTypes?.size == 2) listOf(title("A")) else emptyList() }
        val home = viewModel()
        home.loadFiltered(filters, load())
        assertEquals(
            listOf("A"),
            home.filtered.value!!
                .items
                .map { it.name },
        )
        assertEquals(
            1,
            home.filtered.value!!
                .reasons.size,
        )

        answer = { error("offline") }
        val again = viewModel()
        again.loadFiltered(filters, load())
        assertEquals(
            listOf("A"),
            again.filtered.value!!
                .items
                .map { it.name },
        )

        // Never drawn: those just added, without a reason
        val rows =
            listOf(
                HomeRowLoadingState.Success(
                    StringStringProvider("Riga"),
                    listOf(BaseItem(title("B"), false)),
                    rowType = HomeRowConfig.RecentlyAdded(films.itemId, HomeRowViewOptions()),
                ),
            )
        val other = viewModel()
        other.loadFiltered(filters.copy(count = 3), rows)
        assertEquals(
            listOf("B"),
            other.filtered.value!!
                .items
                .map { it.name },
        )
        assertTrue(
            other.filtered.value!!
                .reasons
                .isEmpty(),
        )
    }

    @Test
    fun aSeriesStartedSinceThenLeavesTheDynamicTitles() =
        runBlocking {
            val series = title("Serie", BaseItemKind.SERIES)
            val started =
                series.copy(
                    userData =
                        UserItemDataDto(
                            playbackPositionTicks = 0,
                            playCount = 0,
                            isFavorite = false,
                            played = false,
                            playedPercentage = 10.0,
                            key = "Serie",
                            itemId = series.id,
                        ),
                )
            val drawn = listOf(DrawnTitle(series.id, kind = DynamicKind.NEW))
            answer = { listOf(series) }
            assertEquals(1, titles().stillGood(drawn).size)
            answer = { listOf(started) }
            assertTrue(titles().stillGood(drawn).isEmpty())
        }

    @Test
    fun onlyTheDynamicOrderSaysWhy() {
        answer = { listOf(title("A")) }
        listOf(FeaturedOrder.RECENT, FeaturedOrder.RATING, FeaturedOrder.RANDOM).forEach { order ->
            val home = viewModel()
            home.loadFiltered(FeaturedFilters(order = order, minRating = 1), load())
            assertTrue(
                home.filtered.value!!
                    .reasons
                    .isEmpty(),
            )
        }
    }

    @Test
    fun withoutAnAnswerTheHomeHasNoneAndThoseOnScreenStay() {
        val filters = FeaturedFilters(minRating = 5)
        val home = viewModel()
        answer = { error("offline") }
        home.loadFiltered(filters, load())
        assertEquals(emptyList<BaseItem>(), home.filtered.value!!.items)
        answer = { listOf(title("A")) }
        home.loadFiltered(filters, load())
        assertEquals(
            1,
            home.filtered.value!!
                .items.size,
        )
        answer = { error("offline") }
        home.loadFiltered(filters, load())
        assertEquals(
            1,
            home.filtered.value!!
                .items.size,
        )
    }

    @Test
    fun theLanguagesGoToTheServerAndCount() {
        val filters = FeaturedFilters(audioLanguages = setOf("ita", "it"), subtitleLanguages = setOf("eng"))
        val requests = featuredRequests(filters, emptyList(), null)
        requests.forEach {
            // Every way to write them, also those never chosen
            assertTrue(it.audioLanguages!!.containsAll(listOf("it", "ita", "Italian", "Italiano")))
            assertTrue(it.subtitleLanguages!!.containsAll(listOf("eng", "en", "English")))
        }
        assertTrue(filters.asksServer)
    }
}
