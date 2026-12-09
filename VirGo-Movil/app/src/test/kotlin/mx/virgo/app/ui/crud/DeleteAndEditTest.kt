package mx.virgo.app.ui.crud

import kotlinx.coroutines.runBlocking
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.ui.events.EventFormViewModel
import mx.virgo.app.ui.ownertools.ReviewFormViewModel
import mx.virgo.app.ui.ownertools.ReviewOutcome
import mx.virgo.app.ui.providers.GigNotice
import mx.virgo.app.ui.providers.ProviderAgendaViewModel
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.ClientEvent
import mx.virgo.core.domain.Gig
import mx.virgo.core.domain.Provider
import mx.virgo.core.domain.ProviderCategory
import mx.virgo.core.domain.ProviderDraft
import mx.virgo.core.domain.ProvidersRepository
import mx.virgo.core.domain.QuoteEventType
import mx.virgo.core.domain.VenueReviews
import mx.virgo.core.testing.FakeEventsRepository
import mx.virgo.core.testing.FakeReviewsRepository
import mx.virgo.core.testing.MainDispatcherRule
import mx.virgo.core.testing.sampleAuthSession
import mx.virgo.core.testing.sampleReview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** `064`: borrar evento y servicio de agenda; editar y borrar la reseña propia. */
class DeleteAndEditTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val session =
        SessionRepository(FakeSessionTokenStore(), Clock.fixed(Instant.parse("2026-11-25T00:00:00Z"), ZoneOffset.UTC))

    init {
        runBlocking { session.establish(sampleAuthSession()) }
    }

    @Test
    fun deletingAnEventRemovesItAndMarksTheFormAsDeleted() {
        val events = FakeEventsRepository()
        events.events += event("e-1")
        val vm = EventFormViewModel(events, session)
        vm.start("e-1")

        vm.delete()

        assertTrue(vm.state.value.deleted)
        assertFalse(vm.state.value.deleteFailed)
        assertTrue(events.events.isEmpty())
    }

    @Test
    fun aFailedEventDeleteKeepsTheEventAndShowsTheError() {
        val events = FakeEventsRepository()
        events.events += event("e-1")
        val vm = EventFormViewModel(events, session)
        vm.start("e-1")
        events.failure = AppResult.Failure(AppError.Network)

        vm.delete()

        assertFalse(vm.state.value.deleted)
        assertTrue(vm.state.value.deleteFailed)
    }

    @Test
    fun aManualGigCanBeDeleted() {
        val providers = GigProviders(listOf(gig("g-1"), gig("g-2")))
        val vm = ProviderAgendaViewModel(providers, session)
        vm.openForm(providers.list.first())
        assertTrue(
            vm.state.value.form
                ?.canDelete == true,
        )

        vm.delete()

        assertEquals(listOf("g-1"), providers.deleted)
        assertNull(vm.state.value.form)
        assertEquals(
            listOf("g-2"),
            vm.state.value.gigs
                .map { it.id },
        )
    }

    @Test
    fun aGigFromAQuoteCannotBeDeleted() {
        val fromQuote = gig("g-1").copy(quoteId = "q-1")
        val providers = GigProviders(listOf(fromQuote))
        val vm = ProviderAgendaViewModel(providers, session)
        vm.openForm(fromQuote)
        assertFalse(
            vm.state.value.form
                ?.canDelete == true,
        )

        vm.delete()
        assertTrue(providers.deleted.isEmpty())

        // Si el servidor dice 409 a un servicio que la app creyó manual, se avisa sin cerrar el formulario.
        providers.deleteResult = AppResult.Failure(AppError.Conflict)
        vm.openForm(gig("g-1"))
        vm.delete()
        assertEquals(GigNotice.FROM_QUOTE, vm.state.value.notice)
        assertTrue(vm.state.value.form != null)
    }

    @Test
    fun theOwnReviewCanBeEditedAndThenDeleted() {
        val reviews = FakeReviewsRepository()
        val mine = sampleReview().copy(id = "r-mine", stars = 5, text = "Excelente", mine = true)
        reviews.reviews = VenueReviews(4.0, 2, listOf(sampleReview(), mine))
        val vm = ReviewFormViewModel(reviews, session)

        vm.load("v-1")
        assertEquals(
            "r-mine",
            vm.state.value.mine
                ?.id,
        )

        vm.startEditing()
        assertEquals(5, vm.state.value.stars)
        vm.edit(vm.state.value.copy(stars = 3, text = "Bien, pero tardaron"))
        vm.publish("v-1", "b-1")

        assertEquals(Triple("r-mine", 3, "Bien, pero tardaron"), reviews.updated.single())
        assertTrue(reviews.created.isEmpty())
        assertEquals(ReviewOutcome.UPDATED, vm.state.value.outcome)
        assertEquals(
            3,
            vm.state.value.mine
                ?.stars,
        )

        vm.delete()

        assertEquals(listOf("r-mine"), reviews.deleted)
        assertNull(vm.state.value.mine)
        assertEquals(ReviewOutcome.DELETED, vm.state.value.outcome)
    }

    @Test
    fun withoutAnOwnReviewPublishingCreatesOne() {
        val reviews = FakeReviewsRepository()
        val vm = ReviewFormViewModel(reviews, session)
        vm.load("v-1")
        assertNull(vm.state.value.mine)

        vm.edit(vm.state.value.copy(open = true, stars = 4, text = "Muy bien"))
        vm.publish("v-1", "b-1")

        assertEquals(1, reviews.created.size)
        assertEquals(ReviewOutcome.PUBLISHED, vm.state.value.outcome)
        assertTrue(
            vm.state.value.mine
                ?.mine == true,
        )
    }

    private fun event(id: String) =
        ClientEvent(
            id,
            "Boda",
            QuoteEventType.entries.first(),
            LocalDate.of(2027, 3, 20),
            100,
            BigDecimal("50000"),
            6,
            null,
            null,
        )

    private fun gig(id: String) =
        Gig(id, "Boda Ana", "Ana", "Jardín", LocalDate.of(2027, 3, 20), LocalTime.of(18, 0), LocalTime.of(23, 0))
}

private class GigProviders(
    initial: List<Gig>,
) : ProvidersRepository {
    val list = initial.toMutableList()
    val deleted = mutableListOf<String>()
    var deleteResult: AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun catalog(category: ProviderCategory?): AppResult<List<Provider>> =
        AppResult.Success(emptyList())

    override suspend fun provider(id: String): AppResult<Provider> = AppResult.Failure(AppError.NotFound)

    override suspend fun reviews(providerId: String): AppResult<VenueReviews> = AppResult.Failure(AppError.NotFound)

    override suspend fun mine(): AppResult<Provider?> = AppResult.Success(null)

    override suspend fun create(draft: ProviderDraft): AppResult<Provider> = AppResult.Failure(AppError.NotFound)

    override suspend fun update(draft: ProviderDraft): AppResult<Provider> = AppResult.Failure(AppError.NotFound)

    override suspend fun publish(): AppResult<Provider> = AppResult.Failure(AppError.NotFound)

    override suspend fun gigs(): AppResult<List<Gig>> = AppResult.Success(list.toList())

    override suspend fun saveGig(gig: Gig): AppResult<Gig> = AppResult.Success(gig)

    override suspend fun deleteGig(id: String): AppResult<Unit> {
        val result = deleteResult
        if (result is AppResult.Success) {
            deleted += id
            list.removeAll { it.id == id }
        }
        return result
    }
}
