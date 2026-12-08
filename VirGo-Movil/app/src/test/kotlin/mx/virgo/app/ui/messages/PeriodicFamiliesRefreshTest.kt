package mx.virgo.app.ui.messages

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import mx.virgo.app.refresh.RefreshController
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.ui.bookings.BookingsViewModel
import mx.virgo.app.ui.ownercalendar.BlockForm
import mx.virgo.app.ui.ownercalendar.OwnerCalendarViewModel
import mx.virgo.app.ui.ownerrequests.AnswerForm
import mx.virgo.app.ui.ownerrequests.OwnerRequestsViewModel
import mx.virgo.app.ui.ownerrequests.RequestsTab
import mx.virgo.app.ui.quotes.QuotesViewModel
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AvailabilityRepository
import mx.virgo.core.domain.BlockDayUseCase
import mx.virgo.core.domain.BlockReason
import mx.virgo.core.domain.Booking
import mx.virgo.core.domain.BookingsRepository
import mx.virgo.core.domain.ConversationsRepository
import mx.virgo.core.domain.FindBookingByFolioUseCase
import mx.virgo.core.domain.GetBookingUseCase
import mx.virgo.core.domain.GetBookingsUseCase
import mx.virgo.core.domain.GetMyVenuesUseCase
import mx.virgo.core.domain.GetQuoteUseCase
import mx.virgo.core.domain.GetQuotesUseCase
import mx.virgo.core.domain.GetVenueDaysUseCase
import mx.virgo.core.domain.Message
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.OwnerVenuesRepository
import mx.virgo.core.domain.Quote
import mx.virgo.core.domain.QuotesRepository
import mx.virgo.core.domain.RespondQuoteUseCase
import mx.virgo.core.domain.UnblockDayUseCase
import mx.virgo.core.domain.UpdateBookingStatusUseCase
import mx.virgo.core.domain.VenueDay
import mx.virgo.core.domain.VenueStatus
import mx.virgo.core.testing.FakeAvailabilityRepository
import mx.virgo.core.testing.FakeBookingsRepository
import mx.virgo.core.testing.FakeConversationsRepository
import mx.virgo.core.testing.FakeOwnerVenuesRepository
import mx.virgo.core.testing.FakeQuotesRepository
import mx.virgo.core.testing.MainDispatcherRule
import mx.virgo.core.testing.sampleBooking
import mx.virgo.core.testing.sampleConversation
import mx.virgo.core.testing.sampleQuote
import mx.virgo.core.testing.sampleVenueDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** Tests the real ViewModels and the real 10-second trigger, not a surrogate refresh model. */
@OptIn(ExperimentalCoroutinesApi::class)
class PeriodicFamiliesRefreshTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun session() = SessionRepository(FakeSessionTokenStore())

    @Test
    fun chatPollsTheOpenThreadAndKeepsComposerOnFailure() =
        runTest {
            val probe = ReadProbe()
            val fake = FakeConversationsRepository()
            val message = Message("m1", "Servidor", null, mine = false)
            val repository =
                object : ConversationsRepository by fake {
                    override suspend fun messages(conversationId: String): AppResult<List<Message>> =
                        probe.read(listOf(message))
                }
            val vm = MessagesViewModel(repository, GetQuotesUseCase(FakeQuotesRepository()), session())
            vm.open(sampleConversation())
            vm.changeInput("Borrador")
            assertPolling(probe, vm.refreshController, vm::refresh, onBusy = { vm.open(sampleConversation()) }) {
                assertEquals(
                    listOf(message),
                    vm.state.value.thread
                        ?.messages,
                )
                assertEquals("Borrador", vm.state.value.input)
                assertFalse(
                    vm.state.value.thread!!
                        .loading,
                )
                assertTrue(fake.started.isEmpty())
            }
        }

    @Test
    fun clientQuotesPollTheOpenDetailAndKeepItOnFailure() =
        runTest {
            val probe = ReadProbe()
            val fake = FakeQuotesRepository()
            val quote = sampleQuote()
            val repository =
                object : QuotesRepository by fake {
                    override suspend fun get(id: String): AppResult<Quote> = probe.read(quote)
                }
            val vm = QuotesViewModel(GetQuotesUseCase(repository), GetQuoteUseCase(repository), session(), repository)
            vm.open(quote.id)
            assertPolling(probe, vm.refreshController, vm::refresh, onBusy = { vm.open(quote.id) }) {
                assertEquals(
                    quote,
                    vm.state.value.detail
                        ?.quote,
                )
                assertFalse(
                    vm.state.value.detail!!
                        .loading,
                )
                assertTrue(fake.requests.isEmpty())
            }
        }

    @Test
    fun ownerQuotesPollWithoutLosingAnswerDraftOrTab() =
        runTest {
            val probe = ReadProbe()
            val fake = FakeQuotesRepository()
            val quote = sampleQuote()
            val repository =
                object : QuotesRepository by fake {
                    override suspend fun get(id: String): AppResult<Quote> = probe.read(quote)
                }
            val vm =
                OwnerRequestsViewModel(
                    GetQuotesUseCase(repository),
                    GetQuoteUseCase(repository),
                    RespondQuoteUseCase(repository),
                    session(),
                )
            val draft = AnswerForm("1000", "100", "Borrador")
            vm.selectTab(RequestsTab.ALL)
            vm.open(quote.id)
            vm.updateForm(draft)
            assertPolling(probe, vm.refreshController, vm::refresh, onBusy = { vm.open(quote.id) }) {
                assertEquals(
                    quote,
                    vm.state.value.detail
                        ?.quote,
                )
                assertEquals(
                    draft,
                    vm.state.value.detail
                        ?.form,
                )
                assertEquals(RequestsTab.ALL, vm.state.value.tab)
                assertTrue(fake.answers.isEmpty())
            }
        }

    @Test
    fun bookingsPollTheReceiptWithoutRepeatingFolioLookup() =
        runTest {
            val probe = ReadProbe()
            val fake = FakeBookingsRepository()
            val booking = sampleBooking()
            val repository =
                object : BookingsRepository by fake {
                    override suspend fun get(id: String): AppResult<Booking> = probe.read(booking)
                }
            val vm =
                BookingsViewModel(
                    GetBookingsUseCase(repository),
                    GetBookingUseCase(repository),
                    FindBookingByFolioUseCase(repository),
                    session(),
                )
            vm.onFolioChange("VG-2027-0001")
            vm.open(booking.id)
            assertPolling(probe, vm.refreshController, vm::refresh, onBusy = { vm.open(booking.id) }) {
                assertEquals(
                    booking,
                    vm.state.value.receipt
                        ?.booking,
                )
                assertEquals("VG-2027-0001", vm.state.value.folioQuery)
                assertTrue(fake.folioQueries.isEmpty())
                assertTrue(fake.requests.isEmpty())
            }
        }

    @Test
    fun ownerCalendarPollsWithoutResettingMonthSelectionOrBlockDraft() =
        runTest {
            val probe = ReadProbe()
            val fake = FakeOwnerVenuesRepository()
            val venue = OwnerVenue("venue-1", sampleVenueDraft(), VenueStatus.PUBLISHED)
            val repository =
                object : OwnerVenuesRepository by fake {
                    override suspend fun mine(): AppResult<List<OwnerVenue>> = probe.read(listOf(venue))
                }
            val availability = FakeAvailabilityRepository()
            val vm =
                OwnerCalendarViewModel(
                    GetMyVenuesUseCase(repository),
                    GetBookingsUseCase(FakeBookingsRepository()),
                    GetVenueDaysUseCase(availability),
                    BlockDayUseCase(availability),
                    UnblockDayUseCase(availability),
                    UpdateBookingStatusUseCase(FakeBookingsRepository()),
                    session(),
                )
            vm.changeMonth(2)
            val month = vm.state.value.month
            val date = month.atDay(20)
            val draft = BlockForm(BlockReason.OTHER, "Borrador")
            vm.selectDay(date)
            vm.openBlock()
            vm.updateBlock(draft)
            assertPolling(probe, vm.refreshController, vm::refresh) {
                assertEquals(month, vm.state.value.month)
                assertEquals(date, vm.state.value.selected)
                assertEquals(draft, vm.state.value.blockForm)
                assertEquals(venue.id, vm.state.value.venueId)
                assertFalse(vm.state.value.loading)
                assertEquals(0, availability.blockCalls)
            }
        }

    @Test
    fun obsoleteQuoteCannotOverwriteNewDetailOrReleaseItsSpinner() =
        runTest {
            val old = CompletableDeferred<Unit>()
            val next = CompletableDeferred<Unit>()
            val fake = FakeQuotesRepository()
            val repository =
                object : QuotesRepository by fake {
                    override suspend fun get(id: String): AppResult<Quote> {
                        withContext(NonCancellable) { if (id == "old") old.await() else next.await() }
                        return AppResult.Success(sampleQuote().copy(id = id))
                    }
                }
            val vm = QuotesViewModel(GetQuotesUseCase(repository), GetQuoteUseCase(repository), session(), repository)
            vm.open("old")
            vm.open("next")
            old.complete(Unit)
            runCurrent()
            assertEquals(
                "next",
                vm.state.value.detail
                    ?.quoteId,
            )
            assertEquals(
                null,
                vm.state.value.detail
                    ?.quote,
            )
            assertTrue(vm.refreshController.isRequestInFlight.value)
            assertFalse(vm.refreshController.isRefreshing.value)
            next.complete(Unit)
            runCurrent()
            assertEquals(
                "next",
                vm.state.value.detail
                    ?.quote
                    ?.id,
            )
            assertFalse(vm.refreshController.isRefreshing.value)
            vm.refreshController.stop()
        }

    @Test
    fun obsoleteThreadCannotOverwriteNewThreadOrReleaseItsSpinner() =
        runTest {
            val late = LateRead()
            val fake = FakeConversationsRepository()
            val repository =
                object : ConversationsRepository by fake {
                    override suspend fun messages(conversationId: String): AppResult<List<Message>> {
                        late.await(conversationId)
                        return AppResult.Success(listOf(Message(conversationId, conversationId, null, false)))
                    }
                }
            val vm = MessagesViewModel(repository, GetQuotesUseCase(FakeQuotesRepository()), session())
            vm.open(sampleConversation().copy(id = "old"))
            vm.open(sampleConversation().copy(id = "next"))
            late.old.complete(Unit)
            runCurrent()
            assertEquals(
                "next",
                vm.state.value.thread
                    ?.conversation
                    ?.id,
            )
            assertTrue(
                vm.state.value.thread!!
                    .messages
                    .isEmpty(),
            )
            assertTrue(vm.refreshController.isRequestInFlight.value)
            assertFalse(vm.refreshController.isRefreshing.value)
            late.next.complete(Unit)
            runCurrent()
            assertEquals(
                "next",
                vm.state.value.thread
                    ?.messages
                    ?.single()
                    ?.id,
            )
            vm.refreshController.stop()
        }

    @Test
    fun obsoleteReceiptCannotOverwriteNewReceiptOrReleaseItsSpinner() =
        runTest {
            val late = LateRead()
            val fake = FakeBookingsRepository()
            val repository =
                object : BookingsRepository by fake {
                    override suspend fun get(id: String): AppResult<Booking> {
                        late.await(id)
                        return AppResult.Success(sampleBooking().copy(id = id))
                    }
                }
            val vm =
                BookingsViewModel(
                    GetBookingsUseCase(repository),
                    GetBookingUseCase(repository),
                    FindBookingByFolioUseCase(repository),
                    session(),
                )
            vm.open("old")
            vm.open("next")
            late.old.complete(Unit)
            runCurrent()
            assertEquals(
                "next",
                vm.state.value.receipt
                    ?.bookingId,
            )
            assertEquals(
                null,
                vm.state.value.receipt
                    ?.booking,
            )
            assertTrue(vm.refreshController.isRequestInFlight.value)
            assertFalse(vm.refreshController.isRefreshing.value)
            late.next.complete(Unit)
            runCurrent()
            assertEquals(
                "next",
                vm.state.value.receipt
                    ?.booking
                    ?.id,
            )
            vm.refreshController.stop()
        }

    @Test
    fun obsoleteOwnerRequestCannotOverwriteNewRequestOrItsDraft() =
        runTest {
            val late = LateRead()
            val fake = FakeQuotesRepository()
            val repository =
                object : QuotesRepository by fake {
                    override suspend fun get(id: String): AppResult<Quote> {
                        late.await(id)
                        return AppResult.Success(sampleQuote().copy(id = id))
                    }
                }
            val vm =
                OwnerRequestsViewModel(
                    GetQuotesUseCase(repository),
                    GetQuoteUseCase(repository),
                    RespondQuoteUseCase(repository),
                    session(),
                )
            vm.open("old")
            vm.open("next")
            vm.updateForm(AnswerForm(message = "Nuevo borrador"))
            late.old.complete(Unit)
            runCurrent()
            assertEquals(
                "next",
                vm.state.value.detail
                    ?.quoteId,
            )
            assertEquals(
                null,
                vm.state.value.detail
                    ?.quote,
            )
            assertTrue(vm.refreshController.isRequestInFlight.value)
            assertFalse(vm.refreshController.isRefreshing.value)
            late.next.complete(Unit)
            runCurrent()
            assertEquals(
                "next",
                vm.state.value.detail
                    ?.quote
                    ?.id,
            )
            assertEquals(
                "Nuevo borrador",
                vm.state.value.detail
                    ?.form
                    ?.message,
            )
            vm.refreshController.stop()
        }

    @Test
    fun obsoleteCalendarMonthCannotOverwriteNewMonthOrReleaseItsSpinner() =
        runTest {
            val late = LateRead()
            val venues =
                FakeOwnerVenuesRepository().apply {
                    venues += OwnerVenue("venue-1", sampleVenueDraft(), VenueStatus.PUBLISHED)
                }
            val fake = FakeAvailabilityRepository()
            var slow = false
            var oldMonth: LocalDate? = null
            val availability =
                object : AvailabilityRepository by fake {
                    override suspend fun days(
                        venueId: String,
                        from: LocalDate,
                        to: LocalDate,
                    ): AppResult<List<VenueDay>> {
                        if (slow) late.await(if (from == oldMonth) "old" else "next")
                        return AppResult.Success(listOf(VenueDay(from, blocked = true)))
                    }
                }
            val vm =
                OwnerCalendarViewModel(
                    GetMyVenuesUseCase(venues),
                    GetBookingsUseCase(FakeBookingsRepository()),
                    GetVenueDaysUseCase(availability),
                    BlockDayUseCase(availability),
                    UnblockDayUseCase(availability),
                    UpdateBookingStatusUseCase(FakeBookingsRepository()),
                    session(),
                )
            oldMonth =
                vm.state.value.month
                    .plusMonths(1)
                    .atDay(1)
            slow = true
            vm.changeMonth(1)
            vm.changeMonth(1)
            val selectedMonth = vm.state.value.month
            late.old.complete(Unit)
            runCurrent()
            assertEquals(selectedMonth, vm.state.value.month)
            assertTrue(
                vm.state.value.venueDays
                    .isEmpty(),
            )
            assertTrue(vm.refreshController.isRequestInFlight.value)
            assertFalse(vm.refreshController.isRefreshing.value)
            late.next.complete(Unit)
            runCurrent()
            assertEquals(
                selectedMonth.atDay(1),
                vm.state.value.venueDays
                    .single()
                    .date,
            )
            assertFalse(vm.refreshController.isRequestInFlight.value)
            assertFalse(vm.refreshController.isRefreshing.value)
            vm.refreshController.stop()
        }

    private suspend fun TestScope.assertPolling(
        probe: ReadProbe,
        controller: RefreshController,
        refresh: () -> Unit,
        onBusy: () -> Unit = refresh,
        assertPreserved: () -> Unit,
    ) {
        val initial = probe.calls
        var observer = launch { controller.observe(true, refresh) }
        runCurrent()
        assertEquals(initial, probe.calls)
        advanceTimeBy(9_999)
        runCurrent()
        assertEquals(initial, probe.calls)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(initial + 1, probe.calls)
        repeat(2) {
            advanceTimeBy(10_000)
            runCurrent()
        }
        assertEquals(initial + 3, probe.calls)
        assertPreserved()

        probe.failed = true
        advanceTimeBy(10_000)
        runCurrent()
        assertFalse(controller.isRequestInFlight.value)
        assertFalse(controller.isRefreshing.value)
        assertPreserved()
        probe.failed = false
        advanceTimeBy(10_000)
        runCurrent()
        assertPreserved()

        assertNoOverlappingRefresh(probe, controller, refresh, onBusy)
        assertPreserved()

        observer.cancel()
        runCurrent()
        controller.stop()
        val hidden = probe.calls
        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(hidden, probe.calls)
        observer = launch { controller.observe(true, refresh) }
        runCurrent()
        assertEquals(hidden + 1, probe.calls)
        advanceTimeBy(9_999)
        runCurrent()
        assertEquals(hidden + 1, probe.calls)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(hidden + 2, probe.calls)
        observer.cancel()
        runCurrent()
        controller.stop()
    }

    private suspend fun TestScope.assertNoOverlappingRefresh(
        probe: ReadProbe,
        controller: RefreshController,
        refresh: () -> Unit,
        onBusy: () -> Unit,
    ) {
        probe.gate = CompletableDeferred()
        refresh()
        runCurrent()
        val suspended = probe.calls
        // El disparo periódico mantiene la petición en curso sin activar el indicador manual.
        assertTrue(controller.isRequestInFlight.value)
        assertFalse(controller.isRefreshing.value)
        repeat(3) {
            refresh()
            onBusy()
            advanceTimeBy(10_000)
            runCurrent()
        }
        assertEquals(suspended, probe.calls)
        assertEquals(1, probe.maximumActive)
        probe.gate!!.complete(Unit)
        runCurrent()
        probe.gate = null
        assertEquals(suspended, probe.calls)
        assertFalse(controller.isRequestInFlight.value)
        assertFalse(controller.isRefreshing.value)
    }

    private class ReadProbe {
        var calls = 0
        var active = 0
        var maximumActive = 0
        var failed = false
        var gate: CompletableDeferred<Unit>? = null

        suspend fun <T> read(value: T): AppResult<T> {
            calls++
            active++
            maximumActive = maxOf(maximumActive, active)
            return try {
                gate?.await()
                if (failed) AppResult.Failure(AppError.Network) else AppResult.Success(value)
            } finally {
                active--
            }
        }
    }

    private class LateRead {
        val old = CompletableDeferred<Unit>()
        val next = CompletableDeferred<Unit>()

        suspend fun await(id: String) {
            // Deliberately ignores cancellation to simulate a late transport completion.
            withContext(NonCancellable) { if (id == "old") old.await() else next.await() }
        }
    }
}
