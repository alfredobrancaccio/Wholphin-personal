package com.github.damontecres.wholphin.ui.playback.personal

/*
 * The contextual popover panel shared by audio, subtitles, chapters, queue & settings, see personal/docs/DESIGN_SYSTEM.md
 */

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.isBackKey
import com.github.damontecres.wholphin.ui.playback.isDown
import com.github.damontecres.wholphin.ui.playback.isUp
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.redesign.menuKey
import com.github.damontecres.wholphin.ui.redesign.settings.LocalSelector
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.launch

/** One entry of a [PlayerPanel] */
data class PanelRow(
    val title: String,
    val secondary: String? = null,
    /** The option currently in use, independent from the focus */
    val selected: Boolean = false,
    /** Current value, shown at the end */
    val value: String? = null,
    /** The value was chosen by the user: it stands out from the others */
    val chosenValue: Boolean = false,
    /** Has nothing to do now: it can still have the focus, so what is around it does not move */
    val faint: Boolean = false,
    /** Opens another level */
    val submenu: Boolean = false,
    /** Set for on/off options */
    val checked: Boolean? = null,
    val enabled: Boolean = true,
    /** Section header shown above this row */
    val header: String? = null,
    /** Watch progress from 0 to 1, shown below the text. Read while drawing, so it can change live */
    val progress: (() -> Float)? = null,
    val testTag: String? = null,
    /** Thumbnail or poster */
    val image: (@Composable () -> Unit)? = null,
    /** For rows which are an action: the text lines up with the other rows */
    @param:DrawableRes val endIcon: Int? = null,
    val onLongClick: (() -> Unit)? = null,
    /** A line which draws itself, such as one choosing its value in place */
    val content: (@Composable (Modifier) -> Unit)? = null,
    val onClick: () -> Unit,
)

