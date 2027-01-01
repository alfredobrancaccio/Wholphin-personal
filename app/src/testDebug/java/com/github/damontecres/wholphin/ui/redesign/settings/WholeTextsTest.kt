package com.github.damontecres.wholphin.ui.redesign.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.JellyfinUserPreferences
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.updateExperimentalPreferences
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import com.github.damontecres.wholphin.ui.playback.personal.LocalWholeTexts
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.preferences.card.CardPreferencesState
import com.github.damontecres.wholphin.ui.preferences.card.CardPreferencesViewModel
import com.github.damontecres.wholphin.ui.preferences.user.PreferredLanguage
import com.github.damontecres.wholphin.ui.preferences.user.UserPreferencesViewModel
import com.github.damontecres.wholphin.ui.redesign.dialogs.ConfirmPanel
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedFilters
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedTitles
import com.github.damontecres.wholphin.ui.redesign.setup.PinFlowPanel
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * No text of the settings is cut, in both languages: every line of every page with its panel is opened
 * & what is drawn is measured
 */
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
class WholeTextsItalianTest : WholeTextsTest()

@Config(sdk = [34], qualifiers = "en-w960dp-h540dp-land-xhdpi")
class WholeTextsEnglishTest : WholeTextsTest()

@OptIn(ExperimentalTestApi::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
abstract class WholeTextsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val cut = sortedSetOf<String>()
    private val seen = mutableSetOf<String>()
    private var panels = 0

    private fun setContent(
        models: SettingsModels = SettingsModels(),
        page: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            models.Provide {
                WholphinTheme {
                    CompositionLocalProvider(
                        LocalPanelWindows provides true,
                        LocalSettingsBackTo provides SettingsBackTo(R.string.advanced_settings) {},
                    ) {
                        Box(Modifier.fillMaxSize()) { page() }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun check() {
        composeTestRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            // What is written in a field scrolls
            .filter { it.config.getOrNull(SemanticsActions.SetText) == null }
            .forEach { node ->
                val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString() ?: return@forEach
                seen += text
                val results = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
                val layout = results.single()
                if (isCut(node, layout)) cut += text
                // A word is broken only when it is longer than its line
                (0 until layout.lineCount - 1).forEach { line ->
                    val end = layout.getLineEnd(line)
                    val word = text.take(end).takeLastWhile { !it.isWhitespace() }
                    if (text[end - 1].isLetter() && text.getOrNull(end)?.isLetter() == true && word.length < 12) cut += "broken: $text"
                }
            }
    }

    private fun isCut(
        node: SemanticsNode,
        layout: TextLayoutResult,
    ) = layout.hasVisualOverflow ||
        (0 until layout.lineCount).any { layout.isLineEllipsized(it) } ||
        node.size.height < layout.size.height ||
        node.size.width < layout.size.width

    private fun dialogs() = composeTestRule.onAllNodes(isDialog()).fetchSemanticsNodes().size

    private fun focusedId() =
        composeTestRule
            .onAllNodes(isFocused())
            .fetchSemanticsNodes()
            .lastOrNull()
            ?.id

    private fun press(key: Key) {
        val target =
            if (dialogs() > 0) {
                composeTestRule.onAllNodes(isFocused()).let { it[it.fetchSemanticsNodes().size - 1] }
            } else {
                composeTestRule.onAllNodes(isRoot())[0]
            }
        target.performKeyInput { pressKey(key) }
        opened()
    }

    /** The explanation of a line comes a moment after the focus */
    private fun opened() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.waitForIdle()
    }

    /** Down until the focus stays where it is, at most [most] times */
    private fun down(
        most: Int,
        each: () -> Unit,
    ) {
        repeat(most) {
            each()
            val before = focusedId()
            press(Key.DirectionDown)
            if (focusedId() == before) return
        }
    }

    /** Each line of the page, with the panel it opens: the key towards the end opens it & changes nothing */
    private fun walk() {
        fun lines() =
            down(60) {
                check()
                press(Key.DirectionRight)
                if (composeTestRule.onAllNodes(hasTestTag("selector_value"), true).fetchSemanticsNodes().isNotEmpty()) {
                    panels++
                    // Down would change the value
                    check()
                    press(Key.Back)
                } else if (dialogs() > 0) {
                    panels++
                    down(30, ::check)
                    press(Key.Back)
                    assertEquals(0, dialogs())
                }
            }
        val sections =
            composeTestRule
                .onAllNodes(
                    SemanticsMatcher("section") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("section_") == true },
                ).fetchSemanticsNodes()
                .size
        if (sections == 0) lines()
        repeat(sections) {
            composeTestRule.onNodeWithTag("section_$it").requestFocus()
            composeTestRule.waitForIdle()
            press(Key.DirectionRight)
            lines()
        }
        whole()
    }

    private fun whole() = assertTrue("Cut: $cut", cut.isEmpty())

    private fun walk(
        option: PreferenceScreenOption,
        prefs: AppPreferences = defaultPreferences,
    ) {
        val models = SettingsModels(prefs)
        // There is no libmpv here: the page would go back to ExoPlayer
        models.store.frozen = true
        setContent(models) {
            AppSettingsPage(models.prefs, option, viewModel = models.preferences, updateVM = models.update, seerrVm = models.seerr)
        }
        walk()
    }

    @Test
    fun basic() {
        walk(PreferenceScreenOption.BASIC)
        assertTrue("$panels", panels > 10)
        val expected =
            if (this is WholeTextsItalianTest) {
                listOf(
                    "Riproduce automaticamente il prossimo episodio, per i film delle collezioni chiede prima",
                    "Adattivo",
                    "Durante i titoli di coda, se arrivano alla fine del video; altrimenti a fine riproduzione",
                )
            } else {
                listOf("Adaptive", "During the credits if they run to the end of the video, otherwise when playback ends")
            }
        assertEquals(emptyList<String>(), expected - seen)
    }

    @Test
    fun advanced() = walk(PreferenceScreenOption.ADVANCED)

    @Test
    fun advancedWithEverything() =
        walk(
            PreferenceScreenOption.ADVANCED,
            defaultPreferences
                .updatePlaybackPreferences { playerBackend = PlayerBackend.PREFER_MPV }
                .updateExperimentalPreferences { enabled = true },
        )

    @Test
    fun exoPlayer() = walk(PreferenceScreenOption.EXO_PLAYER)

    @Test
    fun mpv() = walk(PreferenceScreenOption.MPV)

    @Test
    fun screensaver() = walk(PreferenceScreenOption.SCREENSAVER)

    @Test
    fun skipSegments() = walk(PreferenceScreenOption.SKIP_SEGMENTS)

    @Test
    fun experimental() = walk(PreferenceScreenOption.EXPERIMENTAL)

    @Test
    fun hdrFormats() = walk(PreferenceScreenOption.HDR_FORMATS)

    @Test
    fun subtitles() {
        val models = SettingsModels()
        setContent(models) { SubtitleSettingsPage(models.prefs, false, viewModel = models.preferences) }
        walk()
    }

    @Test
    fun cards() {
        val models = SettingsModels()
        val viewModel =
            mockk<CardPreferencesViewModel>(relaxed = true) {
                every { preferenceDataStore } returns models.store
                every { state } returns MutableStateFlow(CardPreferencesState())
            }
        setContent(models) { CardSettingsPage(models.prefs, viewModel = viewModel) }
        walk()
    }

    @Test
    fun profile() {
        val viewModel =
            mockk<UserPreferencesViewModel>(relaxed = true) {
                every { currentUserDto } returns MutableStateFlow(null)
                every { userAppPreferences } returns MutableStateFlow(JellyfinUserPreferences())
                every { audioLanguage } returns MutableStateFlow(PreferredLanguage())
                every { subtitleLanguage } returns MutableStateFlow(PreferredLanguage())
            }
        setContent { ProfileSettingsPage(viewModel = viewModel) }
        walk()
    }

    @Test
    fun featured() {
        val models = SettingsModels()
        val titles =
            mockk<FeaturedTitles>(relaxed = true) {
                every { filters } returns flowOf(FeaturedFilters())
                every { libraries } returns flowOf(emptyList())
                coEvery { genres() } returns emptyMap()
            }
        val viewModel = FeaturedSettingsViewModel(titles, mockk(relaxed = true), models.store)
        setContent(models) { FeaturedSettingsPage(models.prefs, viewModel = viewModel) }
        walk()
    }

    private val long = "Una spiegazione inventata, molto più lunga di quanto stia su una riga, che deve andare a capo più volte. ".repeat(2)
    private val path = "/una/cartella/inventata/" + "senzaspazi".repeat(12) + "/mpv.conf"

    /** Whatever the translations & the names will be */
    @Test
    fun madeUpLongTexts() {
        var step by mutableIntStateOf(0)
        val pages =
            listOf<@Composable () -> Unit>(
                {
                    Column {
                        SettingRow(title = long, description = path, onClick = {}, trailing = { RowValue(path) })
                        SettingRow(title = path, description = long, onClick = {}, trailing = { RowValue(long) })
                    }
                },
                { ChoicePanel(long, List(20) { "$it $long" }, 0, {}, {}, subtitles = List(20) { path }) },
                { MultiChoicePanel(path, listOf(long, path), listOf(true, false), {}, {}, subtitles = listOf(path, long)) },
                {
                    SidePanel(title = long, onBack = {}) {
                        PanelList(
                            listOf(PanelRow(title = path, value = path, onClick = {}), PanelRow(title = "a", value = long, onClick = {})),
                        )
                    }
                },
                { ConfirmPanel(title = long, body = path, onCancel = {}, onConfirm = {}) },
                { CompositionLocalProvider(LocalWholeTexts provides true) { PinFlowPanel(null, {}, {}, {}, long, Color.Blue) } },
                { QuickConnectPanel({}, {}) },
            )
        setContent { key(step) { pages[step]() } }
        pages.indices.forEach {
            step = it
            opened()
            check()
            // The explanation too, with its line open
            if (it == 0) {
                composeTestRule.onAllNodes(hasClickAction())[0].requestFocus()
                opened()
                check()
                assertTrue(long in seen)
            }
        }
        whole()
    }

    /** Cast, the player & the other panels keep their limits */
    @Test
    fun theOtherPanelsStillCut() {
        setContent {
            Column(Modifier.width(400.dp).testTag("panel")) {
                PlayerPanel(title = long, width = 300.dp, onBack = {}) {
                    assertEquals(false, LocalWholeTexts.current)
                    PanelList(listOf(PanelRow(title = long + "1", secondary = long + "2", value = long + "3", onClick = {})))
                }
            }
        }
        check()
        assertEquals(setOf(long, long + "1", long + "2", long + "3"), cut.filterNot { it.startsWith("broken") }.toSet())
    }
}
