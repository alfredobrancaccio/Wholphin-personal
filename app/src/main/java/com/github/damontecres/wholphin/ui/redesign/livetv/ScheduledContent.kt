package com.github.damontecres.wholphin.ui.redesign.livetv

/*
 * Wholphin-Personal redesign: the scheduled recordings, with what the app's page does
 */

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.seasonEpisode
import org.jellyfin.sdk.model.api.ImageType
import java.time.LocalDate
import java.time.LocalDateTime

private sealed interface ScheduledLine {
    data class Day(
        val name: String,
    ) : ScheduledLine

    data class Recording(
        val item: BaseItem,
        val number: Int,
    ) : ScheduledLine
}

/**
 * @param emptyFocus where the focus goes with nothing to choose
 */
@Composable
internal fun ScheduledContent(
    active: List<BaseItem>,
    scheduled: Map<LocalDate, List<BaseItem>>,
    now: LocalDateTime,
    emptyFocus: FocusRequester,
    onClick: (BaseItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mainMenu = LocalMainMenu.current
    if (active.isEmpty() && scheduled.isEmpty()) {
        LaunchedEffect(Unit) { requestFocusUntilTaken(left = { mainMenu?.isOpen == true }) { emptyFocus } }
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.no_scheduled_recordings),
                color = PlayerTheme.ContentMuted,
                fontSize = AppText.Body,
            )
        }
        return
    }
    val nowName = stringResource(R.string.active_recordings)
    val lines =
        remember(active, scheduled, now.toLocalDate()) {
            var number = 0
            buildList {
                if (active.isNotEmpty()) {
                    add(ScheduledLine.Day(nowName))
                    active.forEach { add(ScheduledLine.Recording(it, number++)) }
                }
                scheduled.keys.sorted().forEach { day ->
                    add(ScheduledLine.Day(dayName(context, day, now.toLocalDate())))
                    scheduled[day].orEmpty().forEach { add(ScheduledLine.Recording(it, number++)) }
                }
            }
        }
    val count = active.size + scheduled.values.sumOf { it.size }
    var focused by rememberSaveable { mutableIntStateOf(0) }
    var inside by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }
    val state = rememberLazyListState()
    val requester = remember { FocusRequester() }
    // On entering, & when the list changes under the focus, such as after cancelling
    LaunchedEffect(lines) {
        if (entered && !inside) return@LaunchedEffect
        entered = true
        focused = focused.coerceIn(0, count - 1)
        val line = lines.indexOfFirst { it is ScheduledLine.Recording && it.number == focused }
        if (state.layoutInfo.visibleItemsInfo.none { it.index == line }) state.scrollToItem((line - 1).coerceAtLeast(0))
        requestFocusUntilTaken(left = { mainMenu?.isOpen == true }) { requester }
    }
    LazyColumn(
        state = state,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(start = PlayerTheme.ScreenPadding, end = PlayerTheme.ScreenPadding, top = 8.dp, bottom = 32.dp),
        modifier = modifier.fillMaxSize().onFocusChanged { inside = it.hasFocus }.testTag("scheduled"),
    ) {
        items(lines.size) { index ->
            when (val line = lines[index]) {
                is ScheduledLine.Day -> {
                    Text(
                        text = line.name,
                        color = PlayerTheme.Content,
                        fontSize = AppText.Heading,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }

                is ScheduledLine.Recording -> {
                    ScheduledRow(
                        item = line.item,
                        onClick = { onClick(line.item) },
                        modifier =
                            (if (line.number == focused) Modifier.focusRequester(requester) else Modifier)
                                .onFocusChanged { if (it.isFocused) focused = line.number }
                                .testTag("recording_${line.number}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduledRow(
    item: BaseItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dto = item.data
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = PlayerTheme.Content.copy(alpha = 0f),
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            val content = LocalContentColor.current
            AsyncImage(
                model = LocalImageUrlService.current.rememberImageUrl(item, ImageType.PRIMARY),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(width = 112.dp, height = 63.dp)
                        .clip(PlayerTheme.ImageShape),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.title.orEmpty(),
                    fontSize = AppText.Body,
                    lineHeight = AppText.BodyLine,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val episode =
                    if (dto.isSeries == true) {
                        listOfNotNull(dto.seasonEpisode, dto.episodeTitle).joinToString(DATA_SEPARATOR)
                    } else {
                        ""
                    }
                val start = dto.startDate
                val end = dto.endDate
                listOf(
                    episode,
                    listOfNotNull(
                        dto.channelName,
                        if (start != null && end != null) timeRange(context, start, end) else null,
                    ).joinToString(DATA_SEPARATOR),
                ).filter { it.isNotBlank() }.forEach {
                    Text(
                        text = it,
                        color = content.copy(alpha = .7f),
                        fontSize = AppText.Note,
                        lineHeight = AppText.NoteLine,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            RecordingMark(
                recording = dto.timerId.isNotNullOrBlank(),
                series = dto.seriesTimerId.isNotNullOrBlank(),
            )
        }
    }
}
