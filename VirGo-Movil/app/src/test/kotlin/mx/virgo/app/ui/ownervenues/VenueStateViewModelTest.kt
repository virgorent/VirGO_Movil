package mx.virgo.app.ui.ownervenues

import kotlinx.coroutines.test.runTest
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionEndReason
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.DeleteVenueUseCase
import mx.virgo.core.domain.GetMyVenuesUseCase
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.UnpublishVenueUseCase
import mx.virgo.core.domain.VenueStatus
import mx.virgo.core.testing.FakeOwnerVenuesRepository
import mx.virgo.core.testing.MainDispatcherRule
import mx.virgo.core.testing.sampleAuthSession
import mx.virgo.core.testing.sampleVenueDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class VenueStateViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository =
        FakeOwnerVenuesRepository().apply {
            venues += OwnerVenue(VENUE, sampleVenueDraft(), VenueStatus.PUBLISHED)
        }
    private val session =
        SessionRepository(FakeSessionTokenStore(), Clock.fixed(Instant.parse("2026-11-25T00:00:00Z"), ZoneOffset.UTC))

    private fun viewModel() =
        VenueStateViewModel(
            UnpublishVenueUseCase(repository),
            DeleteVenueUseCase(repository),
            GetMyVenuesUseCase(repository),
            session,
        )

    @Test
    fun pauseAsksFirstAndThenReturnsToDraft() {
        val vm = viewModel()
        vm.apply(VENUE)
        assertEquals(0, repository.unpublishCalls)
        vm.ask(VenueStateAction.PAUSE)
        assertEquals(VenueStateAction.PAUSE, vm.state.value.asking)
        vm.apply(VENUE)
        assertEquals(1, repository.unpublishCalls)
        assertEquals(VenueStatus.PAUSED, repository.venues.single().status)
        assertEquals(VenueWizardOutcome.PAUSED, vm.state.value.done)
        assertNull(vm.state.value.asking)
    }

    @Test
    fun backClosesTheDialogWithoutCallingTheServer() {
        val vm = viewModel()
        vm.ask(VenueStateAction.DELETE)
        vm.ask(null)
        assertNull(vm.state.value.asking)
        assertEquals(0, repository.deleteCalls)
    }

    @Test
    fun deleteRemovesTheVenue() {
        val vm = viewModel()
        vm.ask(VenueStateAction.DELETE)
        vm.apply(VENUE)
        assertEquals(1, repository.deleteCalls)
        assertEquals(VenueWizardOutcome.DELETED, vm.state.value.done)
        assertEquals(emptyList<OwnerVenue>(), repository.venues)
    }

    @Test
    fun activeBookingsKeepTheServerReason() {
        repository.deleteFailure = AppResult.Failure(AppError.Refused("Tiene 2 reservaciones activas."))
        val vm = viewModel()
        vm.ask(VenueStateAction.DELETE)
        vm.apply(VENUE)
        val state = vm.state.value
        assertEquals(VenueStateError.ACTIVE_BOOKINGS, state.error)
        assertEquals("Tiene 2 reservaciones activas.", state.refusal)
        assertNull(state.done)
        assertFalse(state.busy)
        assertEquals(1, repository.venues.size)
    }

    @Test
    fun pauseConflictMeansItWasAlreadyPaused() {
        repository.unpublishFailure = AppResult.Failure(AppError.Conflict)
        val vm = viewModel()
        vm.ask(VenueStateAction.PAUSE)
        vm.apply(VENUE)
        assertEquals(VenueWizardOutcome.PAUSED, vm.state.value.done)
        assertNull(vm.state.value.error)
    }

    @Test
    fun notFoundWhileStillListedMeansTheServerLacksTheEndpoint() {
        repository.unpublishFailure = AppResult.Failure(AppError.NotFound)
        val vm = viewModel()
        vm.ask(VenueStateAction.PAUSE)
        vm.apply(VENUE)
        assertEquals(VenueStateError.UNAVAILABLE, vm.state.value.error)
    }

    @Test
    fun notFoundAndNoLongerListedMeansItIsGone() {
        repository.deleteFailure = AppResult.Failure(AppError.NotFound)
        repository.venues.clear()
        val vm = viewModel()
        vm.ask(VenueStateAction.DELETE)
        vm.apply(VENUE)
        assertEquals(VenueStateError.GONE, vm.state.value.error)
    }

    @Test
    fun networkFailureCanBeRetried() {
        repository.deleteFailure = AppResult.Failure(AppError.Network)
        val vm = viewModel()
        vm.ask(VenueStateAction.DELETE)
        vm.apply(VENUE)
        assertEquals(VenueStateError.NETWORK, vm.state.value.error)
        repository.deleteFailure = null
        vm.ask(VenueStateAction.DELETE)
        assertNull(vm.state.value.error)
        vm.apply(VENUE)
        assertEquals(VenueWizardOutcome.DELETED, vm.state.value.done)
    }

    @Test
    fun unauthorizedEndsTheSession() =
        runTest {
            session.establish(sampleAuthSession())
            repository.unpublishFailure = AppResult.Failure(AppError.Unauthorized)
            val vm = viewModel()
            vm.ask(VenueStateAction.PAUSE)
            vm.apply(VENUE)
            assertNull(session.state.value.session)
            assertEquals(SessionEndReason.REVOKED, session.state.value.endReason)
        }

    @Test
    fun resetForgetsThePreviousVenue() {
        repository.deleteFailure = AppResult.Failure(AppError.Network)
        val vm = viewModel()
        vm.ask(VenueStateAction.DELETE)
        vm.apply(VENUE)
        vm.reset()
        assertEquals(VenueStateUiState(), vm.state.value)
    }
}

private const val VENUE = "v1"
