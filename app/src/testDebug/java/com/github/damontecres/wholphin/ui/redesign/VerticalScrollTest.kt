package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.compose.AsyncImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.services.BackdropWanted
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.discover.DiscoverRowData
import com.github.damontecres.wholphin.ui.redesign.ScrollBench.Companion.restarts
import com.github.damontecres.wholphin.ui.redesign.ScrollBench.Companion.text
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverFixture
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverMainSample
import com.github.damontecres.wholphin.ui.redesign.home.StoryRows
import com.github.damontecres.wholphin.ui.redesign.search.Found
import com.github.damontecres.wholphin.ui.redesign.search.Grouped
import com.github.damontecres.wholphin.ui.redesign.search.SearchActions
import com.github.damontecres.wholphin.ui.redesign.search.SearchBody
import com.github.damontecres.wholphin.ui.redesign.search.SearchContent
import com.github.damontecres.wholphin.ui.redesign.search.SearchOptions
import com.github.damontecres.wholphin.ui.redesign.search.SearchOptionsActions
import com.github.damontecres.wholphin.ui.redesign.search.SearchRowModel
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.ResStringProvider
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.DiscoverRequestType
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID
import kotlin.math.abs

/** Going up & down with the remote control, a frame at a time */
@OptIn(DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@RunWith(RobolectricTestRunner::class)
class VerticalScrollTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var bench: ScrollBench

    @Before
    fun images() {
        val picture = Bitmap.createBitmap(20, 30, Bitmap.Config.ARGB_8888)
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components { add(Interceptor { SuccessResult(picture.asImage(), it.request, DataSource.MEMORY) }) }
                .build(),
        )
    }

    @After
    fun reset() {
        bench.stop()
        SingletonImageLoader.reset()
    }

    private val imageUrlService =
        mockk<ImageUrlService>(relaxed = true) {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers { "${firstArg<BaseItem>().id}" }
        }

    private fun film(name: String) =
        BaseItem(BaseItemDto(id = UUID.nameUUIDFromBytes(name.toByteArray()), type = BaseItemKind.MOVIE, name = name, overview = "Trama"))

    private fun show(
        row: String,
        content: @Composable () -> Unit,
    ) {
        bench = ScrollBench(rule, row)
        bench.start()
        rule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService) {
                WholphinTheme { bench.Content(content) }
            }
        }
        bench.frames(3000)
    }

    private val home =
        List(ROWS) { row ->
            HomeRowLoadingState.Success(StringStringProvider("Riga $row"), List(20) { film("$row:$it") }, HomeRowViewOptions())
        }

    private var onBackdrop: (BaseItem) -> Unit = {}

    private var backdrop: @Composable () -> Unit = {}

    private fun plots() = rule.onAllNodesWithText("Trama", useUnmergedTree = true).fetchSemanticsNodes().size

    private fun showHome() =
        show("row_") {
            backdrop()
            StoryRows(
                homeRows = home,
                position = RowColumn(-1, -1),
                onFocusPosition = {},
                onClickItem = { _, _ -> },
                onLongClickItem = { _, _ -> },
                onClickPlay = { _, _ -> },
                showClock = false,
                onUpdateBackdrop = { onBackdrop(it) },
                showLogo = false,
                showViewMore = false,
            )
        }

    private fun showLift() =
        show("lift_row_") {
            LiftLayout(
                rows =
                    List(ROWS) { row ->
                        LiftRow("$row", mediaRowHeight(172.dp, true), hidesControls = true) {
                            MediaRow(title = "Riga $row", items = List(20) { it }, key = { it }) { index, _, modifier ->
                                MediaCard(115.dp, 172.dp, {}, {}, modifier.testTag("card_${row}_$index"), "Film $index") {
                                    AsyncImage("$row:$index", null, Modifier.fillMaxSize())
                                }
                            }
                        }
                    },
                story = { _, level -> Story("Film", true, level) },
                controls = { ResumeButton(label = "Play", remaining = null, progress = 0f, onClick = {}) },
            )
        }

    private fun showDiscover() {
        val sample = DiscoverMainSample()

        fun row(type: DiscoverRequestType) =
            DiscoverRowData(
                ResStringProvider(0),
                DataLoadingState.Success(List(20) { DiscoverFixture.title(type.ordinal * 100 + it, "Film $it", poster = "p/$type/$it") }),
                type,
            )
        sample.rows.value =
            sample.allRows.copy(
                trending = row(DiscoverRequestType.TRENDING),
                movies = row(DiscoverRequestType.DISCOVER_MOVIES),
                upcomingMovies = row(DiscoverRequestType.UPCOMING_MOVIES),
                tv = row(DiscoverRequestType.DISCOVER_TV),
                upcomingTv = row(DiscoverRequestType.UPCOMING_TV),
            )
        show("row_") { sample.Page() }
    }

    private fun showSearch() {
        val types = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES, BaseItemKind.EPISODE, BaseItemKind.PERSON, BaseItemKind.BOX_SET)
        val body =
            SearchBody(
                rows =
                    types.map { type ->
                        SearchRowModel(
                            type,
                            Found.Items(
                                List(20) {
                                    Grouped(film("$type$it"))
                                },
                            ),
                        )
                    },
            )
        show("card_") {
            SearchContent(
                query = mutableStateOf("film"),
                searches = 1,
                body = body,
                options = SearchOptions(combined = false, voiceKey = false, types = types.map { it to true }, discover = false),
                optionsActions = SearchOptionsActions({}, {}, {}, {}),
                actions = SearchActions({}, {}, { _, _, _ -> }, { _, _, _ -> }, {}, {}),
                voiceKey = null,
            )
        }
        bench.tap(KeyEvent.KEYCODE_DPAD_DOWN)
        bench.frames(1500)
    }

    /**
     * The same checks on every page, from the first time a row is seen
     *
     * @param steady whether there are enough rows to reach & keep the speed of a held key
     */
    private fun check(steady: Boolean) {
        // The first one also hides what is over the rows, on some pages
        bench.press(true).let { frames -> assertEquals("cards made: ${frames.text()}", 0, frames.sumOf { it.cards }) }
        val top = bench.focusedTop()

        fun moves(
            what: String,
            frames: List<ScrollBench.Frame>,
            limit: Float,
            restarts: Int = 0,
        ) {
            val text = "$what: ${frames.text()}"
            assertTrue("a jump, $text", frames.none { it.moved == null || abs(it.moved) > limit })
            assertEquals("it stops & goes off again, $text", restarts, frames.restarts())
            // Everything was ready before it was needed
            assertEquals("cards made while it moves, $text", 0, frames.sumOf { it.cards })
            assertTrue("too much work in a frame, $what: ${frames.maxOf { it.work }}", frames.all { it.work <= MOST_WORK })
        }

        fun atRest(what: String) = assertEquals("$what ends on a whole row", top, bench.focusedTop(), ANY_ROW)

        listOf(true, false).forEach { down ->
            val way = if (down) "down" else "up"
            moves("one press $way", bench.press(down), ONE_ROW)
            atRest("one press $way")
        }
        listOf(true, false).forEach { down ->
            val way = if (down) "down" else "up"
            val frames = bench.press(down, 3)
            moves("quick presses $way", frames, QUICK)
            // The second & the third press go on from the speed there is
            val between = frames.subList(7, 15).map { abs(it.moved!!) }
            assertTrue("it slows down between two presses: $between", between.all { it > 15 })
            atRest("quick presses $way")
        }
        listOf(true, false).forEach { down ->
            val way = if (down) "down" else "up"
            val (held, after) = bench.hold(down, if (steady) 1600 else 800)
            // The key starts to repeat after the first row has arrived
            moves("held $way", held, ONE_ROW, restarts = 1)
            if (steady) {
                val speeds = held.drop(REPEATING).map { abs(it.moved!!) }
                assertTrue("not the same speed: $speeds", speeds.max() - speeds.min() <= 2)
            }
            moves("released $way", after, ONE_ROW)
            val slowing = after.map { abs(it.moved!!) }
            assertTrue("it does not slow down gently: $slowing", slowing.zipWithNext().all { (a, b) -> b <= a + 2 })
            atRest("released $way")
        }
    }

    @Test
    fun homeMovesSmoothly() {
        showHome()
        check(steady = true)
    }

    @Test
    fun aTitlePageMovesSmoothly() {
        showLift()
        bench.tap(KeyEvent.KEYCODE_DPAD_DOWN)
        bench.frames(1500)
        check(steady = true)
    }

    @Test
    fun discoverMovesSmoothly() {
        showDiscover()
        check(steady = false)
    }

    @Test
    fun searchMovesSmoothly() {
        showSearch()
        check(steady = false)
    }

    @Test
    fun theTitlesPassedByAreNotTold() {
        val loaded = mutableListOf<String>()
        val wanted = MutableStateFlow<BackdropWanted?>(null)
        onBackdrop = { wanted.value = BackdropWanted(it.name.orEmpty()) { _, _ -> null } }
        backdrop = {
            val scope = rememberCoroutineScope()
            LaunchedEffect(Unit) {
                PageBackdropState().follow(wanted, scope) {
                    loaded += it.itemId
                    BackdropImage(it.itemId, Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).asImageBitmap())
                }
            }
        }
        showHome()
        loaded.clear()
        // Slower than the wait of the backdrop, but never still
        bench.press(true, 3, every = 208)
        assertEquals(listOf(wanted.value!!.itemId), loaded)
        assertEquals(1, plots())
        loaded.clear()
        val (held, _) = bench.hold(true, 1600) { assertTrue("a plot while it runs", it < REPEATING || plots() == 0) }
        assertTrue(held.isNotEmpty())
        assertEquals(listOf(wanted.value!!.itemId), loaded)
        assertEquals(1, plots())
    }

    @Test
    fun goingSidewaysTheRowsStayStill() {
        showHome()
        bench.press(true)
        val top = bench.focusedTop()
        repeat(4) { bench.tap(KeyEvent.KEYCODE_DPAD_RIGHT) }
        val frames = bench.frames(800)
        assertTrue(frames.text(), frames.all { it.moved == 0f })
        assertEquals(top, bench.focusedTop(), 0f)
    }

    private companion object {
        const val ROWS = 14

        /** The focused card is a little larger, how much depends on its size */
        const val ANY_ROW = 9f

        /** Pixels in a frame, at 1080p: a row is about 480 */
        const val ONE_ROW = 72f
        const val QUICK = 110f

        /** Composables in a frame: two cards & the change of the focus */
        const val MOST_WORK = 200

        /** The first frame at full speed: 400 ms before the key repeats, then it starts */
        const val REPEATING = 37
    }
}
