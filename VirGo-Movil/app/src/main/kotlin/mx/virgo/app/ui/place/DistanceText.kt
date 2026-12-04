package mx.virgo.app.ui.place

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import mx.virgo.app.R
import mx.virgo.core.domain.Distance
import java.util.Locale

/** `051` RF-07: «a menos de 1 km» o «a ~3.5 km», redondeado a medio kilómetro (D-04). */
@Composable
fun distanceLabel(km: Double): String? {
    val rounded = Distance.roundedKm(km) ?: return null
    return if (km < 1.0) {
        stringResource(R.string.distance_under_one)
    } else {
        stringResource(R.string.distance_about, formatHalfKm(rounded))
    }
}

/** «3» o «3.5»: sin decimal cuando es entero. */
internal fun formatHalfKm(km: Double): String =
    if (km % 1.0 == 0.0) km.toInt().toString() else String.format(Locale.US, "%.1f", km)
