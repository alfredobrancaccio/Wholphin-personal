package com.github.damontecres.wholphin.ui.redesign.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.nav.Backdrop
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.NavDrawerItem
import com.github.damontecres.wholphin.ui.nav.NavDrawerState
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.SectionName
import com.github.damontecres.wholphin.ui.redesign.Stage
import com.github.damontecres.wholphin.ui.redesign.mediaRowHeight
import com.github.damontecres.wholphin.ui.redesign.menu.MainMenuScaffold
import com.github.damontecres.wholphin.ui.redesign.pageVeil
import com.github.damontecres.wholphin.ui.redesign.scene
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.UserItemDataDto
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
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes

/** The rows of the new Home. Set REDESIGN_SHOTS or REDESIGN_FRAMES to a folder to save images */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class HomeRowsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var rows by mutableStateOf(emptyList<HomeRowLoadingState>())
    private var position = RowColumn(-1, -1)
    private var visible by mutableStateOf(true)
    private var inMenu = false
    private var drawer = NavDrawerItemState()
    private var drawerState = NavDrawerState()
    private var featured by mutableStateOf(emptyList<BaseItem>())
    private var featuredWaiting by mutableStateOf(false)
    private var reason by mutableStateOf<FeaturedReason?>(null)
    private var seconds by mutableStateOf(8)
    private var draw by mutableStateOf(0)
    private var fontScale by mutableStateOf(1f)
    private val menu = MainMenu()
    private val backdrops = mutableListOf<String>()
    private var backdrop by mutableStateOf<BaseItem?>(null)
    private val calls = mutableListOf<String>()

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
        SingletonImageLoader.reset()
    }

    private fun artwork(url: String): Bitmap {
        val (width, height) =
            when {
                url.startsWith("Backdrop") -> 960 to 540
                url.startsWith("Logo") -> 400 to 100
                url.startsWith("Thumb") -> 320 to 180
                else -> 200 to 300
            }
        return scene(url, width, height)
    }

    private val imageUrlService =
        mockk<ImageUrlService> {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers {
                "${secondArg<ImageType>().serialName}/${firstArg<BaseItem>().id}"
            }
            every {
                getItemImageUrl(
                    itemId = any<UUID>(),
                    imageType = any(),
                    maxWidth = anyNullable(),
                    maxHeight = anyNullable(),
                    width = anyNullable(),
                    height = anyNullable(),
                    quality = anyNullable(),
                    fillWidth = anyNullable(),
                    fillHeight = anyNullable(),
                    tag = anyNullable(),
                    format = anyNullable(),
                    percentPlayed = anyNullable(),
                    unplayedCount = anyNullable(),
                )
            } answers { "${secondArg<ImageType>().serialName}/${firstArg<UUID>()}" }
        }

    private fun item(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
        series: String? = null,
        logo: Boolean = false,
    ): BaseItem {
        val id = UUID.nameUUIDFromBytes(name.toByteArray())
        return BaseItem(
            BaseItemDto(
                id = id,
                type = type,
                name = name,
                seriesName = series,
                seriesId = series?.let { UUID.nameUUIDFromBytes(it.toByteArray()) },
                parentLogoImageTag = "logo".takeIf { logo && series != null },
                imageTags = mapOf(ImageType.LOGO to "logo").takeIf { logo && series == null },
                parentIndexNumber = 2.takeIf { type == BaseItemKind.EPISODE },
                indexNumber = 4.takeIf { type == BaseItemKind.EPISODE },
                overview =
                    "Trama di «$name»: il racconto in alto segue la scheda con il focus, e dice di cosa parla il titolo " +
                        "scelto prima di aprirlo, su non più di tre righe.",
                productionYear = 2024,
                runTimeTicks = 52.minutes.inWholeMilliseconds * 10_000,
                officialRating = "14+",
                userData =
                    UserItemDataDto(
                        playbackPositionTicks = 0,
                        playCount = 0,
                        isFavorite = name.endsWith("2"),
                        played = name.endsWith("3"),
                        key = name,
                        itemId = id,
                        playedPercentage = if (name.endsWith("1")) 40.0 else 0.0,
                    ),
            ),
        )
    }

    private val landscape =
        HomeRowViewOptions(
            heightDp = 112,
            aspectRatio = com.github.damontecres.wholphin.ui.AspectRatio.WIDE,
            episodeAspectRatio = com.github.damontecres.wholphin.ui.AspectRatio.WIDE,
            showTitles = true,
        )

    private fun row(
        title: String,
        items: List<BaseItem>,
        options: HomeRowViewOptions = HomeRowViewOptions(),
        type: HomeRowConfig? = null,
        viewMore: Boolean = false,
    ) = HomeRowLoadingState.Success(StringStringProvider(title), items, options, type, viewMore)

    private fun films(
        prefix: String,
        count: Int,
    ) = List(count) { item("$prefix ${it + 1}") }

    private val episodes =
        List(6) { item("Puntata ${it + 1}", BaseItemKind.EPISODE, series = "Le maree", logo = it % 2 == 0) }

    private fun standard() =
        listOf(
            row("Continua a guardare", episodes, landscape, HomeRowConfig.ContinueWatchingCombined()),
            row("Film aggiunti di recente", films("Film", 12), viewMore = true),
            row("Consigliati", films("Consiglio", 8)),
        )

    private var white by mutableStateOf(false)

    private fun whiteImage() = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }

    private fun show() {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalImageUrlService provides imageUrlService,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                WholphinTheme(appThemeColors = AppThemeColors.PURPLE) {
                    CompositionLocalProvider(LocalStartMargin provides 48.dp) {
                        Stage(backdrop?.id?.toString(), { name -> if (white) whiteImage() else scene(name, 960, 540) }) {
                            if (inMenu) {
                                MainMenuScaffold(
                                    destination = Destination.Home(),
                                    items = drawer,
                                    state = drawerState,
                                    userName = "Marco",
                                    onProfile = {},
                                    onNowPlaying = {},
                                    onSearch = {},
                                    onHome = {},
                                    onItem = { _, _ -> },
                                    onSettings = {},
                                    showClock = false,
                                    menu = menu,
                                ) { Rows(it) }
                            } else {
                                Rows(Modifier)
                            }
                        }
                    }
                }
            }
        }
        settle()
    }

    @androidx.compose.runtime.Composable
    private fun Rows(modifier: Modifier) {
        // As the app's navigation does: the page is removed and its state kept
        val holder = rememberSaveableStateHolder()
        if (visible) {
            holder.SaveableStateProvider("home") {
                StoryRows(
                    modifier = modifier.pageVeil(PageVeil.Home),
                    homeRows = rows,
                    position = position,
                    onFocusPosition = { position = it },
                    onClickItem = { at, item -> calls += "click ${at.row}:${at.column} ${item.name}" },
                    onLongClickItem = { at, item -> calls += "long ${at.row}:${at.column} ${item.name}" },
                    onClickPlay = { at, item -> calls += "play ${at.row}:${at.column} ${item.name}" },
                    showClock = false,
                    onUpdateBackdrop = {
                        backdrops += it.name.orEmpty()
                        backdrop = it
                    },
                    showLogo = true,
                    showViewMore = true,
                    onClickViewMore = { at, row -> calls += "more ${at.row}:${at.column}" },
                    header = { SectionName("Home", it.testTag("section_name")) },
                    featured = featured,
                    featuredWaiting = featuredWaiting,
                    featuredLabel = { reason },
                    featuredSeconds = seconds,
                    featuredDraw = draw,
                    featuredActions =
                        FeaturedActions(
                            open = { calls += "open ${it.name}" },
                            play = { calls += "watch ${it.name}" },
                            menu = { calls += "menu ${it.name}" },
                        ),
                )
            }
        }
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(800)
        composeTestRule.waitForIdle()
    }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        settle()
    }

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun exists(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun bounds(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .boundsInRoot
            .let { it.copy(it.left / 2, it.top / 2, it.right / 2, it.bottom / 2) }

    /** The focus is on one thing, on screen */
    private fun focusVisible() {
        val focused = composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes()
        val nodes = focused.filter { node -> focused.none { it.parent?.id == node.id } }
        assertEquals(1, nodes.size)
        val bounds = nodes[0].boundsInRoot
        assertTrue("$bounds", bounds.top >= 0 && bounds.bottom <= 1080 && bounds.left >= 0 && bounds.right <= 1920)
    }

    @Test
    fun itOpensOnTheFirstRowWithSomething() {
        rows = listOf(row("Vuota", emptyList()), row("Film", films("Film", 5)))
        show()
        focused("card_1_0")
        assert(!exists("row_0"))
    }

    @Test
    fun emptyLoadingAndErrorRows() {
        rows =
            listOf(
                HomeRowLoadingState.Loading(StringStringProvider("In arrivo")),
                HomeRowLoadingState.Error(StringStringProvider("Rotta"), "Il server non risponde"),
            )
        show()
        // Nothing to show yet: it waits for the content
        rows = listOf(rows[0], rows[1], row("Film", films("Film", 5)))
        settle()
        focused("card_2_0")
        press(Key.DirectionUp)
        focused("card_1_0")
        shot("home_05_riga_in_errore")
        press(Key.DirectionUp)
        focused("card_0_0")
        press(Key.DirectionDown, 2)
        focused("card_2_0")
    }

    @Test
    fun theRowsKeepTheirPlaceAndColumn() {
        rows = standard()
        show()
        focused("card_0_0")
        val top = bounds("row_0").top
        assertEquals(262f, top, 30f)
        press(Key.DirectionRight, 2)
        press(Key.DirectionDown)
        focused("card_1_0")
        assertEquals(top, bounds("row_1").top, 1f)
        press(Key.DirectionRight, 3)
        press(Key.DirectionDown)
        press(Key.DirectionUp)
        focused("card_1_3")
        press(Key.DirectionUp)
        focused("card_0_2")
        // Above the first row there is the name of the section
        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("section_name").assertIsFocused()
        press(Key.DirectionDown)
        focused("card_0_2")
    }

    @Test
    fun whatTheKeysDo() {
        rows = listOf(row("Film", films("Film", 2), viewMore = true))
        show()
        press(Key.DirectionCenter)
        press(Key.MediaPlay)
        press(Key.DirectionRight, 2)
        focused("card_0_2")
        press(Key.DirectionCenter)
        assertEquals(listOf("click 0:0 Film 1", "play 0:0 Film 1", "more 0:2"), calls)
    }

    @Test
    fun anUpdateKeepsTheFocusOnTheSameCard() {
        rows = standard()
        show()
        press(Key.DirectionDown)
        press(Key.DirectionRight, 3)
        focused("card_1_3")
        // The order changes: the focus follows the title
        val films = (rows[1] as HomeRowLoadingState.Success).items.filterNotNull()
        rows = rows.toMutableList().also { it[1] = row("Film aggiunti di recente", films.reversed(), viewMore = true) }
        settle()
        focused("card_1_8")
        focusVisible()
        // The card goes: the closest one
        rows = rows.toMutableList().also { it[1] = row("Film aggiunti di recente", films.reversed() - films[3], viewMore = true) }
        settle()
        focused("card_1_8")
        focusVisible()
        // The row empties: the closest row
        rows = rows.toMutableList().also { it[1] = row("Film aggiunti di recente", emptyList()) }
        settle()
        focusVisible()
        focused("card_2_0")
    }

    @Test
    fun theSelectionStaysOnTheSeriesWhenItsEpisodeChanges() {
        fun episode(name: String) = item(name, BaseItemKind.EPISODE, series = name.substringBefore(' '))

        fun continuing(vararg names: String) = listOf(row("Continua a guardare", names.map(::episode), landscape))
        rows = continuing("Alfa 1", "Beta 1", "Gamma 1")
        show()
        press(Key.DirectionRight)
        focused("card_0_1")
        // The next episode of Beta goes first, as after watching one
        rows = continuing("Beta 2", "Alfa 1", "Gamma 1")
        settle()
        focused("card_0_0")
        // In the same place
        rows = continuing("Beta 3", "Alfa 1", "Gamma 1")
        settle()
        focused("card_0_0")
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        focused("card_0_2")
        // Back from another page, such as the player
        visible = false
        settle()
        rows = continuing("Gamma 2", "Beta 3", "Alfa 1")
        visible = true
        settle()
        focused("card_0_0")
    }

    @Test
    fun backFromAnotherPage() {
        rows = standard()
        show()
        press(Key.DirectionRight, 4)
        press(Key.DirectionDown)
        press(Key.DirectionRight, 9)

        fun leaveAndReturn(change: () -> Unit) {
            visible = false
            settle()
            change()
            visible = true
            settle()
            focusVisible()
        }
        leaveAndReturn { }
        focused("card_1_9")
        // The other row remembers its card too
        press(Key.DirectionUp)
        focused("card_0_4")
        // The card went while the page was away: the closest one
        leaveAndReturn { rows = rows.toMutableList().also { it[0] = row("Continua", episodes.take(3), landscape) } }
        focused("card_0_2")
    }

    @Test
    fun theLastCardOfARowGoes() {
        rows = listOf(row("Film", films("Film", 3)), row("Altri", films("Altro", 3)))
        show()
        press(Key.DirectionRight, 2)
        rows = listOf(row("Film", films("Film", 2)), rows[1])
        settle()
        focused("card_0_1")
        focusVisible()
    }

    @Test
    fun tallLandscapeCardsStayWhole() {
        val tall = landscape.copy(heightDp = 236)
        rows = listOf(row("Grandi", episodes, tall), row("Film", films("Film", 5)))
        show()
        val card = bounds("card_0_0")
        assertTrue("$card", card.height >= 236f)
        assert(card.bottom < 540f) { "$card" }
        assertTrue(bounds("home_story").bottom <= bounds("row_0").top)
    }

    /** As the app's own Home: the backdrop is told of every move, without waiting */
    @Test
    fun theBackdropIsToldAtEveryMove() {
        rows = standard()
        show()
        backdrops.clear()
        composeTestRule.mainClock.autoAdvance = false
        repeat(5) {
            composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.mainClock.advanceTimeByFrame()
            assertEquals(it + 1, backdrops.size)
        }
    }

    private fun titles(vararg names: String) = names.map { item(it) }

    /** The band moves on by itself: the clock of these tests is only moved by hand */
    private fun showBand(vararg names: String = arrayOf("Uno", "Due", "Quattro")) {
        composeTestRule.mainClock.autoAdvance = false
        inMenu = true
        featured = titles(*names)
        rows = standard()
        show()
    }

    private fun elapse(ms: Long) {
        composeTestRule.mainClock.advanceTimeBy(ms)
        composeTestRule.waitForIdle()
    }

    private fun shownTitle(name: String) = composeTestRule.onNodeWithText(name).assertExists()

    @Test
    fun theBandIsWhereTheHomeStarts() {
        showBand()
        focused("featured_play")
        shownTitle("Uno")
        // Its image is the page's one, & the first row is under the commands
        assertEquals(listOf("Uno"), backdrops)
        assertEquals(424f, bounds("row_0").top, 1f)
        assertEquals(400f, bounds("featured_details").bottom, 1f)
        assertEquals(78f, 540f - bounds("card_0_0").top, 2f)
        assertEquals(48f, bounds("featured_play").left, 1f)
        assertTrue(bounds("title_data").bottom <= bounds("featured_play").top - 20)

        press(Key.DirectionDown)
        focused("featured_details")
        assertEquals(bounds("featured_play").left, bounds("featured_details").left, .5f)
        press(Key.DirectionDown)
        focused("card_0_0")
        assertTrue(exists("home_story"))
        assertTrue(bounds("row_0").top < 300)
        press(Key.DirectionUp)
        focused("featured_details")
        press(Key.DirectionUp)
        focused("featured_play")
        press(Key.DirectionUp)
        focused("section_name")
        press(Key.DirectionDown)
        focused("featured_play")
    }

    private val longTitle =
        "Le straordinarie avventure della spedizione scientifica oltre il circolo polare artico nell'inverno più lungo"

    private fun because(name: String) = FeaturedReason("Perché hai visto $name", "Scelto per te")

    private fun checkReason(title: String) {
        elapse(1500)
        val heading = bounds(title)
        val keys = bounds("featured_play")
        val data = bounds("title_data")
        reason = because(longTitle)
        settle()
        val label = bounds("featured_label")
        composeTestRule.onNodeWithText("Scelto per te").assertExists()
        assertEquals(heading.left, label.left, .5f)
        // A wide logo, here four times as wide as high, is seen only at the bottom of its room
        val seen = if (title == "story_logo") heading.bottom - heading.width / 4 else heading.top
        assertEquals(seen - 10, label.bottom, 1f)
        assertTrue("$label", label.width <= 300 && label.top >= 56)
        assertTrue("$heading $data", heading.width <= 500 && data.width <= 500 && data.height < 30)
        // Nothing moves for it
        assertEquals(heading, bounds(title))
        assertEquals(keys, bounds("featured_play"))
        reason = because("Dune")
        settle()
        composeTestRule.onNodeWithText("Perché hai visto Dune").assertExists()
    }

    @Test
    fun theReasonStandsOverALongTitle() {
        showBand(longTitle, "Due")
        checkReason("story_title")
    }

    @Test
    fun theReasonStandsOverALogo() {
        composeTestRule.mainClock.autoAdvance = false
        featured = listOf(item(longTitle, logo = true), item("Due"))
        rows = standard()
        show()
        checkReason("story_logo")
    }

    @Test
    fun theReasonIsLeftOutWithoutRoom() {
        fontScale = 1.8f
        showBand(longTitle, "Due")
        val heading = bounds("story_title")
        reason = because("Dune")
        settle()
        composeTestRule.onNodeWithTag("featured_label").assertIsNotDisplayed()
        assertEquals(heading, bounds("story_title"))
    }

    /** Only for the report: nothing is checked */
    @Test
    fun screenshotsOfTheReason() {
        if (System.getenv("REDESIGN_SHOTS") == null) return
        composeTestRule.mainClock.autoAdvance = false
        inMenu = true
        rows = standard()
        featured = listOf(item("Interstellar"), item("Due"))
        reason = because("Dune")
        show()
        elapse(1000)
        shot("motivo_it")
        white = true
        backdrop = featured[1]
        settle()
        shot("motivo_it_bianco")
        white = false
        featured = listOf(item(longTitle), item("Due"))
        reason = because(longTitle)
        elapse(1000)
        shot("motivo_it_titolo_lungo")
        featured = listOf(item(longTitle, logo = true), item("Due"))
        elapse(1000)
        shot("motivo_it_logo")
        reason = FeaturedReason("Because you watched $longTitle", "Picked for you")
        elapse(1000)
        shot("motivo_en_logo")
        featured = listOf(item(longTitle), item("Due"))
        elapse(1000)
        shot("motivo_en_titolo_lungo")
    }

    /** With the user's filters the titles come after the rows, which do not move for them */
    @Test
    fun theRowsLeaveTheTitlesTheirPlace() {
        featuredWaiting = true
        showBand(names = emptyArray())
        focused("featured_place")
        val before = bounds("row_0")
        assertEquals(424f, before.top, 1f)
        press(Key.DirectionCenter)
        assertTrue(calls.isEmpty())
        featured = titles("Uno", "Due")
        featuredWaiting = false
        settle()
        focused("featured_play")
        assertEquals(before, bounds("row_0"))
    }

    @Test
    fun whoIsInTheRowsStaysThere() {
        featuredWaiting = true
        showBand(names = emptyArray())
        press(Key.DirectionDown)
        focused("card_0_0")
        val before = bounds("card_0_0")
        featured = titles("Uno", "Due")
        featuredWaiting = false
        settle()
        focused("card_0_0")
        assertEquals(before, bounds("card_0_0"))
        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("featured_details").assertExists()
    }

    @Test
    fun withoutATitleTheFirstRowTakesTheFocus() {
        featuredWaiting = true
        showBand(names = emptyArray())
        featuredWaiting = false
        settle()
        focused("card_0_0")
        assertTrue(bounds("row_0").top < 300)
        assertTrue(!exists("featured_place"))
    }

    /** Long & thin, as wide as each other, the names start at the same point */
    @Test
    fun theKeysAreLongAndThin() {
        showBand()
        val (play, details) = bounds("featured_play") to bounds("featured_details")
        for (key in listOf(play, details)) {
            assertEquals(220f, key.width, .5f)
            assertEquals(36f, key.height, .5f)
        }
        assertEquals(8f, details.top - play.bottom, .5f)
        val names =
            listOf("featured_play", "featured_details").map { tag ->
                composeTestRule
                    .onNode(hasText("", substring = true) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .left / 2
            }
        assertEquals(names[0], names[1], .5f)
        // The same size with the focus
        press(Key.DirectionDown)
        assertEquals(play, bounds("featured_play"))
        assertEquals(details, bounds("featured_details"))
    }

    /** At rest a key is only a light: on a white image it is the page which darkens what is behind */
    @Test
    fun theKeysAreReadOnAWhiteImage() {
        white = true
        showBand()
        repeat(4) {
            elapse(500)
            composeTestRule.onRoot().captureToImage()
            Thread.sleep(250)
        }
        val image = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
        System.getenv("REDESIGN_SHOTS")?.let { save(image, "evidenza_bianca") }
        val key = bounds("featured_details")
        val y = ((key.top + 4) * 2).toInt()
        val text =
            androidx.core.graphics.ColorUtils.blendARGB(
                image.getPixel(((key.left + 60) * 2).toInt(), y),
                android.graphics.Color.WHITE,
                .9f,
            )
        // Where the name is, & as far as the end of the key
        for (x in listOf(key.left + 42, key.left + 110, key.right - 4)) {
            val behind = image.getPixel((x * 2).toInt(), y) or 0xFF000000.toInt()
            val contrast =
                androidx.core.graphics.ColorUtils
                    .calculateContrast(text or 0xFF000000.toInt(), behind)
            assertTrue("$contrast at $x", contrast >= 4.5)
        }
        // & it is there
        val outside = image.getPixel(((key.right + 6) * 2).toInt(), y)
        val inside = image.getPixel(((key.right - 6) * 2).toInt(), y)
        assertTrue(android.graphics.Color.green(inside) > android.graphics.Color.green(outside))
    }

    /** From either key, which keeps the focus */
    @Test
    fun leftAndRightChangeTheTitle() {
        showBand()
        for (key in listOf("featured_play", "featured_details")) {
            focused(key)
            press(Key.DirectionRight)
            focused(key)
            shownTitle("Due")
            press(Key.DirectionRight, 2)
            focused(key)
            shownTitle("Uno")
            press(Key.DirectionRight)
            press(Key.DirectionLeft)
            focused(key)
            shownTitle("Uno")
            assertTrue(!menu.isOpen)
            // On the first one, the menu; closed, the same key again
            press(Key.DirectionLeft)
            assertTrue(menu.isOpen)
            backInMenu()
            focused(key)
            shownTitle("Uno")
            press(Key.DirectionDown)
        }
    }

    @Test
    fun aHeldKeyDoesNotRunThroughTheTitles() {
        showBand()
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.DirectionRight)
            advanceEventTime(3000)
            keyUp(Key.DirectionRight)
        }
        settle()
        focused("featured_play")
        shownTitle("Due")
    }

    private fun hold(key: Key) {
        composeTestRule.onRoot().performKeyInput {
            keyDown(key)
            advanceEventTime(1000)
            keyUp(key)
        }
        settle()
    }

    @Test
    fun whatTheKeysDoOnATitle() {
        showBand()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        hold(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        press(Key.MediaPlay)
        hold(Key.DirectionCenter)
        assertEquals(listOf("watch Due", "menu Due", "open Due", "watch Due", "menu Due"), calls)
        // Back from the title: the same one, with the focus on the same key
        visible = false
        settle()
        visible = true
        settle()
        focused("featured_details")
        shownTitle("Due")
        // From the rows it is the key next to them
        press(Key.DirectionUp)
        press(Key.DirectionDown, 2)
        focused("card_0_0")
        press(Key.DirectionUp)
        focused("featured_details")
    }

    @Test
    fun itMovesOnByItselfOnlyWhileLookedAt() {
        showBand()
        elapse(8000)
        shownTitle("Due")
        // Any press starts the eight seconds again
        elapse(5000)
        press(Key.DirectionDown)
        elapse(5000)
        shownTitle("Due")
        press(Key.DirectionRight)
        shownTitle("Quattro")
        elapse(5000)
        shownTitle("Quattro")
        elapse(3000)
        shownTitle("Uno")
        // Still with the menu open
        press(Key.DirectionLeft)
        assertTrue(menu.isOpen)
        elapse(20_000)
        backInMenu()
        shownTitle("Uno")
        // Still with the focus elsewhere
        press(Key.DirectionUp, 2)
        elapse(20_000)
        shownTitle("Uno")
        press(Key.DirectionDown, 3)
        elapse(20_000)
        press(Key.DirectionUp)
        shownTitle("Uno")
    }

    @Test
    fun theDurationIsTheChosenOne() {
        seconds = 20
        showBand()
        elapse(15_000)
        shownTitle("Uno")
        elapse(5_000)
        shownTitle("Due")
        seconds = 5
        settle()
        elapse(5_000)
        shownTitle("Quattro")
    }

    @Test
    fun neverOnlyTheKeysChangeTheTitle() {
        seconds = 0
        showBand()
        elapse(60_000)
        shownTitle("Uno")
        press(Key.DirectionRight)
        shownTitle("Due")
        press(Key.DirectionLeft)
        shownTitle("Uno")
        focused("featured_play")
    }

    @Test
    fun newTitlesStartFromTheFirst() {
        showBand()
        press(Key.DirectionRight)
        shownTitle("Due")
        // Back from the settings with new ones, one of which was shown
        visible = false
        settle()
        featured = titles("Nove", "Due", "Sette")
        draw = 1
        visible = true
        settle()
        shownTitle("Nove")
        focused("featured_play")
    }

    /** OK pressed while the titles change by themselves is for the one which was being looked at */
    @Test
    fun okWhileTheTitleChangesIsForTheOneBefore() {
        showBand()
        var ms = 0
        while (backdrops.last() == "Uno" && ms++ < 1000) elapse(16)
        assertEquals("Due", backdrops.last())
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        settle()
        assertEquals(listOf("watch Uno"), calls)
        shownTitle("Uno")
        // Once it has changed it is for the new one
        calls.clear()
        press(Key.DirectionRight)
        elapse(1000)
        press(Key.DirectionCenter)
        assertEquals(listOf("watch Due"), calls)
    }

    @Test
    fun randomKeysNeverLoseTheFocus() {
        rows =
            standard() +
            HomeRowLoadingState.Error(StringStringProvider("Rotta"), "Errore") +
            row("Grandi", episodes, landscape.copy(heightDp = 200), viewMore = true) +
            HomeRowLoadingState.Loading(StringStringProvider("In arrivo"))
        show()
        val random = Random(1234)
        val keys = listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)
        repeat(200) {
            press(keys[random.nextInt(keys.size)])
            focusVisible()
        }
    }

    private fun shot(
        name: String,
        wait: Long = 100,
    ) {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureToImage()
        Thread.sleep(900L)
        composeTestRule.mainClock.advanceTimeBy(wait)
        composeTestRule.waitForIdle()
        val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Only for the report: nothing is checked */
    @Test
    fun screenshots() {
        if (System.getenv("REDESIGN_SHOTS") == null) return
        rows = listOf(standard()[1], standard()[0], standard()[2])
        show()
        shot("home_01_riposo")
        press(Key.DirectionDown)
        shot("home_02_seconda_riga_episodio_con_logo")
        press(Key.DirectionRight)
        shot("home_03_episodio_senza_logo")
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { keyDown(Key.DirectionRight) }
        composeTestRule.mainClock.advanceTimeBy(190)
        shot("home_03b_scorrendo", 0)
        composeTestRule.onRoot().performKeyInput { keyUp(Key.DirectionRight) }
        composeTestRule.mainClock.autoAdvance = true
        rows = listOf(row("Panoramiche con titoli", episodes, landscape.copy(heightDp = 200)), standard()[1])
        settle()
        press(Key.DirectionUp)
        shot("home_04_panoramiche_con_titoli")
    }

    /** Only for the report: nothing is checked */
    @Test
    fun screenshotsOfTheCorrections() {
        if (System.getenv("REDESIGN_SHOTS") == null) return
        drawer =
            NavDrawerItemState(
                items =
                    listOf(NavDrawerItem.Favorites, NavDrawerItem.Discover) +
                        listOf("Film", "Film 4K", "Serie TV", "Anime", "Documentari", "Collezioni").map { library(it) },
                moreItems = listOf(library("Musica", CollectionType.MUSIC)),
                nowPlayingEnabled = false,
            )
        drawerState = NavDrawerState(selectedIndex = -1)
        showBand("Interstellar", "Due", "Quattro", "Cinque", "Sette")
        elapse(2000)
        shot("evidenza")
        press(Key.DirectionDown, 2)
        shot("evidenza_dopo_giu")
        press(Key.DirectionUp, 3)
        shot("nome_con_focus")
        press(Key.DirectionDown)
        shot("nome_a_riposo")
        press(Key.DirectionLeft)
        settle()
        val page = composeTestRule.onAllNodes(isRoot())
        val menuShot = composeTestRule.onNode(isDialog()).captureToImage().asAndroidBitmap()
        val pageShot =
            (0..1)
                .map { page[it].captureToImage().asAndroidBitmap() }
                .firstOrNull { !it.sameAs(menuShot) }
                ?: menuShot
        val both = pageShot.copy(Bitmap.Config.ARGB_8888, true)
        Canvas(both).drawBitmap(menuShot, 0f, 0f, null)
        save(both, "menu")
    }

    private fun library(
        name: String,
        type: CollectionType = CollectionType.MOVIES,
    ): ServerNavDrawerItem {
        val id = UUID.nameUUIDFromBytes(name.toByteArray())
        return ServerNavDrawerItem(id, name, Destination.MediaItem(id, BaseItemKind.FOLDER), type)
    }

    private fun save(
        bitmap: Bitmap,
        name: String,
    ) {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun video() {
        val dir = System.getenv("REDESIGN_FRAMES")?.let { File(it, "home").apply { mkdirs() } } ?: return
        rows = standard()
        show()
        composeTestRule.mainClock.autoAdvance = false
        var frame = 0

        fun record(count: Int) =
            repeat(count) {
                composeTestRule.mainClock.advanceTimeBy(33)
                val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
                File(dir, "%04d.png".format(frame++)).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 90, it) }
            }
        record(20)
        with(Key) {
            listOf(
                DirectionRight,
                DirectionRight,
                DirectionRight,
                DirectionDown,
                DirectionRight,
                DirectionRight,
                DirectionRight,
                DirectionRight,
                DirectionDown,
                DirectionRight,
                DirectionUp,
                DirectionUp,
                DirectionUp,
                DirectionDown,
            )
        }.forEach {
            composeTestRule.onRoot().performKeyInput { pressKey(it) }
            record(18)
        }
    }

    private fun backInMenu() {
        composeTestRule.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    /** ← on the first card opens the menu, and closing it finds that card again */
    @Test
    fun theMenuGivesTheFocusBackToTheCard() {
        inMenu = true
        rows = standard()
        show()
        listOf("card_0_0", "card_1_0", "card_2_0").forEachIndexed { row, card ->
            if (row > 0) press(Key.DirectionDown)
            focused(card)
            val top = bounds(card).top
            press(Key.DirectionLeft)
            assertTrue("open from $card", menu.isOpen)
            backInMenu()
            assertTrue(!menu.isOpen)
            focused(card)
            assertEquals(top, bounds(card).top, 0f)
        }
    }

    @Test
    fun theNameOfTheSectionStillTakesTheFocusFromAbove() {
        inMenu = true
        rows = standard()
        show()
        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("section_name").assertIsFocused()
        press(Key.DirectionLeft)
        assertTrue(menu.isOpen)
        backInMenu()
        composeTestRule.onNodeWithTag("section_name").assertIsFocused()
        press(Key.DirectionDown)
        focused("card_0_0")
    }

    @Test
    fun whatClickAndMenuDo() {
        val film = item("Film 1")
        val watching = row("c", listOf(film), type = HomeRowConfig.ContinueWatching())
        val other = row("o", listOf(film))
        assertEquals(Destination.Playback(film), homeClick(film, watching, true))
        assertEquals(film.destination(), homeClick(film, watching, false))
        assertEquals(film.destination(), homeClick(film, other, true))
        assertEquals(true to false, homeRemovals(watching))
        assertEquals(false to true, homeRemovals(row("n", emptyList(), type = HomeRowConfig.NextUp())))
        assertEquals(true to true, homeRemovals(row("x", emptyList(), type = HomeRowConfig.ContinueWatchingCombined())))
        assertEquals(false to false, homeRemovals(other))
    }

    @Test
    fun theStoryGivesWayToTheCards() {
        val usual = storyRowsMetrics(540.dp, 182.dp)
        assertEquals(262.dp, usual.rowTop)
        // The pages with tabs have their own places
        assertEquals(286.dp, storyRowsMetrics(540.dp, 182.dp, places = RowPlaces.UnderTabs).rowTop)
        assertEquals(3, storyFit(usual.storyRoom, false).plotLines)
        // Whatever the cards, under them the name of the next row & the top of its images
        for (height in listOf(100.dp, 172.dp, 200.dp, 230.dp)) {
            for (titles in listOf(true, false)) {
                val row = mediaRowHeight(height, titles)
                val next = storyRowsMetrics(540.dp, row).rowTop + row + RedesignTokens.RowGap + RedesignTokens.RowTitleHeight
                assertTrue("$height $titles $next", 540.dp - next >= 20.dp)
            }
        }
        val tall = storyRowsMetrics(540.dp, 300.dp)
        assert(tall.rowTop < 262.dp)
        assert(storyFit(tall.storyRoom, false).plotLines < 3)
    }
}
