package com.github.damontecres.wholphin.ui.redesign.menu

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Surface
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.NavDrawerItem
import com.github.damontecres.wholphin.ui.nav.NavDrawerState
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.redesign.SectionName
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.util.UUID

/** How the menu of the new interface opens & closes, and where the focus is after */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class MainMenuTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var destination by mutableStateOf<Destination>(Destination.Home())
    private var contents by mutableStateOf(emptyMap<UUID, LibraryContent>())
    private var chosen by mutableStateOf(emptyMap<UUID, LibraryIcon>())
    private var items by mutableStateOf(NavDrawerItemState(items = libraries(2)))
    private var state by mutableStateOf(NavDrawerState())
    private var userName by mutableStateOf("Anna")
    private var picture by mutableStateOf<ImageBitmap?>(null)
    private val calls = mutableListOf<String>()
    private lateinit var focusManager: FocusManager

    /** Another one is the same page drawn anew */
    private var drawing by mutableStateOf(0)
    private var onTop by mutableStateOf(true)

    private fun libraries(count: Int) =
        List(count) {
            val id = UUID(0, it.toLong())
            ServerNavDrawerItem(id, "Libreria ${it + 1}", Destination.MediaItem(id, BaseItemKind.FOLDER), CollectionType.MOVIES)
        }

    private fun show() {
        composeTestRule.setContent {
            WholphinTheme {
                MainMenuScaffold(
                    destination = destination,
                    items = items,
                    state = state,
                    userName = userName,
                    userPicture = picture,
                    onProfile = { calls += "profile" },
                    onNowPlaying = { calls += "now" },
                    onSearch = { calls += "search" },
                    onHome = { calls += "home" },
                    onItem = { index, item ->
                        calls += "item $index"
                    },
                    onSettings = { calls += "settings" },
                    showClock = false,
                    onTop = { onTop },
                    contents = contents,
                    chosenIcons = chosen,
                ) { modifier ->
                    focusManager = LocalFocusManager.current
                    Column(modifier) {
                        SectionName("Home", Modifier.testTag("section"))
                        key(drawing) {
                            Row {
                                repeat(3) {
                                    Surface(onClick = {}, modifier = Modifier.size(100.dp).testTag("card_$it")) {}
                                }
                            }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_0").requestFocus()
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.waitForIdle()
    }

    /** To the window on top: the menu's one, while it is open */
    private fun press(vararg names: Any) =
        names.flatMap { if (it is List<*>) it else listOf(it) }.forEach { key ->
            val roots = composeTestRule.onAllNodes(isRoot())
            val last = roots.fetchSemanticsNodes().lastIndex
            roots[last].performKeyInput { pressKey(key as Key) }
            settle()
        }

    private fun open() =
        composeTestRule
            .onAllNodes(
                androidx.compose.ui.test
                    .hasTestTag("main_menu"),
            ).fetchSemanticsNodes()
            .isNotEmpty()

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun back() {
        composeTestRule.runOnUiThread { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    /** Back as the remote's one reaches the menu's window */
    private fun backInMenu() {
        composeTestRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    private fun loseTheFocus() {
        composeTestRule.runOnUiThread { focusManager.clearFocus(force = true) }
        composeTestRule.waitForIdle()
    }

    private fun oneFocused() = composeTestRule.onAllNodes(isFocused()).assertCountEquals(1)

    private fun nothingFocused() = composeTestRule.onAllNodes(isFocused()).assertCountEquals(0)

    private fun library(id: UUID) =
        ServerNavDrawerItem(id, "Bambini", Destination.MediaItem(id, BaseItemKind.FOLDER), CollectionType.MOVIES)

    /** The entry as seen: the page's window draws it, the menu's one only takes the keys */
    private fun drawn(id: UUID): Bitmap {
        val at = composeTestRule.onNodeWithTag("menu_${library(id).id}").fetchSemanticsNode().boundsInRoot
        val screen = composeTestRule.onAllNodes(isRoot())[0].captureToImage().asAndroidBitmap()
        return Bitmap.createBitmap(screen, at.left.toInt(), at.top.toInt(), at.width.toInt(), at.height.toInt())
    }

    @Test
    fun anIconDoesNotChangeWhileTheMenuIsOpen() {
        val id = UUID.randomUUID()
        items = NavDrawerItemState(items = listOf(library(id)))
        show()
        press(Key.DirectionLeft)
        val before = drawn(id)
        contents = mapOf(id to LibraryContent.CARTOONS)
        settle()
        assert(before.sameAs(drawn(id)))
        backInMenu()
        press(Key.DirectionLeft)
        assert(!before.sameAs(drawn(id)))
    }

    @Test
    fun aChosenIconIsInTheMenuTheNextTimeItOpens() {
        val id = UUID.randomUUID()
        items = NavDrawerItemState(items = listOf(library(id)))
        show()
        press(Key.DirectionLeft)
        val before = drawn(id)
        backInMenu()
        chosen = mapOf(id to LibraryIcon.KITSUNE)
        press(Key.DirectionLeft)
        assert(!before.sameAs(drawn(id)))
    }

    @Test
    fun aFocusTakenAndThenLostIsGivenBack() {
        show()
        loseTheFocus()
        settle()
        oneFocused()
    }

    @Test
    fun aContentDrawnAnewHasTheFocusAgain() {
        show()
        composeTestRule.onNodeWithTag("card_2").requestFocus()
        drawing++
        settle()
        composeTestRule.onAllNodes(isFocused()).assertCountEquals(1)
        assert(!open())
    }

    @Test
    fun aPageWhichIsLeavingDoesNotTakeTheFocus() {
        show()
        onTop = false
        loseTheFocus()
        settle()
        nothingFocused()
        onTop = true
        settle()
        oneFocused()
    }

    /** Well before the page is helped by itself */
    private fun arrowWithoutFocus(key: Key) {
        show()
        composeTestRule.mainClock.autoAdvance = false
        loseTheFocus()
        composeTestRule.onAllNodes(isRoot())[0].performKeyInput { pressKey(key) }
        repeat(4) { elapse(16) }
        composeTestRule.onAllNodes(isFocused()).assertCountEquals(1)
        assert(!open())
    }

    @Test
    fun leftWithoutFocusGoesIntoThePage() = arrowWithoutFocus(Key.DirectionLeft)

    @Test
    fun rightWithoutFocusGoesIntoThePage() = arrowWithoutFocus(Key.DirectionRight)

    @Test
    fun upWithoutFocusGoesIntoThePage() = arrowWithoutFocus(Key.DirectionUp)

    @Test
    fun downWithoutFocusGoesIntoThePage() = arrowWithoutFocus(Key.DirectionDown)

    @Test
    fun leftFromTheEdgeOpensOnTheSectionAndRightGoesBack() {
        show()
        press(Key.DirectionRight, Key.DirectionLeft)
        focused("card_0")
        assert(!open())
        press(Key.DirectionLeft)
        assert(open())
        focused("menu_home")
        composeTestRule.onNodeWithTag("menu_home").assertIsSelected()
        press(Key.DirectionRight)
        assert(!open())
        focused("card_0")
    }

    @Test
    fun aHeldLeftStopsOnTheFirstElement() {
        show()
        press(Key.DirectionRight, Key.DirectionRight)
        composeTestRule.onAllNodes(isRoot())[0].performKeyInput {
            keyDown(Key.DirectionLeft)
            advanceEventTime(2000)
            keyUp(Key.DirectionLeft)
        }
        settle()
        assert(!open())
        focused("card_0")
        press(Key.DirectionLeft)
        assert(open())
    }

    @Test
    fun theNameOfTheSectionOpensItAndKeepsTheFocus() {
        show()
        press(Key.DirectionUp)
        focused("section")
        press(Key.DirectionCenter)
        assert(open())
        press(Key.DirectionRight)
        focused("section")
        press(Key.DirectionDown)
        focused("card_0")
    }

    @Test
    fun onAPageWithoutASectionNameItsPlaceIsKept() {
        destination = Destination.MediaItem(UUID.randomUUID(), BaseItemKind.MOVIE)
        show()
        composeTestRule.onNodeWithTag("card_1").requestFocus()
        press(Key.DirectionLeft, Key.DirectionLeft)
        assert(open())
        // Back closes it here, and does not leave
        backInMenu()
        assert(!open())
        focused("card_0")
        assert(!composeTestRule.activity.isFinishing)
    }

    @Test
    fun onHomeBackOpensItAndInTheMenuOnlyClosesIt() {
        show()
        repeat(3) {
            back()
            assert(open())
            backInMenu()
            assert(!open())
            focused("card_0")
        }
        assert(!composeTestRule.activity.isFinishing)
    }

    @Test
    fun inTheSettingsOnlyTheMenuKeyOpensIt() {
        destination = Destination.Settings(PreferenceScreenOption.BASIC)
        show()
        press(Key.DirectionLeft, Key.DirectionLeft)
        assert(!open())
        focused("card_0")
        press(Key.DirectionRight, Key.Menu)
        assert(open())
        press(Key.Menu)
        assert(!open())
        focused("card_1")
    }

    @Test
    fun onHomeTheMenuKeyOpensItWhateverHasTheFocusAndClosesIt() {
        show()
        for (tag in listOf("card_0", "card_2", "section")) {
            composeTestRule.onNodeWithTag(tag).requestFocus()
            press(Key.Menu)
            assert(open())
            focused("menu_home")
            press(Key.Menu)
            assert(!open())
            focused(tag)
        }
        assert(calls.isEmpty())
        // The other pages with the menu too
        destination = Destination.Favorites
        settle()
        press(Key.Menu)
        assert(open())
    }

    @Test
    fun theProfileIsAboveAllWithItsPictureIfThereIsOne() {
        show()
        press(Key.DirectionLeft)
        focused("menu_home")
        composeTestRule.onAllNodesWithTag("menu_picture", useUnmergedTree = true).assertCountEquals(0)
        press(Key.DirectionUp, Key.DirectionUp)
        focused("menu_profile")
        press(Key.DirectionCenter)
        assertEquals(listOf("profile"), calls)
        picture = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).asImageBitmap()
        press(Key.DirectionLeft)
        focused("menu_home")
        val row = composeTestRule.onNodeWithTag("menu_profile").getUnclippedBoundsInRoot()
        val shown = composeTestRule.onAllNodesWithTag("menu_picture", useUnmergedTree = true)[0].getUnclippedBoundsInRoot()
        assertEquals(24.dp, shown.right - shown.left)
        assertEquals(6.dp, shown.top - row.top)
        assertEquals(36.dp, row.bottom - row.top)
    }

    /** The remote's key held down: one press, however long */
    @Test
    fun aHeldBackOpensItOnce() {
        show()
        composeTestRule.runOnUiThread {
            val activity = composeTestRule.activity
            val down = android.view.KeyEvent.ACTION_DOWN
            repeat(5) {
                activity.dispatchKeyEvent(android.view.KeyEvent(0L, 100L * it, down, android.view.KeyEvent.KEYCODE_BACK, it))
            }
            activity.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_BACK))
        }
        settle()
        assert(open())
        assert(!composeTestRule.activity.isFinishing)
    }

    /** Favorites, Discover, a library & one more section, with two more put aside by the user */
    private fun groupedItems() =
        NavDrawerItemState(
            items = listOf(NavDrawerItem.Favorites, NavDrawerItem.Discover) + libraries(2),
            moreItems = libraries(4).drop(2),
        )

    private fun top(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().top

    @Test
    fun theGroupsAreInOrderEachInTheUsersOneAndBackHasOneLevel() {
        items = groupedItems()
        show()
        press(Key.DirectionLeft)
        val order =
            listOf("profile", "search", "home", "a_discover") +
                listOf(libraries(2)[0].id, libraries(2)[1].id) +
                listOf("a_favorites", libraries(4)[2].id, libraries(4)[3].id, "settings")
        val tops = order.map { top("menu_$it") }
        assertEquals(tops.sortedBy { it.value }, tops)
        // Room between the groups, and each row keeps its index
        assertEquals(36.dp, tops[2] - tops[1])
        assertEquals(46.dp, tops[4] - tops[3])
        assertEquals(48.dp, tops[1] - tops[0])
        // Favorites & what was put aside are one group, the settings are on their own
        assertEquals(36.dp, tops[7] - tops[6])
        assertTrue(tops[9] - tops[8] >= 46.dp)
        press(Key.DirectionDown, Key.DirectionDown)
        focused("menu_${libraries(2)[0].id}")
        press(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown)
        focused("menu_${libraries(4)[2].id}")
        press(Key.DirectionCenter)
        assertEquals(listOf("item 4"), calls)
        press(Key.DirectionLeft)
        backInMenu()
        assert(!open())
        focused("card_0")
    }

    private fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    @Test
    fun theSettingsStayAtTheFootWithFewEntries() {
        show()
        press(Key.DirectionLeft)
        val foot = bounds("main_menu").bottom - 22.dp
        assertEquals(foot, bounds("menu_settings").bottom)
        // The rest is where it was, from the top
        assertEquals(22.dp, bounds("menu_profile").top)
        val home = bounds("menu_home")
        // Down from the last entry gets there, up goes back to it
        press(List(8) { Key.DirectionDown })
        focused("menu_settings")
        press(Key.DirectionUp)
        focused("menu_${libraries(2)[1].id}")
        // An entry coming while it is open moves neither them nor the focus
        items = items.copy(nowPlayingEnabled = true, nowPlayingTitle = "Un brano")
        settle()
        composeTestRule.onNodeWithTag("menu_now_playing").assertExists()
        assertEquals(foot, bounds("menu_settings").bottom)
        focused("menu_${libraries(2)[1].id}")
        items = items.copy(nowPlayingEnabled = false)
        settle()
        assertEquals(home, bounds("menu_home"))
    }

    @Test
    fun withTooManyEntriesTheSettingsEndTheList() {
        items = NavDrawerItemState(items = libraries(30))
        show()
        press(Key.DirectionLeft)
        press(List(40) { Key.DirectionDown })
        focused("menu_settings")
        assertEquals(10.dp, bounds("menu_settings").top - bounds("menu_${libraries(30)[29].id}").bottom)
        press(Key.DirectionUp)
        focused("menu_${libraries(30)[29].id}")
    }

    @Test
    fun aGroupWithNothingIsNotThere() {
        items = NavDrawerItemState()
        show()
        press(Key.DirectionLeft)
        composeTestRule.onNodeWithTag("menu_group_libraries").assertDoesNotExist()
        composeTestRule.onNodeWithTag("menu_group_more").assertDoesNotExist()
        composeTestRule.onNodeWithTag("menu_group_settings").assertExists()
    }

    /** The proportions chosen by the owner */
    @Test
    fun theMenuIsAsHighAsThePage() {
        items = NavDrawerItemState(items = libraries(30))
        show()
        press(Key.DirectionLeft)
        val panel = composeTestRule.onNodeWithTag("main_menu").getUnclippedBoundsInRoot()
        val window = composeTestRule.onAllNodes(isRoot())[1].getUnclippedBoundsInRoot()
        assertEquals(REST, panel.left)
        assertEquals(0.dp, panel.top)
        assertEquals(window.bottom, panel.bottom)
        // The white base is as wide for all
        val row = composeTestRule.onNodeWithTag("menu_home").getUnclippedBoundsInRoot()
        assertEquals(36.dp, row.bottom - row.top)
        assertEquals(220.dp, row.right - row.left)
        // Only what is inside scrolls, and the focused row is all there
        press(List(40) { Key.DirectionDown })
        focused("menu_settings")
        val last = composeTestRule.onNodeWithTag("menu_settings").getUnclippedBoundsInRoot()
        assert(last.bottom <= panel.bottom && last.bottom - last.top == 36.dp) { "$last in $panel" }
    }

    private fun width(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().let { it.right - it.left }

    @Test
    fun everyRowIsAsWideAsTheLongestUpToALimitAndKeepsItWhileOpen() {
        val long = libraries(1)[0].copy(name = "Una libreria dal nome lungo")
        items = NavDrawerItemState(items = listOf(long))
        show()
        press(Key.DirectionLeft)
        val wide = width("menu_home")
        assert(wide > 220.dp && wide <= 340.dp) { "$wide" }
        listOf("menu_profile", "menu_search", "menu_${long.id}", "menu_settings").forEach {
            assertEquals(wide, width(it))
        }
        press(Key.DirectionDown)
        assertEquals(wide, width("menu_home"))
        press(Key.DirectionRight)
        items = NavDrawerItemState(items = listOf(long.copy(name = "Una libreria con un nome davvero troppo lungo per il menu")))
        settle()
        press(Key.DirectionLeft)
        assertEquals(340.dp, width("menu_home"))
    }

    @Test
    fun theSectionOfThePageTakesTheFocusAndStaysInSightWhileScrolling() {
        items = NavDrawerItemState(items = libraries(15))
        state = NavDrawerState(selectedIndex = 13)
        destination = Destination.Favorites
        show()
        press(Key.DirectionLeft)
        val panel = composeTestRule.onNodeWithTag("main_menu").getUnclippedBoundsInRoot()
        repeat(20) {
            val focusedRow = composeTestRule.onNode(isFocused() and hasAnyAncestor(hasTestTag("main_menu"))).getUnclippedBoundsInRoot()
            assert(focusedRow.top >= panel.top && focusedRow.bottom <= panel.bottom) { "$focusedRow" }
            press(if (it < 3) Key.DirectionDown else Key.DirectionUp)
        }
    }

    @Test
    fun theIconFollowsTheNameAndThenTheType() {
        fun icon(
            name: String,
            type: CollectionType,
        ) = menuIcon(ServerNavDrawerItem(UUID.randomUUID(), name, Destination.Favorites, type))
        assertEquals(R.drawable.personal_ic_favorite, menuIcon(NavDrawerItem.Favorites))
        assertEquals(R.drawable.personal_ic_compass, menuIcon(NavDrawerItem.Discover))
        assertEquals(R.drawable.personal_ic_movies, icon("Film", CollectionType.MOVIES))
        assertEquals(R.drawable.personal_ic_tv, icon("Serie", CollectionType.TVSHOWS))
        assertEquals(R.drawable.personal_ic_music, icon("Musica", CollectionType.MUSIC))
        assertEquals(R.drawable.personal_ic_live_tv, icon("TV", CollectionType.LIVETV))
        assertEquals(R.drawable.personal_ic_collections, icon("Saghe", CollectionType.BOXSETS))
        assertEquals(R.drawable.personal_ic_playlists, icon("Liste", CollectionType.PLAYLISTS))
        assertEquals(R.drawable.personal_ic_video, icon("Casa", CollectionType.HOMEVIDEOS))
        assertEquals(R.drawable.personal_ic_video, icon("Clip", CollectionType.MUSICVIDEOS))
        assertEquals(R.drawable.personal_ic_collections, icon("Altro", CollectionType.UNKNOWN))
        assertEquals(R.drawable.personal_ic_blossom, icon("ANIME", CollectionType.TVSHOWS))
        assertEquals(R.drawable.personal_ic_globe, icon("Documentaries", CollectionType.MOVIES))
        assertEquals(R.drawable.personal_ic_globe, icon("documentari", CollectionType.TVSHOWS))
    }

    @Test
    fun choosingAnEntryClosesItAndTheFocusNeverLeavesIt() {
        show()
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        focused("menu_home")
        press(List(8) { Key.DirectionDown })
        focused("menu_settings")
        press(List(8) { Key.DirectionUp })
        focused("menu_profile")
        press(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter)
        assertEquals(listOf("item 0"), calls)
        assert(!open())
        focused("card_0")
    }

    @Test
    fun withoutLibrariesAndWithThirty() {
        items = NavDrawerItemState()
        show()
        press(Key.DirectionLeft, Key.DirectionDown)
        focused("menu_settings")
        press(Key.DirectionRight)
        items = NavDrawerItemState(items = libraries(30), nowPlayingEnabled = true, nowPlayingTitle = "Un brano")
        state = NavDrawerState(selectedIndex = 27)
        destination = Destination.Favorites
        settle()
        press(Key.DirectionLeft)
        // Far down the list, and there already
        focused("menu_${libraries(30)[27].id}")
        composeTestRule.onNodeWithTag("menu_now_playing").performScrollTo()
    }

    private fun exists(tag: String) =
        composeTestRule
            .onAllNodes(
                androidx.compose.ui.test
                    .hasTestTag(tag),
            ).fetchSemanticsNodes()
            .isNotEmpty()

    private fun left(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().left

    /** A step of the clock moved by hand */
    private fun elapse(ms: Long) {
        composeTestRule.mainClock.advanceTimeBy(ms)
        composeTestRule.waitForIdle()
    }

    /** A key without letting the time pass */
    private fun hit(key: Key) {
        val roots = composeTestRule.onAllNodes(isRoot())
        roots[roots.fetchSemanticsNodes().lastIndex].performKeyInput { pressKey(key) }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.waitForIdle()
    }

    private fun openSlowly() {
        show()
        composeTestRule.mainClock.autoAdvance = false
        hit(Key.DirectionLeft)
        // Its window takes a frame or two
        var frames = 0
        while (!exists("main_menu") && frames++ < 10) elapse(16)
    }

    @Test
    fun itComesInFromTheSide() {
        openSlowly()
        val first = left("main_menu")
        assert(first < REST - 10.dp) { "$first" }
        elapse(100)
        val between = left("main_menu")
        assert(between > first && between < REST) { "$between" }
        elapse(250)
        assertEquals(REST, left("main_menu"))
    }

    /** The window is gone at once: the page has the focus & the keys while the menu still leaves */
    private fun assertLeaving() {
        var frames = 0
        while (exists("main_menu") && frames < 10) {
            elapse(16)
            frames++
        }
        assert(frames <= 2) { "the window stayed for $frames frames" }
        assert(exists("menu_leaving"))
        assert(ShadowDialog.getLatestDialog()?.isShowing != true)
    }

    private fun assertGoneAfterTheExit() {
        assert(left("menu_leaving") <= REST)
        elapse(250)
        assert(!exists("menu_leaving"))
    }

    @Test
    fun backClosesItWithTheExit() {
        openSlowly()
        elapse(400)
        composeTestRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()
        assertLeaving()
        focused("card_0")
        hit(Key.DirectionRight)
        focused("card_1")
        assertGoneAfterTheExit()
    }

    @Test
    fun theKeyTowardsThePageClosesItWithTheExit() {
        openSlowly()
        elapse(400)
        hit(Key.DirectionRight)
        assertLeaving()
        focused("card_0")
        hit(Key.DirectionRight)
        focused("card_1")
        assertGoneAfterTheExit()
    }

    @Test
    fun choosingAnEntryActsAtOnceUnderTheLeavingMenu() {
        openSlowly()
        elapse(400)
        hit(Key.DirectionDown)
        hit(Key.DirectionCenter)
        assertEquals(listOf("item 0"), calls)
        assertLeaving()
        assertGoneAfterTheExit()
    }

    @Test
    fun openedAgainWhileLeavingItStartsFromWhereItIs() {
        openSlowly()
        elapse(400)
        hit(Key.DirectionRight)
        elapse(100)
        val there = left("menu_leaving")
        assert(there < REST && there > REST - 24.dp) { "$there" }
        hit(Key.DirectionLeft)
        val back = left("main_menu")
        assert(back > REST - 24.dp && back < REST) { "$there then $back" }
        elapse(350)
        assertEquals(REST, left("main_menu"))
    }

    /** How light a point of a white page looks, under all the windows there are */
    private fun light(
        x: Int,
        y: Int,
    ): Int {
        val white = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFFFFFFF.toInt()) }
        val roots = composeTestRule.onAllNodes(isRoot())
        val canvas = Canvas(white)
        roots.fetchSemanticsNodes().indices.forEach { canvas.drawBitmap(roots[it].captureToImage().asAndroidBitmap(), 0f, 0f, null) }
        return white.getPixel(x, y) and 0xFF
    }

    /** The shade & the names are drawn once: nothing gets darker, or lighter, all of a sudden */
    @Test
    fun itsShadeChangesWithoutSteps() {
        show()
        composeTestRule.mainClock.autoAdvance = false
        // Beside the names, where the shade fades away
        val (x, y) = 300 to 500
        val opening = mutableListOf(light(x, y))
        hit(Key.DirectionLeft)
        repeat(30) {
            opening += light(x, y)
            elapse(16)
        }
        assertTrue("$opening", opening.zipWithNext().all { (a, b) -> b <= a })
        // It slows down until it stops
        val settled = opening.drop(20)
        assertTrue("$opening", settled.first() - settled.last() <= 6)
        val label = composeTestRule.onNodeWithTag("menu_search").getUnclippedBoundsInRoot()
        val lights = List(40) { light((label.left.value + 14 + it).toInt(), ((label.top + label.bottom) / 2).value.toInt()) }
        // An icon at 70% white over the almost full shade
        assertTrue("$lights", lights.min() < 30 && lights.max() in 170..195)
        hit(Key.DirectionRight)
        val closing = List(20) { light(x, y).also { elapse(16) } }
        assertTrue("$closing after $opening", closing.first() - opening.last() <= 12)
        assertTrue("$closing", closing.zipWithNext().all { (a, b) -> b >= a })
        assertEquals(opening.first(), closing.last())
    }

    @Test
    fun withoutSystemAnimationsAllIsAtOnce() {
        android.provider.Settings.Global.putFloat(
            composeTestRule.activity.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
        openSlowly()
        assertEquals(REST, left("main_menu"))
        hit(Key.DirectionRight)
        assert(!exists("main_menu") && !exists("menu_leaving"))
        focused("card_0")
    }

    @Test
    fun thePageHasTheWholeScreenWithItsMargins() {
        destination = Destination.MediaItem(UUID.randomUUID(), BaseItemKind.MOVIE)
        show()
        assertEquals(0.dp, composeTestRule.onNodeWithTag("card_0").getUnclippedBoundsInRoot().left)
        destination = Destination.Favorites
        settle()
        // The libraries, licenses & the like leave their own margin
        assertEquals(0.dp, composeTestRule.onNodeWithTag("card_0").getUnclippedBoundsInRoot().left)
        // Now playing places its own things from the edge of the screen
        destination = Destination.NowPlaying
        settle()
        assertEquals(0.dp, composeTestRule.onNodeWithTag("card_0").getUnclippedBoundsInRoot().left)
    }
}

/** Where it stops: the names are on the page's margin */
private val REST = 34.dp
