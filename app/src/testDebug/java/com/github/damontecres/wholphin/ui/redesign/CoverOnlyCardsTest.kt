package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.detail.movie.MovieState
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverActions
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverCard
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverDetail
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverDetailContent
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.UUID

/** The posters without a name under them in the pages of a movie or series, with invented titles */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class CoverOnlyCardsTest {
    @get:Rule
    val rule = createComposeRule()

    private val images =
        mockk<ImageUrlService>(relaxed = true) {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any(), any()) } answers
                { "poster/${firstArg<BaseItem>().name}" }
        }

    private val missing = "Lost Poster"

    /** Every poster arrives at once, except the one which is missing */
    @Before
    fun posters() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext<PlatformContext>())
                .components {
                    add(
                        Interceptor { chain ->
                            if (chain.request.data
                                    .toString()
                                    .endsWith(missing)
                            ) {
                                ErrorResult(null, chain.request, IllegalStateException("missing"))
                            } else {
                                val image = Bitmap.createBitmap(20, 30, Bitmap.Config.ARGB_8888)
                                SuccessResult(image.asImage(), chain.request, DataSource.MEMORY)
                            }
                        },
                    )
                }.build(),
        )
    }

    private fun item(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
        year: Int = 2001,
    ) = BaseItem(
        BaseItemDto(
            id = UUID.randomUUID(),
            type = type,
            name = name,
            productionYear = year,
            primaryImageAspectRatio = 2.0 / 3,
        ),
    )

    private val collection = item("Invented Saga", BaseItemKind.BOX_SET)
    private val collected = listOf(item("Second Part", year = 2003))
    private val rows =
        object : CollectionRows {
            override fun get(collection: UUID) = collected

            override fun request(
                collection: BaseItem,
                openTitle: UUID,
            ) = Unit
        }

    private val discovered =
        DiscoverItem(
            id = 1,
            type = SeerrItemType.MOVIE,
            title = "Far Harbour",
            subtitle = null,
            overview = "Invented.",
            availability = SeerrAvailability.UNKNOWN,
            releaseDate = LocalDate.of(1999, 1, 1),
            posterUrl = "poster/$missing",
            backDropUrl = null,
            logoUrl = null,
            jellyfinItemId = null,
        )

    private val actions =
        MovieActions(
            onPlay = {},
            onShowOverview = {},
            onWatched = {},
            onFavorite = {},
            onMore = {},
            onTrailer = {},
            onChooseVersion = {},
            onClickItem = {},
            onLongClickItem = {},
            onClickExtra = {},
            onClickDiscover = {},
        )

    private fun set(content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalImageUrlService provides images) {
                    NewLook { content() }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun movie(state: MovieState) = set { MovieContent(item("Open Title"), state, false, actions, collectionRows = rows) }

    private fun down() {
        rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        rule.waitForIdle()
    }

    private fun right() {
        rule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        rule.waitForIdle()
    }

    private fun written(
        card: String,
        text: String,
    ) = rule
        .onAllNodes(hasText(text, substring = true) and hasAnyAncestor(hasTestTag(card)), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .isNotEmpty()

    private fun read(card: String) =
        rule
            .onNodeWithTag(card)
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsProperties.ContentDescription)
            .orEmpty()

    private fun height(card: String) =
        rule
            .onNodeWithTag(card)
            .fetchSemanticsNode()
            .size.height

    private fun px(dp: androidx.compose.ui.unit.Dp) = with(rule.density) { dp.roundToPx() }

    @Test
    fun similarTitlesHaveNoNameUnderThePoster() {
        movie(MovieState(similar = listOf(item("Amber Road"), item(missing, BaseItemKind.SERIES))))
        down()
        rule.onNodeWithTag("card_similar_0").assertIsFocused()
        assertTrue(!written("card_similar_0", "Amber Road"))
        assertTrue(!written("card_similar_0", "2001"))
        assertEquals(listOf("Amber Road, 2001"), read("card_similar_0"))
        assertEquals(px(Cards.height2x3), height("card_similar_0"))
        // Without a poster the name is inside its frame
        assertTrue(written("card_similar_1", missing))
        assertEquals(px(Cards.height2x3), height("card_similar_1"))
        // The top of the page tells the focused one
        rule.onNode(hasText("Amber Road") and !hasAnyAncestor(hasTestTag("card_similar_0"))).assertExists()
    }

    @Test
    fun otherVideosKeepTheirName() {
        movie(MovieState(similar = listOf(item("Home Video", BaseItemKind.VIDEO))))
        down()
        assertTrue(written("card_similar_0", "Home Video"))
        assertTrue(height("card_similar_0") > px(Cards.height2x3))
    }

    @Test
    fun extrasKeepTheirName() {
        val extra = mockk<ExtrasItem>(relaxed = true)
        every { extra.title } returns "Behind the Scenes"
        every { extra.subtitle } returns null
        every { extra.aspectRatio } returns 1.77f
        every { extra.imageUrl } returns "poster/extra"
        movie(MovieState(extras = listOf(extra)))
        down()
        assertTrue(written("card_extras_0", "Behind the Scenes"))
    }

    @Test
    fun theLastCardOfACollectionSaysWhatItDoes() {
        movie(MovieState(collections = listOf(collection)))
        down()
        assertTrue(!written("card_collection0_0", "Second Part"))
        assertEquals(listOf("Second Part, 2003"), read("card_collection0_0"))
        right()
        rule.onNodeWithTag("card_collection0_1").assertIsFocused()
        assertTrue(written("card_collection0_1", "Open collection"))
        // The poster is there: the name of the collection is the title of the row
        assertTrue(!written("card_collection0_1", "Invented Saga"))
        assertEquals(listOf("Open collection, Invented Saga"), read("card_collection0_1"))
        assertEquals(px(Cards.height2x3), height("card_collection0_1"))
    }

    @Test
    fun aCollectionWithoutAPosterHasItsNameInTheLastCard() {
        val lost = item(missing, BaseItemKind.BOX_SET)
        movie(MovieState(collections = listOf(lost)))
        down()
        right()
        assertTrue(written("card_collection0_1", "Open collection"))
        assertTrue(written("card_collection0_1", missing))
    }

    @Test
    fun titlesOfDiscoverInAMoviePageHaveNoNameEither() {
        movie(MovieState(discovered = listOf(discovered)))
        down()
        assertEquals("Far Harbour, Movie, 1999", read("card_discover_0").first())
        assertEquals(px(Cards.height2x3), height("card_discover_0"))
        // Its poster is missing
        assertTrue(written("card_discover_0", "Far Harbour"))
        assertTrue(!written("card_discover_0", "1999"))
    }

    @Test
    fun thePagesOpenedFromDiscoverHaveNoNamesEither() {
        set {
            DiscoverDetailContent(
                detail =
                    DiscoverDetail(
                        title = "Open Title",
                        series = false,
                        availability = SeerrAvailability.UNKNOWN,
                        canRequest = true,
                        canCancel = false,
                        canManageBlocklist = false,
                        similar = listOf(discovered.copy(posterUrl = "poster/far")),
                    ),
                showLogos = false,
                actions = DiscoverActions({}, {}, {}, {}, {}, {}, {}),
                requestPanel = { _, _, _ -> },
            )
        }
        down()
        rule.onNodeWithTag("card_similar_0").assertIsFocused()
        assertTrue(!written("card_similar_0", "Far Harbour"))
        assertEquals(listOf("Far Harbour, Movie, 1999"), read("card_similar_0"))
        assertEquals(px(Cards.height2x3), height("card_similar_0"))
    }

    @Test
    fun elsewhereTheNameStaysUnderThePoster() {
        set { DiscoverCard(item = discovered.copy(posterUrl = "poster/far"), onClick = {}, modifier = androidx.compose.ui.Modifier) }
        rule.onNode(hasText("Far Harbour")).assertExists()
        rule.onNode(hasText("1999", substring = true)).assertExists()
    }
}
