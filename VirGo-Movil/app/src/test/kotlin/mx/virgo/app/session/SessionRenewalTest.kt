package mx.virgo.app.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AuthSession
import mx.virgo.core.domain.SessionRefreshRepository
import mx.virgo.core.testing.sampleAuthSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** `058`: renovación con el refresh token. */
class SessionRenewalTest {
    private var now = Instant.parse("2026-11-23T00:00:00Z")
    private val clock =
        object : Clock() {
            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId): Clock = this

            override fun instant(): Instant = now
        }
    private val store = FakeSessionTokenStore()
    private val calls = mutableListOf<String>()
    private var answer: AppResult<AuthSession> = AppResult.Success(renewedAuth())
    private var gate: CompletableDeferred<Unit>? = null
    private val refresher =
        SessionRefreshRepository { token ->
            calls += token
            gate?.await()
            answer
        }

    private fun repository() = SessionRepository(store, clock, refresher)

    private fun passMinutes(minutes: Long) {
        now = now.plusSeconds(minutes * SECONDS_PER_MINUTE)
    }

    @Test
    fun loginKeepsTheRefreshTokenEncryptedWithTheSession() =
        runTest {
            repository().establish(sampleAuthSession())
            val stored = requireNotNull(store.stored.value)
            assertEquals("sample-refresh-token", stored.refreshToken)
            assertEquals(Instant.parse("2026-12-03T18:00:00Z").toEpochMilli(), stored.refreshExpiresAtMillis)
        }

    @Test
    fun unauthorizedRequestRenewsAndRotatesTheRefreshToken() =
        runTest {
            val session = repository()
            session.establish(sampleAuthSession())

            assertEquals("renewed-access", session.renew("sample-access-token"))

            assertEquals(listOf("sample-refresh-token"), calls)
            assertEquals("renewed-refresh", store.stored.value?.refreshToken)
            assertTrue(session.state.value.session != null)
        }

    @Test
    fun concurrentRenewalsCallTheServerOnlyOnce() =
        runTest {
            val session = repository()
            session.establish(sampleAuthSession())
            gate = CompletableDeferred()
            val tokens = List(3) { async { session.renew("sample-access-token") } }
            gate?.complete(Unit)

            assertEquals(List(3) { "renewed-access" }, tokens.awaitAll())
            assertEquals(1, calls.size)
        }

    @Test
    fun rejectedRefreshEndsTheSessionWithTheExpiredNotice() =
        runTest {
            val session = repository()
            session.establish(sampleAuthSession())
            answer = AppResult.Failure(AppError.Unauthorized)

            assertNull(session.renew("sample-access-token"))

            assertNull(session.state.value.session)
            assertEquals(SessionEndReason.EXPIRED, session.state.value.endReason)
            assertNull(store.stored.value)
        }

    @Test
    fun withoutNetworkTheSessionIsKept() =
        runTest {
            val session = repository()
            session.establish(sampleAuthSession())
            answer = AppResult.Failure(AppError.Network)

            assertNull(session.renew("sample-access-token"))

            assertTrue(session.state.value.session != null)
            assertEquals("sample-refresh-token", store.stored.value?.refreshToken)
        }

    @Test
    fun rateLimitedRenewalKeepsTheSessionLikeNoNetwork() =
        runTest {
            val session = repository()
            session.establish(sampleAuthSession())
            answer = AppResult.Failure(AppError.RateLimited)

            assertNull(session.renew("sample-access-token"))
            assertEquals(Renewal.OFFLINE, session.renewAhead())
            assertTrue(session.state.value.session != null)
        }

    @Test
    fun openingTheAppTheNextDayRenewsBeforeShowingTheSession() =
        runTest {
            repository().establish(sampleAuthSession())
            passMinutes(MINUTES_PER_DAY)

            val reopened = repository()
            reopened.refresh()

            assertEquals(listOf("sample-refresh-token"), calls)
            assertEquals(
                sampleAuthSession().user.id,
                reopened.state.value.session
                    ?.accountId,
            )
            assertFalse(reopened.state.value.loading)
        }

    @Test
    fun openingWithoutNetworkKeepsTheSessionUntilItCanRenew() =
        runTest {
            repository().establish(sampleAuthSession())
            passMinutes(MINUTES_PER_DAY)
            answer = AppResult.Failure(AppError.Timeout)

            val reopened = repository()
            reopened.refresh()

            assertTrue(reopened.state.value.session != null)
            assertTrue(store.stored.value != null)
        }

    @Test
    fun sessionsWithoutRefreshTokenStillExpire() =
        runTest {
            val session = repository()
            session.establish(sampleAuthSession().copy(refreshToken = ""))
            passMinutes(MINUTES_PER_DAY)

            val reopened = repository()
            reopened.refresh()

            assertTrue(calls.isEmpty())
            assertNull(reopened.state.value.session)
        }

    @Test
    fun backendWithoutTheEndpointBehavesAsBefore() =
        runTest {
            val session = repository()
            session.establish(sampleAuthSession())
            answer = AppResult.Failure(AppError.NotFound)

            assertEquals(Renewal.UNAVAILABLE, session.renewAhead())
            passMinutes(ACCESS_MINUTES)
            session.expire()

            assertEquals(SessionEndReason.EXPIRED, session.state.value.endReason)
        }

    @Test
    fun renewalAheadOfExpiryMovesTheDeadline() =
        runTest {
            val session = repository()
            session.establish(sampleAuthSession())
            val before = session.expiration.value
            passMinutes(ACCESS_MINUTES - 1)

            assertEquals(Renewal.RENEWED, session.renewAhead())
            assertTrue(session.expiration.value > before)
        }

    @Test
    fun alreadyRenewedTokenIsReusedWithoutCallingTheServer() =
        runTest {
            val session = repository()
            session.establish(sampleAuthSession())
            session.renew("sample-access-token")

            assertEquals("renewed-access", session.renew("sample-access-token"))
            assertEquals(1, calls.size)
        }

    private fun renewedAuth(): AuthSession =
        sampleAuthSession().copy(
            accessToken = "renewed-access",
            refreshToken = "renewed-refresh",
            refreshTokenExpiresAt = "2026-12-23T00:00:00Z",
        )
}

private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_DAY = 1_440L
private const val ACCESS_MINUTES = 15L
