package mx.virgo.app.ui.providers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.R
import mx.virgo.app.ui.media.PhotoGallery
import mx.virgo.app.ui.media.PhotoGalleryActions
import mx.virgo.app.ui.media.rememberCheckedImagePicker
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.designsystem.components.EmptyState
import mx.virgo.core.designsystem.components.ErrorBanner
import mx.virgo.core.designsystem.components.LoadingState
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.components.VirGoPageBody
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.ProvidersRepository
import mx.virgo.core.domain.VenueMediaRepository
import javax.inject.Inject

enum class GalleryStatus {
    LOADING,
    READY,
    NO_PROFILE,
    UNAVAILABLE,
    FAILED,
}

enum class GalleryProblem {
    UPLOAD_UNAVAILABLE,
    BAD_IMAGE,
    TOO_MANY,
    NETWORK,
    SERVER,
}

data class GalleryUiState(
    val status: GalleryStatus = GalleryStatus.LOADING,
    val photos: List<String> = emptyList(),
    val uploading: Boolean = false,
    val saving: Boolean = false,
    val problem: GalleryProblem? = null,
) {
    val idle: Boolean get() = !uploading && !saving
}

/** `049`: galería del proveedor con la misma subida que los salones (`POST /uploads`). */
@HiltViewModel
class ProviderGalleryViewModel
    @Inject
    constructor(
        private val providers: ProvidersRepository,
        private val media: VenueMediaRepository,
    ) : ViewModel() {
        private val ui = MutableStateFlow(GalleryUiState())
        val state: StateFlow<GalleryUiState> = ui.asStateFlow()

        init {
            refresh()
        }

        fun refresh() {
            ui.value = GalleryUiState()
            viewModelScope.launch {
                ui.value =
                    when (val mine = providers.mine()) {
                        is AppResult.Success ->
                            mine.value?.let { GalleryUiState(GalleryStatus.READY, it.gallery) }
                                ?: GalleryUiState(GalleryStatus.NO_PROFILE)
                        is AppResult.Failure ->
                            GalleryUiState(
                                if (mine.error ==
                                    AppError.NotFound
                                ) {
                                    GalleryStatus.UNAVAILABLE
                                } else {
                                    GalleryStatus.FAILED
                                },
                            )
                    }
            }
        }

        fun addPhoto(image: ImageUpload) {
            val current = ui.value
            when {
                !current.idle -> return
                current.photos.size >= ImageUpload.MAX_PHOTOS ->
                    ui.value =
                        current.copy(problem = GalleryProblem.TOO_MANY)
                !image.isAccepted -> ui.value = current.copy(problem = GalleryProblem.BAD_IMAGE)
                else -> upload(image)
            }
        }

        private fun upload(image: ImageUpload) {
            ui.value = ui.value.copy(uploading = true, problem = null)
            viewModelScope.launch {
                when (val url = media.upload(image, VenueMediaRepository.PROVIDER_PHOTO)) {
                    is AppResult.Success -> save(ui.value.photos + url.value)
                    is AppResult.Failure -> fail(url.error, upload = true)
                }
            }
        }

        fun removePhoto(url: String) = change { it - url }

        fun makeCover(url: String) = change { listOf(url) + (it - url) }

        private fun change(edit: (List<String>) -> List<String>) {
            val current = ui.value
            if (!current.idle) return
            val next = edit(current.photos)
            if (next != current.photos) viewModelScope.launch { save(next) }
        }

        private suspend fun save(urls: List<String>) {
            ui.value = ui.value.copy(uploading = false, saving = true, problem = null)
            when (val saved = providers.setGallery(urls)) {
                is AppResult.Success -> ui.value = ui.value.copy(saving = false, photos = saved.value.gallery)
                is AppResult.Failure -> fail(saved.error, upload = false)
            }
        }

        private fun fail(
            error: AppError,
            upload: Boolean,
        ) {
            val problem =
                when {
                    upload && error == AppError.NotFound -> GalleryProblem.UPLOAD_UNAVAILABLE
                    error == AppError.Network || error == AppError.Timeout -> GalleryProblem.NETWORK
                    upload && error is AppError.Validation -> GalleryProblem.BAD_IMAGE
                    else -> GalleryProblem.SERVER
                }
            ui.value = ui.value.copy(uploading = false, saving = false, problem = problem)
        }
    }

@Composable
fun ProviderGallery(
    onProfile: () -> Unit,
    viewModel: ProviderGalleryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val pickImage = rememberCheckedImagePicker(viewModel::addPhoto)
    ProviderGalleryContent(
        state,
        PhotoGalleryActions(onAdd = pickImage, onRemove = viewModel::removePhoto, onCover = viewModel::makeCover),
        onRetry = viewModel::refresh,
        onProfile = onProfile,
    )
}

@Composable
internal fun ProviderGalleryContent(
    state: GalleryUiState,
    actions: PhotoGalleryActions,
    onRetry: () -> Unit = {},
    onProfile: () -> Unit = {},
) {
    VirGoPageBody {
        when (state.status) {
            GalleryStatus.LOADING -> LoadingState()
            GalleryStatus.UNAVAILABLE ->
                EmptyState(
                    title = stringResource(R.string.gallery_unavailable),
                    text = stringResource(R.string.gallery_unavailable_text),
                    iconVector = Icons.Outlined.PhotoLibrary,
                )
            GalleryStatus.NO_PROFILE ->
                EmptyState(
                    title = stringResource(R.string.gallery_no_profile),
                    text = stringResource(R.string.gallery_no_profile_text),
                    iconVector = Icons.Outlined.PhotoLibrary,
                    action = {
                        VirGoButton(
                            onClick = onProfile,
                            text = stringResource(R.string.gallery_go_profile),
                        )
                    },
                )
            GalleryStatus.FAILED ->
                ErrorBanner(
                    stringResource(R.string.tools_error),
                    actionLabel = stringResource(R.string.booking_retry),
                    onAction = onRetry,
                )
            GalleryStatus.READY ->
                Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(
                        stringResource(R.string.gallery_lead, state.photos.size, ImageUpload.MAX_PHOTOS),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    PhotoGallery(state.photos, state.idle, state.uploading, actions)
                    state.problem?.let {
                        Text(
                            stringResource(it.text()),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
        }
    }
}

private fun GalleryProblem.text(): Int =
    when (this) {
        GalleryProblem.UPLOAD_UNAVAILABLE -> R.string.venue_media_upload_unavailable
        GalleryProblem.BAD_IMAGE -> R.string.venue_media_bad_image
        GalleryProblem.TOO_MANY -> R.string.venue_media_too_many
        GalleryProblem.NETWORK -> R.string.venue_error_network
        GalleryProblem.SERVER -> R.string.venue_error_server
    }
