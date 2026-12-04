package mx.virgo.app.ui.ownervenues

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.location.LocationProvider
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.VenueMediaRepository
import javax.inject.Inject

enum class MediaWork {
    LOCATING,
    UPLOADING,
    SAVING,
}

enum class MediaProblem {
    NO_LOCATION,
    UPLOAD_UNAVAILABLE,
    BAD_IMAGE,
    TOO_MANY,
    NETWORK,
    SERVER,
}

data class VenueMediaUiState(
    val venueId: String? = null,
    val photos: List<String> = emptyList(),
    val location: GeoPoint? = null,
    val work: MediaWork? = null,
    val problem: MediaProblem? = null,
    val locationSaved: Boolean = false,
) {
    val canAddPhoto: Boolean get() = work == null && photos.size < ImageUpload.MAX_PHOTOS
}

/** `048`: ubicación y fotos de un salón ya guardado. */
@HiltViewModel
class VenueMediaViewModel
    @Inject
    constructor(
        private val repository: VenueMediaRepository,
        private val locationProvider: LocationProvider,
    ) : ViewModel() {
        private val ui = MutableStateFlow(VenueMediaUiState())
        val state: StateFlow<VenueMediaUiState> = ui.asStateFlow()

        /** `venue` es `null` si el salón se acaba de crear en este asistente (sin fotos ni ubicación). */
        fun start(
            venueId: String,
            venue: OwnerVenue?,
            knownLocation: GeoPoint? = null,
        ) {
            if (ui.value.venueId == venueId) {
                // 051: el punto cambió en el asistente y ya se guardó al pasar a «Revisar».
                if (knownLocation != null && ui.value.work == null) ui.value = ui.value.copy(location = knownLocation)
                return
            }
            val known = venue?.takeIf { it.id == venueId }
            ui.value =
                VenueMediaUiState(
                    venueId = venueId,
                    photos = known?.photos.orEmpty(),
                    location = knownLocation ?: known?.location,
                )
        }

        /** Se llama después de pedir el permiso; sin ubicación avisa y no cambia nada. */
        fun useCurrentLocation() {
            val id = ui.value.venueId ?: return
            if (ui.value.work != null) return
            begin(MediaWork.LOCATING)
            viewModelScope.launch {
                val here = locationProvider.current()
                if (here == null) {
                    ui.value = ui.value.copy(work = null, problem = MediaProblem.NO_LOCATION)
                    return@launch
                }
                ui.value = ui.value.copy(work = MediaWork.SAVING)
                val point = GeoPoint(here.latitude, here.longitude)
                apply(repository.setLocation(id, point), sentLocation = point)
            }
        }

        fun addPhoto(image: ImageUpload) {
            val current = ui.value
            val id = current.venueId
            when {
                id == null || current.work != null -> Unit
                !current.canAddPhoto -> ui.value = current.copy(problem = MediaProblem.TOO_MANY)
                !image.isAccepted -> ui.value = current.copy(problem = MediaProblem.BAD_IMAGE)
                else -> upload(id, image)
            }
        }

        private fun upload(
            id: String,
            image: ImageUpload,
        ) {
            begin(MediaWork.UPLOADING)
            viewModelScope.launch {
                when (val uploaded = repository.upload(image)) {
                    is AppResult.Success -> {
                        ui.value = ui.value.copy(work = MediaWork.SAVING)
                        apply(repository.setPhotos(id, ui.value.photos + uploaded.value))
                    }
                    is AppResult.Failure -> fail(uploaded.error, upload = true)
                }
            }
        }

        fun removePhoto(url: String) = savePhotos { it - url }

        /** La primera foto es la portada del catálogo. */
        fun makeCover(url: String) = savePhotos { listOf(url) + (it - url) }

        private fun savePhotos(change: (List<String>) -> List<String>) {
            val current = ui.value
            val id = current.venueId
            val next = change(current.photos)
            if (id != null && current.work == null && next != current.photos) {
                begin(MediaWork.SAVING)
                viewModelScope.launch { apply(repository.setPhotos(id, next)) }
            }
        }

        private fun begin(work: MediaWork) {
            ui.value = ui.value.copy(work = work, problem = null, locationSaved = false)
        }

        private fun apply(
            result: AppResult<OwnerVenue>,
            sentLocation: GeoPoint? = null,
        ) {
            when (result) {
                is AppResult.Success ->
                    ui.value =
                        ui.value.copy(
                            work = null,
                            photos = result.value.photos,
                            // Producción aún no devuelve `location`: se conserva el punto enviado.
                            location = result.value.location ?: sentLocation ?: ui.value.location,
                            locationSaved = sentLocation != null,
                        )
                is AppResult.Failure -> fail(result.error, upload = false)
            }
        }

        private fun fail(
            error: AppError,
            upload: Boolean,
        ) {
            val problem =
                when {
                    upload && error == AppError.NotFound -> MediaProblem.UPLOAD_UNAVAILABLE
                    error == AppError.Network || error == AppError.Timeout -> MediaProblem.NETWORK
                    upload && error is AppError.Validation -> MediaProblem.BAD_IMAGE
                    else -> MediaProblem.SERVER
                }
            ui.value = ui.value.copy(work = null, problem = problem)
        }
    }
