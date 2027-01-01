package com.github.damontecres.wholphin.ui.redesign.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.datastore.core.DataStore
import androidx.hilt.lifecycle.viewmodel.HiltViewModelFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppPreferencesSerializer
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.services.Release
import com.github.damontecres.wholphin.services.SeerrState
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.NavDrawerItem
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import com.github.damontecres.wholphin.ui.preferences.ExternalPlayerApp
import com.github.damontecres.wholphin.ui.preferences.LocaleChoiceState
import com.github.damontecres.wholphin.ui.preferences.LocaleChoiceViewModel
import com.github.damontecres.wholphin.ui.preferences.NavDrawerPin
import com.github.damontecres.wholphin.ui.preferences.NavDrawerPreferencesViewModel
import com.github.damontecres.wholphin.ui.preferences.PreferencesViewModel
import com.github.damontecres.wholphin.ui.setup.InstallUpdateState
import com.github.damontecres.wholphin.ui.setup.UpdateViewModel
import com.github.damontecres.wholphin.ui.setup.seerr.SwitchSeerrViewModel
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import com.github.damontecres.wholphin.util.Version
import com.github.damontecres.wholphin.util.profile.AvcLevel
import com.github.damontecres.wholphin.util.profile.HevcLevel
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.CollectionType
import java.util.UUID

internal class FakeDataStore(
    initial: AppPreferences,
) : DataStore<AppPreferences> {
    val state = MutableStateFlow(initial)
    override val data: Flow<AppPreferences> = state

    /** Ignores what is written */
    var frozen = false

    override suspend fun updateData(transform: suspend (t: AppPreferences) -> AppPreferences): AppPreferences =
        transform(state.value).also { if (!frozen) state.value = it }
}

internal val defaultPreferences: AppPreferences get() = AppPreferencesSerializer().defaultValue

/** The view models of the settings screens, old & new, without Hilt */
internal class SettingsModels(
    initial: AppPreferences = defaultPreferences,
) {
    val store = FakeDataStore(initial)
    val prefs get() = store.state.value

    val preferences =
        mockk<PreferencesViewModel>(relaxed = true) {
            every { preferenceDataStore } returns store
            every { currentUser } returns MutableStateFlow(null)
            every { currentUserDto } returns MutableStateFlow(null)
            every { externalPlayers } returns
                MutableStateFlow(listOf(ExternalPlayerApp("System default", null, "")))
            every { trailerApps } returns
                MutableStateFlow(listOf(ExternalPlayerApp("System default", null, "")))
            every { serverSupported } returns
                MutableStateFlow(null to com.github.damontecres.wholphin.ui.setup.ServerVersionSupported.SUPPORTED)
            every { seerrConnection } returns MutableStateFlow(SeerrState())
            every { detectedAvcLevel } returns AvcLevel.entries.first()
            every { detectedHevcLevel } returns HevcLevel.entries.first()
            every { quickConnectStatus } returns MutableStateFlow<LoadingState>(LoadingState.Pending)
            every { releaseNotes } returns
                MutableStateFlow<DataLoadingState<Release>>(DataLoadingState.Pending)
        }

    val update =
        mockk<UpdateViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(InstallUpdateState())
            every { currentVersion } returns Version.fromString("1.2.3")
        }

    val seerr = mockk<SwitchSeerrViewModel>(relaxed = true)

    val pins =
        MutableStateFlow(
            listOf(
                NavDrawerPin("a_favorites", "Preferiti", true, NavDrawerItem.Favorites),
                NavDrawerPin("a_discover", "Scopri", true, NavDrawerItem.Discover),
            ),
        )
    val navItems =
        mockk<NavDrawerPreferencesViewModel>(relaxed = true) {
            every { state } returns pins
            every { update(any()) } answers { pins.value = firstArg() }
        }

    val locales =
        mockk<LocaleChoiceViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(LocaleChoiceState())
        }

    /** The libraries whose icon can be chosen */
    val libraryIcons =
        mockk<LibraryIconsViewModel>(relaxed = true) {
            every { navDrawer.state } returns
                MutableStateFlow(
                    NavDrawerItemState(
                        items =
                            listOf("Film", "Una libreria con un nome molto lungo che va a capo").map {
                                val id = UUID.randomUUID()
                                ServerNavDrawerItem(id, it, Destination.Favorites, CollectionType.MOVIES)
                            },
                    ),
                )
            every { contents.libraries } returns MutableStateFlow(emptyMap())
            every { icons.chosen } returns MutableStateFlow(emptyMap())
        }

    private val owner =
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }

    init {
        // The current pages ask Hilt for some of their view models: without it, hand out the store's ones
        mockkStatic("androidx.hilt.lifecycle.viewmodel.HiltViewModelFactory")
        every { HiltViewModelFactory(any(), any()) } returns mockk()
        listOf<ViewModel>(preferences, update, seerr, navItems, locales, libraryIcons)
            .zip(
                listOf(
                    PreferencesViewModel::class.java,
                    UpdateViewModel::class.java,
                    SwitchSeerrViewModel::class.java,
                    NavDrawerPreferencesViewModel::class.java,
                    LocaleChoiceViewModel::class.java,
                    LibraryIconsViewModel::class.java,
                ),
            ).forEach { (model, type) -> provide(type, model) }
    }

    /** So that hiltViewModel() finds it */
    fun provide(
        type: Class<*>,
        model: ViewModel,
    ) {
        owner.viewModelStore.put("androidx.lifecycle.ViewModelProvider.DefaultKey:${type.canonicalName}", model)
    }

    @Composable
    fun Provide(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
    }
}
