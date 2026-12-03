package mx.virgo.core.data.repository

import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.VenueMediaRepository
import mx.virgo.core.network.api.OwnerVenuesApi
import mx.virgo.core.network.api.UploadsApi
import mx.virgo.core.network.api.uploadImage
import mx.virgo.core.network.dto.PatchVenueMediaRequestDto
import mx.virgo.core.network.dto.VenueLocationRequestDto
import mx.virgo.core.network.dto.VenuePhotoRequestDto
import javax.inject.Inject

class VenueMediaRepositoryImpl
    @Inject
    constructor(
        private val venuesApi: OwnerVenuesApi,
        private val uploadsApi: UploadsApi,
    ) : VenueMediaRepository {
        override suspend fun setLocation(
            venueId: String,
            point: GeoPoint,
        ): AppResult<OwnerVenue> =
            contractCall {
                val location = VenueLocationRequestDto("Point", listOf(point.longitude, point.latitude))
                AppResult.Success(
                    venuesApi.updateMedia(venueId, PatchVenueMediaRequestDto(location = location)).toOwnerVenue(),
                )
            }

        override suspend fun setPhotos(
            venueId: String,
            urls: List<String>,
        ): AppResult<OwnerVenue> =
            contractCall {
                val photos = urls.mapIndexed { index, url -> VenuePhotoRequestDto(url, index) }
                AppResult.Success(
                    venuesApi.updateMedia(venueId, PatchVenueMediaRequestDto(photos = photos)).toOwnerVenue(),
                )
            }

        override suspend fun upload(image: ImageUpload): AppResult<String> =
            contractCall { AppResult.Success(uploadsApi.uploadImage(image.bytes, image.mimeType, VENUE_PHOTO)) }

        private companion object {
            const val VENUE_PHOTO = "venue_photo"
        }
    }
