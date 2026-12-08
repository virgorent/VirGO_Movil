package mx.virgo.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.google.crypto.tink.subtle.AesGcmJce
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PushDeviceStoreTest {
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var store: PushDeviceStoreImpl
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.filesDir, "push_store_${System.nanoTime()}.preferences_pb")
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        store = PushDeviceStoreImpl(dataStore, AesGcmJce(ByteArray(32) { it.toByte() }))
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun savedDeviceIsReadBackAndStoredEncrypted() =
        runTest {
            store.save(StoredDevice("d-1", "fcm-token-secreto"))

            assertEquals(StoredDevice("d-1", "fcm-token-secreto"), store.device())
            val raw = dataStore.data.first()[PushDeviceStoreImpl.DEVICE_KEY].orEmpty()
            assertFalse("El token no se guarda en claro", raw.contains("fcm-token-secreto"))
        }

    @Test
    fun clearRemovesTheDevice() =
        runTest {
            store.save(StoredDevice("d-1", "token"))
            store.clear()
            assertNull(store.device())
        }

    @Test
    fun corruptedValueReadsAsNoDevice() =
        runTest {
            dataStore.edit { it[PushDeviceStoreImpl.DEVICE_KEY] = "no-es-base64-valido!" }
            assertNull(store.device())
        }
}
