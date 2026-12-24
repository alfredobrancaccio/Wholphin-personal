package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: the line of each kind of preference, with the same title, words, values
 * & effect as ComposablePreference. A line reads its own value only, so a change composes it alone
 */

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppChoicePreference
import com.github.damontecres.wholphin.preferences.AppClickablePreference
import com.github.damontecres.wholphin.preferences.AppDestinationPreference
import com.github.damontecres.wholphin.preferences.AppMultiChoicePreference
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppSliderPreference
import com.github.damontecres.wholphin.preferences.AppStringPreference
import com.github.damontecres.wholphin.preferences.AppSwitchPreference
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.preferences.StringInput
import java.io.File

/** The line of [preference] in a page whose settings are [settings] */
@Suppress("UNCHECKED_CAST")
@Composable
internal fun <S : Any> SettingItem(
    preference: AppPreference<S, out Any?>,
    settings: () -> S,
    onChange: (AppPreference<S, Any>, Any) -> Unit,
    onNavigate: (Destination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pref = preference as AppPreference<S, Any>
    val context = LocalContext.current
    val read by rememberUpdatedState(settings)
    val value by remember(pref) { derivedStateOf { pref.getter.invoke(read()) } }
    val title = stringResource(pref.title)
    val change = { newValue: Any -> onChange(pref, newValue) }

    when (pref) {
        AppPreference.MpvConfFile -> {
            var input by remember { mutableStateOf<StringInput?>(null) }
            SettingRow(
                title = title,
                description = pref.summary(context, value),
                onClick = {
                    val confFile = File(context.filesDir, "mpv.conf")
                    input =
                        StringInput(
                            title = title,
                            value = if (confFile.exists()) confFile.readText() else "",
                            keyboardOptions =
                                KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    autoCorrectEnabled = false,
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.None,
                                ),
                            onSubmit = {
                                confFile.writeText(it)
                                input = null
                            },
                            maxLines = 10,
                            confirmDiscard = true,
                        )
                },
                modifier = modifier,
                trailing = { RowArrow() },
            )
            input?.let { TextPanel(it, onDismiss = { input = null }) }
        }

        is AppDestinationPreference<*> -> {
            SettingRow(
                title = title,
                description = pref.summary(context, value),
                onClick = { onNavigate(pref.destination) },
                modifier = modifier,
                trailing = { RowArrow() },
            )
        }

        is AppClickablePreference<*> -> {
            SettingRow(
                title = title,
                description = pref.summary(context, value),
                onClick = {},
                modifier = modifier,
                trailing = { RowArrow() },
            )
        }

        is AppSwitchPreference<*> -> {
            val checked = value as Boolean
            SettingRow(
                title = title,
                description = switchDescription(pref.summary(context, value)),
                onClick = { change(!checked) },
                modifier = modifier,
                trailing = { RowSwitch(checked) },
            )
        }

        is AppStringPreference<*> -> {
            var input by remember { mutableStateOf<StringInput?>(null) }
            SettingRow(
                title = title,
                description =
                    pref.summary(context, value) ?: pref.summary?.let { stringResource(it) },
                onClick = {
                    input =
                        StringInput(
                            title = title,
                            value = value as String?,
                            keyboardOptions =
                                KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                            onSubmit = {
                                change(it)
                                input = null
                            },
                        )
                },
                modifier = modifier,
                trailing = { RowArrow() },
            )
            input?.let { TextPanel(it, onDismiss = { input = null }) }
        }

        is AppChoicePreference<*, *> -> {
            val choice = pref as AppChoicePreference<S, Any>
            val values = stringArrayResource(choice.displayValues).toList()
            val selected = choice.valueToIndex.invoke(value)
            val words = choice.summary?.let { stringResource(it) } ?: choice.summary(context, value)
            ChoiceRow(
                title = title,
                description = words,
                value = values.getOrNull(selected),
                options = values,
                selected = selected,
                subtitles = choice.subtitles?.let { stringArrayResource(it).toList() } ?: emptyList(),
                onSelect = { change(choice.indexToValue(it)) },
                modifier = modifier,
            )
        }

        is AppMultiChoicePreference<*, *> -> {
            val multi = pref as AppMultiChoicePreference<S, Any>
            val values = stringArrayResource(multi.displayValues).toList()
            val subtitles =
                multi.displayValuesSubtitles?.let { stringArrayResource(it).toList() } ?: emptyList()
            // As today: it starts from the saved ones and each change saves them all
            val chosen = remember { mutableStateOf((value as List<Any>).toList()) }
            var open by remember { mutableStateOf(false) }
            SettingRow(
                title = title,
                description = multi.summary?.let { stringResource(it) } ?: multi.summary(context, value as List<Any>),
                onClick = { open = true },
                modifier = modifier,
                trailing = { RowArrow() },
            )
            if (open) {
                MultiChoicePanel(
                    title = title,
                    options = values,
                    subtitles = subtitles,
                    checked = multi.allValues.map { it in chosen.value },
                    onToggle = { index ->
                        val item = multi.allValues[index]
                        chosen.value =
                            if (item in chosen.value) chosen.value - item else chosen.value + item
                        change(chosen.value)
                    },
                    onDismiss = { open = false },
                )
            }
        }

        is AppSliderPreference<*> -> {
            val words = pref.summary?.let { stringResource(it) }
            SliderRow(
                title = title,
                description = words.takeIf { pref.summarizer != null },
                label = (pref as AppSliderPreference<S>).summary(context, value as Long) ?: words,
                value = value as Long,
                min = pref.min,
                max = pref.max,
                interval = pref.interval,
                onChange = { change(it) },
                modifier = modifier,
            )
        }
    }
}

