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

/** Which libraries are made mostly of animation, & how often the server is asked */
@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class AnimationLibrariesTest {
    private val store =
        ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("test", Context.MODE_PRIVATE)
    private val server = UUID.randomUUID()
    private val user = UUID.randomUUID()

    private var titles = 10
    private var animated = 8
    private var down = false
    private var time = 1_000_000_000L
    private val asked = mutableListOf<Pair<BaseItemKind, List<String>?>>()

    private val counts =
        AnimationCounts(
            store = store,
            count = { _, _, kind, genres ->
                if (down) throw IOException("no answer")
                asked += kind to genres
                if (genres == null) titles else animated
            },
            now = { time },
        )

    @Before
    fun empty() {
        store.edit().clear().commit()
    }

    private fun library(type: CollectionType = CollectionType.MOVIES) =
        Library(UUID.randomUUID(), "Una", BaseItemKind.COLLECTION_FOLDER, type, false)

    private suspend fun star(library: Library): Boolean {
        counts.refresh(server, user, listOf(library))
        return library.itemId in counts.known(server, user)
    }

    @Test
    fun fromEightInTenOn() =
        runTest {
            assertEquals(true, star(library()))
            animated = 7
            assertEquals(false, star(library()))
            titles = 1000
            animated = 799
            assertEquals(false, star(library()))
            animated = 800
            assertEquals(true, star(library()))
        }

    @Test
    fun filmsAndSeriesAreCountedInOneQuestionForAllTheGenreNames() =
        runTest {
            star(library())
            star(library(CollectionType.TVSHOWS))
            star(library(CollectionType.MUSIC))
            assertEquals(
                listOf(
                    BaseItemKind.MOVIE to null,
                    BaseItemKind.MOVIE to AnimationGenres,
                    BaseItemKind.SERIES to null,
                    BaseItemKind.SERIES to AnimationGenres,
                ),
                asked,
            )
        }

    @Test
    fun fewTitlesOrNoGenresKeepTheIconOfTheType() =
        runTest {
            titles = 4
            animated = 4
            assertEquals(false, star(library()))
            titles = 5
            animated = 5
            assertEquals(true, star(library()))
            animated = 0
            assertEquals(false, star(library()))
        }

    @Test
    fun onceADayAndAServerWhichDoesNotAnswerChangesNothing() =
        runTest {
            val never = library()
            down = true
            assertEquals(false, star(never))
            down = false
            // Tried today already
            assertEquals(false, star(never))
            assertEquals(0, asked.size)
            time += 1.days.inWholeMilliseconds
            assertEquals(true, star(never))
            time += 1.days.inWholeMilliseconds
            down = true
            assertEquals(true, star(never))
        }

    @Test
    fun eachServerAndUserHasItsOwn() =
        runTest {
            star(library())
            assertEquals(emptySet<UUID>(), counts.known(server, UUID.randomUUID()))
            assertEquals(emptySet<UUID>(), counts.known(UUID.randomUUID(), user))
        }

    @Test
    fun theNameSaysMoreThanTheCount() {
        fun icon(name: String): Int {
            val id = UUID.randomUUID()
            val item =
                ServerNavDrawerItem(id, name, Destination.MediaItem(id, BaseItemKind.COLLECTION_FOLDER), CollectionType.MOVIES)
            return menuIcon(item, setOf(id))
        }
        assertEquals(R.drawable.personal_ic_globe, icon("Documentari animati"))
        assertEquals(R.drawable.personal_ic_star, icon("Anime"))
        assertEquals(R.drawable.personal_ic_star, icon("Bambini"))
    }
}
