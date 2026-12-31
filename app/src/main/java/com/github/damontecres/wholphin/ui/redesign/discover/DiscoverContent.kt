package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: what the movie & series pages of Discover share, without their data
 * source. The structure is the one of the new movie page
 */

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.Trailer
import com.github.damontecres.wholphin.ui.components.TrailerDialog
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.CommandRow
import com.github.damontecres.wholphin.ui.redesign.DiscoverStory
import com.github.damontecres.wholphin.ui.redesign.LiftLayout
import com.github.damontecres.wholphin.ui.redesign.LiftPlaces
import com.github.damontecres.wholphin.ui.redesign.LongKey
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PageStart
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.StoryLevel
import com.github.damontecres.wholphin.ui.redesign.library.LeftPress
import com.github.damontecres.wholphin.ui.redesign.pageVeil
import com.github.damontecres.wholphin.ui.redesign.rememberFocusMemory
import com.github.damontecres.wholphin.ui.redesign.rememberRested
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.tryRequestFocus

/** A Discover title as its page shows it */
internal data class DiscoverDetail(
    val title: String,
    val series: Boolean,
    val availability: SeerrAvailability,
    val canRequest: Boolean,
    val canCancel: Boolean,
    val canManageBlocklist: Boolean,
    val logoUrl: String? = null,
    val tagline: String? = null,
    val plot: String? = null,
    /** Genres & director */
    val credits: String? = null,
    /** Date, time & age */
    val facts: List<String> = emptyList(),
    val audienceRating: Float? = null,
    val criticRating: Float? = null,
    val trailers: List<Trailer> = emptyList(),
    val people: List<DiscoverItem> = emptyList(),
    val similar: List<DiscoverItem> = emptyList(),
    val recommended: List<DiscoverItem> = emptyList(),
)

internal data class DiscoverActions(
    /** The request panel is opening: get what it offers */
    val onRequest: () -> Unit,
    val onGoTo: () -> Unit,
    val onCancel: () -> Unit,
    val onToggleBlocklist: () -> Unit,
    val onTrailer: (Trailer) -> Unit,
    val onShowOverview: () -> Unit,
    val onClickItem: (DiscoverItem) -> Unit,
)

private const val MAIN = "main"
private const val PLOT = "plot"

private enum class Panel { REQUEST, CANCEL, EXCLUDE }

/**
 * @param requestPanel shown after the request button, it calls `sent` once the request is on its way
 */
