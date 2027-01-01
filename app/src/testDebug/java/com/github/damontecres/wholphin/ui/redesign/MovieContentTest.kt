package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import android.graphics.Bitmap
import android.os.Looper
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ChosenStreams
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Chapter
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.StreamChoiceResult
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.detail.movie.MovieState
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.redesign.home.RowPlaces
import com.github.damontecres.wholphin.ui.redesign.home.storyRowsMetrics
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DataLoadingState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ExtraType
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.VideoRange
import org.jellyfin.sdk.model.api.VideoRangeType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes

/** Remote control navigation of the new movie page. Set REDESIGN_SHOTS to a folder to save screenshots */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class MovieContentTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private val logoRequests = mutableListOf<String>()

    /** The logos arrive when this is completed */
    private var logos = CompletableDeferred(Unit)

    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            val url = chain.request.data.toString()
                            if (url.startsWith("Logo/")) {
                                logoRequests.add(url)
                                logos.await()
                            }
                            if (url.startsWith("Broken/")) {
                                return@Interceptor ErrorResult(null, chain.request, IllegalStateException())
                            }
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

    /** A gradient in the shape of the kind of image asked for */
    private fun artwork(url: String): Bitmap {
        val (width, height) =
            when {
                "backdrop" in url -> 960 to 540
                "Chapter" in url -> 320 to 180
                "person" in url -> 200 to 200
                else -> 200 to 300
            }
        return scene(url, width, height)
    }

    private val imageUrlService =
        mockk<ImageUrlService> {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers {
                val kind = if (secondArg<ImageType>() == ImageType.LOGO) "Logo" else "item"
                "$kind/${firstArg<BaseItem>().id}"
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
                    blur = anyNullable(),
                    backgroundColor = anyNullable(),
                    foregroundLayer = anyNullable(),
                    imageIndex = anyNullable(),
                )
            } answers { "${secondArg<ImageType>().serialName}/${firstArg<UUID>()}" }
        }

    private fun item(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
        overview: String? = "Trama di esempio di «$name»: il racconto in alto segue la scheda con il focus.",
        positionMinutes: Int = 0,
    ) = BaseItem(
        BaseItemDto(
            id = UUID.nameUUIDFromBytes(name.toByteArray()),
            type = type,
            name = name,
            overview = overview,
            productionYear = 2024,
            runTimeTicks = 134.minutes.inWholeMilliseconds * 10_000,
            officialRating = "16+",
            genres = listOf("Drammatico", "Avventura"),
            taglines = listOf("La costa non aspetta"),
            primaryImageAspectRatio = 2.0 / 3,
            userData =
                UserItemDataDto(
                    playbackPositionTicks = positionMinutes.minutes.inWholeMilliseconds * 10_000,
                    playCount = 0,
                    isFavorite = false,
                    played = false,
                    key = name,
                    itemId = UUID.nameUUIDFromBytes(name.toByteArray()),
                    playedPercentage = positionMinutes / 134.0 * 100,
                ),
        ),
    )

    private val movie = item("Il faro sulla scogliera", positionMinutes = 68)

    private fun videoStream() =
        mockk<MediaStream>(relaxed = true) {
            every { width } returns 3840
            every { height } returns 2160
            every { isInterlaced } returns false
            every { codec } returns "hevc"
            every { videoRange } returns VideoRange.HDR
            every { videoRangeType } returns VideoRangeType.HDR10
            every { videoDoViTitle } returns null
        }

    private fun track(
        kind: MediaStreamType,
        trackCodec: String,
    ) = mockk<MediaStream>(relaxed = true) {
        every { type } returns kind
        every { codec } returns trackCodec
        every { profile } returns null
        every { channelLayout } returns "5.1".takeIf { kind == MediaStreamType.AUDIO }
        every { language } returns "ita"
        every { isHearingImpaired } returns false
        every { isExternal } returns false
    }

    /** A chosen source with two audio tracks and one subtitle */
    private fun chosenStreams(): ChosenStreams {
        val audio = track(MediaStreamType.AUDIO, "eac3")
        val subtitle = track(MediaStreamType.SUBTITLE, "subrip")
        val source =
            mockk<MediaSourceInfo>(relaxed = true) {
                every { mediaStreams } returns listOf(audio, track(MediaStreamType.AUDIO, "ac3"), subtitle)
            }
        return ChosenStreams(
            itemPlayback = null,
            audioStc = emptyList(),
            subtitleStc = emptyList(),
            itemId = movie.id,
            source = source,
            videoStream = videoStream(),
            audioStream = StreamChoiceResult(audio, mockk(relaxed = true)),
            subtitleStream = StreamChoiceResult(subtitle, mockk(relaxed = true)),
            subtitlesDisabled = false,
        )
    }

    private val state =
        MovieState(
            loading = DataLoadingState.Success(movie),
            people =
                listOf("Ada Riva", "Bruno Sala", "Carla Neri").map {
                    Person(UUID.nameUUIDFromBytes(it.toByteArray()), it, "Cartografa", PersonKind.ACTOR, "person/$it", false)
                },
            chapters =
                List(6) {
                    Chapter(movie.id, "Capitolo ${it + 1}", (it * 12).minutes, null, it)
                },
            chosenStreams = chosenStreams(),
            similar =
                listOf("La marea lunga", "Le saline", "Nebbia sul molo", "L'ultimo traghetto", "Vento di terra", "Scirocco")
                    .map { item(it) },
        )

    private fun actions() =
        MovieActions(
            onPlay = { calls += "play ${it.inWholeMinutes}" },
            onShowOverview = { calls += "overview" },
            onWatched = { calls += "watched" },
            onFavorite = { calls += "favorite" },
            onMore = { calls += "more" },
            onTrailer = {},
            onChooseVersion = {},
            onClickItem = { calls += "item ${it.name}" },
            onLongClickItem = { calls += "long ${it.name}" },
            onClickExtra = {},
            onClickDiscover = {},
        )

    private var visible by mutableStateOf(true)

    /** The movie after something about it changed, such as marked as watched */
    private var changed by mutableStateOf<BaseItem?>(null)
    private var withBackdrop = true

    /** The background and text color the app's root gives to every page */
    @Composable
    private fun Page(
        backdrop: String? = null,
        content: @Composable () -> Unit,
    ) = Stage(backdrop, content = content)

    private fun show(
        movieState: MovieState = state,
        shownMovie: BaseItem = movie,
        theme: AppThemeColors = AppThemeColors.PURPLE,
    ) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService) {
                WholphinTheme(appThemeColors = theme) {
                    Page(shownMovie.id.toString().takeIf { withBackdrop }) {
                        UnderThePage()
                        // As the app's navigation does: the page is removed and its state kept
                        val holder = rememberSaveableStateHolder()
                        if (visible) {
                            holder.SaveableStateProvider("movie") {
                                CompositionLocalProvider(LocalStartMargin provides 48.dp) {
                                    MovieContent(
                                        movie = changed ?: shownMovie,
                                        state = movieState,
                                        showLogos = true,
                                        actions = actions(),
                                    )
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
        composeTestRule.mainClock.advanceTimeBy(800)
        composeTestRule.waitForIdle()
    }

    private fun press(keys: List<Key>) {
        keys.forEach { key ->
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            settle()
        }
    }

    private fun press(key: Key) = press(listOf(key))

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

    private fun exists(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun top(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .boundsInRoot
            .top / 2

    private fun left(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .positionInRoot.x / 2

    private fun size(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .size
            .let { it.width / 2 to it.height / 2 }

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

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

    @Test
    fun backFromARowReturnsToTheStartWithTheRowsAtTheirFirstCard() {
        show()
        press(listOf(Key.DirectionDown) + List(3) { Key.DirectionRight })
        focused("card_chapters_3")
        back()
        focused("resume_button")
        press(Key.DirectionDown)
        focused("card_chapters_0")
        press(listOf(Key.DirectionDown) + List(4) { Key.DirectionRight })
        focused("card_similar_4")
        back()
        focused("resume_button")
        assert("left" !in calls)
        press(Key.DirectionDown)
        focused("card_chapters_0")
        press(Key.DirectionDown)
        focused("card_similar_0")
        back()
        back()
        assertEquals(listOf("left"), calls)
    }

    private fun unstarted() = BaseItem(movie.data.copy(userData = movie.data.userData?.copy(playbackPositionTicks = 0)))

    @Test
    fun theFocusStaysOnItsKeyWhileOthersComeAndGo() {
        show()
        press(List(3) { Key.DirectionRight })
        focused("control_watched")

        changed = unstarted()
        settle()
        assert(!exists("control_restart"))
        focused("control_watched")

        changed = movie
        settle()
        assert(exists("control_restart"))
        focused("control_watched")
    }

    @Test
    fun aKeyWhichGoesUnderTheFocusLeavesItToItsNeighbour() {
        show()
        press(Key.DirectionRight)
        focused("control_restart")

        changed = unstarted()
        settle()
        focused("control_favorite")
    }

    @Test
    fun commandsOnlyForTheOpenTitle() {
        show()
        focused("resume_button")
        shot("film_01_riposo")

        // The people are not a row: they are in "More"
        assert(composeTestRule.onAllNodesWithText("Ada Riva").fetchSemanticsNodes().isEmpty())

        // Not this title: the commands go and the story comes down. On every row it is just above it
        press(Key.DirectionDown)
        focused("card_chapters_0")
        assert(exists("controls_hidden"))
        val loweredTitle = top("story_title")
        assert(composeTestRule.onAllNodesWithText("Il faro sulla scogliera").fetchSemanticsNodes().isNotEmpty())
        shot("film_03_capitoli")

        press(Key.DirectionDown)
        focused("card_similar_0")
        assert(exists("controls_hidden"))
        assertEquals(loweredTitle, top("story_title"), 60f)
        shot("film_04_simili")

        // Up brings the commands back, with the focus
        press(listOf(Key.DirectionUp, Key.DirectionUp))
        focused("resume_button")
        assert(exists("controls"))
        press(listOf(Key.DirectionRight, Key.DirectionRight))
        focused("control_favorite")
        press(listOf(Key.DirectionDown, Key.DirectionUp))
        focused("control_favorite")
    }

    /** Above a row there is all, as on the Home: of the movie on its chapters, of each title on the others */
    @Test
    fun theRowsTellTheWholeStory() {
        fun shown(text: String) = composeTestRule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

        show(state.copy(collections = emptyList()))
        press(Key.DirectionDown)
        focused("card_chapters_0")
        repeat(2) {
            assert(shown("Il faro sulla scogliera"))
            assert(shown("Trama di esempio di «Il faro sulla scogliera»"))
            assert(shown("Drammatico"))
            press(Key.DirectionRight)
        }
        // The name of the chapter is only under its image
        assertEquals(1, composeTestRule.onAllNodesWithText("Capitolo 3").fetchSemanticsNodes().size)

        press(Key.DirectionDown)
        for (name in listOf("La marea lunga", "Le saline")) {
            assert(shown("Trama di esempio di «$name»"))
            assert(shown("Drammatico"))
            press(Key.DirectionRight)
        }
        // The same place as on the Home, over the row
        val story = composeTestRule.onNodeWithTag("story").fetchSemanticsNode().boundsInRoot
        val rows = storyRowsMetrics(540.dp, mediaRowHeight(172.dp, false), places = RowPlaces.OfATitle)
        assertEquals(RowPlaces.Home.storyTop.value, story.top / 2, 1f)
        assertEquals(rows.rowTop.value, top("rows"), 1f)
    }

    @Test
    fun cardsKeepTheAppsSizes() {
        show()
        press(Key.DirectionDown)
        // A card is as large as its image, plus the two label lines: the focus is drawn outside
        assertEquals(120 + 46, size("card_chapters_0").second)
        assertEquals(213, size("card_chapters_0").first)
        press(Key.DirectionDown)
        assertEquals(172 * 2 / 3, size("card_similar_0").first)
        // Posters of movies & series go without a name under them
        assertEquals(172, size("card_similar_0").second)
    }

    @Test
    fun okDependsOnTheContent() {
        show()
        press(Key.DirectionCenter)
        press(listOf(Key.DirectionUp, Key.DirectionCenter))
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight, Key.DirectionCenter))
        press(listOf(Key.DirectionDown, Key.DirectionCenter))
        assertEquals(
            listOf("play 68", "overview", "play 12", "item La marea lunga"),
            calls,
        )
    }

    @Test
    fun comingBackFindsTheSameElement() {
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight, Key.DirectionRight))
        focused("card_similar_2")
        visible = false
        settle()
        visible = true
        settle()
        focused("card_similar_2")
        assert(exists("controls_hidden"))

        press(listOf(Key.DirectionUp, Key.DirectionUp, Key.DirectionRight))
        focused("control_restart")
        visible = false
        settle()
        visible = true
        settle()
        focused("control_restart")
    }

    @Test
    fun fastScrollingKeepsTheFocusAndTheStory() {
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        composeTestRule.mainClock.autoAdvance = false
        repeat(5) {
            composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
            composeTestRule.mainClock.advanceTimeBy(50)
        }
        composeTestRule.mainClock.autoAdvance = true
        settle()
        focused("card_similar_5")
        // Only above the rows: the poster has no name under it
        assertEquals(1, composeTestRule.onAllNodesWithText("Scirocco").fetchSemanticsNodes().size)
    }

    @Test
    fun missingDataAndLongTitle() {
        val long =
            item(
                "Cronache dettagliate di una lunghissima traversata invernale tra le isole dimenticate del nord",
                overview = null,
            )
        withBackdrop = false
        show(
            MovieState(loading = DataLoadingState.Success(long)),
            shownMovie = long,
            theme = AppThemeColors.OLED_BLACK,
        )
        focused("resume_button")
        listOf("story_plot", "control_restart", "control_trailer", "control_version", "rows_card").forEach {
            assert(!exists(it)) { it }
        }
        shot("film_05_dati_mancanti")
        press(Key.DirectionDown)
        focused("resume_button")
    }

    @Test
    fun secondTheme() {
        show(theme = AppThemeColors.BOLD_BLUE)
        shot("film_06_tema_blu")
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        shot("film_07_tema_blu_simili")
    }

    @Test
    fun otherPanel() {
        var closed = false
        var open by mutableStateOf(false)
        val clicked = mutableListOf<String>()
        composeTestRule.setContent {
            WholphinTheme(appThemeColors = AppThemeColors.PURPLE) {
                if (open) {
                    Page {
                        Box(Modifier.fillMaxSize().padding(48.dp), contentAlignment = Alignment.CenterEnd) {
                            ContextMenuPanel(
                                title = movie.name!!,
                                dialogItems =
                                    listOf("Riprendi", "Ricomincia", "Aggiungi a playlist").map { label ->
                                        DialogItem(label, Icons.Default.PlayArrow) { clicked += label }
                                    },
                                onDismissRequest = { closed = true },
                                dismissOnClick = false,
                                fromLongClick = true,
                            )
                        }
                    }
                } else {
                    val requester = remember { FocusRequester() }
                    Surface(onClick = {}, onLongClick = { open = true }, modifier = Modifier.focusRequester(requester)) {
                        Text("scheda")
                    }
                    LaunchedEffect(Unit) { requester.requestFocus() }
                }
            }
        }
        settle()
        // OK is still held when the panel opens: its release does nothing
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(1500)
        }
        settle()
        composeTestRule.onRoot().performKeyInput { keyUp(Key.DirectionCenter) }
        settle()
        assert(open)
        assertEquals(emptyList<String>(), clicked)
        shot("film_08_altro")
        press(listOf(Key.DirectionDown, Key.DirectionCenter))
        assertEquals(listOf("Ricomincia"), clicked)
        press(Key.Back)
        assert(closed)
    }

    /** The panel is fed by the app's context menu: same entries, same conditions */
    @Test
    fun otherPanelHasTheContextMenuEntries() {
        var canDelete by mutableStateOf(true)
        composeTestRule.setContent {
            WholphinTheme(appThemeColors = AppThemeColors.PURPLE) {
                CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
                    key(canDelete) {
                        ContextMenuDialog(
                            onDismissRequest = {},
                            getMediaSource = null,
                            preferredSubtitleLanguage = null,
                            contextMenu =
                                ContextMenu.ForBaseItem(
                                    fromLongClick = false,
                                    item = movie,
                                    chosenStreams = null,
                                    showGoTo = false,
                                    showStreamChoices = true,
                                    canDelete = canDelete,
                                    canRemoveContinueWatching = false,
                                    canRemoveNextUp = false,
                                    actions = mockk(relaxed = true),
                                ),
                        )
                    }
                }
            }
        }
        settle()

        fun shown(label: Int) =
            composeTestRule
                .onAllNodesWithText(ApplicationProvider.getApplicationContext<Context>().getString(label))
                .fetchSemanticsNodes()
                .isNotEmpty()
        assert(composeTestRule.onAllNodesWithTag("player_panel").fetchSemanticsNodes().size == 1)
        listOf(
            R.string.resume,
            R.string.restart,
            R.string.add_to_playlist,
            R.string.delete,
            R.string.mark_watched,
            R.string.add_favorite,
            R.string.play_with,
        ).forEach { assert(shown(it)) { it } }
        canDelete = false
        settle()
        assert(!shown(R.string.delete))
    }

    /** At least 16dp from the end of a row, focus frame included, to the title of the next one */
    @Test
    fun rowsAreSpaced() {
        show()
        val context = ApplicationProvider.getApplicationContext<Context>()

        fun gap(
            card: String,
            nextTitle: Int,
        ): Float? {
            val bottom =
                composeTestRule
                    .onNodeWithTag(card)
                    .fetchSemanticsNode()
                    .let { it.positionInRoot.y + it.size.height }
            val title =
                composeTestRule
                    .onAllNodesWithText(context.getString(nextTitle))
                    .fetchSemanticsNodes()
                    .firstOrNull()
                    ?.positionInRoot
                    ?.y
            return title?.let { (it - bottom) / 2 }
        }
        press(Key.DirectionDown)
        val underChapters = gap("card_chapters_0", R.string.more_like_this)!!
        assert(underChapters >= 16f) { underChapters }
    }

    /** 200 presses with a fixed seed, faster than the animations: the focus is never lost */
    @Test
    fun randomPressesNeverLoseTheFocus() {
        show()
        val keys = listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)
        val random = Random(42)
        repeat(200) { step ->
            val key = keys[random.nextInt(keys.size)]
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            composeTestRule.mainClock.advanceTimeBy(60)
            composeTestRule.waitForIdle()
            assertEquals("press $step", 1, composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().size)
        }
    }

    private fun withLogo(name: String) = item(name).let { BaseItem(it.data.copy(imageTags = mapOf(ImageType.LOGO to "logo"))) }

    private fun title(
        compact: Boolean = false,
        url: String = "Logo/faro",
    ) {
        composeTestRule.setContent { WholphinTheme { StoryTitle(title = "Il faro", compact = compact, logoUrl = url) } }
    }

    private fun textShown() = composeTestRule.onAllNodesWithText("Il faro").fetchSemanticsNodes().isNotEmpty()

    @Test
    fun aLoadedLogoIsThereAtTheFirstFrame() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // This is the main thread: its queue has to be run for the load to end
        MainScope().launch { Logos.load(context, "Logo/faro", IntSize(840, 180)) }
        repeat(100) {
            if (Logos["Logo/faro"] == null) shadowOf(Looper.getMainLooper()).idle()
        }
        composeTestRule.mainClock.autoAdvance = false
        title()
        assert(exists("story_logo"))
        assert(!textShown())
        assertEquals(1, logoRequests.size)
    }

    @Test
    fun aSlowLogoNeverShowsTheTextFirst() {
        logos = CompletableDeferred()
        composeTestRule.mainClock.autoAdvance = false
        title()
        // Slow, but within the time it has
        repeat(12) {
            composeTestRule.mainClock.advanceTimeBy(100)
            assert(!textShown()) { "text after ${(it + 1) * 100}ms" }
            assert(!exists("story_logo")) { "logo after ${(it + 1) * 100}ms" }
        }
        logos.complete(Unit)
        composeTestRule.mainClock.advanceTimeBy(100)
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(100)
        assert(exists("story_logo"))
        composeTestRule.mainClock.advanceTimeBy(3000)
        assert(!textShown())
    }

    @Test
    fun aLateOrFailedLogoLeavesTheText() {
        logos = CompletableDeferred()
        composeTestRule.mainClock.autoAdvance = false
        title()
        composeTestRule.mainClock.advanceTimeBy(1700)
        assert(textShown())
        // It arrives too late: no swap under the eyes
        logos.complete(Unit)
        repeat(3) {
            composeTestRule.mainClock.advanceTimeBy(200)
            composeTestRule.waitForIdle()
        }
        assert(textShown() && !exists("story_logo"))
    }

    @Test
    fun aMissingLogoIsTextAtOnce() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent { WholphinTheme { StoryTitle(title = "Il faro", compact = false, logoUrl = null) } }
        assert(textShown())
    }

    @Test
    fun aFailedLogoIsText() {
        title(url = "Broken/faro")
        composeTestRule.mainClock.advanceTimeBy(200)
        composeTestRule.waitForIdle()
        assert(textShown() && !exists("story_logo"))
    }

    /** Six logos from the first card, two at a time: what the cache holds with all the rows */
    @Test
    fun logosAreLoadedAhead() {
        val similar = List(25) { withLogo("Simile $it") }
        logos = CompletableDeferred()
        show(state.copy(people = emptyList(), chapters = emptyList(), similar = similar))
        repeat(3) { settle() }
        assertEquals(2, logoRequests.size)
        logos.complete(Unit)
        repeat(6) { settle() }
        assertEquals(6, logoRequests.size)

        // Down on the row, then along: each logo is already there
        press(Key.DirectionDown)
        repeat(5) {
            composeTestRule.mainClock.autoAdvance = false
            composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.mainClock.advanceTimeByFrame()
            assert(exists("story_logo")) { "move $it" }
            composeTestRule.mainClock.autoAdvance = true
            settle()
        }
    }

    /** The focus is an outline around the image only: nothing moves, nothing is covered or cut */
    @Test
    fun focusIsAnOutlineAroundTheImage() {
        show()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        focused("card_similar_0")

        fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

        fun pixel(
            x: Float,
            y: Float,
        ) = composeTestRule
            .onRoot()
            .captureToImage()
            .asAndroidBitmap()
            .getPixel(x.toInt(), y.toInt())

        // In pixels, two for each dp. The card comes forward, its image with it
        val first = bounds("card_similar_0")
        assertEquals(230 * RedesignTokens.CARD_SCALE, first.width, 2f)
        val image = 344 * RedesignTokens.CARD_SCALE
        // The bounds are cut to the row, which the card comes out of: the middle is the same
        val imageTop = first.center.y - 344 * RedesignTokens.CARD_SCALE / 2
        val middle = imageTop + image / 2
        val white = android.graphics.Color.WHITE
        // Just outside on the four sides of the image, also before the first card
        assertEquals("$first", white, pixel(first.left - 2, middle))
        assertEquals("$first", white, pixel(first.right + 2, middle))
        assertEquals("$first", white, pixel(first.center.x, imageTop - 2))
        assertEquals("$first", white, pixel(first.center.x, imageTop + image + 2))
        assert(pixel(first.left - 8, middle) != white)
        assert(pixel(first.left + 2, middle) != white)
        assert(pixel(first.left + 2, imageTop + image + 30) != white)

        press(Key.DirectionRight)
        val after = bounds("card_similar_0")
        assertEquals(230f, after.width, 1f)
        assertEquals(first.center.x, after.center.x, 1f)
        assert(pixel(after.left - 2, middle) != white)
    }

    /** Only for the report: nothing is checked */
    @Test
    fun screenshotOfTheCast() {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        val roles =
            listOf("Ada Riva" to "Marta", "Bruno Sala" to "Il guardiano", "Carla Neri" to "La cartografa", "Dino Serra" to "Regia") +
                listOf("Elsa Conti" to "Sceneggiatura", "Fabio Gallo" to "Il capitano", "Gina Leone" to "Ospite")
        val people =
            roles.mapIndexed { index, (name, role) ->
                val photo = "person/$name".takeIf { index != 2 }
                Person(UUID.nameUUIDFromBytes(name.toByteArray()), name, role, PersonKind.ACTOR, photo, false)
            }
        val cast = CastState().apply { entry("Cast", people).single().onClick() }
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService) {
                WholphinTheme(appThemeColors = AppThemeColors.PURPLE) {
                    Page(movie.id.toString()) {
                        CompositionLocalProvider(LocalStartMargin provides 48.dp) {
                            MovieContent(movie = movie, state = state, showLogos = true, actions = actions())
                        }
                        CastPanel(cast, onClick = {}, onLongClick = {}, onBack = {})
                    }
                }
            }
        }
        settle()
        val roots = composeTestRule.onAllNodes(isRoot())
        repeat(2) { roots[it].captureToImage() }
        Thread.sleep(900L)
        settle()
        val panel = composeTestRule.onNode(isDialog()).captureToImage().asAndroidBitmap()
        val page =
            (0..1)
                .map { roots[it].captureToImage().asAndroidBitmap() }
                .first { !it.sameAs(panel) }
                .copy(Bitmap.Config.ARGB_8888, true)
        android.graphics.Canvas(page).drawBitmap(panel, 0f, 0f, null)
        File(dir, "film_cast.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Of the page itself: a card at each side of the screen, a chapter & the commands */
    @Test
    fun theMenuOpensBesideWhatWasPressed() {
        var menu by mutableStateOf<BaseItem?>(null)
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService, LocalStartMargin provides 48.dp) {
                WholphinTheme {
                    Page(movie.id.toString()) {
                        MovieContent(
                            movie = movie,
                            state = state.copy(similar = List(9) { item("Titolo ${it + 1}") }),
                            showLogos = false,
                            actions = actions(),
                        )
                        menu?.let {
                            CompositionLocalProvider(LocalContextMenuAsPanel provides true, LocalPanelWindows provides true) {
                                ContextMenuDialog(
                                    onDismissRequest = { menu = null },
                                    getMediaSource = null,
                                    preferredSubtitleLanguage = null,
                                    contextMenu =
                                        ContextMenu.ForBaseItem(
                                            fromLongClick = false,
                                            item = it,
                                            chosenStreams = null,
                                            showGoTo = true,
                                            showStreamChoices = false,
                                            canDelete = true,
                                            canRemoveContinueWatching = false,
                                            canRemoveNextUp = false,
                                            actions = mockk(relaxed = true),
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }
        settle()

        fun check(name: String) {
            val pressed = composeTestRule.onNode(isFocused()).fetchSemanticsNode().boundsInWindow
            menu = item(name)
            settle()
            val panel = composeTestRule.onNodeWithTag("player_panel").fetchSemanticsNode().boundsInWindow
            // It may cover the texts, rather than be low: see MenuBesideTest
            assert(!panel.overlaps(pressed)) { "$name $panel $pressed" }
            assert(panel.left >= 48f && panel.right <= 1872f && panel.bottom <= 1032f) { "$name $panel" }
            composeTestRule.withWindows("menu_$name")
            menu = null
            settle()
        }
        repeat(8) { press(Key.DirectionRight) }
        check("Altro")
        press(listOf(Key.DirectionDown))
        check("Capitolo")
        press(Key.DirectionDown)
        check("Sinistra")
        repeat(8) { press(Key.DirectionRight) }
        check("Destra")
    }

    /** Along a row nothing moves up or down, not by a pixel: only another row does */
    @Test
    fun alongARowItsHeightDoesNotChange() {
        val extras =
            List(8) {
                ExtrasItem.Group(movie.id, ExtraType.SCENE, emptyList(), null, "Extra ${it + 1}", "3", false, 16f / 9)
            }
        val saga = item("La saga del faro", BaseItemKind.BOX_SET)
        val many = List(9) { item("Titolo ${it + 1}") }
        val rows =
            object : CollectionRows {
                override fun get(collection: UUID) = CollectionContents(many.map { item("Raccolta ${it.name}") }, more = true, size = 20)

                override fun request(
                    collection: BaseItem,
                    openTitle: UUID,
                ) = Unit
            }
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService, LocalStartMargin provides 48.dp) {
                WholphinTheme {
                    MovieContent(
                        movie = movie,
                        state = state.copy(extras = extras, collections = listOf(saga), similar = many),
                        showLogos = false,
                        actions = actions(),
                        collectionRows = rows,
                    )
                }
            }
        }
        settle()
        val seen = mutableSetOf<String>()
        repeat(4) {
            press(Key.DirectionDown)
            val row =
                composeTestRule
                    .onNode(hasAnyAncestor(hasTestTag("rows")) and isFocused())
                    .fetchSemanticsNode()
                    .let { node -> generateSequence(node) { it.parent } }
                    .firstNotNullOf { node ->
                        node.config.getOrNull(SemanticsProperties.TestTag)?.takeIf { it.startsWith("lift_row_") }
                    }
            seen += row
            for ((key, held) in listOf(Key.DirectionRight to 50L, Key.DirectionLeft to 50L, Key.DirectionRight to 1500L)) {
                val before =
                    composeTestRule
                        .onNodeWithTag(row)
                        .fetchSemanticsNode()
                        .positionInRoot.y
                assertEquals("$row $key $held", setOf(before), composeTestRule.topsWhile(row, key, held).toSet())
            }
        }
        assertEquals(4, seen.size)
    }

    /** Only for the report: nothing is checked */
    @Test
    fun screenshotOfTwoCollections() {
        if (System.getenv("REDESIGN_SHOTS") == null) return
        val sagas = listOf("La saga del faro", "Storie di mare").map { item(it, BaseItemKind.BOX_SET) }
        val rows =
            object : CollectionRows {
                override fun get(collection: UUID) =
                    CollectionContents(
                        listOf("Il faro, parte seconda", "Il ritorno", "L'ultima luce").map { item(it) },
                        more = collection == sagas[1].id,
                        size = if (collection == sagas[1].id) 12 else 3,
                    )

                override fun request(
                    collection: BaseItem,
                    openTitle: UUID,
                ) = Unit
            }
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService) {
                WholphinTheme(appThemeColors = AppThemeColors.PURPLE) {
                    Page(movie.id.toString()) {
                        CompositionLocalProvider(LocalStartMargin provides 48.dp) {
                            MovieContent(
                                movie = movie,
                                state = state.copy(people = emptyList(), chapters = emptyList(), collections = sagas),
                                showLogos = false,
                                actions = actions(),
                                collectionRows = rows,
                            )
                        }
                    }
                }
            }
        }
        settle()
        press(Key.DirectionDown)
        shot("film_due_collezioni")
    }

    @Test
    fun video() {
        val dir = System.getenv("REDESIGN_FRAMES")?.let { File(it, "film").apply { mkdirs() } } ?: return
        show()
        composeTestRule.mainClock.autoAdvance = false
        var frame = 0

        fun record(count: Int) =
            repeat(count) {
                composeTestRule.mainClock.advanceTimeBy(33)
                val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
                File(dir, "%04d.png".format(frame++)).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 90, it) }
            }
        record(30)
        with(Key) {
            listOf(
                DirectionDown,
                DirectionRight,
                DirectionDown,
                DirectionRight,
                DirectionDown,
                DirectionRight,
                DirectionRight,
                DirectionUp,
                DirectionUp,
                DirectionUp,
                DirectionRight,
                DirectionRight,
            )
        }.forEach { key ->
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            record(20)
        }
    }
}
