package mx.virgo.app.ui.ownervenues

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import mx.virgo.app.R
import mx.virgo.app.ui.media.PhotoGallery
import mx.virgo.app.ui.media.PhotoGalleryActions
import mx.virgo.app.ui.media.rememberImagePicker
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoOutlinedButton
import mx.virgo.core.designsystem.components.VirGoSection
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.OwnerVenue
import java.util.Locale

/** `048`: el asistente pone aquí ubicación y fotos cuando el salón ya existe; `null` en pruebas sin Hilt. */
val LocalVenueMedia = staticCompositionLocalOf<(@Composable (String) -> Unit)?> { null }

@Composable
fun VenueMediaSection(
    venueId: String,
    venue: OwnerVenue?,
    /** `051`: punto elegido en el asistente, ya guardado al pasar a «Revisar». */
    knownLocation: GeoPoint? = null,
    viewModel: VenueMediaViewModel = hiltViewModel(key = "media-$venueId"),
) {
    LaunchedEffect(venueId, knownLocation) { viewModel.start(venueId, venue, knownLocation) }
    val state by viewModel.state.collectAsState()
    val pickImage = rememberImagePicker(viewModel::addPhoto)
    val permission =
        // Sin permiso, `LocationProvider` devuelve `null` y la pantalla lo explica.
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            viewModel.useCurrentLocation()
        }
    VenueMediaContent(
        state,
        VenueMediaActions(
            onLocate = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onAddPhoto = pickImage,
            onRemove = viewModel::removePhoto,
            onCover = viewModel::makeCover,
        ),
    )
}

internal data class VenueMediaActions(
    val onLocate: () -> Unit = {},
    val onAddPhoto: () -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onCover: (String) -> Unit = {},
)

@Composable
internal fun VenueMediaContent(
    state: VenueMediaUiState,
    actions: VenueMediaActions,
) {
    VirGoSection(title = stringResource(R.string.venue_media_location_title)) {
        VirGoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val location = state.location
                Text(
                    if (location == null) {
                        stringResource(R.string.venue_media_no_location)
                    } else {
                        stringResource(
                            R.string.venue_media_location_value,
                            String.format(Locale.ROOT, "%.4f", location.latitude),
                            String.format(Locale.ROOT, "%.4f", location.longitude),
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.venue_media_location_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                VirGoOutlinedButton(onClick = actions.onLocate, enabled = state.work == null) {
                    Icon(Icons.Outlined.MyLocation, null)
                    Text(
                        stringResource(
                            if (state.work ==
                                MediaWork.LOCATING
                            ) {
                                R.string.venue_media_locating
                            } else {
                                R.string.venue_media_locate
                            },
                        ),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
    VirGoSection(title = stringResource(R.string.venue_media_photos_title, state.photos.size, ImageUpload.MAX_PHOTOS)) {
        PhotoGallery(
            photos = state.photos,
            idle = state.work == null,
            uploading = state.work == MediaWork.UPLOADING,
            actions = PhotoGalleryActions(actions.onAddPhoto, actions.onRemove, actions.onCover),
        )
    }
    MediaFeedback(state)
}

@Composable
private fun MediaFeedback(state: VenueMediaUiState) {
    val text =
        when {
            state.problem != null -> stringResource(state.problem.text())
            state.locationSaved -> stringResource(R.string.venue_media_location_saved)
            state.work == MediaWork.SAVING -> stringResource(R.string.venue_wizard_saving)
            else -> null
        } ?: return
    Text(
        text,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = if (state.problem != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
    )
}

private fun MediaProblem.text(): Int =
    when (this) {
        MediaProblem.NO_LOCATION -> R.string.venue_media_no_location_error
        MediaProblem.UPLOAD_UNAVAILABLE -> R.string.venue_media_upload_unavailable
        MediaProblem.BAD_IMAGE -> R.string.venue_media_bad_image
        MediaProblem.TOO_MANY -> R.string.venue_media_too_many
        MediaProblem.NETWORK -> R.string.venue_error_network
        MediaProblem.SERVER -> R.string.venue_error_server
    }
