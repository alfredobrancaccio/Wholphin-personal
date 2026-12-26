package com.github.damontecres.wholphin.ui.redesign

/*
 * The data of a title as the libraries show it. The pages with the new look have [TitleData]
 */

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.components.QuickDetails
import com.github.damontecres.wholphin.ui.dot
import com.github.damontecres.wholphin.ui.seriesProductionYears
import com.github.damontecres.wholphin.ui.timeRemaining
import org.jellyfin.sdk.model.api.BaseItemKind

/** The line with year, duration & ratings */
@Composable
internal fun ItemDetails(
    item: BaseItem,
    seasons: Int? = null,
) {
    var details = item.ui.quickDetails
    // A series has no time of its own: its years and seasons, never "ends at"
    if (item.type == BaseItemKind.SERIES) {
        val count = seasons?.takeIf { it > 0 } ?: item.data.childCount?.takeIf { it > 0 }
        val years = item.data.seriesProductionYears
        val seasonsText = count?.let { pluralStringResource(R.plurals.personal_seasons, it, it) }
        details =
            details.copy(
                basic =
                    buildAnnotatedString {
                        years?.let { append(it) }
                        if (years != null && seasonsText != null) dot()
                        seasonsText?.let { append(it) }
                    },
            )
    }
    QuickDetails(
        details = details,
        timeRemaining = item.timeRemainingOrRuntime.takeIf { item.type != BaseItemKind.SERIES },
        textStyle = MaterialTheme.typography.titleSmall,
    )
}
