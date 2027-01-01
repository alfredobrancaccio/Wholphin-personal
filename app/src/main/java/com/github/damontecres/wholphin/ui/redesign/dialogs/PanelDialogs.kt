package com.github.damontecres.wholphin.ui.redesign.dialogs

/*
 * Wholphin-Personal redesign: the frames of the shared windows. A list of entries, a scrolling text
 * & a plain window. Their content is the current one
 */

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogItemDivider
import com.github.damontecres.wholphin.ui.components.DialogItemEntry
import com.github.damontecres.wholphin.ui.playback.isDown
import com.github.damontecres.wholphin.ui.playback.isUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.MenuBeside
import com.github.damontecres.wholphin.ui.redesign.menuKey
import com.github.damontecres.wholphin.ui.redesign.menuWidth
import com.github.damontecres.wholphin.ui.redesign.pressedElement
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.ExceptionHandler
import kotlinx.coroutines.launch

private val ListWidth = 380.dp

private val selectKeys =
    setOf(Key.DirectionCenter.nativeKeyCode, Key.Enter.nativeKeyCode, Key.NumPadEnter.nativeKeyCode)

/**
 * Drawn with its curve & never clipped to it, a clip has jagged edges on Android 7: what is inside
 * keeps away from the corners by its own padding
 */
@Composable
private fun Modifier.panelFrame(): Modifier = background(LocalPageColors.current.panel, PlayerTheme.PanelShape)

/**
 * The entries of a list window, at the end of the screen
 *
 * @param fromLongClick opened by holding OK: what is still being held must not act on an entry
 */
@Composable
fun PanelItemsDialog(
    title: String,
    items: List<DialogItemEntry>,
    onDismiss: () -> Unit,
    dismissOnClick: Boolean,
    fromLongClick: Boolean,
) {
    val view = LocalView.current
    // What the menu of a title opens takes its place, beside the title. Any other list is at the end
    val beside = LocalContextMenuAsPanel.current
    val pressed = remember { if (beside) view.pressedElement() else null }
    val listWidth = if (pressed != null) menuWidth(title, items) else ListWidth
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = pressed == null),
    ) {
        var armed by remember { mutableStateOf(!fromLongClick) }
        val focusManager = LocalFocusManager.current
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val list = @Composable {
            Column(
                modifier =
                    Modifier
                        .width(listWidth)
                        .panelFrame()
                        // ☰ closes the menu of an element, not a list a key has opened
                        .menuKey(onClose = onDismiss.takeIf { fromLongClick })
                        .onPreviewKeyEvent {
                            if (it.key.nativeKeyCode !in selectKeys) return@onPreviewKeyEvent false
                            if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) armed = true
                            !armed
                        }.backGoesUp(onDismiss)
                        .leftGoesUp(focusManager, rtl, onDismiss)
                        .focusGroup()
                        .padding(8.dp)
                        .testTag("panel_list"),
            ) {
                Text(
                    text = title,
                    color = PlayerTheme.Content,
                    fontSize = AppText.Body,
                    lineHeight = AppText.BodyLine,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
                PanelEntries(
                    items = items,
                    takeFocus = true,
                    onClick = { item ->
                        if (dismissOnClick || item.dismissOnClick) onDismiss()
                        item.onClick()
                    },
                )
            }
        }
        if (pressed != null) {
            MenuBeside(pressed, listWidth, overTexts = !fromLongClick, list)
        } else {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier.fillMaxSize().padding(PlayerTheme.ScreenPadding, PlayerTheme.TopPadding),
            ) { list() }
        }
    }
}

/**
 * Entries with the content they already have, as rows of a panel. The list wraps at its ends
 *
 * @param takeFocus whether the selected entry, or the first one, gets the focus when shown
 */
