package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: a page of settings. The sections on the left, which are the groups of
 * today, and the lines of the focused one on the right. The lines themselves are the caller's
 */

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.preferences.PreferenceGroup
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.library.LeftPress
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.launch

private val SectionsWidth = 230.dp
private val ColumnsGap = 24.dp
private val PreviewListWidth = 360.dp

/** What a panel of this page shares with it, so that one held press of left goes a single level up */
internal val LocalLeftPress = compositionLocalOf { LeftPress() }

/** The lines a group shows now: its own and those whose condition holds, as today */
internal fun <T> PreferenceGroup<T>.visiblePreferences(value: T): List<AppPreference<T, out Any?>> =
    preferences +
        conditionalPreferences
            .filter { it.condition.invoke(value) }
            .map { it.preferences }
            .flatten()

/** A line which belongs to no group, first in the first section */
internal class SettingsExtra(
    val key: String,
    val content: @Composable (Modifier) -> Unit,
)

private class Line(
    val key: String,
    val header: Int?,
    val content: @Composable (Modifier) -> Unit,
)

/** Which section is open and which line each one was left on */
@Stable
private class Position(
    section: Int,
    val lines: HashMap<Int, String>,
) {
    var section by mutableIntStateOf(section)
    val requesters = HashMap<String, FocusRequester>()

    fun requester(key: String) = requesters.getOrPut(key) { FocusRequester() }
}

