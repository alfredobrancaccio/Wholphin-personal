package com.github.damontecres.wholphin.ui.redesign.together

/*
 * Wholphin-Personal: the screens of "Watch together": the panel beside a title, the page of the groups,
 * the wait while entering & what is shown over the video
 */

import android.text.format.DateUtils
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.services.personal.together.GroupLink
import com.github.damontecres.wholphin.services.personal.together.TogetherFailure
import com.github.damontecres.wholphin.services.personal.together.TogetherGroup
import com.github.damontecres.wholphin.services.personal.together.TogetherNotice
import com.github.damontecres.wholphin.services.personal.together.TogetherService
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.dialogs.CenterPanel
import com.github.damontecres.wholphin.ui.showToast
import com.github.damontecres.wholphin.ui.tryRequestFocus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import javax.inject.Inject

/** Null where there is no "Watch together", such as in tests of a page on its own */
val LocalTogether = compositionLocalOf<TogetherService?> { null }

@HiltViewModel
class TogetherViewModel
    @Inject
    constructor(
        val together: TogetherService,
    ) : ViewModel()

@Composable
fun rememberTogether(): TogetherService = hiltViewModel<TogetherViewModel>().together

@Composable
internal fun TogetherIcon(
    @DrawableRes icon: Int,
    tint: Color? = null,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = tint ?: androidx.tv.material3.LocalContentColor.current,
        modifier = Modifier.size(18.dp),
    )
}

/** "Giulia, Marco · playing" */
@Composable
internal fun TogetherGroup.about(): String =
    listOfNotNull(
        members.joinToString(", ").ifBlank { null },
        stringResource(if (playing) R.string.personal_together_playing else R.string.personal_together_paused_state),
    ).joinToString(" · ")

/** The rows of the panel beside a title */
@Composable
internal fun togetherRows(
    title: String,
    resumeMs: Long,
    canCreate: Boolean,
    groups: List<TogetherGroup>,
    onCreate: (Long) -> Unit,
    onJoin: (TogetherGroup) -> Unit,
): List<PanelRow> {
    val rows = mutableListOf<PanelRow>()
    val icon: @Composable () -> Unit = { TogetherIcon(R.drawable.personal_ic_together) }
    if (canCreate) {
        if (resumeMs > 0) {
            rows +=
                PanelRow(
                    title =
                        stringResource(
                            R.string.personal_together_create_from,
                            DateUtils.formatElapsedTime(resumeMs / 1000),
                        ),
                    header = title,
                    image = icon,
                    testTag = "together_create_resume",
                ) { onCreate(resumeMs) }
        }
        rows +=
            PanelRow(
                title =
                    stringResource(
                        if (resumeMs > 0) R.string.personal_together_create_start else R.string.personal_together_create,
                    ),
                header = title.takeIf { resumeMs <= 0 },
                image = icon,
                testTag = "together_create",
            ) { onCreate(0L) }
    }
    groups.forEachIndexed { index, group ->
        rows +=
            PanelRow(
                title = group.name,
                secondary = group.about(),
                header = stringResource(R.string.personal_together_open_groups).takeIf { index == 0 },
                image = icon,
            ) { onJoin(group) }
    }
    return rows
}

/** The page of the open groups, reached from the main menu */
@Composable
fun TogetherPage(modifier: Modifier = Modifier) {
    val together = LocalTogether.current ?: return
    val groups by together.groups.collectAsState()
    LaunchedEffect(together) {
        while (true) {
            together.refreshGroups()
            delay(REFRESH_MS)
        }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(top = PlayerTheme.TopPadding, end = PlayerTheme.ScreenPadding).testTag("together_page"),
    ) {
        Text(
            text = stringResource(R.string.personal_together),
            fontSize = AppText.Heading,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text =
                if (groups.isEmpty()) {
                    stringResource(R.string.personal_together_no_groups)
                } else {
                    pluralStringResource(R.plurals.personal_together_groups, groups.size, groups.size)
                },
            fontSize = AppText.Body,
        )
        val enter = stringResource(R.string.personal_together_enter)
        PanelList(
            groups.map { group ->
                PanelRow(
                    title = group.name,
                    secondary = group.about(),
                    value = enter,
                    image = { TogetherIcon(R.drawable.personal_ic_together) },
                ) { together.join(group) }
            },
            initialIndex = 0,
        )
    }
}

/** What a notice says, shown as a toast out of the player */
internal fun TogetherNotice.text(resources: android.content.res.Resources): String =
    when (this) {
        TogetherNotice.Paused -> {
            resources.getString(R.string.personal_together_notice_paused)
        }

        is TogetherNotice.Seek -> {
            resources.getString(
                R.string.personal_together_notice_seek,
                DateUtils.formatElapsedTime(positionMs / 1000),
            )
        }

        is TogetherNotice.Joined -> {
            resources.getString(R.string.personal_together_notice_joined, name)
        }

        is TogetherNotice.Left -> {
            resources.getString(R.string.personal_together_notice_left, name)
        }

        TogetherNotice.LinkLost -> {
            resources.getString(R.string.personal_together_notice_lost)
        }

        TogetherNotice.Gone -> {
            resources.getString(R.string.personal_together_notice_gone)
        }

        is TogetherNotice.Failed -> {
            resources.getString(
                when (failure) {
                    TogetherFailure.CREATE -> R.string.personal_together_create_failed
                    TogetherFailure.JOIN -> R.string.personal_together_join_failed
                    TogetherFailure.LIBRARY -> R.string.personal_together_library_denied
                },
            )
        }
    }

