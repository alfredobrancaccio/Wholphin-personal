package com.github.damontecres.wholphin.ui.redesign.photos

/*
 * Wholphin-Personal redesign: the colors of the photo. Each value is chosen on its line with the wheel
 * of the settings, & the photo changes as it turns
 */

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.VideoFilter
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.redesign.settings.SelectorHost
import com.github.damontecres.wholphin.ui.redesign.settings.SelectorRow
import com.github.damontecres.wholphin.ui.redesign.settings.SettingRow

private val PanelWidth = 340.dp

/** As the app's sliders: from 0 to 200% */
private val Values = (0..200).toList()

@Composable
internal fun PhotoAdjustPanel(
    filter: VideoFilter,
    canSaveAlbum: Boolean,
    onChange: (VideoFilter) -> Unit,
    onSaveImage: () -> Unit,
    onSaveAlbum: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    fun value(
        @StringRes title: Int,
        value: Int,
        change: (Int) -> VideoFilter,
    ) = PanelRow(
        title = "",
        onClick = {},
        content = { row ->
            SelectorRow(
                title = stringResource(title),
                options = Values,
                value = value,
                label = { "$it%" },
                onSelect = { onChange(change(it)) },
                modifier = row,
                live = true,
                // The range would take the room of the value
                hint = "",
            )
        },
    )

    fun command(
        @StringRes title: Int,
        onClick: () -> Unit,
    ) = PanelRow(
        title = "",
        onClick = onClick,
        content = { SettingRow(title = stringResource(title), onClick = onClick, modifier = it) },
    )

    val rows =
        listOfNotNull(
            value(R.string.brightness, filter.brightness) { filter.copy(brightness = it) },
            value(R.string.contrast, filter.contrast) { filter.copy(contrast = it) },
            value(R.string.saturation, filter.saturation) { filter.copy(saturation = it) },
            value(R.string.red, filter.red) { filter.copy(red = it) },
            value(R.string.green, filter.green) { filter.copy(green = it) },
            value(R.string.blue, filter.blue) { filter.copy(blue = it) },
            PanelRow(title = "", onClick = {}, content = { Spacer(Modifier.height(12.dp)) }),
            command(R.string.personal_photo_save, onSaveImage),
            command(R.string.save_for_album, onSaveAlbum).takeIf { canSaveAlbum },
            command(R.string.personal_photo_clear) { onChange(VideoFilter()) },
        )
    SelectorHost(modifier) {
        PlayerPanel(title = stringResource(R.string.personal_key_adjust), width = PanelWidth, onBack = onBack) {
            PanelList(rows, initialIndex = 0)
        }
    }
}
