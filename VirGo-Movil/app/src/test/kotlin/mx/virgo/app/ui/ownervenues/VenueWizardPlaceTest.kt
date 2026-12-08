package mx.virgo.app.ui.ownervenues

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mx.virgo.app.location.Coordinates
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
import org.junit.Assert.assertFalse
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
    val photoLists = mutableListOf<List<String>>()
    var uploads = 0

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
    ): AppResult<OwnerVenue> {
        photoLists += urls
        return AppResult.Success(OwnerVenue(venueId, sampleVenueDraft(), VenueStatus.DRAFT))
    }

    override suspend fun upload(
        image: ImageUpload,
        purpose: String,
    ): AppResult<String> {
        uploads += 1
        return AppResult.Success("https://cdn/foto-$uploads.jpg")
    }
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
    private var reversed: AddressSuggestion? = null
    private var here: Coordinates? = null
    private val queries = mutableListOf<String>()
    private val lookup =
        object : AddressLookup {
            override suspend fun search(query: String): AddressSearch {
                queries += query
                return lookupResult
            }

            override suspend fun reverse(point: GeoPoint): AddressSuggestion? = reversed?.copy(point = point)
        }
    private val image = ImageUpload(ByteArray(10), "image/jpeg")
    private val complete =
        VenueForm
            .from(OwnerVenue("x", sampleVenueDraft(), VenueStatus.DRAFT))
            .copy(zone = null, address = "", latitude = null, longitude = null)

    private fun viewModel() =
        VenueWizardViewModel(
            SavedStateHandle(),
            SaveVenueDraftUseCase(venues),
            PublishVenueUseCase(venues),
            session,
            media,
            VenuePlaceServices(lookup) { here },
        )

    private fun newVenue() =
        viewModel().apply {
            start("new", null)
            update { complete }
        }

    @Test
    fun searchRunsOnlyAfterAPauseAndWithEnoughLetters() =
        runTest {
            val vm = newVenue()
            vm.onSearchTyped("Av.")
            vm.onSearchTyped("Av. de la")
            vm.onSearchTyped("Av. de la Luz")
            assertTrue(vm.addressSearch.state.value.searching)
            advanceTimeBy(AddressSearcher.DEBOUNCE_MILLIS + 1)
            runCurrent()
            assertEquals(listOf("Av. de la Luz"), queries)
            assertEquals(listOf(juriquilla), vm.addressSearch.state.value.suggestions)
        }

    @Test
    fun pickingASuggestionMovesTheMapAndFillsAddressAndZone() {
        val vm = newVenue()
        vm.pickAddress(juriquilla)
        val state = vm.state.value
        assertEquals(juriquilla.line, state.form.address)
        assertEquals(juriquilla.point, state.form.point)
        assertEquals("Juriquilla", state.form.zone)
        assertEquals(juriquilla.point, state.mapFocus)
        assertEquals(1, state.focusVersion)
        assertTrue(
            vm.addressSearch.state.value.suggestions
                .isEmpty(),
        )
    }

    @Test
    fun movingTheMapTakesThePointNearestZoneAndThenTheAddress() =
        runTest {
            reversed = juriquilla.copy(line = "Blvd. Juriquilla 1200", areas = listOf("Santa Rosa Jáuregui"))
            val vm = newVenue()
            vm.onMapMoved(GeoPoint(20.5935, -100.3920))
            assertEquals("Centro", vm.state.value.form.zone)
            assertEquals("", vm.state.value.form.address)
            advanceTimeBy(1_000)
            runCurrent()
            assertEquals("Blvd. Juriquilla 1200", vm.state.value.form.address)
            assertEquals(GeoPoint(20.5935, -100.3920), vm.state.value.form.point)
        }

    @Test
    fun theSamePointReportedAgainChangesNothing() {
        val vm = newVenue()
        vm.pickAddress(juriquilla)
        vm.update { it.copy(address = "Corregida a mano", zone = "Antea") }
        vm.onMapMoved(GeoPoint(20.700001, -100.450001))
        assertEquals("Corregida a mano", vm.state.value.form.address)
        assertEquals("Antea", vm.state.value.form.zone)
    }

    @Test
    fun myLocationMovesTheMapOrExplainsWhyNot() =
        runTest {
            val vm = newVenue()
            vm.useMyLocation()
            assertEquals(WizardError.NO_LOCATION, vm.state.value.error)
            here = Coordinates(20.6705, -100.4370)
            vm.useMyLocation()
            assertEquals(GeoPoint(20.6705, -100.4370), vm.state.value.mapFocus)
            assertEquals("Antea", vm.state.value.form.zone)
        }

    @Test
    fun withoutGeocoderTheSearchExplainsIt() =
        runTest {
            lookupResult = AddressSearch.Unavailable
            val vm = newVenue()
            vm.onSearchTyped("Av. de la Luz")
            advanceTimeBy(AddressSearcher.DEBOUNCE_MILLIS + 1)
            runCurrent()
            assertEquals(AddressProblem.UNAVAILABLE, vm.addressSearch.state.value.problem)
        }

    @Test
    fun photosAreAddedBeforeSavingAndLinkedWhenTheVenueIsSaved() =
        runTest {
            val vm = newVenue()
            vm.pickAddress(juriquilla)
            vm.addPhoto(image)
            vm.addPhoto(image)
            vm.makeCover("https://cdn/foto-2.jpg")
            assertEquals(listOf("https://cdn/foto-2.jpg", "https://cdn/foto-1.jpg"), vm.state.value.photos)
            assertNull(vm.state.value.venueId)
            while (vm.state.value.step != VenueStep.REVIEW) vm.next()
            assertEquals(listOf(listOf("https://cdn/foto-2.jpg", "https://cdn/foto-1.jpg")), media.photoLists)
            assertEquals(listOf(juriquilla.point), media.locations)
            vm.goTo(VenueStep.PRICE)
            vm.next()
            assertEquals(1, media.photoLists.size)
            assertEquals(1, media.locations.size)
        }

    @Test
    fun badOrTooManyPhotosAreExplained() {
        val vm = newVenue()
        vm.addPhoto(ImageUpload(ByteArray(10), "image/gif"))
        assertEquals(MediaProblem.BAD_IMAGE, vm.state.value.photoProblem)
        repeat(ImageUpload.MAX_PHOTOS) { vm.addPhoto(image) }
        vm.addPhoto(image)
        assertEquals(MediaProblem.TOO_MANY, vm.state.value.photoProblem)
    }

    @Test
    fun rejectedPointShowsTheErrorAndStaysOnPrice() =
        runTest {
            media.locationResult = AppResult.Failure(AppError.Network)
            val vm = newVenue()
            vm.pickAddress(juriquilla)
            while (vm.state.value.step != VenueStep.PRICE) vm.next()
            vm.next()
            assertEquals(VenueStep.PRICE, vm.state.value.step)
            assertEquals(WizardError.NETWORK, vm.state.value.error)
        }

    @Test
    fun editingOpensSectionsAndSavesWithGuardarCambios() =
        runTest {
            val existing =
                OwnerVenue("v9", sampleVenueDraft(), VenueStatus.PUBLISHED, photos = listOf("https://cdn/a.jpg"))
            venues.venues += existing
            val vm = viewModel()
            vm.start("edit-v9", existing)
            assertEquals(WizardMode.EDIT, vm.state.value.mode)
            assertNull(vm.state.value.section)
            assertTrue(vm.state.value.published)
            vm.openSection(VenueSection.PRICE)
            assertTrue(vm.state.value.isLastStep)
            vm.update { it.copy(price = "2500") }
            vm.next()
            assertNull(vm.state.value.section)
            assertTrue(vm.state.value.changesSaved)
            assertTrue(vm.state.value.edited)
            assertEquals("2500", vm.state.value.savedForm.price)
            assertEquals(0, venues.createCalls)
            assertEquals(1, venues.updateCalls)
            assertTrue(media.photoLists.isEmpty())
        }

    @Test
    fun leavingASectionWithoutSavingDiscardsItsChanges() {
        val existing =
            OwnerVenue(
                "v9",
                sampleVenueDraft(),
                VenueStatus.DRAFT,
                photos = listOf("https://cdn/a.jpg"),
                location = GeoPoint(20.70, -100.45),
            )
        val vm = viewModel()
        vm.start("edit-v9", existing)
        vm.openSection(VenueSection.PHOTOS)
        vm.removePhoto("https://cdn/a.jpg")
        vm.back()
        assertNull(vm.state.value.section)
        assertEquals(listOf("https://cdn/a.jpg"), vm.state.value.photos)
        vm.openSection(VenueSection.LOCATION)
        assertEquals(VenueStep.LOCATION, vm.state.value.step)
        assertFalse(vm.state.value.isLastStep)
        vm.next()
        assertEquals(VenueStep.ADDRESS, vm.state.value.step)
        vm.back()
        assertEquals(VenueStep.LOCATION, vm.state.value.step)
    }
}
