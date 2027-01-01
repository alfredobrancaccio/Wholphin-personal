package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import androidx.activity.ComponentDialog
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.LayoutDirection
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
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.redesign.menu.UnderTheMainMenu
import com.github.damontecres.wholphin.ui.redesign.menu.mainMenuOpen
import com.github.damontecres.wholphin.ui.redesign.menu.pressMenuKey
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.LocalSpoilers
import com.github.damontecres.wholphin.ui.util.Spoilers
import com.github.damontecres.wholphin.util.DataLoadingState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes

private fun uuid(name: String) = UUID.nameUUIDFromBytes(name.toByteArray())

/** The new series page: entries, seasons, story, commands and focus */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SeriesContentTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var shots = false
    private var spoilers = Spoilers()
    private var seasonsOpen = false
    private var slow = false
    private var underMenu = false
    private var rtl = false

    /** How many episodes a season has */
    private var perSeason = 6

    private fun arrived(
        season: Int,
        episode: Int = 2,
    ) = state.copy(
        season = season,
        episodes = episodes(season + 1, perSeason),
        episodesSeason = seasons[season].id,
        episodesLoading = false,
        entry = SeriesEntry((state.entry?.id ?: 0) + 1, episode, focus = false),
    )

    private fun described(text: String) = composeTestRule.onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()

    private var menu by mutableStateOf<ContextMenu?>(null)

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
    fun reset() {
        Logos.clear()
        SingletonImageLoader.reset()
    }

    private fun artwork(url: String): Bitmap {
        val (width, height) =
            when {
                "backdrop" in url -> 960 to 540
                "item" in url -> 320 to 180
                else -> 200 to 300
            }
        return scene(url, width, height)
    }

    private fun shot(name: String) {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        composeTestRule.waitForIdle()
        // The backdrop's fade starts when it is first drawn and follows the real clock, not the test's one
        composeTestRule.onRoot().captureToImage()
        Thread.sleep(900L)
        composeTestRule.mainClock.advanceTimeBy(100)
        composeTestRule.waitForIdle()
        val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun item(
        name: String,
        type: BaseItemKind,
        season: Int? = null,
        number: Int? = null,
        positionMinutes: Int = 0,
        unwatched: Int? = null,
    ) = BaseItem(
        BaseItemDto(
            id = uuid(name),
            type = type,
            name = name,
            overview = "Trama di $name",
            seriesName = "Le maree",
            parentIndexNumber = season,
            indexNumber = number,
            runTimeTicks = 50.minutes.inWholeMilliseconds * 10_000,
            userData =
                UserItemDataDto(
                    playbackPositionTicks = positionMinutes.minutes.inWholeMilliseconds * 10_000,
                    unplayedItemCount = unwatched,
                    playCount = 0,
                    isFavorite = false,
                    played = false,
                    key = name,
                    itemId = uuid(name),
                ),
        ),
    )

    private fun episodes(
        season: Int,
        count: Int = 6,
    ) = (1..count).map { item("Episodio $season-$it", BaseItemKind.EPISODE, season, it) }

    private var series = item("Le maree", BaseItemKind.SERIES)
    private var seasons =
        listOf(
            item("Stagione 1", BaseItemKind.SEASON, number = 1, unwatched = 3),
            item("Stagione 2", BaseItemKind.SEASON, number = 2),
        )
    private val first = episodes(1)

    private fun person(
        name: String,
        type: PersonKind = PersonKind.ACTOR,
        role: String? = "Parte di $name",
    ) = Person(uuid(name), name, role, type, null, false)

    private var state by mutableStateOf(
        SeriesPageState(
            loading = DataLoadingState.Success(series),
            seasons = seasons,
            episodes = first,
            episodesSeason = seasons[0].id,
            entry = SeriesEntry(1, 1, focus = false),
            nextUp = first[1],
        ),
    )

    private val calls = mutableListOf<String>()
    private val rested = mutableListOf<String>()

    private val actions =
        SeriesActions(
            onPlayNext = { calls += "next" },
            onShuffle = { calls += "shuffle" },
            onShowOverview = { calls += "overview" },
            onWatched = { calls += "watched" },
            onFavorite = { calls += "favorite" },
            onMore = { calls += "more" },
            onTrailer = {},
            onSeason = {
                calls += "season $it"
                // What the view model does with a season whose episodes are ready, or not
                if (seasonsOpen && it != state.season) {
                    state =
                        if (slow) {
                            state.copy(
                                season = it,
                                episodes = EpisodePlaces,
                                episodesSeason = seasons[it].id,
                                episodesLoading = true,
                            )
                        } else {
                            arrived(it)
                        }
                }
            },
            onSeasonMenu = { calls += "menu ${it.name}" },
            onEpisode = { calls += "play ${it.name}" },
            onEpisodeMenu = { calls += "menu ${it.name}" },
            onEpisodeRested = { rested += it.name!! },
            onClickItem = {},
            onLongClickItem = {},
            onClickExtra = {},
            onClickDiscover = {},
        )

    private val imageUrlService =
        mockk<ImageUrlService>(relaxed = true) {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers { "item/${firstArg<BaseItem>().id}" }
        }

    private val page: @androidx.compose.runtime.Composable () -> Unit = {
        CompositionLocalProvider(LocalImageUrlService provides imageUrlService, LocalSpoilers provides spoilers) {
            WholphinTheme {
                val colors = MaterialTheme.colorScheme
                CompositionLocalProvider(LocalContentColor provides colors.onSurface, LocalStartMargin provides 48.dp) {
                    menu?.let {
                        CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
                            ContextMenuDialog(
                                onDismissRequest = { menu = null },
                                getMediaSource = null,
                                preferredSubtitleLanguage = null,
                                contextMenu = it,
                            )
                        }
                    }
                    val content: @androidx.compose.runtime.Composable () -> Unit = {
                        Stage("series".takeIf { shots }) {
                            UnderThePage()
                            SeriesContent(
                                series,
                                state,
                                showLogos = false,
                                actions,
                            )
                        }
                    }
                    val direction = if (rtl) LayoutDirection.Rtl else LocalLayoutDirection.current
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        if (underMenu) UnderTheMainMenu { content() } else content()
                    }
                }
            }
        }
    }

    private fun show() {
        composeTestRule.setContent(page)
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(800)
        composeTestRule.waitForIdle()
    }

    @Test
    fun onTheEpisodesTheStorySlidesOnceAndNotWithTheKeyHeld() {
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { keyDown(Key.DirectionRight) }
        composeTestRule.mainClock.advanceTimeBy(80)
        assertEquals("Episodio 1-2", storyTitle())
        assertTrue(left("story_title") < 96f)
        composeTestRule.mainClock.advanceTimeBy(64)
        assertEquals("Episodio 1-3", storyTitle())
        assertTrue(left("story_title") > 96f)
        // Held down: the repeats change the text at once
        composeTestRule.onRoot().performKeyInput { advanceEventTime(900) }
        composeTestRule.mainClock.advanceTimeBy(48)
        assertEquals(96f, left("story_title"), .01f)
        composeTestRule.onRoot().performKeyInput { keyUp(Key.DirectionRight) }
        composeTestRule.mainClock.autoAdvance = true
    }

    @Test
    fun theSeasonNameIsOnTheMarginOfTitleAndEpisodes() {
        show()
        val season = composeTestRule.onNodeWithText("Stagione 1", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(48f, season.left.value, 0.6f)
        val tab = composeTestRule.onNodeWithTag("season_0").getUnclippedBoundsInRoot()
        assertEquals(36f, tab.left.value, 0.6f)
    }

    /** On the first episode of the first of [count] seasons, with [episodes] each */
    private fun onTheFirstEpisode(
        count: Int = 2,
        episodes: Int = 6,
    ) {
        seasonsOpen = true
        perSeason = episodes
        seasons = (1..count).map { item("Stagione $it", BaseItemKind.SEASON, number = it) }
        state =
            state.copy(
                seasons = seasons,
                episodes = episodes(1, episodes),
                episodesSeason = seasons[0].id,
                entry = SeriesEntry(1, 0, focus = true),
            )
        show()
        focused("episode_0")
    }

    private fun chosenSeason(index: Int) = composeTestRule.onNodeWithTag("season_$index").assertIsSelected()

    /** The focus is on an episode: nothing of the series has come back */
    private fun onEpisode(
        season: Int,
        episode: Int,
    ) {
        focused("episode_$episode")
        chosenSeason(season - 1)
        assertEquals("Episodio $season-${episode + 1}", storyTitle())
        assert(!exists("control_shuffle"))
        assert(!shown("Le maree"))
    }

    private fun hold(key: Key) {
        composeTestRule.onRoot().performKeyInput {
            keyDown(key)
            advanceEventTime(4000)
            keyUp(key)
        }
        settle()
    }

    @Test
    fun rightOnTheLastEpisodeAndLeftOnTheFirstGoToTheSeasonBeside() {
        onTheFirstEpisode()
        press(List(5) { Key.DirectionRight })
        onEpisode(1, 5)
        press(Key.DirectionRight)
        onEpisode(2, 0)
        // Wherever one was in the season before
        press(Key.DirectionLeft)
        onEpisode(1, 5)
        press(List(3) { Key.DirectionLeft })
        press(listOf(Key.DirectionUp, Key.DirectionRight, Key.DirectionDown))
        onEpisode(2, 0)
        press(Key.DirectionLeft)
        onEpisode(1, 5)
    }

    @Test
    fun acrossSeasonsTheStoryGoesTheWayOneIsGoing() {
        onTheFirstEpisode()
        press(List(5) { Key.DirectionRight })
        // To the first episode of the next season, yet forward: the old text leaves to the left
        assertStoryLeaves(Key.DirectionRight, -1f)
        assertStoryLeaves(Key.DirectionLeft, 1f)
    }

    private fun assertStoryLeaves(
        key: Key,
        way: Float,
    ) {
        val rest = left("story_title")
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        composeTestRule.mainClock.advanceTimeBy(48)
        assertTrue("${left("story_title") - rest}", (left("story_title") - rest) * way > 0f)
        composeTestRule.mainClock.autoAdvance = true
        settle()
        assertEquals(rest, left("story_title"), .01f)
    }

    @Test
    fun aHeldKeyStopsAtTheEndOfTheSeason() {
        onTheFirstEpisode(count = 3)
        hold(Key.DirectionRight)
        onEpisode(1, 5)
        assertEquals(emptyList<String>(), calls)
        // A new press goes on, and held it stays where it has arrived
        hold(Key.DirectionRight)
        onEpisode(2, 0)
        assertEquals(listOf("season 1"), calls)
        hold(Key.DirectionRight)
        onEpisode(2, 5)
        hold(Key.DirectionLeft)
        onEpisode(2, 0)
        hold(Key.DirectionLeft)
        onEpisode(1, 5)
    }

    @Test
    fun atTheEndsOfTheSeriesNothingChanges() {
        underMenu = true
        onTheFirstEpisode()
        press(Key.DirectionLeft)
        assert(composeTestRule.mainMenuOpen())
        // To the menu's window: towards the page, it closes
        composeTestRule.onAllNodes(isRoot())[1].performKeyInput { pressKey(Key.DirectionRight) }
        settle()
        onEpisode(1, 0)
        press(List(6) { Key.DirectionRight })
        onEpisode(2, 0)
        // Only the first season's first episode opens the menu
        press(Key.DirectionLeft)
        onEpisode(1, 5)
        assert(!composeTestRule.mainMenuOpen())
        press(List(7) { Key.DirectionRight })
        onEpisode(2, 5)
        calls.clear()
        press(Key.DirectionRight)
        onEpisode(2, 5)
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun seasonsOfASingleEpisode() {
        onTheFirstEpisode(count = 3, episodes = 1)
        press(Key.DirectionRight)
        onEpisode(2, 0)
        press(Key.DirectionRight)
        onEpisode(3, 0)
        press(Key.DirectionLeft)
        onEpisode(2, 0)
    }

    @Test
    fun whileTheSeasonLoadsNoKeyGoesAnywhere() {
        underMenu = true
        onTheFirstEpisode(count = 3)
        press(List(5) { Key.DirectionRight })
        slow = true
        calls.clear()
        press(Key.DirectionRight)
        press(listOf(Key.DirectionRight, Key.DirectionLeft, Key.DirectionLeft, Key.DirectionCenter))
        press(Key.Menu)
        hold(Key.DirectionLeft)
        assertEquals(listOf("season 1"), calls)
        assert(!composeTestRule.mainMenuOpen())
        assert(!exists("control_shuffle"))
        assertEquals(1, composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().size)
        state = arrived(1)
        settle()
        onEpisode(2, 0)
        // Backwards: on the last one
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        assert(!composeTestRule.mainMenuOpen())
        state = arrived(0)
        settle()
        onEpisode(1, 5)
    }

    @Test
    fun goneUpWhileLoadingTheFocusStaysThere() {
        onTheFirstEpisode()
        press(List(5) { Key.DirectionRight })
        slow = true
        press(listOf(Key.DirectionRight, Key.DirectionUp))
        focused("season_1")
        state = arrived(1)
        settle()
        focused("season_1")
    }

    @Test
    fun onALoadingSeasonBackwardsDoesNotOpenTheMenu() {
        underMenu = true
        onTheFirstEpisode(count = 3)
        slow = true
        // By the names, then down before the episodes are there
        press(listOf(Key.DirectionUp, Key.DirectionRight, Key.DirectionDown))
        focused("episode_0")
        press(Key.DirectionLeft)
        hold(Key.DirectionLeft)
        assert(!composeTestRule.mainMenuOpen())
        focused("episode_0")
    }

    private fun exists(
        tag: String,
        index: Int,
    ) = composeTestRule.onAllNodesWithTag("${tag}_$index").fetchSemanticsNodes().isNotEmpty()

    private fun cardLefts() =
        (0..9)
            .filter { exists("episode", it) }
            .associateWith {
                composeTestRule
                    .onNodeWithTag("episode_$it")
                    .fetchSemanticsNode()
                    .positionInRoot.x
            }

    /** Milliseconds from [key] until the old cards have gone, & until the new ones are still */
    private fun durationOf(key: Key): Pair<Int, Int> {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        var gone = 0
        var still = 0
        var before = cardLefts()
        for (frame in 1..80) {
            composeTestRule.mainClock.advanceTimeByFrame()
            val now = cardLefts()
            if (exists("leaving_episode")) gone = (frame + 1) * 16
            if (now != before) still = frame * 16
            before = now
        }
        composeTestRule.mainClock.autoAdvance = true
        settle()
        return gone to still
    }

    @Test
    fun theArrowsChangeSeasonAsLongAsTheNamesDo() {
        onTheFirstEpisode(count = 3)
        // By the names, forwards & backwards
        press(listOf(Key.DirectionUp))
        val namesForward = durationOf(Key.DirectionRight)
        val namesBack = durationOf(Key.DirectionLeft)
        // By the arrows, from the last episode & from the first
        press(listOf(Key.DirectionDown))
        press(List(5) { Key.DirectionRight })
        onEpisode(1, 5)
        val forward = durationOf(Key.DirectionRight)
        onEpisode(2, 0)
        val back = durationOf(Key.DirectionLeft)
        onEpisode(1, 5)
        println("Season change, ms (old gone, new still): names $namesForward $namesBack, arrows $forward $back")
        listOf(forward to namesForward, back to namesBack).forEach { (arrows, names) ->
            assertEquals(names.first.toFloat(), arrows.first.toFloat(), 32f)
            assertEquals(names.second.toFloat(), arrows.second.toFloat(), 64f)
            assert(arrows.second in 500..760) { "$arrows" }
        }
    }

    private fun cardLeft(index: Int) = cardLefts().getValue(index)

    /** On the last episode of the first season, right to a season which does not answer */
    private fun crossingToALateSeason() {
        onTheFirstEpisode(count = 3)
        press(List(5) { Key.DirectionRight })
        slow = true
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
    }

    /** Frame by frame, each one laid out before the next */
    private fun leftAfter(frames: Int) =
        (1..frames)
            .map {
                composeTestRule.mainClock.advanceTimeByFrame()
                cardLeft(0)
            }.last()

    private fun inPlace(): Float {
        composeTestRule.mainClock.autoAdvance = true
        settle()
        return cardLeft(0)
    }

    @Test
    fun aSeasonArrivingSoonComesInWithoutEmptyPlaces() {
        crossingToALateSeason()
        composeTestRule.mainClock.advanceTimeBy(240)
        val hidden = cardLeft(0)
        state = arrived(1)
        val coming = leftAfter(frames = 7)
        val place = inPlace()
        onEpisode(2, 0)
        // Held at the start of its way until then, and coming in from there
        assert(hidden > place + 200) { "$hidden $place" }
        assert(coming > place + 50 && coming < hidden) { "$coming $place $hidden" }
    }

    @Test
    fun aSeasonArrivingLateShowsEmptyPlacesThenComesIn() {
        crossingToALateSeason()
        composeTestRule.mainClock.advanceTimeBy(240)
        val hidden = cardLeft(0)
        composeTestRule.mainClock.advanceTimeBy(1_200)
        val empty = cardLeft(0)
        state = arrived(1)
        val coming = leftAfter(frames = 7)
        val place = inPlace()
        onEpisode(2, 0)
        assert(hidden > place + 200) { "$hidden $place" }
        assertEquals(place, empty, 16f)
        assert(coming > place + 50) { "$coming $place" }
    }

    private fun intoASeasonWithNothing(failed: Boolean) {
        onTheFirstEpisode()
        press(List(5) { Key.DirectionRight })
        slow = true
        press(Key.DirectionRight)
        state = state.copy(episodes = emptyList(), episodesLoading = false, episodesFailed = failed)
        settle()
        focused("season_1")
        press(Key.DirectionLeft)
        focused("season_0")
    }

    @Test
    fun anEmptySeasonGivesTheFocusToItsName() = intoASeasonWithNothing(failed = false)

    @Test
    fun aSeasonWhichFailsGivesTheFocusToItsName() = intoASeasonWithNothing(failed = true)

    @Test
    fun rightToLeftTheDirectionsAreTheOtherWayRound() {
        rtl = true
        onTheFirstEpisode()
        press(List(5) { Key.DirectionLeft })
        onEpisode(1, 5)
        press(Key.DirectionLeft)
        onEpisode(2, 0)
        press(Key.DirectionRight)
        onEpisode(1, 5)
    }

    private fun press(keys: List<Key>) =
        keys.forEach { key ->
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            settle()
        }

    private fun press(key: Key) = press(listOf(key))

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun exists(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun shown(text: String) = composeTestRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun storyTitle() =
        composeTestRule
            .onAllNodesWithTag("story_title")
            .fetchSemanticsNodes()
            .single()
            .config[SemanticsProperties.Text]
            .joinToString { it.text }

    private fun left(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .positionInRoot.x

    @Test
    fun fromTheLibraryTheFocusIsOnResume() {
        show()
        focused("resume_button")
        assert(shown("Riproduci S1 E2"))
        // The row is already on that episode, which is visible without moving
        assert(exists("episode_1"))
        assertEquals("Le maree", storyTitle())
    }

    @Test
    fun fromAnEpisodeTheFocusIsOnIt() {
        state = state.copy(entry = SeriesEntry(1, 3, focus = true))
        show()
        focused("episode_3")
        assertEquals("Episodio 1-4", storyTitle())
        // The episode has the place of the series' name & commands
        assert(!shown("Le maree"))
        assert(!exists("control_shuffle"))
        press(Key.DirectionCenter)
        assertEquals(listOf("play Episodio 1-4"), calls)
    }

    @Test
    fun goingDownAndUp() {
        show()
        press(Key.DirectionDown)
        focused("season_0")
        assertEquals("Le maree", storyTitle())
        press(Key.DirectionDown)
        focused("episode_1")
        assertEquals("Episodio 1-2", storyTitle())
        press(Key.DirectionRight)
        focused("episode_2")
        assert(shown("Trama di Episodio 1-3"))
        press(Key.DirectionUp)
        focused("season_0")
        press(Key.DirectionDown)
        focused("episode_2")
        press(listOf(Key.DirectionUp, Key.DirectionUp))
        focused("resume_button")
        press(listOf(Key.DirectionUp, Key.DirectionCenter))
        assertEquals(listOf("overview"), calls)
    }

    @Test
    fun aSimilarSeriesTellsTheWholeStory() {
        state = state.copy(similar = listOf("Le isole", "Il porto").map { item(it, BaseItemKind.SERIES) })
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown))
        focused("card_similar_0")
        assertEquals("Le isole", storyTitle())
        assert(shown("Trama di Le isole"))
        press(Key.DirectionRight)
        assertEquals("Il porto", storyTitle())
        assert(shown("Trama di Il porto"))
    }

    /** Episodes & similar titles move only sideways, from the seasons to the episodes too */
    @Test
    fun alongARowItsHeightDoesNotChange() {
        state = state.copy(episodes = episodes(1, 12), similar = List(9) { item("Serie ${it + 1}", BaseItemKind.SERIES) })
        show()
        press(Key.DirectionDown)
        val before =
            composeTestRule
                .onNodeWithTag("lift_row_episodes")
                .fetchSemanticsNode()
                .positionInRoot.y
        assertEquals(setOf(before), composeTestRule.topsWhile("lift_row_episodes", Key.DirectionDown, 50).toSet())
        for (row in listOf("lift_row_episodes", "lift_row_similar")) {
            for ((key, held) in listOf(Key.DirectionRight to 50L, Key.DirectionLeft to 50L, Key.DirectionRight to 1500L)) {
                val top =
                    composeTestRule
                        .onNodeWithTag(row)
                        .fetchSemanticsNode()
                        .positionInRoot.y
                assertEquals("$row $key $held", setOf(top), composeTestRule.topsWhile(row, key, held).toSet())
            }
            if (row == "lift_row_episodes") press(Key.DirectionDown)
        }
    }

    private val sentence = "La tempesta isola il villaggio e il vecchio registro del faro torna alla luce. "

    private fun plots(vararg times: Int) {
        state =
            state.copy(
                episodes =
                    state.episodes.mapIndexed { index, episode ->
                        episode?.copy(data = episode.data.copy(overview = sentence.repeat(times.getOrElse(index) { 1 })))
                    },
            )
    }

    private fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    /** The plot is whole lines, as wide as it takes, under a title which never moves, above the seasons */
    private fun checkPlot(name: String): Float {
        val plot = bounds("story_plot")
        val season = bounds("season_0")
        assertTrue("$name ${plot.bottom} ${season.top}", plot.bottom <= season.top)
        val lines = (plot.bottom - plot.top).value / 23f
        // The first & the last line are trimmed by a few dp
        assertEquals(name, lines.roundToInt().toFloat(), lines, .25f)
        assertEquals(name, 36f, bounds("story_title").top.value, 1f)
        return (plot.right - plot.left).value
    }

    @Test
    fun theWholePlotOfTheEpisodeFitsAboveTheSeasons() {
        plots(1, 5, 9, 30)
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        press(Key.DirectionLeft)
        val widths =
            listOf("corta", "media", "lunga", "troppo").map { name ->
                checkPlot(name).also {
                    shot("serie_trama_$name")
                    press(Key.DirectionRight)
                }
            }
        assertTrue("$widths", widths[0] <= 500f)
        assertTrue("$widths", widths[2] > 500f)
        assertEquals("$widths", 760f, widths[3], 1f)
    }

    @Test
    fun theCommandsLeaveTheirPlaceAndComeBack() {
        show()
        shot("serie_comandi")
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        focused("episode_1")
        assert(!exists("control_more"))
        assert(!shown("Le maree"))
        press(Key.DirectionUp)
        focused("season_0")
        shot("serie_stagioni")
        assert(exists("control_more"))
        assert(shown("Le maree"))
        press(Key.DirectionUp)
        focused("resume_button")
    }

    @Test
    fun openedOnAnEpisodeItIsAtOnceAsWithTheFocusThere() {
        state = state.copy(entry = SeriesEntry(1, 3, focus = true))
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent(page)
        // Far less than the change takes
        repeat(6) { composeTestRule.mainClock.advanceTimeByFrame() }
        assertEquals("Episodio 1-4", storyTitle())
        assert(!exists("control_shuffle"))
        composeTestRule.mainClock.autoAdvance = true
    }

    @Test
    @Config(qualifiers = "it-w960dp-h540dp-land-xhdpi", fontScale = 1.3f)
    fun withLargeFontsThePlotStillFits() {
        plots(1, 30)
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        assertTrue(bounds("story_plot").bottom <= bounds("season_0").top)
    }

    @Test
    @Config(qualifiers = "ar-ldrtl-w960dp-h540dp-land-xhdpi")
    fun rightToLeftTheEpisodeStartsFromTheRight() {
        plots(1, 30)
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        assertEquals(912f, bounds("story_title").right.value, 1f)
        assertEquals(912f, bounds("story_plot").right.value, 1f)
        assertTrue(bounds("story_plot").bottom <= bounds("season_0").top)
    }

    @Test
    fun resumeIsAsWideAsItsLabel() {
        state = state.copy(nextUp = null)
        show()
        val at = left("control_shuffle")
        state = state.copy(nextUp = item("Iniziato", BaseItemKind.EPISODE, 2, 6, positionMinutes = 20))
        settle()
        assert(shown("Riprendi S2 E6"))
        assert(shown("30 min rimasti"))
        assert(left("control_shuffle") > at)
        state = state.copy(nextUp = null)
        settle()
        assert(shown("Riproduci"))
        assert(!shown("S2 E6"))
        assertEquals(at, left("control_shuffle"), .5f)
        // Focused, it stays within the page's margin
        assertEquals(
            48f,
            composeTestRule
                .onNodeWithTag("resume_button")
                .getUnclippedBoundsInRoot()
                .left.value,
            1f,
        )
        press(Key.DirectionCenter)
        assertEquals(listOf("next"), calls)
    }

    @Test
    fun theFocusAloneOpensASeasonAndDownGoesToItsEpisode() {
        seasonsOpen = true
        show()
        press(listOf(Key.DirectionDown, Key.DirectionRight))
        focused("season_1")
        assertEquals(listOf("season 1"), calls)
        assert(described("Episodio 2-3"))
        assert(!described("Episodio 1-2"))
        press(Key.DirectionDown)
        focused("episode_2")
        assertEquals("Episodio 2-3", storyTitle())
        press(Key.DirectionUp)
        focused("season_1")
        press(Key.DirectionCenter)
        focused("episode_2")
        // Back on a season, it is as it was left
        press(listOf(Key.DirectionRight, Key.DirectionUp, Key.DirectionLeft))
        focused("season_0")
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        focused("episode_3")
    }

    /** The page opened on an episode whose season has not answered yet */
    private fun stillLoading() {
        state = state.copy(season = 1, episodes = EpisodePlaces, episodesSeason = seasons[1].id, episodesLoading = true, entry = null)
    }

    private fun episodeArrives() {
        state = arrived(1).copy(entry = SeriesEntry(1, 3, focus = true))
        settle()
    }

    private fun focusByItself(tag: String) {
        composeTestRule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.RequestFocus)
        settle()
        focused(tag)
    }

    @Test
    fun aSlowEpisodeStillTakesTheFocus() {
        stillLoading()
        show()
        composeTestRule.mainClock.advanceTimeBy(5_000)
        episodeArrives()
        focused("episode_3")
    }

    @Test
    fun aFocusMovedWithoutAKeyStillGoesToTheEpisode() {
        stillLoading()
        show()
        focusByItself("season_1")
        episodeArrives()
        focused("episode_3")
    }

    @Test
    fun aKeyPressedWhileLoadingKeepsTheFocusThere() {
        stillLoading()
        show()
        press(Key.DirectionRight)
        val there = composeTestRule.onNode(isFocused()).fetchSemanticsNode().id
        episodeArrives()
        assertEquals(there, composeTestRule.onNode(isFocused()).fetchSemanticsNode().id)
    }

    @Test
    fun aSlowSeasonShowsNoOldEpisode() {
        seasonsOpen = true
        slow = true
        show()
        press(listOf(Key.DirectionDown, Key.DirectionRight))
        focused("season_1")
        assert(!described("Episodio 1-2"))
        assert(!exists("leaving_episode"))
        // Its places take the focus, which stays there when the episodes arrive
        press(Key.DirectionDown)
        focused("episode_0")
        state = arrived(1)
        settle()
        focused("episode_2")
        assertEquals("Episodio 2-3", storyTitle())
    }

    @Test
    fun theOldEpisodesLeaveAndAFurtherChangeDoesNotAddUp() {
        seasonsOpen = true
        show()
        press(Key.DirectionDown)
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        composeTestRule.mainClock.advanceTimeBy(60)
        val leaving = composeTestRule.onAllNodesWithTag("leaving_episode").fetchSemanticsNodes().size
        assert(leaving > 0) { "Nothing leaving" }
        // Back before the new ones have shown: only one season's cards are ever leaving
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        composeTestRule.mainClock.advanceTimeBy(60)
        assert(composeTestRule.onAllNodesWithTag("leaving_episode").fetchSemanticsNodes().size <= leaving)
        composeTestRule.mainClock.autoAdvance = true
        settle()
        assert(!exists("leaving_episode"))
        focused("season_0")
    }

    @Test
    fun aSeasonWhichArrivesLateDoesNotStealTheFocus() {
        seasonsOpen = true
        slow = true
        show()
        press(listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionUp))
        focused("resume_button")
        state = arrived(1)
        settle()
        focused("resume_button")
    }

    @Test
    fun aSeasonWhichFailsShowsAMessage() {
        state = state.copy(similar = listOf(item("Simile", BaseItemKind.SERIES)))
        show()
        press(listOf(Key.DirectionDown, Key.DirectionRight))
        state = state.copy(season = 1, episodes = emptyList(), episodesSeason = seasons[1].id, episodesFailed = true)
        settle()
        focused("season_1")
        assert(exists("episodes_failed"))
        // The rest of the page works
        press(Key.DirectionDown)
        focused("card_similar_0")
        press(Key.DirectionUp)
        focused("season_1")
    }

    @Test
    fun theSeriesSaysItsSeasonsAndNeverWhenItEnds() {
        series = BaseItem(series.data.copy(productionYear = 2019, officialRating = "14+"))
        state = state.copy(loading = DataLoadingState.Success(series))
        show()
        assert(shown("2 stagioni"))
        assert(shown("2019"))
        assert(shown("14+"))
        assert(!shown("Termina"))
        assert(!shown("50m"))
    }

    @Test
    fun onlyTheEpisodeWhereTheFocusRestsIsAskedFor() {
        state = state.copy(episodes = episodes(1, 30), entry = SeriesEntry(1, 0, focus = true))
        show()
        rested.clear()
        composeTestRule.mainClock.autoAdvance = false
        repeat(20) {
            composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
            composeTestRule.mainClock.advanceTimeBy(100)
        }
        composeTestRule.mainClock.autoAdvance = true
        settle()
        assertEquals(listOf("Episodio 1-21"), rested)
    }

    @Test
    fun longPressOnSeasonsAndEpisodes() {
        show()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("season_0").performSemanticsAction(SemanticsActions.OnLongClick)
        composeTestRule.onNodeWithTag("episode_1").performSemanticsAction(SemanticsActions.OnLongClick)
        assertEquals(listOf("menu Stagione 1", "menu Episodio 1-2"), calls)
    }

    @Test
    fun comingBackFindsTheSameEpisode() {
        val restoration = StateRestorationTester(composeTestRule)
        restoration.setContent(page)
        settle()
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight, Key.DirectionRight))
        focused("episode_3")
        restoration.emulateSavedInstanceStateRestore()
        settle()
        focused("episode_3")
        // Meanwhile the next episode became another one
        state = state.copy(entry = SeriesEntry(2, 4, focus = true))
        settle()
        focused("episode_4")
    }

    private lateinit var dispatcher: OnBackPressedDispatcher

    /** What is under the page: it gets Back when the page leaves it */
    @Composable
    private fun UnderThePage() {
        dispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
        BackHandler { calls += "left" }
    }

    private fun back() {
        composeTestRule.runOnUiThread { dispatcher.onBackPressed() }
        settle()
    }

    private fun left() = calls.count { it == "left" }

    @Test
    fun backFromEveryRowReturnsToTheStartAndTheNextOneLeaves() {
        state = state.copy(similar = List(9) { item("Serie ${it + 1}", BaseItemKind.SERIES) })
        show()
        val rows =
            listOf(
                listOf(Key.DirectionDown) to "season_0",
                listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight, Key.DirectionRight) to "episode_3",
                listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown) to "card_similar_0",
            )
        for ((keys, there) in rows) {
            press(keys)
            focused(there)
            back()
            focused("resume_button")
            assertEquals(0, left())
            // As when the page was opened: the season, then its next episode
            press(listOf(Key.DirectionDown))
            focused("season_0")
            press(Key.DirectionDown)
            focused("episode_1")
            back()
        }
        // Far along the last row
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown) + List(5) { Key.DirectionRight })
        focused("card_similar_5")
        back()
        focused("resume_button")
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown))
        focused("card_similar_0")
        back()
        // Twice in a row
        back()
        assertEquals(1, left())
    }

    @Test
    fun backTakesTheOpeningSeasonBack() {
        seasonsOpen = true
        show()
        press(listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionDown, Key.DirectionRight))
        assertEquals(1, state.season)
        back()
        assertEquals(0, state.season)
        focused("resume_button")
        press(listOf(Key.DirectionDown))
        focused("season_0")
        press(Key.DirectionDown)
        focused("episode_1")
    }

    @Test
    fun openedOnAnEpisodeBackLeavesAtOnceUntilAKeyIsPressed() {
        state = state.copy(entry = SeriesEntry(1, 2, focus = true))
        show()
        focused("episode_2")
        back()
        assertEquals(1, left())
        press(Key.DirectionRight)
        back()
        assertEquals(1, left())
        focused("resume_button")
        back()
        assertEquals(2, left())
    }

    private fun menuKeyOpensTheMainMenuAndGivesTheFocusBack(tag: String) {
        composeTestRule.pressMenuKey()
        assert(composeTestRule.mainMenuOpen()) { tag }
        composeTestRule.pressMenuKey()
        assert(!composeTestRule.mainMenuOpen()) { tag }
        focused(tag)
        assertEquals(emptyList<String>(), calls.filter { it.startsWith("menu") })
    }

    @Test
    fun theMenuKeyOpensTheMainMenuFromACommandASeasonAndACoverFurtherAlongItsRow() {
        underMenu = true
        state = state.copy(similar = listOf("Le isole", "Il porto").map { item(it, BaseItemKind.SERIES) })
        show()
        menuKeyOpensTheMainMenuAndGivesTheFocusBack("resume_button")
        press(Key.DirectionDown)
        menuKeyOpensTheMainMenuAndGivesTheFocusBack("season_0")
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight))
        menuKeyOpensTheMainMenuAndGivesTheFocusBack("card_similar_1")
    }

    @Test
    fun theMenuKeyStaysTheEpisodesMenuInTheSeriesPageAlsoHeld() {
        underMenu = true
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.Menu)
            advanceEventTime(3000)
            keyUp(Key.Menu)
        }
        settle()
        assertEquals(listOf("menu Episodio 1-2"), calls)
        assert(!composeTestRule.mainMenuOpen())
    }

    @Test
    fun theMenuKeyInAnOpenWindowDoesNotOpenTheMainMenu() {
        underMenu = true
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        menu = menuOf(first[1], episode = true, extra = null)
        settle()
        composeTestRule.pressMenuKey()
        assert(!composeTestRule.mainMenuOpen())
    }

    @Test
    fun withAMenuOpenBackClosesItAndThePageStaysWhereItIs() {
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        menu = menuOf(first[1], episode = true, extra = null)
        settle()
        composeTestRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        settle()
        assertEquals(null, menu)
        assertEquals(0, left())
        focused("episode_1")
    }

    @Test
    fun comingBackFromAVideoBackStillReturnsToTheStart() {
        val restoration = StateRestorationTester(composeTestRule)
        restoration.setContent(page)
        settle()
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight, Key.DirectionRight))
        restoration.emulateSavedInstanceStateRestore()
        settle()
        focused("episode_3")
        back()
        assertEquals(0, left())
        focused("resume_button")
    }

    @Test
    fun aSingleSeasonAndNoEpisodesStillWorks() {
        state = state.copy(seasons = seasons.take(1), episodes = emptyList(), nextUp = null, entry = SeriesEntry(1, 0, focus = false))
        show()
        focused("resume_button")
        press(Key.DirectionDown)
        focused("season_0")
    }

    @Test
    fun randomPressesNeverLoseTheFocus() {
        show()
        val keys = listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)
        val random = Random(7)
        repeat(200) { step ->
            val key = keys[random.nextInt(keys.size)]
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            composeTestRule.mainClock.advanceTimeBy(100)
            composeTestRule.waitForIdle()
            val count = composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().size
            assert(count >= 1) { "No focus after press $step, $key" }
        }
    }

    private fun prepareShots() {
        shots = true
        seasonsOpen = true
        seasons =
            seasons +
            listOf(
                item("Stagione 3", BaseItemKind.SEASON, number = 3, unwatched = 8).let {
                    BaseItem(it.data.copy(userData = it.data.userData!!.copy(isFavorite = true)))
                },
                item("Speciali", BaseItemKind.SEASON, number = 0),
            )
        state = state.copy(seasons = seasons)
        state =
            state.copy(
                nextUp = item("Episodio 1-2", BaseItemKind.EPISODE, 1, 2, positionMinutes = 18),
            )
    }

    private fun menuOf(
        item: BaseItem,
        episode: Boolean,
        extra: String?,
    ) = ContextMenu.ForBaseItem(
        fromLongClick = episode,
        item = item,
        chosenStreams = null,
        showGoTo = false,
        showStreamChoices = episode,
        canDelete = true,
        canRemoveContinueWatching = false,
        canRemoveNextUp = false,
        actions = mockk(relaxed = true),
        extraItems =
            listOfNotNull(
                extra?.let {
                    if (episode) {
                        DialogItem(it, Icons.Default.Info) {}
                    } else {
                        DialogItem(it, R.string.fa_magnifying_glass_plus) {}
                    }
                },
            ),
    )

    /** The menu is another window: saved by itself */
    private fun panelShot(name: String) {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        settle()
        val bitmap = composeTestRule.onNode(isDialog()).captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Only for the report: nothing is checked */
    @Test
    fun screenshots() {
        if (System.getenv("REDESIGN_SHOTS") == null) return
        prepareShots()
        state = state.copy(similar = listOf("Le isole", "Il porto", "Alta quota", "Il bosco").map { item(it, BaseItemKind.SERIES) })
        show()
        shot("ritocchi_01_apertura")
        press(listOf(Key.DirectionDown, Key.DirectionRight))
        shot("ritocchi_02_stagione_con_focus")
        press(listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionRight))
        shot("ritocchi_03_episodi")
        press(Key.DirectionDown)
        shot("serie_simili")
    }

    @Test
    fun screenshotsOfAPoorSeries() {
        if (System.getenv("REDESIGN_SHOTS") == null) return
        shots = true
        series =
            BaseItem(
                series.data.copy(overview = null, name = "Una serie senza logo né trama, con un titolo molto lungo"),
            )
        state =
            state.copy(
                loading = DataLoadingState.Success(series),
                seasons = seasons.take(1),
                nextUp = first[0],
                entry = SeriesEntry(1, 0, focus = false),
            )
        show()
        shot("serie_05_senza_trama_una_stagione")
    }

    @Test
    fun video() {
        val dir = System.getenv("REDESIGN_FRAMES")?.let { File(it, "ritocchi").apply { mkdirs() } } ?: return
        prepareShots()
        show()
        composeTestRule.mainClock.autoAdvance = false
        var frame = 0

        fun record(count: Int) =
            repeat(count) {
                composeTestRule.mainClock.advanceTimeBy(33)
                val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
                File(dir, "%04d.png".format(frame++)).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 90, it) }
            }
        record(15)
        with(Key) {
            listOf(
                DirectionDown,
                DirectionRight,
                DirectionRight,
                DirectionLeft,
                DirectionDown,
                DirectionRight,
                DirectionRight,
                DirectionRight,
                DirectionRight,
                DirectionLeft,
                DirectionLeft,
                DirectionUp,
                DirectionRight,
            )
        }.forEach { key ->
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            record(24)
        }
    }

    /** The focus in the second place with the previous episode at the margin, until the end */
    @Test
    fun theEpisodesMoveUnderTheFocus() {
        state = state.copy(episodes = episodes(1, 20), entry = SeriesEntry(1, 0, focus = true))
        show()
        // Of a card without the focus: the one with it is larger
        val margin = 96f

        // Null if the card is not on screen
        fun at(index: Int) = if (exists("episode_$index")) left("episode_$index") else null
        for (index in 1..19) {
            press(Key.DirectionRight)
            focused("episode_$index")
            // Up to here the row can still move, then it is at its end
            if (index <= 17) assertEquals("Episode $index", margin, at(index - 1)!!, 2f)
        }
        val last = left("episode_19")
        // Coming back, at the end the focus moves and the row stays
        press(Key.DirectionLeft)
        focused("episode_18")
        // The row, that is: the last card had the focus & was larger
        assertEquals(last, left("episode_19"), 14f)
        press(Key.DirectionLeft)
        focused("episode_17")
        assertEquals(margin, at(16)!!, 2f)
        repeat(16) { press(Key.DirectionLeft) }
        focused("episode_1")
        assertEquals(margin, at(0)!!, 2f)
        press(Key.DirectionLeft)
        focused("episode_0")
        // Larger, by as much on each side
        assertEquals(
            margin,
            at(0)!! + composeTestRule
                .onNodeWithTag("episode_0")
                .fetchSemanticsNode()
                .size.width * (RedesignTokens.CARD_SCALE - 1f) / 2,
            2f,
        )
    }

    @Test
    fun actorsThenGuestsThenDirectionAndWritingEachOnce() {
        val people =
            listOf(
                person("Musica", PersonKind.COMPOSER, "Compositore"),
                person("Regista", PersonKind.WRITER, "Writer"),
                person("Penna", PersonKind.WRITER, "Writer"),
                person("Regista", PersonKind.DIRECTOR, "Director"),
                person("Ospite", PersonKind.GUEST_STAR),
            ) + (1..6).map { person("Attore $it") } + person("Attore 2", PersonKind.DIRECTOR)
        val cast =
            orderedCast(people) {
                when (it.type) {
                    PersonKind.DIRECTOR -> "Regia"
                    PersonKind.WRITER -> "Sceneggiatura"
                    PersonKind.GUEST_STAR -> "Ospite"
                    else -> it.role
                }
            }
        assertEquals(
            listOf(
                "Attore 1: Parte di Attore 1",
                "Attore 2: Parte di Attore 2 · Regia",
                "Attore 3: Parte di Attore 3",
                "Attore 4: Parte di Attore 4",
                "Attore 5: Parte di Attore 5",
                "Attore 6: Parte di Attore 6",
                "Ospite: Parte di Ospite · Ospite",
                "Regista: Regia · Sceneggiatura",
                "Penna: Sceneggiatura",
                "Musica: Compositore",
            ),
            cast.map { "${it.name}: ${it.role}" },
        )
    }

    @Test
    fun theSeasonsCastOrTheSeriesNeverAnotherSeasons() {
        val own = CastContent.Loaded(listOf(person("Della stagione")))
        val ofSeries = CastContent.Loaded(listOf(person("Della serie")))
        val season = seasons[0]!!
        val base = state.copy(seasons = seasons, season = 0, seriesPeople = ofSeries)

        fun cast(people: PeopleOf?) = base.copy(seasonPeople = people).seasonCast()
        assertEquals(SeasonCast(season, own), cast(PeopleOf(season.id, own)))
        assertEquals(SeasonCast(season, CastContent.Loading), cast(PeopleOf(seasons[1]!!.id, own)))
        assertEquals(SeasonCast(season, CastContent.Loading), cast(null))
        assertEquals(SeasonCast(null, ofSeries), cast(PeopleOf(season.id, CastContent.Loaded(emptyList()))))
        assertEquals(SeasonCast(null, ofSeries), cast(PeopleOf(season.id, CastContent.Failed)))
    }

    @Test
    fun noSpoilersForTheEpisodesNotSeen() {
        val seen = first[0].run { copy(data = data.copy(userData = data.userData!!.copy(played = true))) }
        state = state.copy(episodes = listOf(seen) + first.drop(1))
        every { imageUrlService.getItemImageUrl(any<BaseItem>(), any(), any(), any(), any(), any()) } returns "x?blur=20"
        spoilers = Spoilers(hidden = true, titlesToo = true)
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        focused("episode_1")

        assertTrue(composeTestRule.onAllNodesWithText("Episodio 2").fetchSemanticsNodes().isNotEmpty())
        composeTestRule.onNodeWithText("Episodio 1-2", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Trama di Episodio 1-2", substring = true).assertDoesNotExist()
        assertTrue(composeTestRule.onAllNodesWithText("Episodio 1-1", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertFalse(described("Episodio 1-2"))
        verify { imageUrlService.getItemImageUrl(match<BaseItem> { it.id == first[1].id }, any(), any(), any(), any(), true) }
        verify(exactly = 0) {
            imageUrlService.getItemImageUrl(match<BaseItem> { it.id == seen.id }, any(), any(), any(), any(), true)
        }
    }
}
