package mx.virgo.core.data.repository

import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AuthSession
import mx.virgo.core.domain.SessionRefreshRepository
import mx.virgo.core.network.api.RefreshApi
import mx.virgo.core.network.dto.RefreshRequestDto
import javax.inject.Inject

/** `058`: `404`/`501` = el backend aún no tiene `013`; `401` = refresh token vencido o revocado. */
class SessionRefreshRepositoryImpl
    @Inject
    constructor(
        private val refreshApi: RefreshApi,
    ) : SessionRefreshRepository {
        override suspend fun refresh(refreshToken: String): AppResult<AuthSession> =
            contractCall { AppResult.Success(refreshApi.refresh(RefreshRequestDto(refreshToken)).toAuthSession()) }
    }
