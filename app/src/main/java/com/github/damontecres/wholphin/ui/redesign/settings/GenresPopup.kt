package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: the genres wanted & those never to show, all on one box. OK goes round
 * the three states of a genre & each change is kept at once
 */

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.tryRequestFocus
import java.util.UUID
import kotlin.math.abs

private val PopupWidth = 660.dp
private val BoxGap = 8.dp
private val BoxPadding = 10.dp
private val MarkRoom = 20.dp
private val Never = Color(0xFFE5675F)

internal enum class GenreMark { NONE, ONLY, NEVER }

internal data class GenreMarks(
    val only: Set<UUID>,
    val never: Set<UUID>,
) {
    fun of(id: UUID): GenreMark =
        when (id) {
            in never -> GenreMark.NEVER
            in only -> GenreMark.ONLY
            else -> GenreMark.NONE
        }

    /** Indifferent, only these, never, indifferent */
    fun next(id: UUID): GenreMarks =
        when (of(id)) {
            GenreMark.NONE -> GenreMarks(only + id, never)
            GenreMark.ONLY -> GenreMarks(only - id, never + id)
            GenreMark.NEVER -> GenreMarks(only - id, never - id)
        }
}

/** "A, B or C" */
internal fun either(
    names: List<String>,
    or: String,
): String = if (names.size < 2) names.joinToString() else names.dropLast(1).joinToString(", ") + or + names.last()

/** The value of the line: "All", "3 chosen", "2 left out", "3 chosen, 2 left out" */
@Composable
internal fun genresValue(marks: GenreMarks): String =
    listOfNotNull(
        marks.only.size
            .takeIf { it > 0 }
            ?.let { pluralStringResource(R.plurals.personal_genres_chosen, it, it) },
        marks.never.size
            .takeIf { it > 0 }
            ?.let { pluralStringResource(R.plurals.personal_genres_left_out, it, it) },
    ).joinToString(", ").ifEmpty { stringResource(R.string.personal_genres_all) }

/**
 * @param genres in alphabetical order
 * @param count titles left & titles there are, null if not known
 */