/**
 * A panel above the controls, anchored to the right by its caller
 *
 * The D-pad cannot leave it, and Back calls [onBack]. It sizes to its content up to the available height.
 *
 * @param onMenu what ☰ does, null for the menu of the row with the focus
 * @param initialIndex the row which gets the focus when the panel opens
 * @param wrap whether moving past the first or last row jumps to the other end
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PlayerPanel(
    title: String,
    width: Dp,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onMenu: (() -> Unit)? = null,
    /** The panel this is a level of, before the title */
    parent: String? = null,
    content: @Composable () -> Unit,
) {
    // A line choosing its value has Back for itself
    val selector = LocalSelector.current
    Column(
        modifier =
            modifier
                .menuKey(onClose = onMenu)
                .width(width)
                .background(
                    // False in the player, which keeps its own
                    if (LocalPanelWindows.current) LocalPageColors.current.panel else PlayerTheme.Surface,
                    PlayerTheme.PanelShape,
                ).focusProperties {
                    onExit = {
                        // Only the D-pad is kept inside, closing the panel moves the focus out
                        if (requestedFocusDirection in directions) cancelFocusChange()
                    }
                }.focusGroup()
                .onPreviewKeyEvent {
                    if (!isBackKey(it) || selector?.owner != null) return@onPreviewKeyEvent false
                    if (it.type == KeyEventType.KeyUp) onBack()
                    true
                }.padding(8.dp)
                .testTag("player_panel"),
    ) {
        Text(
            text =
                buildAnnotatedString {
                    if (parent != null) {
                        withStyle(SpanStyle(color = PlayerTheme.ContentMuted, fontWeight = FontWeight.Normal)) {
                            append("$parent  ›  ")
                        }
                    }
                    append(title)
                },
            color = PlayerTheme.Content,
            fontSize = AppText.Body,
            lineHeight = AppText.BodyLine,
            fontWeight = FontWeight.SemiBold,
            maxLines = linesOrWhole(1),
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
        content()
    }
}

/**
 * Whether the texts of the panel are never cut: the lines grow & the panel scrolls. Only the settings do, where the words
 * explain what is chosen
 */
val LocalWholeTexts = compositionLocalOf { false }

/** The most lines of a text, unless the panel shows them whole */
@Composable
private fun linesOrWhole(lines: Int) = if (LocalWholeTexts.current) Int.MAX_VALUE else lines

/** A long value, such as several genres, leaves its room to the name */
private val ValueMaxWidth = 180.dp

private val directions = setOf(FocusDirection.Up, FocusDirection.Down, FocusDirection.Left, FocusDirection.Right)

/** The scrolling rows of a [PlayerPanel] */
@Composable
fun PanelList(
    rows: List<PanelRow>,
    modifier: Modifier = Modifier,
    initialIndex: Int = rows.indexOfFirst { it.selected }.coerceAtLeast(0),
    wrap: Boolean = false,
    takeFocus: Boolean = true,
) {
    val start = initialIndex.coerceIn(0, rows.lastIndex.coerceAtLeast(0))
    val state = rememberLazyListState((start - 1).coerceAtLeast(0))
    val requesters = remember(rows.size) { List(rows.size) { FocusRequester() } }
    var focusRequested by remember { mutableStateOf(!takeFocus) }
    val scope = rememberCoroutineScope()

    fun jumpTo(index: Int) {
        scope.launch {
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
        itemsIndexed(rows) { index, row ->
            Column {
                row.header?.let {
                    Text(
                        text = it,
                        color = PlayerTheme.ContentMuted,
                        fontSize = AppText.Note,
                        lineHeight = AppText.NoteLine,
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp),
                    )
                }
                PanelRowItem(
                    row = row,
                    modifier =
                        Modifier
                            .focusRequester(requesters[index])
                            .onGloballyPositioned {
                                if (index == start && !focusRequested) {
                                    focusRequested = requesters[index].tryRequestFocus()
                                }
                            }.onPreviewKeyEvent {
                                if (!wrap || it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                if (index == 0 && isUp(it)) {
                                    jumpTo(rows.lastIndex)
                                    true
                                } else if (index == rows.lastIndex && isDown(it)) {
                                    jumpTo(0)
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

@Composable
private fun PanelRowItem(
    row: PanelRow,
    modifier: Modifier = Modifier,
) {
    row.content?.let {
        it(modifier)
        return
    }
    // Another line is choosing its value: the titles step back, everything else goes
    val away = LocalSelector.current?.owner != null
    val titleAlpha by animateFloatAsState(if (away) .4f else 1f)
    val restAlpha by animateFloatAsState(if (away) 0f else 1f)
    val rest = Modifier.alpha(restAlpha)
    Surface(
        onClick = row.onClick,
        onLongClick = row.onLongClick,
        enabled = row.enabled,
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
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { selected = row.selected }
                .then(if (row.testTag != null) Modifier.testTag(row.testTag) else Modifier),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .heightIn(min = 24.dp)
                    .alpha(if (row.faint) .45f else 1f),
        ) {
            if (row.image != null) {
                row.image.invoke()
            } else if (row.checked == null && !row.submenu && row.endIcon == null) {
                Box(rest.size(18.dp), contentAlignment = Alignment.Center) {
                    if (row.selected) {
                        CheckMark()
                    }
                }
            }
            Column(Modifier.weight(1f).alpha(titleAlpha)) {
                Text(
                    text = row.title,
                    fontSize = AppText.Body,
                    lineHeight = AppText.Body * 1.25f,
                    fontWeight = if (row.selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = linesOrWhole(2),
                    overflow = TextOverflow.Ellipsis,
                )
                row.secondary?.let {
                    Text(
                        text = it,
                        color = LocalContentColor.current.copy(alpha = .65f),
                        fontSize = AppText.Note,
                        lineHeight = AppText.NoteLine,
                        maxLines = linesOrWhole(1),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                row.progress?.let { progress ->
                    val color = LocalContentColor.current
                    val track = color.copy(alpha = .25f)
                    Box(
                        Modifier
                            .padding(top = 5.dp)
                            .fillMaxWidth()
                            .height(3.dp)
                            .drawBehind {
                                val radius = CornerRadius(size.height / 2)
                                drawRoundRect(track, cornerRadius = radius)
                                drawRoundRect(
                                    color,
                                    size = size.copy(width = size.width * progress().coerceIn(0f, 1f)),
                                    cornerRadius = radius,
                                )
                            },
                    )
                }
            }
            if (row.selected && row.image != null) {
                CheckMark()
            }
            row.value?.let {
                Text(
                    text = it,
                    color = LocalContentColor.current.copy(alpha = if (row.chosenValue) 1f else .65f),
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                    fontWeight = if (row.chosenValue) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = linesOrWhole(1),
                    overflow = TextOverflow.Ellipsis,
                    modifier = rest.widthIn(max = ValueMaxWidth),
                )
            }
            row.checked?.let { Box(rest) { SwitchIndicator(it) } }
            row.endIcon?.let {
                Icon(painter = painterResource(it), contentDescription = null, modifier = rest.size(16.dp))
            }
            if (row.submenu) {
                Icon(
                    painter = painterResource(R.drawable.personal_ic_chevron),
                    contentDescription = null,
                    modifier = rest.size(16.dp),
                )
            }
        }
    }
}

/** The option in use, in the color of the row's text */
@Composable
private fun CheckMark() {
    Icon(
        painter = painterResource(R.drawable.personal_ic_check),
        contentDescription = null,
        tint = LocalContentColor.current,
        modifier = Modifier.size(18.dp),
    )
}

/** Visual state of an on/off row, the whole row is the control */
@Composable
private fun SwitchIndicator(checked: Boolean) {
    // On in the color of the row's text, so it is seen on the focused row too
    val color = LocalContentColor.current
    val track = if (checked) color else color.copy(alpha = .25f)
    val thumb = if (checked && color.luminance() > .5f) PlayerTheme.FocusContent else Color.White
    Box(
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        modifier =
            Modifier
                .width(32.dp)
                .height(18.dp)
                .background(track, CircleShape)
                .padding(3.dp),
    ) {
        Box(Modifier.size(12.dp).background(thumb, CircleShape))
    }
}
