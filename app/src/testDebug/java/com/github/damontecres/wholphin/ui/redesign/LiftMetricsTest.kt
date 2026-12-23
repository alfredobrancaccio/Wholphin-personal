package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.theme.getThemeColors
import org.junit.Assert.assertEquals
import org.junit.Test

class LiftMetricsTest {
    @Test
    fun appDefaultCardsFitWithTheWholeStory() {
        val metrics = liftMetrics(540.dp, mediaRowHeight(172.dp, showLabels = true))
        assertEquals(RedesignTokens.LiftedRowTop, metrics.rowTop)
        assertEquals(StoryLevel.FULL, metrics.story)
    }

    @Test
    fun tallerCardsDropThePlotFirstThenTheData() {
        assertEquals(StoryLevel.NO_PLOT, liftMetrics(540.dp, 320.dp).story)
        assertEquals(StoryLevel.TITLE_ONLY, liftMetrics(540.dp, 380.dp).story)
    }

    @Test
    fun theNextRowTitleIsWholeOrOffScreen() {
        val tops = listOf(282.dp, 412.dp)
        // A gap between rows, and the next title off screen
        assertEquals(listOf(265.dp, 249.dp), rowExtents(listOf(249.dp, 249.dp), 540.dp, tops))
        // It fits: only the gap
        assertEquals(listOf(181.dp, 165.dp), rowExtents(listOf(165.dp, 165.dp), 540.dp, tops))
        // Small cards, the third title would be cut: pushed to the bottom edge
        val small = rowExtents(listOf(100.dp, 100.dp, 100.dp), 540.dp, listOf(282.dp))
        assertEquals(listOf(142.dp, 116.dp, 100.dp), small)
    }

    /** The same rule for every theme, this is what it gives today */
    @Test
    fun progressKeepsTheAccentOnlyIfItShowsOnWhite() {
        val dark =
            AppThemeColors.entries
                .filter { it != AppThemeColors.UNRECOGNIZED }
                .filter { progressOnFocus(getThemeColors(it).darkScheme.border) == PlayerTheme.FocusContent }
        assertEquals(listOf(AppThemeColors.GREEN, AppThemeColors.ORANGE, AppThemeColors.OLED_BLACK), dark)
    }

    @Test
    fun activeKeysFollowTheAccent() {
        val icons =
            AppThemeColors.entries
                .filter { it != AppThemeColors.UNRECOGNIZED }
                .associateWith { activeKeyColors(getThemeColors(it).darkScheme.border) }
        // OLED's accent is almost white: a light veil instead of a fill
        assertEquals(.28f, icons.getValue(AppThemeColors.OLED_BLACK).first.alpha, .01f)
        val dark = icons.filterValues { it.second == PlayerTheme.FocusContent }.keys.toList()
        assertEquals(listOf(AppThemeColors.GREEN, AppThemeColors.ORANGE), dark)
    }

    @Test
    fun theTitleAlwaysHasRoom() {
        val metrics = liftMetrics(540.dp, 600.dp)
        assertEquals(156.dp, metrics.rowTop)
        assertEquals(StoryLevel.TITLE_ONLY, metrics.story)
    }
}
