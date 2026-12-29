package com.github.damontecres.wholphin.ui.preferences

/*
 * Wholphin-Personal: "Use the preferred language" without one says that nothing changes
 */

import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.JellyfinUser
import com.github.damontecres.wholphin.data.model.ServerUserConfig
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AudioChangeSubtitles
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.getPreferredLanguage
import org.jellyfin.sdk.model.api.MediaStreamType

fun subtitlesAfterAudioChoice(
    preferences: AppPreferences,
    user: JellyfinUser?,
    userDto: ServerUserConfig?,
) = if (
    preferences.playbackPreferences.subtitlesAfterAudioChange == AudioChangeSubtitles.PREFERRED_LANGUAGE &&
    getPreferredLanguage(
        MediaStreamType.SUBTITLE,
        UserPreferences(preferences, user?.appPreferences),
        userDto?.configuration,
    ) == null
) {
    AppPreference.SubtitlesAfterAudioChange.copy(summary = R.string.personal_no_preferred_subtitle_language)
} else {
    AppPreference.SubtitlesAfterAudioChange
}
