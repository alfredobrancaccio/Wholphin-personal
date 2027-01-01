package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ChosenStreams
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.LocalTrailer
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.data.model.RemoteTrailer
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.detail.movie.MovieState
import com.github.damontecres.wholphin.ui.detail.movie.MovieViewModel
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DataLoadingState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

/** What each command of the new movie page asks to its view model */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class MovieScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun uuid(name: String) = UUID.nameUUIDFromBytes(name.toByteArray())

    private fun item(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
        positionMinutes: Int = 0,
        sources: List<MediaSourceInfo>? = null,
    ) = BaseItem(
        BaseItemDto(
            id = uuid(name),
            type = type,
            name = name,
            mediaSources = sources,
            runTimeTicks = 100.minutes.inWholeMilliseconds * 10_000,
            userData =
                UserItemDataDto(
                    playbackPositionTicks = positionMinutes.minutes.inWholeMilliseconds * 10_000,
                    playCount = 0,
                    isFavorite = false,
                    played = false,
                    key = name,
                    itemId = uuid(name),
                ),
        ),
    )

    private fun source(name: String) =
        mockk<MediaSourceInfo>(relaxed = true) {
            every { id } returns uuid(name).toString()
            every { this@mockk.name } returns name
            every { mediaStreams } returns emptyList()
            every { bitrate } returns null
            every { runTimeTicks } returns null
        }

    private val movie = item("Film", positionMinutes = 40, sources = listOf(source("Originale"), source("Restaurata")))
    private val collection = item("Raccolta", BaseItemKind.BOX_SET)
    private val extraItem = item("Dietro le quinte", BaseItemKind.VIDEO)
    private val extraDestination = Destination.Playback(extraItem.id, 0L)
    private val extra =
        mockk<ExtrasItem>(relaxed = true) {
            every { title } returns "Dietro le quinte"
            every { subtitle } returns null
            every { imageUrl } returns null
            every { aspectRatio } returns null
            every { destination } returns extraDestination
        }
    private val found =
        DiscoverItem(7, SeerrItemType.MOVIE, "Altrove", null, null, SeerrAvailability.UNKNOWN, null, null, null, null, null)

    private lateinit var viewModel: MovieViewModel

    private fun show(state: MovieState) {
        viewModel =
            mockk(relaxed = true) {
                every { this@mockk.state } returns MutableStateFlow(state)
                every { serverRepository } returns
                    mockk(relaxed = true) { every { currentUserDtoFlow } returns MutableStateFlow(null) }
            }
        val preferences = UserPreferences(AppPreferences.getDefaultInstance(), null)
        val type = state.movie!!.type
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true)) {
                WholphinTheme {
                    MovieScreen(
                        preferences = preferences,
                        destination = Destination.MediaItem(state.movie!!.id, type),
                        viewModel = viewModel,
                        playlists = {},
                        // A collection with more than its row shows: the row is its "View more" card
                        collectionRows =
                            object : CollectionRows {
                                override fun get(collection: UUID) = CollectionContents(emptyList(), size = COLLECTION_ROW_LIMIT + 1)

                                override fun request(
                                    collection: BaseItem,
                                    openTitle: UUID,
                                ) = Unit
                            },
                    )
                }
            }
        }
        settle()
    }

    private fun state(
        shown: BaseItem = movie,
        change: MovieState.() -> MovieState = { this },
    ) = MovieState(loading = DataLoadingState.Success(shown)).change()

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
    }

    private fun press(vararg names: String) =
        names.forEach { name ->
            val key =
                mapOf(
                    "ok" to Key.DirectionCenter,
                    "right" to Key.DirectionRight,
                    "down" to Key.DirectionDown,
                )[name]!!
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            settle()
        }

    private fun string(id: Int) = ApplicationProvider.getApplicationContext<Context>().getString(id)

    /** Dialogs are other windows: their buttons are clicked by their text */
    private fun click(text: String) {
        composeTestRule.onNode(hasText(text) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        settle()
    }

    private fun shown(text: String) = composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** Right from Resume to the command with [tag] */
    private fun focusKey(tag: String) {
        var steps = 0
        while (steps++ < 8 && runCatching { composeTestRule.onNodeWithTag(tag).assertIsFocused() }.isFailure) {
            press("right")
        }
        composeTestRule.onNodeWithTag(tag).assertIsFocused()
    }

    @Test
    fun restartPlaysFromTheStart() {
        show(state())
        focusKey("control_restart")
        press("ok")
        verify { viewModel.navigateTo(Destination.Playback(movie.id, 0L)) }
    }

    @Test
    fun watchedAndFavorite() {
        show(state())
        focusKey("control_favorite")
        press("ok")
        verify { viewModel.setFavorite(movie.id, true) }
        focusKey("control_watched")
        press("ok")
        verify { viewModel.setWatched(movie.id, true) }
    }

    @Test
    fun oneTrailerPlaysAtOnce() {
        val trailer = item("Trailer", BaseItemKind.TRAILER)
        show(state { copy(trailers = listOf(LocalTrailer(trailer))) })
        focusKey("control_trailer")
        press("ok")
        verify { viewModel.navigateTo(Destination.Playback(trailer.id, 0L)) }
    }

    @Test
    fun severalTrailersOpenTheList() {
        val trailer = item("Secondo trailer", BaseItemKind.TRAILER)
        show(state { copy(trailers = listOf(RemoteTrailer("Primo", "https://example.invalid", null), LocalTrailer(trailer))) })
        focusKey("control_trailer")
        press("ok")
        assertTrue(shown("Primo"))
        click("Secondo trailer")
        verify { viewModel.navigateTo(Destination.Playback(trailer.id, 0L)) }
    }

    @Test
    fun versionIsChosenFromItsKey() {
        show(state { copy(chosenStreams = null as ChosenStreams?) })
        focusKey("control_version")
        press("ok")
        click("Restaurata")
        verify { viewModel.savePlayVersion(movie, uuid("Restaurata")) }
    }

    @Test
    fun deleteAsksForConfirmation() {
        show(state { copy(canDelete = true) })
        focusKey("control_more")
        press("ok")
        click(string(R.string.delete))
        verify(exactly = 0) { viewModel.deleteItem(any()) }
        click(string(R.string.cancel))
        verify(exactly = 0) { viewModel.deleteItem(any()) }
        click(string(R.string.delete))
        click(string(R.string.confirm))
        verify(exactly = 1) { viewModel.deleteItem(movie) }
    }

    private val people =
        listOf("Ada Riva" to "Cartografa", "Bruno Sala" to null).map { (name, role) ->
            Person(uuid(name), name, role, PersonKind.ACTOR, null, false)
        }

    /** To the window on top */
    private fun inWindow(keys: KeyInjectionScope.() -> Unit) {
        val roots = composeTestRule.onAllNodes(isRoot())
        roots[roots.fetchSemanticsNodes().lastIndex].performKeyInput(keys)
        settle()
    }

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun focusedText(text: String) = composeTestRule.onNode(hasText(text) and isFocused()).assertExists()

    /** First in the menu: a panel in its place, which goes back to it, & from there to the page */
    @Test
    fun theCastIsInMore() {
        show(state { copy(people = this@MovieScreenTest.people) })
        focusKey("control_more")
        press("ok")
        val cast = string(R.string.personal_cast)
        focusedText(cast)
        inWindow { pressKey(Key.DirectionCenter) }
        focused("cast_0")
        assertTrue(shown("Cartografa") && shown("Bruno Sala"))
        // One panel at a time
        assertEquals(1, composeTestRule.onAllNodesWithTag("player_panel").fetchSemanticsNodes().size)
        inWindow { pressKey(Key.Back) }
        focusedText(cast)
        assertTrue(!shown("Cartografa"))
        inWindow { pressKey(Key.Back) }
        focused("control_more")

        // OK held: the menu of the person, as on the cards of the row; closed, the person again
        press("ok")
        inWindow { pressKey(Key.DirectionCenter) }
        inWindow { pressKey(Key.DirectionDown) }
        focused("cast_1")
        inWindow {
            keyDown(Key.DirectionCenter)
            advanceEventTime(1500)
        }
        // Its release is for the new window, see MovieContentTest.otherPanel
        verify(exactly = 0) { viewModel.navigateTo(any()) }
        assertTrue(!shown("Cartografa"))
        // The page has a key with the same name
        composeTestRule
            .onNode(hasText(string(R.string.add_favorite)) and hasClickAction() and hasAnyAncestor(hasTestTag("player_panel")))
            .performSemanticsAction(SemanticsActions.OnClick)
        settle()
        verify { viewModel.setFavorite(uuid("Bruno Sala"), true) }
        focused("cast_1")
        inWindow { pressKey(Key.DirectionCenter) }
        verify { viewModel.navigateTo(Destination.MediaItem(uuid("Bruno Sala"), BaseItemKind.PERSON)) }
        assertTrue(composeTestRule.onAllNodesWithTag("player_panel").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun withoutPeopleThereIsNoCast() {
        show(state())
        focusKey("control_more")
        press("ok")
        assertTrue(!shown(string(R.string.personal_cast)))
        assertTrue(composeTestRule.onAllNodesWithTag("player_panel").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun okOnAnExtra() {
        show(state { copy(extras = listOf(extra)) })
        press("down", "ok")
        verify { viewModel.navigateTo(extraDestination) }
    }

    @Test
    fun okOnACollection() {
        show(state { copy(collections = listOf(collection)) })
        press("down", "ok")
        verify { viewModel.navigateTo(collection.destination()) }
    }

    @Test
    fun okOnADiscoverCard() {
        show(state { copy(discovered = listOf(found)) })
        press("down", "ok")
        verify { viewModel.navigateTo(found.destination) }
    }

    @Test
    fun musicVideo() {
        val clip = item("Videoclip", BaseItemKind.MUSIC_VIDEO)
        show(state(clip) { copy(similar = listOf(item("Altro videoclip", BaseItemKind.MUSIC_VIDEO))) })
        verify { viewModel.maybePlayThemeSong(clip.id) }
        press("ok")
        verify { viewModel.navigateTo(Destination.Playback(clip.id, 0L, resume = true)) }
        press("down")
        // Videos have smaller similar cards than movies, as in MovieDetails
        val card = composeTestRule.onNodeWithTag("card_similar_0").fetchSemanticsNode()
        assertTrue(card.size.height / 2 == 128 + 46)
    }
}
