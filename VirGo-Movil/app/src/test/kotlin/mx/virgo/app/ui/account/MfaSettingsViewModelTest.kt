package mx.virgo.app.ui.account

import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.fakeSessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.MfaSettingsRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** `066` RF-10 y RF-11. */
class MfaSettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeMfaSettings()
    private var changed = 0

    private fun viewModel() = MfaSettingsViewModel(repository, fakeSessionRepository(FakeSessionTokenStore()))

    @Test
    fun enableSendsTheCodeAndConfirmActivates() {
        val viewModel = viewModel()

        viewModel.startEnable()
        assertEquals(MfaDialog.ENABLE, viewModel.state.value.dialog)
        viewModel.code("65 43 21")
        viewModel.confirm { changed++ }

        assertEquals("654321", repository.lastCode)
        assertNull(viewModel.state.value.dialog)
        assertEquals(MfaNotice.ENABLED, viewModel.state.value.notice)
        assertEquals(1, changed)
    }

    @Test
    fun enableTooSoonAsksToWait() {
        repository.enableResult = AppResult.Failure(AppError.RateLimited)
        val viewModel = viewModel()

        viewModel.startEnable()

        assertNull(viewModel.state.value.dialog)
        assertEquals(MfaNotice.WAIT, viewModel.state.value.notice)
    }

    @Test
    fun wrongCodeKeepsTheDialogAndFiveFailuresClosesIt() {
        val viewModel = viewModel()
        viewModel.startEnable()
        viewModel.code("000000")
        repository.confirmResult = AppResult.Failure(AppError.Validation(mapOf("code" to listOf("no"))))

        viewModel.confirm { changed++ }
        assertEquals(MfaDialog.ENABLE, viewModel.state.value.dialog)
        assertEquals(MfaNotice.CODE_INVALID, viewModel.state.value.notice)

        repository.confirmResult = AppResult.Failure(AppError.RateLimited)
        viewModel.code("111111")
        viewModel.confirm { changed++ }
        assertNull(viewModel.state.value.dialog)
        assertEquals(MfaNotice.TOO_MANY_ATTEMPTS, viewModel.state.value.notice)
        assertEquals(0, changed)
    }

    @Test
    fun incompleteCodeIsNotSent() {
        val viewModel = viewModel()
        viewModel.startEnable()
        viewModel.code("12")

        viewModel.confirm { changed++ }

        assertNull(repository.lastCode)
        assertEquals(MfaNotice.CODE_INVALID, viewModel.state.value.notice)
    }

    @Test
    fun disableNeedsTheRightPassword() {
        val viewModel = viewModel()
        viewModel.startDisable()
        viewModel.password("mala1234")
        repository.disableResult = AppResult.Failure(AppError.Validation(mapOf("password" to listOf("no"))))

        viewModel.disable { changed++ }
        assertEquals(MfaNotice.PASSWORD_WRONG, viewModel.state.value.notice)
        assertEquals("", viewModel.state.value.password)

        repository.disableResult = AppResult.Success(Unit)
        viewModel.password("secret12")
        viewModel.disable { changed++ }
        assertEquals(MfaNotice.DISABLED, viewModel.state.value.notice)
        assertEquals(1, changed)
    }

    @Test
    fun stateNeverPrintsTheCodeOrThePassword() {
        val viewModel = viewModel()
        viewModel.startDisable()
        viewModel.password("secreta-9")

        assertFalse(
            viewModel.state.value
                .toString()
                .contains("secreta-9"),
        )
    }

    private class FakeMfaSettings : MfaSettingsRepository {
        var enableResult: AppResult<Unit> = AppResult.Success(Unit)
        var confirmResult: AppResult<Unit> = AppResult.Success(Unit)
        var disableResult: AppResult<Unit> = AppResult.Success(Unit)
        var lastCode: String? = null

        override suspend fun enable() = enableResult

        override suspend fun confirm(code: String): AppResult<Unit> {
            lastCode = code
            return confirmResult
        }

        override suspend fun disable(password: String) = disableResult
    }
}
