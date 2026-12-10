package mx.virgo.core.domain

import mx.virgo.core.common.AppResult

/** `066`: resultado de iniciar sesión. Con MFA activo (backend `113`) llega un reto en lugar de la sesión. */
sealed interface LoginOutcome {
    data class Authenticated(
        val session: AuthSession,
    ) : LoginOutcome

    /** [token] solo vive en memoria: no se guarda ni se escribe en logs (`066` RF-07). */
    class MfaChallenge(
        val token: String,
        val expiresInSeconds: Long,
    ) : LoginOutcome {
        override fun toString(): String = "MfaChallenge(expiresInSeconds=$expiresInSeconds)"
    }
}

/** `066` RF-10 y RF-11: activar y desactivar la verificación en dos pasos desde Perfil. */
interface MfaSettingsRepository {
    /** Manda un código al correo de la cuenta. */
    suspend fun enable(): AppResult<Unit>

    /** Activa MFA con el código del correo. */
    suspend fun confirm(code: String): AppResult<Unit>

    /** Desactiva MFA con la contraseña actual. */
    suspend fun disable(password: String): AppResult<Unit>
}

object MfaRules {
    const val CODE_LENGTH = 6

    /** Segundos entre reenvíos del código (backend `113`). */
    const val RESEND_SECONDS = 60

    /** Vigencia del reto si el servidor no la manda. */
    const val CHALLENGE_SECONDS = 600L

    /** Deja solo dígitos y corta a [CODE_LENGTH]: admite pegar el código con espacios o guiones. */
    fun sanitize(value: String): String = value.filter(Char::isDigit).take(CODE_LENGTH)

    fun complete(code: String): Boolean = code.length == CODE_LENGTH && code.all(Char::isDigit)
}
