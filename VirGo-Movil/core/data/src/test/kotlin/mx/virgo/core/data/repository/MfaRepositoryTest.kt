package mx.virgo.core.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.common.AuthTokenProvider
import mx.virgo.core.domain.LoginOutcome
import mx.virgo.core.network.createAuthApi
import mx.virgo.core.network.createOkHttpClient
import mx.virgo.core.network.createUsersApi
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** `066`: login con y sin MFA, verificar, reenviar y los ajustes de Perfil contra el contrato del backend `113`. */
class MfaRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var auth: AuthRepositoryImpl
    private lateinit var settings: MfaSettingsRepositoryImpl
    private lateinit var account: AccountRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val tokens =
            object : AuthTokenProvider {
                override val token: Flow<String?> = flowOf("token-de-sesion")
            }
        val client = createOkHttpClient(tokens, isDebug = false)
        val baseUrl = server.url("/").toString()
        auth = AuthRepositoryImpl(createAuthApi(baseUrl))
        settings = MfaSettingsRepositoryImpl(createUsersApi(baseUrl, client))
        account = AccountRepositoryImpl(createUsersApi(baseUrl, client), createAuthApi(baseUrl, client))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun loginWithoutMfaFieldStillAuthenticates() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(200).setBody(SESSION_BODY))

            val outcome = (auth.signIn("ana@ejemplo.mx", "secret12") as AppResult.Success).value

            val session = (outcome as LoginOutcome.Authenticated).session
            assertEquals("access-1", session.accessToken)
            assertEquals("ana@ejemplo.mx", session.user.email)
        }

    @Test
    fun loginWithMfaReturnsTheChallengeAndNoSession() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(200).setBody(CHALLENGE_BODY))

            val outcome = (auth.signIn("ana@ejemplo.mx", "secret12") as AppResult.Success).value

            val challenge = outcome as LoginOutcome.MfaChallenge
            assertEquals(CHALLENGE_TOKEN, challenge.token)
            assertEquals(600L, challenge.expiresInSeconds)
            assertFalse("el reto no debe salir en logs", challenge.toString().contains(CHALLENGE_TOKEN))
        }

    @Test
    fun plainLoginRefusesAChallenge() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(200).setBody(CHALLENGE_BODY))

            val result = auth.login("ana@ejemplo.mx", "secret12")

            assertEquals(AppError.Unauthorized, (result as AppResult.Failure).error)
        }

    @Test
    fun verifySendsTokenAndCodeAndReturnsTheSession() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(200).setBody(SESSION_BODY))

            val session = (auth.verifyMfa(CHALLENGE_TOKEN, "123456") as AppResult.Success).value

            assertEquals("refresh-1", session.refreshToken)
            val request = server.takeRequest()
            assertEquals("/api/v1/auth/mfa/verify", request.path)
            assertEquals("POST", request.method)
            val body = request.body.readUtf8()
            assertTrue(body.contains(CHALLENGE_TOKEN))
            assertTrue(body.contains("123456"))
            assertNull("verify es anónimo", request.getHeader("Authorization"))
        }

    @Test
    fun verifyMapsWrongCodeExpiredChallengeAndTooManyAttempts() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(400).setBody(CODE_400))
            server.enqueue(MockResponse().setResponseCode(401))
            server.enqueue(MockResponse().setResponseCode(429).setBody(ATTEMPTS_429))

            val wrong = (auth.verifyMfa(CHALLENGE_TOKEN, "000000") as AppResult.Failure).error
            val expired = (auth.verifyMfa(CHALLENGE_TOKEN, "000000") as AppResult.Failure).error
            val locked = (auth.verifyMfa(CHALLENGE_TOKEN, "000000") as AppResult.Failure).error

            assertEquals(listOf("El código no es válido."), (wrong as AppError.Validation).fields["code"])
            assertEquals(AppError.Unauthorized, expired)
            assertEquals(AppError.RateLimited, locked)
        }

    @Test
    fun resendAcceptsAndRateLimits() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(202))
            server.enqueue(MockResponse().setResponseCode(429).addHeader("Retry-After", "60"))

            assertEquals(AppResult.Success(Unit), auth.resendMfa(CHALLENGE_TOKEN))
            assertEquals(AppError.RateLimited, (auth.resendMfa(CHALLENGE_TOKEN) as AppResult.Failure).error)
            val request = server.takeRequest()
            assertEquals("/api/v1/auth/mfa/resend", request.path)
            assertTrue(request.body.readUtf8().contains(CHALLENGE_TOKEN))
        }

    @Test
    fun settingsEnableConfirmAndDisableUseTheSession() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(202))
            server.enqueue(MockResponse().setResponseCode(204))
            server.enqueue(MockResponse().setResponseCode(204))

            assertEquals(AppResult.Success(Unit), settings.enable())
            assertEquals(AppResult.Success(Unit), settings.confirm("654321"))
            assertEquals(AppResult.Success(Unit), settings.disable("secret12"))

            val enable = server.takeRequest()
            assertEquals("/api/v1/users/me/mfa/enable", enable.path)
            assertEquals("Bearer token-de-sesion", enable.getHeader("Authorization"))
            val confirm = server.takeRequest()
            assertEquals("/api/v1/users/me/mfa/confirm", confirm.path)
            assertTrue(confirm.body.readUtf8().contains("654321"))
            val disable = server.takeRequest()
            assertEquals("/api/v1/users/me/mfa/disable", disable.path)
            assertTrue(disable.body.readUtf8().contains("secret12"))
        }

    @Test
    fun settingsMapWrongCodeWrongPasswordAndLimits() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(429))
            server.enqueue(MockResponse().setResponseCode(400).setBody(CODE_400))
            server.enqueue(MockResponse().setResponseCode(400).setBody(PASSWORD_400))

            assertEquals(AppError.RateLimited, (settings.enable() as AppResult.Failure).error)
            val code = (settings.confirm("000000") as AppResult.Failure).error as AppError.Validation
            val password = (settings.disable("mala1234") as AppResult.Failure).error as AppError.Validation
            assertTrue("code" in code.fields)
            assertTrue("password" in password.fields)
        }

    @Test
    fun profileCarriesMfaEnabledOnlyWhenTheBackendSendsIt() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(200).setBody(PROFILE_WITH_MFA))
            server.enqueue(MockResponse().setResponseCode(200).setBody(PROFILE_WITHOUT_MFA))

            assertEquals(true, (account.getProfile() as AppResult.Success).value.mfaEnabled)
            assertNull((account.getProfile() as AppResult.Success).value.mfaEnabled)
        }

    private companion object {
        const val CHALLENGE_TOKEN = "Zm9vYmFyYmF6cXV4Zm9vYmFyYmF6cXV4Zm9vYmFyYmF6"
        const val SESSION_BODY =
            """{"mfaRequired":false,"accessToken":"access-1","tokenType":"Bearer","expiresIn":900,""" +
                """"refreshToken":"refresh-1","refreshTokenExpiresAt":"2026-12-24T18:00:00Z",""" +
                """"user":{"id":"u-1","name":"Ana Lopez","email":"ana@ejemplo.mx","role":"client"}}"""
        const val CHALLENGE_BODY =
            """{"mfaRequired":true,"mfaToken":"$CHALLENGE_TOKEN","expiresInSeconds":600}"""
        const val CODE_400 =
            """{"title":"Datos inválidos","status":400,"errors":{"code":["El código no es válido."]}}"""
        const val PASSWORD_400 =
            """{"title":"Datos inválidos","status":400,"errors":{"password":["La contraseña no es correcta."]}}"""
        const val ATTEMPTS_429 = """{"title":"Demasiados intentos. Inicia sesión de nuevo.","status":429}"""
        const val PROFILE_WITH_MFA =
            """{"id":"u-1","name":"Ana","email":"ana@ejemplo.mx","role":"client","isVerified":true,"mfaEnabled":true}"""
        const val PROFILE_WITHOUT_MFA =
            """{"id":"u-1","name":"Ana","email":"ana@ejemplo.mx","role":"client","isVerified":true}"""
    }
}
