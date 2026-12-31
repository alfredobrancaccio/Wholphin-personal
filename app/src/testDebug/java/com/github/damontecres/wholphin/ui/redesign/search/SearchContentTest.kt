package com.github.damontecres.wholphin.ui.redesign.search

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.redesign.menu.UnderTheMainMenu
import com.github.damontecres.wholphin.ui.redesign.menu.mainMenuOpen
import com.github.damontecres.wholphin.ui.redesign.menu.pressMenuKey
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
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
import java.util.UUID
import kotlin.random.Random

/** Remote control navigation of the new search page */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SearchContentTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private val keyboard =
        object : SoftwareKeyboardController {
            override fun show() {
                calls += "keyboard shown"
            }

            override fun hide() {
                calls += "keyboard hidden"
            }
        }

    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            val bitmap = artwork(chain.request.data.toString())
                            SuccessResult(bitmap.asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    /** A gradient in place of the images */
    private fun artwork(url: String): Bitmap {
        val colors = listOf(0xFF2B5876, 0xFF4E4376, 0xFF134E5E, 0xFF71B280, 0xFF603813, 0xFFB29F94)
        val start = url.hashCode().mod(3) * 2
        return Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888).also {
            val shader =
                LinearGradient(0f, 0f, 200f, 300f, colors[start].toInt(), colors[start + 1].toInt(), Shader.TileMode.CLAMP)
            Canvas(it).drawPaint(Paint().apply { this.shader = shader })
        }
    }

    @After
    fun reset() {
        SingletonImageLoader.reset()
    }

    private fun item(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
    ) = BaseItem(
        BaseItemDto(
            id = UUID.nameUUIDFromBytes(name.toByteArray()),
            type = type,
            name = name,
            primaryImageAspectRatio = 2.0 / 3,
        ),
    )

    private fun episode(name: String) =
        BaseItem(
            BaseItemDto(
                id = UUID.nameUUIDFromBytes(name.toByteArray()),
                type = BaseItemKind.EPISODE,
                name = name,
                parentIndexNumber = 5,
                indexNumber = 14,
            ),
        )

    private val movies = List(8) { Grouped(item("Film $it")) }

    private val series =
        listOf(
            Grouped(item("Alfa", BaseItemKind.SERIES)),
            Grouped(item("Beta", BaseItemKind.SERIES), listOf(episode("Ozymandias"))),
        )

    private val discovered =
        List(3) {
            DiscoverItem(
                id = it,
                type = SeerrItemType.MOVIE,
                title = "Scoperta $it",
                subtitle = null,
                overview = null,
                availability = SeerrAvailability.UNKNOWN,
                releaseDate = null,
                posterUrl = null,
                backDropUrl = null,
                logoUrl = null,
                jellyfinItemId = null,
            )
        }

    private val separate =
        SearchBody(
            rows =
                listOf(
                    SearchRowModel(BaseItemKind.MOVIE, Found.Items(movies)),
                    SearchRowModel(BaseItemKind.SERIES, Found.Items(series)),
                ),
            discover = Found.Items(discovered),
        )

    private val combined =
        SearchBody(combined = Found.Items(movies + series), discover = Found.Items(discovered))

    private val query = mutableStateOf("")
    private var searches by mutableIntStateOf(0)
    private var body by mutableStateOf(SearchBody())
    private var options by mutableStateOf(
        SearchOptions(
            combined = false,
            voiceKey = false,
            types = listOf(BaseItemKind.MOVIE to true, BaseItemKind.SERIES to true),
            discover = true,
        ),
    )
    private var visible by mutableStateOf(true)

    private val actions =
        SearchActions(
            onQueryChange = { query.value = it },
            onSearch = {
                searches++
                calls += "search ${query.value}"
            },
            onClickItem = { _, _, entry -> calls += "open ${entry.item.name} ${entry.episode?.name}" },
            onLongClickItem = { _, _, entry -> calls += "menu ${entry.item.name}" },
            onPlay = { calls += "play ${it.playTarget.name}" },
            onClickDiscover = { calls += "discover ${it.title}" },
        )

    private val optionsActions =
        SearchOptionsActions(
            onCombined = {
                calls += "combined $it"
                options = options.copy(combined = it)
            },
            onVoiceKey = {
                calls += "voice $it"
                options = options.copy(voiceKey = it)
            },
            onType = { type ->
                calls += "type $type"
                options = options.copy(types = options.types.map { it.first to (it.second != (it.first == type)) })
            },
            onDiscover = { calls += "discover type" },
        )

    private var underMenu = false

    private fun show(voice: Boolean = false) {
        composeTestRule.setContent {
            WholphinTheme(true, AppThemeColors.PURPLE) {
                CompositionLocalProvider(
                    LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true),
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                    LocalSoftwareKeyboardController provides keyboard,
                ) {
                    dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
                    val holder = rememberSaveableStateHolder()
                    // The whole screen, as under the app's menu: see pagePadding()
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        val content: @Composable () -> Unit = {
                            if (visible) {
                                holder.SaveableStateProvider("search") {
                                    SearchContent(
                                        query = query,
                                        searches = searches,
                                        body = body,
                                        options = options,
                                        optionsActions = optionsActions,
                                        actions = actions,
                                        voiceKey =
                                            if (voice) {
                                                { modifier ->
                                                    androidx.tv.material3.Surface(onClick = {}, modifier = modifier) {
                                                        Text("mic")
                                                    }
                                                }
                                            } else {
                                                null
                                            },
                                    )
                                }
                            }
                        }
                        if (underMenu) UnderTheMainMenu { content() } else content()
                    }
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

    /** A key to the window which has the focus: the panel's, when open */
    private fun root() =
        if (composeTestRule.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNode(isDialog())
        } else {
            composeTestRule.onRoot()
        }

    private fun press(
        key: Key,
        times: Int = 1,
    ) {
        repeat(times) {
            root().performKeyInput { pressKey(key) }
            composeTestRule.waitForIdle()
        }
    }

    private var dispatcher: OnBackPressedDispatcher? = null

    private fun back() {
        composeTestRule.runOnUiThread { dispatcher!!.onBackPressed() }
        composeTestRule.waitForIdle()
    }

    /** Held long enough to repeat */
    private fun hold(key: Key) {
        root().performKeyInput {
            keyDown(key)
            advanceEventTime(2000)
            keyUp(key)
        }
        composeTestRule.waitForIdle()
    }

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun shown(text: String) = composeTestRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun exists(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `the margins are 48 dp and the options open under their key`() {
        body = combined
        query.value = "a"
        options = options.copy(combined = true)
        show()

        val screen = composeTestRule.onRoot().getUnclippedBoundsInRoot()
        val key = bounds("options")
        assertEquals(48f, (screen.right - key.right).value, 1f)
        assertEquals(48f, bounds("card_grid_0").left.value, 1f)
        val tab = composeTestRule.onNodeWithText("Libreria", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(48f, tab.left.value, 1f)

        press(Key.DirectionRight)
        focused("options")
        press(Key.DirectionCenter)
        val panel = bounds("player_panel")
        // The tag is inside the panel's own padding: its rows end where the key does
        assertEquals(key.right.value, panel.right.value, 1f)
        assertEquals((key.bottom + 6.dp).value, (panel.top - 8.dp).value, 1f)
    }

    private fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    @Test
    fun `the field opens the keyboard on OK only and it closes after the search`() {
        show()
        focused("search_field")
        assertTrue(calls.isEmpty())

        press(Key.DirectionCenter)
        composeTestRule.onNodeWithTag("search_field").performTextInput("fil")
        body = separate
        settle()
        composeTestRule.onNodeWithTag("search_field").performImeAction()
        settle()

        assertEquals("fil", query.value)
        assertEquals(listOf("keyboard shown", "search fil", "keyboard hidden"), calls.distinct())
        focused("card_MOVIE_0")
    }

    @Test
    fun `Back closes the keyboard, then leaves the field`() {
        body = separate
        show()
        press(Key.DirectionCenter)
        back()
        focused("search_field")
        assertEquals(listOf("keyboard shown", "keyboard hidden"), calls)

        back()
        focused("options")
    }

    @Test
    fun `the voice key, only when there is one and it is wanted`() {
        options = options.copy(voiceKey = true)
        show(voice = true)
        assertTrue(shown("mic"))

        options = options.copy(voiceKey = false)
        composeTestRule.waitForIdle()
        assertTrue(!shown("mic"))
    }

    @Test
    fun `separate results, one row per type with the episode under its series`() {
        body = separate
        query.value = "a"
        show()

        press(Key.DirectionDown)
        focused("card_MOVIE_0")
        press(Key.DirectionDown)
        focused("card_SERIES_0")
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertTrue(shown("S5 E14 · Ozymandias"))
        press(Key.DirectionDown)
        focused("card_discover_0")
        press(Key.DirectionCenter)

        assertEquals(listOf("open Beta Ozymandias", "discover Scoperta 0"), calls)
        press(Key.DirectionUp, 3)
        focused("search_field")
    }

    @Test
    fun `combined results in a grid with its tabs`() {
        body = combined
        query.value = "a"
        options = options.copy(combined = true)
        show()

        press(Key.DirectionDown)
        focused("tab_0")
        press(Key.DirectionDown)
        focused("card_grid_0")
        press(Key.MediaPlay)
        assertEquals(listOf("play Film 0"), calls)

        press(Key.DirectionUp)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        focused("card_grid_0")
        press(Key.DirectionCenter)
        assertEquals("discover Scoperta 0", calls.last())
    }

    @Test
    fun `searching, failed and nothing found keep the focus on the field`() {
        query.value = "a"
        body = SearchBody(rows = listOf(SearchRowModel(BaseItemKind.MOVIE, Found.Searching)))
        show()
        assertTrue(exists("search_message"))
        focused("search_field")

        body = SearchBody(rows = listOf(SearchRowModel(BaseItemKind.MOVIE, Found.Failed("server offline"))))
        settle()
        assertTrue(shown("server offline"))
        focused("search_field")

        body = SearchBody(rows = listOf(SearchRowModel(BaseItemKind.MOVIE, Found.Items(emptyList()))))
        settle()
        assertTrue(shown("Nessun risultato"))
        focused("search_field")
    }

    @Test
    fun `a card taken away by a new search leaves the focus on the field`() {
        body = separate
        show()
        press(Key.DirectionDown)

        body = SearchBody(rows = listOf(SearchRowModel(BaseItemKind.MOVIE, Found.Searching)))
        settle()

        focused("search_field")
    }

    @Test
    fun `the options panel, one level at a time`() {
        show()
        press(Key.DirectionRight)
        focused("options")
        press(Key.DirectionCenter)
        settle()
        focused("option_combined")
        assertTrue(calls.isEmpty())
        press(Key.DirectionCenter)
        assertEquals(listOf("combined true"), calls)

        press(Key.DirectionDown, 2)
        press(Key.DirectionCenter)
        settle()
        focused("type_MOVIE")
        press(Key.DirectionCenter)
        press(Key.Back)
        settle()
        focused("option_types")
        press(Key.DirectionLeft)
        settle()
        focused("options")

        press(Key.DirectionCenter)
        settle()
        press(Key.DirectionDown, 2)
        press(Key.DirectionCenter)
        settle()
        hold(Key.DirectionLeft)
        settle()
        focused("option_types")
        press(Key.DirectionCenter)
        settle()
        hold(Key.Back)
        settle()
        focused("option_types")
        press(Key.Back)
        settle()
        focused("options")
    }

    @Test
    fun `back from an opened title the focus is on it`() {
        body = separate
        show()
        press(Key.DirectionDown, 2)
        press(Key.DirectionRight)
        focused("card_SERIES_1")

        visible = false
        settle()
        visible = true
        settle()

        focused("card_SERIES_1")
    }

    @Test
    fun `back to the grid on the same title`() {
        body = combined
        options = options.copy(combined = true, discover = null)
        body = SearchBody(combined = Found.Items(movies + series))
        show()
        press(Key.DirectionDown)
        press(Key.DirectionRight, 3)
        focused("card_grid_3")

        visible = false
        settle()
        visible = true
        settle()

        focused("card_grid_3")
    }

    @Test
    fun `200 random presses never lose the focus`() {
        body = separate
        show()
        val keys = listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight, Key.DirectionCenter)
        val random = Random(2024)
        repeat(200) { number ->
            press(keys[random.nextInt(keys.size)])
            val count = composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().size
            assertTrue("No focus after press $number", count > 0)
        }
    }

    @Test
    fun theMenuKeyOpensTheMainMenuFromACoverAndAnEpisodeAndGivesTheFocusBack() {
        underMenu = true
        query.value = "a"
        body = SearchBody(combined = Found.Items(movies + Grouped(episode("Ozymandias"))))
        show()
        for (moves in listOf(3, 5)) {
            composeTestRule.onNodeWithTag("search_field").requestFocus()
            settle()
            press(Key.DirectionDown)
            press(Key.DirectionRight, moves)
            val here =
                composeTestRule
                    .onAllNodes(isFocused())
                    .fetchSemanticsNodes()
                    .single()
                    .id
            composeTestRule.pressMenuKey()
            assertTrue(composeTestRule.mainMenuOpen())
            composeTestRule.pressMenuKey()
            assertTrue(!composeTestRule.mainMenuOpen())
            assertEquals(
                here,
                composeTestRule
                    .onAllNodes(isFocused())
                    .fetchSemanticsNodes()
                    .single()
                    .id,
            )
        }
        assertEquals(emptyList<String>(), calls.filter { it.startsWith("menu") })
    }
}