/** Out of the player: the wait while entering a group, & what goes wrong */
@Composable
fun TogetherEntering(together: TogetherService) {
    val state by together.state.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current
    LaunchedEffect(together) {
        together.notices.collectLatest {
            if (!together.state.value.inPlayer && (it is TogetherNotice.Failed || it == TogetherNotice.Gone)) {
                showToast(context, it.text(resources), Toast.LENGTH_LONG)
            }
        }
    }
    if (state.active && !state.inPlayer) {
        val cancel = remember { FocusRequester() }
        CenterPanel(
            onDismiss = together::leave,
            title = stringResource(R.string.personal_together_joining, state.group?.name ?: state.joining.orEmpty()),
        ) {
            Text(
                text = stringResource(R.string.personal_together_joining_note),
                fontSize = AppText.Note,
                color = PlayerTheme.Content,
            )
            PanelList(
                listOf(PanelRow(title = stringResource(R.string.cancel)) { together.leave() }),
                // The window scrolls: the list needs its own limit
                modifier = Modifier.heightIn(max = ButtonsHeight).focusRequester(cancel),
            )
        }
    }
}

/** A short line over the video */
@Composable
private fun Notice(
    @DrawableRes icon: Int,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            modifier
                .background(PlayerTheme.Surface, PlayerTheme.RowShape)
                .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        TogetherIcon(icon, PlayerTheme.Content)
        Text(text = text, color = PlayerTheme.Content, fontSize = AppText.Body)
    }
}

/**
 * Over the video: how many are in the group, the short notices (at the top, one at a time, so subtitles
 * stay in sight), the wait & the connection gone
 *
 * @param showCount false while the controls show it. Without them the number is there only for a moment,
 * on entering & when somebody comes or goes
 */
@Composable
fun TogetherLayer(
    showCount: Boolean,
    modifier: Modifier = Modifier,
) {
    val together = LocalTogether.current ?: return
    val state by together.state.collectAsState()
    val resources = LocalResources.current
    var notice by remember { mutableStateOf<TogetherNotice?>(null) }
    // Also when the names stay the same, such as one user with a second device
    var movements by remember { mutableIntStateOf(0) }
    var countShown by remember { mutableStateOf(false) }
    LaunchedEffect(state.group?.id, state.group?.members, movements) {
        countShown = state.group != null
        delay(COUNT_MS)
        countShown = false
    }
    LaunchedEffect(together) {
        together.notices.collectLatest {
            if (it is TogetherNotice.Joined || it is TogetherNotice.Left) movements++
            notice = it
            delay(NOTICE_MS)
            notice = null
        }
    }
    // Closed with Back, it stays closed until the connection is lost again
    var closed by remember { mutableStateOf(false) }
    LaunchedEffect(state.link) { if (state.link != GroupLink.LOST) closed = false }

    Box(modifier.fillMaxSize()) {
        // With the controls on screen they have it: gone at once, not faded
        if (showCount) {
            AnimatedVisibility(
                visible = countShown && state.group != null && state.link == GroupLink.OK,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopEnd).padding(vertical = 16.dp, horizontal = 24.dp),
            ) {
                GroupCount(state.group?.members?.size ?: 0)
            }
        }
        notice?.let {
            val icon =
                when (it) {
                    is TogetherNotice.Seek -> {
                        if (it.forward) R.drawable.personal_ic_jump_forward else R.drawable.personal_ic_jump_back
                    }

                    else -> {
                        R.drawable.personal_ic_together
                    }
                }
            Notice(
                icon,
                it.text(resources),
                Modifier.align(Alignment.TopCenter).padding(top = 20.dp).testTag("together_notice"),
            )
        }
        if (state.waiting) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.align(Alignment.Center),
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.width(36.dp).size(36.dp),
                )
                Notice(R.drawable.personal_ic_together, stringResource(R.string.personal_together_waiting))
            }
        }
    }

    if (state.link == GroupLink.LOST && !closed) {
        val focus = remember { FocusRequester() }
        CenterPanel(
            onDismiss = { closed = true },
            title = stringResource(R.string.personal_together_lost_title),
            atTop = true,
        ) {
            // The video goes on: it & its subtitles stay as they are
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect { window?.setDimAmount(0f) }
            Text(
                text = stringResource(R.string.personal_together_lost_text),
                color = PlayerTheme.Content,
                fontSize = AppText.Note,
            )
            PanelList(
                listOf(
                    PanelRow(title = stringResource(R.string.personal_together_retry)) { together.retry() },
                    PanelRow(title = stringResource(R.string.personal_together_continue)) { together.leave() },
                ),
                modifier = Modifier.heightIn(max = ButtonsHeight).focusRequester(focus),
            )
        }
        LaunchedEffect(Unit) { focus.tryRequestFocus() }
    }
}

@Composable
internal fun GroupCount(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.testTag("together_count"),
    ) {
        TogetherIcon(R.drawable.personal_ic_together, Color.White)
        Text(text = count.toString(), color = Color.White, fontSize = AppText.Note, fontWeight = FontWeight.SemiBold)
    }
}

private val ButtonsHeight = 160.dp
private const val NOTICE_MS = 3_000L
private const val COUNT_MS = 3_000L
private const val REFRESH_MS = 5_000L
