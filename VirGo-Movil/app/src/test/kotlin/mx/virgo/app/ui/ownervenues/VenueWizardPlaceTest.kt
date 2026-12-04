package mx.virgo.app.ui.ownervenues

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.ui.place.AddressProblem
import mx.virgo.app.ui.place.AddressSearcher
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AddressLookup
import mx.virgo.core.domain.AddressSearch
import mx.virgo.core.domain.AddressSuggestion
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.PublishVenueUseCase
import mx.virgo.core.domain.SaveVenueDraftUseCase
import mx.virgo.core.domain.VenueMediaRepository
import mx.virgo.core.domain.VenueStatus
import mx.virgo.core.domain.VenueStep
import mx.virgo.core.testing.FakeOwnerVenuesRepository
import mx.virgo.core.testing.MainDispatcherRule
import mx.virgo.core.testing.sampleVenueDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Doble de `048` que registra los puntos enviados. */
internal class RecordingMediaRepository(
    var locationResult: AppResult<Unit> = AppResult.Success(Unit),
) : VenueMediaRepository {
    val locations = mutableListOf<GeoPoint>()

    override suspend fun setLocation(
        venueId: String,
        point: GeoPoint,
    ): AppResult<OwnerVenue> {
        locations += point
        return when (val result = locationResult) {
            is AppResult.Success -> AppResult.Success(OwnerVenue(venueId, sampleVenueDraft(), VenueStatus.DRAFT))
            is AppResult.Failure -> result
        }
    }

    override suspend fun setPhotos(
        venueId: String,
        urls: List<String>,
    ): AppResult<OwnerVenue> = AppResult.Success(OwnerVenue(venueId, sampleVenueDraft(), VenueStatus.DRAFT))

    override suspend fun upload(
        image: ImageUpload,
        purpose: String,
    ): AppResult<String> = AppResult.Success("https://cdn/x.jpg")
}

class VenueWizardPlaceTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val venues = FakeOwnerVenuesRepository()
    private val media = RecordingMediaRepository()
    private val session =
        SessionRepository(FakeSessionTokenStore(), Clock.fixed(Instant.parse("2026-12-04T00:00:00Z"), ZoneOffset.UTC))
    private val juriquilla =
        AddressSuggestion(
            "Av. de la Luz 10, Juriquilla, Querétaro",
            GeoPoint(20.70, -100.45),
            listOf("JURIQUILLA", "Querétaro"),
        )
    private var lookupResult: AddressSearch = AddressSearch.Found(listOf(juriquilla))
    private val queries = mutableListOf<String>()
    private val lookup =
        AddressLookup { query ->
            queries += query
            lookupResult
        }

    private fun viewModel() =
        VenueWizardViewModel(
            SavedStateHandle(),
            SaveVenueDraftUseCase(venues),
            PublishVenueUseCase(venues),
            session,
            media,
            lookup,
        ).apply {
            start("new", null)
            update { VenueForm.from(OwnerVenue("x", sampleVenueDraft(), VenueStatus.DRAFT)).copy(zone = null) }
        }

    @Test
    fun typingSearchesOnlyAfterAPauseAndWithEnoughLetters() =
        runTest {
            val vm = viewModel()
            vm.onAddressTyped("Av.")
            vm.onAddressTyped("Av. de la")
            vm.onAddressTyped("Av. de la Luz")
            assertTrue(vm.addressSearch.state.value.searching)
            advanceTimeBy(AddressSearcher.DEBOUNCE_MILLIS + 1)
            runCurrent()
            assertEquals(listOf("Av. de la Luz"), queries)
            assertEquals(listOf(juriquilla), vm.addressSearch.state.value.suggestions)
            assertEquals("Av. de la Luz", vm.state.value.form.address)
        }

    @Test
    fun pickingASuggestionFillsAddressPointAndMatchingZone() {
        val vm = viewModel()
        vm.pickAddress(juriquilla)
        val form = vm.state.value.form
        assertEquals(juriquilla.line, form.address)
        assertEquals(juriquilla.point, form.point)
        assertEquals("Juriquilla", form.zone)
        assertTrue(
            vm.addressSearch.state.value.suggestions
                .isEmpty(),
        )
    }

    @Test
    fun noMatchingZoneLeavesItForThePerson() {
        val vm = viewModel()
        vm.pickAddress(juriquilla.copy(areas = listOf("Satélite")))
        assertNull(vm.state.value.form.zone)
    }

    @Test
    fun withoutGeocoderTheProblemIsShown() =
        runTest {
            lookupResult = AddressSearch.Unavailable
            val vm = viewModel()
            vm.onAddressTyped("Av. de la Luz")
            advanceTimeBy(AddressSearcher.DEBOUNCE_MILLIS + 1)
            runCurrent()
            assertEquals(AddressProblem.UNAVAILABLE, vm.addressSearch.state.value.problem)
        }

    @Test
    fun pointIsSavedOnceWhenTheVenueIsSavedAndAgainOnlyIfItChanges() =
        runTest {
            val vm = viewModel()
            vm.pickAddress(juriquilla)
            vm.next()
            vm.next()
            runCurrent()
            assertEquals(VenueStep.REVIEW, vm.state.value.step)
            assertEquals(listOf(juriquilla.point), media.locations)
            vm.goTo(VenueStep.CAPACITY_PRICE)
            vm.next()
            runCurrent()
            assertEquals(1, media.locations.size)
            vm.setPoint(GeoPoint(20.71, -100.46))
            vm.goTo(VenueStep.CAPACITY_PRICE)
            vm.next()
            runCurrent()
            assertEquals(GeoPoint(20.71, -100.46), media.locations.last())
        }

    @Test
    fun rejectedPointShowsTheErrorAndStaysOnTheStep() =
        runTest {
            media.locationResult = AppResult.Failure(AppError.Network)
            val vm = viewModel()
            vm.pickAddress(juriquilla)
            vm.next()
            vm.next()
            runCurrent()
            assertEquals(VenueStep.CAPACITY_PRICE, vm.state.value.step)
            assertEquals(WizardError.NETWORK, vm.state.value.error)
        }
}
