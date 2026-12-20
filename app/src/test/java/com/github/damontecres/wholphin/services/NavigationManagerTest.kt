package com.github.damontecres.wholphin.services

import com.github.damontecres.wholphin.ui.nav.Destination
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class NavigationManagerTest {
    private val movie1 = Destination.MediaItem(UUID.randomUUID(), BaseItemKind.MOVIE)
    private val movie2 = Destination.MediaItem(UUID.randomUUID(), BaseItemKind.MOVIE)
    private val playback = Destination.Playback(movie1.itemId, 0L)

    @Test
    fun `Replaces only the destination below the top`() {
        val manager = NavigationManager()
        val home = manager.backStack.first()
        manager.navigateTo(movie1)
        manager.navigateTo(playback)

        Assert.assertTrue(manager.replaceBelowTop(movie2) { it == movie1 })
        Assert.assertEquals(listOf(home, movie2, playback), manager.backStack.toList())

        manager.goBack()
        Assert.assertEquals(listOf(home, movie2), manager.backStack.toList())
    }

    @Test
    fun `Does not replace when destination does not match`() {
        val manager = NavigationManager()
        val home = manager.backStack.first()
        manager.navigateTo(playback)

        Assert.assertFalse(manager.replaceBelowTop(movie2) { it == movie1 })
        Assert.assertEquals(listOf(home, playback), manager.backStack.toList())
    }

    @Test
    fun `Does nothing with a single destination`() {
        val manager = NavigationManager()
        Assert.assertFalse(manager.replaceBelowTop(movie2) { true })
        Assert.assertEquals(1, manager.backStack.size)
    }
}
