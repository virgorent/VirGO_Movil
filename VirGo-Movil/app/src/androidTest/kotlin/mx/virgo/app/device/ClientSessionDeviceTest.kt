package mx.virgo.app.device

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
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Grupo Sesión del cliente (spec 039), contra la API real. Necesita una cuenta de pruebas con
 * rol cliente; sin ella las pruebas se omiten.
 */
@RunWith(AndroidJUnit4::class)
class ClientSessionDeviceTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun logIn(account: TestAccount) {
        compose.waitForText(text(R.string.guest_login))
        compose.onNodeWithText(text(R.string.guest_login)).performClick()
        compose.waitForText(text(R.string.login_title))

        compose.onNodeWithText(text(R.string.field_email)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.field_email)).performTextInput(account.email)
        compose.onNodeWithText(text(R.string.field_password)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.field_password)).performTextInput(account.password)
        compose.onNodeWithText(text(R.string.login_submit)).performScrollTo().performClick()

        compose.waitForText(text(R.string.demo_title_explore), NETWORK_TIMEOUT_MS)
    }

    private fun openTab(title: Int) {
        compose.onAllNodesWithText(text(title)).onFirst().performClick()
        compose.waitForIdle()
    }

    @Test
    fun clientLogsInBrowsesTabsAndLogsOutThroughTheApi() {
        logIn(testAccountOrSkip())

        openTab(R.string.demo_title_event)
        compose.waitForText(text(R.string.demo_title_explore))
        openTab(R.string.demo_title_favorites)
        openTab(R.string.demo_title_profile)

        // Cerrar sesión llama a POST /api/v1/auth/logout y vuelve al inicio de visitante.
        compose.onNodeWithText(text(R.string.beta_local_logout)).performScrollTo().performClick()
        compose.waitForText(text(R.string.guest_login), NETWORK_TIMEOUT_MS)
    }

    @Test
    fun sessionSurvivesClosingAndReopeningTheApp() {
        logIn(testAccountOrSkip())

        // Recrea la actividad como si el sistema la cerrara; la sesión se lee del almacenamiento cifrado.
        compose.activityRule.scenario.recreate()

        compose.waitForText(text(R.string.demo_title_explore), NETWORK_TIMEOUT_MS)
        assertEquals(0, compose.onAllNodesWithText(text(R.string.guest_login)).fetchSemanticsNodes().size)
    }

    @Test
    fun tokenIsNeverStoredInPlainText() {
        logIn(testAccountOrSkip())

        val dataDir = targetContext.dataDir
        val leaks =
            dataDir
                .walkTopDown()
                .filter { it.isFile && it.length() in 1..MAX_SCANNED_BYTES }
                .filter { file -> file.containsPlainJwt() }
                .map { it.relativeTo(dataDir).path }
                .toList()

        assertEquals("Archivos con un JWT legible: $leaks", emptyList<String>(), leaks)
    }

    private fun File.containsPlainJwt(): Boolean =
        runCatching { readBytes().decodeToString().contains(JWT_HEADER) }.getOrDefault(false)

    private companion object {
        /** Inicio de `{"alg":` en Base64URL, con el que empieza todo JWT. */
        const val JWT_HEADER = "eyJhbGciOi"
        const val MAX_SCANNED_BYTES = 2L * 1024 * 1024
    }
}
