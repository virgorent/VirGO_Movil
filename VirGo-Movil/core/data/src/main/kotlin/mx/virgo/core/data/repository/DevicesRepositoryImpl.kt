package mx.virgo.core.data.repository

import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.DevicesRepository
import mx.virgo.core.network.api.DevicesApi
import mx.virgo.core.network.api.RegisterDeviceRequestDto
import javax.inject.Inject

/** `055`: registro del token FCM (backend `105`). Solo Android por ahora. */
class DevicesRepositoryImpl
    @Inject
    constructor(
        private val devicesApi: DevicesApi,
    ) : DevicesRepository {
        override suspend fun register(
            token: String,
            appVersion: String,
        ): AppResult<String> =
            contractCall {
                val device =
                    devicesApi.register(
                        RegisterDeviceRequestDto(token, PLATFORM, appVersion.take(APP_VERSION_MAX)),
                    )
                AppResult.Success(device.deviceId)
            }

        override suspend fun unregister(deviceId: String): AppResult<Unit> =
            contractCall {
                devicesApi.unregister(deviceId).unit()
            }

        private companion object {
            const val PLATFORM = "android"

            /** Mismo límite que el backend (`105` RF-12). */
            const val APP_VERSION_MAX = 20
        }
    }
