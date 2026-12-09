package mx.virgo.app.ui.help

import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.ContactMessage
import mx.virgo.core.domain.ContactRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** `047`: formulario de contacto. */
class HelpViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeRepo : ContactRepository {
        var result: AppResult<Unit> = AppResult.Success(Unit)
        val sent = mutableListOf<ContactMessage>()

        override suspend fun send(message: ContactMessage): AppResult<Unit> {
            sent += message
            return result
        }
    }

    private val repo = FakeRepo()

    private fun filled() =
        HelpViewModel(repo).apply {
            prefill("Ana", "ana@mail.com")
            onMessage("Necesito ayuda con mi reservación")
        }

    @Test
    fun prefillDoesNotOverwriteTypedValues() {
        val vm = HelpViewModel(repo)
        vm.onName("Luis")
        vm.prefill("Ana", "ana@mail.com")
        assertEquals("Luis", vm.state.value.name)
        assertEquals("ana@mail.com", vm.state.value.email)
    }

    @Test
    fun shortMessageOrBadEmailCannotSend() {
        val vm = HelpViewModel(repo)
        vm.prefill("Ana", "ana@mail.com")
        vm.onMessage("hola")
        assertFalse(vm.state.value.canSend)
        vm.onMessage("Necesito ayuda con mi reservación")
        vm.onEmail("ana")
        assertFalse(vm.state.value.canSend)
    }

    @Test
    fun emailLongerThanTheBackendLimitCannotSend() {
        val vm = HelpViewModel(repo)
        val tooLong = "a".repeat(ContactMessage.EMAIL_MAX) + "@mail.com"
        vm.prefill("Ana", tooLong)
        vm.onMessage("Necesito ayuda con mi reservación")
        assertFalse(vm.state.value.canSend)
        vm.onEmail(tooLong)
        assertEquals(ContactMessage.EMAIL_MAX, vm.state.value.email.length)
    }

    @Test
    fun sendingClearsMessageAndConfirms() {
        val vm = filled()
        vm.send()
        assertTrue(vm.state.value.sent)
        assertEquals("", vm.state.value.message)
        assertEquals("Ana", repo.sent.single().name)
    }

    @Test
    fun notFoundIsAServerErrorAndKeepsTheMessage() {
        repo.result = AppResult.Failure(AppError.NotFound)
        val vm = filled()
        vm.send()
        assertEquals(HelpProblem.SERVER, vm.state.value.problem)
        assertEquals("Necesito ayuda con mi reservación", vm.state.value.message)
    }

    @Test
    fun rateLimitIsExplained() {
        repo.result = AppResult.Failure(AppError.RateLimited)
        val vm = filled()
        vm.send()
        assertEquals(HelpProblem.RATE_LIMITED, vm.state.value.problem)
    }

    @Test
    fun messageIsCappedAtMax() {
        val vm = HelpViewModel(repo)
        vm.onMessage("x".repeat(1500))
        assertEquals(ContactMessage.MESSAGE_MAX, vm.state.value.message.length)
    }
}
