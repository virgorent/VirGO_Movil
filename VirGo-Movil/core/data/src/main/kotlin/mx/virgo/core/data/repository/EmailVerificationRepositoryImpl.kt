package mx.virgo.core.data.repository

import kotlinx.coroutines.CancellationException
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.EmailVerificationRepository
import mx.virgo.core.network.api.AuthApi
import mx.virgo.core.network.dto.EmailVerifyRequestDto
import mx.virgo.core.network.dto.ForgotPasswordRequestDto
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject

class EmailVerificationRepositoryImpl
    @Inject
    constructor(
        private val authApi: AuthApi,
    ) : EmailVerificationRepository {
        override suspend fun verify(
            email: String,
            code: String,
        ): AppResult<Unit> = unit { authApi.verifyEmail(EmailVerifyRequestDto(email.trim(), code)) }

        override suspend fun requestCode(email: String): AppResult<Unit> =
            unit { authApi.requestEmailVerification(ForgotPasswordRequestDto(email.trim())) }

        /** `501` cuenta como endpoint ausente, igual que `404` (contrato pendiente). */
        @Suppress("TooGenericExceptionCaught")
        private suspend fun unit(call: suspend () -> Response<Unit>): AppResult<Unit> =
            try {
                val response = call()
                when {
                    response.isSuccessful -> AppResult.Success(Unit)
                    response.code() == HTTP_NOT_IMPLEMENTED -> AppResult.Failure(AppError.NotFound)
                    else -> AppResult.Failure(HttpException(response).toAppError())
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppResult.Failure(error.toAppError())
            }

        private companion object {
            const val HTTP_NOT_IMPLEMENTED = 501
        }
    }
