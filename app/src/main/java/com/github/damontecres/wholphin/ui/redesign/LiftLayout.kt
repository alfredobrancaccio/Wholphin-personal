package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.util.ScrollToTopBringIntoViewSpec

/** A row below the controls. [height] includes its title, cards and labels, see [mediaRowHeight] */
data class LiftRow(
    val key: String,
    val height: Dp,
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
    backdrop: @Composable BoxScope.() -> Unit = {},
) {
    var lifted by remember { mutableStateOf(false) }
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        val tallest = rows.maxOfOrNull { it.height } ?: RedesignTokens.RowTitleHeight
        val metrics = liftMetrics(screenHeight, tallest, fontScale)
        val rowTop by animateDpAsState(
            if (lifted) metrics.rowTop else RedesignTokens.FirstRowTop,
            tween(RedesignTokens.MOVE_MS),
            label = "row_top",
        )
        val controlsTop = rowTop - ControlsToRow
        val extents =
            rowExtents(
                rows.map { it.height },
                screenHeight,
                listOf(metrics.rowTop, RedesignTokens.FirstRowTop),
            )

        backdrop()

        Box(
            contentAlignment = Alignment.BottomStart,
            modifier =
                Modifier
                    .padding(top = PlayerTheme.TopPadding)
                    .height(controlsTop - StoryGap - PlayerTheme.TopPadding)
                    .fillMaxWidth()
                    .padding(horizontal = PlayerTheme.ScreenPadding)
                    .testTag("story"),
        ) {
            story(lifted, if (lifted) metrics.story else StoryLevel.FULL)
        }

        Box(
            Modifier
                .offset(y = controlsTop)
                .padding(horizontal = PlayerTheme.ScreenPadding)
                // Coming back from the plot or a row finds the last used command
                .focusRestorer()
                .focusGroup()
                .testTag("controls"),
        ) {
            controls()
        }

        val defaultSpec = LocalBringIntoViewSpec.current
        val titlePx = with(LocalDensity.current) { RedesignTokens.RowTitleHeight.toPx() }
        CompositionLocalProvider(
            LocalBringIntoViewSpec provides ScrollToTopBringIntoViewSpec(titlePx),
        ) {
            LazyColumn(
                // Room to scroll the last row to the top
                contentPadding = PaddingValues(bottom = screenHeight),
                modifier =
                    Modifier
                        .padding(top = rowTop.coerceAtLeast(PlayerTheme.TopPadding))
                        .fillMaxSize()
                        .focusRestorer()
                        .onFocusChanged { lifted = it.hasFocus }
                        .testTag("rows"),
            ) {
                itemsIndexed(rows, key = { _, row -> row.key }) { index, row ->
                    Box(Modifier.height(extents[index])) {
                        // Rows scroll horizontally in the default way
                        CompositionLocalProvider(LocalBringIntoViewSpec provides defaultSpec) {
                            row.content()
                        }
                    }
                }
            }
        }
    }
}
