package mx.virgo.core.domain

import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult

interface AuthRepository {
    suspend fun login(
        email: String,
        password: String,
        device: String? = null,
    ): AppResult<AuthSession>

    /**
     * `066`: inicia sesión y distingue el reto de MFA. Por defecto envuelve [login], para los repositorios
     * que no conocen MFA.
     */
    suspend fun signIn(
        email: String,
        password: String,
        device: String? = null,
    ): AppResult<LoginOutcome> =
        when (val result = login(email, password, device)) {
            is AppResult.Success -> AppResult.Success(LoginOutcome.Authenticated(result.value))
            is AppResult.Failure -> result
        }

    /** `066` RF-02: completa el inicio de sesión con el código del correo. */
    suspend fun verifyMfa(
        challengeToken: String,
        code: String,
    ): AppResult<AuthSession> = AppResult.Failure(AppError.NotFound)

    /** `066` RF-05: pide un código nuevo para el mismo reto. */
    suspend fun resendMfa(challengeToken: String): AppResult<Unit> = AppResult.Failure(AppError.NotFound)

    suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: AccountRole = AccountRole.CLIENT,
    ): AppResult<RegisteredUser>
}
