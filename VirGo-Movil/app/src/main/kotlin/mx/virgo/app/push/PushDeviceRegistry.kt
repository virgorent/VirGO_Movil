package mx.virgo.app.push

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mx.virgo.core.common.AppResult
import mx.virgo.core.datastore.PushDeviceStore
import mx.virgo.core.datastore.StoredDevice
import mx.virgo.core.domain.DevicesRepository

/** `055`: liga el token FCM del teléfono con la cuenta que tiene sesión. */
interface PushDeviceRegistry {
    /** Registra el token actual (o [token] si FCM acaba de entregar uno nuevo). Necesita sesión. */
    suspend fun sync(token: String? = null)

    /** Cierre de sesión: retira el dispositivo en el servidor mientras el token de sesión sigue vigente. */
    suspend fun unregister()

    /** La sesión terminó sin poder llamar al servidor (vencida, revocada o cuenta borrada): solo se olvida aquí. */
    suspend fun forget()
}

class PushDeviceRegistrar(
    private val tokens: PushTokenSource,
    private val devices: DevicesRepository,
    private val store: PushDeviceStore,
    private val appVersion: String,
) : PushDeviceRegistry {
    private val mutex = Mutex()

    override suspend fun sync(token: String?) =
        mutex.withLock {
            val current = token ?: tokens.token() ?: return@withLock
            // Registrar es idempotente en el servidor (`105` RF-03): también reasigna el token si cambió de cuenta.
            val result = devices.register(current, appVersion)
            if (result is AppResult.Success) store.save(StoredDevice(result.value, current))
        }

    override suspend fun unregister() =
        mutex.withLock {
            store.device()?.let { devices.unregister(it.deviceId) }
            store.clear()
        }

    override suspend fun forget() = mutex.withLock { store.clear() }
}
