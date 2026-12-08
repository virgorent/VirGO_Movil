package mx.virgo.core.network

import mx.virgo.core.common.SessionRenewer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** `058` RF-04: un 401 renueva una vez y repite la petición con el token nuevo. */
class SessionAuthenticatorTest {
    private lateinit var server: MockWebServer
    private val renewed = mutableListOf<String?>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client(fresh: String?): OkHttpClient =
        createOkHttpClient(FakeAuthTokenProvider("old-token"), isDebug = false) {
            SessionRenewer { stale ->
                renewed += stale
                fresh
            }
        }

    private fun call(
        client: OkHttpClient,
        path: String = "/api/v1/venues/mine",
    ): Int =
        client
            .newCall(Request.Builder().url(server.url(path)).build())
            .execute()
            .use { it.code }

    @Test
    fun unauthorizedIsRetriedOnceWithTheRenewedToken() {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setBody("{}"))

        assertEquals(200, call(client("new-token")))

        assertEquals("Bearer old-token", server.takeRequest().getHeader("Authorization"))
        assertEquals("Bearer new-token", server.takeRequest().getHeader("Authorization"))
        assertEquals(listOf<String?>("old-token"), renewed)
    }

    @Test
    fun withoutRenewalTheUnauthorizedReachesTheScreen() {
        server.enqueue(MockResponse().setResponseCode(401))

        assertEquals(401, call(client(null)))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun aSecondUnauthorizedIsNotRetriedAgain() {
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setResponseCode(401))

        assertEquals(401, call(client("new-token")))
        assertEquals(2, server.requestCount)
        assertEquals(1, renewed.size)
    }

    @Test
    fun logoutIsNeverRenewed() {
        server.enqueue(MockResponse().setResponseCode(401))

        assertEquals(401, call(client("new-token"), "/api/v1/auth/logout"))
        assertEquals(emptyList<String?>(), renewed)
    }

    @Test
    fun refreshApiSendsNoAccessToken() {
        server.enqueue(
            MockResponse().setBody(
                """{"accessToken":"a","tokenType":"Bearer","expiresIn":900,"refreshToken":"r2",""" +
                    """"refreshTokenExpiresAt":"2026-12-31T00:00:00Z",""" +
                    """"user":{"id":"u","name":"Ana","email":"ana@mail.com","role":"client"}}""",
            ),
        )
        kotlinx.coroutines.runBlocking {
            createRefreshApi(server.url("/").toString(), isDebug = false)
                .refresh(
                    mx.virgo.core.network.dto
                        .RefreshRequestDto("r1"),
                )
        }
        val request = server.takeRequest()
        assertEquals("/api/v1/auth/refresh", request.path)
        assertEquals(null, request.getHeader("Authorization"))
        assertEquals("""{"refreshToken":"r1"}""", request.body.readUtf8())
    }
}
