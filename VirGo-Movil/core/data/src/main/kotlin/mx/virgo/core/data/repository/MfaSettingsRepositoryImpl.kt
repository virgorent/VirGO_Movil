package mx.virgo.core.data.repository

import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.MfaSettingsRepository
import mx.virgo.core.network.api.UsersApi
import mx.virgo.core.network.dto.MfaCodeDto
import mx.virgo.core.network.dto.MfaDisableDto
import javax.inject.Inject

/** `066` RF-10 y RF-11 (backend `113`): `429` llega como `AppError.RateLimited` y `400` como `Validation`. */
class MfaSettingsRepositoryImpl
    @Inject
    constructor(
        private val api: UsersApi,
    ) : MfaSettingsRepository {
        override suspend fun enable(): AppResult<Unit> = contractCall { api.mfaEnable().unit() }

        override suspend fun confirm(code: String): AppResult<Unit> =
            contractCall { api.mfaConfirm(MfaCodeDto(code)).unit() }

        override suspend fun disable(password: String): AppResult<Unit> =
            contractCall { api.mfaDisable(MfaDisableDto(password)).unit() }
    }
