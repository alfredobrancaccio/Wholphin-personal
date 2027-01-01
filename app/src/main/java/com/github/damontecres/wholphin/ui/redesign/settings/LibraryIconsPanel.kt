package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: the icon of each library in the main menu. The libraries as the menu has
 * them, then beside them the grid of the icons for one
 */

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.services.NavDrawerService
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import com.github.damontecres.wholphin.ui.playback.personal.LocalWholeTexts
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.menu.AnimationLibraries
import com.github.damontecres.wholphin.ui.redesign.menu.LibraryContent
import com.github.damontecres.wholphin.ui.redesign.menu.LibraryIcon
import com.github.damontecres.wholphin.ui.redesign.menu.LibraryIcons
import com.github.damontecres.wholphin.ui.redesign.menu.automaticIcon
import com.github.damontecres.wholphin.ui.tryRequestFocus
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject

private const val COLUMNS = 5

private val CellSize = 48.dp
private val CellGap = 4.dp
private val IconSize = 22.dp
private val CellIconSize = 26.dp
private val GridWidth = CellSize * COLUMNS + CellGap * (COLUMNS - 1) + 24.dp
private val ListWidth = 300.dp
private val RowHeight = 36.dp

@HiltViewModel
class LibraryIconsViewModel
    @Inject
    constructor(
        val navDrawer: NavDrawerService,
        val contents: AnimationLibraries,
        val icons: LibraryIcons,
    ) : ViewModel()

@Composable
internal fun LibraryIconsRow(
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    SettingRow(
        title = title,
        description = description,
        onClick = { open = true },
        opensPanel = true,
        modifier = modifier,
        trailing = { RowArrow() },
    )
    if (open) {
        val viewModel: LibraryIconsViewModel = hiltViewModel()
        val menu by viewModel.navDrawer.state.collectAsStateWithLifecycle()
        val contents by viewModel.contents.libraries.collectAsStateWithLifecycle()
        val chosen by viewModel.icons.chosen.collectAsStateWithLifecycle()
        LibraryIconsPanel(
            title = title,
            // As the menu has them: the hidden ones are further down
            libraries = (menu.items + menu.moreItems).filterIsInstance<ServerNavDrawerItem>(),
            contents = contents,
            chosen = chosen,
            onChoose = viewModel.icons::choose,
            onDismiss = { open = false },
        )
    }
}

