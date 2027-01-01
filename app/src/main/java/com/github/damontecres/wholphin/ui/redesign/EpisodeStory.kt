package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the series page with the focus on an episode. The commands & the name of
 * the series make room for the episode, with as much of its plot as fits above the seasons
 */

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import kotlinx.coroutines.delay

/** Where the title of an episode is, always: on a 960x540 dp screen */
internal val EpisodeStoryTop = 36.dp

/** Between the last line of the plot and the seasons */
internal val EpisodeStoryGap = 12.dp

/** The plot is as wide as any other, else the first of the others in which it is whole */
internal val EpisodePlotWidths = listOf(RedesignTokens.PlotWidth, 630.dp, 700.dp, 760.dp)

private const val PLOT_ALPHA = .88f

// The change of episode: the old text slides away & fades, then the new one comes from where one is going
private const val LEAVE_MS = 70
private const val ENTER_MS = 170
private val LeaveShift = 10.dp
private val EnterShift = 16.dp
private val LeaveEasing = CubicBezierEasing(.42f, 0f, 1f, 1f)
private val EnterEasing = CubicBezierEasing(.2f, 0f, 0f, 1f)

/** A change within this time of the one before is not animated */
private const val QUICK_MS = 260L

/** What the story tells, and where its episode is in the row */
private class StoryText(
    val episode: BaseItem,
    val streams: String?,
    val place: Int,
)

/**
 * The change from [from], seen
 *
 * @param way where one is going on the screen: 1 to the right, -1 to the left
 */
private class StorySlide(
    val from: StoryText,
    val way: Float,
) {
    var leaving by mutableStateOf(true)
    val out = Animatable(0f)
    val into = Animatable(0f)
}

/** Not state: read only when the episode changes */
private class StoryMemory {
    var drawn: StoryText? = null

    /** The last change is less than [QUICK_MS] old */
    var recent = false
}

/**
 * Title, data, streams & plot of [episode], in the room it is given
 *
 * @param streams quality, audio & subtitles: their line is kept while they are asked for
 * @param place the place of [episode] in its row: which way one is going
 * @param moving whether a change of episode is seen, else it is at once
 * @param held whether the key is held down: the change is then at once
 * @param onPlotWidth how wide the plot is, for what darkens the image behind it
 */
@Composable
internal fun EpisodeStory(
    episode: BaseItem,
    streams: String?,
    place: Int,
    moving: () -> Boolean,
    held: () -> Boolean,
    onPlotWidth: (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val memory = remember { StoryMemory() }
    val scope = rememberCoroutineScope()
    val right = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val slide =
        remember(episode.id) {
            val from = memory.drawn ?: return@remember null
            val quick = memory.recent
            memory.recent = true
            val still = scope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f
            val way = (place - from.place).coerceIn(-1, 1) * right
            val seen = Snapshot.withoutReadObservation(moving)
            if (quick || still || held() || way == 0f || !seen) null else StorySlide(from, way)
        }
    // One after the other, so nothing waits for an animation: the text is that of the latest episode
    LaunchedEffect(episode.id) {
        delay(QUICK_MS)
        memory.recent = false
    }
    LaunchedEffect(slide) {
        slide ?: return@LaunchedEffect
        slide.out.animateTo(1f, tween(LEAVE_MS, easing = LeaveEasing))
        slide.leaving = false
        slide.into.animateTo(1f, tween(ENTER_MS, easing = EnterEasing))
    }
    val current = StoryText(episode, streams, place)
    val drawn = slide?.takeIf { it.leaving }?.from ?: current
    SideEffect { memory.drawn = current }
    Column(
        modifier
            .fillMaxSize()
            .keptClear()
            // Only drawn again: nothing is composed or measured while it moves
            .graphicsLayer {
                if (slide == null) return@graphicsLayer
                if (slide.leaving) {
                    alpha = 1f - slide.out.value
                    translationX = -slide.way * LeaveShift.toPx() * slide.out.value
                } else {
                    alpha = slide.into.value
                    translationX = slide.way * EnterShift.toPx() * (1f - slide.into.value)
                }
            }.testTag("episode_story"),
    ) {
        TitleText(drawn.episode.name.orEmpty(), RedesignTokens.TitleCompactSize, 1)
        Spacer(Modifier.height(6.dp))
        TitleData(drawn.episode, remaining = true)
        Spacer(Modifier.height(2.dp))
        Text(
            text = drawn.streams.orEmpty(),
            color = PlayerTheme.ContentMuted,
            fontSize = AppText.Note,
            lineHeight = AppText.NoteLine,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("episode_streams"),
        )
        Spacer(Modifier.height(8.dp))
        val plot = drawn.episode.data.overview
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
