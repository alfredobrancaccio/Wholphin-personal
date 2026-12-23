package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: skips an intro, the credits and the other media segments. See personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.skipStringRes
import org.jellyfin.sdk.model.api.MediaSegmentType

private const val SKIP_FOCUS_SCALE = 1.04f

/** A key of the player with a label. While focused, a still shadow keeps the white key apart from a bright picture */
@Composable
internal fun SkipButton(
    type: MediaSegmentType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors = playerButtonColors(PlayerTheme.ControlSurface),
        scale = ClickableSurfaceDefaults.scale(focusedScale = SKIP_FOCUS_SCALE),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow(Color.Black.copy(alpha = .5f), 8.dp)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.height(PlayerTheme.CapsuleHeight).padding(horizontal = 16.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.personal_ic_next),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(type.skipStringRes),
                fontSize = PlayerTheme.BodySize,
                maxLines = 1,
            )
        }
    }
}
