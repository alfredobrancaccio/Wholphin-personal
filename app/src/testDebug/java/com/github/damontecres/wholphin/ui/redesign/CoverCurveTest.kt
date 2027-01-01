package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The curve of a cover as drawn: an upright one, an episode's & a square one, on black */
@OptIn(DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class CoverCurveTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val covers = listOf(Triple("upright", 100, 150), Triple("episode", 213, 120), Triple("square", 130, 130))

    @Before
    fun images() {
        // A plain grey picture, of another shape than the cards: it is cropped
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            val grey = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
                            grey.eraseColor(android.graphics.Color.rgb(128, 128, 128))
                            SuccessResult(grey.asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    @After
    fun reset() {
        SingletonImageLoader.reset()
    }

    private var watched by mutableFloatStateOf(.3f)

    private fun show() {
        composeTestRule.setContent {
            WholphinTheme {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(30.dp),
                    modifier = Modifier.testTag("covers").background(Color.Black).padding(20.dp),
                ) {
                    covers.forEach { (name, width, height) ->
                        MediaCard(
                            width = width.dp,
                            height = height.dp,
                            onClick = {},
                            onLongClick = {},
                            showLabels = false,
                            modifier = Modifier.testTag(name),
                        ) {
                            CoverImage(
                                model = name,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (watched != NO_LINE) ProgressLine(watched)
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun screen(): Bitmap = composeTestRule.onNodeWithTag("covers").captureToImage().asAndroidBitmap()

    private fun shot(name: String) {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        File(dir, "$name.png").outputStream().use { screen().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun light(
        image: Bitmap,
        x: Int,
        y: Int,
    ) = android.graphics.Color.red(image.getPixel(x, y))

    @Test
    fun theCornersFollowTheCurveWithSmoothEdges() {
        show()
        shot("curva")
        val image = screen()
        // At 20 dp from the top & the start, xhdpi: the first cover
        val left = 40
        val top = 40
        // Outside the curve the page is seen
        assertEquals(0, light(image, left + 2, top + 2))
        assertEquals(128, light(image, left + 40, top + 40))
        assertEquals(128, light(image, left + 1, top + 100))
        // Smooth: along the corner there are pixels half covered
        val between =
            (0 until 46).sumOf { x ->
                (0 until 46).count { y -> light(image, left + x, top + y) in 20..108 }
            }
        assertTrue("$between", between > 20)
        // The line of how far it has been watched starts where the cover does
        val bottom = top + 300 - 2
        val first = (left until left + 100).first { light(image, it, bottom) > 40 }
        assertTrue("$first", light(image, first + 3, bottom) > 200)
    }

    @Test
    fun theLineOfHowFarDoesNotLeaveTheCurve() {
        show()
        watched = 0f
        composeTestRule.waitForIdle()
        // The track is drawn whole whatever the part: only covers with no line at all tell where the curve is
        val with = mutableListOf<Bitmap>()
        listOf(.01f, .5f, 1f).forEach {
            watched = it
            composeTestRule.waitForIdle()
            with += screen()
        }
        watched = NO_LINE
        composeTestRule.waitForIdle()
        val plain = screen()
        with.forEach { image ->
            for (y in 0 until plain.height) {
                for (x in 0 until plain.width) {
                    if (light(plain, x, y) == 0) assertEquals("x $x y $y", 0, light(image, x, y))
                }
            }
        }
    }

    @Test
    fun theFocusLineIsAsThickInTheCornersWithNoGap() {
        show()
        covers.forEach { (name, _, _) ->
            composeTestRule.onNodeWithTag(name).performSemanticsAction(SemanticsActions.RequestFocus)
            composeTestRule.mainClock.advanceTimeBy(1_000)
            composeTestRule.waitForIdle()
            shot("curva_focus_$name")
        }
        composeTestRule.onNodeWithTag("upright").performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.mainClock.advanceTimeBy(1_000)
        composeTestRule.waitForIdle()
        val image = screen()
        // The card grows around its middle: 50 x 75 dp from its corner, at xhdpi
        val middle = 40 + 100 to 40 + 150

        /** The white pixels & the ones between white & grey, going from the middle out along a line */
        fun line(
            x: Float,
            y: Float,
        ): Float {
            var covered = 0f
            var inside = true
            for (step in 0 until 400) {
                val at = light(image, (middle.first + x * step).toInt(), (middle.second + y * step).toInt())
                if (inside && at > 140) inside = false
                if (!inside) {
                    // No gap: nothing dark before the line ends
                    covered += at / 255f
                    if (at < 20) break
                }
            }
            return covered * kotlin.math.hypot(x, y)
        }
        val side = line(-1f, 0f)
        val corner = line(-.5547f, -.8321f)
        assertEquals("side $side corner $corner", side, corner, 1.6f)
    }
}

private const val NO_LINE = -1f
