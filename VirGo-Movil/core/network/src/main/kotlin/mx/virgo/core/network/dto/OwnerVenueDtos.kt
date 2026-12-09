package mx.virgo.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class OwnerVenuesResponseDto(
    val data: List<OwnerVenueDto> = emptyList(),
)

/** Respuesta de `mine`, `POST` y `PATCH`; `price.baseAmount` y `minimumHours` en la raíz. */
@Serializable
data class OwnerVenueDto(
    val id: String,
    val name: String,
    val shortName: String? = null,
    val description: String? = null,
    val address: String? = null,
    val zone: String? = null,
    val capacity: Int? = null,
    val minimumHours: Int? = null,
    val price: VenuePriceDto? = null,
    val categories: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val status: String? = null,
    /** `057`: fecha de la última publicación; con `status` `draft` significa «Pausado». */
    val publishedAt: String? = null,
    val photos: List<String> = emptyList(),
    val location: VenueLocationDto? = null,
)

/** `048`: solo ubicación o solo fotos; `null` se omite. */
@Serializable
data class PatchVenueMediaRequestDto(
    val location: VenueLocationRequestDto? = null,
    val photos: List<VenuePhotoRequestDto>? = null,
)

/** Sin valor por omisión en `type`: así siempre se envía `"Point"` (el serializador omite los valores por omisión). */
@Serializable
data class VenueLocationRequestDto(
    val type: String,
    val coordinates: List<Double>,
)

@Serializable
data class VenuePhotoRequestDto(
    val url: String,
    val order: Int,
)

@Serializable
data class UploadResponseDto(
    val url: String,
)

/** `POST /uploads`: `purpose` es `venue_photo`, `provider_photo` o `floor_plan`. */
@Serializable
data class CreateUploadRequestDto(
    val purpose: String,
    val contentType: String,
    val size: Long,
)

/** Respuesta de `POST /uploads`: el `PUT` va a [uploadUrl]; [key] se confirma después. */
@Serializable
data class UploadTicketDto(
    val uploadUrl: String,
    val key: String,
    val url: String? = null,
)

@Serializable
data class ConfirmUploadRequestDto(
    val key: String,
)

/** Precio de la petición: `base`, `unit` (`hour`/`day`) y `minHours`. */
@Serializable
data class VenuePriceRequestDto(
    val base: Double,
    val unit: String,
    val minHours: Int,
)

@Serializable
data class VenueServiceRequestDto(
    val name: String,
    val included: Boolean,
    val price: Double,
)

/**
 * Sin valores por omisión: el serializador no emite los campos con su valor por omisión
 * y el servidor exige `services`, `categories` y `amenities` aunque vayan vacíos.
 */
@Serializable
data class CreateVenueRequestDto(
    val name: String,
    val shortName: String,
    val description: String,
    val address: String,
    val zone: String,
    val capacity: Int,
    val price: VenuePriceRequestDto,
    val services: List<VenueServiceRequestDto>,
    val categories: List<String>,
    val amenities: List<String>,
)

/** Solo se envían los campos presentes; `null` se omite. */
@Serializable
data class PatchVenueRequestDto(
    val name: String? = null,
    val shortName: String? = null,
    val description: String? = null,
    val address: String? = null,
    val zone: String? = null,
    val capacity: Int? = null,
    val price: VenuePriceRequestDto? = null,
    val services: List<VenueServiceRequestDto>? = null,
    val categories: List<String>? = null,
    val amenities: List<String>? = null,
)

@Serializable
data class PublishVenueResponseDto(
    val id: String,
    val status: String,
)
