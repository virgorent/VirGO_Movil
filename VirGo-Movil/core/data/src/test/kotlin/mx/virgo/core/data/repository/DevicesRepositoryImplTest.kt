package mx.virgo.core.data.repository

import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.network.createDevicesApi
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** `055`: `POST /devices` y `DELETE /devices/{id}` (backend `105`). */
class DevicesRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: DevicesRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = DevicesRepositoryImpl(createDevicesApi(server.url("/").toString()))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun registerSendsTokenInBodyAndReturnsDeviceId() =
        runTest {
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"deviceId":"d-1","platform":"android","appVersion":"0.3.1"}""",
                ),
            )

            val result = repository.register("fcm-token", "0.3.1")

            assertEquals(AppResult.Success("d-1"), result)
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/api/v1/devices", request.path)
            assertFalse("El token nunca va en la URL", request.path!!.contains("fcm-token"))
            assertEquals(
                """{"token":"fcm-token","platform":"android","appVersion":"0.3.1"}""",
                request.body.readUtf8(),
            )
        }

    @Test
    fun registerClipsAppVersionToTheBackendLimit() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"deviceId":"d-1"}"""))

            repository.register("fcm-token", "0.3.1-debug-con-un-nombre-largo")

            assertTrue(
                server
                    .takeRequest()
                    .body
                    .readUtf8()
                    .contains(""""appVersion":"0.3.1-debug-con-un-n""""),
            )
        }

    @Test
    fun unregisterDeletesByDeviceId() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(204))

            val result = repository.unregister("d-1")

            assertEquals(AppResult.Success(Unit), result)
            val request = server.takeRequest()
            assertEquals("DELETE", request.method)
            assertEquals("/api/v1/devices/d-1", request.path)
        }

    @Test
    fun unauthorizedIsReported() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(401))

            val result = repository.register("fcm-token", "0.3.1")

            assertEquals(AppError.Unauthorized, (result as AppResult.Failure).error)
        }

    @Test
    fun missingEndpointIsNotFound() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(404))

            val result = repository.unregister("d-1")

            assertEquals(AppError.NotFound, (result as AppResult.Failure).error)
        }
}
