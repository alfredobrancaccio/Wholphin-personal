package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the series page with the focus on an episode. The commands & the name of
 * the series make room for the episode, with as much of its plot as fits above the seasons
 */

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

/** Where the title of an episode is, always: on a 960x540 dp screen */
internal val EpisodeStoryTop = 36.dp

/** Between the last line of the plot and the seasons */
internal val EpisodeStoryGap = 12.dp

/** The plot is as wide as any other, else the first of the others in which it is whole */
internal val EpisodePlotWidths = listOf(RedesignTokens.PlotWidth, 630.dp, 700.dp, 760.dp)

private const val PLOT_ALPHA = .88f

/**
 * Title, data, streams & plot of [episode], in the room it is given
 *
 * @param streams quality, audio & subtitles: their line is kept while they are asked for
 * @param moving whether a change of episode is seen: the new text fades in
 * @param onPlotWidth how wide the plot is, for what darkens the image behind it
 */
@Composable
internal fun EpisodeStory(
    episode: BaseItem,
    streams: String?,
    moving: () -> Boolean,
    onPlotWidth: (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shownBefore = remember { BooleanArray(1) }
    val fade = remember(episode.id) { Animatable(if (shownBefore[0] && moving()) 0f else 1f) }
    LaunchedEffect(fade) {
        shownBefore[0] = true
        fade.animateTo(1f, tween(Motion.FOCUS_MS))
    }
    Column(
        modifier
            .fillMaxSize()
            .keptClear()
            .graphicsLayer { alpha = fade.value }
            .testTag("episode_story"),
    ) {
        TitleText(episode.name.orEmpty(), RedesignTokens.TitleCompactSize, 1)
        Spacer(Modifier.height(6.dp))
        TitleData(episode, remaining = true)
        Spacer(Modifier.height(2.dp))
        Text(
            text = streams.orEmpty(),
            color = PlayerTheme.ContentMuted,
            fontSize = AppText.Note,
            lineHeight = AppText.NoteLine,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("episode_streams"),
        )
        Spacer(Modifier.height(8.dp))
        val plot = episode.data.overview
        if (plot.isNullOrBlank()) {
            SideEffect { onPlotWidth(RedesignTokens.PlotWidth) }
        } else {
            EpisodePlot(plot, onPlotWidth, Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/** All the whole lines there are room for, as wide as it takes, never smaller */
@Composable
private fun EpisodePlot(
    text: String,
    onWidth: (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current.copy(fontSize = AppText.Body, lineHeight = AppText.BodyLine)
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val height = constraints.maxHeight
        val most = maxWidth
        val lines = (height / with(density) { AppText.BodyLine.toPx() }).toInt()
        val width =
            remember(text, style, density, lines, most) {
                val widths = EpisodePlotWidths.map { minOf(it, most) }
                widths.firstOrNull { width ->
                    lines > 0 &&
                        !measurer
                            .measure(
                                text = text,
                                style = style,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = lines,
                                constraints = Constraints(maxWidth = with(density) { width.roundToPx() }),
                            ).hasVisualOverflow
                } ?: widths.last()
            }
        SideEffect { onWidth(width) }
        if (lines > 0) {
            Text(
                text = text,
                color = PlayerTheme.Content.copy(alpha = PLOT_ALPHA),
                style = style,
                maxLines = lines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(width).testTag("story_plot"),
            )
        }
    }
}
