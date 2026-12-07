package mx.virgo.app.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import mx.virgo.core.domain.AddressLookup
import mx.virgo.core.domain.AddressSearch
import mx.virgo.core.domain.AddressSuggestion
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.StartPoint
import mx.virgo.core.domain.StartPointStore
import mx.virgo.core.domain.geoPointOrNull
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * `051` D-01: `Geocoder` del sistema, limitado a México. En teléfonos sin servicio de direcciones responde
 * `Unavailable` y la persona ubica el punto a mano en el mapa.
 */
class SystemAddressLookup
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : AddressLookup {
        override suspend fun search(query: String): AddressSearch {
            if (!Geocoder.isPresent()) return AddressSearch.Unavailable
            val found = lookUp(query.trim())
            return if (found == null) {
                AddressSearch.Failed
            } else {
                AddressSearch.Found(found.mapNotNull(::toSuggestion).distinctBy { it.line })
            }
        }

        override suspend fun reverse(point: GeoPoint): AddressSuggestion? {
            if (!Geocoder.isPresent()) return null
            val found =
                geocode(
                    modern = { geocoder, listener ->
                        geocoder.getFromLocation(point.latitude, point.longitude, 1, listener)
                    },
                    legacy = { geocoder ->
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(point.latitude, point.longitude, 1)
                    },
                )
            // La dirección es la del punto que eligió la persona, no la que devolvió el Geocoder.
            return found?.firstNotNullOfOrNull(::toSuggestion)?.copy(point = point)
        }

        /** Direcciones del Geocoder o `null` si falló o tardó demasiado. */
        private suspend fun lookUp(query: String): List<Address>? =
            geocode(
                modern = { geocoder, listener ->
                    geocoder.getFromLocationName(query, MAX_RESULTS, MX_SOUTH, MX_WEST, MX_NORTH, MX_EAST, listener)
                },
                legacy = { geocoder ->
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocationName(query, MAX_RESULTS, MX_SOUTH, MX_WEST, MX_NORTH, MX_EAST)
                },
            )

        /** API 33+ usa el listener; antes, la llamada bloqueante en IO. */
        private suspend fun geocode(
            modern: (Geocoder, Geocoder.GeocodeListener) -> Unit,
            legacy: (Geocoder) -> List<Address>?,
        ): List<Address>? {
            val geocoder = Geocoder(context, Locale.forLanguageTag("es-MX"))
            return withTimeoutOrNull(TIMEOUT_MILLIS) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        suspendCancellableCoroutine { continuation ->
                            modern(
                                geocoder,
                                object : Geocoder.GeocodeListener {
                                    override fun onGeocode(addresses: MutableList<Address>) {
                                        if (continuation.isActive) continuation.resume(addresses)
                                    }

                                    override fun onError(errorMessage: String?) {
                                        if (continuation.isActive) continuation.resume(emptyList())
                                    }
                                },
                            )
                        }
                    } else {
                        withContext(Dispatchers.IO) { legacy(geocoder).orEmpty() }
                    }
                } catch (_: IOException) {
                    null
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
        }

        private fun toSuggestion(address: Address): AddressSuggestion? {
            val point = geoPointOrNull(address.latitude, address.longitude)
            val line =
                address.getAddressLine(0)?.takeIf { it.isNotBlank() }
                    ?: listOfNotNull(address.thoroughfare, address.subLocality, address.locality)
                        .joinToString(", ")
                        .takeIf { it.isNotBlank() }
            val areas = listOfNotNull(address.subLocality, address.locality, address.subAdminArea).distinct()
            return if (point != null && line != null) AddressSuggestion(line, point, areas) else null
        }

        private companion object {
            const val MAX_RESULTS = 5
            const val TIMEOUT_MILLIS = 8_000L
            const val MX_SOUTH = 14.3
            const val MX_WEST = -118.6
            const val MX_NORTH = 32.8
            const val MX_EAST = -86.6
        }
    }

/** `051` RF-09: el punto de partida del cliente, solo en este teléfono (RNF-01). */
@Singleton
class DeviceStartPointStore
    @Inject
    constructor(
        @param:ApplicationContext context: Context,
    ) : StartPointStore {
        private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        override fun load(): StartPoint? {
            val label = prefs.getString(LABEL, null)
            val point =
                geoPointOrNull(
                    prefs.getString(LAT, null)?.toDoubleOrNull(),
                    prefs.getString(LNG, null)?.toDoubleOrNull(),
                )
            return if (label != null && point != null) StartPoint(label, point) else null
        }

        override fun save(startPoint: StartPoint) =
            prefs.edit {
                putString(LABEL, startPoint.label)
                putString(LAT, startPoint.point.latitude.toString())
                putString(LNG, startPoint.point.longitude.toString())
            }

        override fun clear() = prefs.edit { clear() }

        private companion object {
            const val PREFS = "virgo_start_point"
            const val LABEL = "label"
            const val LAT = "lat"
            const val LNG = "lng"
        }
    }

/**
 * `051` RF-07: desde dónde se miden las distancias en esta sesión (ubicación de «Cerca de mí» o punto de
 * partida). Solo en memoria; el catálogo lo escribe y el detalle lo lee.
 */
@Singleton
class DistanceOrigin
    @Inject
    constructor() {
        private val current = MutableStateFlow<GeoPoint?>(null)
        val point: StateFlow<GeoPoint?> = current.asStateFlow()

        fun set(point: GeoPoint?) {
            current.value = point
        }
    }
