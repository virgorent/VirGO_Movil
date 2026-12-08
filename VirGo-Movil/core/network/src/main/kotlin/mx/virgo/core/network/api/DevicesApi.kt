package mx.virgo.core.network.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.Path

/** Dispositivos para push (backend `105`); ambos con sesión. */
interface DevicesApi {
    @POST("api/v1/devices")
    suspend fun register(
        @Body body: RegisterDeviceRequestDto,
    ): DeviceDto

    @DELETE("api/v1/devices/{deviceId}")
    suspend fun unregister(
        @Path("deviceId") deviceId: String,
    ): Response<Unit>
}

@Serializable
data class RegisterDeviceRequestDto(
    val token: String,
    val platform: String,
    val appVersion: String,
)

@Serializable
data class DeviceDto(
    val deviceId: String,
    val platform: String? = null,
    val appVersion: String? = null,
    val updatedAt: String? = null,
)
