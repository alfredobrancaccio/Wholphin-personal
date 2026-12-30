package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: one line of a settings page. Title, today's description below it, and
 * what the line holds or does at the end. White when focused
 */

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

// A closed line is 38 dp: these two around one line of title
private val RowTop = 9.dp
private val RowBottom = 10.dp

/** As long as it takes the value of an explained line to reach its middle, while it is chosen */
private const val CENTRE_MS = 120

private const val OPEN_AFTER_MS = 150L
private const val OPEN_MS = 160

/** The room at the sides of a line: less in the panels, whose own lines have less */
internal val LocalRowSides = compositionLocalOf { 16.dp }

/** Whether up or down is being held on the page: no line opens meanwhile */
internal val LocalHeldDirection = compositionLocalOf<State<Boolean>> { mutableStateOf(false) }
private val ValueMaxWidth = 220.dp

/** The text under a title or at the end of a line, quieter than the title on either background */
@Composable
internal fun quietColor(): Color = LocalContentColor.current.copy(alpha = .65f)

@Composable
internal fun SettingRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Explains the line: it shows only while the line has the focus */
    description: String? = null,
    /** What the line holds or how things are now: always under the title */
    state: String? = null,
    onLongClick: (() -> Unit)? = null,
    /** The value is chosen in a panel: the key towards the end opens it too, as if it were beside */
    opensPanel: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    /** Beside the title, if there is room: what the choice goes from & to */
    hint: String? = null,
    /** The line is choosing its value */
    choosing: Choosing? = null,
    /** Asked before anyone else: while the line chooses, its keys are its own */
    keys: ((KeyEvent) -> Boolean)? = null,
    onFocusLost: () -> Unit = {},
    intoView: BringIntoViewRequester? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val explanation = description?.takeIf { it.isNotBlank() }
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val opening = rememberOpening(focused && explanation != null)
    val requester = intoView ?: remember { BringIntoViewRequester() }
    // Another line is choosing: the titles step back, everything else goes
    val away = LocalSelector.current?.owner != null && choosing == null
    val titleAlpha by animateFloatAsState(if (away) .4f else 1f)
    val restAlpha by animateFloatAsState(if (away) 0f else 1f)
    var had by remember { mutableStateOf(false) }
    LaunchedEffect(focused) {
        if (focused) {
            had = true
        } else if (had) {
            onFocusLost()
        }
    }
    // As it grows the whole of it stays in sight, also at the end of the list
    LaunchedEffect(focused) {
        if (focused) snapshotFlow { opening.value }.collect { if (it > 0f) requester.bringIntoView() }
    }
    val towardsEnd = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight
    // With an explanation under the title the value goes to the middle of the whole line while it is
    // chosen: what shows above it & what shows below are then as far from it
    val centred = animateFloatAsState(if (choosing != null && explanation != null) 1f else 0f, tween(CENTRE_MS))
    val height = remember { mutableIntStateOf(0) }
    val head = remember { mutableIntStateOf(0) }
    val arrows = remember { mutableIntStateOf(0) }

    // Read while drawing, so that it follows the line as it grows
    fun Modifier.toTheMiddle(at: GraphicsLayerScope.() -> Float) =
        graphicsLayer {
            if (centred.value > 0f) translationY = (height.intValue / 2f - at()) * centred.value
        }
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        interactionSource = source,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            modifier
                .onPreviewKeyEvent { keys?.invoke(it) == true }
                .then(
                    if (choosing?.spoken != null) {
                        Modifier.semantics {
                            stateDescription = choosing.spoken
                            liveRegion = LiveRegionMode.Polite
                        }
                    } else {
                        Modifier
                    },
                ).then(
                    if (opensPanel && choosing == null) {
                        Modifier.onKeyEvent {
                            if (it.key != towardsEnd) return@onKeyEvent false
                            // Not while held from the sections
                            if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) onClick()
                            true
                        }
                    } else {
                        Modifier
                    },
                ).bringIntoViewRequester(requester)
                .fillMaxWidth(),
    ) {
        Box(Modifier.onSizeChanged { height.intValue = it.height }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = LocalRowSides.current)) {
                // The title & what is beside it do not move: only what is under them grows
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .onSizeChanged { head.intValue = it.height }
                            .padding(top = RowTop),
                ) {
                    Column(Modifier.weight(1f)) {
                        TitleLine(title, hint?.takeIf { choosing != null && it.isNotEmpty() }, Modifier.alpha(titleAlpha))
                        if (!state.isNullOrBlank()) {
                            Text(
                                text = state,
                                color = quietColor(),
                                fontSize = AppText.Note,
                                lineHeight = AppText.NoteLine,
                                modifier = Modifier.alpha(restAlpha),
                            )
                        }
                    }
                    if (trailing != null) {
                        // In the middle of the line of the title, under its padding
                        Row(
                            Modifier.toTheMiddle { (head.intValue + RowTop.toPx()) / 2 }.alpha(restAlpha),
                            verticalAlignment = Alignment.CenterVertically,
                        ) { trailing() }
                    }
                }
                Explanation(explanation, opening)
            }
            if (choosing != null) {
                // In the margin, level with the value
                Column(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = RowTop, end = 3.dp)
                        .toTheMiddle { RowTop.toPx() + arrows.intValue / 2f }
                        .onSizeChanged { arrows.intValue = it.height }
                        .testTag("selector_arrows"),
                ) {
                    SmallArrow(up = true, on = choosing.up)
                    SmallArrow(up = false, on = choosing.down)
                }
            }
            // Closed, a screen reader still reads it with the line: after the title
            if (explanation != null) {
                Spacer(Modifier.size(1.dp).semantics { if (opening.value == 0f) text = AnnotatedString(explanation) })
            }
        }
    }
}

