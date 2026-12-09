package mx.virgo.core.network.api

import mx.virgo.core.network.dto.BlockUserDto
import mx.virgo.core.network.dto.BlocksResponseDto
import mx.virgo.core.network.dto.PasswordChangeDto
import mx.virgo.core.network.dto.ReportRequestDto
import mx.virgo.core.network.dto.UpdateMeDto
import mx.virgo.core.network.dto.UserProfileDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Backend `113`: denuncias, bloqueos, editar perfil y cambiar contraseña. */
interface SafetyApi {
    @POST("api/v1/reports")
    suspend fun report(
        @Body body: ReportRequestDto,
    ): Response<Unit>

    @POST("api/v1/blocks")
    suspend fun block(
        @Body body: BlockUserDto,
    ): Response<Unit>

    @DELETE("api/v1/blocks/{userId}")
    suspend fun unblock(
        @Path("userId") userId: String,
    ): Response<Unit>

    @GET("api/v1/blocks")
    suspend fun blocks(): BlocksResponseDto

    @PATCH("api/v1/users/me")
    suspend fun updateMe(
        @Body body: UpdateMeDto,
    ): UserProfileDto

    @POST("api/v1/auth/password/change")
    suspend fun changePassword(
        @Body body: PasswordChangeDto,
    ): Response<Unit>
}
