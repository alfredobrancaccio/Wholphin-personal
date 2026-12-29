package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the last minute of the sleep timer, & the texts of what is left
 */

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.MainKeySurface

/** «23 min», or the seconds in the last minute */
@Composable
internal fun sleepTimeLeft(seconds: Long): String =
    if (seconds > 60) {
        stringResource(R.string.personal_sleep_minutes, (seconds / 60).toInt())
    } else {
        stringResource(R.string.personal_sleep_seconds, seconds.toInt())
    }

/** A key like the skip button: what is about to happen & the way to put it off */
@Composable
internal fun SleepTimerNotice(
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onMore,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors = playerButtonColors(MainKeySurface),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.height(PlayerTheme.CapsuleHeight).padding(horizontal = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.personal_sleep_warning),
                fontSize = AppText.Body,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.personal_sleep_more),
                fontSize = AppText.Body,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
