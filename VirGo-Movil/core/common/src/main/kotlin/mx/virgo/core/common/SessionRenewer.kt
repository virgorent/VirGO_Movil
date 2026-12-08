package mx.virgo.core.common

/**
 * `058`: renueva la sesión con el refresh token. [staleToken] es el token de acceso que el servidor
 * rechazó; si otra petición ya lo renovó, se devuelve el vigente sin volver a llamar al servidor.
 * Devuelve `null` si no se pudo renovar (sin refresh token, rechazado, sin red o sin endpoint).
 */
fun interface SessionRenewer {
    suspend fun renew(staleToken: String?): String?
}
