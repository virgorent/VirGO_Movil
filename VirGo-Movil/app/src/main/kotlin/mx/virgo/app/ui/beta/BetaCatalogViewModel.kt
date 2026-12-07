package mx.virgo.app.ui.beta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.location.Coordinates
import mx.virgo.app.location.DistanceOrigin
import mx.virgo.app.location.LocationProvider
import mx.virgo.app.ui.place.AddressSearcher
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AddressLookup
import mx.virgo.core.domain.AddressSuggestion
import mx.virgo.core.domain.Distance
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.GetVenuesUseCase
import mx.virgo.core.domain.NearbyQuery
import mx.virgo.core.domain.StartPoint
import mx.virgo.core.domain.StartPointStore
import mx.virgo.core.domain.Venue
import mx.virgo.core.domain.geoPointOrNull
import javax.inject.Inject

/** Estado de «Cerca de mí» (`043`). */
enum class NearbyStatus {
    OFF,
    LOCATING,
    ACTIVE,

    /** Sin permiso, sin ubicación o la búsqueda cercana falló: se ve la lista normal (RF-06). */
    UNAVAILABLE,
}

data class BetaCatalogState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val venues: List<Venue> = emptyList(),
    val nearby: NearbyStatus = NearbyStatus.OFF,
    val radiusKm: Double = NearbyQuery.DEFAULT_RADIUS_KM,
    val userLocation: Coordinates? = null,
    /** `051` RF-09: punto de partida escrito por el cliente; solo en este teléfono. */
    val startPoint: StartPoint? = null,
    /** `051` RF-08: ordenar por cercanía. */
    val sortNearest: Boolean = false,
) {
    /** `051` RF-07: desde dónde se miden las distancias; «Cerca de mí» manda sobre el punto escrito. */
    val origin: GeoPoint?
        get() = userLocation?.let { GeoPoint(it.latitude, it.longitude) } ?: startPoint?.point

    /** Distancia del servidor (`043`) o, si no la trae, calculada en el teléfono (`051` RNF-01). */
    fun distanceOf(venue: Venue): Double? {
        val from = origin
        val to = geoPointOrNull(venue.latitude, venue.longitude)
        return venue.distanceKm ?: if (from != null && to != null) Distance.km(from, to) else null
    }

    /** Salones con su distancia y, si se pidió, del más cercano al más lejano (sin distancia al final). */
    val venuesWithDistance: List<Venue>
        get() {
            val measured = venues.map { it.copy(distanceKm = distanceOf(it)) }
            return if (sortNearest) measured.sortedBy { it.distanceKm ?: Double.MAX_VALUE } else measured
        }
}

