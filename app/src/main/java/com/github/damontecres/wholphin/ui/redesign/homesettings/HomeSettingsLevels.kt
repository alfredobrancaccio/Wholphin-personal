package com.github.damontecres.wholphin.ui.redesign.homesettings

/*
 * Wholphin-Personal redesign: what the column of "Customize Home" shows at each level. The entries,
 * their conditions & actions are the ones of ui/main/settings
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.filterOptionsFor
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.preferences.AppChoicePreference
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppSliderPreference
import com.github.damontecres.wholphin.preferences.AppSwitchPreference
import com.github.damontecres.wholphin.preferences.PrefContentScale
import com.github.damontecres.wholphin.services.HomeRowConfigDisplay
import com.github.damontecres.wholphin.ui.AspectRatio
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.components.ViewOptionImageType
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.data.getStringRes
import com.github.damontecres.wholphin.ui.data.rememberSortOptions
import com.github.damontecres.wholphin.ui.detail.possibleFavoriteTypes
import com.github.damontecres.wholphin.ui.formatTypeName
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.main.settings.HomePageSettingsState
import com.github.damontecres.wholphin.ui.main.settings.HomeRowConfigAction
import com.github.damontecres.wholphin.ui.main.settings.HomeRowPresets
import com.github.damontecres.wholphin.ui.main.settings.HomeSettingsViewModel
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.ui.main.settings.LibraryRowType
import com.github.damontecres.wholphin.ui.main.settings.MetaRowType
import com.github.damontecres.wholphin.ui.main.settings.Options
import com.github.damontecres.wholphin.ui.main.settings.getSupportedRowTypes
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.preferences.StringInput
import com.github.damontecres.wholphin.ui.redesign.library.arrow
import com.github.damontecres.wholphin.ui.redesign.settings.RowArrow
import com.github.damontecres.wholphin.ui.redesign.settings.RowSwitch
import com.github.damontecres.wholphin.ui.redesign.settings.SettingRow
import com.github.damontecres.wholphin.ui.redesign.settings.SliderSelector
import kotlinx.coroutines.Job
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder

internal sealed interface Level {
    val parent: Level?

    /** The title of the level above, null for the rows */
    val parentTitle: Int?

    data object Rows : Level {
        override val parent = null
        override val parentTitle = null
    }

    data class Row(
        val id: Int,
    ) : Level {
        override val parent = Rows
        override val parentTitle = R.string.personal_home_customize
    }

    data object AddRow : Level {
        override val parent = Rows
        override val parentTitle = R.string.personal_home_customize
    }

    data class LibraryTypes(
        val library: Library,
    ) : Level {
        override val parent = AddRow
        override val parentTitle = R.string.add_row
    }

    data object Favorites : Level {
        override val parent = AddRow
        override val parentTitle = R.string.add_row
    }

    data object Options : Level {
        override val parent = Rows
        override val parentTitle = R.string.personal_home_customize
    }

    data object Presets : Level {
        override val parent = Options
        override val parentTitle = R.string.personal_home_options
    }

    data object SaveLoad : Level {
        override val parent = Rows
        override val parentTitle = R.string.personal_home_customize
    }
}

@Composable
internal fun Level.title(state: HomePageSettingsState): String =
    when (this) {
        Level.Rows -> {
            stringResource(R.string.personal_home_customize)
        }

        is Level.Row -> {
            state.rows
                .firstOrNull { it.id == id }
                ?.title
                ?.getString()
                .orEmpty()
        }

        Level.AddRow -> {
            stringResource(R.string.add_row)
        }

        is Level.LibraryTypes -> {
            stringResource(R.string.add_row_for, library.name)
        }

        Level.Favorites -> {
            stringResource(R.string.add_row_for, stringResource(R.string.favorites))
        }

        Level.Options -> {
            stringResource(R.string.personal_home_options)
        }

        Level.Presets -> {
            stringResource(R.string.personal_home_presets)
        }

        Level.SaveLoad -> {
            stringResource(R.string.personal_home_save_load)
        }
    }

