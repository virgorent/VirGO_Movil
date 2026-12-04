package mx.virgo.app.ui.ownervenues

import mx.virgo.app.location.Coordinates
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.VenueDraft
import mx.virgo.core.domain.VenueMediaRepository
import mx.virgo.core.domain.VenueStatus
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** `048`: ubicación y fotos del salón. */
class VenueMediaViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeRepo : VenueMediaRepository {
        var uploadResult: AppResult<String> = AppResult.Success("https://cdn/x.jpg")
        var echoLocation = true
        val photoCalls = mutableListOf<List<String>>()
        val locations = mutableListOf<GeoPoint>()

        override suspend fun setLocation(
            venueId: String,
            point: GeoPoint,
        ): AppResult<OwnerVenue> {
            locations += point
            return AppResult.Success(venue(location = point.takeIf { echoLocation }))
        }

        override suspend fun setPhotos(
            venueId: String,
            urls: List<String>,
        ): AppResult<OwnerVenue> {
            photoCalls += urls
            return AppResult.Success(venue(photos = urls))
        }

        val purposes = mutableListOf<String>()

        override suspend fun upload(
            image: ImageUpload,
            purpose: String,
        ): AppResult<String> {
            purposes += purpose
            return uploadResult
        }
    }

    private val repo = FakeRepo()
    private var here: Coordinates? = Coordinates(20.7, -100.4)

    private fun vm(photos: List<String> = emptyList()) =
        VenueMediaViewModel(repo) { here }.apply { start("v-1", venue(photos = photos)) }

    private val jpg = ImageUpload(ByteArray(10), "image/jpeg")

    @Test
    fun locationIsSavedEvenIfServerDoesNotEchoIt() {
        repo.echoLocation = false
        val vm = vm()
        vm.useCurrentLocation()
        assertEquals(GeoPoint(20.7, -100.4), repo.locations.single())
        assertEquals(GeoPoint(20.7, -100.4), vm.state.value.location)
        assertTrue(vm.state.value.locationSaved)
    }

    @Test
    fun noLocationExplainsAndSavesNothing() {
        here = null
        val vm = vm()
        vm.useCurrentLocation()
        assertEquals(MediaProblem.NO_LOCATION, vm.state.value.problem)
        assertTrue(repo.locations.isEmpty())
    }

    @Test
    fun uploadedPhotoIsAppended() {
        val vm = vm(listOf("https://cdn/a.jpg"))
        vm.addPhoto(jpg)
        assertEquals(listOf("https://cdn/a.jpg", "https://cdn/x.jpg"), vm.state.value.photos)
    }

    @Test
    fun missingUploadEndpointSaysUnavailable() {
        repo.uploadResult = AppResult.Failure(AppError.NotFound)
        val vm = vm()
        vm.addPhoto(jpg)
        assertEquals(MediaProblem.UPLOAD_UNAVAILABLE, vm.state.value.problem)
        assertTrue(repo.photoCalls.isEmpty())
    }

    @Test
    fun wrongTypeOrTooBigIsRejectedLocally() {
        val vm = vm()
        vm.addPhoto(ImageUpload(ByteArray(10), "image/gif"))
        assertEquals(MediaProblem.BAD_IMAGE, vm.state.value.problem)
        vm.addPhoto(ImageUpload(ByteArray(ImageUpload.MAX_BYTES + 1), "image/png"))
        assertEquals(MediaProblem.BAD_IMAGE, vm.state.value.problem)
    }

    @Test
    fun maxPhotosBlocksAdding() {
        val vm = vm(List(ImageUpload.MAX_PHOTOS) { "https://cdn/$it.jpg" })
        vm.addPhoto(jpg)
        assertEquals(MediaProblem.TOO_MANY, vm.state.value.problem)
    }

    @Test
    fun coverMovesPhotoFirstAndRemoveDrops() {
        val vm = vm(listOf("https://cdn/a.jpg", "https://cdn/b.jpg"))
        vm.makeCover("https://cdn/b.jpg")
        assertEquals(listOf("https://cdn/b.jpg", "https://cdn/a.jpg"), vm.state.value.photos)
        vm.removePhoto("https://cdn/a.jpg")
        assertEquals(listOf("https://cdn/b.jpg"), vm.state.value.photos)
    }
}

private fun venue(
    photos: List<String> = emptyList(),
    location: GeoPoint? = null,
) = OwnerVenue("v-1", VenueDraft(name = "Salón"), VenueStatus.DRAFT, photos, location)
