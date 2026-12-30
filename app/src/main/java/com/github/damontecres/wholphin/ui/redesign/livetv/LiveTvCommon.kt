package com.github.damontecres.wholphin.ui.redesign.livetv

/*
 * Wholphin-Personal redesign: what the parts of the live TV pages share
 */

import android.content.Context
import android.content.res.Resources
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.lifecycle.ViewModel
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.formatTime
import com.github.damontecres.wholphin.ui.roundMinutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import kotlin.time.toKotlinDuration

private const val NOW_EVERY_MS = 15_000L

/** The time it is, moving on also while nobody touches the remote */
@Composable
internal fun rememberNow(clock: () -> LocalDateTime = LocalDateTime::now): State<LocalDateTime> =
    produceState(clock()) {
        while (true) {
            delay(NOW_EVERY_MS)
            value = clock()
        }
    }

internal fun LocalDateTime.isWithin(
    start: LocalDateTime,
    end: LocalDateTime,
): Boolean = !isBefore(start) && isBefore(end)

internal fun timeRange(
    context: Context,
    start: LocalDateTime,
    end: LocalDateTime,
): String = "${formatTime(context, start)} - ${formatTime(context, end)}"

/** "Today", "Tomorrow" or the day of the week & the date */
internal fun dayName(
    context: Context,
    day: LocalDate,
    today: LocalDate,
): String =
    when (day) {
        today -> {
            context.getString(R.string.personal_livetv_today)
        }

        today.plusDays(1) -> {
            context.getString(R.string.personal_livetv_tomorrow)
        }

        else -> {
            DateUtils
                .formatDateTime(
                    context,
                    day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE,
                ).replaceFirstChar { it.uppercase() }
        }
    }

/** How long is left of what is on air */
internal fun timeLeft(
    resources: Resources,
    now: LocalDateTime,
    end: LocalDateTime,
): String =
    resources.getString(
        R.string.time_left,
        resources.formatDuration(
            Duration
                .between(now, end)
                .toKotlinDuration()
                .roundMinutes,
        ),
    )

/** Recording is only offered to who may manage it on the server */
@HiltViewModel
class RecordingRightsViewModel
    @Inject
    constructor(
        private val serverRepository: ServerRepository,
    ) : ViewModel() {
        val canRecord: Boolean
            get() = serverRepository.currentUserDto?.policy?.enableLiveTvManagement == true
    }
