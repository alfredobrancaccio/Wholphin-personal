package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: the options of the search, in place of SearchViewOptionsDialog &
 * SearchTypeOptionsDialog: same entries, same saved values, changed at once
 */

import android.view.Gravity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.library.LeftPress
import com.github.damontecres.wholphin.ui.titleStringRes
import org.jellyfin.sdk.model.api.BaseItemKind

/** The choices of the search, as they are saved */
data class SearchOptions(
    val combined: Boolean,
    val voiceKey: Boolean,
    /** The types which can be searched, and whether each one is */
    val types: List<Pair<BaseItemKind, Boolean>>,
    /** Null when there is no Discover */
    val discover: Boolean?,
)

data class SearchOptionsActions(
    val onCombined: (Boolean) -> Unit,
    val onVoiceKey: (Boolean) -> Unit,
    val onType: (BaseItemKind) -> Unit,
    val onDiscover: () -> Unit,
)

private const val TYPES_ROW = 2

@Composable
fun SearchOptionsPanel(
    options: SearchOptions,
    actions: SearchOptionsActions,
    onDismiss: () -> Unit,
    top: Dp,
    end: Dp,
) {
    var types by remember { mutableStateOf(false) }
    // Coming back from the types the focus is on their row
    var last by remember { mutableStateOf(0) }
    val left = remember { LeftPress() }
    val back = {
        if (types) types = false else onDismiss()
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        (LocalView.current.parent as? DialogWindowProvider)?.window?.let { window ->
            window.setGravity(Gravity.END)
            window.setDimAmount(0f)
        }
        val towardsStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
        Box(contentAlignment = Alignment.TopEnd, modifier = Modifier.fillMaxSize().padding(top = top, end = end, bottom = 16.dp)) {
            PlayerPanel(
                title = stringResource(if (types) R.string.include_types else R.string.personal_search_options),
                width = 340.dp,
                onBack = back,
                modifier =
                    Modifier
                        .background(Color.Black.copy(alpha = .9f), PlayerTheme.PanelShape)
                        .onPreviewKeyEvent {
                            if (it.key != towardsStart) return@onPreviewKeyEvent false
                            if (!left.isSpent(it) && it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) {
                                left.use()
                                back()
                            }
                            true
                        },
            ) {
                key(types) {
                    if (types) {
                        PanelList(typeRows(options, actions))
                    } else {
                        PanelList(
                            listOf(
                                PanelRow(
                                    title = stringResource(R.string.combined_search_results),
                                    checked = options.combined,
                                    testTag = "option_combined",
                                ) {
                                    last = 0
                                    actions.onCombined(!options.combined)
                                },
                                PanelRow(
                                    title = stringResource(R.string.show_voice_search_button),
                                    checked = options.voiceKey,
                                    testTag = "option_voice",
                                ) {
                                    last = 1
                                    actions.onVoiceKey(!options.voiceKey)
                                },
                                PanelRow(
                                    title = stringResource(R.string.include_types),
                                    submenu = true,
                                    testTag = "option_types",
                                ) {
                                    last = TYPES_ROW
                                    types = true
                                },
                            ),
                            initialIndex = last,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun typeRows(
    options: SearchOptions,
    actions: SearchOptionsActions,
): List<PanelRow> {
    val rows =
        options.types.map { (type, included) ->
            PanelRow(
                title = stringResource(type.titleStringRes),
                checked = included,
                testTag = "type_${type.name}",
            ) {
                actions.onType(type)
            }
        }
    val discover =
        options.discover?.let { included ->
            PanelRow(
                title = stringResource(R.string.discover),
                checked = included,
                testTag = "type_discover",
            ) {
                actions.onDiscover()
            }
        }
    return rows + listOfNotNull(discover)
}
