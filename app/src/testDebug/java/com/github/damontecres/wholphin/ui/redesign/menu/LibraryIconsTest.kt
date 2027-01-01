package com.github.damontecres.wholphin.ui.redesign.menu

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.util.UUID
import kotlin.time.Duration.Companion.days

/** The automatic icon of a library, how often the server is asked & the icons chosen by hand */
@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class LibraryIconsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = context.getSharedPreferences("test", Context.MODE_PRIVATE)
    private val server = UUID.randomUUID()
    private val user = UUID.randomUUID()

    private data class Title(
        val genres: List<String> = emptyList(),
        val tags: List<String> = emptyList(),
        val rating: String? = null,
    )

    private val cartoon = Title(genres = listOf("Animazione"))
    private val anime = Title(genres = listOf("Animazione"), tags = listOf("anime"))
    private val forAll = Title(rating = "T")
    private val family = Title(genres = listOf("Family"))
    private val other = Title(genres = listOf("Dramma"), rating = "VM14")

    /** What is in the library asked about */
    private var titles = listOf<Title>()
    private var allAges = listOf("T", "G")
    private var down = false
    private var time = 1_000_000_000L
    private val asked = mutableListOf<TitleFilter>()

    private fun matching(filter: TitleFilter): Int {
        fun any(
            wanted: List<String>?,
            has: List<String?>,
        ) = wanted == null || wanted.any { one -> has.any { it.equals(one, ignoreCase = true) } }
        return titles.count {
            any(filter.genres, it.genres) && any(filter.tags, it.tags) && any(filter.officialRatings, listOf(it.rating))
        }
    }

    private val counts =
        LibraryCounts(
            store = store,
            count = { _, _, _, filter ->
                if (down) throw IOException("no answer")
                asked += filter
                matching(filter)
            },
            allAges = { allAges },
            now = { time },
        )

    @Before
    fun empty() {
        store.edit().clear().commit()
    }

    private fun mix(vararg parts: Pair<Int, Title>) = parts.flatMap { (number, title) -> List(number) { title } }

    private fun library(type: CollectionType = CollectionType.MOVIES) =
        Library(UUID.randomUUID(), "Una", BaseItemKind.COLLECTION_FOLDER, type, false)

    private suspend fun content(
        vararg parts: Pair<Int, Title>,
        type: CollectionType = CollectionType.MOVIES,
    ): LibraryContent? {
        titles = mix(*parts)
        val library = library(type)
        counts.refresh(server, user, listOf(library))
        return counts.known(server, user)[library.itemId]
    }

    @Test
    fun animationIsMoreThanHalf() =
        runTest {
            assertEquals(LibraryContent.CARTOONS, content(6 to cartoon, 4 to other))
            assertEquals(null, content(5 to cartoon, 5 to other))
            assertEquals(LibraryContent.CARTOONS, content(6 to cartoon, 4 to other, type = CollectionType.TVSHOWS))
        }

    @Test
    fun animeIsAtLeastHalfOfTheAnimation() =
        runTest {
            assertEquals(LibraryContent.ANIME, content(3 to anime, 3 to cartoon, 4 to other))
            assertEquals(LibraryContent.CARTOONS, content(2 to anime, 4 to cartoon, 4 to other))
        }

    @Test
    fun animeByGenreOrTagIsCountedOnceAndIsAnimationToo() =
        runTest {
            // Only the tag, no genre at all
            assertEquals(LibraryContent.ANIME, content(6 to Title(tags = listOf("Anime")), 4 to Title()))
            // Genre & tag together: 5 in 10, not 10
            val both = Title(genres = listOf("Anime"), tags = listOf("anime"))
            assertEquals(null, content(5 to both, 5 to other))
            assertEquals(LibraryContent.ANIME, content(3 to Title(genres = listOf("Anime")), 3 to cartoon, 4 to other))
        }

    @Test
    fun forAllOrForTheFamilyIsMoreThanHalfAndOnlyForFilms() =
        runTest {
            assertEquals(LibraryContent.FAMILY, content(6 to forAll, 4 to other))
            assertEquals(null, content(5 to forAll, 5 to other))
            assertEquals(LibraryContent.FAMILY, content(6 to family, 4 to other))
            assertEquals(LibraryContent.FAMILY, content(6 to Title(genres = listOf("Famiglia")), 4 to other))
            // Each by itself: the two together do not make half
            assertEquals(null, content(3 to forAll, 3 to family, 4 to other))
            // With no rating they count in the total only
            assertEquals(null, content(4 to forAll, 6 to Title()))
            assertEquals(null, content(6 to forAll, 4 to other, type = CollectionType.TVSHOWS))
        }

    @Test
    fun aServerWithNoRatingForAllAgesDoesNotCountEveryTitle() =
        runTest {
            allAges = emptyList()
            assertEquals(null, content(10 to forAll))
            assertEquals(emptyList<TitleFilter>(), asked.filter { it.officialRatings != null })
        }

    @Test
    fun animationComesBeforeTheFamily() =
        runTest {
            val both = Title(genres = listOf("Animation", "Family"), rating = "G")
            assertEquals(LibraryContent.CARTOONS, content(10 to both))
        }

    @Test
    fun noGenresOrFewTitlesKeepTheIconOfTheType() =
        runTest {
            assertEquals(null, content(10 to Title()))
            assertEquals(null, content(4 to cartoon))
            assertEquals(LibraryContent.CARTOONS, content(5 to cartoon))
        }

    @Test
    fun otherLibrariesAreNotCounted() =
        runTest {
            assertEquals(null, content(10 to cartoon, type = CollectionType.MUSIC))
            assertEquals(emptyList<TitleFilter>(), asked)
        }

    @Test
    fun onceADayAndAServerWhichDoesNotAnswerChangesNothing() =
        runTest {
            titles = mix(10 to cartoon)
            val library = library()

            suspend fun content(): LibraryContent? {
                counts.refresh(server, user, listOf(library))
                return counts.known(server, user)[library.itemId]
            }
            down = true
            assertEquals(null, content())
            down = false
            // Tried today already
            assertEquals(null, content())
            assertEquals(0, asked.size)
            time += 1.days.inWholeMilliseconds
            assertEquals(LibraryContent.CARTOONS, content())
            time += 1.days.inWholeMilliseconds
            down = true
            assertEquals(LibraryContent.CARTOONS, content())
        }

    @Test
    fun aResultOfTheOldRulesIsCountedAgainTheSameDay() =
        runTest {
            val library = library()
            store.edit().putString("$server/$user/${library.itemId}", "$time:true").commit()
            assertEquals(LibraryContent.ANIMATION, counts.known(server, user)[library.itemId])
            titles = mix(10 to family)
            counts.refresh(server, user, listOf(library))
            assertEquals(LibraryContent.FAMILY, counts.known(server, user)[library.itemId])
        }

    @Test
    fun withoutTheServerTheStarOfTheOldRulesStays() =
        runTest {
            val star = library()
            val none = library()
            store.edit().putString("$server/$user/${star.itemId}", "$time:true").commit()
            store.edit().putString("$server/$user/${none.itemId}", "$time:false").commit()
            assertEquals(mapOf(star.itemId to LibraryContent.ANIMATION), counts.known(server, user))
            down = true
            counts.refresh(server, user, listOf(star, none))
            assertEquals(mapOf(star.itemId to LibraryContent.ANIMATION), counts.known(server, user))
            assertEquals(LibraryIcon.STAR, automaticIcon("Cartoni", CollectionType.TVSHOWS, LibraryContent.ANIMATION))
        }

    @Test
    fun eachServerAndUserHasItsOwnCounts() =
        runTest {
            content(10 to cartoon)
            assertEquals(emptyMap<UUID, LibraryContent>(), counts.known(server, UUID.randomUUID()))
            assertEquals(emptyMap<UUID, LibraryContent>(), counts.known(UUID.randomUUID(), user))
        }

    @Test
    fun theFirstRuleWhichAppliesWins() {
        fun icon(
            name: String,
            content: LibraryContent?,
            type: CollectionType = CollectionType.MOVIES,
            chosen: LibraryIcon? = null,
        ): Int {
            val id = UUID.randomUUID()
            val item = ServerNavDrawerItem(id, name, Destination.MediaItem(id, BaseItemKind.COLLECTION_FOLDER), type)
            return menuIcon(
                item,
                content?.let { mapOf(id to it) }.orEmpty(),
                chosen?.let { mapOf(id to it) }.orEmpty(),
            )
        }
        assertEquals(R.drawable.personal_ic_blossom, icon("Documentari anime", LibraryContent.FAMILY))
        assertEquals(R.drawable.personal_ic_globe, icon("Documentari animati", LibraryContent.CARTOONS))
        assertEquals(R.drawable.personal_ic_blossom, icon("Bambini", LibraryContent.ANIME))
        assertEquals(R.drawable.personal_ic_ball, icon("Bambini", LibraryContent.CARTOONS))
        assertEquals(R.drawable.personal_ic_smiling_tv, icon("Bambini", LibraryContent.CARTOONS, CollectionType.TVSHOWS))
        assertEquals(R.drawable.personal_ic_hot_air_balloon, icon("Bambini", LibraryContent.FAMILY))
        assertEquals(R.drawable.personal_ic_movies, icon("Bambini", null))
        // By hand wins over all, until it is taken away
        assertEquals(R.drawable.personal_ic_kite, icon("Anime", LibraryContent.ANIME, chosen = LibraryIcon.KITE))
        assertEquals(R.drawable.personal_ic_blossom, icon("Anime", LibraryContent.ANIME))
    }

    @Test
    fun aChoiceStaysForItsServerAndUserOnly() {
        val library = UUID.randomUUID()
        val second = UUID.randomUUID()
        val otherUser = UUID.randomUUID()
        IconChoices(store).choose(server, user, library, LibraryIcon.WAND)
        IconChoices(store).choose(server, user, second, LibraryIcon.WAND)
        IconChoices(store).choose(server, otherUser, library, LibraryIcon.MASK)
        // Anew, as after a restart
        val again = IconChoices(context.getSharedPreferences("test", Context.MODE_PRIVATE))
        assertEquals(mapOf(library to LibraryIcon.WAND, second to LibraryIcon.WAND), again.of(server, user))
        assertEquals(mapOf(library to LibraryIcon.MASK), again.of(server, otherUser))
        assertEquals(emptyMap<UUID, LibraryIcon>(), again.of(UUID.randomUUID(), user))
        again.choose(server, user, library, null)
        assertEquals(mapOf(second to LibraryIcon.WAND), again.of(server, user))
        // The counts & the choices do not see each other
        assertEquals(emptyMap<UUID, LibraryContent>(), counts.known(server, user))
    }

    @Test
    fun aSavedIconWhichIsGoneIsTheAutomaticOne() {
        val library = UUID.randomUUID()
        // The little ghost, which the fox took the place of
        store.edit().putString("icon/$server/$user/$library", "ghost").commit()
        assertEquals(emptyMap<UUID, LibraryIcon>(), IconChoices(store).of(server, user))
        assertEquals("kitsune", LibraryIcon.entries[16].id)
    }

    @Test
    fun theGridHasTwentyFiveIconsEachWithItsOwnName() {
        assertEquals(25, LibraryIcon.entries.size)
        assertEquals(
            25,
            LibraryIcon.entries
                .map { it.id }
                .toSet()
                .size,
        )
        assertEquals(
            25,
            LibraryIcon.entries
                .map { it.drawable }
                .toSet()
                .size,
        )
    }
}
