package mx.virgo.app.ui.providers

import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.Gig
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.Provider
import mx.virgo.core.domain.ProviderCategory
import mx.virgo.core.domain.ProviderDraft
import mx.virgo.core.domain.ProvidersRepository
import mx.virgo.core.domain.VenueMediaRepository
import mx.virgo.core.domain.VenueReviews
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** `049`: galería del proveedor. */
class ProviderGalleryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class Repos :
        ProvidersRepository,
        VenueMediaRepository {
        var mine: AppResult<Provider?> = AppResult.Success(provider(listOf("https://cdn/a.jpg")))
        var upload: AppResult<String> = AppResult.Success("https://cdn/new.jpg")
        val purposes = mutableListOf<String>()
        val saved = mutableListOf<List<String>>()

        override suspend fun catalog(category: ProviderCategory?) = AppResult.Success(emptyList<Provider>())

        override suspend fun provider(id: String): AppResult<Provider> = AppResult.Failure(AppError.NotFound)

        override suspend fun reviews(providerId: String) = AppResult.Success(VenueReviews(0.0, 0, emptyList()))

        override suspend fun mine() = mine

        override suspend fun create(draft: ProviderDraft): AppResult<Provider> = AppResult.Failure(AppError.NotFound)

        override suspend fun update(draft: ProviderDraft): AppResult<Provider> = AppResult.Failure(AppError.NotFound)

        override suspend fun publish(): AppResult<Provider> = AppResult.Failure(AppError.NotFound)

        override suspend fun gigs() = AppResult.Success(emptyList<Gig>())

        override suspend fun saveGig(gig: Gig) = AppResult.Success(gig)

        override suspend fun setGallery(urls: List<String>): AppResult<Provider> {
            saved += urls
            return AppResult.Success(provider(urls))
        }

        override suspend fun setLocation(
            venueId: String,
            point: GeoPoint,
        ): AppResult<OwnerVenue> = AppResult.Failure(AppError.NotFound)

        override suspend fun setPhotos(
            venueId: String,
            urls: List<String>,
        ): AppResult<OwnerVenue> = AppResult.Failure(AppError.NotFound)

        override suspend fun upload(
            image: ImageUpload,
            purpose: String,
        ): AppResult<String> {
            purposes += purpose
            return upload
        }
    }

    private val repos = Repos()
    private val jpg = ImageUpload(ByteArray(4), "image/jpeg")

    private fun vm() = ProviderGalleryViewModel(repos, repos)

    @Test
    fun loadsGallery() {
        assertEquals(listOf("https://cdn/a.jpg"), vm().state.value.photos)
    }

    @Test
    fun withoutProfileAsksToCreateIt() {
        repos.mine = AppResult.Success(null)
        assertEquals(GalleryStatus.NO_PROFILE, vm().state.value.status)
    }

    @Test
    fun notFoundIsALoadError() {
        repos.mine = AppResult.Failure(AppError.NotFound)
        assertEquals(GalleryStatus.FAILED, vm().state.value.status)
    }

    @Test
    fun uploadUsesProviderPurposeAndSaves() {
        val vm = vm()
        vm.addPhoto(jpg)
        assertEquals(listOf(VenueMediaRepository.PROVIDER_PHOTO), repos.purposes)
        assertEquals(listOf("https://cdn/a.jpg", "https://cdn/new.jpg"), vm.state.value.photos)
    }

    @Test
    fun notFoundOnUploadIsAServerError() {
        repos.upload = AppResult.Failure(AppError.NotFound)
        val vm = vm()
        vm.addPhoto(jpg)
        assertEquals(GalleryProblem.SERVER, vm.state.value.problem)
    }

    /** `061`: la foto rechazada por la moderación muestra el texto del servidor. */
    @Test
    fun moderatedPhotoShowsTheServerMessage() {
        val blocked = "La foto no está permitida: contiene contenido inapropiado."
        repos.upload = AppResult.Failure(AppError.Validation(mapOf("file" to listOf(blocked))))
        val vm = vm()
        vm.addPhoto(jpg)
        assertEquals(GalleryProblem.BAD_IMAGE, vm.state.value.problem)
        assertEquals(blocked, vm.state.value.message)
        repos.upload = AppResult.Failure(AppError.Server(null, "No pudimos revisar la foto. Intenta de nuevo."))
        vm.addPhoto(jpg)
        assertEquals("No pudimos revisar la foto. Intenta de nuevo.", vm.state.value.message)
        repos.upload = AppResult.Failure(AppError.Validation(emptyMap()))
        vm.addPhoto(jpg)
        assertEquals(null, vm.state.value.message)
    }

    @Test
    fun coverAndRemove() {
        repos.mine = AppResult.Success(provider(listOf("https://cdn/a.jpg", "https://cdn/b.jpg")))
        val vm = vm()
        vm.makeCover("https://cdn/b.jpg")
        assertEquals(listOf("https://cdn/b.jpg", "https://cdn/a.jpg"), vm.state.value.photos)
        vm.removePhoto("https://cdn/b.jpg")
        assertEquals(listOf("https://cdn/a.jpg"), vm.state.value.photos)
    }
}

private fun provider(gallery: List<String>) =
    Provider(
        id = "p-1",
        businessName = "Banquetes Ana",
        category = null,
        description = "",
        pricing = null,
        responseTime = "",
        packages = emptyList(),
        zones = emptyList(),
        coverUrl = null,
        gallery = gallery,
        published = true,
        ratingAverage = 0.0,
        ratingCount = 0,
    )