/** A line choosing its value */
internal class Choosing(
    val up: Boolean,
    val down: Boolean,
    val spoken: String?,
)

/** The title & beside it the hint, which gives way when there is no room */
@Composable
private fun TitleLine(
    title: String,
    hint: String?,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier,
        content = {
            Text(text = title, fontSize = AppText.Body, lineHeight = AppText.BodyLine)
            if (hint != null) {
                Text(
                    text = hint,
                    color = Color.Gray,
                    fontSize = 13.sp,
                    lineHeight = AppText.BodyLine,
                    maxLines = 1,
                    modifier = Modifier.testTag("selector_hint"),
                )
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val name = measurables[0].measure(loose)
        val gap = 8.dp.roundToPx()
        // Measured whole whatever happens, shown only if it fits
        val words =
            measurables
                .getOrNull(1)
                ?.measure(Constraints())
                ?.takeIf { name.width + gap + it.width <= constraints.maxWidth }
        layout(constraints.maxWidth, name.height) {
            name.placeRelative(0, 0)
            // On the same line of writing
            words?.placeRelative(name.width + gap, name[FirstBaseline] - words[FirstBaseline])
        }
    }
}

@Composable
private fun SmallArrow(
    up: Boolean,
    on: Boolean,
) {
    Icon(
        painter = painterResource(R.drawable.personal_ic_chevron),
        contentDescription = null,
        modifier =
            Modifier
                .size(10.dp)
                .rotate(if (up) -90f else 90f)
                .alpha(if (on) 1f else .3f)
                .testTag(if (up) "selector_up_$on" else "selector_down_$on"),
    )
}

/** How much of the explanation shows, from 0 to 1 */
@Composable
private fun rememberOpening(wanted: Boolean): State<Float> {
    val held = LocalHeldDirection.current
    val opening = remember { Animatable(0f) }
    LaunchedEffect(wanted) {
        if (!wanted) {
            opening.animateTo(0f, tween(OPEN_MS))
            return@LaunchedEffect
        }
        // Not while the focus runs through the lines with a key held
        snapshotFlow { held.value }.first { !it }
        val still = coroutineContext[MotionDurationScale]?.scaleFactor == 0f
        if (!still) delay(OPEN_AFTER_MS)
        opening.animateTo(1f, tween(OPEN_MS))
    }
    return opening.asState()
}

/** Under the title: the room left of a closed line, or the explanation */
@Composable
private fun Explanation(
    text: String?,
    opening: State<Float>,
) {
    val shown by remember { derivedStateOf { opening.value > 0f } }
    Box(
        Modifier
            .fillMaxWidth()
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                val closed = RowBottom.roundToPx()
                val height = closed + ((placeable.height - closed) * opening.value).roundToInt().coerceAtLeast(0)
                layout(placeable.width, height) { placeable.place(0, 0) }
            },
    ) {
        if (text != null && shown) {
            Text(
                text = text,
                color = quietColor(),
                fontSize = AppText.Note,
                lineHeight = AppText.NoteLine,
                // Short of the column of the switches
                modifier =
                    Modifier
                        .padding(top = 4.dp, bottom = 8.dp, end = 48.dp)
                        .testTag("row_explanation"),
            )
        } else {
            Spacer(Modifier.height(RowBottom))
        }
    }
}

@Composable
internal fun RowValue(value: String) {
    Text(
        text = value,
        color = quietColor(),
        fontSize = AppText.Note,
        lineHeight = AppText.NoteLine,
        textAlign = TextAlign.End,
        modifier = Modifier.widthIn(max = ValueMaxWidth),
    )
}

/** The line opens another page */
@Composable
internal fun RowArrow() {
    Icon(
        painter = painterResource(R.drawable.personal_ic_chevron),
        contentDescription = null,
        modifier = Modifier.size(16.dp),
    )
}

/** Only what it looks like: the whole line is the control */
@Composable
internal fun RowSwitch(checked: Boolean) {
    val accent = MaterialTheme.colorScheme.border
    val light = accent.luminance() > .7f
    val track =
        when {
            !checked -> LocalContentColor.current.copy(alpha = .25f)

            // Such an accent would vanish in the white of the focused line: grey reads on both
            light -> Color.Gray

            else -> accent
        }
    val thumb = Color.White
    Box(
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        modifier =
            Modifier
                .semantics { toggleableState = ToggleableState(checked) }
                .width(32.dp)
                .height(18.dp)
                .background(track, CircleShape)
                .padding(3.dp),
    ) {
        Box(Modifier.size(12.dp).background(thumb, CircleShape))
    }
}
