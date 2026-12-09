package mx.virgo.core.datastore

/** `055`: el dispositivo registrado para push. Se guarda cifrado junto a la sesión, en otra llave. */
data class StoredDevice(
    val deviceId: String,
    val token: String,
)

interface PushDeviceStore {
    suspend fun device(): StoredDevice?

    suspend fun save(device: StoredDevice)

    suspend fun clear()
}
