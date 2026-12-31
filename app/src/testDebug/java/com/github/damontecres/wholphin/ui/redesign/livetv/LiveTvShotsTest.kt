package com.github.damontecres.wholphin.ui.redesign.livetv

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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import androidx.tv.material3.MaterialTheme
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.LiveTvPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.TabDetails
import com.github.damontecres.wholphin.ui.detail.livetv.FetchedPrograms
import com.github.damontecres.wholphin.ui.detail.livetv.LiveTvState
import com.github.damontecres.wholphin.ui.detail.livetv.ProgramCategory
import com.github.damontecres.wholphin.ui.detail.livetv.TvChannel
import com.github.damontecres.wholphin.ui.detail.livetv.TvProgram
import com.github.damontecres.wholphin.ui.detail.livetv.hoursBetween
import com.github.damontecres.wholphin.ui.playback.personal.TimelineRow
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

/** The live TV pages with invented data. Screenshots are saved when LIVETV_SHOTS names a folder */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class LiveTvShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val folder = System.getenv("LIVETV_SHOTS")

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
        val colors = listOf(0xFF2B5876, 0xFF4E4376, 0xFF134E5E, 0xFF71B280, 0xFF603813, 0xFFB29F94)
        val start = (url.hashCode().mod(3)) * 2
        return Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawPaint(
                Paint().apply {
                    shader =
                        LinearGradient(0f, 0f, 320f, 180f, colors[start].toInt(), colors[start + 1].toInt(), Shader.TileMode.CLAMP)
                },
            )
        }
    }

    private val imageUrlService =
        mockk<ImageUrlService>(relaxed = true) {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } returns "scheduled"
        }

    private val start = LocalDateTime.of(2026, 3, 12, 20, 30)
    private val now = LocalDateTime.of(2026, 3, 12, 21, 14)
    private val clock = mutableStateOf(now)

    private val channels =
        listOf("Canale Uno", "Rai Esempio", "Notizie 24", "Sport Più", "Cinema Sera", "Ragazzi TV", "Documenti", "Musica Live")
            .mapIndexed { index, name -> TvChannel(UUID(5, index.toLong()), "${index + 1}", name, null, index == 0) }

    private val titles =
        listOf("Il faro di ponente", "Telegiornale", "La città sospesa", "Cenere e sale", "Sotto la neve", "Il cartografo")

    private val programs =
        channels.flatMapIndexed { c, channel ->
            var time = start.minusMinutes(if (c == 0 || c == 6) 30 else 0)
            var n = 0
            buildList {
                while (time.isBefore(start.plusHours(5))) {
                    val length = listOf(60L, 45L, 90L, 30L)[(c + n) % 4]
                    val end = time.plusMinutes(length)
                    val fake = c == 7
                    add(
                        TvProgram(
                            id = UUID(c.toLong() + 10, n.toLong()),
                            channelId = channel.id,
                            start = time,
                            end = end,
                            startHours = hoursBetween(start, time).coerceAtLeast(0f),
                            endHours = hoursBetween(start, end),
                            duration = length.minutes,
                            name = if (fake) "Nessun dato" else titles[(c + n) % titles.size],
                            subtitle = if (c == 0 && n % 2 == 1) "La marea" else null,
                            overview = "Una trama di esempio: il guardiano del faro torna sull'isola e trova una lettera mai spedita.",
                            seasonEpisode = null,
                            isRecording = (c == 1 && n < 2) || (c == 2 && n == 1),
                            isSeriesRecording = (c == 1 && n < 2) || (c == 3 && n == 1),
                            isRepeat = false,
                            imageUrl = "program/$c/$n",
                            category =
                                when {
                                    fake -> ProgramCategory.FAKE
                                    c == 2 -> ProgramCategory.NEWS
                                    c == 3 -> ProgramCategory.SPORTS
                                    c == 4 -> ProgramCategory.MOVIE
                                    c == 5 -> ProgramCategory.KIDS
                                    else -> null
                                },
                        ),
                    )
                    time = end
                    n++
                }
            }
        }

    private val guide =
        LiveTvState(
            loading = LoadingState.Success,
            guideTimes = List(12) { start.plusHours(it.toLong()) },
            channels = channels,
            programs = FetchedPrograms(channels.indices, programs, programs.groupBy { it.channelId }),
        )

    private fun program(
        series: Boolean,
        from: LocalDateTime = now.minusMinutes(14),
        timer: String? = null,
    ) = BaseItem(
        BaseItemDto(
            id = UUID(7, 1),
            type = BaseItemKind.PROGRAM,
            name = "Il faro di ponente",
            isSeries = series,
            parentIndexNumber = 2,
            indexNumber = 4,
            episodeTitle = "La marea",
            channelId = channels[0].id,
            channelName = "Canale Uno",
            channelNumber = "1",
            startDate = from,
            endDate = from.plus(Duration.ofMinutes(60)),
            timerId = timer,
            overview = "Una trama di esempio: il guardiano del faro torna sull'isola e trova una lettera mai spedita.",
        ),
    )

    private var opened: TvProgram? = null
    private var watched: UUID? = null

    private var backDispatcher: OnBackPressedDispatcher? = null

    private fun back() {
        composeTestRule.runOnUiThread { backDispatcher!!.onBackPressed() }
        settle()
    }

    private fun content(body: @androidx.compose.runtime.Composable () -> Unit) {
        composeTestRule.setContent {
            val menu = remember { MainMenu() }
            backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            CompositionLocalProvider(
                LocalImageUrlService provides imageUrlService,
                LocalMainMenu provides menu,
                LocalPanelWindows provides true,
            ) {
                WholphinTheme {
                    NewLook {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { body() }
                    }
                }
            }
        }
        settle()
    }

    private fun guideOptions(): AppPreferences =
        AppPreferences
            .getDefaultInstance()
            .toBuilder()
            .apply {
                interfacePreferences =
                    interfacePreferences
                        .toBuilder()
                        .setLiveTvPreferences(LiveTvPreferences.newBuilder().setShowHeader(true).setColorCodePrograms(true))
                        .build()
            }.build()

    private fun page(
        selected: Int,
        emptyFocus: FocusRequester? = null,
        body: @androidx.compose.runtime.Composable (List<TabDetails>) -> Unit,
    ) = content {
        val tabs =
            remember {
                listOf("Guida TV", "Programmate", "Registrazioni").mapIndexed { index, name ->
                    if (index == selected && emptyFocus != null) {
                        TabDetails(StringStringProvider(name), emptyFocus)
                    } else {
                        TabDetails(StringStringProvider(name))
                    }
                }
            }
        LiveTvScaffold(
            preferences = UserPreferences(AppPreferences.getDefaultInstance(), null),
            title = "Live TV",
            tabs = tabs,
            selected = selected,
            onTab = {},
            model = null,
            headerVisible = true,
            channelCount = if (selected == 0) 124 else null,
            options = guideOptions().takeIf { selected == 0 },
            onOptions = {},
        ) { body(tabs) }
    }

    private fun showGuide(colors: Boolean = true) =
        page(0) {
            GuideContent(
                state = guide,
                preferences =
                    LiveTvPreferences
                        .newBuilder()
                        .setShowHeader(true)
                        .setColorCodePrograms(colors)
                        .build(),
                now = clock,
                onRow = {},
                onFocusPosition = {},
                onWatchChannel = { watched = it },
                onProgram = { opened = it },
                onNoGuide = {},
                onFavorite = { _, _ -> },
            )
        }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
    }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        val focused = composeTestRule.onAllNodes(isFocused())
        focused[focused.fetchSemanticsNodes().size - 1].performKeyInput { pressKey(key) }
        settle()
    }

    private fun focusedTag(): String? =
        composeTestRule
            .onAllNodes(isFocused())
            .fetchSemanticsNodes()
            .lastOrNull()
            ?.config
            ?.getOrElseNullable(SemanticsProperties.TestTag) { null }

    private fun there(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun save(name: String) {
        if (folder == null) return
        val page =
            composeTestRule
                .onAllNodes(isRoot())[0]
                .captureToImage()
                .asAndroidBitmap()
                .copy(Bitmap.Config.ARGB_8888, true)
        ShadowDialog
            .getLatestDialog()
            ?.takeIf { it.isShowing }
            ?.window
            ?.let { window ->
                // The darkening of the page behind the window
                Canvas(page).drawColor(((window.attributes.dimAmount * 255).toInt() shl 24))
                window.decorView.draw(Canvas(page))
            }
        File(folder, "$name.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun onAirOfFirst() = programs.indexOfFirst { it.channelId == channels[0].id && it.end.isAfter(now) }

    @Test
    fun guideStartsOnWhatIsOnAir() {
        showGuide()
        assertEquals("program_${onAirOfFirst()}", focusedTag())
        save("1_guida")
        press(Key.DirectionDown, 2)
        save("2_guida_giu")
    }

    private fun at(
        hour: Int,
        minute: Int,
    ) {
        clock.value = now.withHour(hour).withMinute(minute)
        settle()
    }

    private fun bounds(text: String) = composeTestRule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot

    private fun labelBounds() = composeTestRule.onNodeWithTag("now_label").fetchSemanticsNode().boundsInRoot

    @Test
    fun theLabelOfTheTimeTakesThePlaceOfTheHoursItWouldTouch() {
        showGuide()
        val focus = focusedTag()
        val half = bounds("21:30")
        // Time, whether 21:30 is still written
        listOf(14 to true, 29 to false, 31 to false, 50 to true).forEach { (minute, written) ->
            at(21, minute)
            val time = "21:$minute"
            composeTestRule.onNodeWithText(time).assertIsDisplayed()
            if (written) {
                // The hours never move
                assertEquals(half, bounds("21:30"))
            } else {
                composeTestRule.onNodeWithText("21:30").assertDoesNotExist()
            }
            // Centered on the point of the time, 4 dp a minute after 20:30 at the end of the channels
            val density = composeTestRule.density.density
            val point = (190 + (30 + minute) * 4) * density
            assertEquals(point, labelBounds().center.x, 2f)
            save("guida_21_$minute")
        }
        // A program ended: the focus is where it was
        assertEquals(focus, focusedTag())
    }

    @Test
    fun theLabelStaysInTheGridAndGoesAwayWithTheTime() {
        showGuide()
        at(20, 31)
        val density = composeTestRule.density.density
        assertEquals(190 * density, labelBounds().left, 2f)
        composeTestRule.onNodeWithText("Oggi").assertIsDisplayed()
        at(21, 14)
        repeat(8) { press(Key.DirectionRight) }
        composeTestRule.onNodeWithTag("now_label").assertIsNotDisplayed()
    }

    @Test
    fun backGoesToTheStartOfTheRowThenToTheFirstRow() {
        showGuide()
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        val row = programs[focusedTag()!!.removePrefix("program_").toInt()].channelId
        assertEquals(channels[1].id, row)
        back()
        assertEquals("program_${programs.indexOfFirst { it.channelId == channels[1].id }}", focusedTag())
        back()
        assertEquals("program_0", focusedTag())
    }

    @Test
    fun okOpensTheProgramAndTheMenuOfAChannel() {
        showGuide()
        press(Key.DirectionCenter)
        assertEquals(programs[onAirOfFirst()], opened)
        repeat(4) { if (focusedTag()?.startsWith("channel_") != true) press(Key.DirectionLeft) }
        assertEquals("channel_0", focusedTag())
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithText("Guarda diretta").assertExists()
        save("3_menu_canale")
    }

    @Test
    fun optionsOpenAndGiveTheFocusBack() {
        showGuide()
        press(Key.DirectionUp)
        repeat(4) { if (focusedTag() != "key_view") press(Key.DirectionRight) }
        assertEquals("key_view", focusedTag())
        press(Key.DirectionCenter)
        save("4_opzioni")
        press(Key.Back)
        composeTestRule.onNodeWithTag("key_view").assertIsFocused()
    }

    private fun showProgram(
        item: BaseItem,
        canRecord: Boolean = true,
        newRecordings: Boolean = true,
    ) {
        page(0) {
            GuideContent(guide, LiveTvPreferences.newBuilder().setShowHeader(true).build(), clock, {}, {}, {}, {}, {}, { _, _ -> })
            ProgramPanel(
                state = DataLoadingState.Success(item),
                onDismissRequest = {},
                onWatch = {},
                onRecord = if (newRecordings) ({ _, _ -> }) else null,
                onCancelRecord = { _, _ -> },
                canRecord = canRecord,
                clock = { now },
            )
        }
    }

    @Test
    fun programOnAirOfASeries() {
        showProgram(program(series = true))
        assertEquals("program_watch", focusedTag())
        composeTestRule.onNodeWithTag("program_record").assertExists()
        composeTestRule.onNodeWithTag("program_record_series").assertExists()
        save("5_programma")
    }

    @Test
    fun withoutPermissionThereIsNothingToRecord() {
        showProgram(program(series = true), canRecord = false)
        assertEquals("program_watch", focusedTag())
        assertEquals(false, there("program_record"))
        assertEquals(false, there("program_record_series"))
    }

    @Test
    fun anEndedProgramCannotBeRecorded() {
        showProgram(program(series = false, from = now.minusHours(3)))
        assertEquals(false, there("program_watch"))
        assertEquals(false, there("program_record"))
    }

    @Test
    fun aLaterProgramWhichIsRecordedCanBeCancelled() {
        showProgram(program(series = false, from = now.plusHours(1), timer = "t"), newRecordings = false)
        assertEquals("program_cancel", focusedTag())
        save("6_programma_annulla")
    }

    @Test
    fun scheduledRecordings() {
        page(1) { tabs ->
            ScheduledContent(
                active = listOf(program(series = true, timer = "t")),
                scheduled = mapOf(now.toLocalDate().plusDays(1) to listOf(program(series = false, from = now.plusDays(1), timer = "u"))),
                now = now,
                emptyFocus = tabs[1].tabFocusRequester,
                onClick = {},
            )
        }
        assertEquals("recording_0", focusedTag())
        save("7_programmate")
    }

    @Test
    fun withNothingScheduledTheFocusIsOnTheTab() {
        val requester = FocusRequester()
        page(1, emptyFocus = requester) { ScheduledContent(emptyList(), emptyMap(), now, requester, {}) }
        composeTestRule.onNodeWithText("Programmate").assertExists()
        assertEquals(true, composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun thePlayerSaysItIsLive() {
        content {
            CompositionLocalProvider(LocalLiveNow provides LiveNow("Telegiornale", start, start.plusHours(1))) {
                TimelineRow(positionMs = 5_000, durationMs = 9_000)
            }
        }
        composeTestRule.onNodeWithTag("live_label").assertExists()
        composeTestRule.onNodeWithText("In diretta").assertExists()
        composeTestRule.onNodeWithText("21:30").assertExists()
    }
}
