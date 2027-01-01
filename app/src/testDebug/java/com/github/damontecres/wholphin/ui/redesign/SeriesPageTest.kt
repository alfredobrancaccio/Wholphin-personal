package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.WholphinDispatchers
import io.mockk.mockk
import io.mockk.unmockkAll
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The seasons of the series page with its view model: what is asked to the server, and what shows */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-mdpi")
@RunWith(RobolectricTestRunner::class)
class SeriesPageTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val fixture = SeriesFixture().apply { seasonCount = 8 }

    @Before
    fun setup() {
        WholphinDispatchers.IO = Dispatchers.Unconfined
        fixture.setup()
        // The first season, so that the others are all ahead
        fixture.next = fixture.episodes(1)[1]
    }

    @After
    fun tearDown() {
        unmockkAll()
        WholphinDispatchers.IO = Dispatchers.IO
    }

    private fun show() {
        val viewModel = composeTestRule.runOnUiThread { fixture.viewModel(null) }
        val actions =
            SeriesActions(
                onPlayNext = {},
                onShuffle = {},
                onShowOverview = {},
                onWatched = {},
                onFavorite = {},
                onMore = {},
                onTrailer = {},
                onSeason = viewModel::selectSeason,
                onSeasonRested = viewModel::onSeasonRested,
                onSeasonMenu = {},
                onEpisode = {},
                onEpisodeMenu = {},
                onEpisodeRested = {},
                onClickItem = {},
                onLongClickItem = {},
                onClickExtra = {},
                onClickDiscover = {},
            )
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true),
                LocalStartMargin provides 48.dp,
            ) {
                WholphinTheme {
                    val state by viewModel.state.collectAsState()
                    state.series?.let { SeriesContent(it, state, showLogos = false, actions) }
                }
            }
        }
        settle()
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

    /** An episode on screen: its image, or its name where there is none */
    private fun described(text: String) =
        composeTestRule
            .onAllNodes(hasContentDescription(text) or hasText(text), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .isNotEmpty()

    @Test
    fun aHeldKeyAsksOnlyForTheSeasonWhereItStops() {
        show()
        press(Key.DirectionDown)
        // The season beside was asked ahead
        assertEquals(listOf("S1", "S2"), fixture.asked)
        fixture.asked.clear()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.DirectionRight)
            advanceEventTime(3500)
            keyUp(Key.DirectionRight)
        }
        composeTestRule.mainClock.autoAdvance = true
        settle()
        composeTestRule.onNodeWithTag("season_7").assertIsFocused()
        // Seasons 3 to 7 were passed by: the last one, then the one beside it
        assertEquals(listOf("S8", "S7"), fixture.asked)
        assert(described("S8E1"))
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("episode_1").assertIsFocused()
    }

    @Test
    fun aSlowSeasonShowsNoEpisodeOfAnother() {
        show()
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        val gate = CompletableDeferred<Unit>()
        fixture.episodesGate = gate
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("season_2").assertIsFocused()
        listOf("S1E1", "S2E1", "S2E2").forEach { assert(!described(it)) { it } }
        composeTestRule.runOnUiThread { gate.complete(Unit) }
        settle()
        assert(described("S3E1"))
    }

    @Test
    fun fromASeasonsEndTheFocusGoesToTheSeasonBeside() {
        show()
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("episode_2").assertIsFocused()
        // Its third season, asked ahead, does not answer yet
        val gate = CompletableDeferred<Unit>()
        fixture.episodesGate = gate
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("episode_0").assertIsFocused()
        composeTestRule.onNodeWithTag("season_1").assertIsSelected()
        repeat(2) { press(Key.DirectionRight) }
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("season_2").assertIsSelected()
        press(Key.DirectionRight)
        composeTestRule.runOnUiThread { gate.complete(Unit) }
        settle()
        // Not on the first unwatched one, as opened from its name
        composeTestRule.onNodeWithTag("episode_0").assertIsFocused()
        assert(described("S3E1"))
        // Nor on the next one to see
        press(Key.DirectionLeft)
        repeat(2) { press(Key.DirectionLeft) }
        press(Key.DirectionLeft)
        composeTestRule.onNodeWithTag("season_0").assertIsSelected()
        composeTestRule.onNodeWithTag("episode_2").assertIsFocused()
        assert(described("S1E3"))
    }
}
