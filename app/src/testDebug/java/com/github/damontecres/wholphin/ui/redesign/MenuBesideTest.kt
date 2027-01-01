package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.unit.toRect
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/** The menu of a title opens beside it, whole, and covers neither it nor what is told about it */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class MenuBesideTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val screen = IntSize(960, 540)

    private fun room(
        element: IntRect,
        width: Int = 260,
        texts: List<IntRect> = emptyList(),
        rtl: Boolean = false,
    ) = menuRoom(PressedElement(element, texts), width, screen, 24, 12, rtl)

    private fun IntRect.meets(other: IntRect) = left < other.right && right > other.left && top < other.bottom && bottom > other.top

    @Test
    fun onTheRightIfThereIsRoomOtherwiseOnTheLeft() {
        assertEquals(MenuSide.RIGHT to 160, room(IntRect(48, 300, 148, 450)).run { side to x })
        assertEquals(MenuSide.LEFT to 428, room(IntRect(700, 300, 800, 450)).run { side to x })
        assertEquals(MenuSide.LEFT, room(IntRect(400, 300, 500, 450), rtl = true).side)
        // As wide as the page: below, or above when it is low
        assertEquals(MenuSide.BELOW, room(IntRect(48, 60, 912, 120)).side)
        assertEquals(MenuSide.ABOVE, room(IntRect(48, 400, 912, 460)).side)
    }

    @Test
    fun whereverTheElementIsTheMenuIsWholeAndBesideIt() {
        for (x in 0..900 step 30) {
            for (y in 40..460 step 30) {
                for (height in listOf(120, 300, 480)) {
                    val element = IntRect(x, y, minOf(x + 120, 960), minOf(y + 180, 540))
                    val text = IntRect(48, 30, 560, y - 30).takeIf { it.bottom > it.top }
                    val room = room(element, texts = listOfNotNull(text))
                    val tall = minOf(height, room.to - room.from)
                    val top = room.top(element, tall)
                    val menu = IntRect(room.x, top, room.x + 260, top + tall)
                    assertTrue("$element $menu", menu.left >= 24 && menu.right <= 936 && menu.top >= 24 && menu.bottom <= 516)
                    assertFalse("$element $menu", menu.meets(element))
                    text?.let { assertFalse("$element $menu", menu.meets(it)) }
                }
            }
        }
    }

    private fun litBounds(pressed: PressedElement) = litShape(pressed, Density(2f), LayoutDirection.Ltr).getBounds()

    @Test
    fun aKeyIsLitExactlyInItsShape() {
        val key = IntRect(100, 200, 300, 280)
        assertEquals(key.toRect(), litBounds(PressedElement(key, emptyList(), keyShaped = true)))
    }

    /** A card of 100 by 196 pixels, its image 150 high, with a line of 4 around it */
    @Test
    fun aCardIsLitUpToTheLineAroundItsGrownImageAndNotItsLabels() {
        fun card(height: Int) = coverShape(Offset(500f, 400f), IntSize(100, height), imageHeight = 150f, line = 4f)
        val scale = RedesignTokens.CARD_SCALE
        val top = 400f - 196 * scale / 2
        val shape = card(196)
        assertEquals(500f - 50 * scale, shape.image.left, .01f)
        assertEquals(500f + 50 * scale, shape.image.right, .01f)
        assertEquals(top, shape.image.top, .01f)
        assertEquals(top + 150 * scale, shape.image.bottom, .01f)
        assertEquals(4 * scale, shape.line, .01f)
        val path = litShape(PressedElement(IntRect(0, 0, 1, 1), emptyList(), cover = shape), Density(2f), LayoutDirection.Ltr)
        val lit = path.getBounds()
        // The image & the line around it, no more
        assertEquals(shape.image.left - shape.line, lit.left, .5f)
        assertEquals(shape.image.right + shape.line, lit.right, .5f)
        assertEquals(shape.image.top - shape.line, lit.top, .5f)
        // Nothing of the labels, & the same with or without them
        assertEquals(shape.image.bottom + shape.line, lit.bottom, .5f)
        assertEquals(card(150).image.height, shape.image.height, .01f)
    }

    private var open by mutableStateOf(false)
    private var entries by mutableIntStateOf(5)
    private var byKey = false

    private fun show() {
        composeTestRule.setContent {
            WholphinTheme {
                NewLook {
                    CompositionLocalProvider(
                        LocalContextMenuAsPanel provides true,
                        LocalPanelWindows provides true,
                        LocalMenuKey provides true,
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            Box(
                                Modifier
                                    .absoluteOffset(48.dp, 60.dp)
                                    .size(500.dp, 200.dp)
                                    .keptClear()
                                    .testTag("text"),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                modifier = Modifier.absoluteOffset(48.dp, 300.dp).fillMaxWidth().height(200.dp),
                            ) {
                                repeat(7) {
                                    MediaCard(
                                        width = 100.dp,
                                        height = 150.dp,
                                        onClick = {},
                                        onLongClick = { open = true },
                                        title = "Titolo $it",
                                        modifier = Modifier.testTag("card_$it"),
                                    ) {}
                                }
                            }
                        }
                        if (open) {
                            ContextMenuPopup(
                                title = "Un titolo",
                                dialogItems = List(entries) { DialogItem("Voce ${it + 1}", Icons.Default.Info) {} },
                                onDismissRequest = { open = false },
                                dismissOnClick = true,
                                fromLongClick = !byKey,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun bounds(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .boundsInWindow
            .roundToIntRect()

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(400)
        composeTestRule.waitForIdle()
    }

    private fun menuOf(card: Int): IntRect {
        composeTestRule.onNodeWithTag("card_$card").requestFocus()
        settle()
        open = true
        settle()
        return bounds("player_panel")
    }

    private fun press(key: Key) {
        composeTestRule.onNode(isFocused() and hasAnyAncestor(isDialog())).performKeyInput { pressKey(key) }
        settle()
    }

    @Test
    fun besideEachCardAndTheFocusGoesBackToIt() {
        show()
        for (card in 0..6) {
            val menu = menuOf(card)
            val element = bounds("card_$card")
            assertFalse(menu.meets(element))
            assertFalse(menu.meets(bounds("text")))
            assertTrue("$menu", menu.left >= 0 && menu.right <= 1920 && menu.bottom <= 1080)
            // Beside: as far as the gap & the padding of the panel, no more
            val gap = if (menu.left > element.right) menu.left - element.right else element.left - menu.right
            assertTrue("$card $gap", gap in 24..44)
            // No wider than what it says
            assertTrue(menu.width <= 2 * 200)
            press(Key.Menu)
            assertFalse(open)
            composeTestRule.onNodeWithTag("card_$card").assertIsFocused()
        }
    }

    @Test
    fun aLongOneScrollsInTheRoomItHas() {
        entries = 14
        show()
        val menu = menuOf(0)
        // Without the padding of the panel. Over the text, rather than in the little room under it
        assertTrue("$menu", menu.height >= 2 * (340 - 16))
        assertTrue(menu.bottom <= 1080 - 40)
        // Neither end leads to the other
        press(Key.DirectionUp)
        composeTestRule.onNode(isFocused() and hasText("Voce 1")).assertExists()
        repeat(13) { press(Key.DirectionDown) }
        composeTestRule.onNode(isFocused() and hasText("Voce 14")).assertExists()
        val last = composeTestRule.onNode(isFocused() and hasText("Voce 14")).fetchSemanticsNode().boundsInWindow
        assertTrue(last.bottom <= menu.bottom)
        press(Key.DirectionDown)
        composeTestRule.onNode(isFocused() and hasText("Voce 14")).assertExists()
        // Held, also past the end
        for ((key, last) in listOf(Key.DirectionUp to "Voce 1", Key.DirectionDown to "Voce 14")) {
            composeTestRule.onNode(isFocused() and hasAnyAncestor(isDialog())).performKeyInput {
                keyDown(key)
                advanceEventTime(3_000)
                keyUp(key)
            }
            settle()
            composeTestRule.onNode(isFocused() and hasText(last)).assertExists()
        }
    }

    @Test
    fun fromAKeyItHasAllTheHeightItNeedsWhateverTheText() {
        entries = 14
        byKey = true
        show()
        val menu = menuOf(0)
        assertTrue("$menu", menu.height >= 2 * (540 - 48 - 16))
        assertTrue("$menu", menu.top >= 2 * 24 && menu.bottom <= 1080 - 2 * 24)
    }

    @Test
    fun neverLowerThanTheLeastWhereverTheTextEnds() {
        for (y in 40..500 step 20) {
            val element = IntRect(48, y, 148, minOf(y + 180, 540))
            val room = menuRoom(PressedElement(element, listOf(IntRect(48, 20, 700, y))), 260, screen, 24, 12, lowest = 340)
            assertTrue("$y $room", room.to - room.from >= 340)
        }
    }
}

/** The page with the windows over it, as on the television */
internal fun androidx.compose.ui.test.junit4.ComposeContentTestRule.withWindows(name: String) {
    val dir = System.getenv("REDESIGN_SHOTS") ?: return
    val page =
        onAllNodes(isRoot())[0].captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, true)
    ShadowDialog
        .getLatestDialog()
        ?.takeIf { it.isShowing }
        ?.window
        ?.decorView
        ?.draw(Canvas(page))
    File(dir, "$name.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
