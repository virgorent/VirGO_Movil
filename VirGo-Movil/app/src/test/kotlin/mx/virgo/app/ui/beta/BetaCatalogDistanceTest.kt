package mx.virgo.app.ui.beta

import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mx.virgo.app.location.DistanceOrigin
import mx.virgo.app.ui.place.AddressSearcher
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AddressLookup
import mx.virgo.core.domain.AddressSearch
import mx.virgo.core.domain.AddressSuggestion
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.GetVenuesUseCase
import mx.virgo.core.domain.StartPoint
import mx.virgo.core.domain.StartPointStore
import mx.virgo.core.domain.Venue
import mx.virgo.core.testing.FakeVenueRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** `051`: distancia en el teléfono, orden «Más cerca» y punto de partida. */
class BetaCatalogDistanceTest {
    @get:Rule
    val dispatcher = MainDispatcherRule()

    private val centro = GeoPoint(20.5888, -100.3899)
    private val near = Venue("near", "Cerca", null, "Centro", 100, 0.0, 0, 20.5950, -100.3900)
    private val far = Venue("far", "Lejos", null, "Juriquilla", 100, 0.0, 0, 20.7086, -100.4517)
    private val noPoint = Venue("none", "Sin punto", null, null, 100, 0.0, 0, null, null)
    private val repository = FakeVenueRepository().apply { result = AppResult.Success(listOf(far, noPoint, near)) }
    private val store = StartPointStore.InMemory()
    private val origin = DistanceOrigin()
    private val suggestion = AddressSuggestion("Centro, Querétaro", centro, listOf("Centro"))
    private val lookup = AddressLookup { AddressSearch.Found(listOf(suggestion)) }

    private fun model() = BetaCatalogViewModel(GetVenuesUseCase(repository), store, origin, lookup) { null }

    @Test
    fun withoutOriginThereIsNoDistanceAndNoSorting() {
        val state = model().state.value
        assertNull(state.origin)
        assertTrue(state.venuesWithDistance.all { it.distanceKm == null })
        assertEquals(listOf("far", "none", "near"), state.venuesWithDistance.map { it.id })
    }

    @Test
    fun startPointIsSearchedPickedSavedOnlyOnThePhoneAndShared() =
        runTest {
            val vm = model()
            vm.searchStartPoint("Centro Querétaro")
            advanceTimeBy(AddressSearcher.DEBOUNCE_MILLIS + 1)
            runCurrent()
            assertEquals(listOf(suggestion), vm.startPointSearch.state.value.suggestions)
            vm.pickStartPoint(suggestion)
            assertEquals(StartPoint("Centro", centro), store.load())
            assertEquals(centro, vm.state.value.origin)
            assertEquals(centro, origin.point.value)
            val distances =
                vm.state.value.venuesWithDistance
                    .associate { it.id to it.distanceKm }
            assertTrue(distances.getValue("near")!! < 1.0)
            assertTrue(distances.getValue("far")!! > 10.0)
            assertNull(distances.getValue("none"))
        }

    @Test
    fun nearestFirstPutsVenuesWithoutPointLast() {
        store.save(StartPoint("Centro", centro))
        val vm = model()
        vm.toggleSortNearest()
        assertEquals(
            listOf("near", "far", "none"),
            vm.state.value.venuesWithDistance
                .map { it.id },
        )
    }

    @Test
    fun clearingTheStartPointForgetsItAndStopsSorting() {
        store.save(StartPoint("Centro", centro))
        val vm = model()
        vm.toggleSortNearest()
        vm.clearStartPoint()
        assertNull(store.load())
        assertNull(vm.state.value.origin)
        assertFalse(vm.state.value.sortNearest)
        assertNull(origin.point.value)
    }

    @Test
    fun sortingNeedsAnOriginAndRefreshKeepsTheStartPoint() {
        val vm = model()
        vm.toggleSortNearest()
        assertFalse(vm.state.value.sortNearest)
        store.save(StartPoint("Centro", centro))
        val saved = model()
        saved.toggleSortNearest()
        saved.refresh()
        assertEquals(
            "Centro",
            saved.state.value.startPoint
                ?.label,
        )
        assertTrue(saved.state.value.sortNearest)
    }

    @Test
    fun serverDistanceWinsOverTheLocalOne() {
        val state = BetaCatalogState(venues = listOf(near.copy(distanceKm = 7.0)), startPoint = StartPoint("x", centro))
        assertEquals(7.0, state.distanceOf(state.venues.first())!!, 0.0)
    }
}
