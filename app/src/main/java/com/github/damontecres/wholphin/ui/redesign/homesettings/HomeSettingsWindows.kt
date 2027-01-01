package com.github.damontecres.wholphin.ui.redesign.homesettings

/*
 * Wholphin-Personal redesign: the windows over "Customize Home": the menu of a row, beside it, the
 * values of a setting, the questions & the few things which have their own content
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.filterOptionsFor
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.services.FilterOptionCache
import com.github.damontecres.wholphin.ui.formatDateTime
import com.github.damontecres.wholphin.ui.main.settings.HomePageSettingsState
import com.github.damontecres.wholphin.ui.main.settings.HomeSettingsViewModel
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.ui.main.settings.MoveDirection
import com.github.damontecres.wholphin.ui.main.settings.RemovedNextUpContentViewModel
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.preferences.StringInput
import com.github.damontecres.wholphin.ui.redesign.CoverImage
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.PressedElement
import com.github.damontecres.wholphin.ui.redesign.dialogs.CenterPanel
import com.github.damontecres.wholphin.ui.redesign.dialogs.ConfirmPanel
import com.github.damontecres.wholphin.ui.redesign.dialogs.backGoesUp
import com.github.damontecres.wholphin.ui.redesign.library.FilterPanel
import com.github.damontecres.wholphin.ui.redesign.library.LeftPress
import com.github.damontecres.wholphin.ui.redesign.menuKey
import com.github.damontecres.wholphin.ui.redesign.menuRoom
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.redesign.settings.ChoicePanel
import com.github.damontecres.wholphin.ui.redesign.settings.PanelButton
import com.github.damontecres.wholphin.ui.redesign.settings.SidePanel
import com.github.damontecres.wholphin.ui.redesign.settings.TextPanel
import com.github.damontecres.wholphin.ui.search.SearchForDialog
import com.github.damontecres.wholphin.util.DataLoadingState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import org.jellyfin.sdk.model.api.BaseItemKind
import javax.inject.Inject

/** What is over the page */
internal sealed interface Panel {
    class Choice(
        val title: String,
        val options: List<String>,
        val selected: Int,
        val onSelect: (Int) -> Unit,
    ) : Panel

    class Text(
        val input: StringInput,
    ) : Panel

    class Confirm(
        val body: Int,
        val onConfirm: () -> Unit,
    ) : Panel

    class Filter(
        val rowId: Int,
        val library: Library?,
    ) : Panel

    class Search(
        val kind: BaseItemKind,
    ) : Panel

    data object Removed : Panel
}

@Composable
internal fun PageState.Panels(
    state: HomePageSettingsState,
    viewModel: HomeSettingsViewModel,
    onAdd: (() -> Job) -> Unit,
) {
    val close = { panel = null }
    when (val open = panel) {
        is Panel.Choice -> {
            ChoicePanel(open.title, open.options, open.selected, open.onSelect, close)
        }

        is Panel.Text -> {
            TextPanel(open.input, close)
        }

        is Panel.Confirm -> {
            ConfirmPanel(
                title = stringResource(R.string.confirm),
                body = stringResource(open.body),
                onCancel = close,
                onConfirm = {
                    close()
                    open.onConfirm()
                },
            )
        }

        is Panel.Filter -> {
            val row = state.rows.firstOrNull { it.id == open.rowId }
            val config = row?.config as? HomeRowConfig.ByParent
            if (row != null && config != null) {
                val values: FilterValuesViewModel = hiltViewModel()
                val filters = filterOptionsFor(open.library?.collectionType)
                FilterPanel(
                    top = 72.dp,
                    filterOptions = filters,
                    current = config.filter,
                    cleared = config.filter.delete(filters),
                    values = { values.cache.getFilterOptionValues(open.library?.itemId, it) },
                    onChange = { viewModel.onConfigChange(row, config.copy(filter = it)) },
                    onDismissRequest = close,
                    left = remember { LeftPress() },
                )
            }
        }

        is Panel.Search -> {
            SearchForDialog(
                onDismissRequest = close,
                searchType = open.kind,
                onClick = {
                    close()
                    onAdd { viewModel.addRow(open.kind, it) }
                },
            )
        }

        Panel.Removed -> {
            RemovedNextUpPanel(close)
        }

        null -> {}
    }
}

/** The values a filter of a row can take */
@HiltViewModel
class FilterValuesViewModel
    @Inject
    constructor(
        val cache: FilterOptionCache,
    ) : ViewModel()

