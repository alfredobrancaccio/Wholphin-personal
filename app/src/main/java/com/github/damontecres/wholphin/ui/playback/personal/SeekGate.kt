package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.github.damontecres.wholphin.ui.playback.isSkipBack
import com.github.damontecres.wholphin.ui.playback.isSkipForward

/*
 * Wholphin-Personal: nothing seeks before the first frame of an item. See personal/docs/PLAYBACK_UI.md
 */

private val mediaSeekKeys =
    setOf(
        Key.MediaFastForward,
        Key.MediaRewind,
        Key.MediaSkipForward,
        Key.MediaSkipBackward,
        Key.MediaStepForward,
        Key.MediaStepBackward,
    )

/** The keys of the remote which only seek, wherever the focus is */
internal fun isMediaSeek(event: KeyEvent) = event.key in mediaSeekKeys

/** Every key which seeks while the controls are hidden */
internal fun isSeek(event: KeyEvent) = isSkipBack(event) || isSkipForward(event) || isMediaSeek(event)

/**
 * A press counts only if the video was on screen from when it began to when it ends: one which began
 * while loading, or somewhere else, is ignored until its release
 *
 * @param ready read at every key: the owner outlives the items
 */
internal class SeekGate(
    private val ready: () -> Boolean,
) {
    private val pressed = mutableSetOf<Key>()

    /** @return whether [event], of a key which seeks, has to be ignored */
    fun blocks(event: KeyEvent): Boolean {
        if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) pressed += event.key
        if (!ready()) pressed -= event.key
        val allowed = event.key in pressed
        if (event.type == KeyEventType.KeyUp) pressed -= event.key
        return !allowed
    }
}
