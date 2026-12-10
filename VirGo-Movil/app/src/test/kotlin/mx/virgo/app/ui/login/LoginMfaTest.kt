package mx.virgo.app.ui.login

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.fakeSessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.LoginOutcome
import mx.virgo.core.domain.LoginUseCase
import mx.virgo.core.domain.MfaRules
import mx.virgo.core.domain.ValidateEmailUseCase
import mx.virgo.core.domain.ValidateLoginFormUseCase
import mx.virgo.core.testing.FakeAuthRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** `066` RF-01 a RF-07: el paso del código en el login. */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginMfaTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository().apply { challenge = LoginOutcome.MfaChallenge(TOKEN, 600L) }
    private val tokenStore = FakeSessionTokenStore()

    private val scheduler: TestCoroutineScheduler get() = mainDispatcherRule.testDispatcher.scheduler

    private fun challenged(): LoginViewModel {
        val viewModel =
            LoginViewModel(
                ValidateLoginFormUseCase(ValidateEmailUseCase()),
                LoginUseCase(repository),
                fakeSessionRepository(tokenStore),
            )
        viewModel.onEmailChange("ana@mail.com")
        viewModel.onPasswordChange("secret12")
        viewModel.submit()
        return viewModel
    }

    @Test
    fun challengeOpensTheCodeStepWithoutSavingASession() {
        val state = challenged().state.value

        assertNotNull(state.mfa)
        assertFalse(state.loggedIn)
        assertFalse(state.isLoading)
        assertEquals(0, tokenStore.saveCalls)
        assertEquals(MfaRules.RESEND_SECONDS, state.mfa!!.resendIn)
    }

    @Test
    fun sixDigitsVerifyAndSaveTheSession() {
        val viewModel = challenged()

        viewModel.onMfaCodeChange("12 34-56")

        assertEquals("123456", repository.lastVerifyCode)
        assertEquals(TOKEN, repository.lastVerifyToken)
        val state = viewModel.state.value
        assertTrue(state.loggedIn)
        assertNull(state.mfa)
        assertEquals(1, tokenStore.saveCalls)
    }

    @Test
    fun incompleteCodeDoesNotVerify() {
        val viewModel = challenged()

        viewModel.onMfaCodeChange("123")
        viewModel.verifyMfa()

        assertEquals(0, repository.verifyCalls)
        assertEquals(
            "123",
            viewModel.state.value.mfa
                ?.code,
        )
    }

    @Test
    fun wrongCodeStaysOnTheStepAndAllowsRetry() {
        repository.verifyResult =
            AppResult.Failure(AppError.Validation(mapOf("code" to listOf("El código no es válido."))))
        val viewModel = challenged()

        viewModel.onMfaCodeChange("000000")

        val step = viewModel.state.value.mfa!!
        assertEquals(MfaError.CODE_INVALID, step.error)
        assertEquals("", step.code)
        assertFalse(step.busy)
        assertEquals(0, tokenStore.saveCalls)
    }

    @Test
    fun tooManyAttemptsReturnsToTheFormKeepingTheEmail() {
        repository.verifyResult = AppResult.Failure(AppError.RateLimited)
        val viewModel = challenged()

        viewModel.onMfaCodeChange("000000")

        val state = viewModel.state.value
        assertNull(state.mfa)
        assertEquals(MfaError.TOO_MANY_ATTEMPTS, state.mfaNotice)
        assertEquals("ana@mail.com", state.email)
        assertEquals("", state.password)
    }

    @Test
    fun expiredChallengeReturnsToTheForm() {
        repository.verifyResult = AppResult.Failure(AppError.Unauthorized)
        val viewModel = challenged()

        viewModel.onMfaCodeChange("000000")

        assertNull(viewModel.state.value.mfa)
        assertEquals(MfaError.EXPIRED, viewModel.state.value.mfaNotice)
    }

    @Test
    fun resendWaitsSixtySecondsAndThenRestartsTheCountdown() {
        val viewModel = challenged()

        viewModel.resendMfa()
        assertEquals(0, repository.resendCalls)

        scheduler.advanceTimeBy(MfaRules.RESEND_SECONDS * 1_000L + 1)
        assertEquals(
            0,
            viewModel.state.value.mfa
                ?.resendIn,
        )
        viewModel.resendMfa()

        assertEquals(1, repository.resendCalls)
        val step = viewModel.state.value.mfa!!
        assertTrue(step.resent)
        assertEquals(MfaRules.RESEND_SECONDS, step.resendIn)
    }

    @Test
    fun rateLimitedResendWaitsAgain() {
        repository.resendResult = AppResult.Failure(AppError.RateLimited)
        val viewModel = challenged()
        scheduler.advanceTimeBy(MfaRules.RESEND_SECONDS * 1_000L + 1)

        viewModel.resendMfa()

        val step = viewModel.state.value.mfa!!
        assertEquals(MfaError.RESEND_LIMIT, step.error)
        assertEquals(MfaRules.RESEND_SECONDS, step.resendIn)
    }

    @Test
    fun cancelForgetsTheChallenge() {
        val viewModel = challenged()

        viewModel.cancelMfa()

        assertNull(viewModel.state.value.mfa)
        assertNull(viewModel.state.value.mfaNotice)
        assertEquals(0, tokenStore.saveCalls)
    }

    /** CA-07: el reto y el código no aparecen al imprimir el estado. */
    @Test
    fun stateNeverPrintsTheChallengeOrTheCode() {
        val viewModel = challenged()
        viewModel.onMfaCodeChange("12345")

        val printed = viewModel.state.value.toString()

        assertFalse(printed.contains(TOKEN))
        assertFalse(printed.contains("12345"))
    }

    @Test
    fun maskedEmailKeepsTheDomain() {
        assertEquals("ce•••@gmail.com", maskEmail("cesar@gmail.com"))
        assertEquals("a•••@b.mx", maskEmail("a@b.mx"))
        assertEquals("sin-arroba", maskEmail("sin-arroba"))
    }

    private companion object {
        const val TOKEN = "Zm9vYmFyYmF6cXV4Zm9vYmFyYmF6cXV4Zm9vYmFyYmF6"
    }
}
