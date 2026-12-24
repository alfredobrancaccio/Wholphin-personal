package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * The open menu of the new interface: a panel floating over the page, which does not move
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.tryRequestFocus

private val PanelWidth = 240.dp
private val PanelStart = 28.dp
private val PanelVertical = 20.dp
private val PanelFill = Color(0xFF141317)
private val Scrim = Color(0x80000000)
private val GroupTitle = Color(0x99FFFFFF)
private val RowHeight = 29.dp
private val LineHeight = 18.sp

/** The image of the profile & the icons of the rows */
internal val MenuIconSize = 16.dp

/** One row of the menu */
data class MenuEntry(
    val key: String,
    val label: String,
    @param:DrawableRes val icon: Int,
    val subtitle: String? = null,
    /** The section of the page on screen */
    val current: Boolean = false,
    val onClick: () -> Unit,
)

/** Rows which belong together, under a title which the focus passes over */
data class MenuGroup(
    val key: String,
    val title: String?,
    val entries: List<MenuEntry>,
)

/**
 * @param profile the image & name at the top
 * @param groups shown one after the other, an empty one not at all
 * @param onDismiss Back
 * @param onClose the key towards the page
 */
@Composable
fun MainMenuPanel(
    profile: @Composable () -> Unit,
    profileName: String,
    onProfile: () -> Unit,
    groups: List<MenuGroup>,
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

        // The titles & the rows, one after the other
        val lines: List<Any> =
            groups.filter { it.entries.isNotEmpty() }.flatMap { listOfNotNull(it.title?.let { t -> GroupLine(it.key, t) }) + it.entries }
        val current = lines.indexOfFirst { it is MenuEntry && it.current }.coerceAtLeast(0)
        val list = rememberLazyListState(initialFirstVisibleItemIndex = (current - 3).coerceAtLeast(0))
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.tryRequestFocus() }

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
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(start = PanelStart, top = PanelVertical, bottom = PanelVertical)
                        // From off the screen
                        .graphicsLayer {
                            val away = size.width + PanelStart.toPx()
                            translationX = (if (rtl) away else -away) * (1f - entering.value)
                        }.fillMaxHeight()
                        .width(PanelWidth)
                        .testTag("main_menu")
                        .background(PanelFill, PlayerTheme.PanelShape)
                        .border(1.dp, PlayerTheme.Hairline, PlayerTheme.PanelShape)
                        .padding(8.dp),
            ) {
                MenuRow(
                    title = profileName,
                    onClick = onProfile,
                    modifier = Modifier.testTag("menu_profile"),
                    leading = profile,
                )
                LazyColumn(
                    state = list,
                    modifier = Modifier.testTag("menu_list"),
                ) {
                    itemsIndexed(
                        lines,
                        key = { _, line -> if (line is MenuEntry) line.key else (line as GroupLine).key },
                        contentType = { _, line -> line::class },
                    ) { index, line ->
                        when (line) {
                            is GroupLine -> {
                                Text(
                                    text = line.title,
                                    fontSize = PlayerTheme.CaptionSize,
                                    lineHeight = LineHeight,
                                    color = GroupTitle,
                                    maxLines = 1,
                                    modifier =
                                        Modifier
                                            .padding(start = 12.dp, top = 7.dp, bottom = 2.dp)
                                            .testTag("menu_group_${line.group}"),
                                )
                            }

                            is MenuEntry -> {
                                MenuRow(
                                    title = line.label,
                                    subtitle = line.subtitle,
                                    current = line.current,
                                    onClick = line.onClick,
                                    modifier =
                                        Modifier
                                            .then(if (index == current) Modifier.focusRequester(focus) else Modifier)
                                            .testTag("menu_${line.key}"),
                                ) {
                                    Icon(
                                        painter = painterResource(line.icon),
                                        contentDescription = null,
                                        tint =
                                            if (line.current) {
                                                MaterialTheme.colorScheme.border
                                            } else {
                                                LocalContentColor.current
                                            },
                                        modifier = Modifier.size(MenuIconSize),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class GroupLine(
    val group: String,
    val title: String,
) {
    val key = "group_$group"
}

@Composable
private fun MenuRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    current: Boolean = false,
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
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.heightIn(min = RowHeight).padding(horizontal = 12.dp),
        ) {
            Box(Modifier.size(MenuIconSize), contentAlignment = Alignment.Center) { leading() }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = PlayerTheme.BodySize,
                    lineHeight = LineHeight,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                subtitle?.let {
                    Text(
                        text = it,
                        fontSize = PlayerTheme.CaptionSize,
                        lineHeight = LineHeight,
                        color = LocalContentColor.current.copy(alpha = .7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
