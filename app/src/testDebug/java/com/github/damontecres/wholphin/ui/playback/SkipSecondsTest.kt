package com.github.damontecres.wholphin.ui.playback.personal

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.preferences.DpadSeekMode
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.redesign.scene
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.jellyfin.sdk.model.api.TrickplayInfoDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/** Short presses of left & right with the controls hidden */
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SkipSecondsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var amount by mutableLongStateOf(0L)
    private var position by mutableLongStateOf(600_000L)
    private var finished by mutableIntStateOf(0)
    private lateinit var fade: SkipFade

    private var info by mutableStateOf(
        TrickplayInfoDto(
            width = 320,
            height = 180,
            tileWidth = 1,
            tileHeight = 1,
            thumbnailCount = 360,
            interval = 10_000,
            bandwidth = 0,
        ),
    )

    private fun show(sheets: Map<Int, ImageBitmap> = emptyMap()) {
        composeTestRule.setContent {
            WholphinTheme {
                NewLook(plain = true) {
                    fade = remember(amount == 0L) { SkipFade() }
                    Box(Modifier.fillMaxSize()) {
                        Image(
                            remember { scene("Il faro", 960, 540).asImageBitmap() },
                            null,
                            Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        if (amount != 0L) {
                            SkipSeconds(
                                durationMs = amount,
                                fade = fade,
                                onFinish = {
                                    finished++
                                    amount = 0L
                                },
                                lift = seekPreviewLift(DpadSeekMode.SEEKBAR_TRICKPLAY, info, DpSize(960.dp, 540.dp)),
                            )
                            DpadSeekPreview(DpadSeekMode.SEEKBAR_TRICKPLAY, position, 3_600_000L, info, sheets, fade)
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.autoAdvance = false
    }

    /** As the page adds them up */
    private fun press(delta: Long) {
        composeTestRule.runOnUiThread {
            amount = if (amount * delta < 0) delta else amount + delta
            position += delta
        }
        elapse(16)
    }

    private fun elapse(ms: Long) {
        composeTestRule.mainClock.advanceTimeBy(ms)
        composeTestRule.waitForIdle()
    }

    private fun gone() = composeTestRule.onAllNodesWithTag("skip_seconds").fetchSemanticsNodes().isEmpty()

    @Test
    fun itComesAndGoesSoftlyInTheSameTimeAsBefore() {
        show()
        press(10_000)
        assertTrue(fade.alpha.value < .5f)
        elapse(160)
        assertEquals(1f, fade.alpha.value)
        elapse(400)
        assertEquals(1f, fade.alpha.value)
        // Pressed while it leaves, it adds up & comes back from where it is
        elapse(130)
        val leaving = fade.alpha.value
        assertTrue("$leaving", leaving > 0f && leaving < 1f)
        press(10_000)
        composeTestRule.onNodeWithText("+20 s").assertIsDisplayed()
        elapse(32)
        assertTrue(fade.alpha.value >= leaving - .2f)
        elapse(600)
        assertEquals(0, finished)
        assertTrue(!gone())
        elapse(260)
        assertEquals(1, finished)
        assertTrue(gone())
        assertTrue(composeTestRule.onAllNodesWithTag("dpad_seek_bar").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theLightOfTheChevronsNeverJumps() {
        show()
        press(10_000)
        var before = List(3) { chevronLight(fade.waves.value, it) }
        val waves = mutableListOf(fade.waves.value)
        repeat(120) { frame ->
            if (frame in setOf(9, 18, 30, 33, 50)) press(10_000) else elapse(16)
            if (gone()) return@repeat
            val now = List(3) { chevronLight(fade.waves.value, it) }
            // Two frames at most from one look to the next
            now.zip(before).forEach { (a, b) -> assertTrue("$frame $before $now", abs(a - b) < .35f) }
            before = now
            waves += fade.waves.value
        }
        assertEquals(waves.sorted(), waves)
    }

    @Test
    fun theChevronsStayWhileTheTotalGrows() {
        show()
        press(10_000)
        elapse(150)
        val place = composeTestRule.onNodeWithTag("skip_seconds").getUnclippedBoundsInRoot()
        val number = composeTestRule.onNodeWithText("+10 s").getUnclippedBoundsInRoot()
        repeat(12) {
            press(10_000)
            elapse(50)
            assertEquals(place, composeTestRule.onNodeWithTag("skip_seconds").getUnclippedBoundsInRoot())
            if (it < 8) {
                val now = composeTestRule.onNodeWithText("+${(it + 2) * 10} s").getUnclippedBoundsInRoot()
                assertEquals(number.left, now.left)
                assertEquals(number.right, now.right)
            }
        }
        composeTestRule.onNodeWithText("+130 s").assertIsDisplayed()
    }

    @Test
    fun theOtherDirectionTakesTheOtherSideAtOnce() {
        show()
        press(30_000)
        elapse(200)
        press(-10_000)
        composeTestRule.onNodeWithText("−10 s").assertIsDisplayed()
        composeTestRule.onNodeWithText("+30 s").assertDoesNotExist()
        assertTrue(
            composeTestRule
                .onNodeWithTag("skip_seconds")
                .getUnclippedBoundsInRoot()
                .right.value < 200f,
        )
    }

    @Test
    fun thePreviewNeverCoversTheSeconds() {
        // At the start & at the end of the video, with a wide picture & with an old one
        for (height in listOf(134, 180, 240)) {
            info = info.copy(height = height)
            position = 20_000L
            if (height == 134) show()
            press(-10_000)
            elapse(100)
            val seconds = composeTestRule.onNodeWithText("−10 s").getUnclippedBoundsInRoot()
            val preview = composeTestRule.onNodeWithTag("dpad_seek_preview").getUnclippedBoundsInRoot()
            assertTrue("$height $seconds $preview", seconds.bottom <= preview.top)
            elapse(1000)
        }
    }

    /** White on white is told by the shadow, which stays soft & is never cut by the layer it is drawn in */
    @Test
    fun theSecondsAreReadOnWhiteAndOnBlack() {
        var ground by mutableStateOf(Color.White)
        composeTestRule.setContent {
            WholphinTheme {
                NewLook(plain = true) {
                    Box(Modifier.fillMaxSize().background(ground)) {
                        fade = remember(amount) { SkipFade() }
                        if (amount != 0L) SkipSeconds(amount, fade, {})
                    }
                }
            }
        }
        composeTestRule.mainClock.autoAdvance = false
        for (skip in listOf(30_000L, -10_000L)) {
            for (color in listOf(Color.White, Color.Black)) {
                composeTestRule.runOnUiThread {
                    ground = color
                    amount = 0L
                }
                elapse(16)
                elapse(16)
                composeTestRule.runOnUiThread { amount = skip }
                elapse(16)
                elapse(500)
                val image = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
                System.getenv("SKIP_SHOTS")?.let { dir ->
                    File(dir, "$skip-${color == Color.White}.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
                val box = composeTestRule.onNodeWithTag("skip_seconds").getUnclippedBoundsInRoot()

                fun row(y: Int) =
                    (box.left.value.toInt() until box.right.value.toInt()).map {
                        android.graphics.Color.red(image.getPixel(it, y))
                    }
                val rows = (box.top.value.toInt() - 4 until box.bottom.value.toInt() + 4).map(::row)
                if (color == Color.White) {
                    val darkest = rows.minOf { it.min() }
                    assertTrue("$skip $darkest", darkest in 90..170)
                    // It fades out before the edge: no line where the layer ends
                    listOf(rows.first(), rows.last()).forEach { assertTrue("$skip ${it.min()}", it.min() > 240) }
                } else {
                    assertTrue(rows.maxOf { it.max() } > 245)
                }
            }
        }
    }

    /** A film of it, frame by frame, only when asked for with SKIP_FILM */
    @Test
    fun film() {
        val dir = System.getenv("SKIP_FILM")
        assumeTrue(dir != null)
        // A picture for each preview
        show((50..75).associateWith { scene("Scena ${it / 2}", 320, 180).asImageBitmap() })
        val presses = mapOf(8 to 10_000L, 32 to 10_000L, 40 to 10_000L, 48 to 10_000L, 56 to 10_000L, 74 to -10_000L, 84 to -10_000L)
        repeat(125) { frame ->
            presses[frame]?.let(::press) ?: elapse(16)
            elapse(17)
            val image = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
            File(dir, "f%03d.png".format(frame)).outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
