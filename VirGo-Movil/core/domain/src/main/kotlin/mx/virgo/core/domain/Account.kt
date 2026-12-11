package mx.virgo.core.domain

import mx.virgo.core.common.AppResult
import javax.inject.Inject

/** Perfil público de la cuenta autenticada (`GET /api/v1/users/me`). No se persiste. */
data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String?,
    val role: String,
    val isVerified: Boolean,
    /** `066`: `null` si el backend no tiene MFA; entonces Perfil no ofrece la opción (RF-09). */
    val mfaEnabled: Boolean? = null,
)

interface AccountRepository {
    suspend fun getProfile(): AppResult<UserProfile>

    /** Revoca la sesión actual en el servidor (`POST /api/v1/auth/logout`). */
    suspend fun logout(): AppResult<Unit>

    /** Borra la cuenta en el servidor (`DELETE /api/v1/users/me`, `021`). */
    suspend fun deleteAccount(): AppResult<Unit>
}

class GetProfileUseCase
    @Inject
    constructor(
        private val repository: AccountRepository,
    ) {
        suspend operator fun invoke(): AppResult<UserProfile> = repository.getProfile()
    }

class LogoutUseCase
    @Inject
    constructor(
        private val repository: AccountRepository,
    ) {
        suspend operator fun invoke(): AppResult<Unit> = repository.logout()
    }

class DeleteAccountUseCase
    @Inject
    constructor(
        private val repository: AccountRepository,
    ) {
        suspend operator fun invoke(): AppResult<Unit> = repository.deleteAccount()
    }
