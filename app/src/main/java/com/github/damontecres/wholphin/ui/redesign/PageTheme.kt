package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the colors of what is behind everything. The secondary color is another
 * setting and colors other things, see personal/docs/DESIGN_SYSTEM.md
 */

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppChoicePreference
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.preferences.InterfacePreferences
import com.github.damontecres.wholphin.preferences.PageTheme
import com.github.damontecres.wholphin.preferences.updateInterfacePreferences

@Immutable
class PageColors(
    val background: Color,
    /** Panels, windows & whatever is a step in front of the page */
    val panel: Color,
    /** In place of an image which is missing or on its way */
    val emptyImage: Color,
    /** What the page is darkened with under the text */
    val veil: Color,
) {
    /** Without a color of its own: images may then give theirs to the veil */
    val neutral get() = this === Neutral || this === Black

    companion object {
        val Neutral = PageColors(PageBackground, Color(0xFF0F1012), Color(0xFF1D1F23), Veil)
        val Black = PageColors(Color.Black, Color(0xFF0F1012), Color(0xFF1D1F23), Color.Black)
        private val Purple = PageColors(Color(0xFF161022), Color(0xFF1F172F), Color(0xFF2D2342), Color(0xFF0D0916))
        private val Blue = PageColors(Color(0xFF0D1524), Color(0xFF141F33), Color(0xFF203049), Color(0xFF070D18))
        private val Green = PageColors(Color(0xFF0C1A12), Color(0xFF13261B), Color(0xFF203828), Color(0xFF06100A))
        private val Red = PageColors(Color(0xFF260C10), Color(0xFF35151A), Color(0xFF48242A), Color(0xFF150708))
        private val Brown = PageColors(Color(0xFF1E160E), Color(0xFF2B2016), Color(0xFF3E3022), Color(0xFF120C06))

        fun of(theme: PageTheme): PageColors =
            when (theme) {
                PageTheme.PAGE_BLACK -> Black
                PageTheme.PAGE_PURPLE -> Purple
                PageTheme.PAGE_BLUE -> Blue
                PageTheme.PAGE_GREEN -> Green
                PageTheme.PAGE_RED -> Red
                PageTheme.PAGE_BROWN -> Brown
                PageTheme.PAGE_UNSET, PageTheme.PAGE_NEUTRAL, PageTheme.UNRECOGNIZED -> Neutral
            }
    }
}

/** What the setting says, for the pages. The player is always neutral, or black with the black one */
val LocalPageTheme = staticCompositionLocalOf<PageTheme?> { null }

/** The ones in use where this is read */
val LocalPageColors = staticCompositionLocalOf { PageColors.Neutral }

/** Who had the black colors before this setting existed keeps the black background */
val InterfacePreferences.shownPageTheme: PageTheme
    get() =
        when {
            pageTheme != PageTheme.PAGE_UNSET && pageTheme != PageTheme.UNRECOGNIZED -> pageTheme
            appThemeColors == AppThemeColors.OLED_BLACK -> PageTheme.PAGE_BLACK
            else -> PageTheme.PAGE_NEUTRAL
        }

/** In the order they are shown */
internal val pageThemes =
    listOf(
        PageTheme.PAGE_NEUTRAL,
        PageTheme.PAGE_BLACK,
        PageTheme.PAGE_PURPLE,
        PageTheme.PAGE_BLUE,
        PageTheme.PAGE_GREEN,
        PageTheme.PAGE_RED,
        PageTheme.PAGE_BROWN,
    )

val PageThemePreference =
    AppChoicePreference<AppPreferences, PageTheme>(
        title = R.string.app_theme,
        defaultValue = PageTheme.PAGE_NEUTRAL,
        getter = { it.interfacePreferences.shownPageTheme },
        setter = { prefs, value -> prefs.updateInterfacePreferences { pageTheme = value } },
        displayValues = R.array.personal_page_themes,
        indexToValue = { pageThemes[it] },
        valueToIndex = { pageThemes.indexOf(it) },
    )

/** The app's own setting of the colors, which here has another name. It leaves the background as it is */
val SecondaryColorPreference =
    AppChoicePreference<AppPreferences, AppThemeColors>(
        title = R.string.personal_secondary_color,
        defaultValue = AppPreference.ThemeColors.defaultValue,
        getter = AppPreference.ThemeColors.getter,
        setter = { prefs, value ->
            AppPreference.ThemeColors.setter(
                prefs.updateInterfacePreferences { pageTheme = prefs.interfacePreferences.shownPageTheme },
                value,
            )
        },
        displayValues = AppPreference.ThemeColors.displayValues,
        indexToValue = AppPreference.ThemeColors.indexToValue,
        valueToIndex = AppPreference.ThemeColors.valueToIndex,
    )
