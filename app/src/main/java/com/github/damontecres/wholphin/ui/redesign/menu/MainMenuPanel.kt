package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * The open menu of the new interface: a panel floating over the page, which does not move
 */

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import com.github.damontecres.wholphin.ui.redesign.Motion
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.launch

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

/** What the menu shows. The one of a menu which is leaving is the last it had */
class MenuContent(
    val profileName: String,
    val groups: List<MenuGroup>,
)

/** How far the menu is in, & what the leaving one needs to look as it did */
@Stable
private class MenuState {
    val panel = Animatable(0f)
    val shade = Animatable(0f)
    val scroll = ScrollState(0)

    /** The key of the row with the focus */
    var focused by mutableStateOf<String?>(null)
}

/**
 * The menu in its own window while open. When it closes the window is gone at once, so the page has
 * the focus & the keys again, and what leaves is a picture of the panel drawn over the page: it has
 * been there, under the window, all along. The darkening of the page is drawn with it
 *
 * @param open whether it is open
 * @param content what it shows
 * @param profile the image at the top
 * @param onDismiss Back
 * @param onClose the key towards the page
 */
@Composable
fun MainMenuPanel(
    open: Boolean,
    content: MenuContent?,
    profile: @Composable () -> Unit,
    onProfile: () -> Unit,
    onDismiss: () -> Unit,
    onClose: () -> Unit,
) {
    val state = remember { MenuState() }
    val context = LocalContext.current
    LaunchedEffect(open) {
        val to = if (open) 1f else 0f
        // With the system's animations off, all at once
        if (Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) {
            state.panel.snapTo(to)
            state.shade.snapTo(to)
        } else if (open) {
            // From where it is, when it was still leaving
            launch { state.panel.animateTo(to, tween(Motion.MENU_ENTER_MS, easing = Motion.MenuEnterEasing)) }
            launch { state.shade.animateTo(to, tween(Motion.MENU_SHADE_MS, easing = Motion.MenuEnterEasing)) }
        } else {
            launch { state.panel.animateTo(to, tween(Motion.MENU_EXIT_MS, easing = Motion.MenuExitEasing)) }
            launch { state.shade.animateTo(to, tween(Motion.MENU_EXIT_MS, easing = Motion.MenuExitEasing)) }
        }
    }
    val leaving by remember { derivedStateOf { state.panel.value > 0f || state.shade.value > 0f } }
    if (content == null || (!open && !leaving)) return

    // Drawn only: nothing in it can take the focus, and it is not read out
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Scrim, alpha = state.shade.value) },
    ) {
        // Under the window of the open menu, once it is in
        val still by remember(open) { derivedStateOf { !open || state.panel.value == 1f } }
        if (still) {
            Panel(state, content, profile, onProfile, live = false, modifier = Modifier.clearAndSetSemantics { testTag = "menu_leaving" })
        }
    }

    if (open) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect {
                // The page is darkened under this window, and the panel comes in by itself
                window?.setDimAmount(0f)
                window?.setWindowAnimations(0)
            }
            val towardsPage = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight
            Box(
                Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent {
                        if (it.key != towardsPage) return@onPreviewKeyEvent false
                        if (it.type == KeyEventType.KeyDown) onClose()
                        true
                    },
            ) {
                Panel(state, content, profile, onProfile, live = true, modifier = Modifier.testTag("main_menu"))
            }
        }
    }
}

/**
 * @param live the one with the focus & the keys, or its picture: the same, with the same row lit and
 * scrolled as far
 */
@Composable
private fun Panel(
    state: MenuState,
    content: MenuContent,
    profile: @Composable () -> Unit,
    onProfile: () -> Unit,
    live: Boolean,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The titles & the rows, one after the other
    val lines: List<Any> =
        content.groups
            .filter { it.entries.isNotEmpty() }
            .flatMap { listOfNotNull(it.title?.let { t -> GroupLine(it.key, t) }) + it.entries }
    val focus = remember { FocusRequester() }
    val entries = lines.filterIsInstance<MenuEntry>()
    val current = (entries.firstOrNull { it.current } ?: entries.firstOrNull())?.key
    if (live) {
        LaunchedEffect(Unit) {
            state.scroll.scrollTo(0)
            focus.tryRequestFocus()
        }
    }

    fun rowModifier(key: String): Modifier =
        if (live) {
            Modifier
                .then(if (key == current) Modifier.focusRequester(focus) else Modifier)
                .onFocusChanged { if (it.isFocused) state.focused = key }
                .testTag("menu_$key")
        } else {
            Modifier
        }

    Column(
        modifier =
            Modifier
                .padding(start = PanelStart, top = PanelVertical, bottom = PanelVertical)
                // From & to off the screen, only drawn again
                .graphicsLayer {
                    val away = size.width + PanelStart.toPx()
                    translationX = (if (rtl) away else -away) * (1f - state.panel.value)
                }.fillMaxHeight()
                .width(PanelWidth)
                .then(modifier)
                .background(PanelFill, PlayerTheme.PanelShape)
                .border(1.dp, PlayerTheme.Hairline, PlayerTheme.PanelShape)
                .padding(8.dp),
    ) {
        MenuRow(
            title = content.profileName,
            onClick = onProfile,
            live = live,
            lit = state.focused == PROFILE,
            modifier = rowModifier(PROFILE),
            leading = profile,
        )
        Box(Modifier.weight(1f).clipToBounds()) {
            Column(
                if (live) {
                    Modifier.verticalScroll(state.scroll).testTag("menu_list")
                } else {
                    Modifier
                        .wrapContentHeight(Alignment.Top, unbounded = true)
                        .offset { IntOffset(0, -state.scroll.value) }
                },
            ) {
                lines.forEach { line ->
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
                                live = live,
                                lit = state.focused == line.key,
                                modifier = rowModifier(line.key),
                            ) {
                                Icon(
                                    painter = painterResource(line.icon),
                                    contentDescription = null,
                                    tint = if (line.current) MaterialTheme.colorScheme.border else LocalContentColor.current,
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

private const val PROFILE = "profile"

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
    live: Boolean,
    lit: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    current: Boolean = false,
    leading: @Composable () -> Unit,
) {
    val row: @Composable () -> Unit = {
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
    if (live) {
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
        ) { row() }
    } else {
        Box(
            modifier
                .fillMaxWidth()
                .background(if (lit) PlayerTheme.FocusContainer else Color.Transparent, PlayerTheme.RowShape),
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (lit) PlayerTheme.FocusContent else PlayerTheme.Content,
                content = row,
            )
        }
    }
}
