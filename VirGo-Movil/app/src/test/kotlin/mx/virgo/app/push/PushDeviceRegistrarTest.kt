package mx.virgo.app.push

import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.datastore.PushDeviceStore
import mx.virgo.core.datastore.StoredDevice
import mx.virgo.core.domain.DevicesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** `055`: registrar, retirar y olvidar el dispositivo de push. */
class PushDeviceRegistrarTest {
    private val devices = FakeDevices()
    private val store = MemoryStore()

    private fun registrar(token: String? = "fcm-1") =
        PushDeviceRegistrar(
            object : PushTokenSource {
                override suspend fun token(): String? = token
            },
            devices,
            store,
            "0.3.1",
        )

    @Test
    fun syncRegistersTheCurrentTokenAndKeepsTheDeviceId() =
        runTest {
            registrar().sync()
            assertEquals(listOf("register:fcm-1:0.3.1"), devices.calls)
            assertEquals(StoredDevice("d-1", "fcm-1"), store.device())
        }

    @Test
    fun newTokenFromFcmIsRegisteredInstead() =
        runTest {
            registrar().sync("fcm-nuevo")
            assertEquals(listOf("register:fcm-nuevo:0.3.1"), devices.calls)
        }

    @Test
    fun withoutFirebaseNothingIsSent() =
        runTest {
            registrar(token = null).sync()
            assertTrue(devices.calls.isEmpty())
            assertNull(store.device())
        }

    @Test
    fun failedRegistrationKeepsNothing() =
        runTest {
            devices.registerResult = AppResult.Failure(AppError.Unauthorized)
            registrar().sync()
            assertNull(store.device())
        }

    @Test
    fun unregisterDeletesOnServerThenLocally() =
        runTest {
            store.save(StoredDevice("d-9", "fcm-1"))
            registrar().unregister()
            assertEquals(listOf("unregister:d-9"), devices.calls)
            assertNull(store.device())
        }

    @Test
    fun unregisterWithoutDeviceDoesNotCallTheServer() =
        runTest {
            registrar().unregister()
            assertTrue(devices.calls.isEmpty())
        }

    @Test
    fun forgetOnlyClearsLocally() =
        runTest {
            store.save(StoredDevice("d-9", "fcm-1"))
            registrar().forget()
            assertTrue(devices.calls.isEmpty())
            assertNull(store.device())
        }

    @Test
    fun firebaseNeedsAllFourValues() {
        assertTrue(FirebaseSetup.isConfigured("app", "key", "project", "sender"))
        assertEquals(false, FirebaseSetup.isConfigured("app", "", "project", "sender"))
    }

    private class FakeDevices : DevicesRepository {
        val calls = mutableListOf<String>()
        var registerResult: AppResult<String> = AppResult.Success("d-1")

        override suspend fun register(
            token: String,
            appVersion: String,
        ): AppResult<String> {
            calls += "register:$token:$appVersion"
            return registerResult
        }

        override suspend fun unregister(deviceId: String): AppResult<Unit> {
            calls += "unregister:$deviceId"
            return AppResult.Success(Unit)
        }
    }

    private class MemoryStore : PushDeviceStore {
        private var stored: StoredDevice? = null

        override suspend fun device(): StoredDevice? = stored

        override suspend fun save(device: StoredDevice) {
            stored = device
        }

        override suspend fun clear() {
            stored = null
        }
    }
}
