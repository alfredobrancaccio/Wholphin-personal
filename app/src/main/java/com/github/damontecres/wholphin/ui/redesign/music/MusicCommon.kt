package com.github.damontecres.wholphin.ui.redesign.music

/*
 * Wholphin-Personal redesign: what the music pages share: song rows, the time of a track, the menus &
 * the focus which comes back to where it was
 */

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.components.ConfirmDeleteDialog
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.components.buildContextForMusic
import com.github.damontecres.wholphin.ui.enableMarquee
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.keyShaped
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.tryRequestFocus
import java.util.Locale
import kotlin.time.Duration

/** A track or an album, always as 3:41, or 1:02:09 */
internal fun trackTime(duration: Duration): String {
    val seconds = duration.inWholeSeconds.coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = seconds / 60 % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds % 60)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds % 60)
    }
}

/** Where the focus was on a page, to come back to it */
@Stable
internal class Place(
    private val saved: MutableState<String>,
    private val first: String,
) {
    private var entry by mutableStateOf(saved.value)
    private val target = FocusRequester()

    fun modifier(key: String): Modifier =
        (if (key == entry) Modifier.focusRequester(target) else Modifier)
            .onFocusChanged { if (it.hasFocus) saved.value = key }

    /** What had the focus may be gone: then the first command takes it */
    suspend fun take() {
        if (!requestFocusUntilTaken(frames = 60) { target }) {
            entry = first
            requestFocusUntilTaken { target }
        }
    }
}

@Composable
internal fun rememberPlace(
    first: String,
    start: String = first,
): Place {
    val saved = rememberSaveable { mutableStateOf(start) }
    val place = remember { Place(saved, first) }
    LaunchedEffect(place) { place.take() }
    return place
}

/** A page moves only as much as the focused element needs, leaving [margin] around it */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberNearSpec(margin: Dp): BringIntoViewSpec {
    val pixels = with(LocalDensity.current) { margin.toPx() }
    return remember(pixels) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float,
            ): Float =
                when {
                    offset < pixels -> offset - pixels
                    offset + size > containerSize - pixels -> minOf(offset - pixels, offset + size - containerSize + pixels)
                    else -> 0f
                }
        }
    }
}

/** Nothing at rest, white with the focus */
@Composable
internal fun rowColors(content: Color = PlayerTheme.Content) =
    ClickableSurfaceDefaults.colors(
        containerColor = Color.Transparent,
        contentColor = content,
        focusedContainerColor = PlayerTheme.FocusContainer,
        focusedContentColor = PlayerTheme.FocusContent,
        pressedContainerColor = PlayerTheme.FocusContainer,
        pressedContentColor = PlayerTheme.FocusContent,
    )

private class RowFocus {
    var row by mutableStateOf(false)
    var more by mutableStateOf(false)
}

/**
 * A song on its line. The dots of its menu are there only with the focus in the row, reached going
 * towards the end
 *
 * @param number its place in the album, null where places say nothing
 */