/**
 * @param value what the settings are now, for the conditions of the groups
 * @param preview kept beside the lines where today there is one; the groups then share one column
 * @param onFocusPreference the preference of the focused line, for the previews which follow it
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun <T> SettingsLayout(
    title: String,
    groups: List<PreferenceGroup<T>>,
    value: () -> T,
    modifier: Modifier = Modifier,
    notice: String? = null,
    extra: SettingsExtra? = null,
    preview: (@Composable (Modifier) -> Unit)? = null,
    onFocusPreference: (AppPreference<T, out Any?>) -> Unit = {},
    row: @Composable (AppPreference<T, out Any?>, Modifier) -> Unit,
) {
    val savedSection = rememberSaveable { mutableIntStateOf(0) }
    val savedLines = rememberSaveable { HashMap<Int, String>() }
    val position = remember { Position(savedSection.intValue, savedLines) }
    val columns = groups.size > 1 && preview == null
    val scope = rememberCoroutineScope()
    val left = remember { LeftPress() }

    val shown by remember(groups) {
        derivedStateOf { groups.map { it.visiblePreferences(value()) } }
    }

    val resources = LocalResources.current

    fun linesOf(section: Int): List<Line> {
        val indexes = if (columns) listOf(section) else groups.indices.toList()
        return buildList {
            if (extra != null && (!columns || section == 0)) add(Line(extra.key, null, extra.content))
            indexes.forEach { index ->
                val header =
                    groups[index].title.takeIf {
                        // One group under its own name needs no heading
                        !columns && (groups.size > 1 || resources.getString(it) != title)
                    }
                shown[index].forEachIndexed { i, pref ->
                    add(
                        Line("${pref.title}:${pref.javaClass.simpleName}", header.takeIf { i == 0 }) { rowModifier ->
                            row(pref, rowModifier.onFocusChanged { if (it.hasFocus) onFocusPreference(pref) })
                        },
                    )
                }
            }
        }
    }

    // Plain reads of the state, so that the columns change with it
    val section = if (columns) position.section.coerceIn(0, groups.lastIndex) else 0
    val lines = linesOf(section)
    val sectionRequesters = remember(groups.size) { List(groups.size) { FocusRequester() } }
    var inLines by remember { mutableStateOf(true) }
    var focused by remember { mutableStateOf("") }

    val listState = remember { HashMap<Int, LazyListState>() }
    val state = rememberLazyListState()
    val currentState = if (columns) listState.getOrPut(section) { LazyListState() } else state

    fun focusLine() {
        scope.launch {
            val key = position.lines[section]
            val index = lines.indexOfFirst { it.key == key }.coerceAtLeast(0)
            val line = lines.getOrNull(index) ?: return@launch
            if (currentState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
                currentState.scrollToItem(index)
                withFrameNanos { }
            }
            position.requester(line.key).tryRequestFocus()
        }
    }

    LaunchedEffect(Unit) { focusLine() }
    // It comes after the page opens: it takes the focus only if nobody has moved, as today
    LaunchedEffect(extra != null) {
        if (extra != null && section == 0 && position.lines[0] == lines.getOrNull(1)?.key && focused == position.lines[0]) {
            position.lines[0] = extra.key
            focusLine()
        }
    }

    val backTo = LocalSettingsBackTo.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val towardsStart = if (rtl) Key.DirectionRight else Key.DirectionLeft
    val towardsEnd = if (rtl) Key.DirectionLeft else Key.DirectionRight

    SettingsBack(
        toSections = { columns && inLines },
        onSections = { sectionRequesters[section].tryRequestFocus() },
    )

    val held = remember { mutableStateOf(false) }
    SelectorHost(modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalLeftPress provides left,
            LocalPreviewInPage provides (preview != null),
            LocalHeldDirection provides held,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .onPreviewKeyEvent {
                            held.value =
                                it.type == KeyEventType.KeyDown &&
                                (it.key == Key.DirectionUp || it.key == Key.DirectionDown)
                            false
                        }.onKeyEvent { left.isSpent(it) && it.key == towardsStart },
            ) {
                Spacer(Modifier.height(PlayerTheme.TopPadding))
                backTo?.let { to ->
                    BackToKey(
                        to,
                        Modifier
                            .padding(start = PlayerTheme.ScreenPadding - BackPadding)
                            .focusProperties { right = FocusRequester.Cancel }
                            .onFocusChanged { if (it.isFocused) inLines = false }
                            .onKeyEvent {
                                // To where it came from, not to what is nearest
                                if (it.key != Key.DirectionDown) return@onKeyEvent false
                                if (it.type == KeyEventType.KeyDown) {
                                    if (columns) sectionRequesters[section].tryRequestFocus() else focusLine()
                                }
                                true
                            },
                    )
                    Spacer(Modifier.height(4.dp))
                }
                // Only words: here the menu opens with its own key alone
                Text(
                    text = title,
                    color = PlayerTheme.Content,
                    fontSize = AppText.Heading,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = PlayerTheme.ScreenPadding),
                )
                Spacer(Modifier.height(12.dp))
                notice?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = AppText.Body,
                        modifier = Modifier.padding(horizontal = PlayerTheme.ScreenPadding, vertical = 4.dp),
                    )
                }
                Row(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(start = PlayerTheme.ScreenPadding, end = PlayerTheme.ScreenPadding),
                ) {
                    if (columns) {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier =
                                Modifier
                                    .width(SectionsWidth)
                                    .fillMaxHeight()
                                    .focusProperties {
                                        onExit = {
                                            if (requestedFocusDirection == FocusDirection.Down) cancelFocusChange()
                                        }
                                    }.focusGroup()
                                    .onKeyEvent {
                                        if (it.key != towardsEnd) return@onKeyEvent false
                                        if (it.type == KeyEventType.KeyDown) focusLine()
                                        true
                                    },
                        ) {
                            itemsIndexed(groups) { index, group ->
                                // A group with nothing to set now is not offered
                                if (shown[index].isEmpty()) return@itemsIndexed
                                SectionItem(
                                    title = stringResource(group.title),
                                    open = index == section,
                                    onClick = { focusLine() },
                                    modifier =
                                        Modifier
                                            .focusRequester(sectionRequesters[index])
                                            .testTag("section_$index")
                                            .onFocusChanged {
                                                if (it.isFocused) {
                                                    position.section = index
                                                    savedSection.intValue = index
                                                    inLines = false
                                                    focused = "section_$index"
                                                }
                                            },
                                )
                            }
                        }
                        Spacer(Modifier.width(ColumnsGap))
                    }
                    if (preview != null) {
                        preview(Modifier.weight(1f).fillMaxHeight().padding(bottom = 24.dp))
                        Spacer(Modifier.width(ColumnsGap))
                    }
                    key(section) {
                        LazyColumn(
                            state = currentState,
                            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier =
                                Modifier
                                    .then(if (preview != null) Modifier.width(PreviewListWidth) else Modifier.weight(1f))
                                    .fillMaxHeight()
                                    .focusProperties {
                                        onExit = {
                                            val kept =
                                                requestedFocusDirection == FocusDirection.Down ||
                                                    (preview == null && requestedFocusDirection == FocusDirection.Right)
                                            if (kept) cancelFocusChange()
                                        }
                                    }.focusGroup()
                                    .onKeyEvent {
                                        // Always back to the sections: no line uses it
                                        if (!columns || it.key != towardsStart) return@onKeyEvent false
                                        if (it.type == KeyEventType.KeyDown && !left.isSpent(it)) {
                                            sectionRequesters[section].tryRequestFocus()
                                        }
                                        true
                                    }.testTag("settings_lines"),
                        ) {
                            itemsIndexed(lines, key = { _, line -> line.key }) { _, line ->
                                Column(Modifier.fillMaxWidth()) {
                                    line.header?.let {
                                        Text(
                                            text = stringResource(it),
                                            color = PlayerTheme.ContentMuted,
                                            fontSize = AppText.Note,
                                            lineHeight = AppText.NoteLine,
                                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp).dimmedWhilePicking(),
                                        )
                                    }
                                    line.content(
                                        Modifier
                                            .focusRequester(position.requester(line.key))
                                            .onFocusChanged {
                                                if (it.hasFocus) {
                                                    position.lines[section] = line.key
                                                    inLines = true
                                                    focused = line.key
                                                }
                                            },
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

/**
 * From the lines Back goes to the sections, where there are any; from there it leaves the page. On its
 * own, so that a moving focus does not compose the page again
 */
@Composable
private fun SettingsBack(
    toSections: () -> Boolean,
    onSections: () -> Unit,
) {
    val inLines by remember { derivedStateOf { toSections() } }
    BackHandler(enabled = inLines) { onSections() }
}

@Composable
private fun SectionItem(
    title: String,
    open: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.border
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = if (open) PlayerTheme.Content else PlayerTheme.ContentMuted,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier.fillMaxWidth().dimmedWhilePicking(),
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp)
                    .drawBehind {
                        if (open) {
                            val width = 3.dp.toPx()
                            val x = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(x, size.height * .2f),
                                size = Size(width, size.height * .6f),
                                cornerRadius = CornerRadius(width / 2),
                            )
                        }
                    }.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = title,
                fontSize = AppText.Body,
                fontWeight = if (open) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}
