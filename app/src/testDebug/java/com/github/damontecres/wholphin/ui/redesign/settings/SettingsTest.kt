package com.github.damontecres.wholphin.ui.redesign.settings

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppSliderPreference
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.preferences.PageTheme
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.LocalPageTheme
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.redesign.PageBackground
import com.github.damontecres.wholphin.ui.redesign.PageColors
import com.github.damontecres.wholphin.ui.redesign.shownPageTheme
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** The remote control on the new settings pages */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SettingsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val models = SettingsModels()
    private val menu = MainMenu()
    private val navigation = NavigationManager()
    private var left = 0
    private var dispatcher: OnBackPressedDispatcher? = null

    private fun setContent(
        theme: AppThemeColors = AppThemeColors.PURPLE,
        page: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            models.Provide {
                WholphinTheme(appThemeColors = theme) {
                    dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
                    // Whatever the page leaves to the app
                    BackHandler { left++ }
                    CompositionLocalProvider(LocalMainMenu provides menu) {
                        Box(Modifier.fillMaxSize()) { page() }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun show(option: PreferenceScreenOption = PreferenceScreenOption.BASIC) =
        setContent {
            AppSettingsPage(
                models.prefs,
                option,
                viewModel = models.preferences,
                updateVM = models.update,
                seerrVm = models.seerr,
            )
        }

    private fun press(
        a: Key,
        b: Key? = null,
        c: Key? = null,
        d: Key? = null,
        e: Key? = null,
    ) {
        listOfNotNull(a, b, c, d, e).forEach { key ->
            val dialog = dialogs() > 0
            if (key == Key.Back && !dialog) {
                // Back is the activity's to hand out
                composeTestRule.runOnUiThread { dispatcher!!.onBackPressed() }
            } else {
                val target =
                    if (dialog) {
                        // The last one is in the window on top
                        composeTestRule.onAllNodes(isFocused()).let { it[it.fetchSemanticsNodes().size - 1] }
                    } else {
                        composeTestRule.onAllNodes(
                            androidx.compose.ui.test
                                .isRoot(),
                        )[0]
                    }
                target.performKeyInput { pressKey(key) }
            }
            composeTestRule.waitForIdle()
        }
    }

    private fun focused(text: String) = composeTestRule.onNode(isFocused() and hasText(text, substring = true)).assertExists()

    /** Down the lines until [text] has the focus */
    private fun downTo(text: String) {
        repeat(40) {
            val found =
                composeTestRule.onAllNodes(isFocused() and hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
            if (found) return
            press(Key.DirectionDown)
        }
        focused(text)
    }

    private fun dialogs() = composeTestRule.onAllNodes(isDialog()).fetchSemanticsNodes().size

    @Test
    fun opensOnTheFirstLine() {
        show()
        focused("Accedi automaticamente")
    }

    @Test
    fun theFocusOpensASection() {
        show()
        press(Key.DirectionLeft)
        composeTestRule.onNodeWithTag("section_0").assertIsFocused()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("section_1").assertIsFocused()
        composeTestRule.onAllNodesWithText("Salta avanti", substring = true)[0].assertExists()
        // Right goes to its lines, left back to the section
        press(Key.DirectionRight)
        focused("Salta avanti")
        press(Key.DirectionLeft)
        composeTestRule.onNodeWithTag("section_1").assertIsFocused()
        press(Key.DirectionCenter)
        focused("Salta avanti")
    }

    @Test
    fun eachSectionRemembersItsLine() {
        show()
        press(Key.DirectionDown)
        focused("Ricorda")
        press(Key.DirectionLeft, Key.DirectionDown, Key.DirectionUp, Key.DirectionRight)
        focused("Ricorda")
    }

    @Test
    fun backGoesToTheSectionThenLeavesAndTheMenuStaysClosed() {
        show()
        press(Key.Back)
        composeTestRule.onNodeWithTag("section_0").assertIsFocused()
        assertEquals(0, left)
        press(Key.Back)
        assertFalse(menu.isOpen)
        assertEquals(1, left)
    }

    private fun showAt(destination: Destination) {
        navigation.backStack.add(destination)
        val backTo = settingsBackTo(destination, navigation)
        setContent {
            CompositionLocalProvider(LocalSettingsBackTo provides backTo) {
                AppSettingsPage(
                    models.prefs,
                    (destination as Destination.Settings).screen,
                    viewModel = models.preferences,
                    updateVM = models.update,
                    seerrVm = models.seerr,
                )
            }
        }
    }

    @Test
    fun theFirstPageGoesHomeFromAnywhere() {
        navigation.backStack.add(Destination.Search())
        showAt(Destination.Settings(PreferenceScreenOption.BASIC))
        // The focus is where it was, the key is above the lines & the sections
        focused("Accedi automaticamente")
        press(Key.DirectionUp)
        composeTestRule.onNode(hasTestTag("settings_back") and hasText("Home")).assertIsFocused()
        press(Key.DirectionRight, Key.DirectionLeft, Key.DirectionUp)
        composeTestRule.onNodeWithTag("settings_back").assertIsFocused()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("section_0").assertIsFocused()
        press(Key.DirectionUp, Key.DirectionCenter)
        assertEquals(listOf(Destination.Home()), navigation.backStack.toList())
    }

    @Test
    fun theOtherPagesGoToTheSettingsBeforeThem() {
        navigation.backStack.add(Destination.Settings(PreferenceScreenOption.BASIC))
        navigation.backStack.add(Destination.Settings(PreferenceScreenOption.ADVANCED))
        showAt(Destination.Settings(PreferenceScreenOption.EXO_PLAYER))
        press(Key.DirectionUp)
        composeTestRule.onNode(hasTestTag("settings_back") and hasText("Impostazioni Avanzate")).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(Destination.Settings(PreferenceScreenOption.ADVANCED), navigation.backStack.last())
        assertEquals(R.string.settings, settingsBackTo(navigation.backStack.last(), navigation).title)
    }

    @Test
    fun withoutSectionsBackLeavesAtOnce() {
        show(PreferenceScreenOption.EXO_PLAYER)
        press(Key.Back)
        assertFalse(menu.isOpen)
        assertEquals(1, left)
    }

    @Test
    fun theTitleIsOnlyWords() {
        show()
        press(Key.DirectionUp, Key.DirectionUp, Key.DirectionCenter)
        assertFalse(menu.isOpen)
        composeTestRule.onNode(hasText("Impostazioni") and hasClickAction()).assertDoesNotExist()
    }

    /** As the app's navigation does: the page is removed and its state kept */
    @Test
    fun backFromAnotherPageTheFocusIsOnTheLineItWasOpenedFrom() {
        var visible by mutableStateOf(true)
        setContent {
            val holder = rememberSaveableStateHolder()
            if (visible) {
                holder.SaveableStateProvider("settings") {
                    AppSettingsPage(
                        models.prefs,
                        PreferenceScreenOption.BASIC,
                        viewModel = models.preferences,
                        updateVM = models.update,
                        seerrVm = models.seerr,
                    )
                }
            }
        }
        for (name in listOf("Stile sottotitoli", "Impostazioni Avanzate")) {
            press(Key.Back)
            repeat(12) { press(Key.DirectionUp) }
            var found = false
            // The line may be in any section
            for (section in 0 until 12) {
                if (composeTestRule.onAllNodes(hasText(name, substring = true) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()) {
                    found = true
                    break
                }
                press(Key.DirectionDown)
            }
            assertTrue(name, found)
            press(Key.DirectionRight)
            downTo(name)
            visible = false
            composeTestRule.waitForIdle()
            visible = true
            composeTestRule.waitForIdle()
            focused(name)
        }
    }

    @Test
    fun aSwitchChangesAtOnce() {
        show()
        val before = models.prefs.signInAutomatically
        press(Key.DirectionCenter)
        assertEquals(!before, models.prefs.signInAutomatically)
        focused("Accedi automaticamente")
    }

    @Test
    fun aChoiceIsMadeInAPanelWhichCloses() {
        show()
        downTo("Riproduci musica tema")
        press(Key.DirectionCenter)
        assertEquals(1, dialogs())
        val before = models.prefs.interfacePreferences.playThemeSongs
        press(Key.DirectionDown, Key.DirectionCenter)
        assertEquals(0, dialogs())
        assertEquals(before.number + 1, models.prefs.interfacePreferences.playThemeSongs.number)
        focused("Riproduci musica tema")
    }

    @Test
    fun backAndLeftCloseAPanelWithoutChanging() {
        show()
        downTo("Riproduci musica tema")
        val before = models.prefs
        press(Key.DirectionCenter, Key.DirectionDown, Key.Back)
        assertEquals(0, dialogs())
        focused("Riproduci musica tema")
        press(Key.DirectionCenter, Key.DirectionLeft)
        assertEquals(0, dialogs())
        focused("Riproduci musica tema")
        assertEquals(before, models.prefs)
    }

    @Test
    fun aHeldLeftClosesThePanelOnly() {
        show()
        downTo("Riproduci musica tema")
        press(Key.DirectionCenter)
        composeTestRule.onAllNodes(isFocused()).let { it[it.fetchSemanticsNodes().size - 1] }.performKeyInput {
            keyDown(Key.DirectionLeft)
            advanceEventTime(1500)
            keyUp(Key.DirectionLeft)
        }
        composeTestRule.waitForIdle()
        assertEquals(0, dialogs())
        focused("Riproduci musica tema")
    }

    @Test
    fun manyValuesAreALargeNumberMovedUpAndDown() {
        show()
        press(Key.DirectionLeft, Key.DirectionDown, Key.DirectionRight)
        val before = models.prefs.playbackPreferences.skipForwardMs
        // Left goes to the section, the value stays
        press(Key.DirectionLeft)
        composeTestRule.onNodeWithTag("section_1").assertIsFocused()
        assertEquals(before, models.prefs.playbackPreferences.skipForwardMs)
        press(Key.DirectionRight, Key.DirectionRight)
        composeTestRule.onNodeWithTag("number_panel").assertIsFocused()
        composeTestRule.onNodeWithText("Massimo 300 secondi", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Minimo 5 secondi", useUnmergedTree = true).assertExists()
        press(Key.DirectionUp, Key.DirectionUp)
        assertEquals(before + 10_000, models.prefs.playbackPreferences.skipForwardMs)
        press(Key.DirectionDown)
        assertEquals(before + 5_000, models.prefs.playbackPreferences.skipForwardMs)
        // Each of the three ways closes it & keeps the value
        for (key in listOf(Key.DirectionLeft, Key.Back, Key.DirectionCenter)) {
            press(key)
            assertEquals(0, dialogs())
            focused("Salta avanti")
            assertEquals(before + 5_000, models.prefs.playbackPreferences.skipForwardMs)
            press(Key.DirectionCenter)
            assertEquals(1, dialogs())
        }
        repeat(20) { press(Key.DirectionDown) }
        assertEquals(5_000, models.prefs.playbackPreferences.skipForwardMs)
        press(Key.Back, Key.DirectionDown)
        focused("Torna indietro")
    }

    @Test
    fun heldTheNumberRunsFasterAndStopsAtTheLimit() {
        assertEquals(listOf(1, 1, 2, 4, 8), listOf(0, 9, 10, 30, 60).map(::stepsAt))
        show()
        press(Key.DirectionLeft, Key.DirectionDown, Key.DirectionRight, Key.DirectionRight)
        composeTestRule.onNodeWithTag("number_panel").performKeyInput {
            keyDown(Key.DirectionUp)
            advanceEventTime(4000)
            keyUp(Key.DirectionUp)
        }
        composeTestRule.waitForIdle()
        assertEquals(300_000, models.prefs.playbackPreferences.skipForwardMs)
    }

    @Test
    fun fewValuesAreAListOnTheCurrentOne() {
        show()
        press(Key.DirectionLeft, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionRight)
        downTo("Chiedi se stai ancora guardando")
        press(Key.DirectionRight)
        assertEquals(1, dialogs())
        val before = models.prefs.playbackPreferences.passOutProtectionMs
        composeTestRule.onAllNodesWithTag("number_panel").fetchSemanticsNodes().let { assertEquals(0, it.size) }
        composeTestRule.onNode(isFocused() and hasText("2 ore") and hasAnyAncestor(isDialog())).assertExists()
        press(Key.DirectionUp, Key.DirectionCenter)
        assertEquals(0, dialogs())
        assertEquals(before / 2, models.prefs.playbackPreferences.passOutProtectionMs)
    }

    @Test
    fun theListHasTheLimitsAndWhatIsSaved() {
        assertEquals(listOf(0L, 5L, 10L, 12L), valueList(5, 0, 12, 5))
        assertEquals(listOf(0L, 5L, 7L, 10L), valueList(7, 0, 10, 5))
        assertEquals(listOf(0L, 1L), valueList(-1, 0, 1, 1))
        assertEquals(null, valueList(5, 5, 300, 5))
    }

    /** Whatever the line, left is the way to the sections & changes nothing. On a switch right does nothing */
    @Test
    fun leftAlwaysGoesToTheSections() {
        for (option in listOf(PreferenceScreenOption.BASIC, PreferenceScreenOption.ADVANCED)) {
            settingsGroups(option).forEach { group ->
                group.preferences.filterIsInstance<AppSliderPreference<*>>().forEach { assertTrue(it.min < it.max) }
            }
        }
        show()
        val before = models.prefs
        press(Key.DirectionRight)
        assertEquals(0, dialogs())
        focused("Accedi automaticamente")
        repeat(7) { section ->
            composeTestRule.onNodeWithTag("section_0").requestFocus()
            repeat(section) { press(Key.DirectionDown) }
            if (composeTestRule.onAllNodes(hasTestTag("section_$section")).fetchSemanticsNodes().isEmpty()) return@repeat
            repeat(14) { line ->
                press(Key.DirectionRight)
                if (dialogs() > 0) press(Key.Back)
                repeat(if (line == 0) 0 else 1) { press(Key.DirectionDown) }
                press(Key.DirectionLeft)
                composeTestRule.onNodeWithTag("section_$section").assertIsFocused()
            }
        }
        assertEquals(before, models.prefs)
    }

    @Test
    fun linesAppearingUnderTheFocusedOneKeepIt() {
        show(PreferenceScreenOption.ADVANCED)
        press(Key.DirectionLeft, Key.DirectionDown, Key.DirectionDown, Key.DirectionRight)
        focused("Backend di riproduzione")
        val before = models.prefs.playbackPreferences.playerBackend
        // MPV: there is no libmpv here, so the check goes back to ExoPlayer
        press(Key.DirectionCenter)
        press(Key.DirectionDown, Key.DirectionCenter)
        assertEquals(before, models.prefs.playbackPreferences.playerBackend)
        focused("Backend di riproduzione")
        // Prefer MPV, two lines down in the list
        press(Key.DirectionCenter)
        press(Key.DirectionDown, Key.DirectionDown, Key.DirectionCenter)
        assertNotEquals(before, models.prefs.playbackPreferences.playerBackend)
        focused("Backend di riproduzione")
        composeTestRule.onAllNodesWithText("MPV", substring = true)[0].assertExists()
        // And the lines of MPV go away again
        press(Key.DirectionCenter)
        press(Key.DirectionUp, Key.DirectionUp, Key.DirectionCenter)
        assertEquals(before, models.prefs.playbackPreferences.playerBackend)
        composeTestRule.onNodeWithText("MPV: Usa decodifica hardware").assertDoesNotExist()
        focused("Backend di riproduzione")
    }

    @Test
    fun severalChoicesStayInThePanel() {
        show(PreferenceScreenOption.ADVANCED)
        downTo("Visualizzazione valutazioni")
        val before =
            models.prefs.interfacePreferences.displayTogglesList
                .toList()
        press(Key.DirectionCenter, Key.DirectionCenter)
        assertEquals(1, dialogs())
        assertEquals(before.size - 1, models.prefs.interfacePreferences.displayTogglesList.size)
        press(Key.DirectionCenter)
        assertEquals(
            before.toSet(),
            models.prefs.interfacePreferences.displayTogglesList
                .toSet(),
        )
        press(Key.Back)
        assertEquals(0, dialogs())
        focused("Visualizzazione valutazioni")
    }

    @Test
    fun theExperimentalQuestionStartsOnCancel() {
        show(PreferenceScreenOption.ADVANCED)
        press(Key.DirectionLeft, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown)
        press(Key.DirectionRight)
        downTo("Impostazioni sperimentali")
        press(Key.DirectionCenter)
        focused("Annulla")
        press(Key.DirectionCenter)
        assertEquals(0, dialogs())
        assertFalse(models.prefs.experimentalPreferences.enabled)
        press(Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter)
        assertTrue(models.prefs.experimentalPreferences.enabled)
        focused("Impostazioni sperimentali")
    }

    @Test
    fun theMenuEntriesAreShownHiddenAndMoved() {
        show()
        press(Key.DirectionLeft, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown)
        press(Key.DirectionRight)
        downTo("Personalizza gli elementi del menu")
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithTag("pin_0").assertIsFocused()
        press(Key.DirectionCenter)
        assertFalse(models.pins.value[0].pinned)
        // To the arrows at the end of the line, & back
        // The arrow up of the first line is off, but on the way
        press(Key.DirectionRight, Key.DirectionRight)
        composeTestRule.onNodeWithTag("down_0").assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals("a_discover", models.pins.value[0].id)
        press(Key.Back)
        assertEquals(0, dialogs())
        focused("Personalizza gli elementi del menu")
        io.mockk.verify(exactly = 1) { models.navItems.save() }
    }

    /** The background changes at each OK, with the panel still there; Back closes it on the line */
    @Test
    fun theThemeIsTriedOutOnThePage() {
        var background = Color.Unspecified
        var secondary = Color.Unspecified
        setContent {
            val prefs by models.store.state.collectAsState()
            WholphinTheme(appThemeColors = prefs.interfacePreferences.appThemeColors) {
                CompositionLocalProvider(LocalPageTheme provides prefs.interfacePreferences.shownPageTheme) {
                    NewLook {
                        background = MaterialTheme.colorScheme.background
                        secondary = MaterialTheme.colorScheme.border
                        AppSettingsPage(
                            prefs,
                            PreferenceScreenOption.BASIC,
                            viewModel = models.preferences,
                            updateVM = models.update,
                            seerrVm = models.seerr,
                        )
                    }
                }
            }
        }
        val violet = secondary
        assertEquals(PageBackground, background)
        downTo("Tema Applicazione")
        press(Key.DirectionCenter)
        val seen = mutableSetOf(background)
        repeat(6) {
            press(Key.DirectionDown, Key.DirectionCenter)
            assertEquals(1, dialogs())
            seen += background
        }
        assertEquals(7, seen.size)
        press(Key.Back)
        assertEquals(0, dialogs())
        focused("Tema Applicazione")
        // The other setting leaves the background as it is
        press(Key.DirectionDown)
        focused("Colore secondario")
        press(Key.DirectionCenter, Key.DirectionDown, Key.DirectionCenter)
        assertEquals(1, dialogs())
        assertEquals(AppThemeColors.BLUE, models.prefs.interfacePreferences.appThemeColors)
        assertNotEquals(violet, secondary)
        assertEquals(PageColors.of(PageTheme.PAGE_BROWN).background, background)
        press(Key.DirectionLeft)
        focused("Colore secondario")
    }

    @Test
    fun theSwitchOfTheNewInterfaceGoesToTheCurrentPageAndBack() {
        models.provide(SettingsMenuViewModel::class.java, SettingsMenuViewModel(mockk(relaxed = true), navigation))
        models.store.state.value =
            models.prefs
                .toBuilder()
                .apply { interfacePreferences = interfacePreferences.toBuilder().setNewInterface(true).build() }
                .build()
        setContent {
            val prefs by models.store.state.collectAsState()
            SettingsRoute(
                preferences = UserPreferences(prefs, null),
                destination =
                    Destination.Settings(PreferenceScreenOption.ADVANCED),
                onClearBackdrop = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
        focused("Nuova interfaccia")
        composeTestRule.onNodeWithTag("settings_lines").assertExists()
        press(Key.DirectionCenter)
        assertFalse(models.prefs.interfacePreferences.newInterface)
        composeTestRule.onNodeWithTag("settings_lines").assertDoesNotExist()
        focused("Nuova interfaccia")
        press(Key.DirectionCenter)
        assertTrue(models.prefs.interfacePreferences.newInterface)
        composeTestRule.onNodeWithTag("settings_lines").assertExists()
        focused("Nuova interfaccia")
    }

    @Test
    fun randomKeysNeverLoseTheFocus() {
        show(PreferenceScreenOption.ADVANCED)
        val random = Random(20261224)
        val keys =
            listOf(
                Key.DirectionUp,
                Key.DirectionDown,
                Key.DirectionDown,
                Key.DirectionLeft,
                Key.DirectionRight,
                Key.DirectionCenter,
                Key.Back,
            )
        repeat(200) { step ->
            val key = keys.random(random)
            press(key)
            menu.close()
            composeTestRule.waitForIdle()
            assertTrue(
                "focus lost at $step after $key",
                composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty(),
            )
        }
    }

    @Test
    fun theLinesAreTheSameOnesInAnyTheme() {
        setContent(AppThemeColors.OLED_BLACK) {
            AppSettingsPage(
                models.prefs,
                PreferenceScreenOption.BASIC,
                viewModel = models.preferences,
                updateVM = models.update,
                seerrVm = models.seerr,
            )
        }
        focused("Accedi automaticamente")
        composeTestRule.onAllNodes(hasClickAction())[0].assertExists()
    }
}
