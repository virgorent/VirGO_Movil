package mx.virgo.core.domain

import mx.virgo.core.common.AppResult

/** `058`: cambia el refresh token por una sesión nueva (misma forma que el login). */
fun interface SessionRefreshRepository {
    suspend fun refresh(refreshToken: String): AppResult<AuthSession>
}
