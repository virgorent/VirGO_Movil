package mx.virgo.app.ui.events

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.ClientEvent
import mx.virgo.core.domain.EventGuest
import mx.virgo.core.domain.EventPlanningRepository
import mx.virgo.core.domain.EventTask
import mx.virgo.core.domain.EventsRepository
import mx.virgo.core.testing.FakeEventPlanningRepository
import mx.virgo.core.testing.FakeEventsRepository
import mx.virgo.core.testing.MainDispatcherRule
import mx.virgo.core.testing.sampleEvent
import mx.virgo.core.testing.sampleGuest
import mx.virgo.core.testing.sampleTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class EventRefreshTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val session =
        SessionRepository(FakeSessionTokenStore(), Clock.fixed(Instant.parse("2026-11-25T00:00:00Z"), ZoneOffset.UTC))

    @Test
    fun initialAndManualRefreshShareAdmissionWithoutQueueing() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            var calls = 0
            val repository =
                object : EventsRepository by FakeEventsRepository() {
                    override suspend fun list(): AppResult<List<ClientEvent>> {
                        calls++
                        gate.await()
                        return AppResult.Success(listOf(sampleEvent()))
                    }
                }
            val vm = EventsViewModel(repository, session)
            vm.refreshController.manualRefresh { vm.refresh() }
            vm.refreshController.manualRefresh { vm.refresh() }
            assertEquals(1, calls)
            assertTrue(vm.refreshController.isRequestInFlight.value)
            assertTrue(vm.refreshController.isRefreshing.value)
            gate.complete(Unit)
            runCurrent()
            assertEquals(1, calls)
            assertFalse(vm.refreshController.isRequestInFlight.value)
            assertFalse(vm.refreshController.isRefreshing.value)
            vm.refresh()
            assertEquals(2, calls)
        }

    @Test
    fun returnRefreshesTheOpenEventWithoutRepeatingTheInitialRead() =
        runTest {
            val repository = FakeEventsRepository()
            repository.events += sampleEvent()
            val vm = EventsViewModel(repository, session)
            val visible =
                backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    vm.refreshController.observe(periodic = false, onRefresh = vm::refresh)
                }
            vm.open(sampleEvent().id)
            visible.cancelAndJoin()
            repository.events[0] = sampleEvent().copy(name = "Cambio remoto")
            val resumed =
                backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    vm.refreshController.observe(periodic = false, onRefresh = vm::refresh)
                }
            assertEquals(
                "Cambio remoto",
                vm.state.value.detail
                    ?.event
                    ?.name,
            )
            assertTrue(repository.inputs.isEmpty())
            resumed.cancelAndJoin()
        }

    @Test
    fun anOldDetailCannotOverwriteTheNewEvent() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val repository =
                object : EventsRepository by FakeEventsRepository() {
                    override suspend fun get(id: String): AppResult<ClientEvent> {
                        if (id == "old") withContext(NonCancellable) { gate.await() }
                        return AppResult.Success(sampleEvent().copy(id = id))
                    }
                }
            val vm = EventsViewModel(repository, session)
            vm.open("old")
            vm.open("new")
            assertEquals(
                "new",
                vm.state.value.detail
                    ?.event
                    ?.id,
            )
            gate.complete(Unit)
            runCurrent()
            assertEquals(
                "new",
                vm.state.value.detail
                    ?.event
                    ?.id,
            )
            assertFalse(vm.refreshController.isRefreshing.value)
        }

    @Test
    fun guestRefreshKeepsTheEditorAndRejectsThePreviousEvent() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val requested = mutableListOf<String>()
            val repository =
                object : EventPlanningRepository by FakeEventPlanningRepository() {
                    override suspend fun guests(eventId: String): AppResult<List<EventGuest>> {
                        requested += eventId
                        if (eventId == "old") withContext(NonCancellable) { gate.await() }
                        return AppResult.Success(listOf(sampleGuest().copy(name = eventId)))
                    }
                }
            val vm = GuestsViewModel(repository, session)
            vm.start("old")
            vm.start("new")
            vm.edit(null)
            vm.updateEditor(GuestEditor(name = "Borrador"))
            vm.refresh()
            gate.complete(Unit)
            runCurrent()
            assertEquals(listOf("old", "new", "new"), requested)
            assertEquals(
                "new",
                vm.state.value.guests
                    .single()
                    .name,
            )
            assertEquals(
                "Borrador",
                vm.state.value.editor
                    ?.name,
            )
            assertFalse(vm.state.value.loading)
        }

    @Test
    fun taskRefreshUsesTheNewEventAndRejectsThePreviousResponse() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val requested = mutableListOf<String>()
            val repository =
                object : EventPlanningRepository by FakeEventPlanningRepository() {
                    override suspend fun tasks(eventId: String): AppResult<List<EventTask>> {
                        requested += eventId
                        if (eventId == "old") withContext(NonCancellable) { gate.await() }
                        return AppResult.Success(listOf(sampleTask().copy(title = eventId)))
                    }
                }
            val vm = TasksViewModel(repository, session)
            vm.start("old")
            vm.start("new")
            vm.edit(null)
            vm.updateEditor(TaskEditor(title = "Borrador"))
            gate.complete(Unit)
            runCurrent()
            assertEquals(listOf("old", "new"), requested)
            assertEquals(
                "new",
                vm.state.value.tasks
                    .single()
                    .title,
            )
            assertEquals(
                "Borrador",
                vm.state.value.editor
                    ?.title,
            )
            assertFalse(vm.refreshController.isRefreshing.value)
        }

    @Test
    fun taskRefreshRetainsTheDraftAndPreviouslyLoadedDataOnFailure() {
        val repository = FakeEventPlanningRepository()
        repository.tasks += sampleTask()
        val vm = TasksViewModel(repository, session)
        vm.start("event")
        vm.edit(null)
        vm.updateEditor(TaskEditor(title = "Borrador"))
        repository.failure = AppResult.Failure(AppError.Network)
        vm.refresh()
        assertTrue(vm.state.value.failed)
        assertEquals(listOf(sampleTask()), vm.state.value.tasks)
        assertEquals(
            "Borrador",
            vm.state.value.editor
                ?.title,
        )
        repository.failure = null
        repository.tasks[0] = sampleTask().copy(title = "Cambio remoto")
        vm.refresh()
        assertEquals(
            "Cambio remoto",
            vm.state.value.tasks
                .single()
                .title,
        )
        assertEquals(
            "Borrador",
            vm.state.value.editor
                ?.title,
        )
        assertTrue(repository.savedTasks.isEmpty())
    }

    @Test
    fun editingRefreshUpdatesRemoteMetadataWithoutReplacingTheForm() {
        val repository = FakeEventsRepository()
        repository.events += sampleEvent()
        val vm = EventFormViewModel(repository, session)
        vm.start(sampleEvent().id)
        vm.update(
            vm.state.value.form
                .copy(name = "Borrador"),
        )
        repository.events[0] = sampleEvent().copy(name = "Cambio remoto", venueName = "Otro salón")
        vm.refresh()
        assertEquals("Borrador", vm.state.value.form.name)
        assertEquals(
            "Otro salón",
            vm.state.value.original
                ?.venueName,
        )
        assertTrue(repository.inputs.isEmpty())
    }
}