@Composable
internal fun DiscoverDetailContent(
    detail: DiscoverDetail,
    showLogos: Boolean,
    actions: DiscoverActions,
    requestPanel: @Composable (sent: () -> Unit, dismiss: () -> Unit, left: LeftPress) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: @Composable () -> Unit = {},
) {
    val memory = rememberFocusMemory(MAIN)
    val main = remember { FocusRequester() }
    val requestKey = remember { FocusRequester() }
    val cancelKey = remember { FocusRequester() }
    val excludeKey = remember { FocusRequester() }
    // What had the focus may be gone: never leave the page without one
    LaunchedEffect(Unit) {
        if (!memory.restoreFocus()) requestFocusUntilTaken { main }
    }

    var panel by remember { mutableStateOf<Panel?>(null) }
    var opener by remember { mutableStateOf(main) }
    var showTrailers by remember { mutableStateOf(false) }
    val left = remember { LeftPress() }

    fun open(
        which: Panel,
        from: FocusRequester,
    ) {
        opener = from
        panel = which
        if (which == Panel.REQUEST) actions.onRequest()
    }

    /** Closed without doing anything: back where it was opened from */
    fun dismiss() {
        panel = null
        if (!opener.tryRequestFocus()) main.tryRequestFocus()
    }

    /** Something was done: the state changes on the main button, and its key may go away */
    fun done() {
        panel = null
        main.tryRequestFocus()
    }

    val button = mainButton(detail.availability, detail.series, detail.canRequest, detail.canManageBlocklist)
    val keys =
        buildList {
            if (hasRequestKey(detail.availability)) {
                add(
                    ActionKey(
                        icon = R.drawable.personal_ic_request,
                        label = stringResource(R.string.request),
                        testTag = "control_request",
                        modifier = Modifier.focusRequester(requestKey),
                    ) { open(Panel.REQUEST, requestKey) },
                )
            }
            if (detail.canCancel) {
                add(
                    ActionKey(
                        icon = R.drawable.personal_ic_cancel_request,
                        label = stringResource(R.string.personal_discover_cancel_request),
                        testTag = "control_cancel",
                        modifier = Modifier.focusRequester(cancelKey),
                    ) { open(Panel.CANCEL, cancelKey) },
                )
            }
            if (hasExcludeKey(detail.availability, detail.canManageBlocklist)) {
                add(
                    ActionKey(
                        icon = R.drawable.personal_ic_excluded,
                        label = stringResource(R.string.personal_discover_exclude),
                        testTag = "control_exclude",
                        modifier = Modifier.focusRequester(excludeKey),
                    ) { open(Panel.EXCLUDE, excludeKey) },
                )
            }
            if (detail.trailers.isNotEmpty()) {
                add(
                    ActionKey(
                        icon = R.drawable.personal_ic_trailer,
                        label = stringResource(if (detail.trailers.size == 1) R.string.play_trailer else R.string.trailers_title),
                        testTag = "control_trailer",
                    ) {
                        if (detail.trailers.size == 1) actions.onTrailer(detail.trailers.first()) else showTrailers = true
                    },
                )
            }
        }.map { it.copy(modifier = it.modifier.then(memory.element(it.testTag))) }

    // A key can disappear under the focus, when the state of the title changes
    val tags = keys.map { it.testTag }
    LaunchedEffect(tags) {
        if (memory.focused.startsWith("control_") && memory.focused !in tags) main.tryRequestFocus()
    }

    val rowKeys = remember { RowKeys() }
    val suffix =
        rowKeys.suffix(
            listOf(detail.people.isNotEmpty(), detail.similar.isNotEmpty(), detail.recommended.isNotEmpty()),
            inRows = ':' in memory.focused,
        )
    val rows =
        buildList {
            if (detail.people.isNotEmpty()) {
                add(discoverPeopleRow(detail.people, memory, actions.onClickItem, "people$suffix"))
            }
            if (detail.similar.isNotEmpty()) {
                add(
                    discoverTitlesRow(
                        key = "similar",
                        title = stringResource(R.string.more_like_this),
                        items = detail.similar,
                        memory = memory,
                        showLogos = showLogos,
                        onClick = actions.onClickItem,
                        rowKey = "similar$suffix",
                    ),
                )
            }
            if (detail.recommended.isNotEmpty()) {
                add(
                    discoverTitlesRow(
                        key = "recommended",
                        title = stringResource(R.string.recommended),
                        items = detail.recommended,
                        memory = memory,
                        showLogos = showLogos,
                        onClick = actions.onClickItem,
                        rowKey = "recommended$suffix",
                    ),
                )
            }
        }

    val towardsStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
    LiftLayout(
        rows = rows,
        places = LiftPlaces.Movie,
        // Left held after closing a panel must not move on the page under it
        modifier = modifier.pageVeil(PageVeil.Movie).onPreviewKeyEvent { it.key == towardsStart && left.isSpent(it) },
        backdrop = { backdrop() },
        start = PageStart(toStart = { main.tryRequestFocus() }),
        story = { lifted, level ->
            if (lifted) {
                RowStory(detail, memory.focused, showLogos, level)
            } else {
                Story(
                    title = detail.title,
                    compact = false,
                    level = level,
                    logoUrl = detail.logoUrl.takeIf { showLogos },
                    tagline = detail.tagline,
                    plot = detail.plot,
                    onClickPlot = actions.onShowOverview,
                    plotModifier = memory.element(PLOT),
                    credits = detail.credits,
                    details = { DetailsLine(detail) },
                )
            }
        },
        controls = {
            CommandRow(null) {
                MainButtonView(
                    button = button,
                    onClick = {
                        when (button.action) {
                            MainAction.REQUEST -> {
                                open(Panel.REQUEST, main)
                            }

                            MainAction.GO_TO -> {
                                actions.onGoTo()
                            }

                            MainAction.UNBLOCK -> {
                                actions.onToggleBlocklist()
                            }

                            MainAction.NONE -> {}
                        }
                    },
                    modifier = Modifier.focusRequester(main).then(memory.element(MAIN)),
                )
                // The page sends it to the main button, see above
                NamedKeys(keys, keepsFocus = false)
            }
        },
    )

    when (panel) {
        Panel.REQUEST -> {
            requestPanel(::done, ::dismiss, left)
        }

        Panel.CANCEL -> {
            ConfirmPanel(
                title = stringResource(R.string.personal_discover_cancel_title),
                keep = stringResource(R.string.personal_discover_cancel_keep),
                confirm = stringResource(R.string.personal_discover_cancel_request),
                onConfirm = {
                    done()
                    actions.onCancel()
                },
                onDismissRequest = ::dismiss,
                left = left,
            )
        }

        Panel.EXCLUDE -> {
            ConfirmPanel(
                title = stringResource(R.string.personal_discover_exclude_title),
                keep = stringResource(R.string.personal_discover_exclude_keep),
                confirm = stringResource(R.string.personal_discover_exclude),
                onConfirm = {
                    done()
                    actions.onToggleBlocklist()
                },
                onDismissRequest = ::dismiss,
                left = left,
            )
        }

        null -> {}
    }
    if (showTrailers) {
        TrailerDialog(
            onDismissRequest = { showTrailers = false },
            trailers = detail.trailers,
            onClick = actions.onTrailer,
        )
    }
}

