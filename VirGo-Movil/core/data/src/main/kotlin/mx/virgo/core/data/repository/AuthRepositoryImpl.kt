package mx.virgo.core.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AuthRepository
import mx.virgo.core.domain.AuthSession
import mx.virgo.core.domain.LoggedInUser
import mx.virgo.core.domain.LoginOutcome
import mx.virgo.core.domain.MfaRules
import mx.virgo.core.domain.RegisteredUser
import mx.virgo.core.network.api.AuthApi
import mx.virgo.core.network.dto.LoginRequestDto
import mx.virgo.core.network.dto.LoginResponseDto
import mx.virgo.core.network.dto.LoginResultDto
import mx.virgo.core.network.dto.MfaTokenDto
import mx.virgo.core.network.dto.MfaVerifyRequestDto
import mx.virgo.core.network.dto.ProblemDetailsDto
import mx.virgo.core.network.dto.RegisterRequestDto
import mx.virgo.core.network.dto.RegisterResponseDto
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

private val problemJson = Json { ignoreUnknownKeys = true }

private const val HTTP_BAD_REQUEST = 400
private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_CONFLICT = 409

class AuthRepositoryImpl
    @Inject
    constructor(
        private val authApi: AuthApi,
    ) : AuthRepository {
        /** Sin reto de MFA: una cuenta con MFA activo no puede entrar por aquí (usa [signIn]). */
        override suspend fun login(
            email: String,
            password: String,
            device: String?,
        ): AppResult<AuthSession> =
            when (val result = signIn(email, password, device)) {
                is AppResult.Success ->
                    when (val outcome = result.value) {
                        is LoginOutcome.Authenticated -> AppResult.Success(outcome.session)
                        is LoginOutcome.MfaChallenge -> AppResult.Failure(AppError.Unauthorized)
                    }
                is AppResult.Failure -> result
            }

        /** `066` RF-01 y RF-06: el login responde la sesión o el reto de MFA. */
        @Suppress("TooGenericExceptionCaught")
        override suspend fun signIn(
            email: String,
            password: String,
            device: String?,
        ): AppResult<LoginOutcome> =
            try {
                val response = authApi.login(LoginRequestDto(email = email, password = password, device = device))
                response.toOutcome()?.let { AppResult.Success(it) } ?: AppResult.Failure(AppError.Unknown)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppResult.Failure(error.toAppError())
            }

        /** `066` RF-02 a RF-04: `400` código incorrecto, `401` reto vencido y `429` al quinto fallo. */
        override suspend fun verifyMfa(
            challengeToken: String,
            code: String,
        ): AppResult<AuthSession> =
            contractCall {
                val outcome = authApi.mfaVerify(MfaVerifyRequestDto(challengeToken, code)).toOutcome()
                if (outcome is LoginOutcome.Authenticated) {
                    AppResult.Success(outcome.session)
                } else {
                    AppResult.Failure(AppError.Unknown)
                }
            }

        /** `066` RF-05: `202`; `429` antes de 60 s o tras 3 reenvíos; `401` reto vencido. */
        override suspend fun resendMfa(challengeToken: String): AppResult<Unit> =
            contractCall { authApi.mfaResend(MfaTokenDto(challengeToken)).unit() }

        @Suppress("TooGenericExceptionCaught")
        override suspend fun register(
            name: String,
            email: String,
            phone: String,
            password: String,
            role: mx.virgo.core.domain.AccountRole,
        ): AppResult<RegisteredUser> =
            try {
                val response =
                    authApi.register(
                        RegisterRequestDto(
                            name = name,
                            email = email,
                            password = password,
                            phone = phone,
                            role = role.wire,
                        ),
                    )
                AppResult.Success(response.toRegisteredUser())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppResult.Failure(error.toAppError())
            }
    }

internal fun LoginResponseDto.toAuthSession(): AuthSession =
    AuthSession(
        accessToken = accessToken,
        tokenType = tokenType,
        expiresIn = expiresIn,
        refreshToken = refreshToken,
        refreshTokenExpiresAt = refreshTokenExpiresAt,
        user =
            LoggedInUser(
                id = user.id,
                name = user.name,
                email = user.email,
                role = user.role,
            ),
    )

/** `066`: reto de MFA, sesión completa o `null` si la respuesta no trae ni lo uno ni lo otro. */
internal fun LoginResultDto.toOutcome(): LoginOutcome? {
    val challenge = mfaToken?.takeIf { mfaRequired && it.isNotBlank() }
    return if (challenge != null) {
        LoginOutcome.MfaChallenge(challenge, expiresInSeconds ?: MfaRules.CHALLENGE_SECONDS)
    } else {
        toAuthSessionOrNull()?.let { LoginOutcome.Authenticated(it) }
    }
}

// Los cuatro tokens van juntos: si falta uno, la respuesta no sirve.
@Suppress("DestructuringDeclarationWithTooManyEntries")
private fun LoginResultDto.toAuthSessionOrNull(): AuthSession? {
    val tokens = listOf(accessToken, tokenType, refreshToken, refreshTokenExpiresAt).filterNotNull()
    val seconds = expiresIn
    val owner = user
    if (tokens.size != SESSION_TOKENS || seconds == null || owner == null) return null
    val (access, type, refresh, refreshExpires) = tokens
    return AuthSession(
        accessToken = access,
        tokenType = type,
        expiresIn = seconds,
        refreshToken = refresh,
        refreshTokenExpiresAt = refreshExpires,
        user = LoggedInUser(id = owner.id, name = owner.name, email = owner.email, role = owner.role),
    )
}

private const val SESSION_TOKENS = 4

internal fun RegisterResponseDto.toRegisteredUser(): RegisteredUser =
    RegisteredUser(
        id = id,
        name = name,
        email = email,
        phone = phone,
        role = role,
        isVerified = isVerified,
    )

internal fun Throwable.toAppError(): AppError =
    when (this) {
        is SocketTimeoutException -> AppError.Timeout
        is HttpException -> response()?.toAppError() ?: AppError.Unknown
        is IOException -> AppError.Network
        else -> AppError.Unknown
    }

private fun retrofit2.Response<*>.toAppError(): AppError {
    val problem =
        runCatching { errorBody()?.string() }
            .getOrNull()
            ?.let { body -> runCatching { problemJson.decodeFromString<ProblemDetailsDto>(body) }.getOrNull() }
    return when (code()) {
        HTTP_BAD_REQUEST -> AppError.Validation(problem?.errors ?: emptyMap())
        HTTP_UNAUTHORIZED -> AppError.Unauthorized
        HTTP_FORBIDDEN -> AppError.Forbidden
        HTTP_NOT_FOUND -> AppError.NotFound
        HTTP_CONFLICT -> AppError.Conflict
        else -> AppError.Server(problem?.traceId, problem?.title)
    }
}

/** `title` de Problem Details del cuerpo de error; `null` si no viene o no se puede leer. */
internal fun retrofit2.Response<*>.problemTitle(): String? =
    runCatching { errorBody()?.string() }
        .getOrNull()
        ?.let { body -> runCatching { problemJson.decodeFromString<ProblemDetailsDto>(body) }.getOrNull() }
        ?.title
        ?.takeIf { it.isNotBlank() }
