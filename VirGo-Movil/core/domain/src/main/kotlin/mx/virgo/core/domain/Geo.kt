package mx.virgo.core.domain

import java.net.URLEncoder
import java.text.Normalizer
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** `051`: una dirección encontrada por el buscador del teléfono. */
data class AddressSuggestion(
    /** Dirección completa, lista para mostrarse y guardarse. */
    val line: String,
    val point: GeoPoint,
    /** Colonia, municipio o ciudad, en ese orden de preferencia; sirve para elegir la zona. */
    val areas: List<String> = emptyList(),
)

/** Resultado de buscar una dirección. */
sealed interface AddressSearch {
    data class Found(
        val results: List<AddressSuggestion>,
    ) : AddressSearch

    /** El teléfono no tiene buscador de direcciones. */
    data object Unavailable : AddressSearch

    /** Sin red o el servicio falló. */
    data object Failed : AddressSearch
}

/** `051` D-01: buscador de direcciones del sistema; sin llaves ni servicios de pago. */
fun interface AddressLookup {
    suspend fun search(query: String): AddressSearch

    /** `052` RF-03: dirección del punto donde quedó el pin; `null` si no hay buscador o falla. */
    suspend fun reverse(point: GeoPoint): AddressSuggestion? = null

    companion object {
        /** Para pruebas y vistas previas: nunca encuentra nada. */
        val NONE = AddressLookup { AddressSearch.Unavailable }
    }
}

/** `051` RF-09: punto de partida que el cliente escribió; solo vive en el teléfono. */
data class StartPoint(
    val label: String,
    val point: GeoPoint,
)

interface StartPointStore {
    fun load(): StartPoint?

    fun save(startPoint: StartPoint)

    fun clear()

    /** En memoria; para pruebas y cuando no hay disco disponible. */
    class InMemory(
        private var current: StartPoint? = null,
    ) : StartPointStore {
        override fun load(): StartPoint? = current

        override fun save(startPoint: StartPoint) {
            current = startPoint
        }

        override fun clear() {
            current = null
        }
    }
}

/** `051` D-03 y D-04: distancia en el teléfono, redondeada a medio kilómetro. */
object Distance {
    private const val EARTH_RADIUS_KM = 6371.0
    private const val HALVES = 2.0

    /** Gran círculo (Haversine) en kilómetros. */
    fun km(
        from: GeoPoint,
        to: GeoPoint,
    ): Double {
        val deltaLat = Math.toRadians(to.latitude - from.latitude)
        val deltaLng = Math.toRadians(to.longitude - from.longitude)
        val h =
            sin(deltaLat / 2) * sin(deltaLat / 2) +
                cos(Math.toRadians(from.latitude)) * cos(Math.toRadians(to.latitude)) *
                sin(deltaLng / 2) * sin(deltaLng / 2)
        val clamped = h.coerceIn(0.0, 1.0)
        return 2.0 * EARTH_RADIUS_KM * atan2(sqrt(clamped), sqrt(1 - clamped))
    }

    /** Medio kilómetro más cercano; `null` si el número no es válido. */
    fun roundedKm(km: Double): Double? =
        km.takeIf { it.isFinite() && it >= 0 }?.let {
            (it * HALVES).roundToInt() /
                HALVES
        }
}

/** `051` RF-04: la primera zona del catálogo que coincide con colonia, municipio o ciudad. */
fun matchZone(
    areas: List<String>,
    zones: List<String>,
): String? {
    val byKey = zones.associateBy { it.matchKey() }
    return areas.firstNotNullOfOrNull { byKey[it.matchKey()] }
}

/**
 * `052` D-03: centro aproximado de cada zona que acepta el backend (lista fija de `VenuesController`).
 * Sirve para asignar la zona al punto del mapa.
 */
val ZONE_CENTERS: Map<String, GeoPoint> =
    mapOf(
        "Juriquilla" to GeoPoint(20.7086, -100.4517),
        "Centro" to GeoPoint(20.5931, -100.3925),
        "El Refugio" to GeoPoint(20.6467, -100.3436),
        "Santa Fe" to GeoPoint(20.7350, -100.4280),
        "Antea" to GeoPoint(20.6705, -100.4370),
        "Jurica" to GeoPoint(20.6615, -100.4300),
        "Corregidora" to GeoPoint(20.5371, -100.4429),
        "El Marqués" to GeoPoint(20.6110, -100.3150),
    )

/** `052` RF-04: la zona por nombre de colonia o municipio y, si no coincide, la más cercana al punto. */
fun zoneFor(
    point: GeoPoint,
    areas: List<String> = emptyList(),
    centers: Map<String, GeoPoint> = ZONE_CENTERS,
): String? =
    matchZone(areas, centers.keys.toList())
        ?: centers.minByOrNull { (_, center) -> Distance.km(point, center) }?.key

private val MARKS = Regex("\\p{Mn}+")

private fun String.matchKey(): String = Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(MARKS, "")

/** Coordenadas válidas o `null`. */
fun geoPointOrNull(
    latitude: Double?,
    longitude: Double?,
): GeoPoint? {
    val lat = latitude?.takeIf { it in LATITUDES }
    val lng = longitude?.takeIf { it in LONGITUDES }
    return if (lat != null && lng != null) GeoPoint(lat, lng) else null
}

private const val MAX_LATITUDE = 90.0
private const val MAX_LONGITUDE = 180.0
private val LATITUDES = -MAX_LATITUDE..MAX_LATITUDE
private val LONGITUDES = -MAX_LONGITUDE..MAX_LONGITUDE

/**
 * `051` RF-10 y D-05: enlace público de Google Maps con la ruta al salón. Abre la app o el navegador, sin
 * llave ni permisos; `null` si no hay punto ni dirección.
 */
fun directionsUrl(
    point: GeoPoint?,
    address: String?,
): String? {
    val destination =
        point?.let { "${it.latitude},${it.longitude}" }
            ?: address?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
    return "https://www.google.com/maps/dir/?api=1&destination=" + URLEncoder.encode(destination, Charsets.UTF_8.name())
}