@HiltViewModel
class BetaCatalogViewModel
    @Inject
    constructor(
        private val getVenues: GetVenuesUseCase,
        private val startPoints: StartPointStore = StartPointStore.InMemory(),
        private val distanceOrigin: DistanceOrigin = DistanceOrigin(),
        addressLookup: AddressLookup = AddressLookup.NONE,
        private val location: LocationProvider,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(BetaCatalogState(startPoint = startPoints.load()))
        val state = mutableState.asStateFlow()
        private var refreshStarted = false
        private var nearbyJob: Job? = null

        /** `051` RF-09: búsqueda del punto de partida. */
        val startPointSearch = AddressSearcher(viewModelScope, addressLookup)

        init {
            // El detalle del salón mide desde el mismo punto (`051` RF-07).
            viewModelScope.launch { state.collect { distanceOrigin.set(it.origin) } }
            refresh()
        }

        fun searchStartPoint(query: String) = startPointSearch.onQuery(query)

        fun pickStartPoint(suggestion: AddressSuggestion) {
            val point = StartPoint(suggestion.areas.firstOrNull() ?: suggestion.line, suggestion.point)
            startPoints.save(point)
            startPointSearch.clear()
            mutableState.value = mutableState.value.copy(startPoint = point)
        }

        fun clearStartPoint() {
            startPoints.clear()
            startPointSearch.clear()
            val current = mutableState.value
            mutableState.value =
                current.copy(startPoint = null, sortNearest = current.sortNearest && current.userLocation != null)
        }

        fun toggleSortNearest() {
            val current = mutableState.value
            if (current.origin == null) return
            mutableState.value = current.copy(sortNearest = !current.sortNearest)
        }

        fun refresh() {
            if (mutableState.value.loading && refreshStarted) return
            refreshStarted = true
            val current = mutableState.value
            if (current.nearby == NearbyStatus.ACTIVE && current.userLocation != null) {
                searchNearby(current.userLocation, current.radiusKm)
                return
            }
            nearbyJob?.cancel()
            mutableState.value =
                BetaCatalogState(
                    radiusKm = current.radiusKm,
                    startPoint = current.startPoint,
                    sortNearest = current.sortNearest && current.startPoint != null,
                )
            viewModelScope.launch { mutableState.value = loadAll(mutableState.value) }
        }

        /** La pantalla lo llama con el resultado del permiso de ubicación aproximada (RF-01). */
        fun onLocationPermission(granted: Boolean) {
            if (!granted) {
                mutableState.value = mutableState.value.copy(nearby = NearbyStatus.UNAVAILABLE)
                return
            }
            nearbyJob?.cancel()
            mutableState.value = mutableState.value.copy(nearby = NearbyStatus.LOCATING)
            nearbyJob =
                viewModelScope.launch {
                    val here = location.current()
                    if (here == null) {
                        mutableState.value = mutableState.value.copy(nearby = NearbyStatus.UNAVAILABLE)
                    } else {
                        searchNearby(here, mutableState.value.radiusKm)
                    }
                }
        }

        fun selectRadius(radiusKm: Double) {
            val current = mutableState.value
            if (current.radiusKm == radiusKm) return
            mutableState.value = current.copy(radiusKm = radiusKm)
            if (current.nearby == NearbyStatus.ACTIVE && current.userLocation != null) {
                searchNearby(current.userLocation, radiusKm)
            }
        }

        /** Vuelve al catálogo completo sin distancia. */
        fun clearNearby() {
            nearbyJob?.cancel()
            val current = mutableState.value
            if (current.nearby == NearbyStatus.OFF) return
            val wasActive = current.nearby == NearbyStatus.ACTIVE
            mutableState.value =
                current.copy(
                    nearby = NearbyStatus.OFF,
                    userLocation = null,
                    sortNearest = current.sortNearest && current.startPoint != null,
                )
            if (wasActive) {
                mutableState.value = mutableState.value.copy(loading = true)
                nearbyJob = viewModelScope.launch { mutableState.value = loadAll(mutableState.value) }
            }
        }

        private fun searchNearby(
            here: Coordinates,
            radiusKm: Double,
        ) {
            val query = NearbyQuery.of(here.latitude, here.longitude, radiusKm)
            if (query == null) {
                mutableState.value = mutableState.value.copy(nearby = NearbyStatus.UNAVAILABLE)
                return
            }
            nearbyJob?.cancel()
            mutableState.value = mutableState.value.copy(loading = true, failed = false)
            nearbyJob =
                viewModelScope.launch {
                    mutableState.value =
                        when (val result = getVenues(nearby = query)) {
                            // Un backend sin `111` ignora la ubicación y no manda distancias:
                            // no es una búsqueda cercana.
                            is AppResult.Success if result.value.isNotEmpty() &&
                                result.value.all { it.distanceKm == null } ->
                                mutableState.value.copy(
                                    loading = false,
                                    failed = false,
                                    venues = result.value,
                                    nearby = NearbyStatus.UNAVAILABLE,
                                    userLocation = null,
                                )
                            is AppResult.Success ->
                                mutableState.value.copy(
                                    loading = false,
                                    failed = false,
                                    venues = result.value,
                                    nearby = NearbyStatus.ACTIVE,
                                    userLocation = Coordinates(query.latitude, query.longitude),
                                )
                            // RF-06/RF-08: cualquier fallo cercano regresa a la lista normal.
                            is AppResult.Failure ->
                                loadAll(mutableState.value.copy(nearby = NearbyStatus.UNAVAILABLE, userLocation = null))
                        }
                }
        }

        private suspend fun loadAll(base: BetaCatalogState): BetaCatalogState =
            when (val result = getVenues()) {
                is AppResult.Success -> base.copy(loading = false, failed = false, venues = result.value)
                is AppResult.Failure -> base.copy(loading = false, failed = true, venues = emptyList())
            }
    }
