package mx.virgo.app.ui.finance

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.EventFinance
import mx.virgo.core.domain.EventFinanceRepository
import mx.virgo.core.testing.FakeEventFinanceRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceRefreshTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val session =
        SessionRepository(FakeSessionTokenStore(), Clock.fixed(Instant.parse("2026-11-25T00:00:00Z"), ZoneOffset.UTC))

    @Test
    fun budgetRetainsLoadedDataAndRecoversAfterRefreshFailure() {
        val repository = FakeEventFinanceRepository()
        val vm = BudgetViewModel(repository, session)
        val loaded = vm.state.value.finance!!
        repository.loadFailure = AppResult.Failure(AppError.Network)
        vm.refresh()
        assertTrue(vm.state.value.failed)
        assertEquals(loaded, vm.state.value.finance)
        assertFalse(vm.state.value.loading)
        repository.loadFailure = null
        repository.finance = loaded.copy(event = loaded.event.copy(name = "Cambio remoto"))
        vm.refresh()
        assertEquals(
            "Cambio remoto",
            vm.state.value.finance
                ?.event
                ?.name,
        )
        assertFalse(vm.state.value.failed)
        assertTrue(repository.savedPlans.isEmpty())
    }

    @Test
    fun returningToPaymentsRefreshesDataWithoutLosingOrSendingTheForm() =
        runTest {
            val repository = FakeEventFinanceRepository()
            val vm = PaymentsViewModel(repository, session)
            val draft = PaymentForm(concept = "Borrador", amount = "1200")
            vm.updateForm(draft)
            val visible =
                backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    vm.refreshController.observe(periodic = false, onRefresh = vm::refresh)
                }
            visible.cancelAndJoin()
            val loaded = repository.finance!!
            repository.finance = loaded.copy(event = loaded.event.copy(name = "Cambio remoto"))
            val resumed =
                backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    vm.refreshController.observe(periodic = false, onRefresh = vm::refresh)
                }
            assertEquals(
                "Cambio remoto",
                vm.state.value.finance
                    ?.event
                    ?.name,
            )
            assertEquals(draft, vm.state.value.form)
            assertTrue(repository.savedPayments.isEmpty())
            resumed.cancelAndJoin()
        }

    @Test
    fun paymentsRefreshDeduplicatesManualRequestsAndEndsTheIndicator() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val fake = FakeEventFinanceRepository()
            var calls = 0
            val repository =
                object : EventFinanceRepository by fake {
                    override suspend fun current(): AppResult<EventFinance?> {
                        calls++
                        gate.await()
                        return fake.current()
                    }
                }
            val vm = PaymentsViewModel(repository, session)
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
            assertFalse(vm.state.value.loading)
        }

    @Test
    fun paymentsRefreshFailureKeepsTheFormAndDataUntilTheNextSuccess() {
        val repository = FakeEventFinanceRepository()
        val vm = PaymentsViewModel(repository, session)
        val loaded = vm.state.value.finance
        val draft = PaymentForm(concept = "Borrador", amount = "1200")
        vm.updateForm(draft)
        repository.loadFailure = AppResult.Failure(AppError.Network)
        vm.refresh()
        assertTrue(vm.state.value.failed)
        assertEquals(loaded, vm.state.value.finance)
        assertEquals(draft, vm.state.value.form)
        repository.loadFailure = null
        vm.refresh()
        assertFalse(vm.state.value.failed)
        assertEquals(draft, vm.state.value.form)
        assertTrue(repository.savedPayments.isEmpty())
    }
}
