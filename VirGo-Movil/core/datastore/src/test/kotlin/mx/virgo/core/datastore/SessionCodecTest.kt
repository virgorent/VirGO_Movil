package mx.virgo.core.datastore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SessionCodecTest {
    private val issued = 1_000_000L
    private val session =
        StoredSession(
            accessToken = "test-access",
            account = StoredAccount("account", "Sample", "sample@example.test", "owner"),
            issuedAtMillis = issued,
            expiresAtMillis = issued + StoredSession.MAX_ACCESS_LIFETIME_MILLIS,
        )

    @Test
    fun roundTripPreservesTokenMetadataAndExpiryAsOneRecord() {
        assertEquals(session, SessionCodec.decode(SessionCodec.encode(session)))
    }

    @Test
    fun refreshTokenSurvivesTheRoundTrip() {
        val renewable = session.copy(refreshToken = "refresh-1", refreshExpiresAtMillis = issued + DAY_MILLIS)
        assertEquals(renewable, SessionCodec.decode(SessionCodec.encode(renewable)))
    }

    @Test
    fun versionOneRecordsAreStillReadWithoutRefreshToken() {
        val bytes = java.io.ByteArrayOutputStream()
        java.io.DataOutputStream(bytes).use { output ->
            output.writeInt(1)
            output.writeUTF(session.accessToken)
            output.writeUTF(session.account.accountId)
            output.writeUTF(session.account.name)
            output.writeUTF(session.account.email)
            output.writeUTF(session.account.role)
            output.writeLong(session.issuedAtMillis)
            output.writeLong(session.expiresAtMillis)
        }
        val decoded = SessionCodec.decode(bytes.toByteArray())
        assertEquals(session, decoded)
        assertFalse(decoded.canRenewAt(issued))
    }

    @Test
    fun renewableAfterAccessExpiresOnlyWhileRefreshIsValid() {
        val renewable = session.copy(refreshToken = "refresh-1", refreshExpiresAtMillis = issued + DAY_MILLIS)
        val afterAccess = session.expiresAtMillis + 1
        assertFalse(renewable.isValidAt(afterAccess))
        assertTrue(renewable.canRenewAt(afterAccess))
        assertFalse(renewable.canRenewAt(issued + DAY_MILLIS))
        assertFalse(renewable.copy(refreshToken = " ").canRenewAt(afterAccess))
    }

    @Test(expected = IOException::class)
    fun truncatedRecordIsRejected() {
        val encoded = SessionCodec.encode(session)
        SessionCodec.decode(encoded.copyOf(encoded.size - 1))
    }

    @Test(expected = IOException::class)
    fun trailingDataIsRejected() {
        SessionCodec.decode(SessionCodec.encode(session) + byteArrayOf(1))
    }

    @Test
    fun expiresAtBoundaryAndRejectsClockRollback() {
        assertTrue(session.isValidAt(issued))
        assertFalse(session.isValidAt(issued - 1))
        assertFalse(session.isValidAt(session.expiresAtMillis))
    }

    @Test
    fun rejectsInvalidLifetimeAndUnknownRole() {
        assertFalse(session.copy(expiresAtMillis = Long.MAX_VALUE).isValidAt(issued))
        assertFalse(session.copy(expiresAtMillis = issued).isValidAt(issued))
        assertFalse(session.copy(account = session.account.copy(role = "admin")).isValidAt(issued))
    }

    @Test
    fun sessionStringRepresentationDoesNotExposeCredentialsOrIdentity() {
        assertFalse(session.toString().contains(session.accessToken))
        assertFalse(session.toString().contains(session.account.email))
        assertFalse(session.account.toString().contains(session.account.accountId))
    }
}

private const val DAY_MILLIS = 86_400_000L
