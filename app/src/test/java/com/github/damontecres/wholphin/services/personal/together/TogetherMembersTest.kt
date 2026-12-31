package com.github.damontecres.wholphin.services.personal.together

import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.ServerUserConfig
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.api.client.extensions.syncPlayApi
import org.jellyfin.sdk.api.operations.SyncPlayApi
import org.jellyfin.sdk.api.sockets.SocketApiState
import org.jellyfin.sdk.model.api.GroupInfoDto
import org.jellyfin.sdk.model.api.GroupStateType
import org.jellyfin.sdk.model.api.SyncPlayGroupJoinedUpdate
import org.jellyfin.sdk.model.api.SyncPlayUserLeftUpdate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.util.UUID

/** Who is in the group after somebody left. Invented names only: no server */
@OptIn(ExperimentalCoroutinesApi::class)
class TogetherMembersTest {
    private val dispatcher = StandardTestDispatcher()
    private val groupId = UUID.randomUUID()
    private val syncPlay = mockk<SyncPlayApi>(relaxed = true)
    private val api =
        mockk<ApiClient>(relaxed = true) {
            every { syncPlayApi } returns syncPlay
            every { webSocket.state } returns MutableStateFlow<SocketApiState>(SocketApiState.Disconnected())
        }
    private val repository =
        mockk<ServerRepository>(relaxed = true) {
            every { currentUserDto } returns ServerUserConfig(id = UUID.randomUUID(), name = "Anna")
        }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun info(vararg names: String) =
        GroupInfoDto(groupId, "Invented night", GroupStateType.PLAYING, names.toList(), LocalDateTime.now())

    private fun serverSays(vararg names: String) {
        val response = mockk<Response<List<GroupInfoDto>>> { every { content } returns listOf(info(*names)) }
        coEvery { syncPlay.syncPlayGetGroups() } returns response
    }

    /** In a group of [names], then [left] leaves */
    private fun TestScope.afterLeaving(
        left: String,
        vararg names: String,
    ): List<String> {
        val service = TogetherService(api, repository, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
        service.join(TogetherGroup(groupId, "Invented night", emptyList()))
        service.onUpdate(SyncPlayGroupJoinedUpdate(groupId, info(*names)))
        service.onUpdate(SyncPlayUserLeftUpdate(groupId, left))
        runCurrent()
        val members =
            service.state.value.group
                ?.members
                .orEmpty()
        service.leave()
        runCurrent()
        return members
    }

    @Test
    fun theOtherDeviceOfTheSameUserLeaves() =
        runTest(dispatcher) {
            serverSays("Anna")
            assertEquals(listOf("Anna"), afterLeaving("Anna", "Anna"))
        }

    @Test
    fun anotherUserLeaves() =
        runTest(dispatcher) {
            serverSays("Anna")
            assertEquals(listOf("Anna"), afterLeaving("Bruno", "Anna", "Bruno"))
        }

    @Test
    fun theListCannotBeRead() =
        runTest(dispatcher) {
            coEvery { syncPlay.syncPlayGetGroups() } throws IllegalStateException()
            assertEquals(listOf("Anna"), afterLeaving("Anna", "Anna"))
            assertEquals(listOf("Anna"), afterLeaving("Bruno", "Anna", "Bruno"))
        }
}
