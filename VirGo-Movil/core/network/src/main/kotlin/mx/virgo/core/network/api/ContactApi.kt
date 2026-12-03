package mx.virgo.core.network.api

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/** Contacto (backend `096`); la sesión es opcional. */
interface ContactApi {
    @POST("api/v1/contact")
    suspend fun send(
        @Body body: ContactRequestDto,
    ): Response<Unit>
}

@Serializable
data class ContactRequestDto(
    val name: String,
    val email: String,
    val message: String,
)
