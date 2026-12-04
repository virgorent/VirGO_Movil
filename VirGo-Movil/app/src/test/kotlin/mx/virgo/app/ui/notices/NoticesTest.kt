package mx.virgo.app.ui.notices

import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.workspace.DemoRole
import mx.virgo.app.workspace.noticeRoute
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.Notice
import mx.virgo.core.domain.NoticesRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** `046`: avisos, leídos y enlaces por rol. */
class NoticesTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeRepo : NoticesRepository {
        var result: AppResult<List<Notice>> = AppResult.Success(emptyList())
        val read = mutableListOf<String>()
        var allRead = 0

        override suspend fun getNotices(): AppResult<List<Notice>> = result

        override suspend fun markRead(id: String): AppResult<Unit> {
            read += id
            return AppResult.Success(Unit)
        }

        override suspend fun markAllRead(): AppResult<Unit> {
            allRead++
            return AppResult.Success(Unit)
        }
    }

    private val repo = FakeRepo()
    private val session =
        SessionRepository(FakeSessionTokenStore(), Clock.fixed(Instant.parse("2026-12-02T00:00:00Z"), ZoneOffset.UTC))

    private fun notice(
        id: String,
        read: Boolean = false,
        at: String = "2026-12-01T10:00:00Z",
    ) = Notice(id, "quote", "Aviso $id", null, read, at, "/quotes/q-$id")

    @Test
    fun newestFirstAndUnreadCount() {
        repo.result =
            AppResult.Success(listOf(notice("a", at = "2026-11-01T00:00:00Z"), notice("b", read = true), notice("c")))
        val vm = NoticesViewModel(repo, session)
        assertEquals(NoticesStatus.READY, vm.state.value.status)
        assertEquals(
            "b",
            vm.state.value.notices
                .first()
                .id,
        )
        assertEquals(2, vm.state.value.unread)
    }

    @Test
    fun openingMarksReadOnce() {
        repo.result = AppResult.Success(listOf(notice("a")))
        val vm = NoticesViewModel(repo, session)
        vm.open(
            vm.state.value.notices
                .single(),
        )
        vm.open(
            vm.state.value.notices
                .single(),
        )
        assertEquals(listOf("a"), repo.read)
        assertEquals(0, vm.state.value.unread)
    }

    @Test
    fun markAllReadCallsServerOnce() {
        repo.result = AppResult.Success(listOf(notice("a"), notice("b")))
        val vm = NoticesViewModel(repo, session)
        vm.markAllRead()
        vm.markAllRead()
        assertEquals(1, repo.allRead)
        assertTrue(
            vm.state.value.notices
                .all { it.isRead },
        )
    }

    @Test
    fun missingEndpointIsUnavailable() {
        repo.result = AppResult.Failure(AppError.NotFound)
        assertEquals(NoticesStatus.UNAVAILABLE, NoticesViewModel(repo, session).state.value.status)
    }

    @Test
    fun networkErrorIsFailed() {
        repo.result = AppResult.Failure(AppError.Network)
        assertEquals(NoticesStatus.FAILED, NoticesViewModel(repo, session).state.value.status)
    }

    @Test
    fun linksOpenTheRoleScreen() {
        assertEquals("quotes", noticeRoute(DemoRole.CLIENT, "/quotes/q-1"))
        assertEquals("ownerRequests", noticeRoute(DemoRole.OWNER, "/quotes/q-1"))
        assertEquals("providerRequests", noticeRoute(DemoRole.PROVIDER, "/quotes/q-1"))
        assertEquals("messages", noticeRoute(DemoRole.CLIENT, "/conversations/c-1?x=1"))
        assertNull(noticeRoute(DemoRole.CLIENT, "/unknown/1"))
    }

    @Test
    fun dateIsReadableOrHidden() {
        assertTrue(noticeDate("2026-12-01T10:00:00Z")!!.contains("2026"))
        assertNull(noticeDate("ayer"))
    }
}
