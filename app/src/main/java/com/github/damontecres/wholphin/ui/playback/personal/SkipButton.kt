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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.MainKeySurface
import com.github.damontecres.wholphin.ui.skipStringRes
import org.jellyfin.sdk.model.api.MediaSegmentType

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
        colors = playerButtonColors(MainKeySurface),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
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
                fontSize = AppText.Body,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
