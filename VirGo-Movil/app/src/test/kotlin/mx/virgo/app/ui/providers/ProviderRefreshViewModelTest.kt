package mx.virgo.app.ui.providers

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.Gig
import mx.virgo.core.domain.Provider
import mx.virgo.core.domain.ProviderCategory
import mx.virgo.core.domain.ProviderDraft
import mx.virgo.core.domain.ProviderPackage
import mx.virgo.core.domain.ProviderPricing
import mx.virgo.core.domain.ProvidersRepository
import mx.virgo.core.domain.Quote
import mx.virgo.core.domain.QuotesRepository
import mx.virgo.core.domain.VenueReviews
import mx.virgo.core.testing.FakeQuotesRepository
import mx.virgo.core.testing.MainDispatcherRule
import mx.virgo.core.testing.sampleQuote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderRefreshViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val session = SessionRepository(FakeSessionTokenStore(), Clock.systemUTC())
    private val providers = RefreshProvidersFake()

    private fun insights(quotes: QuotesRepository): ProviderInsightsViewModel {
        providers.mineResult = AppResult.Success(null)
        return ProviderInsightsViewModel(providers, quotes, session)
    }

    @Test
    fun requestPackagesRefreshOnReturnWithoutPollingOrDuplicatingInitialLoad() =
        runTest(main.testDispatcher) {
            val original = sampleProvider("one")
            providers.mineResult = AppResult.Success(original)
            val vm = ProviderProfileViewModel(providers, session)
            val visible = backgroundScope.launch { vm.refreshController.observe(false, vm::refresh) }
            runCurrent()
            assertEquals(1, providers.mineCalls)
            repeat(3) {
                advanceTimeBy(10_000)
                runCurrent()
                assertEquals(1, providers.mineCalls)
            }
            visible.cancelAndJoin()
            advanceTimeBy(60_000)
            runCurrent()
            assertEquals(1, providers.mineCalls)
            val updated = original.copy(packages = listOf(ProviderPackage(name = "Actualizado")))
            providers.mineResult = AppResult.Success(updated)
            val resumed = backgroundScope.launch { vm.refreshController.observe(false, vm::refresh) }
            runCurrent()
            assertEquals(2, providers.mineCalls)
            assertEquals(
                updated.packages,
                vm.state.value.provider
                    ?.packages,
            )
            advanceTimeBy(10_000)
            runCurrent()
            assertEquals(2, providers.mineCalls)
            assertEquals(0, providers.reviewsCalls)
            resumed.cancelAndJoin()
        }

    @Test
    fun insightsDiscardRefreshDuringSlowReadWithoutAQueue() =
        runTest(main.testDispatcher) {
            val quotes = CountingQuotes().apply { gate = CompletableDeferred() }
            val vm = insights(quotes)
            val visible = backgroundScope.launch { vm.refreshController.observe(false, vm::refresh) }
            runCurrent()
            repeat(3) {
                advanceTimeBy(10_000)
                runCurrent()
                vm.refreshController.manualRefresh { vm.refresh() }
            }
            assertEquals(1, quotes.calls)
            assertTrue(vm.refreshController.isRequestInFlight.value)
            assertTrue(vm.refreshController.isRefreshing.value)
            quotes.gate!!.complete(Unit)
            runCurrent()
            assertEquals(1, quotes.calls)
            assertFalse(vm.refreshController.isRequestInFlight.value)
            assertFalse(vm.refreshController.isRefreshing.value)
            advanceTimeBy(10_000)
            runCurrent()
            assertEquals(1, quotes.calls)
            vm.refresh()
            assertEquals(2, quotes.calls)
            visible.cancelAndJoin()
        }

    @Test
    fun insightsKeepStatsAndMonthFilterOnFailureAndRecover() =
        runTest(main.testDispatcher) {
            val quotes = CountingQuotes()
            val vm = insights(quotes)
            vm.selectMonths(SIX_MONTHS)
            val stats = vm.state.value.stats
            quotes.result = AppResult.Failure(AppError.Network)
            vm.refresh()
            assertEquals(stats, vm.state.value.stats)
            assertEquals(SIX_MONTHS, vm.state.value.months)
            assertEquals(Load.READY, vm.state.value.statsLoad)
            assertTrue(vm.state.value.refreshFailed)
            assertFalse(vm.refreshController.isRefreshing.value)
            quotes.result = AppResult.Success(emptyList())
            vm.refresh()
            assertFalse(vm.state.value.refreshFailed)
            assertEquals(SIX_MONTHS, vm.state.value.months)
        }

    @Test
    fun nonPeriodicInsightsRefreshOnlyOnReturnAndManualAction() =
        runTest(main.testDispatcher) {
            val quotes = CountingQuotes()
            val vm = insights(quotes)
            val visible = backgroundScope.launch { vm.refreshController.observe(false, vm::refresh) }
            runCurrent()
            advanceTimeBy(60_000)
            runCurrent()
            assertEquals(1, quotes.calls)
            vm.refresh()
            assertEquals(2, quotes.calls)
            visible.cancelAndJoin()
            val resumed = backgroundScope.launch { vm.refreshController.observe(false, vm::refresh) }
            runCurrent()
            assertEquals(3, quotes.calls)
            resumed.cancelAndJoin()
        }

    @Test
    fun profileReturnDoesNotOverwriteEditedDraft() =
        runTest(main.testDispatcher) {
            providers.mineResult = AppResult.Success(sampleProvider("one"))
            val vm = ProviderProfileViewModel(providers, session)
            val draft = ProviderDraft(businessName = "Edición pendiente")
            vm.edit(draft)
            providers.mineResult = AppResult.Success(sampleProvider("updated"))
            vm.refresh()
            assertEquals(draft, vm.state.value.draft)
            providers.mineResult = AppResult.Failure(AppError.Network)
            vm.refresh()
            assertEquals(draft, vm.state.value.draft)
            assertEquals(Load.READY, vm.state.value.load)
            assertTrue(vm.state.value.refreshFailed)
        }

    @Test
    fun catalogRefreshPreservesFiltersComparisonAndDataOnFailure() =
        runTest(main.testDispatcher) {
            val provider = sampleProvider("one")
            providers.catalogResult = AppResult.Success(listOf(provider))
            val vm = ProvidersViewModel(providers, session)
            vm.search("Proveedor")
            vm.selectCategory(ProviderCategory.MUSIC)
            vm.toggleCompare("one")
            providers.catalogResult = AppResult.Failure(AppError.Network)
            vm.refresh()
            assertEquals(listOf(provider), vm.state.value.providers)
            assertEquals("Proveedor", vm.state.value.query)
            assertEquals(ProviderCategory.MUSIC, vm.state.value.category)
            assertEquals(listOf("one"), vm.state.value.compare)
            assertEquals(Load.READY, vm.state.value.load)
            assertTrue(vm.state.value.refreshFailed)
        }

    @Test
    fun agendaReturnAndGesturePreserveWeekAndFormWithoutPolling() =
        runTest(main.testDispatcher) {
            providers.gigsResult = AppResult.Success(emptyList())
            val vm = ProviderAgendaViewModel(providers, session)
            vm.moveWeek(2)
            vm.openForm(null)
            val form =
                vm.state.value.form!!
                    .copy(eventName = "Servicio sin guardar")
            vm.editForm(form)
            val monday = vm.state.value.monday
            val visible = backgroundScope.launch { vm.refreshController.observe(false, vm::refresh) }
            runCurrent()
            advanceTimeBy(60_000)
            runCurrent()
            assertEquals(1, providers.gigsCalls)
            providers.gigsResult = AppResult.Failure(AppError.Network)
            vm.refresh()
            assertEquals(monday, vm.state.value.monday)
            assertEquals(form, vm.state.value.form)
            assertEquals(Load.READY, vm.state.value.load)
            visible.cancelAndJoin()
            val resumed = backgroundScope.launch { vm.refreshController.observe(false, vm::refresh) }
            runCurrent()
            assertEquals(3, providers.gigsCalls)
            assertEquals(form, vm.state.value.form)
            resumed.cancelAndJoin()
        }

    @Test
    fun changingDetailKeyDiscardsNonCooperativeOldResponse() =
        runTest(main.testDispatcher) {
            val gate = CompletableDeferred<Unit>()
            providers.onProvider = { id ->
                if (id == "old") withContext(NonCancellable) { gate.await() }
                AppResult.Success(sampleProvider(id))
            }
            val vm = ProviderDetailViewModel(providers, session)
            vm.open("old")
            vm.open("new")
            assertEquals(
                "new",
                vm.state.value.provider
                    ?.id,
            )
            gate.complete(Unit)
            runCurrent()
            assertEquals(
                "new",
                vm.state.value.provider
                    ?.id,
            )
            assertFalse(vm.refreshController.isRefreshing.value)
        }
}

