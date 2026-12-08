package mx.virgo.app.ml

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import mx.virgo.core.domain.ImageContentChecker
import mx.virgo.core.domain.ImageLabel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * `056`: ML Kit Image Labeling con el modelo base **incluido en la app**: corre en el teléfono, sin red y
 * sin enviar la foto a Google. Si algo falla devuelve `null` y la subida sigue sin preguntar.
 */
@Singleton
class MlKitImageContentChecker
    @Inject
    constructor() : ImageContentChecker {
        private val labeler: ImageLabeler by lazy {
            ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(MIN_CONFIDENCE).build())
        }

        override suspend fun labels(bytes: ByteArray): List<ImageLabel>? =
            withContext(Dispatchers.Default) {
                val bitmap = decodeScaled(bytes) ?: return@withContext null
                suspendCancellableCoroutine { continuation ->
                    labeler
                        .process(InputImage.fromBitmap(bitmap, 0))
                        .addOnSuccessListener { labels ->
                            continuation.resume(labels.map { ImageLabel(it.text, it.confidence) })
                        }.addOnFailureListener { continuation.resume(null) }
                }
            }

        /** Reduce la foto a ~1024 px antes de etiquetar: menos memoria y el resultado no cambia. */
        private fun decodeScaled(bytes: ByteArray): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= TARGET_SIDE) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        }

        private companion object {
            const val MIN_CONFIDENCE = 0.5f
            const val TARGET_SIDE = 1024
        }
    }
