package mx.virgo.app.ui.recover

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.ForgotPasswordUseCase
import mx.virgo.core.domain.RecoveryError
import mx.virgo.core.domain.ResetPasswordUseCase
import mx.virgo.core.domain.ValidateEmailUseCase
import mx.virgo.core.domain.ValidateRecoveryUseCase
import mx.virgo.core.testing.FakeRecoveryRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** 004 T405: el ViewModel usa `password/forgot` y `password/reset` (con correo) del backend. */
class RecoverViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRecoveryRepository()

    private fun viewModel() =
        RecoverViewModel(
            ValidateEmailUseCase(),
            ForgotPasswordUseCase(repository),
            ResetPasswordUseCase(repository),
            ValidateRecoveryUseCase(),
        )

    private fun RecoverViewModel.fill(
        code: String = "123456",
        password: String = "password1",
        confirm: String = password,
    ) {
        onCodeChange(code)
        onPasswordChange(password)
        onConfirmChange(confirm)
    }

    @Test
    fun emailValidityUpdatesOnChange() {
        val viewModel = viewModel()
        assertFalse(viewModel.state.value.emailValid)
        viewModel.onEmailChange("ana@mail.com")
        assertTrue(viewModel.state.value.emailValid)
        viewModel.onEmailChange("not-an-email")
        assertFalse(viewModel.state.value.emailValid)
    }

    @Test
    fun sendCodeDoesNothingWithInvalidEmail() {
        val viewModel = viewModel()
        viewModel.onEmailChange("not-an-email")
        viewModel.sendCode()
        assertEquals(0, repository.forgotCalls)
        assertFalse(viewModel.state.value.codeSent)
    }

    @Test
    fun sendCodeCallsServerWithTrimmedEmailAndEmitsSent() =
        runTest {
            val viewModel = viewModel()
            viewModel.events.test {
                viewModel.onEmailChange(" ana@mail.com ")
                viewModel.sendCode()
                assertEquals(RecoverEvent.Sent, awaitItem())
                assertEquals("ana@mail.com", repository.lastEmail)
                assertTrue(viewModel.state.value.codeSent)
                assertFalse(viewModel.state.value.sending)
                expectNoEvents()
            }
        }

    @Test
    fun sendCodeFailureStaysOnEmailStepWithError() {
        repository.forgotResult = AppResult.Failure(AppError.Network)
        val viewModel = viewModel()
        viewModel.onEmailChange("ana@mail.com")
        viewModel.sendCode()
        assertFalse(viewModel.state.value.codeSent)
        assertEquals(RecoveryError.NETWORK, viewModel.state.value.stepError)
    }

    @Test
    fun codeChangeKeepsDigitsOnlyAndMaxSix() {
        val viewModel = viewModel()
        viewModel.onCodeChange("12ab3456789")
        assertEquals("123456", viewModel.state.value.code)
    }

    @Test
    fun saveValidatesLocallyBeforeCallingTheServer() {
        val viewModel = viewModel()
        viewModel.onEmailChange("ana@mail.com")
        viewModel.sendCode()
        viewModel.fill(code = "123")
        viewModel.save()
        assertEquals(RecoveryError.WRONG_CODE, viewModel.state.value.stepError)
        viewModel.fill(password = "pass123")
        viewModel.save()
        assertEquals(RecoveryError.SHORT_PASSWORD, viewModel.state.value.stepError)
        viewModel.fill(confirm = "password2")
        viewModel.save()
        assertEquals(RecoveryError.MISMATCH, viewModel.state.value.stepError)
        assertEquals(0, repository.resetCalls)
    }

    @Test
    fun saveSendsEmailCodeAndPasswordAndEmitsDone() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEmailChange("ana@mail.com")
            viewModel.sendCode()
            viewModel.events.test {
                viewModel.fill()
                viewModel.save()
                assertEquals(RecoverEvent.Done, awaitItem())
                assertEquals("ana@mail.com", repository.lastEmail)
                assertEquals("123456", repository.lastCode)
                assertEquals("password1", repository.lastPassword)
                assertNull(viewModel.state.value.stepError)
                expectNoEvents()
            }
        }

    @Test
    fun serverRejectionShowsInvalidCode() {
        repository.resetResult = AppResult.Failure(AppError.Validation(emptyMap()))
        val viewModel = viewModel()
        viewModel.onEmailChange("ana@mail.com")
        viewModel.sendCode()
        viewModel.fill()
        viewModel.save()
        assertEquals(RecoveryError.WRONG_CODE, viewModel.state.value.stepError)
        assertFalse(viewModel.state.value.saving)
    }

    @Test
    fun serverPasswordFieldErrorShowsPasswordRule() {
        repository.resetResult = AppResult.Failure(AppError.Validation(mapOf("password" to listOf("too long"))))
        val viewModel = viewModel()
        viewModel.onEmailChange("ana@mail.com")
        viewModel.sendCode()
        viewModel.fill()
        viewModel.save()
        assertEquals(RecoveryError.SHORT_PASSWORD, viewModel.state.value.stepError)
    }

    @Test
    fun tooManyAttemptsShowsRateLimit() {
        repository.resetResult = AppResult.Failure(AppError.RateLimited)
        val viewModel = viewModel()
        viewModel.onEmailChange("ana@mail.com")
        viewModel.sendCode()
        viewModel.fill()
        viewModel.save()
        assertEquals(RecoveryError.RATE_LIMITED, viewModel.state.value.stepError)
    }
}
