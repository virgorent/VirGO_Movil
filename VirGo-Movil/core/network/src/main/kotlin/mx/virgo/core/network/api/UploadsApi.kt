package mx.virgo.core.network.api

import mx.virgo.core.network.dto.UploadResponseDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

/** Contrato §8: `POST /uploads` (`multipart/form-data`: `file`, `purpose`). */
interface UploadsApi {
    @Multipart
    @POST("api/v1/uploads")
    suspend fun upload(
        @Part file: MultipartBody.Part,
        @Part("purpose") purpose: RequestBody,
    ): UploadResponseDto
}

/** Arma las partes aquí para que `core/data` no dependa de OkHttp. */
suspend fun UploadsApi.uploadImage(
    bytes: ByteArray,
    mimeType: String,
    purpose: String,
): String {
    val extension = if (mimeType == "image/png") "png" else "jpg"
    val file =
        MultipartBody.Part.createFormData(
            "file",
            "photo.$extension",
            bytes.toRequestBody(mimeType.toMediaType()),
        )
    return upload(file, purpose.toRequestBody("text/plain".toMediaType())).url
}
