package com.github.damontecres.wholphin.ui.redesign.homesettings

/*
 * Wholphin-Personal redesign: at the start the rows & what can be done with them, beside them the
 * real Home, which follows the row with the focus
 */

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.HomePageSettingsSource
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.main.settings.HomeSettingsViewModel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.home.StoryRows
import com.github.damontecres.wholphin.ui.redesign.pageVeil
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.redesign.settings.BackToKey
import com.github.damontecres.wholphin.ui.redesign.settings.LocalPreviewInPage
import com.github.damontecres.wholphin.ui.redesign.settings.LocalRowSides
import com.github.damontecres.wholphin.ui.redesign.settings.SelectorHost
import com.github.damontecres.wholphin.ui.redesign.settings.SettingsBackTo
import com.github.damontecres.wholphin.ui.redesign.settings.dimmedWhilePicking
import com.github.damontecres.wholphin.util.ExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The column of the commands; the preview is all the rest */
private val ColumnStart = 40.dp
private val ColumnWidth = 296.dp
internal val PreviewStart = 360.dp
private val PreviewMargin = 24.dp

internal const val FOCUS_OPTIONS = "key_options"
internal const val FOCUS_SAVE = "key_save"
internal const val FOCUS_ADD = "add_row"

internal fun rowKey(id: Int) = "home_row_$id"

/**
 * @param backTitle where the key at the top goes, from the list of the rows
 */
