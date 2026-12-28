package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: the search field. The same rules as SearchEditTextBox & SearchPage:
 * the focus alone does not open the keyboard, OK does, and the keyboard closes after the search
 */

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LongKeySurface
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens

private val arrows =
    mapOf(
        Key.DirectionUp to FocusDirection.Up,
        Key.DirectionDown to FocusDirection.Down,
        Key.DirectionLeft to FocusDirection.Left,
        Key.DirectionRight to FocusDirection.Right,
    )

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }

    BackHandler(focused) {
        if (editing) {
            editing = false
            keyboard?.hide()
        } else {
            focusManager.moveFocus(FocusDirection.Next)
        }
    }

    val label = stringResource(R.string.search)
    BasicTextField(
        value = value,
        onValueChange = {
            editing = true
            onValueChange(it)
        },
        readOnly = !editing,
        singleLine = true,
        textStyle = TextStyle(color = PlayerTheme.Content, fontSize = AppText.Body),
        cursorBrush = SolidColor(if (editing) PlayerTheme.Content else Color.Transparent),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
        keyboardActions =
            KeyboardActions(
                onSearch = {
                    onSearch()
                    editing = false
                    // Some keyboards (e.g. Fire OS) do not dismiss themselves after the search action
                    keyboard?.hide()
                },
            ),
        modifier =
            modifier
                .onFocusChanged {
                    focused = it.isFocused
                    if (!it.isFocused) editing = false
                }.onPreviewKeyEvent {
                    // While not writing the arrows move the focus, not the cursor, with any device
                    val direction = arrows[it.key]
                    if (direction != null && !editing) {
                        if (it.type == KeyEventType.KeyDown) focusManager.moveFocus(direction)
                        return@onPreviewKeyEvent true
                    }
                    val activation = it.key == Key.DirectionCenter || it.key == Key.Enter
                    if (it.type == KeyEventType.KeyUp && activation && !editing) {
                        editing = true
                        keyboard?.show()
                        true
                    } else {
                        false
                    }
                }.semantics { contentDescription = label }
                .testTag("search_field"),
        decorationBox = { text ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(PlayerTheme.CapsuleHeight)
                        .background(LongKeySurface, PlayerTheme.RowShape)
                        .border(
                            RedesignTokens.FocusOutline,
                            if (focused) Color.White else Color.Transparent,
                            PlayerTheme.RowShape,
                        ).padding(horizontal = 14.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.personal_ic_search),
                    contentDescription = null,
                    tint = PlayerTheme.Content,
                    modifier = Modifier.size(20.dp),
                )
                text()
            }
        },
    )
}
