package com.github.damontecres.wholphin.ui.redesign.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.NavDrawerState
import com.github.damontecres.wholphin.ui.redesign.LocalMenuKey

@Composable
internal fun UnderTheMainMenu(
    destination: Destination = Destination.Favorites,
    content: @Composable (Modifier) -> Unit,
) = CompositionLocalProvider(LocalMenuKey provides true) {
    MainMenuScaffold(
        destination = destination,
        items = NavDrawerItemState(),
        state = NavDrawerState(),
        userName = "Anna",
        onProfile = {},
        onNowPlaying = {},
        onSearch = {},
        onHome = {},
        onItem = { _, _ -> },
        onSettings = {},
        showClock = false,
        onTop = { true },
        content = content,
    )
}

internal fun ComposeContentTestRule.mainMenuOpen() = onAllNodes(hasTestTag("main_menu")).fetchSemanticsNodes().isNotEmpty()

/** ☰ to the window on top */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeContentTestRule.pressMenuKey() {
    val roots = onAllNodes(isRoot())
    roots[roots.fetchSemanticsNodes().lastIndex].performKeyInput { pressKey(Key.Menu) }
    waitForIdle()
    mainClock.advanceTimeBy(1000)
    waitForIdle()
}
