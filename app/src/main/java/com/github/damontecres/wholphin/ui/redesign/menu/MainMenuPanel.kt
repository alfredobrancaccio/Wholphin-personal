package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * The open menu of the new interface: a panel over the page, which does not move
 */

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.tryRequestFocus

private val PanelWidth = 240.dp
private val PanelFill = Color(0xF7141317)
private val Scrim = Color(0x99000000)

/** One row of the menu */
data class MenuEntry(
    val key: String,
    val label: String,
    @param:DrawableRes val icon: Int,
    val subtitle: String? = null,
    /** The section of the page on screen */
    val current: Boolean = false,
    /** For the row which opens the rest: whether it is open */
    val expanded: Boolean? = null,
    val onClick: () -> Unit,
)

/**
 * @param profile the image & name at the top
 * @param entries in today's order, with today's conditions
 * @param onDismiss Back
 * @param onClose the key towards the page
 */
@Composable
fun MainMenuPanel(
    profile: @Composable () -> Unit,
    profileName: String,
    onProfile: () -> Unit,
    entries: List<MenuEntry>,
    onDismiss: () -> Unit,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            // The page is darkened here, and the panel comes in by itself
            window?.setDimAmount(0f)
            window?.setWindowAnimations(0)
        }
        val entering = remember { Animatable(0f) }
        LaunchedEffect(Unit) { entering.animateTo(1f, tween(PlayerTheme.PANEL_MS)) }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val towardsPage = if (rtl) Key.DirectionLeft else Key.DirectionRight

        val more = entries.indexOfFirst { it.expanded != null }
        // A section among the rest, while it is closed, is behind the row which opens it
        val current = entries.indexOfFirst { it.current }.takeIf { it >= 0 } ?: more.coerceAtLeast(0)
        val list = rememberLazyListState(initialFirstVisibleItemIndex = (current - 3).coerceAtLeast(0))
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.tryRequestFocus() }
        // Closing the rest may take away the row with the focus: it goes to the row which opened it
        val moreFocus = remember { FocusRequester() }
        val expanded = entries.getOrNull(more)?.expanded == true
        val wasExpanded = remember { booleanArrayOf(expanded) }
        LaunchedEffect(expanded) {
            if (wasExpanded[0] && !expanded) moreFocus.tryRequestFocus()
            wasExpanded[0] = expanded
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(Scrim, alpha = entering.value) }
                    .onPreviewKeyEvent {
                        if (it.key != towardsPage) return@onPreviewKeyEvent false
                        if (it.type == KeyEventType.KeyDown) onClose()
                        true
                    },
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier =
                    Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer { translationX = (if (rtl) 1 else -1) * size.width * (1f - entering.value) }
                        .fillMaxHeight()
                        .width(PanelWidth)
                        .background(PanelFill, PlayerTheme.PanelShape)
                        .border(1.dp, PlayerTheme.Hairline, PlayerTheme.PanelShape)
                        .padding(horizontal = 10.dp, vertical = 16.dp)
                        .testTag("main_menu"),
            ) {
                MenuRow(
                    title = profileName,
                    onClick = onProfile,
                    modifier = Modifier.testTag("menu_profile"),
                    leading = profile,
                )
                LazyColumn(
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 8.dp).testTag("menu_list"),
                ) {
                    itemsIndexed(entries, key = { _, entry -> entry.key }) { index, entry ->
                        MenuRow(
                            title = entry.label,
                            subtitle = entry.subtitle,
                            current = entry.current,
                            expanded = entry.expanded,
                            onClick = entry.onClick,
                            modifier =
                                Modifier
                                    .then(if (index == current) Modifier.focusRequester(focus) else Modifier)
                                    .then(if (index == more) Modifier.focusRequester(moreFocus) else Modifier)
                                    .testTag("menu_${entry.key}"),
                        ) {
                            Icon(
                                painter = painterResource(entry.icon),
                                contentDescription = null,
                                tint = if (entry.current) MaterialTheme.colorScheme.border else LocalContentColor.current,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    current: Boolean = false,
    expanded: Boolean? = null,
    leading: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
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
        modifier = modifier.fillMaxWidth().semantics { selected = current },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.heightIn(min = 36.dp).padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { leading() }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = PlayerTheme.BodySize,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                subtitle?.let {
                    Text(
                        text = it,
                        fontSize = PlayerTheme.CaptionSize,
                        color = LocalContentColor.current.copy(alpha = .7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            expanded?.let {
                Icon(
                    painter = painterResource(R.drawable.personal_ic_chevron),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = if (it) 90f else 0f },
                )
            }
        }
    }
}
