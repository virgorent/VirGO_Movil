package mx.virgo.core.domain

import mx.virgo.core.common.AppResult

/** Punto del salón; el backend lo guarda como GeoJSON con la longitud primero. */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
)

/** Imagen elegida en el teléfono, ya leída; solo JPG o PNG de hasta 5 MB. */
class ImageUpload(
    val bytes: ByteArray,
    val mimeType: String,
) {
    val isAccepted: Boolean get() = mimeType in ACCEPTED && bytes.isNotEmpty() && bytes.size <= MAX_BYTES

    companion object {
        const val MAX_BYTES = 5 * 1024 * 1024
        const val MAX_PHOTOS = 10
        val ACCEPTED = setOf("image/jpeg", "image/png")
    }
}

/**
 * `048`: ubicación y fotos del salón. `PATCH /venues/{id}` con `location` y `photos` (existe);
 * `POST /uploads` (contrato §8) sube la imagen y devuelve su URL.
 */
interface VenueMediaRepository {
    suspend fun setLocation(
        venueId: String,
        point: GeoPoint,
    ): AppResult<OwnerVenue>

    /** Reemplaza la lista completa en ese orden. */
    suspend fun setPhotos(
        venueId: String,
        urls: List<String>,
    ): AppResult<OwnerVenue>

    suspend fun upload(image: ImageUpload): AppResult<String>
}