private fun Modifier.onFocused(action: () -> Unit) = onFocusChanged { if (it.isFocused) action() }

/** A line which does something when pressed */
private fun action(
    key: String,
    title: String,
    header: String? = null,
    opens: Boolean = false,
    state: String? = null,
    onClick: () -> Unit,
) = Line(key, header) { modifier ->
    SettingRow(
        title = title,
        onClick = onClick,
        state = state,
        modifier = modifier,
        trailing = if (opens) ({ RowArrow() }) else null,
    )
}

/** Held by the focus while the rows are read */
internal fun loadingLine() =
    Line("loading") { modifier ->
        SettingRow(title = stringResource(R.string.loading), onClick = {}, modifier = modifier)
    }

@Composable
internal fun levelLines(
    level: Level,
    state: HomePageSettingsState,
    preferences: AppPreferences,
    pluginActive: Boolean,
    viewModel: HomeSettingsViewModel,
    page: PageState,
    onFocusRow: (Int) -> Unit,
    onAdd: (() -> Job) -> Unit,
): List<Line> =
    when (level) {
        Level.Rows -> {
            rowsLines(state, page, onFocusRow)
        }

        is Level.Row -> {
            state.rows
                .firstOrNull { it.id == level.id }
                ?.let { rowLines(it, state, viewModel, page) }
                .orEmpty()
        }

        Level.AddRow -> {
            addRowLines(state, viewModel, page, onAdd)
        }

        is Level.LibraryTypes -> {
            libraryLines(level.library, viewModel, page, onAdd)
        }

        Level.Favorites -> {
            favoriteLines(state, viewModel, onAdd)
        }

        Level.Options -> {
            optionLines(preferences, viewModel, page)
        }

        Level.Presets -> {
            presetLines(viewModel)
        }

        Level.SaveLoad -> {
            saveLoadLines(state, pluginActive, viewModel, page)
        }
    }

@Composable
private fun rowsLines(
    state: HomePageSettingsState,
    page: PageState,
    onFocusRow: (Int) -> Unit,
): List<Line> {
    val add = stringResource(R.string.add_row)
    return state.rows.map { row ->
        Line(rowKey(row.id)) { modifier ->
            // Its menu has the focus: the row stays marked
            val marked =
                if (page.menuRow == row.id) {
                    Modifier.background(PlayerTheme.Content.copy(alpha = .14f), PlayerTheme.RowShape)
                } else {
                    Modifier
                }
            SettingRow(
                title = row.title.getString(),
                onClick = { page.menuRow = row.id },
                modifier =
                    modifier
                        .then(page.measured(row.id))
                        .then(marked)
                        .onFocused { onFocusRow(row.id) },
            )
        }
    } + action(FOCUS_ADD, "+  $add") { page.open(Level.AddRow, from = FOCUS_ADD) }
}

@Composable
private fun addRowLines(
    state: HomePageSettingsState,
    viewModel: HomeSettingsViewModel,
    page: PageState,
    onAdd: (() -> Job) -> Unit,
): List<Line> {
    val meta =
        listOf(MetaRowType.CONTINUE_WATCHING, MetaRowType.NEXT_UP, MetaRowType.COMBINED_CONTINUE_WATCHING).map { type ->
            action("meta_${type.name}", stringResource(type.stringId)) { onAdd { viewModel.addRow(type) } }
        }
    val libraryHeader = stringResource(R.string.library)
    val libraries =
        state.libraries.mapIndexed { index, library ->
            val key = "library_${library.itemId}"
            action(key, library.name, header = libraryHeader.takeIf { index == 0 }, opens = true) {
                page.open(Level.LibraryTypes(library), from = key)
            }
        }
    val more = stringResource(R.string.more)
    return meta + libraries +
        listOf(
            action("meta_favorites", stringResource(R.string.favorites), header = more, opens = true) {
                page.open(Level.Favorites, from = "meta_favorites")
            },
            action("meta_collection", stringResource(R.string.collection)) { page.panel = Panel.Search(BaseItemKind.BOX_SET) },
            action("meta_playlist", stringResource(R.string.playlist)) { page.panel = Panel.Search(BaseItemKind.PLAYLIST) },
        )
}

