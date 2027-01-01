package com.github.damontecres.wholphin.ui.redesign.home

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.main.settings.Library
import kotlinx.coroutines.runBlocking
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.util.UUID

/** The "Dynamic" order. Only made up data */
class FeaturedDynamicTest {
    private val now = LocalDateTime.of(2026, 6, 30, 12, 0)

    private fun uuid(name: String): UUID = UUID.nameUUIDFromBytes(name.toByteArray())

    private fun dto(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
        daysOld: Long = 30,
        rating: Float? = null,
        played: Boolean = false,
        percentage: Double? = null,
        lastPlayed: Long? = null,
        series: String? = null,
        episode: Int? = null,
        season: Int? = null,
    ) = BaseItemDto(
        id = uuid(name),
        type = type,
        name = name,
        backdropImageTags = listOf("tag"),
        dateCreated = now.minusDays(daysOld),
        communityRating = rating,
        seriesId = series?.let { uuid(it) },
        seriesName = series,
        indexNumber = episode,
        parentIndexNumber = season,
        userData =
            UserItemDataDto(
                playbackPositionTicks = 0,
                playCount = 0,
                isFavorite = false,
                played = played,
                playedPercentage = percentage,
                lastPlayedDate = lastPlayed?.let { now.minusDays(it) },
                key = name,
                itemId = uuid(name),
            ),
    )

    private fun candidate(
        name: String,
        kind: DynamicKind,
        library: String = "L",
    ) = Candidate(BaseItem(dto(name)), uuid(library), kind)

    private fun many(
        kind: DynamicKind,
        count: Int,
        library: String = "L",
    ) = List(count) { candidate("$kind$library$it", kind, library) }

    private fun List<Candidate>.kinds() = groupingBy { it.kind }.eachCount()

    @Test
    fun thePlacesOfEachKind() {
        assertEquals(listOf(1, 2, 1, 1, 1), dynamicPlaces(6).values.toList())
        assertEquals(listOf(2, 3, 2, 2, 1), dynamicPlaces(10).values.toList())
        (1..10).forEach { assertEquals(it, dynamicPlaces(it).values.sum()) }
        val all = DynamicKind.entries.flatMap { many(it, 6) }
        assertEquals(dynamicPlaces(6), dynamicPick(all, 6, FeaturedDistribution.BALANCED).kinds())
    }

    @Test
    fun anEmptyKindLeavesItsPlaces() {
        fun pick(vararg candidates: List<Candidate>) = dynamicPick(candidates.toList().flatten(), 6, FeaturedDistribution.BALANCED).kinds()
        // New titles take them first, up to half
        assertEquals(
            mapOf(DynamicKind.NEW to 3, DynamicKind.REDISCOVER to 2, DynamicKind.SURPRISE to 1),
            pick(many(DynamicKind.NEW, 9), many(DynamicKind.REDISCOVER, 9), many(DynamicKind.SURPRISE, 9)),
        )
        // More only when the others have nothing else
        assertEquals(mapOf(DynamicKind.NEW to 5, DynamicKind.SURPRISE to 1), pick(many(DynamicKind.NEW, 9), many(DynamicKind.SURPRISE, 1)))
        assertEquals(mapOf(DynamicKind.FOR_YOU to 6), pick(many(DynamicKind.FOR_YOU, 9)))
        assertTrue(dynamicPick(emptyList(), 6, FeaturedDistribution.BALANCED).isEmpty())
    }

    @Test
    fun aTitleOnceWithItsFirstReason() {
        val same = DynamicKind.entries.reversed().map { candidate("Uno", it) }
        assertEquals(listOf(DynamicKind.FOLLOWED), dynamicPick(same, 6, FeaturedDistribution.BALANCED).map { it.kind })
    }

    @Test
    fun theLibrariesComeBeforeTheKinds() {
        val candidates = many(DynamicKind.NEW, 9, "A") + many(DynamicKind.SURPRISE, 9, "B")

        fun of(chosen: List<Candidate>) = chosen.groupingBy { it.library }.eachCount()
        assertEquals(mapOf(uuid("A") to 3, uuid("B") to 3), of(dynamicPick(candidates, 6, FeaturedDistribution.BALANCED)))
        val totals = mapOf<UUID?, Int>(uuid("A") to 5000, uuid("B") to 10)
        assertEquals(mapOf(uuid("A") to 5, uuid("B") to 1), of(dynamicPick(candidates, 6, FeaturedDistribution.PROPORTIONAL, totals)))
    }

    private fun ids(candidates: List<Candidate>) = candidates.map { it.item.name }

    @Test
    fun neverShownComeFirstThenThoseShownLongestAgo() {
        val all = listOf("Uno", "Due", "Tre").map { candidate(it, DynamicKind.SURPRISE) }
        val shown = mapOf(uuid("Uno") to 20L, uuid("Due") to 10L)
        assertEquals(listOf("Tre", "Due", "Uno"), ids(inRotation(all, shown, 6)))
        // The only series with new episodes stays, if there is no other
        val followed = listOf(candidate("Serie", DynamicKind.FOLLOWED))
        assertEquals(listOf("Serie"), ids(inRotation(followed, mapOf(uuid("Serie") to 5L), 6)))
    }

