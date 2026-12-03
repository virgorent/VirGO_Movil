package mx.virgo.core.network.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mx.virgo.core.network.defaultOkHttpClient
import mx.virgo.core.network.dto.ConfirmUploadRequestDto
import mx.virgo.core.network.dto.CreateUploadRequestDto
import mx.virgo.core.network.dto.UploadResponseDto
import mx.virgo.core.network.dto.UploadTicketDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/** Fotos (backend `904`): pedir la URL firmada, subir los bytes y confirmar. */
interface UploadsApi {
    @POST("api/v1/uploads")
    suspend fun create(
        @Body body: CreateUploadRequestDto,
    ): UploadTicketDto

    @POST("api/v1/uploads/confirm")
    suspend fun confirm(
        @Body body: ConfirmUploadRequestDto,
    ): UploadResponseDto
}

/**
 * `POST /uploads` → `PUT` de los bytes a `uploadUrl` con el mismo `Content-Type` → `POST /uploads/confirm`.
 * El `PUT` va por [storage], un cliente sin el token de la sesión: la URL firmada es de S3, no de la API,
 * y el token nunca debe salir hacia otro servidor.
 */
class ImageUploader(
    private val api: UploadsApi,
    private val storage: OkHttpClient = defaultOkHttpClient(),
) {
    /** Devuelve la URL pública que va en `photos` del salón o en `gallery` del proveedor. */
    suspend fun upload(
        bytes: ByteArray,
        mimeType: String,
        purpose: String,
    ): String {
        val ticket = api.create(CreateUploadRequestDto(purpose, mimeType, bytes.size.toLong()))
        put(ticket.uploadUrl, bytes, mimeType)
        return api.confirm(ConfirmUploadRequestDto(ticket.key)).url
    }

    private suspend fun put(
        url: String,
        bytes: ByteArray,
        mimeType: String,
    ) = withContext(Dispatchers.IO) {
        val request =
            Request
                .Builder()
                .url(url)
                .put(bytes.toRequestBody(mimeType.toMediaType()))
                .build()
        storage.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw HttpException(Response.error<Unit>(response.code, ByteArray(0).toResponseBody()))
            }
        }
    }
}
