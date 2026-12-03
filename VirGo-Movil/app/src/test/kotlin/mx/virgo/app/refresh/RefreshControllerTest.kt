package mx.virgo.app.refresh

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.testing.sampleAuthSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class RefreshControllerTest {
    private val clock = Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneOffset.UTC)
    private val session = SessionRepository(FakeSessionTokenStore(), clock)

    @Test
    fun initialRequestSuppressesEntryAndTicksAtTenTwentyThirtySeconds() =
        runTest {
            val controller = RefreshController(backgroundScope, session)
            var reads = 0
            controller.launch { reads++ }
            runCurrent()
            val observation = backgroundScope.launch { controller.observe(true) { controller.launch { reads++ } } }
            runCurrent()
            assertEquals(1, reads)
            advanceTimeBy(9_999)
            runCurrent()
            assertEquals(1, reads)
            advanceTimeBy(1)
            runCurrent()
            assertEquals(2, reads)
            repeat(2) { index ->
                advanceTimeBy(10_000)
                runCurrent()
                assertEquals(index + 3, reads)
            }
            observation.cancel()
            runCurrent()
            advanceTimeBy(60_000)
            runCurrent()
            assertEquals(4, reads)
            backgroundScope.launch { controller.observe(true) { controller.launch { reads++ } } }
            runCurrent()
            assertEquals(5, reads)
            advanceTimeBy(10_000)
            runCurrent()
            assertEquals(6, reads)
        }

    @Test
    fun synchronousAdmissionDiscardsBusySignalsWithoutQueue() =
        runTest {
            val controller = RefreshController(backgroundScope, session)
            val response = CompletableDeferred<Unit>()
            var reads = 0
            controller.launch {
                reads++
                response.await()
                controller.ensureCurrent()
            }
            assertTrue(controller.isRefreshing.value)
            repeat(5) { assertNull(controller.launch { reads++ }) }
            runCurrent()
            response.complete(Unit)
            runCurrent()
            assertEquals(1, reads)
            assertFalse(controller.isRefreshing.value)
            advanceTimeBy(30_000)
            assertEquals(1, reads)
            assertNotNull(controller.launch { reads++ })
            runCurrent()
            assertEquals(2, reads)
        }

    @Test
    fun unconfinedCompletionDoesNotLeaveAdmissionBusy() =
        runTest {
            val scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
            val controller = RefreshController(scope, session)
            var reads = 0
            controller.launch { reads++ }
            assertEquals(1, reads)
            assertFalse(controller.isRefreshing.value)
            assertNotNull(controller.launch { reads++ })
            assertEquals(2, reads)
        }

    @Test
    fun oldNonCooperativeKeyCannotPublishOrClearNewSpinner() =
        runTest {
            val controller = RefreshController(backgroundScope, session)
            val oldResponse = CompletableDeferred<Unit>()
            var published = false
            controller.launch("old") {
                withContext(NonCancellable) {
                    oldResponse.await()
                    controller.ensureCurrent()
                    published = true
                }
            }
            runCurrent()
            val newJob = controller.launch("new") { awaitCancellation() }
            runCurrent()
            oldResponse.complete(Unit)
            runCurrent()
            assertFalse(published)
            assertTrue(controller.isRefreshing.value)
            assertTrue(requireNotNull(newJob).isActive)
            controller.stop()
            assertFalse(controller.isRefreshing.value)
        }

    @Test
    fun stopInvalidatesNonCooperativeResponseAndAllowsRestart() =
        runTest {
            val controller = RefreshController(backgroundScope, session)
            val response = CompletableDeferred<Unit>()
            var published = false
            controller.launch {
                withContext(NonCancellable) {
                    response.await()
                    controller.ensureCurrent()
                    published = true
                }
            }
            runCurrent()
            controller.stop()
            assertFalse(controller.isRefreshing.value)
            response.complete(Unit)
            runCurrent()
            assertFalse(published)
            assertNotNull(controller.launch {})
            runCurrent()
            assertFalse(controller.isRefreshing.value)
        }

    @Test
    fun stoppingInitialLoadBeforeFirstObservationRestoresNonPeriodicEntryRefresh() =
        runTest {
            val signals = MutableSharedFlow<Unit>()
            val controller = RefreshController(backgroundScope, session, RefreshTrigger { signals })
            val initial = controller.launch { awaitCancellation() }
            runCurrent()
            assertTrue(controller.isRefreshing.value)
            controller.stop()
            runCurrent()
            assertTrue(requireNotNull(initial).isCancelled)
            assertFalse(controller.isRefreshing.value)
            var reads = 0
            backgroundScope.launch {
                controller.observe(false) {
                    controller.launch { reads++ }
                }
            }
            runCurrent()
            assertEquals(1, reads)
            assertFalse(controller.isRefreshing.value)
            assertEquals(0, signals.subscriptionCount.value)
            advanceTimeBy(30_000)
            runCurrent()
            assertEquals(1, reads)
        }

    @Test
    fun failureAndCancellationReleaseAdmission() =
        runTest {
            val errors = mutableListOf<Throwable>()
            val job = SupervisorJob()
            val handler = CoroutineExceptionHandler { _, error -> errors += error }
            val scope = CoroutineScope(coroutineContext + job + handler)
            val controller = RefreshController(scope, session)
            controller.launch { error("Simulated read failure") }
            runCurrent()
            assertEquals(1, errors.size)
            assertFalse(controller.isRefreshing.value)
            val pending = controller.launch { awaitCancellation() }
            runCurrent()
            requireNotNull(pending).cancel()
            runCurrent()
            assertFalse(controller.isRefreshing.value)
            assertNotNull(controller.launch {})
            runCurrent()
            scope.cancel()
        }

    @Test
    fun fakeTriggerUsesSameContractAndNonPeriodicDoesNotCollect() =
        runTest {
            val events = MutableSharedFlow<Unit>()
            val controller = RefreshController(backgroundScope, session, RefreshTrigger { events })
            var reads = 0
            val first = backgroundScope.launch { controller.observe(false) { reads++ } }
            runCurrent()
            events.emit(Unit)
            advanceTimeBy(30_000)
            runCurrent()
            assertEquals(1, reads)
            first.cancel()
            runCurrent()
            backgroundScope.launch { controller.observe(true) { reads++ } }
            runCurrent()
            assertEquals(2, reads)
            events.emit(Unit)
            runCurrent()
            assertEquals(3, reads)
        }

    @Test
    fun logoutCancelsRequestsAndObservationAndRejectsNewReads() =
        runTest {
            session.establish(sampleAuthSession())
            val controller = RefreshController(backgroundScope, session)
            val response = CompletableDeferred<Unit>()
            var published = false
            val observer = backgroundScope.launch { controller.observe(true) {} }
            controller.launch {
                withContext(NonCancellable) {
                    response.await()
                    controller.ensureCurrent()
                    published = true
                }
            }
            runCurrent()
            session.logout()
            runCurrent()
            assertTrue(observer.isCancelled)
            assertFalse(controller.isRefreshing.value)
            assertNull(controller.launch { published = true })
            response.complete(Unit)
            runCurrent()
            assertFalse(published)
        }

    @Test
    fun sameAccountMetadataDoesNotCancelButAccountAndRoleChangesDo() =
        runTest {
            val auth = sampleAuthSession()
            session.establish(auth)
            val controller = RefreshController(backgroundScope, session)
            val original = controller.launch { awaitCancellation() }
            runCurrent()
            session.establish(auth.copy(user = auth.user.copy(name = "Updated")))
            runCurrent()
            assertTrue(requireNotNull(original).isActive)
            session.establish(auth.copy(user = auth.user.copy(id = "another-account")))
            runCurrent()
            assertTrue(original.isCancelled)
            val next = controller.launch { awaitCancellation() }
            runCurrent()
            session.establish(auth.copy(user = auth.user.copy(id = "another-account", role = "owner")))
            runCurrent()
            assertTrue(requireNotNull(next).isCancelled)
        }
}