@Composable
internal fun GenresPopup(
    genres: Map<UUID, String>,
    marks: GenreMarks,
    count: Pair<Int, Int>?,
    onChange: (GenreMarks) -> Unit,
    onDismiss: () -> Unit,
) {
    val ids = genres.keys.toList()
    // Names of genres which are gone count for nothing
    val only = ids.filter { marks.of(it) == GenreMark.ONLY }
    val never = ids.filter { marks.of(it) == GenreMark.NEVER }
    val keys = remember { List(3) { FocusRequester() } }
    val keyPlaces = remember { FloatArray(3) }
    val boxes = remember(ids) { ids.associateWith { FocusRequester() } }
    val boxPlaces = remember { HashMap<UUID, Float>() }
    var started by remember { mutableStateOf(false) }
    val active = listOf(only.isNotEmpty(), never.isNotEmpty(), only.isNotEmpty() || never.isNotEmpty())

    /** A key which has nothing left to take away passes the focus on */
    fun clear(
        key: Int,
        new: GenreMarks,
    ) {
        val left = listOf(new.only.isNotEmpty(), new.never.isNotEmpty(), new.only.isNotEmpty() || new.never.isNotEmpty())
        if (!left[key]) {
            val near = (0..2).filter { it != key && left[it] }.minByOrNull { abs(it - key) }
            if (near != null) keys[near].tryRequestFocus() else ids.firstOrNull()?.let { boxes.getValue(it).tryRequestFocus() }
        }
        onChange(new)
    }

    val words =
        @Composable { short: Boolean ->
            val or = stringResource(R.string.personal_genres_or)
            val parts =
                listOfNotNull(
                    only.takeIf { it.isNotEmpty() }?.let { list ->
                        stringResource(
                            R.string.personal_genres_only,
                            if (short) {
                                pluralStringResource(R.plurals.personal_genres_count, list.size, list.size)
                            } else {
                                either(list.map { genres.getValue(it) }, or)
                            },
                        )
                    },
                    never.takeIf { it.isNotEmpty() }?.let { list ->
                        stringResource(
                            R.string.personal_genres_never,
                            if (short) {
                                pluralStringResource(R.plurals.personal_genres_count, list.size, list.size)
                            } else {
                                either(list.map { genres.getValue(it) }, or)
                            },
                        )
                    },
                )
            val sentence = parts.ifEmpty { listOf(stringResource(R.string.personal_genres_none_marked)) }
            val counted = count?.let { stringResource(R.string.personal_featured_count_titles, it.first, it.second) }
            (sentence + listOfNotNull(counted)).joinToString(" · ").replaceFirstChar { it.uppercase() }
        }
    val long = words(false)
    val short = words(true)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val note = LocalTextStyle.current.merge(TextStyle(fontSize = AppText.Note))
    // The box, less its padding
    val room = with(density) { (PopupWidth - 48.dp).roundToPx() }
    val fits = remember(long, room, note) { measurer.measure(long, note).size.width <= room }

    PopupBox(
        title = stringResource(R.string.genres),
        subtitle = if (fits) long else short,
        width = PopupWidth,
        onDismiss = onDismiss,
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(BoxGap), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.personal_genres_clear),
                    color = PlayerTheme.ContentMuted,
                    fontSize = AppText.Note,
                    modifier = Modifier.padding(end = 4.dp),
                )
                val spoken =
                    listOf(
                        pluralStringResource(R.plurals.personal_genres_clear_chosen, only.size, only.size),
                        pluralStringResource(R.plurals.personal_genres_clear_left_out, never.size, never.size),
                        stringResource(R.string.personal_genres_clear_all_spoken),
                    )

                @Composable
                fun key(
                    index: Int,
                    onClick: () -> Unit,
                    inside: @Composable () -> Unit,
                ) {
                    val place =
                        Modifier
                            .height(32.dp)
                            .testTag("genres_clear_$index")
                            .semantics { contentDescription = spoken[index] }
                            .onGloballyPositioned { keyPlaces[index] = it.positionInRoot().x + it.size.width / 2 }
                    if (active[index]) {
                        PopupKey(onClick = onClick, modifier = place.focusRequester(keys[index])) { KeyFace(inside) }
                    } else {
                        // Nothing to take away: the focus passes by
                        androidx.compose.foundation.layout
                            .Box(place.alpha(.35f)) { KeyFace(inside) }
                    }
                }
                key(0, { clear(0, marks.copy(only = emptySet())) }) {
                    Mark(R.drawable.personal_ic_check, LocalContentColor.current)
                    Text(only.size.toString(), fontSize = AppText.Body)
                }
                key(1, { clear(1, marks.copy(never = emptySet())) }) {
                    Mark(R.drawable.personal_ic_close, Never)
                    Text(never.size.toString(), fontSize = AppText.Body)
                }
                key(2, { clear(2, GenreMarks(emptySet(), emptySet())) }) {
                    Text(stringResource(R.string.personal_genres_clear_all), fontSize = AppText.Body)
                }
            }
        },
    ) {
        Spacer(Modifier.height(20.dp))
        if (ids.isEmpty()) {
            // The server has not answered: something holds the focus, so that Back closes
            val focus = remember { FocusRequester() }
            PopupKey(
                onClick = onDismiss,
                modifier =
                    Modifier
                        .focusRequester(focus)
                        .onGloballyPositioned { if (!started) started = focus.tryRequestFocus() },
            ) {
                Text(
                    text = stringResource(R.string.personal_genres_unknown),
                    fontSize = AppText.Body,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        BoxWithConstraints(Modifier.weight(1f, fill = false)) {
            // Fewer columns rather than a name broken in two or cut
            val body = LocalTextStyle.current.merge(TextStyle(fontSize = AppText.Body))
            val longest =
                remember(genres, body) {
                    genres.values
                        .flatMap { it.split(' ') }
                        .maxOfOrNull { measurer.measure(it, body, constraints = Constraints()).size.width } ?: 0
                }
            val columns =
                (4 downTo 2).firstOrNull {
                    val box = (constraints.maxWidth - with(density) { (BoxGap * (it - 1)).toPx() }) / it
                    longest <= box - with(density) { (BoxPadding * 2 + MarkRoom).toPx() }
                } ?: 1
            Column(
                verticalArrangement = Arrangement.spacedBy(BoxGap),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                ids.chunked(columns).forEachIndexed { row, line ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(BoxGap),
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    ) {
                        line.forEach { id ->
                            // The surface does not hand its share of the row on: a box around it does
                            Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) {
                                GenreBox(
                                    name = genres.getValue(id),
                                    mark = marks.of(id),
                                    onClick = { onChange(marks.next(id)) },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .focusRequester(boxes.getValue(id))
                                            .onGloballyPositioned {
                                                boxPlaces[id] = it.positionInRoot().x + it.size.width / 2
                                                if (!started && id == ids.first()) {
                                                    started = boxes.getValue(id).tryRequestFocus()
                                                }
                                            }.onPreviewKeyEvent {
                                                if (row > 0 || it.key != Key.DirectionUp) return@onPreviewKeyEvent false
                                                if (it.type == KeyEventType.KeyDown) {
                                                    val here = boxPlaces[id] ?: 0f
                                                    (0..2)
                                                        .filter { key -> active[key] }
                                                        .minByOrNull { key -> abs(keyPlaces[key] - here) }
                                                        ?.let { key -> keys[key].tryRequestFocus() }
                                                }
                                                true
                                            },
                                )
                            }
                        }
                        repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Legend()
    }
}

@Composable
private fun KeyFace(inside: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxHeight().padding(horizontal = 14.dp),
    ) {
        inside()
    }
}

@Composable
private fun Mark(
    @DrawableRes icon: Int,
    color: Color,
) = Icon(painter = painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))

@Composable
private fun GenreBox(
    name: String,
    mark: GenreMark,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val state =
        stringResource(
            when (mark) {
                GenreMark.NONE -> R.string.personal_genres_indifferent
                GenreMark.ONLY -> R.string.personal_genres_only_these
                GenreMark.NEVER -> R.string.personal_genres_never_show
            },
        )
    PopupKey(
        onClick = onClick,
        container =
            when (mark) {
                GenreMark.NONE -> Color.White.copy(alpha = .05f)
                GenreMark.ONLY -> Color.White.copy(alpha = .18f)
                GenreMark.NEVER -> Color.Transparent
            },
        content =
            when (mark) {
                GenreMark.NONE -> PlayerTheme.ContentMuted
                GenreMark.ONLY -> PlayerTheme.Content
                GenreMark.NEVER -> Never
            },
        outline = Never.copy(alpha = .6f).takeIf { mark == GenreMark.NEVER },
        shape = RoundedCornerShape(6.dp),
        modifier =
            modifier
                .testTag("genre_$name")
                .onFocusChanged { focused = it.isFocused }
                .semantics { stateDescription = state },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .heightIn(min = 40.dp)
                    .padding(horizontal = BoxPadding, vertical = 6.dp),
        ) {
            Text(
                text = name,
                fontSize = AppText.Body,
                lineHeight = AppText.BodyLine,
                textDecoration = TextDecoration.LineThrough.takeIf { mark == GenreMark.NEVER },
                modifier = Modifier.weight(1f),
            )
            when (mark) {
                GenreMark.NONE -> Spacer(Modifier.width(MarkRoom))

                GenreMark.ONLY -> Mark(R.drawable.personal_ic_check, LocalContentColor.current)

                // Black with the focus, as the words
                GenreMark.NEVER -> Mark(R.drawable.personal_ic_close, if (focused) LocalContentColor.current else Never)
            }
        }
    }
}

@Composable
private fun Legend() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        @Composable
        fun words(
            text: Int,
            color: Color = PlayerTheme.ContentMuted,
        ) = Text(text = stringResource(text), color = color, fontSize = 13.sp, lineHeight = AppText.NoteLine)
        words(R.string.personal_genres_legend)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Mark(R.drawable.personal_ic_check, PlayerTheme.Content)
            words(R.string.personal_genres_only_these, PlayerTheme.Content)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Mark(R.drawable.personal_ic_close, Never)
            words(R.string.personal_genres_never_show, PlayerTheme.Content)
        }
        words(R.string.personal_genres_legend_none)
    }
}
