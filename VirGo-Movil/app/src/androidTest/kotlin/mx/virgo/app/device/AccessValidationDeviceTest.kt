package mx.virgo.app.device

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import mx.virgo.app.MainActivity
import mx.virgo.app.R
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Grupo Acceso (spec 039): validaciones de Iniciar sesión y Recuperar contraseña. */
@RunWith(AndroidJUnit4::class)
class AccessValidationDeviceTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openLogin() {
        compose.waitForText(text(R.string.guest_login))
        compose.onNodeWithText(text(R.string.guest_login)).performClick()
        compose.waitForText(text(R.string.login_title))
    }

    private fun type(
        label: Int,
        value: String,
    ) {
        compose.onNodeWithText(text(label)).performScrollTo().performClick()
        compose.onNodeWithText(text(label)).performTextInput(value)
    }

    private fun submit() {
        compose.onNodeWithText(text(R.string.login_submit)).performScrollTo().performClick()
    }

    @Test
    fun emptyLoginShowsFieldErrors() {
        submit()

        compose.waitForText(text(R.string.error_email))
        compose.onAllNodesWithText(text(R.string.error_email)).onFirst().assertExists()
        compose.onAllNodesWithText(text(R.string.error_password_min)).onFirst().assertExists()
    }

    @Test
    fun invalidEmailIsRejectedBeforeCallingTheApi() {
        type(R.string.field_email, "correo-sin-arroba")
        type(R.string.field_password, "Contrasena123")
        submit()

        compose.waitForText(text(R.string.error_email))
        compose.onAllNodesWithText(text(R.string.login_title)).onFirst().assertExists()
    }

    /** Integración con la API real: una cuenta que no existe recibe el error genérico (sin revelar cuál dato falló). */
    @Test
    fun unknownAccountGetsGenericErrorFromTheApi() {
        type(R.string.field_email, "e2e-${UUID.randomUUID()}@example.com")
        type(R.string.field_password, "NoExiste12345")
        submit()

        compose.waitForText(text(R.string.login_error_generic), NETWORK_TIMEOUT_MS)
        compose.onAllNodesWithText(text(R.string.login_title)).onFirst().assertExists()
    }

    @Test
    fun recoverPasswordNeedsAValidEmailBeforeSending() {
        compose.onNodeWithText(text(R.string.login_forgot)).performScrollTo().performClick()
        compose.waitForText(text(R.string.recover_title))

        compose.onNodeWithText(text(R.string.recover_send)).assertIsNotEnabled()
        type(R.string.field_email, "ana@example.com")
        compose.onNodeWithText(text(R.string.recover_send)).assertIsEnabled()
    }
}