@Composable
internal fun LibraryIconsPanel(
    title: String,
    libraries: List<ServerNavDrawerItem>,
    contents: Map<UUID, LibraryContent>,
    chosen: Map<UUID, LibraryIcon>,
    onChoose: (UUID, LibraryIcon?) -> Unit,
    onDismiss: () -> Unit,
) {
    var editing by remember { mutableStateOf<UUID?>(null) }
    // The library whose line takes the focus back
    var last by remember { mutableStateOf<UUID?>(null) }
    val rows = remember(libraries.map { it.itemId }) { libraries.associate { it.itemId to FocusRequester() } }
    val library = libraries.firstOrNull { it.itemId == editing }
    val none = remember { FocusRequester() }
    LaunchedEffect(library == null, libraries.isNotEmpty()) {
        if (library == null) (rows[last] ?: rows.values.firstOrNull() ?: none).tryRequestFocus()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalWholeTexts provides true) {
            Box(
                contentAlignment = Alignment.TopEnd,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(top = 72.dp, end = PlayerTheme.ScreenPadding, bottom = 24.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(PlayerTheme.PanelGap)) {
                    if (library != null) {
                        IconGrid(
                            library = library,
                            automatic = automaticIcon(library.name, library.type, contents[library.itemId]),
                            chosen = chosen[library.itemId],
                            onChoose = {
                                onChoose(library.itemId, it)
                                editing = null
                            },
                            onBack = { editing = null },
                        )
                    }
                    val towardsStart =
                        if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
                    PlayerPanel(
                        title = title,
                        width = ListWidth,
                        onBack = onDismiss,
                        modifier =
                            Modifier.onPreviewKeyEvent {
                                if (it.key != towardsStart) return@onPreviewKeyEvent false
                                if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) onDismiss()
                                true
                            },
                    ) {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            if (libraries.isEmpty()) {
                                // The focus has somewhere to be, so Back gets here
                                Surface(
                                    onClick = onDismiss,
                                    shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
                                    colors = rowColors(),
                                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                                    modifier = Modifier.fillMaxWidth().focusRequester(none),
                                ) {
                                    Text(
                                        text = stringResource(R.string.personal_icon_no_library),
                                        fontSize = AppText.Body,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                            libraries.forEach {
                                LibraryRow(
                                    name = it.name,
                                    icon = chosen[it.itemId] ?: automaticIcon(it.name, it.type, contents[it.itemId]),
                                    open = it.itemId == editing,
                                    onClick = {
                                        last = it.itemId
                                        editing = it.itemId
                                    },
                                    modifier =
                                        Modifier
                                            .focusRequester(rows.getValue(it.itemId))
                                            .testTag("library_${it.itemId}"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rowColors(container: Color = Color.Transparent) =
    ClickableSurfaceDefaults.colors(
        containerColor = container,
        contentColor = PlayerTheme.Content,
        focusedContainerColor = PlayerTheme.FocusContainer,
        focusedContentColor = PlayerTheme.FocusContent,
        pressedContainerColor = PlayerTheme.FocusContainer,
        pressedContentColor = PlayerTheme.FocusContent,
    )

/** As a line of the main menu: the icon & the name */
@Composable
private fun LibraryRow(
    name: String,
    icon: LibraryIcon,
    open: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        // The one whose icons are beside stays told apart
        colors = rowColors(if (open) Color.White.copy(alpha = .11f) else Color.Transparent),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = RowHeight).padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            Icon(painterResource(icon.drawable), contentDescription = null, modifier = Modifier.size(IconSize))
            Spacer(Modifier.width(13.dp))
            Text(text = name, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** "Automatic" with the icon it would give, then the grid. The focus starts on the choice in use */
@Composable
private fun IconGrid(
    library: ServerNavDrawerItem,
    automatic: LibraryIcon,
    chosen: LibraryIcon?,
    onChoose: (LibraryIcon?) -> Unit,
    onBack: () -> Unit,
) {
    val auto = remember { FocusRequester() }
    val cells = remember { LibraryIcon.entries.map { FocusRequester() } }
    var focused by remember { mutableStateOf<LibraryIcon?>(null) }
    LaunchedEffect(library.itemId) { (chosen?.let { cells[it.ordinal] } ?: auto).tryRequestFocus() }
    PlayerPanel(title = library.name, width = GridWidth, onBack = onBack, modifier = Modifier.testTag("icon_grid")) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CellGap),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        ) {
            Surface(
                onClick = { onChoose(null) },
                shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
                colors = rowColors(),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                modifier =
                    Modifier
                        .width(GridWidth - 24.dp)
                        .focusRequester(auto)
                        .focusProperties { down = cells[(chosen ?: LibraryIcon.entries.first()).ordinal] }
                        .onFocusChanged { if (it.isFocused) focused = null }
                        .semantics { selected = chosen == null }
                        .testTag("icon_automatic"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.heightIn(min = RowHeight).padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Icon(painterResource(automatic.drawable), contentDescription = null, modifier = Modifier.size(IconSize))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.personal_icon_automatic),
                        fontSize = AppText.Body,
                        lineHeight = AppText.BodyLine,
                        modifier = Modifier.weight(1f),
                    )
                    if (chosen == null) {
                        Icon(
                            painterResource(R.drawable.personal_ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            LibraryIcon.entries.chunked(COLUMNS).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(CellGap)) {
                    line.forEach { icon ->
                        IconCell(
                            icon = icon,
                            chosen = icon == chosen,
                            onClick = { onChoose(icon) },
                            modifier =
                                Modifier
                                    .focusRequester(cells[icon.ordinal])
                                    .onFocusChanged { if (it.isFocused) focused = icon },
                        )
                    }
                }
            }
            // Always there, so nothing moves
            Text(
                text = focused?.let { stringResource(it.label) } ?: stringResource(automatic.label),
                color = PlayerTheme.ContentMuted,
                fontSize = AppText.Note,
                lineHeight = AppText.NoteLine,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("icon_name"),
            )
        }
    }
}

/** The one in use has a ring & a tick, of the color of the drawing: seen on the dark & on the white */
@Composable
private fun IconCell(
    icon: LibraryIcon,
    chosen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(icon.label)
    var focused by remember { mutableStateOf(false) }
    val ring = if (focused) PlayerTheme.FocusContent else PlayerTheme.Content
    val border =
        if (chosen) Border(BorderStroke(2.dp, ring), shape = PlayerTheme.RowShape) else Border.None
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors = rowColors(),
        border = ClickableSurfaceDefaults.border(border = border, focusedBorder = border, pressedBorder = border),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            modifier
                .size(CellSize)
                .onFocusChanged { focused = it.isFocused }
                .semantics { selected = chosen }
                .testTag("icon_${icon.id}"),
    ) {
        Box(Modifier.fillMaxSize()) {
            Icon(
                painter = painterResource(icon.drawable),
                contentDescription = name,
                modifier = Modifier.align(Alignment.Center).size(CellIconSize),
            )
            if (chosen) {
                Icon(
                    painter = painterResource(R.drawable.personal_ic_check),
                    contentDescription = null,
                    tint = LocalContentColor.current,
                    modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(12.dp),
                )
            }
        }
    }
}
