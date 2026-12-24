package com.github.damontecres.wholphin.ui.redesign.search

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.person.PersonActions
import com.github.damontecres.wholphin.ui.redesign.person.PersonContent
import com.github.damontecres.wholphin.ui.redesign.person.PersonInfo
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DataLoadingState
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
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
import java.time.LocalDate
import java.util.UUID

/** Screenshots & a film of the new search & person pages, saved when SEARCH_SHOTS names a folder */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SearchPagesShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val folder = System.getenv("SEARCH_SHOTS")

    private var frame = 0

    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            val bitmap = artwork(chain.request.data.toString())
                            SuccessResult(bitmap.asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    @After
    fun reset() {
        SingletonImageLoader.reset()
    }

    /** A gradient in place of the images */
    private fun artwork(url: String): Bitmap {
        val colors = listOf(0xFF2B5876, 0xFF4E4376, 0xFF134E5E, 0xFF71B280, 0xFF603813, 0xFFB29F94)
        val start = url.hashCode().mod(3) * 2
        return Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888).also {
            val shader =
                LinearGradient(0f, 0f, 200f, 300f, colors[start].toInt(), colors[start + 1].toInt(), Shader.TileMode.CLAMP)
            Canvas(it).drawPaint(Paint().apply { this.shader = shader })
        }
    }

    private val imageUrlService =
        mockk<ImageUrlService>(relaxed = true) {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers {
                if (secondArg<ImageType>() == ImageType.LOGO) null else "item/${firstArg<BaseItem>().id}"
            }
        }

    private fun item(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
    ) = BaseItem(
        BaseItemDto(
            id = UUID.nameUUIDFromBytes(name.toByteArray()),
            type = type,
            name = name,
            overview = "Trama di esempio di «$name»: in alto si legge la storia della scheda con il focus.",
            productionYear = 2024,
            primaryImageAspectRatio = 2.0 / 3,
        ),
    )

    private val movies =
        listOf("Il faro", "La marea lunga", "Le saline", "Nebbia sul molo", "L'ultimo traghetto", "Vento di terra", "Scirocco")
            .map { item(it) }

    private val byName = Grouped(item("Le maree", BaseItemKind.SERIES))
    private val byEpisode =
        Grouped(
            item("Porto vecchio", BaseItemKind.SERIES),
            listOf(
                BaseItem(
                    BaseItemDto(
                        id = UUID(1, 1),
                        type = BaseItemKind.EPISODE,
                        name = "La boa",
                        parentIndexNumber = 2,
                        indexNumber = 4,
                    ),
                ),
            ),
        )

    private val discovered =
        listOf("Il molo nord", "Libeccio", "La draga").mapIndexed { index, name ->
            DiscoverItem(
                id = index,
                type = if (index == 1) SeerrItemType.TV else SeerrItemType.MOVIE,
                title = name,
                subtitle = null,
                overview = null,
                availability = if (index == 0) SeerrAvailability.AVAILABLE else SeerrAvailability.UNKNOWN,
                releaseDate = LocalDate.of(2023, 1, 1),
                posterUrl = "discover/$index",
                backDropUrl = null,
                logoUrl = null,
                jellyfinItemId = null,
            )
        }

    private var person by mutableStateOf(false)
    private var body by mutableStateOf(SearchBody())
    private var combined by mutableStateOf(false)

    private fun show() {
        composeTestRule.setContent {
            WholphinTheme(true, AppThemeColors.PURPLE) {
                CompositionLocalProvider(
                    LocalImageUrlService provides imageUrlService,
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                    LocalStartMargin provides PageInset,
                ) {
                    // As under the app's menu, see pagePadding()
                    val page = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                    Box(page.padding(start = 48.dp, end = 16.dp)) {
                        if (person) Person() else Search()
                    }
                }
            }
        }
        settle()
    }

    @androidx.compose.runtime.Composable
    private fun Search() {
        SearchContent(
            query = mutableStateOf("ma"),
            searches = 0,
            body = body,
            options = SearchOptions(combined, false, listOf(BaseItemKind.MOVIE to true, BaseItemKind.SERIES to true), true),
            optionsActions = SearchOptionsActions({}, {}, {}, {}),
            actions = SearchActions({}, {}, { _, _, _ -> }, { _, _, _ -> }, {}, {}),
        )
    }

    @androidx.compose.runtime.Composable
    private fun Person() {
        PersonContent(
            person =
                PersonInfo(
                    name = "Ada Riva",
                    overview = "Attrice di esempio. ".repeat(20),
                    imageUrl = "person/ada",
                    birthDate = LocalDate.of(1970, 5, 2),
                    deathDate = null,
                    birthPlace = "Genova",
                    favorite = false,
                ),
            movies = DataLoadingState.Success(movies),
            series = DataLoadingState.Success(listOf(byName, byEpisode)),
            discovered = discovered,
            viewMore = true,
            showLogos = false,
            actions = PersonActions({}, {}, {}, {}, {}, {}),
        )
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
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

    private fun write(
        name: String,
        bitmap: Bitmap,
    ) {
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun film() = write("frame_%03d".format(frame++), picture())

    private fun save(name: String) = write(name, picture())

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        val focused = composeTestRule.onAllNodes(isFocused())
        focused[focused.fetchSemanticsNodes().size - 1].performKeyInput { pressKey(key) }
        settle()
        film()
    }

    @Test
    fun personPage() {
        assumeNotNull(folder)
        person = true
        show()
        film()
        save("1_persona")
        press(Key.DirectionDown)
        press(Key.DirectionRight, 2)
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        save("2_persona_serie")
        press(Key.DirectionDown)
        press(Key.DirectionRight, 3)
        save("3_persona_scopri")
        press(Key.DirectionUp, 3)
    }

    @Test
    fun searchPage() {
        assumeNotNull(folder)
        frame = 100
        body =
            SearchBody(
                rows =
                    listOf(
                        SearchRowModel(BaseItemKind.MOVIE, Found.Items(movies.map { Grouped(it) })),
                        SearchRowModel(BaseItemKind.SERIES, Found.Items(listOf(byName, byEpisode))),
                    ),
                discover = Found.Items(discovered),
            )
        show()
        film()
        save("4_ricerca")
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        save("5_ricerca_serie_da_episodio")
        press(Key.DirectionUp, 2)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        save("6_opzioni")
        press(Key.DirectionDown, 2)
        press(Key.DirectionCenter)
        press(Key.DirectionLeft, 2)

        combined = true
        body =
            SearchBody(
                combined = Found.Items(movies.map { Grouped(it) } + byName + byEpisode),
                discover = Found.Items(discovered),
            )
        settle()
        press(Key.DirectionLeft)
        press(Key.DirectionDown, 2)
        save("7_risultati_combinati")

        combined = false
        body = SearchBody(rows = listOf(SearchRowModel(BaseItemKind.MOVIE, Found.Items(emptyList()))))
        settle()
        check(composeTestRule.onAllNodesWithTag("search_message").fetchSemanticsNodes().isNotEmpty())
        film()
        save("8_nessun_risultato")
    }
}
