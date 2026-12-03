package mx.virgo.app.ui.verify

import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.EmailVerificationRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** `045`: confirmar el correo con el código del registro. */
class VerifyEmailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeRepo : EmailVerificationRepository {
        var verifyResult: AppResult<Unit> = AppResult.Success(Unit)
        var requestResult: AppResult<Unit> = AppResult.Success(Unit)
        var requests = 0
        val verified = mutableListOf<Pair<String, String>>()

        override suspend fun verify(
            email: String,
            code: String,
        ): AppResult<Unit> {
            verified += email to code
            return verifyResult
        }

        override suspend fun requestCode(email: String): AppResult<Unit> {
            requests++
            return requestResult
        }
    }

    private val repo = FakeRepo()

    private fun viewModel() = VerifyEmailViewModel(repo).apply { start("ana@mail.com") }

    @Test
    fun codeKeepsOnlySixDigits() {
        val vm = viewModel()
        vm.onCodeChange("12a3 4567")
        assertEquals("123456", vm.state.value.code)
        assertTrue(vm.state.value.canVerify)
    }

    @Test
    fun shortCodeCannotVerify() {
        val vm = viewModel()
        vm.onCodeChange("123")
        vm.verify()
        assertFalse(vm.state.value.canVerify)
        assertTrue(repo.verified.isEmpty())
    }

    @Test
    fun rightCodeMarksVerified() {
        val vm = viewModel()
        vm.onCodeChange("654321")
        vm.verify()
        assertTrue(vm.state.value.verified)
        assertEquals("ana@mail.com" to "654321", repo.verified.single())
    }

    @Test
    fun wrongCodeShowsWrongCode() {
        repo.verifyResult = AppResult.Failure(AppError.Validation(emptyMap()))
        val vm = viewModel()
        vm.onCodeChange("000000")
        vm.verify()
        assertEquals(VerifyProblem.WRONG_CODE, vm.state.value.problem)
        assertFalse(vm.state.value.verified)
    }

    @Test
    fun networkErrorShowsNetwork() {
        repo.verifyResult = AppResult.Failure(AppError.Network)
        val vm = viewModel()
        vm.onCodeChange("000000")
        vm.verify()
        assertEquals(VerifyProblem.NETWORK, vm.state.value.problem)
    }

    @Test
    fun resendWithoutBackendEndpointSaysUnavailable() {
        repo.requestResult = AppResult.Failure(AppError.NotFound)
        val vm = viewModel()
        vm.resend()
        assertEquals(VerifyProblem.RESEND_UNAVAILABLE, vm.state.value.problem)
    }

    @Test
    fun resendSuccessClearsCode() {
        val vm = viewModel()
        vm.onCodeChange("111")
        vm.resend()
        assertTrue(vm.state.value.resent)
        assertEquals("", vm.state.value.code)
    }

    @Test
    fun afterRegisterDoesNotAskForAnotherCode() {
        val vm = viewModel()
        assertEquals(0, repo.requests)
        assertTrue(vm.state.value.codeSent)
    }

    @Test
    fun fromProfileAsksForACodeOnOpen() {
        val vm = VerifyEmailViewModel(repo).apply { start("ana@mail.com", requestCode = true) }
        assertEquals(1, repo.requests)
        assertTrue(vm.state.value.codeSent)
        assertTrue(vm.state.value.resent)
    }

    @Test
    fun fromProfileWithoutResendSaysNoCodeWasSent() {
        repo.requestResult = AppResult.Failure(AppError.NotFound)
        val vm = VerifyEmailViewModel(repo).apply { start("ana@mail.com", requestCode = true) }
        assertFalse(vm.state.value.codeSent)
        assertEquals(VerifyProblem.RESEND_UNAVAILABLE, vm.state.value.problem)
    }
}
