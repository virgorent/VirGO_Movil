package mx.virgo.app.ui.beta

import kotlinx.coroutines.CompletableDeferred
import mx.virgo.app.location.Coordinates
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GetVenuesUseCase
import mx.virgo.core.domain.NearbyQuery
import mx.virgo.core.domain.Venue
import mx.virgo.core.domain.VenueRepository
import mx.virgo.core.testing.FakeVenueRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BetaCatalogViewModelTest {
    @get:Rule
    val dispatcher = MainDispatcherRule()

    @Test
    fun emptyCatalogDoesNotCreateSamples() {
        val repository = FakeVenueRepository()
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { null }
        assertTrue(
            model.state.value.venues
                .isEmpty(),
        )
        assertFalse(model.state.value.loading)
        assertFalse(model.state.value.failed)
        assertEquals(1, repository.calls)
    }

    @Test
    fun failureIsDistinctFromEmptyAndRetryCanRecover() {
        val repository = FakeVenueRepository().apply { result = AppResult.Failure(AppError.Network) }
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { null }
        assertTrue(model.state.value.failed)
        assertTrue(
            model.state.value.venues
                .isEmpty(),
        )
        repository.result = AppResult.Success(emptyList())
        model.refresh()
        assertFalse(model.state.value.failed)
        assertEquals(2, repository.calls)
    }

    @Test
    fun catalogKeepsRealVenuesEvenWithoutCoordinates() {
        val venue = Venue("real-id", "Real venue", null, null, 100, 0.0, 0, null, null)
        val repository = FakeVenueRepository().apply { result = AppResult.Success(listOf(venue)) }
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { null }
        assertEquals(listOf(venue), model.state.value.venues)
    }

    @Test
    fun loadingStaysDistinctAndDuplicateRefreshDoesNotStartAnotherRequest() {
        val result = CompletableDeferred<AppResult<List<Venue>>>()
        var calls = 0
        val repository =
            object : VenueRepository {
                override suspend fun getVenues(
                    zone: String?,
                    category: String?,
                    nearby: NearbyQuery?,
                ): AppResult<List<Venue>> {
                    calls++
                    return result.await()
                }
            }
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { null }
        assertTrue(model.state.value.loading)
        assertFalse(model.state.value.failed)
        model.refresh()
        assertEquals(1, calls)
        result.complete(AppResult.Success(emptyList()))
        assertFalse(model.state.value.loading)
        assertTrue(
            model.state.value.venues
                .isEmpty(),
        )
    }

    private val near = Venue("near", "Cerca", null, null, 100, 0.0, 0, 20.58, -100.38, distanceKm = 1.2)
    private val all = Venue("all", "Todos", null, null, 100, 0.0, 0, null, null)

    @Test
    fun grantedLocationSearchesNearbyWithDefaultRadius() {
        val repository =
            FakeVenueRepository().apply {
                result = AppResult.Success(listOf(all))
                nearbyResult = AppResult.Success(listOf(near))
            }
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { Coordinates(20.58789, -100.38321) }
        model.onLocationPermission(granted = true)
        val state = model.state.value
        assertEquals(NearbyStatus.ACTIVE, state.nearby)
        assertEquals(listOf(near), state.venues)
        val sent = repository.nearbyRequests.last()!!
        assertEquals(20.59, sent.latitude, 0.0)
        assertEquals(-100.38, sent.longitude, 0.0)
        assertEquals(10.0, sent.radiusKm, 0.0)
    }

    @Test
    fun deniedPermissionKeepsNormalListWithoutError() {
        val repository = FakeVenueRepository().apply { result = AppResult.Success(listOf(all)) }
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { error("No debe pedir ubicación") }
        model.onLocationPermission(granted = false)
        val state = model.state.value
        assertEquals(NearbyStatus.UNAVAILABLE, state.nearby)
        assertEquals(listOf(all), state.venues)
        assertFalse(state.failed)
        assertEquals(1, repository.calls)
    }

    @Test
    fun missingLocationFallsBackToNormalList() {
        val repository = FakeVenueRepository().apply { result = AppResult.Success(listOf(all)) }
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { null }
        model.onLocationPermission(granted = true)
        assertEquals(NearbyStatus.UNAVAILABLE, model.state.value.nearby)
        assertEquals(listOf(all), model.state.value.venues)
    }

    @Test
    fun nearbyFailureFallsBackToNormalList() {
        val repository =
            FakeVenueRepository().apply {
                result = AppResult.Success(listOf(all))
                nearbyResult = AppResult.Failure(AppError.Validation(mapOf("lat" to listOf("x"))))
            }
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { Coordinates(20.0, -100.0) }
        model.onLocationPermission(granted = true)
        val state = model.state.value
        assertEquals(NearbyStatus.UNAVAILABLE, state.nearby)
        assertEquals(listOf(all), state.venues)
        assertFalse(state.failed)
        assertEquals(null, state.userLocation)
    }

    @Test
    fun changingRadiusRepeatsNearbySearchAndClearReturnsToAll() {
        val repository =
            FakeVenueRepository().apply {
                result = AppResult.Success(listOf(all))
                nearbyResult = AppResult.Success(listOf(near))
            }
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { Coordinates(20.0, -100.0) }
        model.onLocationPermission(granted = true)
        model.selectRadius(25.0)
        assertEquals(25.0, repository.nearbyRequests.last()!!.radiusKm, 0.0)
        assertEquals(NearbyStatus.ACTIVE, model.state.value.nearby)
        model.clearNearby()
        assertEquals(NearbyStatus.OFF, model.state.value.nearby)
        assertEquals(listOf(all), model.state.value.venues)
        assertEquals(null, repository.nearbyRequests.last())
    }

    @Test
    fun backendWithoutDistancesIsNotTreatedAsNearby() {
        val repository =
            FakeVenueRepository().apply {
                result = AppResult.Success(listOf(all))
                nearbyResult = AppResult.Success(listOf(all))
            }
        val model = BetaCatalogViewModel(GetVenuesUseCase(repository)) { Coordinates(20.0, -100.0) }
        model.onLocationPermission(granted = true)
        assertEquals(NearbyStatus.UNAVAILABLE, model.state.value.nearby)
        assertEquals(listOf(all), model.state.value.venues)
        assertEquals(null, model.state.value.userLocation)
    }
}