@Composable
private fun libraryLines(
    library: Library,
    viewModel: HomeSettingsViewModel,
    page: PageState,
    onAdd: (() -> Job) -> Unit,
): List<Line> =
    remember(library) { getSupportedRowTypes(library) }.map { type ->
        action("type_${type.name}", stringResource(type.stringId)) {
            when (type) {
                LibraryRowType.COLLECTION -> page.panel = Panel.Search(BaseItemKind.BOX_SET)
                LibraryRowType.PLAYLIST -> page.panel = Panel.Search(BaseItemKind.PLAYLIST)
                else -> onAdd { viewModel.addRow(library, type) }
            }
        }
    }

@Composable
private fun favoriteLines(
    state: HomePageSettingsState,
    viewModel: HomeSettingsViewModel,
    onAdd: (() -> Job) -> Unit,
): List<Line> =
    remember(state.libraries) { state.libraries.possibleFavoriteTypes(true) }.map { kind ->
        action("favorite_${kind.name}", stringResource(formatTypeName(kind))) { onAdd { viewModel.addFavoriteRow(kind) } }
    }

/** A setting of a row or of the Home, drawn by what it is */
@Suppress("UNCHECKED_CAST")
@Composable
private fun <T> preferenceLine(
    preference: AppPreference<T, *>,
    value: () -> T,
    onChange: (T) -> Unit,
    page: PageState,
    header: String? = null,
    onClick: () -> Unit = {},
): Line {
    val key = "pref_${preference.title}_$header"
    val title = stringResource(preference.title)
    return when (preference) {
        is AppSliderPreference<*> -> {
            val slider = preference as AppSliderPreference<T>
            Line(key, header) { modifier ->
                SliderSelector(
                    preference = slider,
                    value = slider.getter(value()),
                    onChange = { onChange(slider.setter(value(), it)) },
                    modifier = modifier,
                )
            }
        }

        is AppSwitchPreference<*> -> {
            val switch = preference as AppSwitchPreference<T>
            Line(key, header) { modifier ->
                val on = switch.getter(value())
                SettingRow(
                    title = title,
                    onClick = { onChange(switch.setter(value(), !on)) },
                    modifier = modifier,
                    trailing = { RowSwitch(on) },
                )
            }
        }

        is AppChoicePreference<*, *> -> {
            val choice = preference as AppChoicePreference<T, Any>
            val names = stringArrayResource(choice.displayValues).toList()
            val index = choice.valueToIndex(choice.getter(value()))
            action(key, title, header = header, state = names.getOrNull(index)) {
                page.panel =
                    Panel.Choice(title, names, index) { onChange(choice.setter(value(), choice.indexToValue(it))) }
            }
        }

        else -> {
            action(key, title, header = header, onClick = onClick)
        }
    }
}

/** What "Use thumbnail images" sets, as in the current screen */
internal fun HomeRowViewOptions.withThumbs() =
    copy(
        heightDp = Cards.HEIGHT_EPISODE,
        spacing = 20,
        imageType = ViewOptionImageType.THUMB,
        aspectRatio = AspectRatio.WIDE,
        contentScale = PrefContentScale.FIT,
        episodeImageType = ViewOptionImageType.THUMB,
        episodeAspectRatio = AspectRatio.WIDE,
        episodeContentScale = PrefContentScale.FIT,
    )

