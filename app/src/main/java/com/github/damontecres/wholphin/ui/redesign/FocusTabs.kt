package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the tabs above a page's contents, the seasons of a series or the tabs
 * of a library. Common to all of them: how they look, how they move and how the contents change
 */

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import kotlinx.coroutines.delay

/** One tab: its name, something fainter beside it and whether it is a favorite */
data class FocusTab(
    val label: String,
    val detail: String? = null,
    val favorite: Boolean = false,
)

val TabHeight = 26.dp

private val UnderlineHeight = 2.dp
private const val OTHER_ALPHA = .75f
private const val DETAIL_ALPHA = .6f

/**
 * The focus alone opens a tab, and stays on it. OK goes to the contents, holding it opens the menu.
 *
 * @param onChoose the tab to show: at once, when the focus or OK is on it
 * @param onConfirm OK: the focus is wanted in the contents
 * @param onRest the focus has been on the chosen tab for a moment, no key held: time to ask for data.
 * Called again if [restKey] changes. Tabs passed by with a held key never get it
 * @param chosenRequester put on the chosen tab: entering the row from above or below goes there
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FocusTabs(
    tabs: List<FocusTab>,
    chosen: Int,
    onChoose: (Int) -> Unit,
    onConfirm: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (Int) -> Unit = {},
    onRest: (Int) -> Unit = {},
    restKey: Any? = null,
    state: LazyListState = rememberLazyListState(),
    chosenRequester: FocusRequester = remember { FocusRequester() },
    tabModifier: (Int) -> Modifier = { Modifier },
) {
    val scroll = rememberRowScroll(state, Motion.TAB_SCROLL_MS, Motion.TAB_REPEAT_MS)
    val currentRest by rememberUpdatedState(onRest)
    val held = scroll.held
    LaunchedEffect(chosen, held, restKey, tabs.isEmpty()) {
        if (!held && chosen in tabs.indices) {
            delay(Motion.TAB_WAIT_MS)
            currentRest(chosen)
        }
    }
    FocusRow(
        scroll = scroll,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = LocalStartMargin.current),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .focusProperties { onEnter = { chosenRequester.requestFocus() } }
                .focusGroup(),
    ) {
        items(tabs.size) { index ->
            Tab(
                tab = tabs[index],
                chosen = index == chosen,
                onFocused = { if (index != chosen) onChoose(index) },
                onClick = {
                    onChoose(index)
                    onConfirm(index)
                },
                onLongClick = { onLongClick(index) },
                modifier =
                    scroll
                        .element(index)
                        .then(if (index == chosen) Modifier.focusRequester(chosenRequester) else Modifier)
                        .then(tabModifier(index)),
            )
        }
    }
}

/** Focused: a white base. Open: white text over a line of the accent. The others: faint text */
@Composable
private fun Tab(
    tab: FocusTab,
    chosen: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.border
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = if (chosen) PlayerTheme.Content else PlayerTheme.Content.copy(alpha = OTHER_ALPHA),
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            modifier
                .onFocusChanged { if (it.isFocused) onFocused() }
                .height(TabHeight)
                .semantics { selected = chosen },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier =
                Modifier
                    .height(TabHeight)
                    .drawWithContent {
                        drawContent()
                        if (chosen && !focused) {
                            val line = UnderlineHeight.toPx()
                            val inset = 12.dp.toPx()
                            drawRect(
                                color = accent,
                                topLeft = Offset(inset, size.height - line),
                                size = Size(size.width - inset * 2, line),
                            )
                        }
                    }.padding(horizontal = 12.dp),
        ) {
            Text(text = tab.label, fontSize = PlayerTheme.CaptionSize, fontWeight = FontWeight.SemiBold, maxLines = 1)
            val faint = LocalContentColor.current.copy(alpha = DETAIL_ALPHA)
            tab.detail?.let { Text(text = it, color = faint, fontSize = PlayerTheme.CaptionSize, maxLines = 1) }
            if (tab.favorite) {
                Icon(
                    painter = painterResource(R.drawable.personal_ic_favorite_filled),
                    contentDescription = stringResource(R.string.add_favorite),
                    tint = faint,
                    modifier = Modifier.size(10.dp).testTag("tab_favorite"),
                )
            }
        }
    }
}

/**
 * How the contents of a tab change: the old ones leave away from the side the focus moved to, the new
 * ones come in from it, one card after the other. Only layers move: nothing is composed for a frame.
 *
 * @param direction 1 moving right, -1 moving left
 */
@Stable
class TabMotion internal constructor(
    private val direction: Int,
    private val rtl: Boolean,
) {
    private val end = Motion.NEW_ENTER_DELAY_MS + Motion.NEW_ENTER_MS + Motion.NEW_STAGGER_MS * MAX_STAGGERED

    /** Milliseconds since the change */
    internal val clock = Animatable(if (direction == 0) end.toFloat() else 0f)

    /** Whether the old contents are still to be drawn */
    val leaving: Boolean get() = clock.value < Motion.OLD_EXIT_MS

    /** Whether the new ones have started to show */
    val arrived: Boolean get() = clock.value >= Motion.NEW_ENTER_DELAY_MS

    /** For a new card, [position] is its place among the visible ones */
    fun enter(position: () -> Int): Modifier =
        Modifier.graphicsLayer {
            val delay = Motion.NEW_ENTER_DELAY_MS + position().coerceIn(0, MAX_STAGGERED) * Motion.NEW_STAGGER_MS
            val part = LinearOutSlowInEasing.transform(((clock.value - delay) / Motion.NEW_ENTER_MS).coerceIn(0f, 1f))
            alpha = part
            translationX = side() * Motion.EnterDistance.toPx() * (1 - part)
        }

    /** For the old contents */
    fun exit(): Modifier =
        Modifier.graphicsLayer {
            val part = FastOutSlowInEasing.transform((clock.value / Motion.OLD_EXIT_MS).coerceIn(0f, 1f))
            alpha = 1 - part
            translationX = -side() * Motion.ExitDistance.toPx() * part
        }

    private fun side() = if (rtl) -direction else direction

    internal suspend fun run() {
        clock.animateTo(end.toFloat(), tween((end - clock.value).toInt(), easing = LinearEasing))
    }
}

private const val MAX_STAGGERED = 6

private class Shown(
    var key: Any?,
    var order: Int,
)

/**
 * The motion for the contents of [key], at [order] among the tabs. A new change stops the previous
 * one: they never add up. Nothing moves the first time
 */
@Composable
fun rememberTabMotion(
    key: Any?,
    order: Int,
): TabMotion {
    val shown = remember { Shown(null, order) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val motion =
        remember(key, rtl) {
            val direction =
                if (shown.key == null || shown.key == key) {
                    0
                } else if (order < shown.order) {
                    -1
                } else {
                    1
                }
            shown.key = key
            shown.order = order
            TabMotion(direction, rtl)
        }
    LaunchedEffect(motion) { motion.run() }
    return motion
}
