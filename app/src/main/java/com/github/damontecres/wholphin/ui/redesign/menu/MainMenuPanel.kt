package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * The open menu of the new interface: names over the page, which is darkened & does not move
 */

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.Motion
import com.github.damontecres.wholphin.ui.redesign.rememberFocusKeeper
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.launch

private val PanelStart = 48.dp
private val PanelVertical = 26.dp
private val PanelMaxWidth = 340.dp
private val VeilWidth = 420.dp
private const val VEIL_ALPHA = .999f
private const val VEIL_STEPS = 8
private const val VEIL_FULL = .55f

/** Dark enough to read on any page: dark for longer, then softer & softer until there is no edge */
private fun veilStops(veil: Color) =
    (0..VEIL_STEPS)
        .map {
            val left = 1f - it / VEIL_STEPS.toFloat()
            VEIL_FULL + (1f - VEIL_FULL) * (1f - left) to veil.copy(alpha = VEIL_ALPHA * (1f - (1f - left) * (1f - left)))
        }.toTypedArray()

private val Scrim = Color.Black.copy(alpha = .55f)
private val RowHeight = 34.dp
private val RowPadding = 14.dp
internal val MenuPictureSize = 24.dp
private val GroupGap = 16.dp
private val EnterFrom = 24.dp
private const val REST_ALPHA = .64f

/** One row of the menu: its name, nothing else */
data class MenuEntry(
    val key: String,
    val label: String,
    val subtitle: String? = null,
    /** Round, before the name */
    val picture: ImageBitmap? = null,
    /** The section of the page on screen */
    val current: Boolean = false,
    val onClick: () -> Unit,
)

/** Rows which belong together: some room keeps them apart from the others */
data class MenuGroup(
    val key: String,
    val entries: List<MenuEntry>,
)

/** What the menu shows. The one of a menu which is leaving is the last it had */
class MenuContent(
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
 * What is seen of the menu, its shade included, is drawn over the page from the first moment to the
 * last: once, so nothing changes when it has come in. Its own window, there while it is open, only has
 * the focus & the keys: when it closes the window is gone at once, and the page has them again while
 * the menu leaves
 *
 * @param open whether it is open
 * @param content what it shows
 * @param onDismiss Back
 * @param onClose the key towards the page, or ☰
 */
@Composable
fun MainMenuPanel(
    open: Boolean,
    content: MenuContent?,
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
        Panel(state, content, live = false, modifier = Modifier.clearAndSetSemantics { testTag = "menu_leaving" })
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
                        // ☰ closes it too, but not while still held from opening it
                        if (it.key != towardsPage && it.key != Key.Menu) return@onPreviewKeyEvent false
                        val again = it.key == Key.Menu && it.nativeKeyEvent.repeatCount > 0
                        if (it.type == KeyEventType.KeyDown && !again) onClose()
                        true
                    },
            ) {
                Panel(state, content, live = true, modifier = Modifier.testTag("main_menu"))
            }
        }
    }
}

/**
 * @param live the one with the focus & the keys, which is not drawn, or the one which is: the same,
 * with the same row lit and scrolled as far
 */
@Composable
private fun Panel(
    state: MenuState,
    content: MenuContent,
    live: Boolean,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val groups = content.groups.filter { it.entries.isNotEmpty() }
    val focus = remember { FocusRequester() }
    val entries = groups.flatMap { it.entries }
    // Never the profile, which is above all the rest: up from the first entry gets there
    val current = (entries.firstOrNull { it.current } ?: entries.firstOrNull { it.key != PROFILE })?.key
    if (live) {
        LaunchedEffect(Unit) {
            state.scroll.scrollTo(0)
            focus.tryRequestFocus()
        }
    }

    val veil = LocalPageColors.current.veil
    val veilStops = remember(veil) { veilStops(veil) }

    val keeper = rememberFocusKeeper(entries.map { it.key }, enabled = live)

    fun rowModifier(key: String): Modifier =
        if (live) {
            keeper
                .modifier(key)
                .then(if (key == current) Modifier.focusRequester(focus) else Modifier)
                .onFocusChanged { if (it.isFocused) state.focused = key }
                .testTag("menu_$key")
        } else {
            Modifier
        }

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                if (live) return@drawBehind
                val width = VeilWidth.toPx()
                val from = if (rtl) size.width else 0f
                val to = if (rtl) size.width - width else width
                drawRect(
                    brush = Brush.horizontalGradient(*veilStops, startX = from, endX = to),
                    topLeft = Offset(if (rtl) to else 0f, 0f),
                    size = Size(width, size.height),
                    alpha = state.panel.value,
                )
            },
    ) {
        val list =
            if (live) {
                Modifier.verticalScroll(state.scroll).testTag("menu_list")
            } else {
                Modifier
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .offset { IntOffset(0, -state.scroll.value) }
            }
        Box(
            Modifier
                // Only drawn again while it comes & goes
                .graphicsLayer {
                    val away = EnterFrom.toPx()
                    translationX = (if (rtl) away else -away) * (1f - state.panel.value)
                    alpha = if (live) 0f else state.panel.value
                }.padding(start = PanelStart - RowPadding)
                .fillMaxHeight()
                .widthIn(max = PanelMaxWidth)
                .then(modifier)
                .clipToBounds(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(GroupGap),
                modifier = list.padding(vertical = PanelVertical),
            ) {
                groups.forEach { group ->
                    key(group.key) {
                        Column(if (live) Modifier.testTag("menu_group_${group.key}") else Modifier) {
                            group.entries.forEach {
                                // By name: some come later, such as what is playing
                                key(it.key) { MenuRow(it, live, lit = state.focused == it.key, modifier = rowModifier(it.key)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    entry: MenuEntry,
    live: Boolean,
    lit: Boolean,
    modifier: Modifier = Modifier,
) {
    val rest = PlayerTheme.Content.copy(alpha = if (entry.current) 1f else REST_ALPHA)
    val row: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.heightIn(min = RowHeight).padding(horizontal = RowPadding),
        ) {
            entry.picture?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(MenuPictureSize).clip(CircleShape).testTag("menu_picture"),
                )
            }
            Text(
                text = entry.label,
                fontSize = AppText.Heading,
                lineHeight = AppText.Heading * 1.2f,
                // The section on screen is told apart when the focus is elsewhere
                fontWeight = if (entry.current) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            entry.subtitle?.let {
                Text(
                    text = it,
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                    color = LocalContentColor.current.copy(alpha = .7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
    if (live) {
        Surface(
            onClick = entry.onClick,
            shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
            colors =
                ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    contentColor = rest,
                    focusedContainerColor = PlayerTheme.FocusContainer,
                    focusedContentColor = PlayerTheme.FocusContent,
                    pressedContainerColor = PlayerTheme.FocusContainer,
                    pressedContentColor = PlayerTheme.FocusContent,
                ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            modifier = modifier.semantics { selected = entry.current },
        ) { row() }
    } else {
        Box(modifier.background(if (lit) PlayerTheme.FocusContainer else Color.Transparent, PlayerTheme.RowShape)) {
            CompositionLocalProvider(
                LocalContentColor provides if (lit) PlayerTheme.FocusContent else rest,
                content = row,
            )
        }
    }
}
