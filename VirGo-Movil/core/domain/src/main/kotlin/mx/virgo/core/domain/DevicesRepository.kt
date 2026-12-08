package mx.virgo.core.domain

import mx.virgo.core.common.AppResult

/** `055`: dispositivos para notificaciones push (backend `105`). El token FCM nunca va en una URL. */
interface DevicesRepository {
    /** Registra o reasigna el token de este teléfono a la cuenta con sesión; devuelve el `deviceId` opaco. */
    suspend fun register(
        token: String,
        appVersion: String,
    ): AppResult<String>

    /** Retira el dispositivo de la cuenta con sesión (`204` también si ya no existía). */
    suspend fun unregister(deviceId: String): AppResult<Unit>
}
