package com.github.damontecres.wholphin.ui.redesign.livetv

/*
 * Wholphin-Personal redesign: the time it is on the TV guide, a label among the hours
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.formatTime
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import eu.wewox.programguide.ProgramGuideState
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** From the start of an hour to its text */
internal val HourInset = 8.dp

/** Kept free between the label & an hour */
private val LabelRoom = 8.dp
private val LabelPadding = 8.dp
private val LabelHeight = 22.dp

/**
 * Where the label starts, in pixels from the start of the guide: centered on the time, but never out
 * of the part of the timeline which is seen. Null when the time itself is not seen
 *
 * @param scroll where the seen part starts
 * @param seen how wide it is
 */
internal fun nowLabelStart(
    nowX: Float,
    width: Float,
    scroll: Float,
    seen: Float,
): Float? {
    if (nowX < scroll || nowX > scroll + seen) return null
    return (nowX - width / 2).coerceIn(scroll, maxOf(scroll, scroll + seen - width))
}

/** Where the label is. All of it is read when asked, so only what uses it follows the scrolling */
internal class NowMark(
    private val guide: ProgramGuideState,
    private val hourWidth: Dp,
    private val channelWidth: Dp,
    private val nowHours: State<Float>,
    private val density: Density,
    private val measurer: TextMeasurer,
    val text: State<String>,
    val style: TextStyle,
    private val hourStyle: TextStyle,
) {
    val width: Float by derivedStateOf {
        measurer.measure(text.value, style, maxLines = 1).size.width + with(density) { (LabelPadding * 2).toPx() }
    }

    /** Where the label is on the guide's screen, null when the time is not on it. Only once it is laid out */
    fun screenX(): Float? {
        val translate = guide.minaBoxState.translate ?: return null
        val channels = with(density) { channelWidth.toPx() }
        val nowX = nowHours.value * with(density) { hourWidth.toPx() }
        return nowLabelStart(nowX, width, translate.x, translate.viewportWidth - channels)
            ?.let { channels + it - translate.x }
    }

    /** Whether the label would touch the text of the hour which starts [hours] after the guide */
    @Composable
    fun covers(
        hours: Float,
        hourText: String,
    ): Boolean {
        val covered by remember(this, hours, hourText) {
            val textWidth = measurer.measure(hourText, hourStyle, maxLines = 1).size.width
            derivedStateOf {
                val label = screenX() ?: return@derivedStateOf false
                val start =
                    with(density) { channelWidth.toPx() + hours * hourWidth.toPx() + HourInset.toPx() } -
                        (guide.minaBoxState.translate?.x ?: 0f)
                val room = with(density) { LabelRoom.toPx() }
                start < label + width + room && start + textWidth > label - room
            }
        }
        return covered
    }
}

@Composable
internal fun rememberNowMark(
    guide: ProgramGuideState,
    hourWidth: Dp,
    channelWidth: Dp,
    nowHours: State<Float>,
    minute: State<LocalDateTime>,
    hourStyle: TextStyle,
): NowMark {
    val context = LocalContext.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    // As the device writes the time, on 12 or 24 hours
    val text = remember(context, minute) { derivedStateOf { formatTime(context, minute.value) } }
    return remember(guide, nowHours, density, measurer, text, hourStyle) {
        val style = hourStyle.merge(TextStyle(color = PlayerTheme.FocusContent, fontWeight = FontWeight.SemiBold))
        NowMark(guide, hourWidth, channelWidth, nowHours, density, measurer, text, style, hourStyle)
    }
}

/** White over the hours, with the shape of the keys. It takes no focus */
@Composable
internal fun NowLabel(
    mark: NowMark,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    val top = (GuideTimelineHeight.roundToPx() - placeable.height) / 2
                    layout(placeable.width, placeable.height) {
                        // Placed again at each step of the scrolling, with nothing composed again
                        mark.screenX()?.let { placeable.place(it.roundToInt(), top) }
                    }
                }.height(LabelHeight)
                .background(PlayerTheme.FocusContainer, PlayerTheme.RowShape)
                .testTag("now_label"),
    ) {
        Text(
            text = mark.text.value,
            style = mark.style,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = LabelPadding),
        )
    }
}
