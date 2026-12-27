package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.github.damontecres.wholphin.ui.playback.personal.PlayerSpinner
import com.github.damontecres.wholphin.ui.tryRequestFocus

/**
 * What is seen from the launch to the first page: always the same ring in the middle of the screen, which
 * goes on turning from where it is when one of these replaces another
 *
 * @param showRing false for the first moments, for a start which is over at once
 */
@Composable
fun StartLoading(
    modifier: Modifier = Modifier,
    showRing: Boolean = true,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.tryRequestFocus() }
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .fillMaxSize()
                // Before the preferences are read, the neutral one
                .background(LocalPageColors.current.background)
                .focusRequester(focus)
                .focusable(),
    ) {
        if (showRing) PlayerSpinner()
    }
}
