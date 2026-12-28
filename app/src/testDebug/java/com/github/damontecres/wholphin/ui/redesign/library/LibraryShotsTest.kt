package com.github.damontecres.wholphin.ui.redesign.library

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import androidx.tv.material3.MaterialTheme
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.filter.FavoriteFilter
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.data.filter.GenreFilter
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
import com.github.damontecres.wholphin.data.filter.PlayedFilter
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.AspectRatio
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.CollectionFolderState
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewActions
import com.github.damontecres.wholphin.ui.components.ContextMenuProvider
import com.github.damontecres.wholphin.ui.components.Genre
import com.github.damontecres.wholphin.ui.components.TabDetails
import com.github.damontecres.wholphin.ui.components.ViewOptionImageType
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.components.ViewOptionsPoster
import com.github.damontecres.wholphin.ui.components.ViewOptionsType
import com.github.damontecres.wholphin.ui.data.MovieSortOptions
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.junit.After
import org.junit.Assume.assumeNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.util.UUID

/** Screenshots & a film of the new library pages, saved when LIBRARY_SHOTS names a folder */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class LibraryShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val folder = System.getenv("LIBRARY_SHOTS")

    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            SuccessResult(artwork(chain.request.data.toString()).asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    @After
    fun reset() {
        SingletonImageLoader.reset()
    }

    private fun artwork(url: String): Bitmap {
        val (width, height) = if ("wide" in url) 320 to 180 else 200 to 300
        val colors = listOf(0xFF2B5876, 0xFF4E4376, 0xFF134E5E, 0xFF71B280, 0xFF603813, 0xFFB29F94)
        val start = (url.hashCode().mod(3)) * 2
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawPaint(
                Paint().apply {
                    shader =
                        LinearGradient(
                            0f,
                            0f,
                            width.toFloat(),
                            height.toFloat(),
                            colors[start].toInt(),
                            colors[start + 1].toInt(),
                            Shader.TileMode.CLAMP,
                        )
                },
            )
        }
    }

    private val imageUrlService =
        mockk<ImageUrlService>(relaxed = true) {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers {
                val shape = if (secondArg<ImageType>() == ImageType.PRIMARY) "tall" else "wide"
                "$shape/${firstArg<BaseItem>().id}"
            }
        }

    private val titles =
        listOf(
            "La città sospesa",
            "Il faro di ponente",
            "Ritorno a Valdora",
            "Cenere e sale",
            "L'ultima estate",
            "Sotto la neve",
            "Il cartografo",
            "Notte bianca",
        )

    private val movies =
        List(48) { index ->
            val id = UUID(0, index.toLong())
            BaseItem(
                BaseItemDto(
                    id = id,
                    type = BaseItemKind.MOVIE,
                    name = titles[index % titles.size] + if (index >= titles.size) " ${index / titles.size + 1}" else "",
                    productionYear = 1998 + index % 27,
                    overview = "Una trama di esempio: il racconto in alto segue la scheda con il focus.",
                    userData =
                        UserItemDataDto(
                            playbackPositionTicks = 0,
                            playCount = 0,
                            isFavorite = index == 2,
                            played = index == 4,
                            playedPercentage = if (index == 1) 40.0 else null,
                            key = "$index",
                            itemId = id,
                        ),
                ),
            )
        }

    private val library =
        BaseItem(BaseItemDto(id = UUID(1, 0), type = BaseItemKind.COLLECTION_FOLDER, collectionType = CollectionType.MOVIES, name = "Film"))

    private val genres = listOf("Azione", "Animazione", "Commedia", "Documentario", "Drammatico", "Fantascienza")

    private var state by mutableStateOf(
        CollectionFolderState(
            item = DataLoadingState.Success(library),
            items = DataLoadingState.Success(movies),
            backgroundLoading = LoadingState.Success,
            sortAndDirection = SortAndDirection(ItemSortBy.SORT_NAME, SortOrder.ASCENDING),
            viewOptions = ViewOptionsPoster,
        ),
    )
    private var showGenres by mutableStateOf(false)
    private var names by mutableStateOf(listOf("Consigliati", "Libreria", "Collezioni", "Generi"))

    private val actions =
        object : CollectionFolderViewActions {
            override suspend fun positionOfLetter(letter: Char): Int? = 0

            override fun saveViewOptions(viewOptions: ViewOptions) {
                state = state.copy(viewOptions = viewOptions)
            }

            override fun onSortChange(
                sortAndDirection: SortAndDirection,
                recursive: Boolean,
                filter: GetItemsFilter,
            ) {
                state = state.copy(sortAndDirection = sortAndDirection)
            }

            override fun onClickRandom() = Unit

            override fun onFilterChange(
                newFilter: GetItemsFilter,
                recursive: Boolean,
            ) {
                val watched = PlayedFilter.get(newFilter)
                val results =
                    movies.filter { watched == null || it.data.userData?.played == watched }.filter {
                        GenreFilter.get(newFilter) == null || it.data.userData?.played == true
                    }
                state = state.copy(filter = newFilter, items = DataLoadingState.Success(results))
            }

            override suspend fun getFilterOptionValues(filterOption: ItemFilterBy<*>): List<FilterValueOption> =
                when (filterOption) {
                    PlayedFilter -> listOf(FilterValueOption("True", null), FilterValueOption("False", null))
                    GenreFilter -> genres.mapIndexed { index, name -> FilterValueOption(name, UUID(2, index.toLong())) }
                    else -> emptyList()
                }

            override fun navigateTo(destination: Destination) = Unit

            override fun updateBackdrop(item: BaseItem) = Unit
        }

    private fun show() {
        val preferences = UserPreferences(AppPreferences.getDefaultInstance(), null)
        composeTestRule.setContent {
            val menu = remember { MainMenu() }
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService, LocalMainMenu provides menu) {
                WholphinTheme {
                    NewLook {
                        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
                            val tabs = remember(names) { names.map { TabDetails(StringStringProvider(it)) } }
                            LibraryScaffold(
                                preferences = preferences,
                                title = "Film",
                                section = true,
                                tabLabels = names,
                                tabs = { LibraryTabRow(tabs, if (showGenres) 3 else 1) {} },
                                model =
                                    if (showGenres) {
                                        null
                                    } else {
                                        LibraryModel(
                                            key = "shots",
                                            state = state,
                                            actions = actions,
                                            provider = mockk<ContextMenuProvider>(relaxed = true),
                                            itemId = library.id.toString(),
                                            recursive = true,
                                            sortOptions = MovieSortOptions,
                                            filterOptions = DefaultFilterOptions,
                                            playEnabled = true,
                                            defaultViewOptions = ViewOptionsPoster,
                                            savedPosition = 0,
                                            onPosition = {},
                                            onClickItem = { _, _ -> },
                                            countPlural = R.plurals.personal_count_movies,
                                        )
                                    },
                                menu = {},
                            ) {
                                CategoryGrid(
                                    items = genres.mapIndexed { index, name -> Genre(UUID(3, index.toLong()), name, "wide/$name") },
                                    letterPosition = { 0 },
                                    initialPosition = 0,
                                    onClick = {},
                                ) { genre, cell, click, mod ->
                                    CategoryCard(genre.id, genre.name, genre.imageUrl, true, cell.width, cell.height, click, {}, mod)
                                }
                            }
                        }
                    }
                }
            }
        }
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
    }

    private fun send(key: Key) {
        val focused = composeTestRule.onAllNodes(isFocused())
        focused[focused.fetchSemanticsNodes().size - 1].performKeyInput { pressKey(key) }
    }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        send(key)
        settle()
    }

    /** The page, with the panel's window over it when there is one */
    private fun picture(): Bitmap {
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
            ?.let { it.draw(Canvas(page)) }
        return page
    }

    private fun save(name: String) {
        File(folder, "$name.png").outputStream().use { picture().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** From the grid up to the keys, then right to [tag] */
    private fun focusKey(tag: String) {
        press(Key.DirectionUp, 2)
        // Up from the line of the keys is the section's name
        val onName =
            composeTestRule
                .onAllNodesWithTag("library_title")
                .fetchSemanticsNodes()
                .any { it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Focused) { false } }
        if (onName) press(Key.DirectionDown)
        var steps = 0

        fun onKey() =
            composeTestRule
                .onAllNodesWithTag(tag)
                .fetchSemanticsNodes()
                .any { it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Focused) { false } }
        while (steps++ < 14 && !onKey()) press(Key.DirectionRight)
        while (steps++ < 28 && !onKey()) press(Key.DirectionLeft)
        check(onKey())
    }

    @Test
    fun screenshots() {
        assumeNotNull(folder)
        show()
        press(Key.DirectionRight)
        save("1_griglia")

        focusKey("key_filter")
        press(Key.DirectionCenter)
        save("2_filtri")
        // Watched: yes
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        save("2b_filtri_valori")
        press(Key.Back, 2)
        focusKey("key_sort")
        press(Key.DirectionCenter)
        save("3_ordina")
        press(Key.Back)
        focusKey("key_view")
        press(Key.DirectionCenter)
        save("4_vista")
        press(Key.Back)

        state =
            state.copy(
                viewOptions =
                    ViewOptionsPoster.copy(
                        columns = 4,
                        imageType = ViewOptionImageType.THUMB,
                        aspectRatio = AspectRatio.WIDE,
                        showDetails = true,
                    ),
            )
        settle()
        press(Key.DirectionDown, 2)
        save("5_miniature_con_dettagli")

        state = state.copy(viewOptions = ViewOptionsPoster)
        actions.onFilterChange(PlayedFilter.set(true, GetItemsFilter()), true)
        settle()
        focusKey("key_filter")
        // Beside it: the filter key shows that a filter is on
        press(Key.DirectionRight)
        save("6_filtro_attivo")
        val before = state
        state = state.copy(viewOptions = ViewOptions(type = ViewOptionsType.LIST, showDetails = true))
        settle()
        press(Key.DirectionDown, 2)
        save("6b_elenco")
        state = before
        settle()

        state = state.copy(items = DataLoadingState.Success(emptyList()))
        settle()
        save("7_nessun_risultato")

        showGenres = true
        settle()
        press(Key.DirectionDown)
        save("8_generi")
    }

    /** The widest header: four tabs, six keys & a long state, in the room beside the closed menu */
    private fun widestHeader(
        tabs: List<String>,
        shot: String,
    ) {
        assumeNotNull(folder)
        names = tabs
        state =
            state.copy(
                sortAndDirection = SortAndDirection(ItemSortBy.CRITIC_RATING, SortOrder.DESCENDING),
                filter = PlayedFilter.set(true, FavoriteFilter.set(true, GetItemsFilter())),
                items = DataLoadingState.Success(List(2140) { movies[it % movies.size] }),
            )
        show()
        save(shot)
    }

    @Test
    fun widestHeaderInItalian() = widestHeader(listOf("Consigliati", "Libreria", "Collezioni", "Generi"), "9_riga_piu_larga")

    @Test
    @Config(sdk = [34], qualifiers = "en-w960dp-h540dp-land-xhdpi")
    fun widestHeaderInEnglish() = widestHeader(listOf("Recommended", "Library", "Collections", "Genres"), "9_riga_piu_larga_en")

    /** Frames at 25 per second of panels opening & closing, to be joined with ffmpeg */
    @Test
    fun film() {
        assumeNotNull(folder)
        val frames = File(folder, "frames").apply { mkdirs() }
        var frame = 0
        show()
        focusKey("key_filter")

        fun record(millis: Int) {
            repeat(millis / 40) {
                composeTestRule.mainClock.advanceTimeBy(40)
                File(frames, "f%04d.png".format(frame++)).outputStream().use { picture().compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }

        composeTestRule.mainClock.autoAdvance = false

        fun act(
            key: Key,
            millis: Int = 640,
        ) {
            send(key)
            record(millis)
        }
        record(800)
        act(Key.DirectionCenter, 1000)
        act(Key.DirectionDown, 320)
        act(Key.DirectionDown, 320)
        // Genres: more than one can be chosen
        act(Key.DirectionCenter, 1000)
        act(Key.DirectionDown, 320)
        act(Key.DirectionCenter, 1000)
        act(Key.DirectionDown, 320)
        act(Key.DirectionCenter, 1000)
        act(Key.Back, 800)
        act(Key.DirectionLeft, 1000)
        act(Key.DirectionRight)
        act(Key.DirectionCenter, 1000)
        act(Key.DirectionDown, 320)
        act(Key.DirectionCenter, 1000)
        act(Key.Back, 1000)
        act(Key.DirectionRight)
        act(Key.DirectionCenter, 1000)
        repeat(6) { act(Key.DirectionDown, 240) }
        act(Key.DirectionLeft, 800)
        act(Key.DirectionLeft, 800)
        act(Key.Back, 1000)
    }
}
