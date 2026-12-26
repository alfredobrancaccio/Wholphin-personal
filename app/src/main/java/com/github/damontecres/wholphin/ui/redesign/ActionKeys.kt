package com.github.damontecres.wholphin.ui.redesign

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import com.github.damontecres.wholphin.ui.playback.personal.FloatingLabel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

/** One key of [ActionKeys]. Only the available actions are listed, there is no disabled state */
data class ActionKey(
    @param:DrawableRes val icon: Int,
    /** Shown below the key while focused, and read by accessibility services */
    val label: String,
    val testTag: String,
    val modifier: Modifier = Modifier,
    /** The feature is in use: the key is filled with the accent */
    val active: Boolean = false,
    /** Replaces [icon] while [active], only for icons which have a filled shape such as the heart */
    @param:DrawableRes val activeIcon: Int? = null,
    /** Its panel is open */
    val open: Boolean = false,
    /** Read by accessibility services in place of the name, when that does not say what OK does */
    val description: String? = null,
    val onClick: () -> Unit,
)

private const val ALMOST_WHITE = .75f
private const val ALMOST_WHITE_FILL = .28f

private fun contrast(
    a: Color,
    b: Color,
): Float {
    val x = a.luminance() + .05f
    val y = b.luminance() + .05f
    return if (x > y) x / y else y / x
}

/** Background and icon color of an active key without focus */
fun activeKeyColors(accent: Color): Pair<Color, Color> {
    val fill = accent.copy(alpha = 1f)
    // A filled almost white key would look like the focused one
    if (fill.luminance() > ALMOST_WHITE) return Color.White.copy(alpha = ALMOST_WHITE_FILL) to PlayerTheme.Content
    val content =
        if (contrast(PlayerTheme.Content, fill) >= contrast(PlayerTheme.FocusContent, fill)) {
            PlayerTheme.Content
        } else {
            PlayerTheme.FocusContent
        }
    return fill to content
}

/** Separate square keys for the secondary actions, the focused one shows its label below */
@Composable
fun ActionKeys(
    keys: List<ActionKey>,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(RedesignTokens.KeyGap),
        modifier = modifier.testTag("action_keys"),
    ) {
        keys.forEach { ActionKeyButton(it) }
    }
}

/** A single key, for places which lay them out on their own */
@Composable
fun ActionKeyButton(
    key: ActionKey,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val active = activeKeyColors(MaterialTheme.colorScheme.border)
    val container =
        when {
            key.active -> active.first
            key.open -> PlayerTheme.Hairline.compositeOver(PlayerTheme.ControlSurface)
            else -> PlayerTheme.ControlSurface
        }
    Box(contentAlignment = Alignment.BottomCenter, modifier = modifier) {
        Surface(
            onClick = key.onClick,
            shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
            colors =
                ClickableSurfaceDefaults.colors(
                    containerColor = container,
                    contentColor = if (key.active) active.second else PlayerTheme.Content,
                    focusedContainerColor = PlayerTheme.FocusContainer,
                    focusedContentColor = PlayerTheme.FocusContent,
                    pressedContainerColor = PlayerTheme.FocusContainer,
                    pressedContentColor = PlayerTheme.FocusContent,
                ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = RedesignTokens.FOCUS_SCALE),
            modifier =
                key.modifier
                    .size(RedesignTokens.KeyWidth, PlayerTheme.CapsuleHeight)
                    .onFocusChanged { focused = it.isFocused }
                    .testTag(key.testTag),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(RedesignTokens.KeyWidth, PlayerTheme.CapsuleHeight)) {
                Icon(
                    painter = painterResource(key.activeIcon?.takeIf { key.active } ?: key.icon),
                    contentDescription = key.label,
                    modifier = Modifier.size(RedesignTokens.KeyIconSize),
                )
            }
        }
        if (focused) {
            // Outside of the key's bounds: nothing moves
            FloatingLabel(key.label, Modifier.offset(y = 4.dp))
        }
    }
}