    @Test
    fun theNoveltiesGoRoundTheTenMostRecentOnly() {
        val new = List(15) { candidate("N$it", DynamicKind.NEW).copy(fresh = 100L - it) }
        // The most recent first, then those shown longest ago, never the eleventh
        val shown = mapOf(uuid("N0") to 2L, uuid("N1") to 1L)
        assertEquals((2..9).map { "N$it" } + "N1" + "N0", ids(inRotation(new.reversed(), shown, 6)))
    }

    @Test
    fun theMostSimilarFirst() {
        val similar = List(3) { candidate("S$it", DynamicKind.FOR_YOU).copy(order = it) }
        assertEquals(listOf("S1", "S2", "S0"), ids(inRotation(similar.reversed(), mapOf(uuid("S0") to 1L), 6)))
    }

    @Test
    fun whatWasShownIsRemembered() {
        val title = DrawnTitle(uuid("Uno"), kind = DynamicKind.FOR_YOU, about = "Visto")
        val memory = ShownTitles().shown(listOf(title), 7)
        assertEquals(mapOf(uuid("Uno") to 7L), memory.titles)
        assertEquals("Visto", memory.shown(listOf(DrawnTitle(uuid("Due"))), 8).about)
        // The memory does not grow without end
        assertEquals(2000, ShownTitles().shown(List(2500) { DrawnTitle(uuid("T$it")) }, 1).titles.size)
    }

    private val films = Library(uuid("Film"), "Film", BaseItemKind.COLLECTION_FOLDER, CollectionType.MOVIES, false)
    private val series = Library(uuid("Serie"), "Serie", BaseItemKind.COLLECTION_FOLDER, CollectionType.TVSHOWS, false)

    private val pool =
        listOf(
            dto("Nuovo", daysOld = 2),
            dto("Vecchio bello", daysOld = 200, rating = 8f),
            dto("Qualunque", daysOld = 40, rating = 5f),
            dto("Simile", daysOld = 40),
            dto("Visto", daysOld = 2, played = true),
            dto("Seguita", BaseItemKind.SERIES, daysOld = 300, percentage = 40.0),
            dto("Iniziata senza novità", BaseItemKind.SERIES, daysOld = 2, percentage = 10.0),
        )

    private inner class Fake(
        val failing: Boolean = false,
    ) : DynamicServer {
        val asked = mutableListOf<GetItemsRequest>()

        override suspend fun answer(
            filters: FeaturedFilters,
            request: GetItemsRequest,
        ): FeaturedAnswer {
            asked += request
            val items =
                pool.filter { item ->
                    item.type in request.includeItemTypes.orEmpty() &&
                        request.ids?.contains(item.id) != false &&
                        (request.parentId == films.itemId) == (item.type == BaseItemKind.MOVIE)
                }
            return FeaturedAnswer(request, items.map { BaseItem(it, false) })
        }

        override suspend fun items(request: GetItemsRequest): List<BaseItemDto> =
            when {
                request.isPlayed == false -> {
                    listOf(dto("e1", BaseItemKind.EPISODE, daysOld = 1, series = "Seguita", season = 2, episode = 1))
                }

                request.isPlayed == true -> {
                    listOf(dto("Il seme", played = true, lastPlayed = 3), dto("Troppo tempo fa", played = true, lastPlayed = 90))
                }

                else -> {
                    emptyList()
                }
            }

        override suspend fun similar(id: UUID): List<BaseItemDto> {
            if (failing) error("offline")
            assertEquals(uuid("Il seme"), id)
            return listOf(dto("Simile"), dto("Visto"))
        }
    }

    private fun found(
        server: Fake,
        filters: FeaturedFilters = FeaturedFilters(order = FeaturedOrder.DYNAMIC),
    ) = runBlocking { dynamicCandidates(server, filters, listOf(films, series), null, emptyList(), now) }

    @Test
    fun eachKindFromWhatTheServerAnswers() {
        val server = Fake()
        val found = found(server)
        val kinds =
            found.candidates
                .groupBy { it.item.name }
                .mapValues { same -> same.value.minOf { it.kind } }
        assertEquals(
            mapOf(
                "Nuovo" to DynamicKind.NEW,
                "Vecchio bello" to DynamicKind.REDISCOVER,
                "Qualunque" to DynamicKind.SURPRISE,
                "Simile" to DynamicKind.FOR_YOU,
                "Seguita" to DynamicKind.FOLLOWED,
            ),
            kinds,
        )
        val followed = found.candidates.first { it.kind == DynamicKind.FOLLOWED }
        assertTrue(followed.newSeason)
        assertEquals("Il seme", found.candidates.first { it.kind == DynamicKind.FOR_YOU }.about)
        // "Unwatched only" does not hide the series which are followed
        assertTrue(server.asked.filter { it.ids != null }.all { it.isPlayed == null })
        assertTrue(server.asked.filter { it.sortBy == listOf(ItemSortBy.RANDOM) }.all { it.isPlayed == false })
    }

    @Test
    fun theFiltersHoldForAllAndAPartWhichFailsIsLeftOut() {
        val server = Fake()
        found(server, FeaturedFilters(order = FeaturedOrder.DYNAMIC, minRating = 7))
        assertTrue(server.asked.isNotEmpty() && server.asked.all { it.minCommunityRating == 7.0 })
        val without = found(Fake(failing = true))
        assertTrue(without.candidates.none { it.kind == DynamicKind.FOR_YOU })
        assertTrue(without.candidates.any { it.kind == DynamicKind.FOLLOWED })
    }
}
