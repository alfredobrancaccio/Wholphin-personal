package com.github.damontecres.wholphin.ui.redesign.together

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.personal.together.TogetherAccess
import com.github.damontecres.wholphin.services.personal.together.groupStartMs
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.redesign.PanelWidth
import com.github.damontecres.wholphin.ui.redesign.PlacedMenu
import com.github.damontecres.wholphin.ui.redesign.pressedElement
import org.jellyfin.sdk.model.api.BaseItemKind

private val togetherTypes = setOf(BaseItemKind.MOVIE, BaseItemKind.EPISODE, BaseItemKind.VIDEO)

/** Whether the menu of [item] offers "Watch together" */
@Composable
internal fun offersTogether(item: BaseItem): Boolean {
    val together = LocalTogether.current ?: return false
    val known by together.groups.collectAsState()
    // There from the start when it can be known, so the menu does not move under the focus
    val atOnce =
        item.type in togetherTypes &&
            when (together.accessNow) {
                TogetherAccess.CREATE -> true
                TogetherAccess.JOIN -> known.isNotEmpty()
                TogetherAccess.NONE -> false
            }
    val offered by produceState(atOnce, together, item.id) {
        if (item.type !in togetherTypes) return@produceState
        val access = together.access()
        value =
            when (access) {
                TogetherAccess.NONE -> {
                    false
                }

                TogetherAccess.CREATE -> {
                    true
                }

                // Only joining: nothing to do without a group
                TogetherAccess.JOIN -> {
                    together.refreshGroups()
                    together.groups.value.isNotEmpty()
                }
            }
    }
    return offered
}

/** The panel in the place of the menu it comes from, where Back returns */
@Composable
internal fun TogetherMenu(
    item: BaseItem,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val together = LocalTogether.current ?: return
    val view = LocalView.current
    val pressed = remember { view.pressedElement() }
    val access by produceState(TogetherAccess.NONE) { value = together.access() }
    val groups by together.groups.collectAsState()
    LaunchedEffect(together) { together.refreshGroups() }
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        PlacedMenu(pressed, PanelWidth, overTexts = true) {
            val rows =
                togetherRows(
                    title = item.title.orEmpty(),
                    resumeMs = groupStartMs(item.id, item.data.mediaSources, item.resumeMs),
                    canCreate = access == TogetherAccess.CREATE,
                    groups = groups,
                    onCreate = {
                        onDone()
                        together.create(item, it)
                    },
                    onJoin = {
                        onDone()
                        together.join(it)
                    },
                )
            PlayerPanel(
                title = stringResource(R.string.personal_together),
                width = PanelWidth,
                onBack = onBack,
                onMenu = onDone,
            ) {
                PanelList(rows, initialIndex = 0)
            }
        }
    }
}
