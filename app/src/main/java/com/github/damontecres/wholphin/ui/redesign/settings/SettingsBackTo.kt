package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: the key above the title of each settings page, which says where it goes
 */

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.redesign.AppText

internal class SettingsBackTo(
    val title: Int,
    val go: () -> Unit,
)

/** Null where there is nowhere to go, as in the tests of a single page */
internal val LocalSettingsBackTo = staticCompositionLocalOf<SettingsBackTo?> { null }

private val BackHeight = 30.dp
internal val BackPadding = 10.dp

/** The first page always goes Home, wherever it was opened from; the others to the settings before them */
internal fun settingsBackTo(
    destination: Destination,
    navigation: NavigationManager,
): SettingsBackTo {
    val before = navigation.backStack.getOrNull(navigation.backStack.lastIndexOf(destination) - 1)
    val title = before?.let { settingsPageTitle(it) }
    return if (title == null || destination == Destination.Settings(PreferenceScreenOption.BASIC)) {
        SettingsBackTo(R.string.home, navigation::goToHome)
    } else {
        SettingsBackTo(title, navigation::goBack)
    }
}

/** Null for a page which is not of the settings */
private fun settingsPageTitle(destination: Destination): Int? =
    when (destination) {
        is Destination.Settings -> settingsTitle(destination.screen)
        is Destination.SubtitleSettings -> if (destination.hdr) R.string.hdr_subtitle_style else R.string.subtitle_style
        Destination.CardSettings -> R.string.card_customization
        Destination.FeaturedSettings -> R.string.personal_home_featured
        Destination.UserAppPreferences -> R.string.personal_preferred_languages
        else -> null
    }

@Composable
internal fun BackToKey(
    to: SettingsBackTo,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = to.go,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.ContentMuted,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier.heightIn(min = BackHeight).testTag("settings_back"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.heightIn(min = BackHeight).padding(start = BackPadding, end = BackPadding + 2.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.personal_ic_back),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(to.title),
                fontSize = AppText.Note,
                lineHeight = AppText.NoteLine,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