@Composable
internal fun SongRow(
    number: Int?,
    title: String,
    artist: String?,
    time: String?,
    playing: Boolean,
    queued: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "song",
) {
    val focus = remember { RowFocus() }
    val more = remember { FocusRequester() }
    val card = remember { FocusRequester() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val towardsEnd = if (rtl) Key.DirectionLeft else Key.DirectionRight
    val towardsStart = if (rtl) Key.DirectionRight else Key.DirectionLeft
    val height = if (artist != null) 44.dp else 33.dp
    Box(modifier.fillMaxWidth().padding(horizontal = 40.dp).height(height)) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
            colors = rowColors(),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            modifier =
                Modifier
                    .fillMaxSize()
                    .keyShaped()
                    .focusRequester(card)
                    .onFocusChanged { focus.row = it.isFocused }
                    // The dots are over the row: the system would not find them beside it
                    .onKeyEvent {
                        if (it.key == towardsEnd && it.type == KeyEventType.KeyDown) {
                            more.tryRequestFocus()
                            true
                        } else {
                            false
                        }
                    }.testTag(tag),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                number?.let {
                    Text(
                        text = "$it",
                        color = LocalContentColor.current.copy(alpha = .65f),
                        fontSize = AppText.Note,
                        textAlign = TextAlign.End,
                        modifier = Modifier.padding(end = 10.dp).widthIn(min = 18.dp),
                    )
                }
                Box(Modifier.width(30.dp)) {
                    val icon =
                        when {
                            playing -> R.drawable.personal_ic_now_playing
                            queued -> R.drawable.personal_ic_queue
                            else -> null
                        }
                    icon?.let {
                        Icon(
                            painter = painterResource(it),
                            contentDescription = stringResource(if (playing) R.string.now_playing else R.string.queue),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = AppText.Body,
                        lineHeight = AppText.Body * 1.25f,
                        fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        // As in the app: a long title scrolls while its row has the focus
                        modifier = Modifier.enableMarquee(focus.row),
                    )
                    artist?.let {
                        Text(
                            text = it,
                            color = LocalContentColor.current.copy(alpha = .65f),
                            fontSize = AppText.Note,
                            lineHeight = AppText.NoteLine,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = time.orEmpty(),
                    color = LocalContentColor.current.copy(alpha = .7f),
                    fontSize = AppText.Note,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 16.dp, end = 48.dp),
                )
            }
        }
        if (focus.row || focus.more) {
            Surface(
                onClick = onMore,
                shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
                // Over the white row it is dark; with the focus it is dark on white turned over
                colors =
                    ClickableSurfaceDefaults.colors(
                        containerColor = Color.Transparent,
                        contentColor = if (focus.row) PlayerTheme.FocusContent else PlayerTheme.Content,
                        focusedContainerColor = PlayerTheme.FocusContainer,
                        focusedContentColor = PlayerTheme.FocusContent,
                    ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        // Over the focused row, which the system draws above its neighbours
                        .zIndex(1f)
                        .padding(end = 8.dp)
                        .size(32.dp)
                        .keyShaped()
                        .focusRequester(more)
                        .onFocusChanged { focus.more = it.isFocused }
                        .onKeyEvent {
                            if (it.key == towardsStart && it.type == KeyEventType.KeyDown) {
                                card.tryRequestFocus()
                                true
                            } else {
                                false
                            }
                        }.testTag("${tag}_more"),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.personal_ic_more),
                        contentDescription = stringResource(R.string.more),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * The app's menu of a song, an album or an artist, beside what was pressed
 *
 * @param onPlot adds the whole story, for the title of an open page
 */
@Composable
internal fun MusicMenu(
    menu: ContextMenu.ForMusic,
    onDismiss: () -> Unit,
    onPlot: (() -> Unit)? = null,
) {
    val resources = LocalResources.current
    var confirmDelete by remember { mutableStateOf(false) }
    val items =
        remember(resources, menu) {
            val plot =
                onPlot?.let {
                    DialogItem(
                        resources.getString(R.string.personal_music_plot),
                        Icons.Default.Info,
                        dismissOnClick = true,
                        onClick = it,
                    )
                }
            listOfNotNull(plot) + buildContextForMusic(resources, menu, menu.actions) { confirmDelete = true }
        }
    CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
        DialogPopup(
            showDialog = true,
            title = menu.item.title.orEmpty(),
            dialogItems = items,
            onDismissRequest = onDismiss,
            dismissOnClick = false,
            waitToLoad = menu.fromLongClick,
        )
    }
    if (confirmDelete) {
        ConfirmDeleteDialog(
            itemTitle = menu.item.title.orEmpty(),
            onCancel = { confirmDelete = false },
            onConfirm = {
                menu.actions.onDeleteItem(menu.item)
                onDismiss()
            },
        )
    }
}
