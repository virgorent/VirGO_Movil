package mx.virgo.core.network.api

import mx.virgo.core.network.dto.NoticesResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Avisos (backend `090`–`092`); todos con sesión. */
interface NoticesApi {
    @GET("api/v1/notices")
    suspend fun notices(): NoticesResponseDto

    @PATCH("api/v1/notices/{id}/read")
    suspend fun markRead(
        @Path("id") id: String,
    ): Response<Unit>

    @POST("api/v1/notices/read-all")
    suspend fun markAllRead(): Response<Unit>
}
