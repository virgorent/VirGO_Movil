package mx.virgo.core.data.repository

import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.network.createAuthApi
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** `045`: `POST /auth/email/verify` y `POST /auth/email/verify/request`. */
class EmailVerificationRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: EmailVerificationRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = EmailVerificationRepositoryImpl(createAuthApi(server.url("/").toString()))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun verifySendsEmailAndCode() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(204))

            val result = repository.verify(" ana@mail.com ", "123456")

            assertTrue(result is AppResult.Success)
            val request = server.takeRequest()
            assertEquals("/api/v1/auth/email/verify", request.path)
            val body = request.body.readUtf8()
            assertTrue(body.contains("\"email\":\"ana@mail.com\""))
            assertTrue(body.contains("\"code\":\"123456\""))
        }

    @Test
    fun wrongCodeIsValidation() =
        runTest {
            server.enqueue(
                MockResponse().setResponseCode(400).setBody(
                    """{"title":"Bad Request","status":400,"errors":{"code":["Código inválido"]}}""",
                ),
            )

            val result = repository.verify("ana@mail.com", "000000")

            assertTrue((result as AppResult.Failure).error is AppError.Validation)
        }

    @Test
    fun missingResendEndpointIsNotFound() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(501))

            val result = repository.requestCode("ana@mail.com")

            assertEquals(AppError.NotFound, (result as AppResult.Failure).error)
            assertEquals("/api/v1/auth/email/verify/request", server.takeRequest().path)
        }
}
