package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: a number of the settings, scrolled on its own line
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.github.damontecres.wholphin.preferences.AppSliderPreference

/** Every step, the end even if the last step is shorter, and what is saved if between two */
internal fun valueList(
    value: Long,
    min: Long,
    max: Long,
    interval: Int,
): List<Long> {
    val all = (min..max step interval.toLong()).toList() + max
    return (if (value in min..max) all + value else all).distinct().sorted()
}

/** Held, the values go faster & faster: how many steps each repeat of the key is */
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
    /** An explanation which says the value: it follows the one shown while choosing */
    describe: (@Composable (Long) -> String)? = null,
) {
    var shown by remember { mutableStateOf<Long?>(null) }
    SelectorRow(
        title = title,
        options = valueList(value, min, max, interval),
        value = value,
        label = { label(it) },
        onSelect = onChange,
        modifier = modifier,
        description = describe?.invoke(shown ?: value) ?: description,
        onShown = { choosing, now -> shown = now.takeIf { choosing } },
    )
}

/** A number of a page of the old look, in the new interface: the page follows it */
@Composable
internal fun SliderSelector(
    preference: AppSliderPreference<*>,
    value: Long,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    SelectorRow(
        title = stringResource(preference.title),
        options = valueList(value, preference.min, preference.max, preference.interval),
        value = value,
        label = { preference.summarizer?.invoke(it) ?: it.toString() },
        onSelect = onChange,
        live = true,
        modifier = modifier,
    )
}
