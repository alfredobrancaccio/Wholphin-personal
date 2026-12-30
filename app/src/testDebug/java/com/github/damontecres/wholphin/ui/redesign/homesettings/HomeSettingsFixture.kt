package com.github.damontecres.wholphin.ui.redesign.homesettings

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.core.DataStore
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.HomePageSettingsSource
import com.github.damontecres.wholphin.services.HomeRowConfigDisplay
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.ui.AspectRatio
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.main.settings.HomePageSettingsState
import com.github.damontecres.wholphin.ui.main.settings.HomeSettingsViewModel
import com.github.damontecres.wholphin.ui.main.settings.MoveDirection
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.LocalMenuKey
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.Stage
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.UserItemDataDto
import java.util.UUID

/** A made up Home & a view model which only does to its lists what the real one does */
internal class HomeSettingsFixture {
    var backs = 0
    var saved = 0
    val menu = MainMenu()
    private var dispatcher: OnBackPressedDispatcher? = null

    /** Back with no window open; a window takes the key itself */
    fun back() = dispatcher!!.onBackPressed()

    var backdrop by mutableStateOf<BaseItem?>(null)

    private val titles =
        listOf(
            "Continua a guardare e Prossimo",
            "Aggiunti di recente in Film",
            "Aggiunti di recente in Serie TV",
            "Generi in Film",
            "Preferiti: Serie TV",
            "In onda",
        )

    private fun item(
        name: String,
        index: Int,
    ): BaseItem {
        val id = UUID.nameUUIDFromBytes(name.toByteArray())
        return BaseItem(
            BaseItemDto(
                id = id,
                type = BaseItemKind.MOVIE,
                name = if (index == 0) "La costa nascosta" else name,
                overview = "Una guida esperta accompagna due sorelle lungo una scogliera che non compare sulle mappe.",
                productionYear = 2024,
                runTimeTicks = 134L * 60 * 10_000_000,
                userData =
                    UserItemDataDto(
                        playbackPositionTicks = 0,
                        playCount = 0,
                        isFavorite = false,
                        played = false,
                        key = name,
                        itemId = id,
                        playedPercentage = if (name.startsWith("row 0")) 30.0 + index * 10 else null,
                    ),
            ),
        )
    }

    private val wide = HomeRowViewOptions(heightDp = 100, aspectRatio = AspectRatio.WIDE)

    private fun display(index: Int) =
        HomeRowConfigDisplay(index, StringStringProvider(titles[index]), HomeRowConfig.RecentlyAdded(UUID(0, index.toLong())))

    private fun data(index: Int) =
        HomeRowLoadingState.Success(
            StringStringProvider(titles[index]),
            List(8) { item("row $index item $it", it) },
            if (index == 0) wide else HomeRowViewOptions(),
        )

    val loadedState =
        HomePageSettingsState(
            LoadingState.Success,
            HomePageSettingsSource.LOCAL,
            titles.indices.map(::display),
            titles.indices.map(::data),
            emptyList(),
        )

    private val preferences =
        AppPreferences
            .getDefaultInstance()
            .let { AppPreference.HomePageItems.setter(it, 25) }

    val state = MutableStateFlow(loadedState)
    val changed = MutableStateFlow(false)

    val viewModel =
        mockk<HomeSettingsViewModel>(relaxed = true) {
            every { state } returns this@HomeSettingsFixture.state
            every { settingsChanged } returns changed
            every { serverPluginActive } returns MutableStateFlow(false)
            every { preferencesDataStore } returns
                mockk<DataStore<AppPreferences>> { every { data } returns flowOf(preferences) }
            every { navigationManager } returns mockk<NavigationManager>(relaxed = true) { every { goBack() } answers { backs++ } }
            every { moveRow(any(), any()) } answers {
                val at = secondArg<Int>()
                val to = if (firstArg<MoveDirection>() == MoveDirection.UP) at - 1 else at + 1
                val now = this@HomeSettingsFixture.state.value

                fun <T> List<T>.swapped() = toMutableList().also { java.util.Collections.swap(it, at, to) }
                this@HomeSettingsFixture.state.value = now.copy(rows = now.rows.swapped(), rowData = now.rowData.swapped())
                changed.value = true
            }
            every { deleteRow(any()) } answers {
                val at = firstArg<Int>()
                val now = this@HomeSettingsFixture.state.value
                this@HomeSettingsFixture.state.value =
                    now.copy(
                        rows = now.rows.filterIndexed { i, _ -> i != at },
                        rowData = now.rowData.filterIndexed { i, _ -> i != at },
                    )
                changed.value = true
            }
            every { saveToLocal() } answers {
                saved++
                Job().apply { complete() }
            }
            every { discardChanges() } answers { Job().apply { complete() } }
            every { updateBackdrop(any()) } answers { backdrop = firstArg() }
        }

    val images =
        mockk<ImageUrlService>(relaxed = true) {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers {
                "${secondArg<ImageType>().serialName}/${firstArg<BaseItem>().id}"
            }
        }

    @androidx.compose.runtime.Composable
    fun Page() {
        dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
        CompositionLocalProvider(LocalImageUrlService provides images, LocalMainMenu provides menu, LocalMenuKey provides true) {
            WholphinTheme(appThemeColors = AppThemeColors.PURPLE) {
                Stage(backdrop?.id?.toString()) {
                    HomeSettingsScreen(
                        preferences = UserPreferences(AppPreferences.getDefaultInstance(), null),
                        viewModel = viewModel,
                        backTitle = R.string.settings,
                    )
                }
            }
        }
    }
}
