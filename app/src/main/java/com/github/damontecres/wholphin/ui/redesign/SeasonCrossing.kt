package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: from the last episode of a season to the next season, and from the first
 * one to the previous season
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.ui.tryRequestFocus

/** The season one is going to, and which end of it */
internal data class Crossing(
    val season: Int,
    val toLast: Boolean,
) {
    fun episode(count: Int) = if (toLast) (count - 1).coerceAtLeast(0) else 0
}

/**
 * The focus passes a season's end only with a new press: a held key stops there. Until the episodes of
 * the new season have the focus it waits on [holder], which is not seen: nothing of the page moves
 */
@Stable
class SeasonCrossing {
    internal var pending by mutableStateOf<Crossing?>(null)

    /** Whether the focus is waiting */
    internal var holding = false

    /** The name of the chosen season, for a season with no episodes */
    internal val name = FocusRequester()
    internal val holder = FocusRequester()

    /** The key which has crossed: its repeats do nothing */
    private var crossed: Key? = null

    /** For what is around the episodes: it comes before their row */
    @Composable
    internal fun keys(
        state: SeriesPageState,
        memory: FocusMemory,
        onSeason: (Int) -> Unit,
    ): Modifier {
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        return Modifier.onPreviewKeyEvent {
            val arrow = it.key == Key.DirectionLeft || it.key == Key.DirectionRight
            val down = it.type == KeyEventType.KeyDown
            val repeat = down && it.nativeKeyEvent.repeatCount > 0
            if (down && !repeat) crossed = null
            when {
                // Nothing else is done while waiting, only going up or down
                pending != null -> {
                    arrow || it.key == Key.Menu || it.key == Key.DirectionCenter
                }

                repeat && it.key == crossed -> {
                    true
                }

                // On the first place of a season still loading, backwards would open the main menu
                arrow && down && state.episodesLoading && state.season > 0 && memory.focused == "episode:0" &&
                    (it.key == Key.DirectionRight) == rtl -> {
                    true
                }

                !arrow || !down || repeat -> {
                    false
                }

                else -> {
                    val forward = (it.key == Key.DirectionRight) != rtl
                    val episode = memory.focused.removePrefix("episode:").toIntOrNull()
                    val season = state.season + if (forward) 1 else -1
                    val atEnd =
                        !state.episodesLoading &&
                            episode != null &&
                            episode == if (forward) state.episodes.lastIndex else 0
                    if (atEnd && season in 0 until state.seasons.size) {
                        crossed = it.key
                        pending = Crossing(season, toLast = !forward)
                        holder.tryRequestFocus()
                        onSeason(season)
                        true
                    } else {
                        false
                    }
                }
            }
        }
    }

    /** Where the focus waits */
    @Composable
    internal fun Holder() {
        Box(
            Modifier
                .size(1.dp)
                .focusRequester(holder)
                .onFocusChanged { holding = it.isFocused }
                .focusProperties { canFocus = pending != null }
                // ☰ does not open the main menu while waiting
                .keepsMenuKeyForItsMenu()
                .focusable(),
        )
    }
}

/** The name at [index] comes in sight, if it is not: as if it had the focus */
internal suspend fun LazyListState.reveal(index: Int) {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index }
    val inSight =
        item != null && item.offset >= 0 && item.offset + item.size <= info.viewportEndOffset - info.afterContentPadding
    if (!inSight) animateScrollToItem((index - 1).coerceAtLeast(0))
}
