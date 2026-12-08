package mx.virgo.app.ui.media

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import mx.virgo.app.R
import mx.virgo.core.domain.CheckPhotoUseCase
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.PhotoCheck
import javax.inject.Inject

/** `056`: revisa la foto en el teléfono antes de subirla. */
@HiltViewModel
class PhotoCheckViewModel
    @Inject
    constructor(
        private val checkPhoto: CheckPhotoUseCase,
    ) : ViewModel() {
        suspend fun check(image: ImageUpload): PhotoCheck = checkPhoto(image.bytes)
    }

/**
 * Selector de fotos con revisión previa (`056`): si la foto no parece de un salón o evento, pregunta
 * «Subir» o «Elegir otra». Nunca bloquea: la persona decide.
 */
@Composable
fun rememberCheckedImagePicker(onImage: (ImageUpload) -> Unit): () -> Unit {
    val viewModel: PhotoCheckViewModel = hiltViewModel()
    var pending by remember { mutableStateOf<ImageUpload?>(null) }
    lateinit var pick: () -> Unit
    pick =
        rememberImagePicker { image ->
            when (viewModel.check(image)) {
                PhotoCheck.Allowed -> onImage(image)
                is PhotoCheck.Unrelated -> pending = image
            }
        }
    pending?.let { image ->
        UnrelatedPhotoDialog(
            onUpload = {
                pending = null
                onImage(image)
            },
            onPickAnother = {
                pending = null
                pick()
            },
            onDismiss = { pending = null },
        )
    }
    return pick
}

@Composable
private fun UnrelatedPhotoDialog(
    onUpload: () -> Unit,
    onPickAnother: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.photo_check_title)) },
        text = { Text(stringResource(R.string.photo_check_unrelated)) },
        confirmButton = { TextButton(onClick = onUpload) { Text(stringResource(R.string.photo_check_upload)) } },
        dismissButton = {
            TextButton(onClick = onPickAnother) { Text(stringResource(R.string.photo_check_pick_another)) }
        },
    )
}