/** The series removed from Next up: OK lets one back */
@Composable
private fun RemovedNextUpPanel(
    onDismiss: () -> Unit,
    viewModel: RemovedNextUpContentViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SidePanel(title = stringResource(R.string.personal_home_removed_next_up), onBack = onDismiss) {
        val loading = state.loading
        val series = (loading as? DataLoadingState.Success)?.data.orEmpty()
        val rows =
            series.map { item ->
                PanelRow(
                    title = item.series.title ?: item.series.id.toString(),
                    secondary = formatDateTime(item.datetime),
                    image = {
                        CoverImage(model = item.imageUrl, contentDescription = null, modifier = Modifier.size(32.dp, 48.dp))
                    },
                    endIcon = R.drawable.personal_ic_delete,
                    onClick = { if (state.removedEnabled) viewModel.remove(item) },
                )
            }
        if (rows.isEmpty()) {
            val message =
                when (loading) {
                    is DataLoadingState.Success -> stringResource(R.string.no_results)
                    is DataLoadingState.Error -> loading.message ?: stringResource(R.string.unknown)
                    else -> stringResource(R.string.loading)
                }
            // Keeps the focus in the panel
            PanelList(listOf(PanelRow(title = message, onClick = onDismiss)))
        } else {
            PanelList(rows)
        }
    }
}

/** Leaving with changes: what to do with them */
@Composable
internal fun SaveDialog(
    onDismiss: () -> Unit,
    onSaveLocal: () -> Unit,
    onSaveServer: () -> Unit,
    onDiscard: () -> Unit,
) {
    CenterPanel(onDismiss = onDismiss, title = stringResource(R.string.save)) {
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { requestFocusUntilTaken { first } }
        PanelButton(stringResource(R.string.save_to_local), onSaveLocal, Modifier.fillMaxWidth().focusRequester(first))
        PanelButton(stringResource(R.string.save_to_server), onSaveServer, Modifier.fillMaxWidth())
        PanelButton(stringResource(R.string.personal_home_discard), onDiscard, Modifier.fillMaxWidth())
    }
}

private val MenuWidth = 208.dp
private val Shade = Color.Black.copy(alpha = .45f)

/**
 * Beside its row, which stays in sight as the preview does: only the column of the rows steps back.
 * Moving keeps it open & it follows the row
 */
@Composable
internal fun HomeRowMenu(
    bounds: Rect,
    first: Boolean,
    last: Boolean,
    only: Boolean,
    onMove: (MoveDirection) -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setDimAmount(0f)
            window?.setWindowAnimations(0)
        }

        @Composable
        fun entry(
            tag: String,
            title: Int,
            icon: Int,
            faint: Boolean = false,
            submenu: Boolean = false,
            onClick: () -> Unit,
        ) = PanelRow(
            title = stringResource(title),
            image = { Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp)) },
            faint = faint,
            submenu = submenu,
            testTag = tag,
            onClick = { if (!faint) onClick() },
        )
        val rows =
            listOf(
                entry("row_up", R.string.personal_home_move_up, R.drawable.personal_ic_move_up, faint = first) {
                    onMove(MoveDirection.UP)
                },
                entry("row_down", R.string.personal_home_move_down, R.drawable.personal_ic_move_down, faint = last) {
                    onMove(MoveDirection.DOWN)
                },
                entry("row_edit", R.string.personal_home_edit, R.drawable.personal_ic_settings, submenu = true, onClick = onEdit),
                entry("row_remove", R.string.personal_home_remove, R.drawable.personal_ic_delete, faint = only, onClick = onRemove),
            )
        Layout(
            content = {
                Box(
                    Modifier
                        .menuKey(onClose = onDismiss)
                        .width(MenuWidth)
                        .background(LocalPageColors.current.panel, PlayerTheme.PanelShape)
                        .backGoesUp(onDismiss)
                        .focusGroup()
                        .padding(6.dp)
                        .testTag("home_row_menu"),
                ) {
                    PanelList(rows, initialIndex = 0)
                }
            },
            modifier =
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        // The row stays lit, in its own shape
                        val lit =
                            Path().apply {
                                addOutline(PlayerTheme.RowShape.createOutline(bounds.size, layoutDirection, this@drawWithCache))
                                translate(bounds.topLeft)
                            }
                        // Fading out, so no edge shows where the preview starts
                        val end = PreviewStart.toPx()
                        val shade =
                            Brush.horizontalGradient(.75f to Shade, 1f to Color.Transparent, startX = 0f, endX = end)
                        onDrawBehind {
                            clipPath(lit, ClipOp.Difference) {
                                drawRect(shade, size = Size(end, size.height))
                            }
                        }
                    },
        ) { measurables, constraints ->
            val screen = IntSize(constraints.maxWidth, constraints.maxHeight)
            val element = bounds.roundToIntRect()
            val room =
                menuRoom(PressedElement(element, emptyList()), MenuWidth.roundToPx(), screen, 24.dp.roundToPx(), 12.dp.roundToPx())
            val placeable = measurables.single().measure(Constraints(maxWidth = MenuWidth.roundToPx(), maxHeight = constraints.maxHeight))
            val top = room.top(element, placeable.height)
            layout(screen.width, screen.height) { placeable.place(room.x, top) }
        }
    }
}
