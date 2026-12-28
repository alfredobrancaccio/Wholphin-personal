package com.github.damontecres.wholphin.ui.redesign

/*
 * The people of a movie or a series: an entry of its "More" menu, which opens a panel in its place
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerSpinner
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.tryRequestFocus
import java.util.UUID

private val PhotoHeight = 60.dp

/** Whether the panel is open, on whom, and the menu it goes back to */
@Stable
class CastState {
    internal var people by mutableStateOf<List<Person>>(emptyList())
        private set
    internal var isOpen by mutableStateOf(false)
    internal var chosen by mutableIntStateOf(0)

    /** The menu the panel was opened from */
    internal var menu: ContextMenu? = null

    /** The menu of a person says what it did */
    internal fun setFavorite(
        id: UUID,
        favorite: Boolean,
    ) {
        people = people.map { if (it.id == id) it.copy(favorite = favorite) else it }
    }

    /** The entry of the menu, or nothing without people */
    fun entry(
        label: String,
        people: List<Person>,
    ): List<DialogItem> = if (people.isEmpty()) emptyList() else listOf(liveEntry(label) { this.people = people })

    /** An entry which is always there: who is in the panel is said by the page, also while it is open */
    fun liveEntry(
        label: String,
        onOpen: () -> Unit,
    ) = DialogItem(label, Icons.Default.Person, dismissOnClick = true) {
        onOpen()
        chosen = 0
        isOpen = true
    }
}

/** It is under the menu of a person, which goes back to it: the same person has the focus again */
@Composable
fun CastPanel(
    state: CastState,
    onClick: (Person) -> Unit,
    onLongClick: (Person) -> Unit,
    onBack: () -> Unit,
    title: String = stringResource(R.string.personal_cast),
    content: CastContent = CastContent.Loaded(state.people),
) {
    val view = LocalView.current
    // Where the menu it comes from was
    val pressed = remember { view.pressedElement() }
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        PlacedMenu(pressed, PanelWidth, overTexts = true) {
            PlayerPanel(title = title, width = PanelWidth, onBack = onBack) {
                val people = (content as? CastContent.Loaded)?.people.orEmpty()
                if (people.isEmpty()) {
                    NoPeople(content)
                    return@PlayerPanel
                }
                val rows =
                    remember(people) {
                        people.mapIndexed { index, person ->
                            PanelRow(
                                title = person.name.orEmpty(),
                                secondary = person.role?.takeIf { it.isNotBlank() },
                                testTag = "cast_$index",
                                image = {
                                    Box(
                                        Modifier
                                            .size(PhotoHeight * AspectRatios.TALL, PhotoHeight)
                                            .clip(RoundedCornerShape(RedesignTokens.ImageRadius)),
                                    ) {
                                        PersonImage(person, PhotoHeight)
                                    }
                                },
                                onLongClick = {
                                    state.chosen = index
                                    onLongClick(person)
                                },
                                onClick = {
                                    state.chosen = index
                                    onClick(person)
                                },
                            )
                        }
                    }
                PanelList(rows, initialIndex = state.chosen)
            }
        }
    }
}

/** While they are on their way, or why there is no one. It has the focus: Back & ← are the panel's */
@Composable
private fun NoPeople(content: CastContent) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.tryRequestFocus() }
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .focusRequester(focus)
                .focusable()
                .padding(12.dp)
                .testTag("cast_message"),
    ) {
        if (content is CastContent.Loading) {
            PlayerSpinner()
        } else {
            Text(
                text =
                    stringResource(
                        if (content is CastContent.Failed) R.string.personal_cast_failed else R.string.personal_cast_none,
                    ),
                color = PlayerTheme.ContentMuted,
                fontSize = AppText.Body,
                lineHeight = AppText.BodyLine,
            )
        }
    }
}
