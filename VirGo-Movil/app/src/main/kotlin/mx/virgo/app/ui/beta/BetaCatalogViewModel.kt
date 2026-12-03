package mx.virgo.app.ui.beta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.location.Coordinates
import mx.virgo.app.location.LocationProvider
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GetVenuesUseCase
import mx.virgo.core.domain.NearbyQuery
import mx.virgo.core.domain.Venue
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
)

@HiltViewModel
class BetaCatalogViewModel
    @Inject
    constructor(
        private val getVenues: GetVenuesUseCase,
        private val location: LocationProvider,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(BetaCatalogState())
        val state = mutableState.asStateFlow()
        private var refreshStarted = false
        private var nearbyJob: Job? = null

        init {
            refresh()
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
            mutableState.value = BetaCatalogState(radiusKm = current.radiusKm)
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
            mutableState.value = current.copy(nearby = NearbyStatus.OFF, userLocation = null)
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
