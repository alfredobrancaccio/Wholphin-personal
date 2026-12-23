package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.ui.unit.dp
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
    fun theTitleAlwaysHasRoom() {
        val metrics = liftMetrics(540.dp, 600.dp)
        assertEquals(156.dp, metrics.rowTop)
        assertEquals(StoryLevel.TITLE_ONLY, metrics.story)
    }
}
