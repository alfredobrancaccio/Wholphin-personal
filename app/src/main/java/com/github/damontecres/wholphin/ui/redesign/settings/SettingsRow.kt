package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: one line of a settings page. Title, today's description below it, and
 * what the line holds or does at the end. White when focused
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText

private val RowMinHeight = 38.dp
private val ValueMaxWidth = 220.dp

/** The text under a title or at the end of a line, quieter than the title on either background */
@Composable
internal fun quietColor(): Color = LocalContentColor.current.copy(alpha = .65f)

@Composable
internal fun SettingRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    onLongClick: (() -> Unit)? = null,
    /** The value is chosen in a panel: the key towards the end opens it too, as if it were beside */
    opensPanel: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val towardsEnd = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            modifier
                .then(
                    if (opensPanel) {
                        Modifier.onKeyEvent {
                            if (it.key != towardsEnd) return@onKeyEvent false
                            // Not while held from the sections
                            if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) onClick()
                            true
                        }
                    } else {
                        Modifier
                    },
                ).fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = RowMinHeight)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(text = title, fontSize = AppText.Body)
                if (!description.isNullOrBlank()) {
                    Text(text = description, color = quietColor(), fontSize = AppText.Note)
                }
            }
            trailing?.invoke(this)
        }
    }
}

@Composable
internal fun RowValue(value: String) {
    Text(
        text = value,
        color = quietColor(),
        fontSize = AppText.Note,
        textAlign = TextAlign.End,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = ValueMaxWidth),
    )
}

/** The line opens another page */
@Composable
internal fun RowArrow() {
    Icon(
        painter = painterResource(R.drawable.personal_ic_chevron),
        contentDescription = null,
        modifier = Modifier.size(16.dp),
    )
}

/** Only what it looks like: the whole line is the control */
@Composable
internal fun RowSwitch(checked: Boolean) {
    val accent = MaterialTheme.colorScheme.border
    val light = accent.luminance() > .7f
    val track =
        when {
            !checked -> LocalContentColor.current.copy(alpha = .25f)

            // Such an accent would vanish in the white of the focused line: grey reads on both
            light -> Color.Gray

            else -> accent
        }
    val thumb = Color.White
    Box(
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        modifier =
            Modifier
                .semantics { toggleableState = ToggleableState(checked) }
                .width(32.dp)
                .height(18.dp)
                .background(track, CircleShape)
                .padding(3.dp),
    ) {
        Box(Modifier.size(12.dp).background(thumb, CircleShape))
    }
}
