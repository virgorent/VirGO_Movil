package mx.virgo.app.ui.ownerhome

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mx.virgo.app.push.PushEvents
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GetBookingsUseCase
import mx.virgo.core.domain.GetMyVenuesUseCase
import mx.virgo.core.domain.GetQuotesUseCase
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.OwnerVenuesRepository
import mx.virgo.core.testing.FakeBookingsRepository
import mx.virgo.core.testing.FakeOwnerVenuesRepository
import mx.virgo.core.testing.FakeQuotesRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class OwnerHomeRefreshViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun summaryRefreshesOnReturnWithoutPollingAndPreservesDataOnFailure() =
        runTest(main.testDispatcher) {
            val repository = CountingHomeVenues()
            val venues = GetMyVenuesUseCase(repository)
            val quotes = GetQuotesUseCase(FakeQuotesRepository())
            val bookings = GetBookingsUseCase(FakeBookingsRepository())
            val session = SessionRepository(FakeSessionTokenStore(), Clock.systemUTC())
            val vm = OwnerHomeViewModel(venues, quotes, bookings, session)
            val dashboard = vm.state.value.dashboard
            val visible = backgroundScope.launch { vm.refreshController.observe(false, vm::refresh) }
            runCurrent()
            advanceTimeBy(60_000)
            runCurrent()
            assertEquals(1, repository.calls)
            visible.cancelAndJoin()
            repository.result = AppResult.Failure(AppError.Network)
            val resumed = backgroundScope.launch { vm.refreshController.observe(false, vm::refresh) }
            runCurrent()
            assertEquals(2, repository.calls)
            assertEquals(dashboard, vm.state.value.dashboard)
            assertTrue(vm.state.value.failed)
            assertFalse(vm.state.value.loading)
            assertFalse(vm.refreshController.isRefreshing.value)
            repository.result = AppResult.Success(emptyList())
            vm.refresh()
            assertFalse(vm.state.value.failed)
            assertEquals(dashboard, vm.state.value.dashboard)
            resumed.cancelAndJoin()
        }

    /** `059` RF-07 y CA-06: llega un aviso con el Inicio abierto y vuelve a cargar sin pantalla de carga. */
    @Test
    fun pushEventRefreshesTheHome() =
        runTest(main.testDispatcher) {
            val repository = CountingHomeVenues()
            val push = PushEvents()
            val vm =
                OwnerHomeViewModel(
                    GetMyVenuesUseCase(repository),
                    GetQuotesUseCase(FakeQuotesRepository()),
                    GetBookingsUseCase(FakeBookingsRepository()),
                    SessionRepository(FakeSessionTokenStore(), Clock.systemUTC()),
                    push,
                )
            runCurrent()
            assertEquals(1, repository.calls)
            push.emit()
            runCurrent()
            assertEquals(2, repository.calls)
            assertFalse(vm.state.value.loading)
        }
}

private class CountingHomeVenues : OwnerVenuesRepository by FakeOwnerVenuesRepository() {
    var calls = 0
    var result: AppResult<List<OwnerVenue>> = AppResult.Success(emptyList())

    override suspend fun mine(): AppResult<List<OwnerVenue>> {
        calls++
        return result
    }
}
