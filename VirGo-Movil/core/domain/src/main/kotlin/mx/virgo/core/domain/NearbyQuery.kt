package mx.virgo.core.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Búsqueda de salones cercanos (`043`, backend `111`). Las coordenadas se redondean a 2 decimales
 * (~1 km) antes de salir del teléfono (RNF-01) y el radio queda entre 0.5 y 50 km.
 */
data class NearbyQuery private constructor(
    val latitude: Double,
    val longitude: Double,
    val radiusKm: Double,
) {
    companion object {
        const val DEFAULT_RADIUS_KM = 10.0
        const val MIN_RADIUS_KM = 0.5
        const val MAX_RADIUS_KM = 50.0
        val RADIUS_OPTIONS_KM = listOf(5.0, 10.0, 25.0, 50.0)
        private const val DECIMALS = 2
        private const val MAX_LATITUDE = 90.0
        private const val MAX_LONGITUDE = 180.0

        /** `null` si las coordenadas no son válidas. */
        fun of(
            latitude: Double,
            longitude: Double,
            radiusKm: Double = DEFAULT_RADIUS_KM,
        ): NearbyQuery? {
            val valid =
                latitude.isFinite() &&
                    longitude.isFinite() &&
                    latitude in -MAX_LATITUDE..MAX_LATITUDE &&
                    longitude in -MAX_LONGITUDE..MAX_LONGITUDE
            if (!valid) return null
            return NearbyQuery(round(latitude), round(longitude), radiusKm.coerceIn(MIN_RADIUS_KM, MAX_RADIUS_KM))
        }

        private fun round(value: Double): Double =
            BigDecimal.valueOf(value).setScale(DECIMALS, RoundingMode.HALF_UP).toDouble()
    }
}
