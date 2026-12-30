package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: a value chosen by scrolling on its own line. The line keeps its size,
 * one value shows above it & one below, and the rest of the page steps back
 */

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ChosenSize = 20.sp
private val NeighbourSize = 17.sp
private val ValueWidth = 220.dp

/** The room a value above or below needs */
private val NeighbourRoom = 28.dp
private const val ROLL_MS = 120

/** Which line is choosing & what shows around it */
@Stable
internal class SelectorState {
    var owner by mutableStateOf<Any?>(null)
    var row by mutableStateOf(Rect.Zero)
    var above by mutableStateOf<String?>(null)
    var below by mutableStateOf<String?>(null)
    var oldAbove by mutableStateOf<String?>(null)
    var oldBelow by mutableStateOf<String?>(null)

    /** From 0 to 1 while a single press rolls the values, 1 when they stand */
    var progress by mutableFloatStateOf(1f)
    var up by mutableStateOf(true)

    var host: LayoutCoordinates? = null
}

internal val LocalSelector = compositionLocalOf<SelectorState?> { null }

/** Around a page or a panel: the values beside the line are drawn over it, past its lists */
@Composable
internal fun SelectorHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = remember { SelectorState() }
    Box(modifier.onGloballyPositioned { state.host = it }, propagateMinConstraints = true) {
        CompositionLocalProvider(LocalSelector provides state, content = content)
        if (state.owner != null) Neighbours(state)
    }
}

/** The rest of the page while a line chooses */
@Composable
internal fun Modifier.dimmedWhilePicking(): Modifier {
    val picking = LocalSelector.current?.owner != null
    val alpha by animateFloatAsState(if (picking) .4f else 1f)
    return alpha(alpha)
}

@Composable
private fun Neighbours(state: SelectorState) {
    val density = LocalDensity.current
    Layout(
        content = {
            Neighbour(state, state.above, state.oldAbove, "selector_above")
            Neighbour(state, state.below, state.oldBelow, "selector_below")
        },
    ) { measurables, constraints ->
        val inset = with(density) { 16.dp.roundToPx() }
        val row = state.row
        val width = with(density) { ValueWidth.roundToPx() }
        val placeables = measurables.map { it.measure(Constraints(minWidth = width, maxWidth = width)) }
        // As large as it must be, or what it holds would be moved
        layout(constraints.minWidth, constraints.minHeight) {
            val x = row.right.roundToInt() - inset - width
            placeables.getOrNull(0)?.place(IntOffset(x, row.top.roundToInt() - placeables[0].height))
            placeables.getOrNull(1)?.place(IntOffset(x, row.bottom.roundToInt()))
        }
    }
}

/** A value beside the line, rolling with the chosen one */
@Composable
private fun Neighbour(
    state: SelectorState,
    text: String?,
    old: String?,
    tag: String,
) {
    Rolling(state, old, text) { value, modifier, leaving ->
        Text(
            text = value,
            color = PlayerTheme.Content.copy(alpha = .85f),
            fontSize = NeighbourSize,
            lineHeight = AppText.BodyLine,
            textAlign = TextAlign.End,
            style = figures(),
            modifier = modifier.testTag(if (leaving) "${tag}_old" else tag),
        )
    }
}

/** Figures all as wide, so that numbers do not dance while they change */
@Composable
private fun figures(): TextStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

/**
 * [text] where it stands, with [old] leaving it while a single press rolls them: a higher value
 * comes from above. Otherwise only the words change
 */
@Composable
private fun Rolling(
    state: SelectorState,
    old: String?,
    text: String?,
    content: @Composable (String, Modifier, leaving: Boolean) -> Unit,
) {
    val rolling by remember(state) { derivedStateOf { state.progress < 1f } }

    fun Modifier.rolled(leaving: Boolean) =
        graphicsLayer {
            val progress = state.progress
            if (progress < 1f) {
                val from = if (state.up) -size.height else size.height
                translationY = if (leaving) -from * progress else from * (1f - progress)
                alpha = if (leaving) 1f - progress else progress
            }
        }
    Box(contentAlignment = Alignment.CenterEnd) {
        if (rolling && old != null) content(old, Modifier.rolled(leaving = true), true)
        if (text != null) content(text, Modifier.rolled(leaving = false), false)
    }
}

