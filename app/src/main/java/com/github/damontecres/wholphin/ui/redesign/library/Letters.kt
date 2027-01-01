package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: the letters at the side of a library. The one of the focused title is
 * white, the others are faint: no color & nothing around them
 */

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.keyColors
import com.github.damontecres.wholphin.ui.tryRequestFocus

/** As much room as CardGrid gives them */
internal val LetterWidth = 18.dp
private val LetterHeight = 15.8.dp
private const val OTHERS_ALPHA = .42f
private const val PICKING_ALPHA = .8f

/** OK goes to the first title with that letter */
@Composable
internal fun Letters(
    letters: String,
    current: Char,
    onClick: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val index = letters.indexOf(current).coerceAtLeast(0)
    LaunchedEffect(index) {
        val visible = listState.layoutInfo.visibleItemsInfo
        if (visible.isNotEmpty() && visible.none { it.index == index }) listState.animateScrollToItem(index)
    }
    val requesters = remember(letters) { List(letters.length) { FocusRequester() } }
    var picking by remember { mutableStateOf(false) }
    LazyColumn(
        state = listState,
        modifier =
            modifier
                .width(LetterWidth)
                .onFocusChanged { picking = it.hasFocus }
                .focusProperties { onEnter = { requesters[index].tryRequestFocus() } }
                .testTag("letters"),
    ) {
        items(letters.length, key = { letters[it] }) { at ->
            val here = at == index
            Surface(
                onClick = { onClick(letters[at]) },
                shape = ClickableSurfaceDefaults.shape(PlayerTheme.SmallShape),
                colors = keyColors(),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                modifier =
                    Modifier
                        .width(LetterWidth)
                        .height(LetterHeight)
                        .focusRequester(requesters[at])
                        .testTag("letter_${letters[at]}"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Text(
                        text = letters[at].toString(),
                        color =
                            LocalContentColor.current.copy(
                                alpha =
                                    when {
                                        here -> 1f
                                        picking -> PICKING_ALPHA
                                        else -> OTHERS_ALPHA
                                    },
                            ),
                        fontSize = AppText.Note,
                        lineHeight = 15.sp,
                        fontWeight = if (here) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                    )
                }
            }
        }
    }
}