@Composable
internal fun HomeSettingsScreen(
    preferences: UserPreferences,
    viewModel: HomeSettingsViewModel,
    backTitle: Int,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val changed by viewModel.settingsChanged.collectAsStateWithLifecycle()
    val pluginActive by viewModel.serverPluginActive.collectAsStateWithLifecycle()
    val appPreferences by viewModel.preferencesDataStore.data.collectAsStateWithLifecycle(AppPreferences.getDefaultInstance())
    // Until the rows are read there is nothing to change nor to save: an empty list must not be written
    val loaded = state.source != HomePageSettingsSource.UNSET
    val dirty = changed && loaded
    val scope = rememberCoroutineScope()

    val page = remember { PageState() }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val current = state.rows.firstOrNull { it.id == selected } ?: state.rows.firstOrNull()

    // What leaving does, asked while there are changes to save
    var leaving by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun leave(go: () -> Unit) {
        if (dirty) leaving = go else go()
    }

    val menu = LocalMainMenu.current
    val isDirty by rememberUpdatedState(dirty)
    DisposableEffect(menu) {
        menu?.leaving = { go ->
            if (isDirty) leaving = go
            isDirty
        }
        onDispose { menu?.leaving = null }
    }
    BackHandler(enabled = page.level != Level.Rows || dirty) {
        if (page.level != Level.Rows) page.up() else leave(viewModel.navigationManager::goBack)
    }

    /** A row is added at the end: back to the rows, on it, as soon as it is there */
    fun added(add: () -> Job) {
        val before = state.rows.size
        scope.launch(ExceptionHandler(autoToast = true)) {
            add()
            val now = viewModel.state.first { it.rows.size > before }
            selected = now.rows.last().id
            page.toRows(rowKey(now.rows.last().id))
        }
    }

    CompositionLocalProvider(LocalPreviewInPage provides true) {
        SelectorHost(modifier) {
            val background = LocalPageColors.current.background
            Box(
                Modifier
                    .fillMaxSize()
                    .pageVeil(PageVeil.Home)
                    // No edge between the commands & the preview: one shades into the other
                    .drawBehind {
                        val end = (PreviewStart + 140.dp).toPx()
                        drawRect(
                            Brush.horizontalGradient(
                                0f to background,
                                PreviewStart.toPx() * .8f / end to background.copy(alpha = .94f),
                                1f to Color.Transparent,
                                startX = 0f,
                                endX = end,
                            ),
                            size = size.copy(width = end),
                        )
                    }.testTag("home_settings"),
            ) {
                val follow = state.rows.indexOfFirst { it.id == current?.id }
                Box(
                    Modifier
                        .padding(start = PreviewStart)
                        .fillMaxSize()
                        .clipToBounds()
                        // Only to be looked at
                        .focusProperties { onEnter = { cancelFocusChange() } }
                        .focusGroup()
                        .testTag("home_preview"),
                ) {
                    CompositionLocalProvider(LocalStartMargin provides PreviewMargin) {
                        StoryRows(
                            homeRows = state.rowData,
                            position = RowColumn(follow.coerceAtLeast(0), 0),
                            follow = follow.takeIf { it >= 0 },
                            onFocusPosition = {},
                            onClickItem = { _, _ -> },
                            onLongClickItem = { _, _ -> },
                            onClickPlay = { _, _ -> },
                            showClock = false,
                            onUpdateBackdrop = viewModel::updateBackdrop,
                            showLogo = preferences.appPreferences.interfacePreferences.showLogos,
                            showViewMore = false,
                            loadingState = state.loading,
                            takeFocus = false,
                            showEmptyRows = true,
                        )
                    }
                }
                Column(
                    Modifier
                        .padding(start = ColumnStart, top = 18.dp)
                        .width(ColumnWidth)
                        .fillMaxHeight(),
                ) {
                    CompositionLocalProvider(LocalRowSides provides 10.dp) {
                        val level = page.level
                        BackToKey(
                            SettingsBackTo(level.parentTitle ?: backTitle) {
                                if (level == Level.Rows) leave(viewModel.navigationManager::goBack) else page.up()
                            },
                            Modifier.dimmedWhilePicking(),
                        )
                        Text(
                            text = level.title(state),
                            color = PlayerTheme.Content,
                            fontSize = AppText.Heading,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 6.dp).dimmedWhilePicking(),
                        )
                        if (level == Level.Rows && loaded) {
                            NamedKeys(
                                listOf(
                                    ActionKey(
                                        R.drawable.personal_ic_settings,
                                        stringResource(R.string.personal_home_options),
                                        FOCUS_OPTIONS,
                                        modifier = page.focusable(FOCUS_OPTIONS),
                                    ) { page.open(Level.Options, from = FOCUS_OPTIONS) },
                                    ActionKey(
                                        R.drawable.personal_ic_save_load,
                                        stringResource(R.string.personal_home_save_load),
                                        FOCUS_SAVE,
                                        modifier = page.focusable(FOCUS_SAVE),
                                    ) { page.open(Level.SaveLoad, from = FOCUS_SAVE) },
                                ),
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                        key(level) {
                            val lines =
                                if (loaded) {
                                    levelLines(
                                        level = level,
                                        state = state,
                                        preferences = appPreferences,
                                        pluginActive = pluginActive,
                                        viewModel = viewModel,
                                        page = page,
                                        onFocusRow = { selected = it },
                                        onAdd = ::added,
                                    )
                                } else {
                                    listOf(loadingLine())
                                }
                            Lines(lines, page, level, current?.let { rowKey(it.id) }, loaded)
                        }
                    }
                }
            }
            page.menuRow?.let { id ->
                val index = state.rows.indexOfFirst { it.id == id }
                val bounds = page.bounds[id]
                if (index >= 0 && bounds != null) {
                    HomeRowMenu(
                        bounds = bounds,
                        first = index == 0,
                        last = index == state.rows.lastIndex,
                        only = state.rows.size <= 1,
                        onMove = { viewModel.moveRow(it, index) },
                        onEdit = {
                            page.menuRow = null
                            page.open(Level.Row(id), from = rowKey(id))
                        },
                        onRemove = {
                            val next = state.rows.getOrNull(index + 1) ?: state.rows.getOrNull(index - 1)
                            page.menuRow = null
                            selected = next?.id
                            viewModel.deleteRow(index)
                            next?.let { page.toRows(rowKey(it.id)) }
                        },
                        onDismiss = { page.menuRow = null },
                    )
                }
            }
            page.Panels(state, viewModel, ::added)
            leaving?.let { go ->
                SaveDialog(
                    onDismiss = { leaving = null },
                    onSaveLocal = {
                        leaving = null
                        scope.launch {
                            viewModel.saveToLocal().join()
                            go()
                        }
                    },
                    onSaveServer = {
                        leaving = null
                        scope.launch {
                            viewModel.saveToRemote().join()
                            go()
                        }
                    },
                    onDiscard = {
                        leaving = null
                        scope.launch {
                            viewModel.discardChanges().join()
                            go()
                        }
                    },
                )
            }
        }
    }
}

/** The lines of one level. The focus goes where it was in it, or to [first], or to the first line */
@Composable
private fun Lines(
    lines: List<Line>,
    page: PageState,
    level: Level,
    first: String?,
    loaded: Boolean,
) {
    val list = rememberLazyListState()
    LaunchedEffect(level, loaded, page.tick) {
        val wanted = page.remembered[level]
        val keys = lines.map { it.key }
        val keyCommands = level == Level.Rows && loaded && (wanted == FOCUS_OPTIONS || wanted == FOCUS_SAVE)
        val target =
            when {
                keyCommands -> wanted
                wanted in keys -> wanted
                level == Level.Rows && first in keys -> first
                else -> keys.firstOrNull()
            } ?: return@LaunchedEffect
        val index = keys.indexOf(target)
        if (index >= 0 && list.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            list.scrollToItem((index - 2).coerceAtLeast(0))
        }
        requestFocusUntilTaken { page.requester(target) }
    }
    // A row moved with its menu stays in sight
    val moved = page.menuRow?.let { id -> lines.indexOfFirst { it.key == rowKey(id) } } ?: -1
    LaunchedEffect(moved) {
        if (moved < 0) return@LaunchedEffect
        val info = list.layoutInfo
        val seen = info.visibleItemsInfo.firstOrNull { it.index == moved }
        if (seen == null || seen.offset < 0 || seen.offset + seen.size > info.viewportEndOffset) {
            list.scrollToItem((moved - 2).coerceAtLeast(0))
        }
    }
    LazyColumn(
        state = list,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxWidth().testTag("home_settings_lines"),
    ) {
        items(lines, key = { it.key }) { line ->
            line.header?.let {
                Text(
                    text = it,
                    color = PlayerTheme.ContentMuted,
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                    modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 4.dp).dimmedWhilePicking(),
                )
            }
            line.content(page.focusable(line.key))
        }
    }
}

