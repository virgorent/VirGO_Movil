package mx.virgo.core.domain

import mx.virgo.core.common.AppResult

/**
 * `045`: verificación del correo. El registro ya manda un código de 6 dígitos que vence en 15 minutos;
 * `verify` lo confirma (`POST /auth/email/verify`) y `requestCode` pide uno nuevo (pendiente en el backend:
 * `POST /auth/email/verify/request`, que mientras no exista llega como `NotFound`).
 */
interface EmailVerificationRepository {
    suspend fun verify(
        email: String,
        code: String,
    ): AppResult<Unit>

    suspend fun requestCode(email: String): AppResult<Unit>
}
