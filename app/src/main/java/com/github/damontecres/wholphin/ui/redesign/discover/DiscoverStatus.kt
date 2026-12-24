package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: what the main button of a Discover page says & does in each state. The
 * conditions are the ones of ExpandableDiscoverButtons, keep them aligned with upstream
 */

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.SeerrAvailability

/** What OK on the main button does */
internal enum class MainAction { REQUEST, GO_TO, UNBLOCK, NONE }

internal data class MainButton(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val action: MainAction,
)

/**
 * @param series a pending request of a series can be opened again, to ask for other seasons
 */
internal fun mainButton(
    availability: SeerrAvailability,
    series: Boolean,
    canRequest: Boolean,
    canManageBlocklist: Boolean,
): MainButton {
    val whilePending = if (series) MainAction.REQUEST else MainAction.NONE
    return when (availability) {
        SeerrAvailability.UNKNOWN -> {
            if (canRequest) {
                MainButton(R.string.request, R.drawable.personal_ic_request, MainAction.REQUEST)
            } else {
                MainButton(R.string.personal_discover_not_available, R.drawable.personal_ic_excluded, MainAction.NONE)
            }
        }

        SeerrAvailability.PENDING -> {
            MainButton(R.string.personal_discover_requested, R.drawable.personal_ic_pending, whilePending)
        }

        SeerrAvailability.PROCESSING -> {
            MainButton(R.string.personal_discover_coming, R.drawable.personal_ic_pending, whilePending)
        }

        SeerrAvailability.PARTIALLY_AVAILABLE,
        SeerrAvailability.AVAILABLE,
        -> {
            MainButton(R.string.personal_discover_go_to, R.drawable.personal_ic_open, MainAction.GO_TO)
        }

        SeerrAvailability.DELETED -> {
            MainButton(R.string.personal_discover_gone, R.drawable.personal_ic_excluded, MainAction.NONE)
        }

        SeerrAvailability.BLOCKLISTED -> {
            if (canManageBlocklist) {
                MainButton(R.string.personal_discover_unblock, R.drawable.personal_ic_request, MainAction.UNBLOCK)
            } else {
                MainButton(R.string.personal_discover_excluded, R.drawable.personal_ic_excluded, MainAction.NONE)
            }
        }
    }
}

/** A request button beside the main one, as for a partially available title */
internal fun hasRequestKey(availability: SeerrAvailability) = availability == SeerrAvailability.PARTIALLY_AVAILABLE

internal fun hasExcludeKey(
    availability: SeerrAvailability,
    canManageBlocklist: Boolean,
) = canManageBlocklist && availability != SeerrAvailability.BLOCKLISTED
