package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: the panels of the settings, at the end of the screen like the
 * libraries' ones. Each is a window of its own: Back or left go one level up & the focus is where it
 * was on the page under it
 */

import android.view.Gravity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.components.EditTextBox
import com.github.damontecres.wholphin.ui.playback.personal.LocalWholeTexts
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.preferences.StringInput
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.FormField
import com.github.damontecres.wholphin.ui.redesign.LongKeySurface
import com.github.damontecres.wholphin.ui.redesign.dialogs.ConfirmPanel
import com.github.damontecres.wholphin.ui.tryRequestFocus

/** Whether the page has a preview of its settings, which the panels then leave lit */
internal val LocalPreviewInPage = compositionLocalOf { false }

internal val SidePanelWidth = 340.dp

/** For few words, to see more of the page */
private val NarrowPanelWidth = 240.dp

/** For options which explain themselves in a line below */
internal val WidePanelWidth = 420.dp
private val PanelTop = 72.dp

/**
 * @param onBack one level up, also asked by left unless [leftIsBack] says no
 * @param pageLit the page is not darkened: what is chosen is seen on it
 * @param wholeTexts no text is cut, as in all the settings
 */
@Composable
internal fun SidePanel(
    title: String,
    onBack: () -> Unit,
    width: Dp = SidePanelWidth,
    leftIsBack: Boolean = true,
    pageLit: Boolean = false,
    wholeTexts: Boolean = true,
    content: @Composable () -> Unit,
) {
    val left = LocalLeftPress.current
    val lit = LocalPreviewInPage.current || pageLit
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        window?.setGravity(Gravity.END)
        if (lit) SideEffect { window?.setDimAmount(0f) }
        val towardsStart =
            if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
        Box(
            contentAlignment = Alignment.TopEnd,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = PanelTop, end = PlayerTheme.ScreenPadding, bottom = 24.dp),
        ) {
            CompositionLocalProvider(LocalWholeTexts provides wholeTexts) {
                PlayerPanel(
                    title = title,
                    width = width,
                    onBack = onBack,
                    modifier =
                        Modifier.onPreviewKeyEvent {
                            if (!leftIsBack || it.key != towardsStart) return@onPreviewKeyEvent false
                            if (!left.isSpent(it) && it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) {
                                left.use()
                                onBack()
                            }
                            true
                        },
                    content = content,
                )
            }
        }
    }
}

/** One choice: OK takes it & closes, or with [tryOut] stays to take another */
@Composable
internal fun ChoicePanel(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    subtitles: List<String?> = emptyList(),
    images: List<(@Composable () -> Unit)?> = emptyList(),
    tryOut: Boolean = false,
) {
    SidePanel(
        title = title,
        onBack = onDismiss,
        width =
            when {
                tryOut -> NarrowPanelWidth
                subtitles.any { !it.isNullOrBlank() } -> WidePanelWidth
                else -> SidePanelWidth
            },
        pageLit = tryOut,
    ) {
        PanelList(
            rows =
                options.mapIndexed { index, option ->
                    PanelRow(
                        title = option,
                        secondary = subtitles.getOrNull(index)?.takeIf { it.isNotBlank() },
                        selected = index == selected,
                        image = images.getOrNull(index),
                        onClick = {
                            onSelect(index)
                            if (!tryOut) onDismiss()
                        },
                    )
                },
            initialIndex = selected.coerceAtLeast(0),
        )
    }
}

/** Several choices: each OK turns one on or off at once, as today */
@Composable
internal fun MultiChoicePanel(
    title: String,
    options: List<String>,
    checked: List<Boolean>,
    onToggle: (Int) -> Unit,
    onDismiss: () -> Unit,
    subtitles: List<String?> = emptyList(),
) {
    SidePanel(
        title = title,
        onBack = onDismiss,
        width = if (subtitles.any { !it.isNullOrBlank() }) WidePanelWidth else SidePanelWidth,
    ) {
        PanelList(
            rows =
                options.mapIndexed { index, option ->
                    PanelRow(
                        title = option,
                        secondary = subtitles.getOrNull(index),
                        checked = checked.getOrElse(index) { false },
                        onClick = { onToggle(index) },
                    )
                },
            initialIndex = 0,
        )
    }
}

/** A key of a panel, such as Save */
@Composable
internal fun PanelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = LongKeySurface,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = PlayerTheme.ContentMuted,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier,
    ) {
        Text(
            text = text,
            fontSize = AppText.Body,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )
    }
}

/**
 * A text to write & save. Where today leaving with changes asks first, it still does; Cancel does not
 * ask, as today
 */
@Composable
internal fun TextPanel(
    input: StringInput,
    onDismiss: () -> Unit,
) {
    // A long text, such as mpv.conf, needs the field which keeps its lines
    val lines = rememberTextFieldState(input.value ?: "")
    var line by remember { mutableStateOf(input.value ?: "") }
    val text = { if (input.maxLines > 1) lines.text.toString() else line }
    var confirmDiscard by remember { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    LaunchedEffect(Unit) { field.tryRequestFocus() }
    SidePanel(
        title = input.title,
        width = WidePanelWidth,
        // Left moves the caret in the field
        leftIsBack = false,
        onBack = {
            if (input.confirmDiscard && text() != (input.value ?: "")) confirmDiscard = true else onDismiss()
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
            if (input.maxLines > 1) {
                EditTextBox(
                    state = lines,
                    keyboardOptions = input.keyboardOptions,
                    onKeyboardAction = { input.onSubmit(text()) },
                    leadingIcon = null,
                    isInputValid = { true },
                    maxLines = input.maxLines,
                    modifier = Modifier.fillMaxWidth().focusRequester(field),
                )
            } else {
                FormField(
                    value = line,
                    onValueChange = { line = it },
                    keyboardOptions = input.keyboardOptions,
                    keyboardActions = KeyboardActions(onDone = { input.onSubmit(text()) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(field),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PanelButton(stringResource(R.string.cancel), onDismiss)
                PanelButton(stringResource(R.string.save), { input.onSubmit(text()) })
            }
        }
    }
    if (confirmDiscard) {
        ConfirmPanel(
            title = stringResource(R.string.discard_change),
            body = null,
            onCancel = { confirmDiscard = false },
            onConfirm = {
                confirmDiscard = false
                onDismiss()
            },
        )
    }
}
