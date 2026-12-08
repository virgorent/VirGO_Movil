package mx.virgo.core.network.api

import mx.virgo.core.network.dto.CreateVenueRequestDto
import mx.virgo.core.network.dto.OwnerVenueDto
import mx.virgo.core.network.dto.OwnerVenuesResponseDto
import mx.virgo.core.network.dto.PatchVenueMediaRequestDto
import mx.virgo.core.network.dto.PatchVenueRequestDto
import mx.virgo.core.network.dto.PublishVenueResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Salones del propietario (backend `025`–`027`, `029` y `030`). Todos exigen rol `owner`. */
interface OwnerVenuesApi {
    @GET("api/v1/venues/mine")
    suspend fun mine(): OwnerVenuesResponseDto

    @POST("api/v1/venues")
    suspend fun create(
        @Body request: CreateVenueRequestDto,
    ): OwnerVenueDto

    @PATCH("api/v1/venues/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body request: PatchVenueRequestDto,
    ): OwnerVenueDto

    @PATCH("api/v1/venues/{id}")
    suspend fun updateMedia(
        @Path("id") id: String,
        @Body request: PatchVenueMediaRequestDto,
    ): OwnerVenueDto

    @POST("api/v1/venues/{id}/publish")
    suspend fun publish(
        @Path("id") id: String,
    ): PublishVenueResponseDto

    /** `055`: pausa el salón (vuelve a `draft`). Contrato propuesto al backend, P-01 del spec. */
    @POST("api/v1/venues/{id}/unpublish")
    suspend fun unpublish(
        @Path("id") id: String,
    ): PublishVenueResponseDto

    /** `055`: baja lógica (backend `030`). 204; 409 con reservas activas a futuro. */
    @DELETE("api/v1/venues/{id}")
    suspend fun delete(
        @Path("id") id: String,
    ): Response<Unit>
}
