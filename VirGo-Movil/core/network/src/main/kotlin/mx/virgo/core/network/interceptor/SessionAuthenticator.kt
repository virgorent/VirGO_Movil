package mx.virgo.core.network.interceptor

import kotlinx.coroutines.runBlocking
import mx.virgo.core.common.SessionRenewer
import mx.virgo.core.network.api.REFRESH_PATH
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

private const val AUTHORIZATION_HEADER = "Authorization"
private const val BEARER_PREFIX = "Bearer "
private const val LOGOUT_PATH = "api/v1/auth/logout"

/**
 * `058` RF-04: ante un 401 de una petición con sesión, renueva una vez y la repite con el token nuevo.
 * Si no se pudo renovar, deja pasar el 401 y la pantalla cierra la sesión como siempre (`030`).
 * [renewer] es perezoso porque la renovación usa este mismo cliente HTTP.
 */
class SessionAuthenticator(
    private val renewer: () -> SessionRenewer,
) : Authenticator {
    override fun authenticate(
        route: Route?,
        response: Response,
    ): Request? {
        val request = response.request
        val path = request.url.encodedPath
        // Un solo reintento: si la repetición también da 401, no se insiste.
        val renewable = response.priorResponse == null && !path.endsWith(REFRESH_PATH) && !path.endsWith(LOGOUT_PATH)
        val stale = request.header(AUTHORIZATION_HEADER)?.removePrefix(BEARER_PREFIX)?.takeIf { renewable }
        val fresh = stale?.let { runBlocking { renewer().renew(it) } }
        return fresh?.let { request.newBuilder().header(AUTHORIZATION_HEADER, "$BEARER_PREFIX$it").build() }
    }
}
