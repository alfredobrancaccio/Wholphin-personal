package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.detail.movie.MovieState
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID

/** One row for each collection the title is in */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class CollectionRowsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun uuid(name: String) = UUID.nameUUIDFromBytes(name.toByteArray())

    private fun item(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
        displayOrder: String? = null,
    ) = BaseItem(BaseItemDto(id = uuid(name), type = type, name = name, displayOrder = displayOrder))

    private val movie = item("Aperto")
    private val calls = mutableListOf<String>()

    private val contents =
        object : CollectionRows {
            val loaded = mutableStateMapOf<UUID, CollectionContents>()
            val requests = mutableListOf<String>()

            override fun get(collection: UUID) = loaded[collection]

            override fun request(
                collection: BaseItem,
                openTitle: UUID,
            ) {
                requests.add(collection.name!!)
            }
        }

    private fun holding(
        vararg names: String,
        size: Int = names.size,
    ) = CollectionContents(names.map { item(it) }, size)

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) {
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        settle()
    }

    private fun show(collections: List<BaseItem>) {
        val state = MovieState(loading = DataLoadingState.Success(movie), collections = collections)
        val actions =
            MovieActions(
                onPlay = {},
                onShowOverview = {},
                onWatched = {},
                onFavorite = {},
                onMore = {},
                onTrailer = {},
                onChooseVersion = {},
                onClickItem = { calls.add("open ${it.name}") },
                onLongClickItem = { calls.add("menu ${it.name}") },
                onClickExtra = {},
                onClickDiscover = {},
            )
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true)) {
                WholphinTheme { MovieContent(movie, state, showLogos = false, actions, collectionRows = contents) }
            }
        }
        settle()
    }

    private fun exists(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun shown(text: String) = composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private val viewMore get() = ApplicationProvider.getApplicationContext<Context>().getString(R.string.view_more)

    @Test
    fun noCollectionNoRow() {
        show(emptyList())
        press(Key.DirectionDown)
        assert(!exists("card_collection0_0"))
    }

    @Test
    fun theRowsComeTogetherAndTheCardOpensTheCollection() {
        val saga = item("Saga", BaseItemKind.BOX_SET)
        show(listOf(saga))
        assertEquals(listOf("Saga"), contents.requests)
        // Nothing until it is known what it holds
        press(Key.DirectionDown)
        assert(!exists("card_collection0_0"))
        contents.loaded[saga.id] = holding("Secondo", "Terzo", size = 30)
        settle()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("card_collection0_0").assertIsFocused()
        press(Key.DirectionCenter)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        // Above only "View more": the row's title says the collection, once
        assert(shown(viewMore))
        assertEquals(1, composeTestRule.onAllNodesWithText("Saga").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("card_collection0_2").assertIsFocused().assertContentDescriptionEquals("$viewMore, Saga")
        press(Key.DirectionCenter)
        assertEquals(listOf("open Secondo", "open Saga"), calls)
    }

    @Test
    fun aRowWithEverythingHasNoCard() {
        val saga = item("Saga", BaseItemKind.BOX_SET)
        contents.loaded[saga.id] = holding("Secondo", "Terzo")
        show(listOf(saga))
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("card_collection0_0").assertIsFocused()
        assert(exists("card_collection0_1"))
        assert(!exists("card_collection0_2"))
    }

    @Test
    fun theSmallestCollectionIsFirstAndAloneTheOpenTitleHasNoRow() {
        val collections = listOf("Grande", "Rotta", "Solo", "Piccola", "Pari").map { item(it, BaseItemKind.BOX_SET) }
        val (big, broken, alone, small, equal) = collections
        contents.loaded[big.id] = holding("A", size = 40)
        contents.loaded[broken.id] = holding()
        contents.loaded[alone.id] = holding()
        contents.loaded[small.id] = holding("B", "C")
        contents.loaded[equal.id] = holding("D", size = 40)
        // Equal ones keep the server's order
        assertEquals(listOf("Piccola", "Grande", "Pari"), contents.arranged(collections).map { it.name })
        contents.loaded.remove(alone.id)
        assertEquals(emptyList<BaseItem>(), contents.arranged(collections))
    }

    @Test
    fun theRowAsksForTheCollectionsOwnOrder() {
        // Whatever the display order, the server knows it: nothing is sorted here
        listOf(null, "SortName", "PremiereDate", "Default").forEach {
            val request = collectionRequest(item("Saga", BaseItemKind.BOX_SET, displayOrder = it), movie.id)
            assertEquals(null, request.sortBy)
            assertEquals(null, request.recursive)
            assertEquals(listOf(movie.id), request.excludeItemIds)
            assertEquals(null, request.includeItemTypes)
            assertEquals(COLLECTION_ROW_LIMIT, request.limit)
        }
    }

    /** The view model's answer for a collection with [inAll] elements besides the open title */
    private fun loaded(
        inAll: Int,
        items: List<BaseItemDto> = List(minOf(inAll, COLLECTION_ROW_LIMIT)) { item("Titolo $it").data },
    ): CollectionContents {
        coEvery { GetItemsRequestHandler.execute(any(), any()) } returns successQueryResult(items, inAll)
        val viewModel = CollectionRowsViewModel(mockk<ApiClient>(relaxed = true))
        val saga = item("Saga", BaseItemKind.BOX_SET)
        viewModel.request(saga, movie.id)
        repeat(20) { shadowOf(Looper.getMainLooper()).idle() }
        return viewModel[saga.id]!!
    }

    @Test
    fun theCardComesOnlyAfterAFullRow() {
        mockkObject(GetItemsRequestHandler)
        val films = listOf("Uno", "Due", "Tre").map { item(it).data }
        val mixed = loaded(4, films + item("Puntata", BaseItemKind.EPISODE).data)
        assertEquals(4, mixed.items.size)
        // An episode shows the poster of its series
        assert(mixed.items.all { it.useSeriesForPrimary })
        assertEquals(false, mixed.more)
        assertEquals(false, loaded(COLLECTION_ROW_LIMIT).more)
        assertEquals(true, loaded(COLLECTION_ROW_LIMIT + 1).more)
        unmockkObject(GetItemsRequestHandler)
    }

    private fun successQueryResult(
        items: List<BaseItemDto>,
        total: Int,
    ) = mockk<Response<BaseItemDtoQueryResult>> {
        val result = BaseItemDtoQueryResult(items, total, 0)
        every { content } returns result
        every { getValue(any(), any()) } returns result
    }

    @Test
    fun aCollectionWhichDoesNotLoadHasNoRowAndIsAskedAgain() {
        var attempts = 0
        mockkObject(GetItemsRequestHandler)
        coEvery { GetItemsRequestHandler.execute(any(), any()) } answers {
            attempts++
            error("offline")
        }
        val viewModel = CollectionRowsViewModel(mockk<ApiClient>(relaxed = true))
        val saga = item("Saga", BaseItemKind.BOX_SET)
        repeat(2) {
            viewModel.request(saga, movie.id)
            repeat(20) { shadowOf(Looper.getMainLooper()).idle() }
            assertEquals(emptyList<BaseItem>(), viewModel.arranged(listOf(saga)))
        }
        assertEquals(2, attempts)
        unmockkObject(GetItemsRequestHandler)
    }
}