@Suppress("UNCHECKED_CAST")
@Composable
private fun rowLines(
    row: HomeRowConfigDisplay,
    state: HomePageSettingsState,
    viewModel: HomeSettingsViewModel,
    page: PageState,
): List<Line> {
    val config = row.config
    val groups =
        when (config) {
            is HomeRowConfig.ContinueWatching, is HomeRowConfig.ContinueWatchingCombined -> Options.OPTIONS_EPISODES
            is HomeRowConfig.Genres -> Options.GENRE_OPTIONS
            else -> Options.OPTIONS
        }
    val default = if (config is HomeRowConfig.Genres) HomeRowViewOptions.genreDefault else HomeRowViewOptions()

    // The last ones, not those of when the line or its panel was made
    fun options() =
        viewModel.state.value.rows
            .firstOrNull { it.id == row.id }
            ?.config
            ?.viewOptions ?: config.viewOptions

    fun set(options: HomeRowViewOptions) = viewModel.updateViewOptions(row.id, options)

    val lines = mutableListOf<Line>()
    groups.forEach { group ->
        val name = stringResource(group.title)
        group.preferences.forEachIndexed { index, item ->
            val preference = item as AppPreference<HomeRowViewOptions, Any>
            lines +=
                preferenceLine(
                    preference = preference,
                    value = ::options,
                    onChange = ::set,
                    page = page,
                    header = name.takeIf { index == 0 && groups.size > 1 },
                    onClick = {
                        if (item === Options.ViewOptionsReset) set(default)
                        if (item === Options.ViewOptionsUseThumb) set(options().withThumbs())
                    },
                )
        }
    }

    fun combine(action: HomeRowConfigAction) {
        viewModel.onConfigAction(row, action)
        page.toRows(rowKey(row.id))
    }
    when (config) {
        is HomeRowConfig.ContinueWatchingCombined -> {
            lines += action("split", stringResource(R.string.split_into_separate_rows)) { combine(HomeRowConfigAction.Split) }
        }

        is HomeRowConfig.ContinueWatching, is HomeRowConfig.NextUp -> {
            lines += action("combine", stringResource(R.string.combine_continue_next)) { combine(HomeRowConfigAction.Combine) }
        }

        is HomeRowConfig.ByParent -> {
            lines += byParentLines(row, config, state.libraries.firstOrNull { it.itemId == config.parentId }, viewModel, page)
        }

        else -> {}
    }
    return lines
}

@Composable
private fun byParentLines(
    row: HomeRowConfigDisplay,
    config: HomeRowConfig.ByParent,
    library: Library?,
    viewModel: HomeSettingsViewModel,
    page: PageState,
): List<Line> {
    val name = config.title ?: library?.name ?: stringResource(R.string.unknown)
    val titleLabel = stringResource(R.string.title)
    val sortLabel = stringResource(R.string.sort)
    val sort = config.sort ?: SortAndDirection(ItemSortBy.DEFAULT, SortOrder.ASCENDING)
    val sortOptions = rememberSortOptions(library?.collectionType)
    val sortNames = sortOptions.map { stringResource(getStringRes(it)) }
    val arrow = sort.arrow().orEmpty()
    val filters = filterOptionsFor(library?.collectionType)
    val count = config.filter.countFilters(filters)
    return listOf(
        action("row_title", titleLabel, state = name) {
            page.panel =
                Panel.Text(
                    StringInput(
                        title = titleLabel,
                        value = name,
                        keyboardOptions =
                            KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                autoCorrectEnabled = true,
                                keyboardType = KeyboardType.Text,
                            ),
                        onSubmit = {
                            viewModel.onConfigChange(row, config.copy(title = it))
                            page.panel = null
                        },
                        maxLines = 1,
                        confirmDiscard = false,
                    ),
                )
        },
        action("row_sort", sortLabel, state = "${stringResource(getStringRes(sort.sort))} $arrow".trim()) {
            val selected = sortOptions.indexOf(sort.sort)
            val names = sortNames.mapIndexed { index, it -> if (index == selected) "$it $arrow".trim() else it }
            page.panel =
                Panel.Choice(sortLabel, names, selected) {
                    val chosen = sortOptions[it]
                    // As in the current screen: the same again turns it round
                    val new =
                        if (config.sort?.sort == chosen) {
                            config.sort.flip()
                        } else if (chosen == ItemSortBy.DEFAULT) {
                            null
                        } else {
                            SortAndDirection(chosen, SortOrder.ASCENDING)
                        }
                    viewModel.onConfigChange(row, config.copy(sort = new))
                }
        },
        action(
            "row_filter",
            stringResource(R.string.filter),
            opens = true,
            state =
                if (count > 0) {
                    pluralStringResource(R.plurals.filters, count, count)
                } else {
                    stringResource(R.string.none)
                },
        ) { page.panel = Panel.Filter(row.id, library) },
    )
}

