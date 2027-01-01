package com.github.damontecres.wholphin.ui.redesign.person

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.redesign.search.Grouped
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DataLoadingState
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.UUID
import kotlin.random.Random

/** Remote control navigation of the new person page */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PersonContentTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val calls = mutableListOf<String>()

    /** What the image behind has to be of, null for the photo's colors */
    private val told = mutableListOf<String?>()

    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            val bitmap = artwork(chain.request.data.toString())
                            SuccessResult(bitmap.asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    /** A gradient in place of the images */
    private fun artwork(url: String): Bitmap {
        val colors = listOf(0xFF2B5876, 0xFF4E4376, 0xFF134E5E, 0xFF71B280, 0xFF603813, 0xFFB29F94)
        val start = url.hashCode().mod(3) * 2
        return Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888).also {
            val shader =
                LinearGradient(0f, 0f, 200f, 300f, colors[start].toInt(), colors[start + 1].toInt(), Shader.TileMode.CLAMP)
            Canvas(it).drawPaint(Paint().apply { this.shader = shader })
        }
    }

    @After
    fun reset() {
        SingletonImageLoader.reset()
    }

    private fun item(
        name: String,
        type: BaseItemKind,
    ) = BaseItem(
        BaseItemDto(
            id = UUID.nameUUIDFromBytes(name.toByteArray()),
            type = type,
            name = name,
            primaryImageAspectRatio = 2.0 / 3,
        ),
    )

    private val full =
        PersonInfo(
            name = "Ada Riva",
            overview = "Una biografia abbastanza lunga da occupare più righe. ".repeat(6),
            imageUrl = "person/ada",
            birthDate = LocalDate.of(1970, 5, 2),
            deathDate = null,
            birthPlace = "Genova",
            favorite = false,
        )

    private val movies: DataLoadingState<List<BaseItem?>> =
        DataLoadingState.Success(List(8) { item("Film $it", BaseItemKind.MOVIE) })

    private val entries =
        listOf(
            Grouped(item("Alfa", BaseItemKind.SERIES)),
            Grouped(item("Beta", BaseItemKind.SERIES), listOf(item("b1", BaseItemKind.EPISODE))),
            Grouped(
                item("Gamma", BaseItemKind.SERIES),
                List(3) { item("g$it", BaseItemKind.EPISODE) },
            ),
        )

    private val discovered =
        List(3) {
            DiscoverItem(
                id = it,
                type = SeerrItemType.MOVIE,
                title = "Scoperta $it",
                subtitle = null,
                overview = null,
                availability = SeerrAvailability.UNKNOWN,
                releaseDate = null,
                posterUrl = null,
                backDropUrl = null,
                logoUrl = null,
                jellyfinItemId = null,
            )
        }

    private val actions =
        PersonActions(
            onShowOverview = { calls += "overview" },
            onFavorite = { calls += "favorite" },
            onClickItem = { calls += "item ${it.name}" },
            onClickSeries = { calls += "series ${it.item.name} ${it.episode?.name}" },
            onClickDiscover = { calls += "discover ${it.title}" },
            onClickViewMore = { calls += "more" },
            onTold = { told += it?.key },
        )

    private var visible by mutableStateOf(true)

    private fun show(
        person: PersonInfo = full,
        movieState: DataLoadingState<List<BaseItem?>> = movies,
        seriesState: () -> DataLoadingState<List<Grouped>> = { DataLoadingState.Success(entries) },
        discover: List<DiscoverItem> = discovered,
        viewMore: Boolean = true,
    ) {
        composeTestRule.setContent {
            WholphinTheme(true, AppThemeColors.PURPLE) {
                CompositionLocalProvider(
                    LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true),
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                ) {
                    val holder = rememberSaveableStateHolder()
                    // The whole screen, as under the app's menu: see pagePadding()
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        if (visible) {
                            holder.SaveableStateProvider("person") {
                                Page(person, movieState, seriesState(), discover, viewMore)
                            }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    @Composable
    private fun Page(
        person: PersonInfo,
        movieState: DataLoadingState<List<BaseItem?>>,
        seriesState: DataLoadingState<List<Grouped>>,
        discover: List<DiscoverItem>,
        viewMore: Boolean,
    ) {
        PersonContent(
            person = person,
            movies = movieState,
            series = seriesState,
            discovered = discover,
            viewMore = viewMore,
            showLogos = false,
            actions = actions,
        )
    }

    private fun press(
        key: Key,
        times: Int = 1,
    ) {
        repeat(times) {
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            composeTestRule.waitForIdle()
        }
    }

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun shown(text: String) = composeTestRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun exists(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `the key is beside the photo, under the data, and its label keeps clear of the rows`() {
        show()
        val photo = bounds("person_photo")
        val key = bounds("favorite")
        val text = bounds("person_text")

        assertEquals(48f, photo.left.value, 1f)
        assertEquals(text.left.value, key.left.value, 1f)
        assertEquals(text.top.value, photo.top.value, 1f)
        assertEquals(key.bottom.value, photo.bottom.value, 1f)
        assert(key.top >= text.bottom)
        val label = composeTestRule.onNodeWithText("Preferito", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val title = composeTestRule.onNodeWithText("Film (8)", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assert(title.top - label.bottom >= 12.dp) { "label ${label.bottom}, title ${title.top}" }
    }

    private fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    @Test
    fun `starts on favorite, up to the biography which opens it`() {
        show()
        focused("favorite")

        press(Key.DirectionUp)
        focused("story_plot")
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        focused("favorite")
        press(Key.DirectionCenter)

        assertEquals(listOf("overview", "favorite"), calls)
        assert(shown("Nascita: ") && shown("Genova"))
    }

    @Test
    fun `rows in order, with their count, and the episodes of a series`() {
        show()
        press(Key.DirectionDown)
        focused("card_movies_0")
        assert(shown("Film (8)"))
        assert(!exists("person_photo"))
        press(Key.DirectionCenter)

        press(Key.DirectionDown)
        focused("card_series_0")
        assert(shown("Serie TV (3)"))
        // The episodes are told above, for the focused series
        assert(!shown("episodi"))
        press(Key.DirectionRight)
        assert(shown("1 episodio"))
        press(Key.DirectionCenter)

        press(Key.DirectionDown)
        focused("card_discover_0")
        press(Key.DirectionRight, 3)
        focused("card_discover_3")
        press(Key.DirectionCenter)

        assertEquals(listOf("item Film 0", "series Beta b1", "more"), calls)

        // Up goes back row by row, then to the commands and the story
        press(Key.DirectionUp, 3)
        focused("favorite")
        assert(exists("person_photo"))
    }

    /** Nothing is written under the posters: the top of the page tells the focused one */
    @Test
    fun `posters alone, the episodes of a series are told above and everything to a screen reader`() {
        show()
        press(Key.DirectionDown, 2)
        focused("card_series_0")
        assert(!shown("episodi"))
        press(Key.DirectionRight, 2)
        focused("card_series_2")
        assert(shown("3 episodi"))
        val card = composeTestRule.onNodeWithTag("card_series_2").fetchSemanticsNode().config
        assertEquals(listOf("Gamma, 3 episodi"), card.getOrNull(SemanticsProperties.ContentDescription))
        // The poster alone, with no line under it
        val poster = bounds("card_series_2")
        assertEquals(1.5f, (poster.bottom - poster.top) / (poster.right - poster.left), .02f)
    }

    @Test
    fun `only movies`() {
        show(seriesState = { DataLoadingState.Success(emptyList()) }, discover = emptyList())

        assert(shown("Film (8)"))
        assert(!shown("Serie TV"))
        assert(!shown("Scopri"))
    }

    @Test
    fun `without photo, biography and dates`() {
        show(
            person = PersonInfo("Ada Riva", null, null, null, null, null, false),
            movieState = DataLoadingState.Success(emptyList()),
            seriesState = { DataLoadingState.Success(entries) },
        )
        focused("favorite")
        assert(shown("AR"))
        assert(!exists("story_plot"))
        assert(!shown("Nascita"))

        press(Key.DirectionUp)
        focused("favorite")
        press(Key.DirectionDown)
        focused("card_series_0")
    }

    @Test
    fun `rows arriving late do not move the focus`() {
        var series by mutableStateOf<DataLoadingState<List<Grouped>>>(DataLoadingState.Loading)
        show(movieState = DataLoadingState.Loading, seriesState = { series }, discover = emptyList())
        focused("favorite")

        series = DataLoadingState.Success(entries)
        composeTestRule.waitForIdle()

        focused("favorite")
    }

    @Test
    fun `back from an opened title the focus is on it`() {
        show()
        press(Key.DirectionDown, 2)
        press(Key.DirectionRight, 2)
        focused("card_series_2")

        visible = false
        composeTestRule.waitForIdle()
        visible = true
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1000)

        focused("card_series_2")
    }

    @Test
    fun `200 random presses never lose the focus`() {
        show()
        val keys = listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight, Key.DirectionCenter)
        val random = Random(2024)
        repeat(200) { number ->
            press(keys[random.nextInt(keys.size)])
            val count = composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().size
            assert(count > 0) { "No focus after press $number" }
        }
    }

    private fun id(name: String) = UUID.nameUUIDFromBytes(name.toByteArray()).toString()

    @Test
    fun `the image behind is of the title with the focus, on the commands the photo's colors`() {
        show()
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        // The card after the last title is of no title
        press(Key.DirectionRight, 3)
        press(Key.DirectionUp, 3)
        focused("favorite")
        val discover = List(3) { "discover_MOVIE_$it" }
        assertEquals(listOf(null, id("Film 0"), id("Film 1"), id("Alfa")) + discover + null, told.take(8))
        assertEquals(null, told.last())
    }

    @Test
    fun `back from a title the image behind is the title's, without the photo's colors before`() {
        show()
        press(Key.DirectionDown)
        press(Key.DirectionRight, 2)
        visible = false
        composeTestRule.waitForIdle()
        told.clear()
        visible = true
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
        assertEquals(listOf<String?>(id("Film 2")), told)
    }
}
