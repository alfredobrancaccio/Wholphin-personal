package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

private val FieldHeight = 44.dp

/** One line to write, in place of the app's EditTextBox: the keyboard & what is written are handled as there */
@Composable
internal fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    valid: Boolean = true,
    icon: Painter? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val secret = keyboardOptions.keyboardType in setOf(KeyboardType.Password, KeyboardType.NumberPassword)
    val line =
        when {
            !valid -> MaterialTheme.colorScheme.error
            focused -> Color.White
            else -> Color.Transparent
        }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = LocalTextStyle.current.merge(TextStyle(color = PlayerTheme.Content, fontSize = AppText.Body)),
        cursorBrush = SolidColor(PlayerTheme.Content),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = interaction,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = modifier,
        decorationBox = { text ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(FieldHeight)
                        .background(PlayerTheme.ControlSurface, PlayerTheme.RowShape)
                        .border(RedesignTokens.FocusOutline, line, PlayerTheme.RowShape)
                        .padding(horizontal = 14.dp),
            ) {
                icon?.let { Icon(it, contentDescription = null, tint = PlayerTheme.ContentMuted, modifier = Modifier.size(20.dp)) }
                text()
            }
        },
    )
}
