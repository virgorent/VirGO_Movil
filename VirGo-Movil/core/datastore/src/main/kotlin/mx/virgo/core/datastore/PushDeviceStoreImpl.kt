package mx.virgo.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.crypto.tink.Aead
import kotlinx.coroutines.flow.first
import java.security.GeneralSecurityException
import java.util.Base64
import javax.inject.Inject

/**
 * `deviceId` y token FCM cifrados con la misma llave del Keystore que la sesión (`TokenStore`).
 * Borrar la sesión no borra esta llave: el cierre de sesión primero retira el dispositivo en el servidor.
 */
class PushDeviceStoreImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
        private val aead: Aead,
    ) : PushDeviceStore {
        override suspend fun device(): StoredDevice? {
            val encoded = dataStore.data.first()[DEVICE_KEY] ?: return null
            return try {
                val plain = String(aead.decrypt(Base64.getDecoder().decode(encoded), DEVICE_AAD), Charsets.UTF_8)
                val deviceId = plain.substringBefore(SEPARATOR)
                val token = plain.substringAfter(SEPARATOR, missingDelimiterValue = "")
                if (deviceId.isBlank() || token.isBlank()) null else StoredDevice(deviceId, token)
            } catch (ignored: GeneralSecurityException) {
                null
            } catch (ignored: IllegalArgumentException) {
                null
            }
        }

        override suspend fun save(device: StoredDevice) {
            require(SEPARATOR !in device.deviceId) { "Invalid device id" }
            val plain = "${device.deviceId}$SEPARATOR${device.token}".toByteArray(Charsets.UTF_8)
            val encoded = Base64.getEncoder().encodeToString(aead.encrypt(plain, DEVICE_AAD))
            dataStore.edit { it[DEVICE_KEY] = encoded }
        }

        override suspend fun clear() {
            dataStore.edit { it.remove(DEVICE_KEY) }
        }

        companion object {
            internal val DEVICE_KEY = stringPreferencesKey("push_device_v1")
            private val DEVICE_AAD = "virgo.push.device.v1".toByteArray(Charsets.UTF_8)
            private const val SEPARATOR = '\n'
        }
    }
