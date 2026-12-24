package com.github.damontecres.wholphin.ui.redesign.recommended

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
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
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.BackdropResult
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.RecommendedState
import com.github.damontecres.wholphin.ui.components.RecommendedViewModel
import com.github.damontecres.wholphin.ui.components.TabDetails
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.RedesignBackdrop
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.hasOwnBackdrop
import com.github.damontecres.wholphin.ui.redesign.library.LibraryScaffold
import com.github.damontecres.wholphin.ui.redesign.library.LibraryTabRow
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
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
import java.io.File
import java.util.UUID
import kotlin.random.Random

/** The Recommended tab under a library's tabs, with the remote. REDESIGN_SHOTS saves screenshots */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class RecommendedTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val shots = System.getenv("REDESIGN_SHOTS")

    private fun movie(
        row: Int,
        index: Int,
    ) = BaseItem(
        BaseItemDto(
            id = UUID(row.toLong(), index.toLong()),
            type = BaseItemKind.MOVIE,
            name = "Film $row-$index",
            overview = "La trama del film $row-$index, abbastanza lunga da andare su due righe quando lo spazio lo permette.",
            productionYear = 2024,
        ),
    )

    private fun row(
        title: String,
        row: Int,
        count: Int = 10,
        viewMore: Boolean = false,
    ) = HomeRowLoadingState.Success(
        StringStringProvider(title),
        List(count) { movie(row, it) },
        HomeRowViewOptions(),
        showViewMore = viewMore,
    )

    private val rows =
        listOf(
            row("Continua a guardare", 0, count = 3, viewMore = true),
            row("Usciti di recente", 1, count = 0),
            row("Aggiunti di recente", 2),
            row("Suggerimenti", 3),
        )

    private val state = MutableStateFlow(RecommendedState(LoadingState.Success, rows))

    private val viewModel =
        mockk<RecommendedViewModel>(relaxed = true) {
            every { this@mockk.state } returns this@RecommendedTest.state
            every { canDelete(any(), any()) } returns false
        }

    private var openTab by mutableIntStateOf(0)
    private var shown by mutableStateOf(true)
    private var header by mutableStateOf(true)

    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            val size = if ("backdrop" in chain.request.data.toString()) 960 to 540 else 200 to 300
                            val bitmap = Bitmap.createBitmap(size.first, size.second, Bitmap.Config.ARGB_8888)
                            Canvas(bitmap).drawPaint(
                                Paint().apply {
                                    shader =
                                        LinearGradient(
                                            0f,
                                            0f,
                                            size.first.toFloat(),
                                            size.second.toFloat(),
                                            0xFF2B5876.toInt(),
                                            0xFF4E4376.toInt(),
                                            Shader.TileMode.CLAMP,
                                        )
                                },
                            )
                            SuccessResult(bitmap.asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    @After
    fun reset() = SingletonImageLoader.reset()

    /** As the film library's page builds it, inside the padding of the menu's container */
    private fun show() {
        val preferences = UserPreferences(AppPreferences.getDefaultInstance(), null)
        val tabs =
            listOf(
                TabDetails(R.string.recommended),
                TabDetails(R.string.library),
                TabDetails(R.string.collections),
                TabDetails(R.string.genres),
            )
        composeTestRule.setContent {
            val holder = rememberSaveableStateHolder()
            CompositionLocalProvider(LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true)) {
                WholphinTheme {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        if (shots != null) {
                            // The app draws it behind the page
                            RedesignBackdrop(BackdropResult("b", "backdrop/1"), BackdropStyle.BACKDROP_DYNAMIC_COLOR)
                        }
                        if (shown) {
                            holder.SaveableStateProvider("page") {
                                LibraryScaffold(
                                    preferences = preferences,
                                    title = "Film",
                                    model = null,
                                    modifier = Modifier.padding(horizontal = SIDE),
                                    tabs = { LibraryTabRow(tabs, openTab) { openTab = it } },
                                    tabLabels = tabs.map { it.title.getString() },
                                    headerVisible = header,
                                ) {
                                    RecommendedScreen(preferences, viewModel, SIDE, { header = it.row < 1 }, playlists = {})
                                }
                            }
                        }
                    }
                }
            }
        }
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
    }

    private val keys =
        mapOf(
            "ok" to Key.DirectionCenter,
            "up" to Key.DirectionUp,
            "down" to Key.DirectionDown,
            "left" to Key.DirectionLeft,
            "right" to Key.DirectionRight,
            "back" to Key.Back,
            "play" to Key.MediaPlay,
        )

    private fun press(vararg names: String) =
        names.forEach { name ->
            composeTestRule.onAllNodes(isRoot()).onLast().performKeyInput { pressKey(keys.getValue(name)) }
            settle()
        }

    private fun exists(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun top(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .positionInRoot.y

    @Test
    fun theRowsAreUnderTheTabsAndDoNotMoveWhenTheyHide() {
        show()
        focused("card_0_0")
        assertTrue(exists("tab_0"))
        // The rows reach the edge of the screen, the empty one is not there
        assertEquals(
            0f,
            composeTestRule
                .onNodeWithTag("story_rows")
                .fetchSemanticsNode()
                .positionInRoot.x,
        )
        assertFalse(exists("row_1"))
        val story = top("home_story")
        press("down")
        focused("card_2_0")
        assertFalse(exists("tab_0"))
        assertEquals(story, top("home_story"))
        press("up")
        focused("card_0_0")
        assertTrue(exists("tab_0"))
    }

    @Test
    fun upToTheTabsAndBackToTheSameCard() {
        show()
        press("right", "right")
        focused("card_0_2")
        press("up")
        focused("tab_0")
        press("down")
        focused("card_0_2")
    }

    @Test
    fun openingPlayingViewMoreAndComingBack() {
        show()
        press("right")
        press("ok")
        verify { viewModel.navigationManager.navigateTo(rows[0].items[1]!!.destination()) }
        press("play")
        verify { viewModel.navigationManager.navigateTo(match { it is Destination.Playback }) }
        shown = false
        settle()
        shown = true
        settle()
        focused("card_0_1")
        press("right", "right")
        focused("card_0_3")
        press("ok")
        verify { viewModel.onClickViewMore(any(), rows[0]) }
    }

    @Test
    fun holdingOkOpensTheMenu() {
        show()
        composeTestRule.onAllNodes(isRoot()).onLast().performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(800)
            keyUp(Key.DirectionCenter)
        }
        settle()
        assertTrue(exists("player_panel"))
        press("back")
        focused("card_0_0")
    }

    @Test
    fun theBackdropIsTheWholeScreenOnlyOnThisTab() {
        val on =
            AppPreferences
                .getDefaultInstance()
                .toBuilder()
                .apply { interfacePreferences = interfacePreferences.toBuilder().setNewInterface(true).build() }
                .build()
        val library =
            Destination.MediaItem(
                BaseItem(BaseItemDto(id = UUID(9, 9), type = BaseItemKind.COLLECTION_FOLDER, collectionType = CollectionType.MOVIES)),
            )
        assertFalse(hasOwnBackdrop(UserPreferences(on, null), library))
        show()
        assertTrue(hasOwnBackdrop(UserPreferences(on, null), library))
        assertFalse(hasOwnBackdrop(UserPreferences(AppPreferences.getDefaultInstance(), null), library))
        shown = false
        settle()
        assertFalse(hasOwnBackdrop(UserPreferences(on, null), library))
    }

    @Test
    fun randomKeysNeverLoseTheFocus() {
        show()
        val random = Random(20261224)
        repeat(200) { step ->
            val key = listOf("up", "down", "left", "right", "right", "down").random(random)
            press(key)
            assertTrue("No focus after step $step ($key)", composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun screenshots() {
        val dir = shots ?: return
        show()

        fun shot(name: String) {
            fun capture() =
                composeTestRule
                    .onAllNodes(isRoot())
                    .onFirst()
                    .captureToImage()
                    .asAndroidBitmap()
            capture()
            Thread.sleep(RedesignTokens.BACKDROP_MS + 100L)
            composeTestRule.mainClock.advanceTimeBy(100)
            composeTestRule.waitForIdle()
            File(dir, "$name.png").outputStream().use { capture().compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        press("right")
        shot("1_consigliati")
        press("up")
        shot("2_schede")
        press("down", "down")
        shot("3_riga_successiva")
    }

    private companion object {
        /** What the menu's container leaves at each side of a library page */
        val SIDE = PlayerTheme.ScreenPadding - 16.dp
    }
}
