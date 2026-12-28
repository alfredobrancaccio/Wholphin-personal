package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: the options of the search, in place of SearchViewOptionsDialog &
 * SearchTypeOptionsDialog: same entries, same saved values, changed at once
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.redesign.library.LeftPress
import com.github.damontecres.wholphin.ui.redesign.library.PanelWindow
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
) {
    var types by remember { mutableStateOf(false) }
    // Coming back from the types the focus is on their row
    var last by remember { mutableStateOf(0) }
    val left = remember { LeftPress() }
    val back = {
        if (types) types = false else onDismiss()
    }
    val name = stringResource(R.string.personal_search_options)
    PanelWindow(
        title = if (types) stringResource(R.string.include_types) else name,
        parent = name.takeIf { types },
        top = top,
        onBack = back,
        onDismissRequest = onDismiss,
        left = left,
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