@Composable
private fun optionLines(
    preferences: AppPreferences,
    viewModel: HomeSettingsViewModel,
    page: PageState,
): List<Line> {
    val scope = rememberCoroutineScope()
    val current = { viewModel.preferencesDataStore }

    // Saved at once, as in the current screen
    val save: (AppPreferences) -> Unit = { new -> scope.launchIO { current().updateData { new } } }
    return listOf(
        preferenceLine(AppPreference.HomePageItems, { preferences }, save, page),
        preferenceLine(AppPreference.RewatchNextUp, { preferences }, save, page),
        preferenceLine(AppPreference.MaxDaysNextUp, { preferences }, save, page),
        preferenceLine(AppPreference.HomeClickToPlay, { preferences }, save, page),
        action("bigger", stringResource(R.string.increase_all_cards_size)) { viewModel.resizeCards(1) },
        action("smaller", stringResource(R.string.decrease_all_cards_size)) { viewModel.resizeCards(-1) },
        action("presets", stringResource(R.string.personal_home_presets), opens = true) {
            page.open(Level.Presets, from = "presets")
        },
        action("removed", stringResource(R.string.personal_home_removed_next_up)) { page.panel = Panel.Removed },
    )
}

@Composable
private fun presetLines(viewModel: HomeSettingsViewModel): List<Line> =
    listOf(
        R.string.display_preset_default to HomeRowPresets.WholphinDefault,
        R.string.display_preset_compact to HomeRowPresets.WholphinCompact,
        R.string.display_preset_series_thumb to HomeRowPresets.SeriesThumbs,
        R.string.display_preset_episode_thumbnails to HomeRowPresets.EpisodeThumbnails,
    ).map { (name, preset) ->
        action("preset_$name", stringResource(name)) { viewModel.applyPreset(preset) }
    }

@Composable
private fun saveLoadLines(
    state: HomePageSettingsState,
    pluginActive: Boolean,
    viewModel: HomeSettingsViewModel,
    page: PageState,
): List<Line> {
    val source = "${stringResource(R.string.personal_home_source)}: ${stringResource(state.source.stringResId)}"

    @Composable
    fun asking(
        key: String,
        title: Int,
        question: Int = R.string.overwrite_local_settings,
        header: String? = null,
        onConfirm: () -> Unit,
    ) = action(key, stringResource(title), header = header) { page.panel = Panel.Confirm(question, onConfirm) }

    val lines = mutableListOf<Line>()
    lines += asking("load_server", R.string.load_from_server, header = source) { viewModel.loadFromRemote() }
    if (pluginActive) {
        lines += asking("load_plugin", R.string.load_from_server_plugin) { viewModel.loadFromRemotePlugin() }
    }
    lines += asking("load_web", R.string.load_from_web_client) { viewModel.loadFromRemoteWeb() }
    lines +=
        asking("reset", R.string.personal_home_reset) {
            page.toRows(FOCUS_SAVE)
            viewModel.resetToDefault()
        }
    lines += action("save_local", stringResource(R.string.save_to_local)) { viewModel.saveToLocal() }
    lines += asking("save_server", R.string.save_to_server, R.string.overwrite_server_settings) { viewModel.saveToRemote() }
    return lines
}
