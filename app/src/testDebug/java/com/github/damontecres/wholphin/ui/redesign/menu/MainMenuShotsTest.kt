package com.github.damontecres.wholphin.ui.redesign.menu

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.NavDrawerItem
import com.github.damontecres.wholphin.ui.nav.NavDrawerState
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.MediaCard
import com.github.damontecres.wholphin.ui.redesign.Stage
import com.github.damontecres.wholphin.ui.redesign.scene
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.UUID

/** Pictures of the main menu, only when asked for with REDESIGN_SHOTS */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class MainMenuShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun libraries(names: List<String>) =
        names.mapIndexed { index, name ->
            val id = UUID(0, index.toLong())
            val type =
                when (name) {
                    "Serie TV", "Anime" -> CollectionType.TVSHOWS
                    "Musica" -> CollectionType.MUSIC
                    "Raccolte" -> CollectionType.BOXSETS
                    else -> CollectionType.MOVIES
                }
            ServerNavDrawerItem(id, name, Destination.MediaItem(id, BaseItemKind.FOLDER), type)
        }

    private fun shoot(
        name: String,
        items: List<NavDrawerItem>,
        user: String,
        picture: Boolean,
        selected: Int = HOME_INDEX,
        keys: List<Key> = emptyList(),
        destination: Destination = Destination.Home(),
        backdrop: String? = "Il faro",
        cards: Boolean = true,
    ) {
        val dir = System.getenv("REDESIGN_SHOTS")
        assumeTrue(dir != null)
        val menu = MainMenu()
        composeTestRule.setContent {
            WholphinTheme {
                Stage(backdrop) {
                    MainMenuScaffold(
                        destination = destination,
                        items = NavDrawerItemState(items = items, nowPlayingEnabled = false),
                        state = NavDrawerState(selectedIndex = selected),
                        userName = user,
                        userPicture = remember { if (picture) scene("Anna", 72, 72).asImageBitmap() else null },
                        onProfile = {},
                        onNowPlaying = {},
                        onSearch = {},
                        onHome = {},
                        onItem = { _, _ -> },
                        onSettings = {},
                        showClock = false,
                        menu = menu,
                    ) {
                        Row(Modifier.absoluteOffset(48.dp, 330.dp), Arrangement.spacedBy(20.dp)) {
                            repeat(if (cards) 7 else 1) {
                                MediaCard(116.dp, 174.dp, {}, {}, Modifier.testTag("card_$it"), "Titolo ${it + 1}", "2024") {
                                    androidx.compose.foundation.Image(
                                        remember { scene("Titolo $it", 232, 348).asImageBitmap() },
                                        null,
                                        Modifier.size(116.dp, 174.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_0").requestFocus()
        menu.open()
        settle()
        keys.forEach {
            composeTestRule.onAllNodes(isRoot())[1].performKeyInput { pressKey(it) }
            settle()
        }
        val image = composeTestRule.onAllNodes(isRoot())[0].captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
    }

    private val usual =
        listOf(NavDrawerItem.Favorites, NavDrawerItem.Discover) + libraries(listOf("Film", "Serie TV", "Documentari", "Raccolte"))

    @Test
    fun open() = shoot("menu_principale", usual, "Anna", true)

    @Test
    fun theSectionStandsOutWhenTheFocusIsElsewhere() =
        shoot("menu_principale_sezione", usual, "Anna", false, selected = 3, keys = List(3) { Key.DirectionDown })

    @Test
    fun longNamesAndManyLibraries() =
        shoot(
            "menu_principale_lungo",
            listOf(NavDrawerItem.Favorites, NavDrawerItem.Discover) +
                libraries(
                    listOf("Film", "Una libreria con un nome davvero molto lungo che non entra") + List(12) { "Libreria ${it + 3}" },
                ),
            "Una persona con un nome molto lungo e un cognome",
            true,
            keys = listOf(Key.DirectionUp, Key.DirectionUp, Key.DirectionUp),
        )

    private val sections = listOf("Film", "Serie TV", "Anime", "Documentari", "Musica")

    private val owners =
        listOf(NavDrawerItem.Discover, NavDrawerItem.Favorites) + libraries(sections)

    @Test
    fun fromHome() = shoot("menu_home", owners, "Alfredo", false)

    @Test
    fun fromALibrary() =
        shoot(
            "menu_libreria",
            owners,
            "Alfredo",
            true,
            selected = 2,
            destination = Destination.Favorites,
            backdrop = "Le saline",
        )

    @Test
    fun withoutAnImageBehind() =
        shoot("menu_senza_sfondo", owners, "Alfredo", false, destination = Destination.Favorites, backdrop = null)

    @Test
    fun fifteenLibraries() =
        shoot(
            "menu_15_librerie",
            listOf(NavDrawerItem.Discover, NavDrawerItem.Favorites) +
                libraries(sections + List(10) { "Libreria ${it + 6}" }),
            "Alfredo",
            false,
            selected = 9,
        )
}