/** A switch says on or off by itself: only words which say more are kept */
@Composable
private fun switchDescription(summary: String?): String? {
    val plain =
        listOf(R.string.enabled, R.string.disabled, R.string.yes, R.string.no, R.string.show, R.string.hide)
            .map { stringResource(it) }
    return summary?.takeIf { it !in plain }
}

/** A line whose value is one of a list, chosen in a panel */
@Composable
internal fun ChoiceRow(
    title: String,
    value: String?,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    subtitles: List<String?> = emptyList(),
    images: List<(@Composable () -> Unit)?> = emptyList(),
) {
    var open by remember { mutableStateOf(false) }
    SettingRow(
        title = title,
        description = description,
        onClick = { open = true },
        modifier = modifier,
        trailing = value?.let { { RowValue(it) } },
    )
    if (open) {
        ChoicePanel(
            title = title,
            options = options,
            selected = selected,
            subtitles = subtitles,
            images = images,
            onSelect = onSelect,
            onDismiss = { open = false },
        )
    }
}

/**
 * OK turns it on, then left & right change the value, saved at each step as today, until OK or Back.
 * While it is off the arrows move about the page, so left cannot change it by mistake
 */
@Composable
internal fun SliderRow(
    title: String,
    label: String?,
    value: Long,
    min: Long,
    max: Long,
    interval: Int,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    var active by remember { mutableStateOf(false) }
    var current by remember(value) { mutableLongStateOf(value) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BackHandler(enabled = active) { active = false }
    SettingRow(
        title = title,
        description = description,
        onClick = { active = !active },
        modifier =
            modifier
                .testTag(if (active) "slider_active" else "slider")
                .onFocusChanged { if (!it.hasFocus) active = false }
                .onPreviewKeyEvent {
                    if (!active) return@onPreviewKeyEvent false
                    val step =
                        when (it.key) {
                            Key.DirectionLeft -> if (rtl) interval else -interval
                            Key.DirectionRight -> if (rtl) -interval else interval
                            Key.DirectionUp, Key.DirectionDown -> return@onPreviewKeyEvent true
                            else -> return@onPreviewKeyEvent false
                        }
                    if (it.type == KeyEventType.KeyDown) {
                        current = (current + step).coerceIn(min, max)
                        onChange(current)
                    }
                    true
                },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SliderMark("‹", active && current > min)
                label?.let { RowValue(it) }
                SliderMark("›", active && current < max)
            }
        },
    )
}

@Composable
private fun SliderMark(
    mark: String,
    lit: Boolean,
) {
    Text(
        text = mark,
        color = if (lit) MaterialTheme.colorScheme.border else quietColor(),
    )
}
