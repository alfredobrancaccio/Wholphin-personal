package com.github.damontecres.wholphin.ui.redesign.setup

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.data.model.JellyfinUser
import com.github.damontecres.wholphin.services.SetupDestination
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
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.QuickConnectResult
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID
import kotlin.random.Random

/** Signing in with the new look. Only made up data */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SetupTest {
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

    private val userState = MutableStateFlow(SwitchUserState(loading = LoadingState.Success))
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
            WholphinTheme { NewUserScreen(server, Modifier.fillMaxSize(), users) }
        }
        composeTestRule.waitForIdle()
    }

    private fun showServers(vararg list: ServerState) {
        serverState.value = serverState.value.copy(servers = list.toList())
        composeTestRule.setContent {
            WholphinTheme { NewServerScreen(Modifier.fillMaxSize(), servers) }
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

    @Test
    fun aUserWithoutProtectionEntersAtOnce() {
        val first = user(1)
        showUsers(first, user(2))
        composeTestRule.onNodeWithText("Chi guarda?").assertExists()
        composeTestRule.onNodeWithText("Server di prova").assertExists()
        composeTestRule.onNodeWithTag("user_0").assertIsFocused()
        press(Key.DirectionCenter)
        verify(exactly = 1) { users.trySwitchUser(first.user) }
    }

    @Test
    fun theRightPinEntersTheWrongOneDoesNot() {
        val first = user(1, pin = "URDL")
        showUsers(first)
        press(Key.DirectionCenter)
        assertTrue(dialogs() == 1)
        press(Key.DirectionUp, 4)
        verify(exactly = 0) { users.trySwitchUser(any()) }
        // The arrows write the PIN, the focus does not move
        composeTestRule.onNodeWithTag("pin_server_auth").assertIsFocused()
        press(Key.Back)
        assertTrue(dialogs() == 0)
        composeTestRule.onNodeWithTag("user_0").assertIsFocused()

        press(Key.DirectionCenter)
        press(Key.DirectionUp)
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        verify(exactly = 0) { users.trySwitchUser(any()) }
        press(Key.DirectionLeft)
        verify(exactly = 1) { users.trySwitchUser(first.user) }
    }

    @Test
    fun theServerSignInIsOfferedInsteadOfThePin() {
        showUsers(user(1, pin = "UUUU"))
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithText("Accedi tramite server").assertExists()
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithTag("login_username").assertExists()
        verify(exactly = 0) { users.trySwitchUser(any()) }
    }

    @Test
    fun aTokenWhichIsRefusedOrLostLeadsToTheLogin() {
        every { users.trySwitchUser(any()) } returns CompletableDeferred(SwitchUserResult.Error("Accesso scaduto", true))
        showUsers(user(1))
        press(Key.DirectionCenter)
        verify(exactly = 1) { users.trySwitchUser(any()) }
        composeTestRule.onNodeWithTag("login_password").assertIsFocused()
    }

    @Test
    fun signingInWithNameAndPassword() {
        val first = user(1, token = null)
        showUsers(first)
        press(Key.DirectionCenter)
        // The name is known already: the password has the focus
        composeTestRule.onNodeWithTag("login_password").assertIsFocused()
        composeTestRule.onNodeWithText("Inserisci nome utente e password per accedere a Server di prova").assertExists()
        composeTestRule.onNodeWithTag("login_password").performTextInput("inventata")
        composeTestRule.waitForIdle()
        // Go on the keyboard; the arrows leave a field only with the events of a real remote
        composeTestRule.onNodeWithTag("login_password").performImeAction()
        composeTestRule.waitForIdle()
        verify(exactly = 1) { users.login(server, first.user, "Utente 1", "inventata") }
        press(Key.Back)
        assertTrue(dialogs() == 0)
        verify { users.cancelQuickConnect() }
    }

    @Test
    fun signingInWithQuickConnect() {
        userState.value = userState.value.copy(quickConnectEnabled = true)
        every { users.initiateQuickConnect(any(), any()) } answers {
            userState.value =
                userState.value.copy(quickConnectStatus = mockk<QuickConnectResult> { every { code } returns "000000" })
        }
        showUsers(user(1))
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithTag("quick_connect_code").assertExists()
        verify(exactly = 1) { users.initiateQuickConnect(server, null) }
        composeTestRule.onNodeWithTag("use_password").assertIsFocused()
        press(Key.DirectionCenter)
        verify { users.cancelQuickConnect() }
        composeTestRule.onNodeWithTag("login_username").assertIsFocused()
    }

    @Test
    fun helpComesAfterSeveralAttempts() {
        every { users.resetAttempts() } answers {
            userState.value = userState.value.copy(loginAttempts = 3)
        }
        showUsers()
        composeTestRule.onNodeWithTag("add_user").assertIsFocused()
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithText("Problemi ad accedere?").assertExists()
    }

    @Test
    fun anUnreachableServerCanBeTriedAgainOrChanged() {
        userState.value = SwitchUserState(loading = LoadingState.Error("Unreachable"))
        composeTestRule.setContent {
            WholphinTheme { NewUserScreen(server, Modifier.fillMaxSize(), users) }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("retry").assertIsFocused()
        press(Key.DirectionCenter)
        verify(exactly = 2) { users.init() }
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        verify { users.setupNavigationManager.navigateTo(SetupDestination.ServerList) }
    }

    @Test
    fun twentyUsersAreAllReached() {
        showUsers(*Array(20) { user(it, name = "Un utente dal nome davvero molto lungo $it") })
        composeTestRule.onNodeWithTag("user_0").assertIsFocused()
        press(Key.DirectionRight, 19)
        composeTestRule.onNodeWithTag("user_19").assertIsFocused()
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("add_user").assertIsFocused()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("switch_server").assertIsFocused()
    }

    @Test
    fun holdingOkOpensTheMenuAndRemovingAsks() {
        val first = user(1)
        showUsers(first)
        hold(Key.DirectionCenter)
        assertTrue(dialogs() == 1)
        // What was held did not choose the first entry
        verify(exactly = 0) { users.trySwitchUser(any()) }
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        // The question starts on what changes nothing
        onFocused().assert(hasText("Annulla"))
        press(Key.DirectionCenter)
        verify(exactly = 0) { users.removeUser(any()) }
        composeTestRule.onNodeWithTag("user_0").assertIsFocused()
        hold(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        verify(exactly = 1) { users.removeUser(first.user) }
    }

    @Test
    fun withoutServersOneIsAddedByAddress() {
        showServers()
        composeTestRule.onNodeWithTag("add_server").assertIsFocused()
        press(Key.DirectionCenter)
        verify { servers.discoverServers() }
        composeTestRule.onNodeWithTag("enter_address").assertIsFocused()
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithTag("server_url_text").assertIsFocused()
        composeTestRule.onNodeWithTag("server_url_text").performTextInput("server.invalid")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("server_submit").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        verify(exactly = 1) { servers.addServer("server.invalid", false) }
        press(Key.Back)
        assertTrue(dialogs() == 0)
    }

    @Test
    fun serversFoundOnTheNetworkAreOffered() {
        serverState.value = serverState.value.copy(discoveredServers = listOf(server))
        showServers()
        press(Key.DirectionCenter)
        press(Key.DirectionCenter)
        verify(exactly = 1) { servers.addServer(server.url, true) }
    }

    @Test
    fun aServerIsEnteredTriedAgainOrRemoved() {
        val ready =
            ServerState(
                server,
                status = ServerConnectionStatus.Success(mockk(relaxed = true)),
                versionSupported = ServerVersionSupported.SUPPORTED,
            )
        val other = server.copy(id = UUID(1, 2), name = "Spento")
        showServers(ready, ServerState(other, status = ServerConnectionStatus.Error("Unreachable")))
        composeTestRule.onNodeWithTag("server_0").assertIsFocused()
        press(Key.DirectionCenter)
        verify(exactly = 1) { servers.switchServer(server) }
        press(Key.DirectionRight)
        composeTestRule.onNodeWithText("Unreachable").assertExists()
        press(Key.DirectionCenter)
        verify(exactly = 1) { servers.testServer(other) }
        hold(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        verify(exactly = 1) { servers.removeServer(other) }
    }

    @Test
    fun randomKeysNeverLoseTheFocus() {
        showUsers(user(1), user(2, pin = "UUUU"), user(3, token = null))
        val random = Random(20261224)
        val keys =
            listOf(
                Key.DirectionUp,
                Key.DirectionDown,
                Key.DirectionLeft,
                Key.DirectionRight,
                Key.DirectionRight,
                Key.DirectionCenter,
                Key.Back,
            )
        repeat(200) { step ->
            var key = keys.random(random)
            // There is nothing under this page
            if (key == Key.Back && dialogs() == 0) key = Key.DirectionLeft
            press(key)
            assertTrue(
                "focus lost at $step after $key",
                composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty(),
            )
        }
    }
}
