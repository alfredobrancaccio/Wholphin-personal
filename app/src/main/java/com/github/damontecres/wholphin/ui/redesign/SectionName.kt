package com.github.damontecres.wholphin.ui.redesign

/*
 * The name of the section, top left, which opens the menu. Used by Home & by the libraries
 */

import androidx.annotation.DrawableRes
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

/** The menu of the new interface, as the pages see it */
@Stable
class MainMenu {
    var isOpen by mutableStateOf(false)
        private set

    /** Whether the key towards the menu is being held: it then does not open it */
    var held = false

    /** The icon of the section of the page */
    @get:DrawableRes
    var sectionIcon by mutableStateOf<Int?>(null)

    fun open() {
        isOpen = true
    }

    fun close() {
        isOpen = false
    }
}

/** Null where there is no menu, such as in a preview */
val LocalMainMenu = staticCompositionLocalOf<MainMenu?> { null }

val SectionNameHeight = 32.dp

/** What the white base of the focused name sticks out by, on each side */
val SectionNamePadding = 12.dp

/**
 * To line its icon up with the contents of a page, give it a start padding of the margin less
 * [SectionNamePadding]
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SectionName(
    title: String,
    modifier: Modifier = Modifier,
) {
    val menu = LocalMainMenu.current
    val towardsStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) FocusDirection.Right else FocusDirection.Left
    // It sticks out past the cards below it, so the key towards the start would land here from them:
    // it opens the menu instead, and what had the focus keeps it. Up reaches the name
    Box(
        Modifier
            .focusProperties {
                onEnter = {
                    if (requestedFocusDirection == towardsStart) {
                        cancelFocusChange()
                        if (menu != null && !menu.held) menu.open()
                    }
                }
            }.focusGroup(),
    ) {
        NameSurface(title, menu, modifier)
    }
}

@Composable
private fun NameSurface(
    title: String,
    menu: MainMenu?,
    modifier: Modifier,
) {
    Surface(
        onClick = { menu?.open() },
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier.height(SectionNameHeight),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.height(SectionNameHeight).padding(horizontal = SectionNamePadding),
        ) {
            menu?.sectionIcon?.let {
                Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Text(text = title, fontSize = PlayerTheme.TitleSize, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