/** A line of the column, with the title of its group if it opens one */
internal class Line(
    val key: String,
    val header: String? = null,
    val content: @Composable (Modifier) -> Unit,
)

/** What the column shows & the windows over it */
internal class PageState {
    var level by mutableStateOf<Level>(Level.Rows)
        private set

    /** The line each level was left from */
    val remembered = mutableMapOf<Level, String>()

    /** Asks for the focus again, also without changing level */
    var tick by mutableIntStateOf(0)
        private set

    var menuRow by mutableStateOf<Int?>(null)
    var panel by mutableStateOf<Panel?>(null)

    /** Where the rows are on screen, for their menu */
    val bounds = mutableStateMapOf<Int, Rect>()

    private val requesters = mutableMapOf<String, FocusRequester>()

    fun requester(key: String) = requesters.getOrPut(key) { FocusRequester() }

    fun focusable(key: String): Modifier =
        Modifier
            .focusRequester(requester(key))
            .testTag(key)

    fun measured(id: Int): Modifier = Modifier.onGloballyPositioned { bounds[id] = it.boundsInWindow() }

    fun open(
        next: Level,
        from: String,
    ) {
        remembered[level] = from
        remembered.remove(next)
        level = next
    }

    fun up() {
        level = level.parent ?: Level.Rows
    }

    fun toRows(focus: String) {
        remembered[Level.Rows] = focus
        level = Level.Rows
        tick++
    }
}
