package mx.virgo.core.network.api

import mx.virgo.core.network.dto.MfaCodeDto
import mx.virgo.core.network.dto.MfaDisableDto
import mx.virgo.core.network.dto.UserProfileDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST

interface UsersApi {
    /** Backend `006-users-me`: requiere Bearer; 401 sin sesión válida. */
    @GET("api/v1/users/me")
    suspend fun me(): UserProfileDto

    /** Backend `018-delete-users-me`: revoca las sesiones, anonimiza la cuenta y responde 204 (`021`). */
    @DELETE("api/v1/users/me")
    suspend fun deleteMe(): Response<Unit>

    /** `066`: manda un código al correo para activar MFA; `202`, o `429` si se pidió hace menos de 60 s. */
    @POST("api/v1/users/me/mfa/enable")
    suspend fun mfaEnable(): Response<Unit>

    /** `066`: `204` activa MFA; `400` código incorrecto; `429` al quinto fallo. */
    @POST("api/v1/users/me/mfa/confirm")
    suspend fun mfaConfirm(
        @Body body: MfaCodeDto,
    ): Response<Unit>

    /** `066`: `204` desactiva MFA; `400` si la contraseña no es correcta. */
    @POST("api/v1/users/me/mfa/disable")
    suspend fun mfaDisable(
        @Body body: MfaDisableDto,
    ): Response<Unit>
}
