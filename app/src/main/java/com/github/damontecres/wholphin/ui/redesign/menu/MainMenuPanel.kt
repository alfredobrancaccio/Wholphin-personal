package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * The open menu of the new interface: names over the page, which is darkened & does not move
 */

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.Motion
import com.github.damontecres.wholphin.ui.redesign.rememberFocusKeeper
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.launch

/** Where the white base of a row starts: the icon is 14 dp further, at 48, the name at 83 */
private val RowStart = 34.dp
private val PanelVertical = 22.dp
private val RowWidth = 220.dp
private val RowMaxWidth = 340.dp
private val RowHeight = 36.dp
private val RowPadding = 14.dp
private val IconSize = 22.dp
private val IconGap = 13.dp
internal val MenuPictureSize = 24.dp
private val SubtitleGap = 10.dp
private val NameSize = 17.sp
private val ProfileGap = 12.dp
private val GroupGap = 10.dp
private val EnterFrom = 24.dp
private const val REST_ALPHA = .7f
private const val PROFILE_ALPHA = .85f

private val Scrim = Color.Black.copy(alpha = .12f)

private val VeilFull = 215.dp
private val VeilEnd = 650.dp
private const val VEIL_ALPHA = .98f
private const val VEIL_STEPS = 16

/** Full up to [full], a part of the whole width, then down to nothing, gently at both ends */
internal fun veilStops(
    veil: Color,
    full: Float,
): Array<Pair<Float, Color>> =
    arrayOf(0f to veil.copy(alpha = VEIL_ALPHA)) +
        Array(VEIL_STEPS + 1) {
            val t = it / VEIL_STEPS.toFloat()
            full + (1f - full) * t to veil.copy(alpha = VEIL_ALPHA * (1f - t * t * (3f - 2f * t)))
        }

/** How wide the white base of every row is, & how far from the edge the longest name ends */
private class MenuWidths(
    val row: Dp,
    val namesEnd: Dp,
)

/** Looked at once, and again only when a row comes or goes: the menu does not change size under the focus */
@Composable
private fun rememberWidths(entries: List<MenuEntry>): MenuWidths {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = LocalTextStyle.current
    val names = style.merge(TextStyle(fontSize = NameSize, fontWeight = FontWeight.SemiBold))
    val notes = style.merge(TextStyle(fontSize = AppText.Note))
    return remember(entries.map { it.key }, measurer, density, names) {
        fun width(
            text: String,
            of: TextStyle,
        ): Dp =
            with(density) {
                measurer
                    .measure(text, of, maxLines = 1, softWrap = false)
                    .size.width
                    .toDp()
            } + 1.dp

        // The names are all at the same place
        val nameStart = RowPadding + IconSize + IconGap
        val widest =
            entries.maxOfOrNull {
                width(it.label, names) + (it.subtitle?.let { note -> SubtitleGap + width(note, notes) } ?: 0.dp)
            } ?: 0.dp
        val row = (nameStart + widest + RowPadding).coerceIn(RowWidth, RowMaxWidth)
        MenuWidths(row, RowStart + minOf(nameStart + widest, row - RowPadding))
    }
}

/** One row of the menu: its icon & its name */
data class MenuEntry(
    val key: String,
    val label: String,
    /** Decoration: only the name is read out */
    @DrawableRes val icon: Int,
    val subtitle: String? = null,
    /** Round, in place of the icon */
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
    val widths = rememberWidths(entries)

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
            // Made once, then only drawn more or less strong while it comes & goes
            .drawWithCache {
                val width = VeilEnd.toPx()
                val from = if (rtl) size.width else 0f
                val to = if (rtl) size.width - width else width
                val full = maxOf(VeilFull, widths.namesEnd) / VeilEnd
                val brush = Brush.horizontalGradient(*veilStops(veil, full), startX = from, endX = to)
                onDrawBehind {
                    if (live) return@onDrawBehind
                    drawRect(
                        brush = brush,
                        topLeft = Offset(if (rtl) to else 0f, 0f),
                        size = Size(width, size.height),
                        alpha = state.panel.value,
                    )
                }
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
        BoxWithConstraints(
            Modifier
                // Only drawn again while it comes & goes
                .graphicsLayer {
                    val away = EnterFrom.toPx()
                    translationX = (if (rtl) away else -away) * (1f - state.panel.value)
                    alpha = if (live) 0f else state.panel.value
                }.padding(start = RowStart)
                .fillMaxHeight()
                .width(widths.row)
                .then(modifier)
                .clipToBounds(),
        ) {
            // At least as high as the screen, so the last group can be at its foot. Longer lists scroll
            Column(
                modifier = list.heightIn(min = maxHeight).padding(vertical = PanelVertical),
            ) {
                groups.forEachIndexed { number, group ->
                    key(group.key) {
                        if (number > 0) {
                            Spacer(Modifier.height(if (groups[number - 1].key == PROFILE) ProfileGap else GroupGap))
                        }
                        if (group.key == SETTINGS_GROUP) Spacer(Modifier.weight(1f))
                        Column(if (live) Modifier.testTag("menu_group_${group.key}") else Modifier) {
                            group.entries.forEach {
                                // By name: some come later, such as what is playing
                                key(it.key) {
                                    val row = rowModifier(it.key).width(widths.row)
                                    MenuRow(it, live, lit = state.focused == it.key, modifier = row)
                                }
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
    val profile = entry.key == PROFILE
    val rest =
        PlayerTheme.Content.copy(
            alpha =
                when {
                    entry.current -> 1f
                    profile -> PROFILE_ALPHA
                    else -> REST_ALPHA
                },
        )
    val row: @Composable () -> Unit = {
        // The picture is a little larger than an icon, around the same center
        val wider = if (entry.picture != null) (MenuPictureSize - IconSize) / 2 else 0.dp
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = RowHeight).padding(start = RowPadding - wider, end = RowPadding),
        ) {
            val picture = entry.picture
            if (picture != null) {
                Image(
                    bitmap = picture,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(MenuPictureSize).clip(CircleShape).testTag("menu_picture"),
                )
            } else {
                Icon(
                    painter = painterResource(entry.icon),
                    contentDescription = null,
                    modifier = Modifier.size(IconSize),
                )
            }
            Spacer(Modifier.width(IconGap - wider))
            Text(
                text = entry.label,
                fontSize = NameSize,
                lineHeight = NameSize * 1.2f,
                // The section on screen is told apart when the focus is elsewhere
                fontWeight = if (entry.current) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            entry.subtitle?.let {
                Text(
                    text = it,
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                    color = LocalContentColor.current.copy(alpha = .7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = SubtitleGap).weight(1f, fill = false),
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
