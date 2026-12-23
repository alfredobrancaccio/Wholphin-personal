package com.github.damontecres.wholphin.ui.playback.personal

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme

/** One control of the [ControlsCapsule] */
data class CapsuleControl(
    @param:DrawableRes val icon: Int,
    val label: String,
    val testTag: String,
    val modifier: Modifier,
    /** The feature is in use, such as subtitles being shown */
    val active: Boolean = false,
    /** Its panel is open */
    val open: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * The grouped controls: one translucent surface, as wide as the available controls, anchored to the right
 */
@Composable
fun ControlsCapsule(
    controls: List<CapsuleControl>,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier =
            modifier
                .height(PlayerTheme.CapsuleHeight)
                .background(PlayerTheme.ControlSurface, CircleShape)
                .padding(horizontal = 6.dp)
                .testTag("controls_capsule"),
    ) {
        controls.forEach { control ->
            var focused by remember { mutableStateOf(false) }
            Box(contentAlignment = Alignment.BottomCenter) {
                CircleButton(
                    iconRes = control.icon,
                    contentDescription = control.label,
                    onClick = control.onClick,
                    containerColor = if (control.open) PlayerTheme.Hairline else androidx.compose.ui.graphics.Color.Transparent,
                    modifier =
                        control.modifier
                            .onFocusChanged { focused = it.isFocused }
                            .testTag(control.testTag),
                )
                if (control.active && !focused) {
                    Box(
                        Modifier
                            .offset(y = (-2).dp)
                            .size(4.dp)
                            .background(MaterialTheme.colorScheme.border, CircleShape),
                    )
                }
                if (focused) {
                    // Below the capsule, in the bottom margin: nothing moves
                    FloatingLabel(control.label, Modifier.offset(y = 8.dp))
                }
            }
        }
    }
}
