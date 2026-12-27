package com.github.damontecres.wholphin.ui.redesign.dialogs

/*
 * Wholphin-Personal redesign: the look of the windows shared with the current screens. The windows
 * keep their content & actions, this only says which frame they draw
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.LocalMenuKey
import com.github.damontecres.wholphin.ui.redesign.OriginalLook
import com.github.damontecres.wholphin.ui.redesign.keepsMenuKey
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType

/** Whether windows, errors included, are drawn as the panels of the new interface */
val LocalPanelWindows = compositionLocalOf { false }

private val ownWindowTypes =
    setOf(
        BaseItemKind.MUSIC_ALBUM,
        BaseItemKind.MUSIC_ARTIST,
        BaseItemKind.AUDIO,
        BaseItemKind.PHOTO,
        BaseItemKind.PHOTO_ALBUM,
    )

private val ownWindowCollections = setOf(CollectionType.MUSIC, CollectionType.LIVETV, CollectionType.PHOTOS)

/** Music, live TV, photos & the player are not redesigned: their windows stay as they are */
fun Destination.keepsOwnWindows(): Boolean =
    when (this) {
        is Destination.Playback,
        is Destination.PlaybackList,
        is Destination.Slideshow,
        is Destination.Recordings,
        Destination.NowPlaying,
        -> true

        is Destination.MediaItem -> type in ownWindowTypes || collectionType in ownWindowCollections

        is Destination.FilteredCollection -> collectionType in ownWindowCollections

        else -> false
    }

/** The windows of the page at [destination] */
@Composable
fun PanelWindowsFor(
    destination: Destination,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalPanelWindows provides (LocalPanelWindows.current && !destination.keepsOwnWindows()),
        LocalMenuKey provides (LocalMenuKey.current && !destination.keepsMenuKey()),
    ) {
        // The player is the only one of them with the new letters
        if (destination.keepsOwnWindows() && destination !is Destination.Playback && destination !is Destination.PlaybackList) {
            OriginalLook(content)
        } else {
            content()
        }
    }
}

/** A part of the page which keeps the current windows */
@Composable
fun CurrentWindows(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPanelWindows provides false, content = content)
}

/**
 * Left goes one level up, as Back, when nothing is at the left of what has the focus. Holding it
 * moves the focus but never closes more than what it is on
 */
internal fun Modifier.leftGoesUp(
    focusManager: FocusManager,
    rtl: Boolean,
    onBack: () -> Unit,
): Modifier =
    onKeyEvent {
        val towardsStart = if (rtl) Key.DirectionRight else Key.DirectionLeft
        if (it.key.nativeKeyCode != towardsStart.nativeKeyCode) return@onKeyEvent false
        if (it.type == KeyEventType.KeyDown) {
            val moved = focusManager.moveFocus(if (rtl) FocusDirection.Right else FocusDirection.Left)
            if (!moved && it.nativeKeyEvent.repeatCount == 0) onBack()
        }
        true
    }