/**
 * The rows arrive one by one. A lazy list keeps in sight the row it was showing, so one arriving
 * before it while the focus is on the commands would end up above the screen: then the rows get new
 * keys and the list stays at its start. With the focus on a row the keys never change
 */
private class RowKeys {
    private var present: List<Boolean>? = null
    private var generation = 0

    fun suffix(
        now: List<Boolean>,
        inRows: Boolean,
    ): String {
        if (present != null && present != now && !inRows) generation++
        present = now
        return if (generation == 0) "" else "@$generation"
    }
}

/** Its place is kept while empty: ratings arrive later and nothing must move */
@Composable
private fun DetailsLine(detail: DiscoverDetail) {
    Box(Modifier.heightIn(min = 23.dp)) {
        DiscoverData(
            words = detail.facts,
            availability = detail.availability,
            audience = detail.audienceRating,
            critic = detail.criticRating,
        )
    }
}

/** The story while a row has the focus. People belong to the open title, which stays above */
@Composable
private fun RowStory(
    detail: DiscoverDetail,
    focused: String,
    showLogos: Boolean,
    level: StoryLevel,
) {
    val row = focused.substringBefore(':')
    val index = focused.substringAfter(':', "").toIntOrNull() ?: 0
    val rested = rememberRested(focused)
    when (row) {
        "people" -> {
            Story(
                title = detail.title,
                compact = true,
                level = level,
                logoUrl = detail.logoUrl.takeIf { showLogos },
                plot = detail.plot,
                details = { DetailsLine(detail) },
            )
        }

        "similar" -> {
            detail.similar.getOrNull(index)?.let { DiscoverStory(it, showLogos, rested, level) }
        }

        "recommended" -> {
            detail.recommended.getOrNull(index)?.let { DiscoverStory(it, showLogos, rested, level) }
        }
    }
}

/**
 * The button in the place of Resume, with the same shape. Without an action it is faint, but it can
 * still be focused: the focus always has somewhere to be
 */
@Composable
private fun MainButtonView(
    button: MainButton,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val faint = button.action == MainAction.NONE
    LongKey(
        label = stringResource(button.label),
        icon = button.icon,
        onClick = onClick,
        modifier = modifier.alpha(if (faint) FAINT else 1f).testTag(if (faint) "main_button_faint" else "main_button"),
    )
}

private const val FAINT = .55f
