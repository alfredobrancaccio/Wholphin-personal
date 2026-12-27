package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import com.github.damontecres.wholphin.services.BackdropWanted
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** Which images the full screen backdrop asks for, and how many it keeps */
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PageBackdropTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val state = PageBackdropState()
    private val wanted = MutableStateFlow<BackdropWanted?>(null)
    private val asked = mutableListOf<String>()
    private val late = mutableMapOf<String, CompletableDeferred<Unit>>()
    private lateinit var scope: CoroutineScope

    @Before
    fun start() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            scope = rememberCoroutineScope()
            PageBackdropImages(state)
        }
        scope.launch {
            state.follow(wanted, scope) {
                asked += it.itemId
                late[it.itemId]?.await()
                if (it.itemId ==
                    "none"
                ) {
                    null
                } else {
                    BackdropImage(it.itemId, Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888).asImageBitmap())
                }
            }
        }
        elapse(50)
    }

    private fun elapse(ms: Long) {
        composeTestRule.mainClock.advanceTimeBy(ms)
        composeTestRule.waitForIdle()
    }

    private fun want(id: String) {
        wanted.value = BackdropWanted(id) { _, _ -> id }
        elapse(32)
    }

    /** The images there are, the ones fading away with a minus */
    private fun shown() = state.layers.map { (if (it.goal == 0f) "-" else "") + it.image.itemId }

    @Test
    fun theFirstIsNotWaitedForAndTheNextComesInAsSoonAsTheFocusRests() {
        want("a")
        assertEquals(listOf("a"), asked)
        elapse(500)
        assertEquals(listOf("a"), shown())
        want("b")
        elapse(BACKDROP_REST_MS)
        assertEquals("b", shown().last())
        elapse(500)
        assertEquals(listOf("b"), shown())
        assertEquals(
            1f,
            state.layers
                .single()
                .alpha.value,
        )
    }

    @Test
    fun theImageGoesAtTheFirstMoveAndItsColorsStay() {
        want("a")
        elapse(500)
        val colors = state.colors
        want("b")
        // At once, not when the next one is ready
        assertEquals(listOf("-a"), shown())
        assertTrue(state.layers[0].alpha.value < 1f)
        for (id in listOf("c", "d", "e")) {
            want(id)
            elapse(110)
        }
        assertEquals(emptyList<String>(), shown())
        assertEquals(colors, state.colors)
        // None of the titles passed by was asked for
        elapse(1000)
        assertEquals(listOf("a", "e"), asked)
        assertEquals(listOf("e"), shown())
        assertTrue(state.colors != colors)
    }

    @Test
    fun aLateImageLeavesTheColorsOfTheLastOne() {
        want("a")
        elapse(500)
        val colors = state.colors
        late["b"] = CompletableDeferred()
        want("b")
        elapse(5000)
        assertEquals(emptyList<String>(), shown())
        assertEquals(colors, state.colors)
        // No longer wanted before it was ready: it never shows
        want("c")
        late["b"]!!.complete(Unit)
        elapse(1000)
        assertEquals(listOf("c"), shown())
    }

    @Test
    fun backBeforeItHasGone() {
        want("a")
        elapse(500)
        want("b")
        elapse(60)
        want("a")
        elapse(500)
        assertEquals(listOf("a"), shown())
        assertEquals(
            1f,
            state.layers
                .single()
                .alpha.value,
        )
        assertEquals(listOf("a"), asked)
    }

    @Test
    fun neverMoreThanTwoImages() {
        val random = Random(7)
        want("a")
        repeat(200) {
            want("t${random.nextInt(5)}")
            repeat(random.nextInt(40)) {
                elapse(16)
                assertTrue("${shown()}", state.layers.size <= 2)
            }
        }
        want("z")
        elapse(2000)
        assertEquals(listOf("z"), shown())
    }

    @Test
    fun withoutAnImageTheColorsAndWithoutATitleThePlainBackground() {
        want("a")
        elapse(500)
        want("none")
        elapse(1000)
        assertEquals(emptyList<String>(), shown())
        assertTrue(!state.isEmpty)
        wanted.value = null
        elapse(1000)
        assertTrue(state.isEmpty)
        want("b")
        elapse(1000)
        assertEquals(listOf("b"), shown())
        state.drop()
        assertTrue(state.isEmpty)
    }

    /** Whatever the image, what is behind the page is neither black nor white, and has its hue */
    @Test
    fun theColorsAreTheOnesOfTheImage() {
        val image = Bitmap.createBitmap(192, 108, Bitmap.Config.ARGB_8888)
        image.eraseColor(0xFF04060A.toInt())
        Canvas(image).drawRect(96f, 0f, 192f, 108f, Paint().apply { color = 0xFFFF9020.toInt() })
        val colors = imageColors(image)
        assertTrue(colors.width <= 128)
        val left = Color(colors.getPixel(2, colors.height / 2))
        val right = Color(colors.getPixel(colors.width - 3, colors.height / 2))
        assertTrue("$left", maxOf(left.red, left.green, left.blue) > .12f)
        assertTrue("$right", right.red > right.blue + .3f && right.luminance() < .4f)
    }

    @Test
    fun theVeilIsDarkWhateverTheImage() {
        listOf(0xFFFF2020, 0xFFFFFFFF, 0xFF20FF40, 0xFF000000).forEach { color ->
            val image = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(color.toInt()) }
            val veil: Color = veilColor(image)
            assertTrue("$veil", veil.luminance() < .01f)
        }
    }
}
