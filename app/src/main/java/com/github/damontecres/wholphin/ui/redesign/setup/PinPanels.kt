package com.github.damontecres.wholphin.ui.redesign.setup

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.playback.isEnterKey
import com.github.damontecres.wholphin.ui.playback.personal.LocalWholeTexts
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.preferences.PinFlowState
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LongKeySurface
import com.github.damontecres.wholphin.ui.redesign.dialogs.CenterPanel
import com.github.damontecres.wholphin.ui.setup.rememberPinCheck
import com.github.damontecres.wholphin.ui.tryRequestFocus

/** The sign of a PIN key: the arrows of the pad or a digit */
private fun pinSign(key: Key): String? =
    when (key) {
        Key.DirectionUp -> "U"
        Key.DirectionRight -> "R"
        Key.DirectionDown -> "D"
        Key.DirectionLeft -> "L"
        Key.Zero, Key.NumPad0 -> "0"
        Key.One, Key.NumPad1 -> "1"
        Key.Two, Key.NumPad2 -> "2"
        Key.Three, Key.NumPad3 -> "3"
        Key.Four, Key.NumPad4 -> "4"
        Key.Five, Key.NumPad5 -> "5"
        Key.Six, Key.NumPad6 -> "6"
        Key.Seven, Key.NumPad7 -> "7"
        Key.Eight, Key.NumPad8 -> "8"
        Key.Nine, Key.NumPad9 -> "9"
        else -> null
    }

/**
 * Takes the arrows & digits, so they write the PIN & move no focus. Both halves of a press are taken,
 * the sign is written on release, as today
 */
private fun pinKeys(
    event: KeyEvent,
    onSign: (String) -> Unit,
): Boolean {
    val sign = pinSign(event.key) ?: return false
    if (event.type == KeyEventType.KeyUp) onSign(sign)
    return true
}

private const val PIN_MIN = 4
private const val PIN_SHOWN = 12

/** The places to fill, always one more once the shortest PIN is written. How long the right one is, it does not say */
@Composable
private fun PinPlaces(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.padding(vertical = 8.dp),
    ) {
        repeat(maxOf(PIN_MIN, count + 1).coerceAtMost(PIN_SHOWN)) { place ->
            val color = if (place < count) PlayerTheme.Content else Color.Transparent
            Box(
                Modifier
                    .size(18.dp)
                    .background(color, CircleShape)
                    .border(2.dp, if (place < count) color else PlayerTheme.ContentMuted, CircleShape),
            )
        }
    }
}

/** What can be pressed: the arrows & the digits. Only a sentence, nothing here takes the focus */
@Composable
private fun PinHint() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        listOf(
            R.string.fa_arrow_left_long,
            R.string.fa_arrow_up_long,
            R.string.fa_arrow_right_long,
            R.string.fa_arrow_down_long,
        ).forEach {
            Text(text = stringResource(it), color = PlayerTheme.ContentMuted, fontSize = AppText.Body, fontFamily = FontAwesome)
        }
        Text(text = "0–9", color = PlayerTheme.ContentMuted, fontSize = AppText.Body)
    }
}

/** Whose PIN it is, then the arrows to press & a dot for each one pressed */
@Composable
private fun PinHead(
    title: String,
    name: String?,
    color: Color?,
    imageUrl: String?,
    count: Int,
) {
    if (name != null && color != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(72.dp).background(color, CircleShape),
        ) {
            ProfilePicture(name, imageUrl, initialSize = 30)
        }
        Text(
            text = name,
            color = PlayerTheme.Content,
            fontSize = AppText.Heading,
            maxLines = if (LocalWholeTexts.current) Int.MAX_VALUE else 1,
        )
    }
    Text(text = title, color = PlayerTheme.ContentMuted, fontSize = AppText.Body)
    PinPlaces(count, Modifier.testTag("pin_dots_$count"))
    PinHint()
}

/**
 * The PIN of a profile. OK signs in through the server instead, which removes the PIN; Back cancels
 */
