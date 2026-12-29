package com.github.damontecres.wholphin.ui.setup

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.PinAsking
import com.github.damontecres.wholphin.data.PinResult
import kotlin.math.ceil

/**
 * Wholphin-Personal: what a PIN field does with what is typed. False while there is a wait, & the sign
 * is then not to be written
 */
@Composable
fun rememberPinCheck(
    userRowId: Int,
    savedPin: String?,
    onRight: () -> Unit,
): (String) -> Boolean {
    val context = LocalContext.current
    val resources = LocalResources.current
    val asking = remember(userRowId) { PinAsking(context, userRowId) }
    return { typed ->
        when (val result = asking.check(savedPin, typed)) {
            PinResult.Right -> {
                onRight()
                true
            }

            PinResult.NotYet -> {
                true
            }

            is PinResult.Wait -> {
                val seconds = ceil(result.time.inWholeMilliseconds / 1000.0).toInt()
                Toast
                    .makeText(context, resources.getString(R.string.personal_pin_wait, seconds), Toast.LENGTH_SHORT)
                    .show()
                false
            }
        }
    }
}
