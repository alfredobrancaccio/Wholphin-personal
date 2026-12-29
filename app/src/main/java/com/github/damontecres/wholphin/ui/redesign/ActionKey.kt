package com.github.damontecres.wholphin.ui.redesign

import androidx.annotation.DrawableRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** One key of [NamedKeys]. Only the available actions are listed, there is no disabled state */
data class ActionKey(
    @param:DrawableRes val icon: Int,
    /** Always under its icon, and read by accessibility services */
    val label: String,
    val testTag: String,
    val modifier: Modifier = Modifier,
    /** The feature is in use: its icon is filled, see [activeIcon] */
    val active: Boolean = false,
    /** Replaces [icon] while [active], only for icons which have a filled shape such as the heart */
    @param:DrawableRes val activeIcon: Int? = null,
    /** Its panel is open */
    val open: Boolean = false,
    /** Read by accessibility services in place of the name, when that does not say what OK does */
    val description: String? = null,
    /** Holding OK, & ☰ where the key answers to it */
    val onLongClick: (() -> Unit)? = null,
    val onClick: () -> Unit,
)
