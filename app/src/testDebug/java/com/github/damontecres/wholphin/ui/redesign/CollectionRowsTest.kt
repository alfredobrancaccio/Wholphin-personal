package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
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
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemSortBy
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
            val loaded = mutableStateMapOf<UUID, List<BaseItem>>()
            val requests = mutableListOf<String>()

            override fun get(collection: UUID) = loaded[collection]

            override fun request(
                collection: BaseItem,
                openTitle: UUID,
            ) {
                requests.add(collection.name!!)
            }
        }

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
                onClickPerson = {},
                onLongClickPerson = {},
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

    private val openLabel get() = ApplicationProvider.getApplicationContext<Context>().getString(R.string.personal_open_collection)

    @Test
    fun noCollectionNoRow() {
        show(emptyList())
        press(Key.DirectionDown)
        assert(!exists("card_collection0_0"))
    }

    @Test
    fun theFocusStaysWhenTheTitlesArrive() {
        val saga = item("Saga", BaseItemKind.BOX_SET)
        show(listOf(saga))
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("card_collection0_0").assertIsFocused()
        assertEquals(listOf("Saga"), contents.requests)
        contents.loaded[saga.id] = listOf(item("Secondo"), item("Terzo"))
        settle()
        composeTestRule.onNodeWithTag("card_collection0_0").assertIsFocused()
        assert(shown("Secondo"))
        press(Key.DirectionCenter)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        assert(shown(openLabel))
        press(Key.DirectionCenter)
        assertEquals(listOf("open Secondo", "open Saga"), calls)
    }

    @Test
    fun aRowForEachCollectionInTheServersOrder() {
        val collections = listOf("Zeta", "Alfa", "Media").map { item(it, BaseItemKind.BOX_SET) }
        collections.forEach { contents.loaded[it.id] = emptyList() }
        show(collections)
        // With only the open title in it, a row has the card which opens the collection
        listOf("Zeta", "Alfa", "Media").forEachIndexed { number, name ->
            press(Key.DirectionDown)
            composeTestRule.onNodeWithTag("card_collection${number}_0").assertIsFocused()
            assert(!exists("card_collection${number}_1"))
            press(Key.DirectionCenter)
            assertEquals("open $name", calls.last())
        }
    }

    @Test
    fun theTitlesFollowTheCollectionsOrderWithoutTheOpenOne() {
        val request = collectionRequest(item("Saga", BaseItemKind.BOX_SET), movie.id)
        assertEquals(listOf(ItemSortBy.PREMIERE_DATE), request.sortBy)
        assertEquals(listOf(movie.id), request.excludeItemIds)
        assertEquals(listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES), request.includeItemTypes)
        assertEquals(COLLECTION_ROW_LIMIT, request.limit)
        val chosen = collectionRequest(item("Saga", BaseItemKind.BOX_SET, displayOrder = "SortName"), movie.id)
        assertEquals(listOf(ItemSortBy.SORT_NAME), chosen.sortBy)
    }

    @Test
    fun aNetworkErrorLeavesTheCardAndAsksAgain() {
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
            assertEquals(emptyList<BaseItem>(), viewModel[saga.id])
        }
        assertEquals(2, attempts)
        unmockkObject(GetItemsRequestHandler)
    }
}