@Composable
fun PanelEntries(
    items: List<DialogItemEntry>,
    onClick: (DialogItem) -> Unit,
    modifier: Modifier = Modifier,
    takeFocus: Boolean = false,
) {
    val entries = items.withIndex().filter { (_, it) -> it is DialogItem && it.enabled }
    val first = entries.firstOrNull()?.index ?: 0
    val last = entries.lastOrNull()?.index ?: 0
    val start = entries.firstOrNull { (it.value as DialogItem).selected }?.index ?: first
    val state = rememberLazyListState((start - 1).coerceAtLeast(0))
    val requesters = remember(items.size) { List(items.size) { FocusRequester() } }
    var focusRequested by remember { mutableStateOf(!takeFocus) }
    val scope = rememberCoroutineScope()

    fun jumpTo(index: Int) {
        scope.launch(ExceptionHandler()) {
            state.scrollToItem(index)
            requesters[index].tryRequestFocus()
        }
    }
    LazyColumn(
        state = state,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(2.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        itemsIndexed(items) { index, item ->
            when (item) {
                DialogItemDivider -> {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .height(1.dp)
                            .background(PlayerTheme.Hairline),
                    )
                }

                is DialogItem -> {
                    PanelEntry(
                        item = item,
                        onClick = { onClick(item) },
                        modifier =
                            Modifier
                                .focusRequester(requesters[index])
                                .onGloballyPositioned {
                                    if (index == start && !focusRequested) {
                                        focusRequested = requesters[index].tryRequestFocus()
                                    }
                                }.onPreviewKeyEvent {
                                    if (it.type != KeyEventType.KeyDown || first == last) {
                                        false
                                    } else if (index == first && isUp(it)) {
                                        jumpTo(last)
                                        true
                                    } else if (index == last && isDown(it)) {
                                        jumpTo(first)
                                        true
                                    } else {
                                        false
                                    }
                                },
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelEntry(
    item: DialogItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val body = LocalTextStyle.current.copy(fontSize = AppText.Body, lineHeight = AppText.BodyLine)
    val note = LocalTextStyle.current.copy(fontSize = AppText.Note, lineHeight = AppText.NoteLine)
    Surface(
        onClick = onClick,
        enabled = item.enabled,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = PlayerTheme.Content.copy(alpha = .35f),
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier.fillMaxWidth().semantics { selected = item.selected },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).heightIn(min = 24.dp),
        ) {
            item.leadingContent?.let {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { it() }
            }
            Column(Modifier.weight(1f)) {
                CompositionLocalProvider(
                    LocalTextStyle provides note,
                ) { item.overlineContent?.invoke() }
                CompositionLocalProvider(
                    LocalTextStyle provides body,
                ) { item.headlineContent() }
                CompositionLocalProvider(
                    LocalTextStyle provides note,
                    LocalContentColor provides LocalContentColor.current.copy(alpha = .65f),
                ) { item.supportingContent?.invoke() }
            }
            item.trailingContent?.let {
                CompositionLocalProvider(
                    LocalTextStyle provides note,
                    LocalContentColor provides LocalContentColor.current.copy(alpha = .65f),
                ) { it() }
            }
        }
    }
}

/** What is written in the shared windows takes its size from the theme: here it is the new one's */
@Composable
private fun WindowText(content: @Composable () -> Unit) {
    val old = MaterialTheme.typography

    fun TextStyle.of(
        size: TextUnit,
        line: TextUnit,
        weight: FontWeight? = null,
    ) = copy(fontSize = size, lineHeight = line, letterSpacing = 0.sp, fontWeight = weight ?: fontWeight)
    val heading = AppText.Heading * 1.3f
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography =
            old.copy(
                headlineLarge = old.headlineLarge.of(AppText.TitleSmall, AppText.TitleSmall * 1.2f, FontWeight.SemiBold),
                headlineMedium = old.headlineMedium.of(AppText.Heading, heading, FontWeight.SemiBold),
                headlineSmall = old.headlineSmall.of(AppText.Heading, heading, FontWeight.SemiBold),
                titleLarge = old.titleLarge.of(AppText.Heading, heading, FontWeight.SemiBold),
                titleMedium = old.titleMedium.of(AppText.Body, AppText.BodyLine, FontWeight.Medium),
                titleSmall = old.titleSmall.of(AppText.Note, AppText.NoteLine),
                bodyLarge = old.bodyLarge.of(AppText.Body, AppText.BodyLine),
                bodyMedium = old.bodyMedium.of(AppText.Body, AppText.BodyLine),
                bodySmall = old.bodySmall.of(AppText.Note, AppText.NoteLine),
                labelLarge = old.labelLarge.of(AppText.Note, AppText.NoteLine),
                labelMedium = old.labelMedium.of(AppText.Note, AppText.NoteLine),
                labelSmall = old.labelSmall.of(AppText.Note, AppText.NoteLine),
            ),
    ) { CompositionLocalProvider(LocalContentColor provides PlayerTheme.Content, content = content) }
}

/** A long text in the middle of the screen, up & down scroll it */
@Composable
fun PanelScrollableDialog(
    onDismiss: () -> Unit,
    width: Dp,
    maxHeight: Dp,
    itemSpacing: Dp,
    content: LazyListScope.() -> Unit,
) {
    val columnState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.tryRequestFocus() }
        val focusManager = LocalFocusManager.current
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        WindowText {
            LazyColumn(
                state = columnState,
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                content = content,
                modifier =
                    Modifier
                        .width(width)
                        .heightIn(max = maxHeight)
                        .panelFrame()
                        .backGoesUp(onDismiss)
                        .leftGoesUp(focusManager, rtl, onDismiss)
                        .focusRequester(focus)
                        .onKeyEvent {
                            val amount =
                                when (it.key) {
                                    Key.DirectionDown -> SCROLL
                                    Key.DirectionUp -> -SCROLL
                                    else -> return@onKeyEvent false
                                }
                            if (it.type != KeyEventType.KeyDown) return@onKeyEvent false
                            scope.launch(ExceptionHandler()) { columnState.scrollBy(amount) }
                            true
                        }.focusable()
                        .testTag("panel_text"),
            )
        }
    }
}

/** As far as one press scrolls the current window */
private const val SCROLL = 100f

/** The frame of a window with its own content */
@Composable
fun PanelBasicDialog(
    onDismiss: () -> Unit,
    properties: DialogProperties,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = properties,
    ) {
        val focusManager = LocalFocusManager.current
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        WindowText {
            Box(
                Modifier
                    .menuKey()
                    .panelFrame()
                    .backGoesUp(onDismiss)
                    .leftGoesUp(focusManager, rtl, onDismiss)
                    .focusGroup()
                    .testTag("panel_window"),
            ) {
                content()
            }
        }
    }
}

/** An error in the new style: what happened, why, and sending the logs */
@Composable
fun PanelErrorMessage(
    message: String?,
    exception: Throwable?,
    onSendLogs: () -> Unit,
    @StringRes title: Int,
    @StringRes sendLogs: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            modifier
                .padding(PlayerTheme.ScreenPadding, PlayerTheme.TopPadding)
                .testTag("panel_error"),
    ) {
        Text(
            text =
                androidx.compose.ui.res
                    .stringResource(title),
            color = PlayerTheme.Content,
            fontSize = AppText.Heading,
            lineHeight = AppText.Heading * 1.3f,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Start,
        )
        message?.let { Text(text = it, color = PlayerTheme.Content, fontSize = AppText.Body, lineHeight = AppText.BodyLine) }
        val causes =
            generateSequence(exception) { it.cause }.mapNotNull { it.localizedMessage }.toList()
        causes.forEach {
            Text(text = it, color = PlayerTheme.ContentMuted, fontSize = AppText.Body, lineHeight = AppText.BodyLine)
        }
        com.github.damontecres.wholphin.ui.redesign.settings.PanelButton(
            text =
                androidx.compose.ui.res
                    .stringResource(sendLogs),
            onClick = onSendLogs,
        )
    }
}
