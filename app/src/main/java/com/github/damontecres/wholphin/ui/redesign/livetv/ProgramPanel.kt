package com.github.damontecres.wholphin.ui.redesign.livetv

/*
 * Wholphin-Personal redesign: the window of a program. Full, nothing of the page shows through it
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.playback.personal.PlayerSpinner
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.LongKey
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.dialogs.CenterPanel
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.seasonEpisode
import com.github.damontecres.wholphin.util.DataLoadingState
import java.time.LocalDateTime

/** How much the page behind is darkened */
private const val PAGE_DIM = .8f

@Composable
fun rememberCanRecord(viewModel: RecordingRightsViewModel = hiltViewModel()): Boolean = viewModel.canRecord

/**
 * What the program window of the app does, with the same actions. A command which would do nothing is
 * not there
 *
 * @param onRecord null where a new recording cannot be asked
 */
@Composable
fun ProgramPanel(
    state: DataLoadingState<BaseItem>,
    onDismissRequest: () -> Unit,
    onWatch: (BaseItem) -> Unit,
    onRecord: ((BaseItem, series: Boolean) -> Unit)?,
    onCancelRecord: (BaseItem, series: Boolean) -> Unit,
    canRecord: Boolean = rememberCanRecord(),
    clock: () -> LocalDateTime = LocalDateTime::now,
) {
    CenterPanel(
        onDismiss = onDismissRequest,
        title = (state as? DataLoadingState.Success)?.data?.name,
        width = 440.dp,
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(window) { window?.setDimAmount(PAGE_DIM) }
        when (state) {
            is DataLoadingState.Error -> {
                ErrorMessage(state)
            }

            DataLoadingState.Loading,
            DataLoadingState.Pending,
            -> {
                PlayerSpinner()
            }

            is DataLoadingState.Success<BaseItem> -> {
                Program(state.data, onWatch, onRecord, onCancelRecord, canRecord, clock())
            }
        }
    }
}

@Composable
private fun Program(
    item: BaseItem,
    onWatch: (BaseItem) -> Unit,
    onRecord: ((BaseItem, series: Boolean) -> Unit)?,
    onCancelRecord: (BaseItem, series: Boolean) -> Unit,
    canRecord: Boolean,
    now: LocalDateTime,
) {
    val context = LocalContext.current
    val dto = item.data
    val start = dto.startDate
    val end = dto.endDate
    val series = dto.isSeries == true
    val airing = start != null && end != null && now.isWithin(start, end)
    val recording = dto.timerId.isNotNullOrBlank()
    val seriesRecording = dto.seriesTimerId.isNotNullOrBlank()
    val muted = PlayerTheme.ContentMuted

    if (series) {
        listOfNotNull(dto.seasonEpisode, dto.episodeTitle)
            .joinToString(DATA_SEPARATOR)
            .ifBlank { null }
            ?.let { Text(it, color = muted, fontSize = AppText.Note, lineHeight = AppText.NoteLine, textAlign = TextAlign.Center) }
    }
    val facts =
        listOfNotNull(
            listOfNotNull(dto.channelNumber, dto.channelName).joinToString(DATA_SEPARATOR).ifBlank { null },
            if (start != null && end != null) {
                "${dayName(context, start.toLocalDate(), now.toLocalDate())} ${timeRange(context, start, end)}"
            } else {
                null
            },
            if (airing) timeLeft(context.resources, now, end!!) else null,
        ).joinToString(DATA_SEPARATOR)
    if (facts.isNotEmpty()) {
        Text(facts, color = muted, fontSize = AppText.Note, lineHeight = AppText.NoteLine, textAlign = TextAlign.Center)
    }
    if (airing) {
        val length =
            java.time.Duration
                .between(start, end)
                .seconds
                .coerceAtLeast(1)
        val done =
            (
                java.time.Duration
                    .between(start, now)
                    .seconds
                    .toFloat() / length
            ).coerceIn(0f, 1f)
        Box(Modifier.fillMaxWidth(.75f).height(4.dp).background(PlayerTheme.Content.copy(alpha = .25f), RoundedCornerShape(2.dp))) {
            Box(Modifier.fillMaxWidth(done).height(4.dp).background(PlayerTheme.Content, RoundedCornerShape(2.dp)))
        }
    }

    val watch = airing
    val ended = end != null && !end.isAfter(now)
    val keys =
        if (!canRecord) {
            emptyList()
        } else {
            listOfNotNull(
                // The program itself, only while it has not ended
                when {
                    ended -> {
                        null
                    }

                    recording -> {
                        dto.timerId?.let {
                            ActionKey(
                                icon = R.drawable.personal_ic_close,
                                label = stringResource(R.string.personal_livetv_cancel),
                                testTag = "program_cancel",
                                onClick = { onCancelRecord(item, false) },
                            )
                        }
                    }

                    else -> {
                        onRecord?.let { record ->
                            ActionKey(
                                icon = R.drawable.personal_ic_record,
                                label =
                                    stringResource(
                                        if (series) R.string.personal_livetv_record_episode else R.string.record_program,
                                    ),
                                testTag = "program_record",
                                onClick = { record(item, false) },
                            )
                        }
                    }
                },
                when {
                    !series -> {
                        null
                    }

                    seriesRecording -> {
                        ActionKey(
                            icon = R.drawable.personal_ic_close,
                            label = stringResource(R.string.personal_livetv_cancel_series),
                            testTag = "program_cancel_series",
                            onClick = { onCancelRecord(item, true) },
                        )
                    }

                    else -> {
                        onRecord?.let { record ->
                            ActionKey(
                                icon = R.drawable.personal_ic_record_series,
                                label = stringResource(R.string.record_series),
                                testTag = "program_record_series",
                                onClick = { record(item, true) },
                            )
                        }
                    }
                },
            )
        }

    val first = remember { FocusRequester() }
    LaunchedEffect(item.id) { requestFocusUntilTaken { first } }
    dto.overview?.takeIf { it.isNotBlank() }?.let {
        Text(
            text = it,
            color = PlayerTheme.Content,
            fontSize = AppText.Body,
            lineHeight = AppText.BodyLine,
            textAlign = TextAlign.Center,
            // With no command, the text holds the focus
            modifier = if (!watch && keys.isEmpty()) Modifier.focusRequester(first).focusable() else Modifier,
        )
    }
    if (watch) {
        LongKey(
            label = stringResource(R.string.watch_live),
            onClick = { onWatch(item) },
            playIcon = true,
            modifier = Modifier.fillMaxWidth().focusRequester(first).testTag("program_watch"),
        )
    }
    if (keys.isNotEmpty()) {
        NamedKeys(keys, modifier = if (watch) Modifier else Modifier.focusRequester(first))
    }
}
