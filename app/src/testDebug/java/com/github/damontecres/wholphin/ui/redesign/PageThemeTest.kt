package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.preferences.PageTheme
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/** The colors of the background: they can be read, told apart & leave the player alone */
@Config(sdk = [34], qualifiers = "it")
@RunWith(RobolectricTestRunner::class)
class PageThemeTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun contrast(
        text: Color,
        on: Color,
    ): Float {
        val a = text.compositeOver(on).luminance() + .05f
        val b = on.luminance() + .05f
        return maxOf(a, b) / minOf(a, b)
    }

    @Test
    fun textCanBeReadInEveryTheme() {
        val texts = listOf(PlayerTheme.Content, PlayerTheme.ContentMuted, PlayerTheme.Content.copy(alpha = .65f))
        pageThemes.forEach { theme ->
            val colors = PageColors.of(theme)
            for (on in listOf(colors.background, colors.panel, colors.emptyImage, colors.veil)) {
                texts.forEach { assertTrue("$theme $it", contrast(it, on) >= 4.5f) }
            }
        }
        assertTrue(contrast(PlayerTheme.FocusContent.copy(alpha = .65f), PlayerTheme.FocusContainer) >= 4.5f)
    }

    /** Dark, but each of its own color: no two backgrounds are near */
    @Test
    fun theyAreDarkAndAllDifferent() {
        val all = pageThemes.map { PageColors.of(it) }
        assertEquals(7, all.size)
        all.forEach { assertTrue(it.background.luminance() < .012f) }

        fun far(
            a: Color,
            b: Color,
        ) = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue)
        all.forEachIndexed { i, a ->
            all.drop(i + 1).forEach { b -> assertTrue(far(a.background, b.background) * 255 >= 15) }
        }
    }

    private fun prefs(
        colors: AppThemeColors = AppThemeColors.PURPLE,
        theme: PageTheme? = null,
    ): AppPreferences =
        AppPreferences
            .getDefaultInstance()
            .let { AppPreference.ThemeColors.setter(it, colors) }
            .let { if (theme == null) it else PageThemePreference.setter(it, theme) }

    @Test
    fun whoHadBlackKeepsItAndTheOthersAreNeutral() {
        assertEquals(PageTheme.PAGE_BLACK, PageThemePreference.getter(prefs(AppThemeColors.OLED_BLACK)))
        AppThemeColors.entries.filter { it != AppThemeColors.OLED_BLACK && it != AppThemeColors.UNRECOGNIZED }.forEach {
            assertEquals(PageTheme.PAGE_NEUTRAL, PageThemePreference.getter(prefs(it)))
        }
        // Then the two go their own way
        val blue = SecondaryColorPreference.setter(prefs(AppThemeColors.OLED_BLACK), AppThemeColors.BLUE)
        assertEquals(PageTheme.PAGE_BLACK, PageThemePreference.getter(blue))
        assertEquals(AppThemeColors.BLUE, SecondaryColorPreference.getter(blue))
        val black = SecondaryColorPreference.setter(prefs(), AppThemeColors.OLED_BLACK)
        assertEquals(PageTheme.PAGE_NEUTRAL, PageThemePreference.getter(black))
        val brown = PageThemePreference.setter(black, PageTheme.PAGE_BROWN)
        assertEquals(AppThemeColors.OLED_BLACK, SecondaryColorPreference.getter(brown))
    }

    @Test
    fun thePlayerIsNeverColored() {
        val seen = mutableMapOf<Pair<PageTheme?, Boolean>, Color>()
        composeTestRule.setContent {
            WholphinTheme(appThemeColors = AppThemeColors.OLED_BLACK) {
                (pageThemes + null).forEach { theme ->
                    listOf(true, false).forEach { plain ->
                        CompositionLocalProvider(LocalPageTheme provides theme) {
                            NewLook(plain) { seen[theme to plain] = MaterialTheme.colorScheme.background }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        pageThemes.forEach {
            assertEquals(PageColors.of(it).background, seen[it to false])
            assertEquals(if (it == PageTheme.PAGE_BLACK) Color.Black else PageBackground, seen[it to true])
        }
        // With the current interface the player follows the app's colors, as it did
        assertEquals(Color.Black, seen[null to true])
    }
}
