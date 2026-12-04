package mx.virgo.app.ui.venuedetail

import mx.virgo.app.location.DistanceOrigin
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.GetVenueDetailUseCase
import mx.virgo.core.testing.FakeVenueDetailRepository
import mx.virgo.core.testing.MainDispatcherRule
import mx.virgo.core.testing.sampleVenueDetail
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** `051` RF-07: el detalle mide desde el mismo punto que el catálogo. */
class VenueDetailDistanceTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeVenueDetailRepository()
    private val session =
        SessionRepository(FakeSessionTokenStore(), Clock.fixed(Instant.parse("2026-12-04T00:00:00Z"), ZoneOffset.UTC))
    private val origin = DistanceOrigin()

    private fun viewModel() = VenueDetailViewModel(GetVenueDetailUseCase(repository), session, origin)

    @Test
    fun distanceUsesTheCatalogOrigin() {
        repository.result = AppResult.Success(sampleVenueDetail().copy(latitude = 20.7086, longitude = -100.4517))
        origin.set(GeoPoint(20.5888, -100.3899))
        val vm = viewModel()
        vm.load("v1")
        val km = vm.state.value.distanceKm
        assertTrue("Distancia inesperada: $km", km != null && km in 14.0..16.0)
    }

    @Test
    fun noOriginOrNoVenuePointMeansNoDistance() {
        repository.result = AppResult.Success(sampleVenueDetail().copy(latitude = 20.7, longitude = -100.4))
        val vm = viewModel()
        vm.load("v1")
        assertNull(vm.state.value.distanceKm)
        repository.result = AppResult.Success(sampleVenueDetail())
        origin.set(GeoPoint(20.5888, -100.3899))
        val other = viewModel()
        other.load("v2")
        assertNull(other.state.value.distanceKm)
    }
}