@Composable
internal fun PinEntryPanel(
    name: String,
    color: Color,
    imageUrl: String?,
    onTextChange: (String) -> Boolean,
    onClickServerAuth: () -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    CenterPanel(onDismiss = onDismiss) {
        LaunchedEffect(Unit) { focus.tryRequestFocus() }
        PinHead(stringResource(R.string.enter_pin), name, color, imageUrl, input.length)
        Surface(
            onClick = onClickServerAuth,
            shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
            colors =
                ClickableSurfaceDefaults.colors(
                    containerColor = LongKeySurface,
                    contentColor = PlayerTheme.Content,
                    focusedContainerColor = PlayerTheme.FocusContainer,
                    focusedContentColor = PlayerTheme.FocusContent,
                    pressedContainerColor = PlayerTheme.FocusContainer,
                    pressedContentColor = PlayerTheme.FocusContent,
                ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            modifier =
                Modifier
                    .focusRequester(focus)
                    .testTag("pin_server_auth")
                    .onKeyEvent { event ->
                        pinKeys(event) { sign ->
                            if (onTextChange(input + sign)) input += sign
                        }
                    },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(text = stringResource(R.string.use_server_credentials), fontSize = AppText.Body)
                Text(
                    text = stringResource(R.string.will_remove_pin),
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                )
            }
        }
    }
}

/** One step of making, changing or removing a PIN: OK confirms what was pressed, where asked */
@Composable
private fun PinStep(
    title: String,
    name: String?,
    color: Color?,
    imageUrl: String?,
    onTextChange: (String) -> Boolean,
    onConfirm: ((String) -> Unit)?,
) {
    var input by remember { mutableStateOf("") }
    // OK counts only when both halves of the press were here
    var pressed by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.tryRequestFocus() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement =
            androidx.compose.foundation.layout.Arrangement
                .spacedBy(12.dp),
        modifier =
            Modifier
                .focusRequester(focus)
                .testTag("pin_step")
                .onKeyEvent { event ->
                    if (isEnterKey(event)) {
                        if (event.type == KeyEventType.KeyDown) {
                            pressed = true
                        } else if (pressed) {
                            pressed = false
                            onConfirm?.invoke(input)
                        }
                        true
                    } else {
                        pinKeys(event) { sign ->
                            if (onTextChange(input + sign)) input += sign
                        }
                    }
                }.focusable(),
    ) {
        PinHead(title, name, color, imageUrl, input.length)
        if (onConfirm != null) {
            Text(
                text = stringResource(R.string.press_enter_to_confirm),
                color = PlayerTheme.Content,
                fontSize = AppText.Body,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Removes the PIN when there is one, otherwise makes a new one by writing it twice */
@Composable
internal fun PinFlowPanel(
    currentPin: String?,
    onAddPin: (String) -> Unit,
    onRemovePin: () -> Unit,
    onDismiss: () -> Unit,
    name: String? = null,
    color: Color? = null,
    imageUrl: String? = null,
    userRowId: Int = 0,
) {
    val checkToRemove = rememberPinCheck(userRowId, currentPin, onRemovePin)
    val context = LocalContext.current
    val resources = LocalResources.current
    var step by remember {
        mutableStateOf(if (currentPin.isNullOrBlank()) PinFlowState.ENTER_PIN else PinFlowState.ENTER_PIN_TO_REMOVE)
    }
    var pending by remember { mutableStateOf("") }
    CenterPanel(onDismiss = onDismiss) {
        // Each step starts empty
        androidx.compose.runtime.key(step) {
            when (step) {
                PinFlowState.ENTER_PIN_TO_REMOVE -> {
                    PinStep(
                        title = stringResource(R.string.enter_pin),
                        name = name,
                        color = color,
                        imageUrl = imageUrl,
                        onTextChange = checkToRemove,
                        onConfirm = null,
                    )
                }

                PinFlowState.ENTER_PIN -> {
                    PinStep(
                        title = stringResource(R.string.enter_pin),
                        name = name,
                        color = color,
                        imageUrl = imageUrl,
                        onTextChange = { true },
                        onConfirm = {
                            if (it.length >= 4) {
                                pending = it
                                step = PinFlowState.CONFIRM_PIN
                            } else {
                                Toast.makeText(context, resources.getString(R.string.pin_too_short), Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                }

                PinFlowState.CONFIRM_PIN -> {
                    PinStep(
                        title = stringResource(R.string.confirm_pin),
                        name = name,
                        color = color,
                        imageUrl = imageUrl,
                        onTextChange = { true },
                        onConfirm = {
                            if (it == pending) {
                                onAddPin(pending)
                            } else {
                                Toast.makeText(context, resources.getString(R.string.incorrect), Toast.LENGTH_SHORT).show()
                                step = PinFlowState.ENTER_PIN
                            }
                        },
                    )
                }
            }
        }
    }
}
