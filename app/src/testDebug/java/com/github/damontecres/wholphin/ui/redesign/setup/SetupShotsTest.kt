package com.github.damontecres.wholphin.ui.redesign.setup

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.data.model.JellyfinUser
import com.github.damontecres.wholphin.test.mockAccessToken
import com.github.damontecres.wholphin.ui.setup.JellyfinUserAndImage
import com.github.damontecres.wholphin.ui.setup.ServerConnectionStatus
import com.github.damontecres.wholphin.ui.setup.ServerState
import com.github.damontecres.wholphin.ui.setup.ServerVersionSupported
import com.github.damontecres.wholphin.ui.setup.SwitchServerState
import com.github.damontecres.wholphin.ui.setup.SwitchServerViewModel
import com.github.damontecres.wholphin.ui.setup.SwitchUserResult
import com.github.damontecres.wholphin.ui.setup.SwitchUserState
import com.github.damontecres.wholphin.ui.setup.SwitchUserViewModel
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.util.UUID

/** Signing in with the new look. Only made up data */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SetupShotsTest {
    companion object {
        @BeforeClass
        @JvmStatic
        fun onlyWhenAsked() = assumeTrue(System.getenv("SETUP_SHOTS") != null)
    }

    @get:Rule
    val composeTestRule = createComposeRule()

    private val server = JellyfinServer(UUID(1, 1), "Server di prova", "http://server.invalid", null)

    private fun user(
        number: Int,
        token: String? = "token",
        pin: String? = null,
        name: String = "Utente $number",
        known: Boolean = true,
    ) = JellyfinUserAndImage(
        JellyfinUser(
            id = UUID(2, number.toLong()),
            name = name,
            serverId = server.id,
            accessToken = token?.let(::mockAccessToken),
            pin = pin,
        ),
        imageUrl = null,
        known = known,
    )

    private val userState =
        MutableStateFlow(
            SwitchUserState(
                loading = LoadingState.Success,
                serverVersionSupported = ServerVersionSupported.SUPPORTED,
            ),
        )
    private val users =
        mockk<SwitchUserViewModel>(relaxed = true) {
            every { state } returns userState
            every { serverRepository } returns
                mockk(relaxed = true) { every { currentUserFlow } returns MutableStateFlow(null) }
            every { trySwitchUser(any()) } returns CompletableDeferred<SwitchUserResult>(SwitchUserResult.Success)
        }

    private val serverState = MutableStateFlow(SwitchServerState(loading = LoadingState.Success))
    private val servers =
        mockk<SwitchServerViewModel>(relaxed = true) {
            every { state } returns serverState
            every { hasPermission } returns true
        }

    private fun showUsers(vararg list: JellyfinUserAndImage) {
        userState.value = userState.value.copy(users = list.toList())
        composeTestRule.setContent {
            WholphinTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    NewUserScreen(server, Modifier.fillMaxSize(), users)
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun showServers(vararg list: ServerState) {
        serverState.value = serverState.value.copy(servers = list.toList())
        composeTestRule.setContent {
            WholphinTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    NewServerScreen(Modifier.fillMaxSize(), servers)
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun dialogs() = composeTestRule.onAllNodes(isDialog()).fetchSemanticsNodes().size

    /** The node with the focus, in the window on top */
    private fun onFocused() = composeTestRule.onAllNodes(isFocused()).let { it[it.fetchSemanticsNodes().size - 1] }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        onFocused().performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    private fun hold(key: Key) {
        onFocused().performKeyInput {
            keyDown(key)
            advanceEventTime(1500)
            keyUp(key)
        }
        composeTestRule.waitForIdle()
    }

    private fun picture(name: String) {
        val folder = File(System.getenv("SETUP_SHOTS")!!).apply { mkdirs() }
        val page =
            composeTestRule
                .onAllNodes(isRoot())[0]
                .captureToImage()
                .asAndroidBitmap()
                .copy(Bitmap.Config.ARGB_8888, true)
        ShadowDialog
            .getLatestDialog()
            ?.takeIf { it.isShowing }
            ?.window
            ?.decorView
            ?.let {
                val canvas = android.graphics.Canvas(page)
                // The system dims the page behind a window, which this drawing does not
                canvas.drawColor(0x99000000.toInt())
                it.draw(canvas)
            }
        File(folder, "$name.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun usersAndPin() {
        showUsers(user(1, name = "Anna", pin = "UUUU"), user(2, name = "Bruno"), user(3, name = "Carla"))
        picture("utenti")
        press(Key.DirectionCenter)
        press(Key.DirectionUp, 2)
        picture("pin")
    }

    @Test
    fun login() {
        showUsers(user(1, name = "Anna", token = null))
        press(Key.DirectionCenter)
        picture("accesso")
    }

    @Test
    fun servers() {
        val ready =
            ServerState(
                server,
                status = ServerConnectionStatus.Success(mockk(relaxed = true)),
                versionSupported = ServerVersionSupported.SUPPORTED,
            )
        showServers(ready)
        picture("server")
    }

    @Test
    fun addingAServer() {
        serverState.value =
            serverState.value.copy(discoveredServers = listOf(JellyfinServer(UUID(1, 2), "Server trovato", "http://found.invalid", null)))
        showServers()
        press(Key.DirectionCenter)
        picture("server_ricerca")
        composeTestRule.onNodeWithTag("enter_address").requestFocus()
        press(Key.DirectionCenter)
        picture("server_indirizzo")
    }

    @Test
    fun waitingAndErrors() {
        userState.value = userState.value.copy(loading = LoadingState.Loading)
        showUsers()
        picture("attesa")
        userState.value = userState.value.copy(loading = LoadingState.Error("Il server non risponde"))
        composeTestRule.waitForIdle()
        picture("errore")
    }

    @Test
    fun waitingForQuickConnect() {
        userState.value = userState.value.copy(quickConnectEnabled = true)
        showUsers(user(1, name = "Anna", token = null))
        press(Key.DirectionCenter)
        picture("quick_connect")
    }
}
