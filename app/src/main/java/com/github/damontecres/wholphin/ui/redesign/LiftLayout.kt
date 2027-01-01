package com.github.damontecres.wholphin.ui.redesign

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.home.StoryToRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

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

/** How far what gives way to a [LiftPanel] goes up as it leaves */
private val PanelRise = 8.dp

/** The share of the change in which what was there leaves: the new comes only after */
private const val PANEL_LEAVES = .4f

/** What is left of the story & the commands at [progress] of the change */
internal fun underPanel(progress: Float): Float = (1f - progress / PANEL_LEAVES).coerceIn(0f, 1f)

/** How much of the panel is there */
internal fun overPanel(progress: Float): Float = ((progress - PANEL_LEAVES) / (1f - PANEL_LEAVES)).coerceIn(0f, 1f)

/**
 * What takes the place of the story & of the commands together, from the top of the screen to the rows
 *
 * @param on whether it has their place: they are then not read
 * @param progress from them (0) to it (1), read only while drawing
 */
class LiftPanel(
    val on: () -> Boolean,
    val progress: () -> Float,
    val top: Dp,
    val gap: Dp,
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
    /** For the page of a title: Back from a row goes back to how the page was when opened */
    start: PageStart? = null,
    panel: LiftPanel? = null,
) {
    var inRows by remember { mutableStateOf(false) }
    // Kept while another page is open: back from a title the rows are where they were
    var entered by rememberSaveable { mutableStateOf(false) }
    var focusedRow by remember { mutableStateOf<String?>(null) }
    val listState = rememberRowsListState()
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
    // The focused row goes to the top. Not the focused card: it changes size, & the rows would move up
    // & down with it
    val currentKeys by rememberUpdatedState(keys)
    val focusManager = LocalFocusManager.current
    val scroll =
        rememberPageScroll(
            state = listState,
            target = { if (inRows) currentKeys.indexOf(focusedRow) else -1 },
            step = { focusManager.moveFocus(if (it > 0) FocusDirection.Down else FocusDirection.Up) },
            placeAtOnce = false,
        )
    val fontScale = LocalDensity.current.fontScale
    // Back to the start: the rows are then built anew, so that each forgets where it was
    var rewound by rememberSaveable { mutableIntStateOf(0) }
    var rewinding by remember { mutableStateOf(false) }
    val rowLists = remember { RowLists() }
    val scope = rememberCoroutineScope()
    val rowSizes = remember { mutableListOf<Int>() }
    BackHandler(enabled = start != null && inRows && start.isOn()) {
        val page = start ?: return@BackHandler
        rewinding = true
        page.toStart()
        scope.launch {
            try {
                coroutineScope {
                    // All together, one movement: the page goes up & what is in sight goes back
                    launch {
                        val above =
                            rowSizes.take(listState.firstVisibleItemIndex).sum() +
                                listState.firstVisibleItemScrollOffset
                        listState.animateScrollBy(-above.toFloat(), tween(RedesignTokens.MOVE_MS))
                        listState.scrollToItem(0)
                    }
                    rowLists.lists.toList().forEach { launch { it.animateScrollToItem(0) } }
                    launch { page.rewind() }
                }
            } catch (ex: CancellationException) {
                // A list put elsewhere by something else: the page is still here
                currentCoroutineContext().ensureActive()
            } finally {
                rewound++
                rewinding = false
            }
        }
    }
    // Only for that moment no key moves the focus into rows which are still on their way
    val still =
        Modifier.onPreviewKeyEvent { rewinding && it.key != Key.Back }
    BoxWithConstraints(modifier.fillMaxSize().then(still)) {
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
        val density = LocalDensity.current
        SideEffect {
            rowSizes.clear()
            extents.forEach { rowSizes.add(with(density) { it.roundToPx() }) }
        }

        backdrop()

        val covered = panel?.on?.invoke() == true
        // Not read while the panel has their place. Going up they are only reached from the seasons
        val unread = if (covered) Modifier.clearAndSetSemantics {} else Modifier

        fun GraphicsLayerScope.leaving(alpha: Float) {
            val left = panel?.progress?.invoke()?.let(::underPanel) ?: 1f
            this.alpha = alpha * left
            translationY = -PanelRise.toPx() * (1f - left)
        }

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
                    .graphicsLayer { leaving(storyAlpha.value) }
                    .testTag("story")
                    .then(unread),
        ) {
            CompositionLocalProvider(LocalCompactPlotLines provides metrics.plotLines, LocalPageScroll provides scroll) {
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
                .graphicsLayer { leaving(controlsAlpha.value) }
                .testTag(if (controlsHidden) "controls_hidden" else "controls")
                .then(unread),
        ) {
            controls()
        }

        if (panel != null) {
            val there by remember(panel) { derivedStateOf { panel.on() || panel.progress() > 0f } }
            if (there) {
                Box(
                    Modifier
                        .padding(top = panel.top)
                        .height((places.firstRowTop - panel.gap - panel.top).coerceAtLeast(0.dp))
                        .fillMaxWidth()
                        // Never over a row which is on its way up
                        .drawWithContent {
                            val limit = animatedTop.value - panel.gap - panel.top
                            clipRect(bottom = limit.toPx()) { this@drawWithContent.drawContent() }
                        }.padding(horizontal = LocalStartMargin.current)
                        .graphicsLayer { alpha = overPanel(panel.progress()) }
                        .then(if (covered) Modifier else Modifier.clearAndSetSemantics {}),
                ) {
                    panel.content()
                }
            }
        }

        val defaultSpec = LocalBringIntoViewSpec.current
        CompositionLocalProvider(LocalBringIntoViewSpec provides StayingSpec, LocalPageScroll provides scroll) {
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
                        .then(scroll.keys)
                        .onFocusChanged {
                            if (it.hasFocus) {
                                moved = true
                                entered = true
                            }
                            inRows = it.hasFocus
                        }.testTag("rows"),
            ) {
                itemsIndexed(rows, key = { _, row -> row.key }, contentType = { _, row -> row.contentType }) { index, row ->
                    Box(Modifier.readyAgain().height(extents[index]).testTag("lift_row_${row.key}")) {
                        // Rows scroll horizontally in the default way
                        CompositionLocalProvider(
                            LocalBringIntoViewSpec provides defaultSpec,
                            LocalRowLists provides rowLists,
                        ) {
                            Box(
                                Modifier.readyAgain().onFocusChanged {
                                    if (it.hasFocus) {
                                        focusedRow = row.key
                                    }
                                },
                            ) {
                                key(rewound) { row.content() }
                            }
                        }
                    }
                }
            }
        }
    }
}
