package mx.virgo.app.refresh

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collect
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
            assertTrue(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
            repeat(5) { assertNull(controller.launch { reads++ }) }
            runCurrent()
            response.complete(Unit)
            runCurrent()
            assertEquals(1, reads)
            assertFalse(controller.isRequestInFlight.value)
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
            assertFalse(controller.isRequestInFlight.value)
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
            var newJob: Job? = null
            controller.manualRefresh {
                newJob = controller.launch("new") { awaitCancellation() }
            }
            runCurrent()
            oldResponse.complete(Unit)
            runCurrent()
            assertFalse(published)
            assertTrue(controller.isRefreshing.value)
            assertTrue(controller.isRequestInFlight.value)
            assertTrue(requireNotNull(newJob).isActive)
            controller.stop()
            assertFalse(controller.isRequestInFlight.value)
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
            assertFalse(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
            response.complete(Unit)
            runCurrent()
            assertFalse(published)
            assertNotNull(controller.launch {})
            runCurrent()
            assertFalse(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
        }

    @Test
    fun stoppingInitialLoadBeforeFirstObservationRestoresNonPeriodicEntryRefresh() =
        runTest {
            val signals = MutableSharedFlow<Unit>()
            val controller = RefreshController(backgroundScope, session, RefreshTrigger { signals })
            val initial = controller.launch { awaitCancellation() }
            runCurrent()
            assertTrue(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
            controller.stop()
            runCurrent()
            assertTrue(requireNotNull(initial).isCancelled)
            assertFalse(controller.isRequestInFlight.value)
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
            val failure = CompletableDeferred<Unit>()
            controller.manualRefresh {
                controller.launch {
                    failure.await()
                    error("Simulated read failure")
                }
            }
            runCurrent()
            assertTrue(controller.isRequestInFlight.value)
            assertTrue(controller.isRefreshing.value)
            failure.complete(Unit)
            runCurrent()
            assertEquals(1, errors.size)
            assertFalse(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
            var pending: Job? = null
            controller.manualRefresh {
                pending = controller.launch { awaitCancellation() }
            }
            assertTrue(controller.isRefreshing.value)
            runCurrent()
            requireNotNull(pending).cancel()
            runCurrent()
            assertFalse(controller.isRequestInFlight.value)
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
    fun periodicSuspendedReadNeverEmitsManualIndicator() =
        runTest {
            val controller = RefreshController(backgroundScope, session)
            val indicators = mutableListOf<Boolean>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                controller.isRefreshing.collect { indicators += it }
            }
            controller.launch {}
            runCurrent()
            val response = CompletableDeferred<Unit>()
            var reads = 0
            backgroundScope.launch {
                controller.observe(true) {
                    controller.launch {
                        reads++
                        response.await()
                        controller.ensureCurrent()
                    }
                }
            }
            runCurrent()
            assertEquals(0, reads)
            advanceTimeBy(10_000)
            runCurrent()
            assertEquals(1, reads)
            assertTrue(controller.isRequestInFlight.value)
            advanceTimeBy(20_000)
            runCurrent()
            assertEquals(1, reads)
            assertEquals(listOf(false), indicators)
            response.complete(Unit)
            runCurrent()
            assertFalse(controller.isRequestInFlight.value)
            assertEquals(listOf(false), indicators)
        }

    @Test
    fun returningSuspendedReadNeverEmitsManualIndicator() =
        runTest {
            val controller = RefreshController(backgroundScope, session)
            val indicators = mutableListOf<Boolean>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                controller.isRefreshing.collect { indicators += it }
            }
            controller.launch {}
            runCurrent()
            val first = backgroundScope.launch { controller.observe(false) {} }
            runCurrent()
            first.cancel()
            runCurrent()
            val response = CompletableDeferred<Unit>()
            backgroundScope.launch {
                controller.observe(false) {
                    controller.launch {
                        response.await()
                        controller.ensureCurrent()
                    }
                }
            }
            runCurrent()
            assertTrue(controller.isRequestInFlight.value)
            assertEquals(listOf(false), indicators)
            response.complete(Unit)
            runCurrent()
            assertFalse(controller.isRequestInFlight.value)
            assertEquals(listOf(false), indicators)
        }

    @Test
    fun manualReusesAutomaticReadAndAutomaticSignalDoesNotHideIndicator() =
        runTest {
            val controller = RefreshController(backgroundScope, session)
            val response = CompletableDeferred<Unit>()
            var reads = 0
            controller.launch("list") {
                reads++
                response.await()
                controller.ensureCurrent()
            }
            runCurrent()
            assertFalse(controller.isRefreshing.value)
            controller.manualRefresh {
                assertNull(controller.launch("list") { reads++ })
            }
            assertTrue(controller.isRefreshing.value)
            assertNull(controller.launch("list") { reads++ })
            assertTrue(controller.isRefreshing.value)
            assertTrue(controller.isRequestInFlight.value)
            response.complete(Unit)
            runCurrent()
            assertEquals(1, reads)
            assertFalse(controller.isRefreshing.value)
            assertFalse(controller.isRequestInFlight.value)
            runCurrent()
            assertEquals(1, reads)
        }

    @Test
    fun manualSuccessDoesNotMarkNextPeriodicRead() =
        runTest {
            val events = MutableSharedFlow<Unit>()
            val controller = RefreshController(backgroundScope, session, RefreshTrigger { events })
            val response = CompletableDeferred<Unit>()
            controller.manualRefresh {
                controller.launch { response.await() }
            }
            assertTrue(controller.isRefreshing.value)
            backgroundScope.launch {
                controller.observe(true) {
                    controller.launch { awaitCancellation() }
                }
            }
            runCurrent()
            response.complete(Unit)
            runCurrent()
            assertFalse(controller.isRefreshing.value)
            events.emit(Unit)
            runCurrent()
            assertTrue(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
            controller.stop()
            assertFalse(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
        }

    @Test
    fun manualOriginIsConsumedBeforeRequestBlockAndRestoredAfterThrowingCallback() =
        runTest {
            val scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
            val controller = RefreshController(scope, session)
            controller.manualRefresh {
                controller.launch("manual") {
                    controller.launch("other") { awaitCancellation() }
                }
            }
            assertTrue(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
            controller.stop()
            val failure = runCatching { controller.manualRefresh { error("Callback failure") } }
            assertTrue(failure.isFailure)
            controller.launch { awaitCancellation() }
            assertTrue(controller.isRequestInFlight.value)
            assertFalse(controller.isRefreshing.value)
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
            assertFalse(controller.isRequestInFlight.value)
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
