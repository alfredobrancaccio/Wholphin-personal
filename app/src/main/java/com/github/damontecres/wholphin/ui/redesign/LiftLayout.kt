package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.home.StoryToRow
import kotlinx.coroutines.flow.collectLatest

/** A row below the controls. [height] includes its title, cards and labels, see [mediaRowHeight] */
data class LiftRow(
    val key: String,
    val height: Dp,
    /**
     * The row shows other titles: with the focus on it the commands disappear and the story comes
     * down next to it. The commands stay reachable with up, which also brings them back
     */
    val hidesControls: Boolean = false,
    /** Rows built alike can share what they are made of */
    val contentType: Any = "media",
    /** With the focus on it nothing moves: it is already seen whole, with the commands above */
    val stays: Boolean = false,
    val content: @Composable () -> Unit,
)

/**
 * The structure shared by Home, movie, series and Discover: the story above, the controls,
 * then the rows. While a row has the focus it is lifted, always to the same height, and the story
 * becomes compact.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiftLayout(
    rows: List<LiftRow>,
    story: @Composable (lifted: Boolean, level: StoryLevel) -> Unit,
    controls: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    places: LiftPlaces = LiftPlaces.Default,
    backdrop: @Composable BoxScope.() -> Unit = {},
) {
    var inRows by remember { mutableStateOf(false) }
    // Kept while another page is open: back from a title the rows are where they were
    var entered by rememberSaveable { mutableStateOf(false) }
    var focusedRow by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    // Rows arrive one after the other, the cast after the chapters: the list would keep the row it
    // was showing and hide the new one above it. Until the focus has been in the rows the first one
    // is at the top, and later too while it is the one shown at rest
    val keys = rows.map { it.key }
    val shownKeys = remember { arrayOf(keys) }
    if (shownKeys[0] != keys) {
        shownKeys[0] = keys
        Snapshot.withoutReadObservation {
            val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            if (!inRows && (!entered || atTop)) listState.requestScrollToItem(0)
        }
    }
    val lifted = inRows && rows.firstOrNull { it.key == focusedRow }?.stays != true
    val controlsHidden = lifted && rows.firstOrNull { it.key == focusedRow }?.hidesControls == true
    val controlsAlpha =
        animateFloatAsState(
            if (controlsHidden) 0f else 1f,
            tween(RedesignTokens.FADE_MS),
            label = "controls_alpha",
        )
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        val tallest = rows.maxOfOrNull { it.height } ?: RedesignTokens.RowTitleHeight
        val metrics = liftMetrics(screenHeight, tallest, fontScale, places)
        // Read only while placing: the animation does not recompose nor measure anything
        val animatedTop =
            animateDpAsState(
                if (lifted) metrics.rowTop else places.firstRowTop,
                tween(RedesignTokens.MOVE_MS),
                label = "row_top",
            )
        // Controls and rows are always laid out lifted, then moved down
        val moveWithRows = Modifier.offset { IntOffset(0, (animatedTop.value - metrics.rowTop).roundToPx()) }
        val controlsTop = metrics.rowTop - places.controlsToRow
        // The story changes place at once, so it fades in while the rest slides
        var moved by remember { mutableStateOf(false) }
        val storyAlpha = remember(lifted, controlsHidden) { Animatable(if (moved) 0f else 1f) }
        LaunchedEffect(storyAlpha) {
            storyAlpha.animateTo(1f, tween(RedesignTokens.MOVE_MS))
        }
        val extents =
            rowExtents(
                rows.map { it.height },
                screenHeight,
                listOf(metrics.rowTop, places.firstRowTop),
            )

        backdrop()

        // At rest it grows up from the controls, compact it starts at a fixed height
        val storyToRow = if (places.lifted != null) StoryToRow else StoryGap
        val storyBottom =
            when {
                controlsHidden -> metrics.rowTop - storyToRow
                lifted -> controlsTop - StoryGap
                else -> places.controlsTop - places.storyGap
            }
        val storyTop =
            if (lifted) storyBottom - metrics.storyHeight else PlayerTheme.TopPadding
        Box(
            contentAlignment = Alignment.BottomStart,
            modifier =
                Modifier
                    .padding(top = storyTop)
                    .height(storyBottom - storyTop)
                    .fillMaxWidth()
                    .drawWithContent {
                        // Never under the controls while they are still on their way down
                        val below = if (controlsHidden) storyToRow else places.controlsToRow + StoryGap
                        val limit = animatedTop.value - below - storyTop
                        clipRect(top = -storyTop.toPx(), bottom = limit.toPx()) { this@drawWithContent.drawContent() }
                    }.padding(horizontal = LocalStartMargin.current)
                    .graphicsLayer { alpha = storyAlpha.value }
                    .testTag("story"),
        ) {
            CompositionLocalProvider(LocalCompactPlotLines provides metrics.plotLines) {
                story(lifted, if (lifted) metrics.story else StoryLevel.FULL)
            }
        }

        Box(
            Modifier
                .padding(top = controlsTop)
                .then(moveWithRows)
                .padding(horizontal = LocalStartMargin.current)
                // Coming back from the plot or a row finds the last used command
                .focusRestorer()
                .focusGroup()
                .graphicsLayer { alpha = controlsAlpha.value }
                .testTag(if (controlsHidden) "controls_hidden" else "controls"),
        ) {
            controls()
        }

        val defaultSpec = LocalBringIntoViewSpec.current
        // The focused row goes to the top. Not the focused card: it changes size, & the rows would
        // move up & down with it
        val currentKeys by rememberUpdatedState(keys)
        LaunchedEffect(listState) {
            snapshotFlow { if (inRows) currentKeys.indexOf(focusedRow) else -1 }.collectLatest { index ->
                if (index < 0) return@collectLatest
                val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                if (item == null) {
                    listState.animateScrollToItem(index)
                } else if (item.offset != 0) {
                    listState.animateScrollBy(
                        item.offset.toFloat(),
                        tween(RedesignTokens.MOVE_MS, easing = LinearOutSlowInEasing),
                    )
                }
            }
        }
        CompositionLocalProvider(LocalBringIntoViewSpec provides StayingSpec) {
            LazyColumn(
                state = listState,
                // Room to scroll the last row to the top
                contentPadding = PaddingValues(bottom = screenHeight),
                modifier =
                    Modifier
                        .padding(top = metrics.rowTop)
                        .then(moveWithRows)
                        .fillMaxSize()
                        .focusRestorer()
                        .onFocusChanged {
                            if (it.hasFocus) {
                                moved = true
                                entered = true
                            }
                            inRows = it.hasFocus
                        }.testTag("rows"),
            ) {
                itemsIndexed(rows, key = { _, row -> row.key }, contentType = { _, row -> row.contentType }) { index, row ->
                    Box(Modifier.height(extents[index]).testTag("lift_row_${row.key}")) {
                        // Rows scroll horizontally in the default way
                        CompositionLocalProvider(LocalBringIntoViewSpec provides defaultSpec) {
                            Box(
                                Modifier.onFocusChanged {
                                    if (it.hasFocus) {
                                        focusedRow = row.key
                                    }
                                },
                            ) {
                                row.content()
                            }
                        }
                    }
                }
            }
        }
    }
}
