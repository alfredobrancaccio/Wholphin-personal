package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: a number of the settings. Never changed in its line: a list when the
 * values are few, otherwise a large number moved by up & down
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.tryRequestFocus

/** More values than these do not fit in the panel: the number takes the place of the list */
private const val LIST_MAX = 13

/** All the values from [min] to [max], or null if they are too many for a list */
internal fun valueList(
    value: Long,
    min: Long,
    max: Long,
    interval: Int,
): List<Long>? {
    if ((max - min) / interval + 1 > LIST_MAX) return null
    // The last step may be shorter, and what is saved may be between two of them
    val all = (min..max step interval.toLong()).toList() + max
    return (if (value in min..max) all + value else all).distinct().sorted()
}

/** Held, the number goes faster & faster: how many steps each repeat of the key is */
internal fun stepsAt(repeat: Int): Int =
    when {
        repeat < 10 -> 1
        repeat < 25 -> 2
        repeat < 50 -> 4
        else -> 8
    }

@Composable
internal fun ValueRow(
    title: String,
    label: (Long) -> String,
    value: Long,
    min: Long,
    max: Long,
    interval: Int,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    SettingRow(
        title = title,
        description = description,
        onClick = { open = true },
        opensPanel = true,
        modifier = modifier,
        trailing = { RowValue(label(value)) },
    )
    if (!open) return
    val list = remember { valueList(value, min, max, interval) }
    if (list != null) {
        ChoicePanel(
            title = title,
            options = list.map(label),
            selected = list.indexOf(value),
            onSelect = { onChange(list[it]) },
            onDismiss = { open = false },
        )
    } else {
        NumberPanel(
            title = title,
            label = label,
            initial = value,
            min = min,
            max = max,
            interval = interval,
            onChange = onChange,
            onDismiss = { open = false },
        )
    }
}

/** Up is more, down is less: each change is saved at once. OK, left & Back close it */
@Composable
private fun NumberPanel(
    title: String,
    label: (Long) -> String,
    initial: Long,
    min: Long,
    max: Long,
    interval: Int,
    onChange: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    // Its own: what has been saved comes back later than the next press
    var current by remember { mutableLongStateOf(initial) }
    val focus = remember { FocusRequester() }
    val ok = remember { booleanArrayOf(false) }
    LaunchedEffect(Unit) { focus.tryRequestFocus() }
    SidePanel(title = title, onBack = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp)
                    .focusRequester(focus)
                    .onKeyEvent {
                        val down = it.type == KeyEventType.KeyDown
                        val repeat = it.nativeKeyEvent.repeatCount
                        when (it.key) {
                            Key.DirectionUp, Key.DirectionDown -> {
                                if (down) {
                                    val steps = stepsAt(repeat) * interval.toLong()
                                    val next = (current + if (it.key == Key.DirectionUp) steps else -steps).coerceIn(min, max)
                                    if (next != current) {
                                        current = next
                                        onChange(next)
                                    }
                                }
                                true
                            }

                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                // The whole press belongs to the panel: nothing of it is left to the line
                                if (down) {
                                    ok[0] = true
                                } else if (ok[0]) {
                                    onDismiss()
                                }
                                true
                            }

                            else -> {
                                false
                            }
                        }
                    }.semantics { stateDescription = label(current) }
                    .focusable()
                    .testTag("number_panel"),
        ) {
            Limit(stringResource(R.string.personal_most, label(max)))
            Arrow(up = true, on = current < max)
            BigValue(label(current))
            Arrow(up = false, on = current > min)
            Limit(stringResource(R.string.personal_least, label(min)))
        }
    }
}

@Composable
private fun Limit(text: String) {
    Text(
        text = text,
        color = PlayerTheme.ContentMuted,
        fontSize = AppText.Note,
        lineHeight = AppText.NoteLine,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun Arrow(
    up: Boolean,
    on: Boolean,
) {
    Icon(
        painter = painterResource(R.drawable.personal_ic_chevron),
        contentDescription = null,
        tint = PlayerTheme.Content,
        modifier = Modifier.size(24.dp).rotate(if (up) -90f else 90f).alpha(if (on) 1f else .25f),
    )
}

private val numberFirst = Regex("""^([\d.,]+)\s*(.*)$""")

/** The number large, its unit below it. Words, such as Disabled, are a little smaller */
@Composable
private fun BigValue(text: String) {
    val parts = numberFirst.find(text)?.groupValues
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = parts?.get(1) ?: text,
            // Digits all as wide: they stay in place while the number runs
            style =
                AppText
                    .title(if (parts != null) AppText.Title else AppText.Heading)
                    .copy(fontFeatureSettings = "tnum", lineHeight = AppText.Title),
            color = PlayerTheme.Content,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("number"),
        )
        Text(
            text = parts?.get(2).orEmpty(),
            color = PlayerTheme.Content,
            fontSize = AppText.Body,
            lineHeight = AppText.BodyLine,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}
