package mx.virgo.core.network.api

import mx.virgo.core.network.dto.LoginResponseDto
import mx.virgo.core.network.dto.RefreshRequestDto
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * `058`: renovación de sesión (backend `013`). Va en un cliente HTTP propio, sin `Authorization` ni
 * renovación automática, para que una renovación nunca espere a las peticiones que la están esperando.
 */
interface RefreshApi {
    @POST(REFRESH_PATH)
    suspend fun refresh(
        @Body body: RefreshRequestDto,
    ): LoginResponseDto
}

const val REFRESH_PATH = "api/v1/auth/refresh"
