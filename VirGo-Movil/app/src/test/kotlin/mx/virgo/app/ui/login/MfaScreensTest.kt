package mx.virgo.app.ui.login

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.fakeSessionRepository
import mx.virgo.app.ui.account.MfaSettingsSection
import mx.virgo.app.ui.account.MfaSettingsViewModel
import mx.virgo.core.common.AppResult
import mx.virgo.core.designsystem.theme.VirGoTheme
import mx.virgo.core.domain.MfaSettingsRepository
import mx.virgo.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `066`: pantalla del código en el login y sección de Perfil. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h800dp")
class MfaScreensTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val compose = createComposeRule()

    private var resends = 0
    private var cancels = 0

    private fun showCode(step: MfaStep) {
        compose.setContent {
            VirGoTheme {
                MfaCodeContent(
                    email = "cesar@gmail.com",
                    step = step,
                    actions = MfaActions({}, {}, { resends++ }, { cancels++ }),
                )
            }
        }
    }

    @Test
    fun codeStepShowsTheMaskedEmailAndTheCountdown() {
        showCode(MfaStep(token = "t", resendIn = 42))

        compose.onNodeWithText("Te mandamos un código de 6 dígitos a ce•••@gmail.com.").assertIsDisplayed()
        compose.onNodeWithText("Reenviar código en 42 s").assertIsNotEnabled()
        compose.onNodeWithText("Verificar").assertIsNotEnabled()
    }

    @Test
    fun wrongCodeIsAnnouncedAndResendIsAvailableAfterTheWait() {
        showCode(MfaStep(token = "t", error = MfaError.CODE_INVALID, resendIn = 0))

        compose.onNodeWithText("El código no es válido.").assertIsDisplayed()
        compose
            .onNodeWithText("Reenviar código")
            .assertIsEnabled()
            .performClick()
        compose.onNodeWithText("Volver a iniciar sesión").performClick()
        assertEquals(1, resends)
        assertEquals(1, cancels)
    }

    @Test
    fun completeCodeEnablesVerify() {
        showCode(MfaStep(token = "t", code = "123456"))

        compose.onNodeWithText("Verificar").assertIsEnabled()
    }

    @Test
    fun profileSectionShowsTheStateAndOpensTheEnableDialog() {
        val viewModel = MfaSettingsViewModel(AlwaysOk, fakeSessionRepository(FakeSessionTokenStore()))
        compose.setContent { VirGoTheme { MfaSettingsSection(enabled = false, onChanged = {}, viewModel = viewModel) } }

        compose.onNodeWithText("Verificación en dos pasos").assertIsDisplayed()
        compose.onNodeWithText("Desactivada").assertIsDisplayed()
        compose.onNodeWithText("Verificación en dos pasos").performClick()
        compose.onNodeWithText("Activar verificación en dos pasos").assertIsDisplayed()
    }

    @Test
    fun enabledProfileSectionAsksForThePasswordToDisable() {
        val viewModel = MfaSettingsViewModel(AlwaysOk, fakeSessionRepository(FakeSessionTokenStore()))
        compose.setContent { VirGoTheme { MfaSettingsSection(enabled = true, onChanged = {}, viewModel = viewModel) } }

        compose.onNodeWithText("Activada").assertIsDisplayed()
        compose.onNodeWithText("Verificación en dos pasos").performClick()
        compose.onNodeWithText("Desactivar verificación en dos pasos").assertIsDisplayed()
    }

    private object AlwaysOk : MfaSettingsRepository {
        override suspend fun enable() = AppResult.Success(Unit)

        override suspend fun confirm(code: String) = AppResult.Success(Unit)

        override suspend fun disable(password: String) = AppResult.Success(Unit)
    }
}
