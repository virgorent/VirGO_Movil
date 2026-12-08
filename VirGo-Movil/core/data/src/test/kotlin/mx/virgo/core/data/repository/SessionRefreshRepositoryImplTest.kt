package mx.virgo.core.data.repository

import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.network.createRefreshApi
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** `058`: contrato propuesto de `POST /api/v1/auth/refresh` (backend `013`). */
class SessionRefreshRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: SessionRefreshRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = SessionRefreshRepositoryImpl(createRefreshApi(server.url("/").toString(), isDebug = false))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun renewedSessionHasTheSameShapeAsLogin() =
        runTest {
            server.enqueue(MockResponse().setBody(REFRESH_BODY))

            val session = (repository.refresh("r1") as AppResult.Success).value

            assertEquals("new-access", session.accessToken)
            assertEquals("r2", session.refreshToken)
            assertEquals("owner", session.user.role)
            assertEquals("POST", server.takeRequest().method)
        }

    @Test
    fun statusCodesMapToRenewalOutcomes() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(401))
            assertEquals(AppResult.Failure(AppError.Unauthorized), repository.refresh("r1"))
            server.enqueue(MockResponse().setResponseCode(404))
            assertEquals(AppResult.Failure(AppError.NotFound), repository.refresh("r1"))
            server.enqueue(MockResponse().setResponseCode(501))
            assertEquals(AppResult.Failure(AppError.NotFound), repository.refresh("r1"))
            server.enqueue(MockResponse().setResponseCode(429))
            assertEquals(AppResult.Failure(AppError.RateLimited), repository.refresh("r1"))
        }
}

private const val REFRESH_BODY =
    """{"accessToken":"new-access","tokenType":"Bearer","expiresIn":900,"refreshToken":"r2",""" +
        """"refreshTokenExpiresAt":"2026-12-31T00:00:00Z",""" +
        """"user":{"id":"u-1","name":"Ana","email":"ana@mail.com","role":"owner"}}"""
