package com.github.damontecres.wholphin.ui.redesign

/*
 * The people of a movie or a series: an entry of its "More" menu, which opens a panel in its place
 */

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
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
    ): List<DialogItem> =
        if (people.isEmpty()) {
            emptyList()
        } else {
            listOf(
                DialogItem(label, Icons.Default.Person, dismissOnClick = true) {
                    this.people = people
                    chosen = 0
                    isOpen = true
                },
            )
        }
}

/** It is under the menu of a person, which goes back to it: the same person has the focus again */
@Composable
fun CastPanel(
    state: CastState,
    onClick: (Person) -> Unit,
    onLongClick: (Person) -> Unit,
    onBack: () -> Unit,
) {
    val view = LocalView.current
    // Where the menu it comes from was
    val pressed = remember { view.pressedElement() }
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        PlacedMenu(pressed, PanelWidth) {
            PlayerPanel(title = stringResource(R.string.personal_cast), width = PanelWidth, onBack = onBack) {
                val rows =
                    remember(state.people) {
                        state.people.mapIndexed { index, person ->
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
                PanelList(rows, initialIndex = state.chosen, wrap = true)
            }
        }
    }
}
