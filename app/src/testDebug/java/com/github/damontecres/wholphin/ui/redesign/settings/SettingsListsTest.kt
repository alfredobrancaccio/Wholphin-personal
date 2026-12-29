package com.github.damontecres.wholphin.ui.redesign.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.updateExperimentalPreferences
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.preferences.PreferencesContent
import com.github.damontecres.wholphin.ui.redesign.HomeFeaturedPagePreference
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The new settings show exactly the lines of the current ones, in the same order & under the same
 * conditions: both pages are drawn, on a screen tall enough for all of them, and read back
 */
@Config(sdk = [34], qualifiers = "it-w960dp-h4000dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(ParameterizedRobolectricTestRunner::class)
class SettingsListsTest(
    private val name: String,
    private val option: PreferenceScreenOption,
    private val change: (AppPreferences) -> AppPreferences,
) {
    companion object {
        private fun backend(value: PlayerBackend): (AppPreferences) -> AppPreferences =
            { it.updatePlaybackPreferences { playerBackend = value } }

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> {
            val asIs: (AppPreferences) -> AppPreferences = { it }
            return PreferenceScreenOption.entries.map { arrayOf<Any>(it.name, it, asIs) } +
                listOf(
                    arrayOf<Any>("mpv", PreferenceScreenOption.ADVANCED, backend(PlayerBackend.MPV)),
                    arrayOf<Any>("prefer mpv", PreferenceScreenOption.ADVANCED, backend(PlayerBackend.PREFER_MPV)),
                    arrayOf<Any>("external", PreferenceScreenOption.ADVANCED, backend(PlayerBackend.EXTERNAL_PLAYER)),
                    arrayOf<Any>(
                        "experimental",
                        PreferenceScreenOption.ADVANCED,
                        { prefs: AppPreferences -> prefs.updateExperimentalPreferences { enabled = true } },
                    ),
                )
        }
    }

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setContent(
        models: SettingsModels,
        page: @Composable () -> Unit,
    ) {
        composeTestRule.setContent { models.Provide { WholphinTheme { page() } } }
        composeTestRule.waitForIdle()
    }

    private fun SemanticsNode.firstText(): String? = config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text

    /** Every text, but only the first one of a line one can press: its words below are not titles */
    private fun texts(node: SemanticsNode): List<Pair<Float, String>> {
        val own = listOfNotNull(node.firstText()?.let { node.positionInRoot.y to it })
        val inner = node.children.flatMap { texts(it) }
        return if (node.config.getOrNull(SemanticsActions.OnClick) != null) {
            (own + inner).take(1)
        } else {
            own + inner
        }
    }

    @Test
    fun everySettingIsInItsPlace() {
        fun lines(
            option: PreferenceScreenOption,
            group: Int,
        ) = settingsGroups(option).firstOrNull { it.title == group }?.visiblePreferences(defaultPreferences)
        val basic = PreferenceScreenOption.BASIC
        assertEquals(
            listOf(R.string.ui_interface, R.string.playback, R.string.personal_audio_subtitles, R.string.next_up),
            settingsGroups(basic).take(4).map { it.title },
        )
        assertEquals(
            listOf(
                AppPreference.UserProfileSettings,
                AppPreference.OriginalLanguageAudio,
                AppPreference.SubtitlesAfterAudioChange,
                AppPreference.FullSubtitlesAfterAudioChange,
                AppPreference.SubtitlesOnRewind,
                AppPreference.SubtitleStyle,
            ),
            lines(basic, R.string.personal_audio_subtitles),
        )
        assertEquals(AppPreference.SkipSegments, lines(basic, R.string.playback)!!.last())
        val profile = lines(basic, R.string.profile_specific_settings)!!
        assertEquals(HomeFeaturedPagePreference, profile[profile.indexOf(AppPreference.CustomizeHome) + 1])
        val advanced = settingsGroups(PreferenceScreenOption.ADVANCED).flatMap { it.visiblePreferences(defaultPreferences) }
        val moved = lines(basic, R.string.personal_audio_subtitles)!! + AppPreference.SkipSegments + HomeFeaturedPagePreference
        assertEquals(emptyList<Any>(), advanced.filter { it in moved })
        assertEquals(true, AppPreference.ReduceVideoMemory in advanced)
    }

    @Test
    fun theSameLinesInTheSameOrder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = change(defaultPreferences)
        val groups = settingsGroups(option)
        val headers = groups.map { context.getString(it.title) }
        val titles =
            groups.flatMap { group -> group.visiblePreferences(prefs).map { context.getString(it.title) } }

        val models = SettingsModels(prefs)
        // There is no libmpv here: both pages would go back to ExoPlayer
        models.store.frozen = true
        var new by mutableStateOf(false)
        setContent(models) {
            if (new) {
                AppSettingsPage(prefs, option, viewModel = models.preferences, updateVM = models.update, seerrVm = models.seerr)
            } else {
                PreferencesContent(prefs, option, viewModel = models.preferences, updateVM = models.update, seerrVm = models.seerr)
            }
        }
        // What the current page shows: its headings & its lines, from the top
        val known = (titles + headers).toSet()
        var old =
            texts(composeTestRule.onRoot(useUnmergedTree = true).fetchSemanticsNode())
                .filter { it.second in known }
                .sortedBy { it.first }
                .map { it.second }
        // Some screens are named like their only group
        if (old.size > titles.size + headers.size) old = old.drop(1)

        new = true
        composeTestRule.waitForIdle()
        val sections = composeTestRule.onAllNodesWithTag("section_0").fetchSemanticsNodes().size
        val lines = hasClickAction() and hasAnyAncestor(hasTestTag("settings_lines"))

        fun shown() =
            composeTestRule
                .onAllNodes(lines)
                .fetchSemanticsNodes()
                .sortedBy { it.positionInRoot.y }
                .mapNotNull { it.firstText() }
        val newLines =
            if (sections == 0) {
                listOf(shown())
            } else {
                groups.indices.map { index ->
                    composeTestRule.onNodeWithTag("section_$index").performSemanticsAction(SemanticsActions.RequestFocus)
                    composeTestRule.waitForIdle()
                    shown()
                }
            }

        assertEquals(titles, newLines.flatten())
        // The app's theme is two lines of the new page
        val theme = context.getString(R.string.personal_secondary_color)
        assertEquals(old, (newLines.map { rows -> rows - theme }).flatMapIndexed { index, rows -> listOf(headers[index]) + rows })
    }
}
