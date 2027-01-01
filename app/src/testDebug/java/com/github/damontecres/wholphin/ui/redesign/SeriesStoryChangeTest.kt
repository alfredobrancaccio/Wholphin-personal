package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID

/** From an episode to another: where the text comes from, and when it is not animated */
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SeriesStoryChangeTest {
    private val scale =
        object : MotionDurationScale {
            override var scaleFactor = 1f
        }

    @get:Rule
    val composeTestRule = createComposeRule(effectContext = scale)

    private var place by mutableIntStateOf(0)
    private var streams by mutableStateOf<String?>(null)
    private var held = false
    private var direction = LayoutDirection.Ltr

    private fun episode(number: Int) =
        BaseItem(
            BaseItemDto(
                id = UUID.nameUUIDFromBytes("$number".toByteArray()),
                type = BaseItemKind.EPISODE,
                name = "Episodio $number",
                overview = "Trama inventata dell'episodio $number",
                indexNumber = number,
            ),
        )

    private fun show() {
        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.size(864.dp, 220.dp)) {
                        EpisodeStory(
                            episode = episode(place),
                            streams = streams,
                            place = place,
                            moving = { true },
                            held = { held },
                            onPlotWidth = {},
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.autoAdvance = false
    }

    private fun pass(millis: Long) = composeTestRule.mainClock.advanceTimeBy(millis)

    private fun title() =
        composeTestRule
            .onNodeWithTag("story_title")
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString { it.text }

    /** How far the title, in the block, is from its place: the margin where the text starts */
    private fun shift(): Float {
        val bounds = composeTestRule.onNodeWithTag("story_title").getUnclippedBoundsInRoot()
        return if (direction == LayoutDirection.Rtl) bounds.right.value - 864f else bounds.left.value
    }

    private fun change(to: Int) {
        composeTestRule.runOnUiThread {
            place = to
            Snapshot.sendApplyNotifications()
        }
        pass(48)
    }

    /** The old text leaves on [away]'s side, the new one comes from the other */
    private fun assertSlides(
        from: Int,
        to: Int,
        away: Float,
    ) {
        change(to)
        assertEquals("Episodio $from", title())
        assertTrue("${shift()}", shift() * away > 0f)
        pass(96)
        assertEquals("Episodio $to", title())
        assertTrue("${shift()}", shift() * away < 0f)
        pass(300)
        assertEquals(0f, shift(), .01f)
    }

    private fun assertAtOnce(to: Int) {
        change(to)
        assertEquals("Episodio $to", title())
        assertEquals(0f, shift(), .01f)
    }

    @Test
    fun goingRightItComesFromTheRightAndGoingLeftFromTheLeft() {
        show()
        assertSlides(0, 1, away = -1f)
        assertSlides(1, 0, away = 1f)
    }

    @Test
    fun rightToLeftTheNextEpisodeIsOnTheLeft() {
        direction = LayoutDirection.Rtl
        show()
        // The block is aligned to the right, its layer moves as on the screen
        assertSlides(0, 1, away = 1f)
    }

    @Test
    fun aQuickChangeIsAtOnceAlsoWhileTheOneBeforeMoves() {
        show()
        change(1)
        // Still leaving
        assertAtOnce(2)
        pass(100)
        assertAtOnce(3)
        pass(300)
        assertSlides(3, 4, away = -1f)
    }

    @Test
    fun withTheKeyHeldItIsAtOnce() {
        show()
        pass(500)
        held = true
        assertAtOnce(1)
        pass(500)
        assertAtOnce(2)
    }

    @Test
    fun withSystemAnimationsOffItIsAtOnce() {
        scale.scaleFactor = 0f
        show()
        assertAtOnce(1)
    }

    @Test
    fun aLateStreamLineMovesNothing() {
        show()
        change(1)
        pass(300)
        val title = composeTestRule.onNodeWithTag("story_title").getUnclippedBoundsInRoot()
        val plot = composeTestRule.onNodeWithTag("story_plot").getUnclippedBoundsInRoot()
        composeTestRule.runOnUiThread {
            streams = "1080p  ·  Italiano 5.1"
            Snapshot.sendApplyNotifications()
        }
        repeat(8) {
            pass(16)
            assertEquals(0f, shift(), .01f)
            assertEquals(title, composeTestRule.onNodeWithTag("story_title").getUnclippedBoundsInRoot())
            assertEquals(plot, composeTestRule.onNodeWithTag("story_plot").getUnclippedBoundsInRoot())
        }
        composeTestRule.onNodeWithTag("episode_streams").assertExists()
    }
}