private val numberFirst = Regex("""^([\d.,]+)(\s*)(.*)$""")

/** The two ends of [labels], lowest first: the numbers where there are some */
internal fun rangeEnds(labels: List<String>): Pair<String, String>? {
    val numbers = labels.filter { numberFirst.matches(it) }.ifEmpty { labels }
    if (numbers.size < 2) return null
    val first = numberFirst.find(numbers.first())?.groupValues
    val last = numberFirst.find(numbers.last())?.groupValues
    // "From 5 to 300 seconds": the unit is said once
    val from = if (first != null && last != null && first[3] == last[3]) first[1] else numbers.first()
    return from to numbers.last()
}

/**
 * A line whose value is scrolled: OK opens it, up is more & down is less, OK keeps what is shown,
 * Back or left puts back what there was
 *
 * @param options lowest first
 * @param live each value is applied as it is shown, where the page lets it be seen
 */
@Composable
internal fun <T> SelectorRow(
    title: String,
    options: List<T>,
    value: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    live: Boolean = LocalPreviewInPage.current,
    /** In place of the range: what the value shown would do */
    hint: String? = null,
    /** Told the value shown while choosing, then that it has ended */
    onShown: (choosing: Boolean, value: T) -> Unit = { _, _ -> },
) {
    val selector = LocalSelector.current
    val left = LocalLeftPress.current
    val scope = rememberCoroutineScope()
    val me = remember { Any() }
    // The line may keep the first handlers it was given: these are always the last ones
    val offered by rememberUpdatedState(options)
    val current by rememberUpdatedState(value)
    val select by rememberUpdatedState(onSelect)
    val intoView = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    // As they were when it opened: what is saved meanwhile must not move the list
    var opened by remember { mutableStateOf<List<T>?>(null) }
    var index by remember { mutableIntStateOf(0) }
    var initial by remember { mutableIntStateOf(0) }
    val ok = remember { booleanArrayOf(false) }
    val onShownBefore = remember { booleanArrayOf(false) }
    val list = opened ?: options
    val labels = list.map { label(it) }
    val choosing = opened != null

    var before by remember { mutableStateOf<String?>(null) }
    var closedHeight by remember { mutableIntStateOf(0) }
    // Active for as long as a roll lasts after the last change, shown or not
    var moving by remember { mutableStateOf<Job?>(null) }

    fun show() {
        val state = selector ?: return
        state.above = labels.getOrNull(index + 1)
        state.below = labels.getOrNull(index - 1)
    }

    fun close(keep: Boolean) {
        val values = opened ?: return
        if (index != initial) {
            if (keep && !live) select(values[index])
            if (!keep && live) select(values[initial])
        }
        opened = null
        if (selector?.owner === me) selector.owner = null
    }

    fun open() {
        if (choosing || selector == null) return
        scope.launch {
            // The line moves before, so that the value below it has its room
            coordinates?.let {
                val room = with(density) { NeighbourRoom.toPx() }
                intoView.bringIntoView(Rect(0f, -room, it.size.width.toFloat(), it.size.height + room))
            }
            val all = offered
            index = all.indexOf(current).coerceAtLeast(0)
            initial = index
            ok[0] = false
            before = null
            moving?.cancel()
            selector.progress = 1f
            selector.oldAbove = null
            selector.oldBelow = null
            opened = all
            selector.owner = me
        }
    }

    /** At either end it stops: it never starts again from the other one */
    fun move(
        by: Int,
        event: KeyEvent,
    ) {
        val values = opened ?: return
        val next = (index + by).coerceIn(0, values.lastIndex)
        if (next == index) return
        selector?.let { state ->
            // Only a single press rolls: held, or too soon after the last one, the words just change
            val single = event.nativeKeyEvent.repeatCount == 0 && moving?.isActive != true
            moving?.cancel()
            moving =
                scope.launch {
                    if (single) {
                        animate(0f, 1f, animationSpec = tween(ROLL_MS)) { value, _ -> state.progress = value }
                    } else {
                        delay(ROLL_MS.toLong())
                    }
                }
            before = labels.getOrNull(index)
            state.oldAbove = labels.getOrNull(index + 1)
            state.oldBelow = labels.getOrNull(index - 1)
            state.up = next > index
            state.progress = if (single) 0f else 1f
        }
        index = next
        if (live) select(values[next])
    }

    fun key(event: KeyEvent): Boolean {
        if (!choosing) return false
        val down = event.type == KeyEventType.KeyDown
        when (event.key) {
            Key.DirectionUp -> {
                if (down) move(stepsAt(event.nativeKeyEvent.repeatCount), event)
            }

            Key.DirectionDown -> {
                if (down) move(-stepsAt(event.nativeKeyEvent.repeatCount), event)
            }

            Key.Back -> {
                if (!down) close(keep = false)
            }

            Key.DirectionLeft, Key.DirectionRight -> {
                val back = event.key == Key.DirectionLeft
                if (back && down && event.nativeKeyEvent.repeatCount == 0) {
                    left.use()
                    close(keep = false)
                }
            }

            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                // The whole press is the line's
                if (down) {
                    ok[0] = true
                } else if (ok[0]) {
                    close(keep = true)
                }
            }

            else -> {
                return false
            }
        }
        return true
    }
    if (choosing) show()
    val scrolled = if (choosing) list.getOrNull(index) ?: value else value
    LaunchedEffect(choosing, index) {
        if (choosing || onShownBefore[0]) onShown(choosing, scrolled)
        onShownBefore[0] = choosing
    }
    BackHandler(enabled = choosing) { close(keep = false) }

    // Wide enough for any of them chosen, so that the title never moves
    val measurer = rememberTextMeasurer()
    val chosenStyle = LocalTextStyle.current.merge(TextStyle(fontSize = ChosenSize, fontWeight = FontWeight.Bold))
    val width =
        remember(labels, chosenStyle, density) {
            val widest = labels.maxOfOrNull { measurer.measure(it, chosenStyle).size.width } ?: 0
            with(density) { (widest.toDp() + 1.dp).coerceAtMost(ValueWidth) }
        }
    val shown = labels.getOrNull(if (choosing) index else options.indexOf(value)) ?: label(value)
    val ends = rangeEnds(labels)
    val spoken =
        ends?.let { stringResource(R.string.personal_selector_spoken, shown, it.first, it.second) }

    SettingRow(
        title = title,
        description = description,
        onClick = { open() },
        opensPanel = true,
        hint = hint ?: ends?.let { stringResource(R.string.personal_selector_range, it.first, it.second) },
        choosing = if (choosing) Choosing(up = index < list.lastIndex, down = index > 0, spoken = spoken, key = ::key) else null,
        onFocusLost = { close(keep = false) },
        modifier =
            modifier
                .onGloballyPositioned {
                    coordinates = it
                    val host = selector?.host
                    if (selector?.owner === me && host != null && host.isAttached) {
                        selector.row = host.localBoundingBoxOf(it, clipBounds = false)
                    }
                },
        intoView = intoView,
        trailing = {
            // The larger value takes no more room than the one it was: the line keeps its size
            val kept =
                Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0))
                    if (!choosing) closedHeight = placeable.height
                    val height = if (choosing) closedHeight else placeable.height
                    layout(placeable.width, height) { placeable.place(0, (height - placeable.height) / 2) }
                }
            Box(contentAlignment = Alignment.CenterEnd, modifier = kept.widthIn(min = width, max = ValueWidth)) {
                if (choosing) {
                    Rolling(selector!!, before, shown) { text, rolled, leaving ->
                        Text(
                            text = text,
                            fontSize = ChosenSize,
                            lineHeight = AppText.BodyLine,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            style = figures(),
                            modifier = rolled.testTag(if (leaving) "selector_value_old" else "selector_value"),
                        )
                    }
                } else {
                    RowValue(shown)
                }
            }
        },
    )
}
