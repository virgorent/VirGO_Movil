package mx.virgo.app.ui.media

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoOutlinedButton
import mx.virgo.core.designsystem.components.VirGoPhoto
import mx.virgo.core.domain.ImageUpload
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Selector de fotos del sistema (sin permiso de almacenamiento); entrega la imagen ya leída. */
@Composable
fun rememberImagePicker(onImage: suspend (ImageUpload) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) scope.launch { onImage(readImage(context, uri)) }
        }
    return { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

private suspend fun readImage(
    context: Context,
    uri: Uri,
): ImageUpload =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        // Se lee uno más del máximo para detectar archivos grandes sin cargarlos completos.
        val bytes = resolver.openInputStream(uri)?.use { it.readAtMost(ImageUpload.MAX_BYTES + 1) } ?: ByteArray(0)
        ImageUpload(bytes, mime)
    }

private fun InputStream.readAtMost(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(BUFFER)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

private const val BUFFER = 64 * 1024
private const val PHOTO_DP = 140
private const val CHIP_ALPHA = 0.85f

data class PhotoGalleryActions(
    val onAdd: () -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onCover: (String) -> Unit = {},
)

/** Tira de fotos con portada y quitar, más «Agregar foto» (`048`, `049`). */
@Composable
fun PhotoGallery(
    photos: List<String>,
    idle: Boolean,
    uploading: Boolean,
    actions: PhotoGalleryActions,
) {
    if (photos.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(photos, key = { _, url -> url }) { index, url ->
                PhotoTile(url, index, idle, actions)
            }
        }
    }
    Text(
        stringResource(R.string.venue_media_photos_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    VirGoOutlinedButton(onClick = actions.onAdd, enabled = idle && photos.size < ImageUpload.MAX_PHOTOS) {
        Icon(Icons.Outlined.AddPhotoAlternate, null)
        Text(
            stringResource(if (uploading) R.string.venue_media_uploading else R.string.venue_media_add_photo),
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun PhotoTile(
    url: String,
    index: Int,
    idle: Boolean,
    actions: PhotoGalleryActions,
) {
    val number = index + 1
    Box {
        VirGoPhoto(
            url = url,
            contentDescription = stringResource(R.string.venue_media_photo, number),
            modifier = Modifier.size(PHOTO_DP.dp).clip(RoundedCornerShape(12.dp)),
        )
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = CHIP_ALPHA),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp),
        ) {
            Row {
                IconButton(onClick = { actions.onCover(url) }, enabled = idle && index > 0) {
                    Icon(
                        if (index == 0) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        stringResource(
                            if (index == 0) R.string.venue_media_is_cover else R.string.venue_media_make_cover,
                            number,
                        ),
                    )
                }
                IconButton(onClick = { actions.onRemove(url) }, enabled = idle) {
                    Icon(Icons.Outlined.Delete, stringResource(R.string.venue_media_remove, number))
                }
            }
        }
    }
}
