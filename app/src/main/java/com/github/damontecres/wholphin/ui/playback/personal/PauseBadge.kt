package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the brief pause icon shown with the controls hidden, in place of upstream's PauseIndicator, with
 * the same timing. See personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.tv.material3.Icon
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.overlay.rememberPauseState
import com.github.damontecres.wholphin.ui.redesign.MainKeySurface
import kotlinx.coroutines.delay

private const val PAUSE_BADGE_IN_MS = 300
private const val PAUSE_BADGE_HOLD_MS = 350L

@Composable
internal fun PauseBadge(
    player: Player,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val state = rememberPauseState(player)
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(state.isPaused) {
        if (state.isPaused && enabled) visible = true
    }
    LaunchedEffect(enabled) {
        if (!enabled) visible = false
    }
    AnimatedVisibility(
        visible = visible && enabled,
        enter = fadeIn(tween(PAUSE_BADGE_IN_MS)),
        exit = fadeOut(spring(stiffness = Spring.StiffnessMediumLow)),
        modifier = modifier,
    ) {
        LaunchedEffect(Unit) {
            delay(PAUSE_BADGE_HOLD_MS)
            visible = false
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(72.dp)
                    .background(MainKeySurface, PlayerTheme.RowShape)
                    .testTag("pause_badge"),
        ) {
            Icon(
                painter = painterResource(R.drawable.baseline_pause_24),
                contentDescription = null,
                tint = PlayerTheme.Content,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}