private class RefreshProvidersFake : ProvidersRepository {
    var mineCalls = 0
    var reviewsCalls = 0
    var gigsCalls = 0
    var mineResult: AppResult<Provider?> = AppResult.Success(null)
    var catalogResult: AppResult<List<Provider>> = AppResult.Success(emptyList())
    var gigsResult: AppResult<List<Gig>> = AppResult.Success(emptyList())
    var onProvider: suspend (String) -> AppResult<Provider> = { AppResult.Success(sampleProvider(it)) }

    override suspend fun mine(): AppResult<Provider?> {
        mineCalls++
        return mineResult
    }

    override suspend fun catalog(category: ProviderCategory?): AppResult<List<Provider>> = catalogResult

    override suspend fun provider(id: String): AppResult<Provider> = onProvider(id)

    override suspend fun reviews(providerId: String): AppResult<VenueReviews> {
        reviewsCalls++
        return AppResult.Success(VenueReviews(0.0, 0, emptyList()))
    }

    override suspend fun gigs(): AppResult<List<Gig>> {
        gigsCalls++
        return gigsResult
    }

    override suspend fun create(draft: ProviderDraft): AppResult<Provider> = error("Unexpected mutation")

    override suspend fun update(draft: ProviderDraft): AppResult<Provider> = error("Unexpected mutation")

    override suspend fun publish(): AppResult<Provider> = error("Unexpected mutation")

    override suspend fun saveGig(gig: Gig): AppResult<Gig> = error("Unexpected mutation")
}

private class CountingQuotes : QuotesRepository by FakeQuotesRepository() {
    var calls = 0
    var gate: CompletableDeferred<Unit>? = null
    var result: AppResult<List<Quote>> = AppResult.Success(listOf(sampleQuote()))

    override suspend fun list(): AppResult<List<Quote>> {
        calls++
        gate?.await()
        return result
    }
}

private fun sampleProvider(id: String) =
    Provider(
        id = id,
        businessName = "Proveedor $id",
        category = ProviderCategory.MUSIC,
        description = "Descripción",
        pricing = ProviderPricing.PER_EVENT,
        responseTime = "2 h",
        packages = listOf(ProviderPackage(name = "Básico")),
        zones = listOf("Centro"),
        coverUrl = null,
        gallery = emptyList(),
        published = true,
        ratingAverage = 0.0,
        ratingCount = 0,
    )
