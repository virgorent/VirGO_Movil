package mx.virgo.app.ui.ownervenues

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoOutlinedButton
import mx.virgo.core.designsystem.components.VirGoPhoto
import mx.virgo.core.designsystem.components.VirGoSection
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.OwnerVenue
import java.util.Locale

/** `048`: el asistente pone aquí ubicación y fotos cuando el salón ya existe; `null` en pruebas sin Hilt. */
val LocalVenueMedia = staticCompositionLocalOf<(@Composable (String) -> Unit)?> { null }

@Composable
fun VenueMediaSection(
    venueId: String,
    venue: OwnerVenue?,
    viewModel: VenueMediaViewModel = hiltViewModel(key = "media-$venueId"),
) {
    LaunchedEffect(venueId) { viewModel.start(venueId, venue) }
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) scope.launch { viewModel.addPhoto(readImage(context, uri)) }
        }
    val permission =
        // Sin permiso, `LocationProvider` devuelve `null` y la pantalla lo explica.
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            viewModel.useCurrentLocation()
        }
    VenueMediaContent(
        state,
        VenueMediaActions(
            onLocate = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onAddPhoto = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onRemove = viewModel::removePhoto,
            onCover = viewModel::makeCover,
        ),
    )
}

private suspend fun readImage(
    context: Context,
    uri: Uri,
): ImageUpload =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        // Se lee uno más del máximo para detectar archivos grandes sin cargarlos completos.
        val bytes =
            resolver.openInputStream(uri)?.use { it.readNBytesCompat(ImageUpload.MAX_BYTES + 1) } ?: ByteArray(0)
        ImageUpload(bytes, mime)
    }

private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(BUFFER)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

private const val BUFFER = 64 * 1024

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
        if (state.photos.isNotEmpty()) PhotoStrip(state, actions)
        Text(
            stringResource(R.string.venue_media_photos_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        VirGoOutlinedButton(onClick = actions.onAddPhoto, enabled = state.canAddPhoto) {
            Icon(Icons.Outlined.AddPhotoAlternate, null)
            Text(
                stringResource(
                    if (state.work ==
                        MediaWork.UPLOADING
                    ) {
                        R.string.venue_media_uploading
                    } else {
                        R.string.venue_media_add_photo
                    },
                ),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
    MediaFeedback(state)
}

@Composable
private fun PhotoStrip(
    state: VenueMediaUiState,
    actions: VenueMediaActions,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(state.photos, key = { _, url -> url }) { index, url ->
            val number = index + 1
            Box {
                VirGoPhoto(
                    url = url,
                    contentDescription = stringResource(R.string.venue_media_photo, number),
                    modifier = Modifier.size(PHOTO_DP.dp),
                    shape = RoundedCornerShape(12.dp),
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp),
                ) {
                    Row {
                        IconButton(onClick = { actions.onCover(url) }, enabled = state.work == null && index > 0) {
                            Icon(
                                if (index == 0) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                stringResource(
                                    if (index == 0) R.string.venue_media_is_cover else R.string.venue_media_make_cover,
                                    number,
                                ),
                            )
                        }
                        IconButton(onClick = { actions.onRemove(url) }, enabled = state.work == null) {
                            Icon(Icons.Outlined.Delete, stringResource(R.string.venue_media_remove, number))
                        }
                    }
                }
            }
        }
    }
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

private const val PHOTO_DP = 140
