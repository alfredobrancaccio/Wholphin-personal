package com.github.damontecres.wholphin.ui.redesign.discover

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.AnnotatedString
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
import com.github.damontecres.wholphin.data.model.DiscoverRating
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.services.BackdropResult
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.RedesignBackdrop
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.search.SearchResult
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DiscoverRequestType
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.mockk
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/**
 * Screenshots of the Discover pages on sample data, saved only when REDESIGN_SHOTS names a folder,
 * and frames of a short video when REDESIGN_FRAMES does
 */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class DiscoverShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val shots = System.getenv("REDESIGN_SHOTS")
    private val frames = System.getenv("REDESIGN_FRAMES")
    private var frame = 0

    companion object {
        /** Before any screen is made: without a folder to write to, the class does not run at all */
        @BeforeClass
        @JvmStatic
        fun onlyWhenAsked() = assumeTrue(System.getenv("REDESIGN_SHOTS") != null || System.getenv("REDESIGN_FRAMES") != null)
    }

    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            SuccessResult(artwork(chain.request.data.toString()).asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    @After
    fun reset() = SingletonImageLoader.reset()

    /** A gradient in the shape of the kind of image asked for */
    private fun artwork(url: String): Bitmap {
        val (width, height) = if ("backdrop" in url) 960 to 540 else 200 to 300
        val colors = listOf(0xFF2B5876, 0xFF4E4376, 0xFF134E5E, 0xFF71B280, 0xFF603813, 0xFFB29F94)
        val start = url.hashCode().mod(3) * 2
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawPaint(
                Paint().apply {
                    shader =
                        LinearGradient(
                            0f,
                            0f,
                            width.toFloat(),
                            height.toFloat(),
                            colors[start].toInt(),
                            colors[start + 1].toInt(),
                            Shader.TileMode.CLAMP,
                        )
                },
            )
        }
    }

    private fun page(
        availability: SeerrAvailability = SeerrAvailability.UNKNOWN,
        series: Boolean = false,
        canCancel: Boolean = false,
        canManage: Boolean = false,
    ) = DiscoverDetail(
        title = if (series) "Le maree" else "La lanterna sul mare",
        series = series,
        availability = availability,
        canRequest = true,
        canCancel = canCancel,
        canManageBlocklist = canManage,
        plot = DiscoverFixture.movie().overview,
        credits = if (series) "Dramma" else "Avventura, Dramma  ·  Diretto da Elena Costa",
        details = AnnotatedString(if (series) "2023-09-14  ·  48m" else "2024-03-01  ·  1h 58m"),
        people = DiscoverFixture.people,
        similar = DiscoverFixture.similar,
        recommended = DiscoverFixture.recommended,
    )

    private fun show(content: @Composable () -> Unit) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true)) {
                WholphinTheme {
                    val colors = MaterialTheme.colorScheme
                    CompositionLocalProvider(
                        LocalContentColor provides colors.onSurface,
                    ) {
                        Box(Modifier.fillMaxSize().background(colors.background)) { content() }
                    }
                }
            }
        }
        settle()
    }

    private fun showDetail(detail: DiscoverDetail) =
        show {
            DiscoverDetailContent(
                detail = detail,
                showLogos = true,
                actions = DiscoverActions({}, {}, {}, {}, {}, {}, {}),
                requestPanel = { sent, dismiss, left ->
                    if (detail.series) {
                        SeriesRequestPanel(
                            name = detail.title,
                            tvId = 2,
                            seasons = DiscoverFixture.seasons(12, available = 2, pending = 1),
                            seasons4k = DiscoverFixture.seasons(12),
                            loading = LoadingState.Success,
                            data = DiscoverFixture.options,
                            requestEnabled = true,
                            request4kEnabled = true,
                            onSubmit = { sent() },
                            onDismissRequest = dismiss,
                            left = left,
                        )
                    } else {
                        MovieRequestPanel(
                            name = detail.title,
                            movieId = 1,
                            loading = LoadingState.Success,
                            data = DiscoverFixture.options,
                            requestEnabled = true,
                            request4kEnabled = true,
                            onSubmit = { sent() },
                            onDismissRequest = dismiss,
                            left = left,
                        )
                    }
                },
                backdrop = {
                    RedesignBackdrop(BackdropResult("backdrop", "backdrop/1"), BackdropStyle.BACKDROP_DYNAMIC_COLOR)
                },
            )
        }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
    }

    private fun window() = composeTestRule.onAllNodes(isRoot()).onLast()

    private fun press(keys: List<Key>) =
        keys.forEach { key ->
            window().performKeyInput { pressKey(key) }
            settle()
        }

    /** The page, with the panel's window over it when there is one */
    private fun capture(): Bitmap {
        val page =
            composeTestRule
                .onAllNodes(isRoot())
                .onFirst()
                .captureToImage()
                .asAndroidBitmap()
                .copy(Bitmap.Config.ARGB_8888, true)
        ShadowDialog
            .getLatestDialog()
            ?.takeIf { it.isShowing }
            ?.window
            ?.decorView
            ?.draw(Canvas(page))
        return page
    }

    private fun save(
        file: File,
        bitmap: Bitmap,
    ) = file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

    private fun shot(name: String) {
        val dir = shots ?: return
        composeTestRule.waitForIdle()
        // The backdrop's fade starts when it is first drawn and follows the real clock, not the test's one
        capture()
        Thread.sleep(RedesignTokens.BACKDROP_MS + 100L)
        composeTestRule.mainClock.advanceTimeBy(100)
        composeTestRule.waitForIdle()
        save(File(dir, "$name.png"), capture())
    }

    @Test
    fun movie() {
        showDetail(page())
        shot("01_film")
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight))
        shot("02_film_simili")
        press(listOf(Key.DirectionUp, Key.DirectionUp, Key.DirectionCenter))
        shot("03_richiedi_film")
        press(listOf(Key.DirectionDown, Key.DirectionCenter))
        shot("04_profilo")
    }

    @Test
    fun series() {
        showDetail(page(SeerrAvailability.PARTIALLY_AVAILABLE, series = true, canManage = true))
        shot("05_serie_parziale")
        press(listOf(Key.DirectionRight, Key.DirectionCenter, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown))
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter))
        shot("06_richiedi_serie")
    }

    @Test
    fun cancel() {
        showDetail(page(SeerrAvailability.PENDING, canCancel = true))
        press(listOf(Key.DirectionRight, Key.DirectionCenter))
        shot("07_annulla_richiesta")
    }

    @Test
    fun person() {
        show { DiscoverPersonContent("Ada Riva", DiscoverFixture.similar + DiscoverFixture.recommended, 0, onClick = {}) }
        press(listOf(Key.DirectionRight))
        shot("08_persona")
    }

    private val main = DiscoverMainSample()

    private fun showMain(tab: Int) {
        main.tab.value = tab
        show {
            RedesignBackdrop(BackdropResult("backdrop", "backdrop/1"), BackdropStyle.BACKDROP_DYNAMIC_COLOR)
            main.Page()
        }
    }

    @Test
    fun mainRows() {
        main.ratings.value = mapOf(main.trending[0].id to DiscoverRating(criticRating = 91, audienceRating = 7.8f))
        showMain(0)
        shot("p2_1_scopri")
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        shot("p2_2_generi")
    }

    @Test
    fun mainRequests() {
        showMain(1)
        shot("p2_3_richieste")
    }

    @Test
    fun mainFilms() {
        showMain(3)
        shot("p2_4_film")
        press(listOf(Key.DirectionUp))
        repeat(5) { if (!focusedTag("key_filter")) press(listOf(Key.DirectionRight)) }
        if (!focusedTag("key_filter")) press(listOf(Key.DirectionLeft))
        press(listOf(Key.DirectionCenter, Key.DirectionCenter))
        shot("p2_5_filtri")
    }

    @Test
    fun mainSearch() {
        main.voice = true
        main.searchResults.value = SearchResult.SuccessSeerr(main.similar + DiscoverFixture.recommended)
        showMain(2)
        shot("p2_6_ricerca")
    }

    @Test
    fun mainMore() {
        show { main.MorePage(Destination.DiscoverMoreResult(DiscoverRequestType.DISCOVER_MOVIES)) }
        shot("p2_7_mostra_altro")
    }

    private fun focusedTag(tag: String) =
        composeTestRule
            .onAllNodes(isFocused())
            .fetchSemanticsNodes()
            .any { it.config.getOrNull(SemanticsProperties.TestTag) == tag }

    @Test
    fun mainVideo() {
        val dir = frames?.let { File(it).apply { mkdirs() } } ?: return
        showMain(0)
        capture()
        Thread.sleep(RedesignTokens.BACKDROP_MS + 100L)
        composeTestRule.mainClock.autoAdvance = false

        fun record(count: Int) =
            repeat(count) {
                composeTestRule.mainClock.advanceTimeBy(33)
                save(File(dir, "%04d.png".format(frame++)), capture())
            }
        record(12)
        with(Key) {
            listOf(
                DirectionRight,
                DirectionRight,
                DirectionDown,
                DirectionRight,
                DirectionDown,
                DirectionDown,
                DirectionUp,
                DirectionUp,
                DirectionUp,
                DirectionUp,
                DirectionRight,
                DirectionRight,
                DirectionRight,
                DirectionCenter,
                DirectionDown,
                DirectionRight,
            )
        }.forEach { key ->
            window().performKeyInput { pressKey(key) }
            record(12)
        }
    }

    @Test
    fun video() {
        val dir = frames?.let { File(it).apply { mkdirs() } } ?: return
        showDetail(page())
        capture()
        Thread.sleep(RedesignTokens.BACKDROP_MS + 100L)
        composeTestRule.mainClock.autoAdvance = false

        fun record(count: Int) =
            repeat(count) {
                composeTestRule.mainClock.advanceTimeBy(33)
                save(File(dir, "%04d.png".format(frame++)), capture())
            }
        record(12)
        with(Key) {
            listOf(
                DirectionDown,
                DirectionRight,
                DirectionDown,
                DirectionRight,
                DirectionRight,
                DirectionUp,
                DirectionUp,
                DirectionCenter,
                DirectionDown,
                DirectionCenter,
                DirectionDown,
                Back,
                DirectionDown,
                Back,
            )
        }.forEach { key ->
            window().performKeyInput { pressKey(key) }
            record(12)
        }
    }
}
