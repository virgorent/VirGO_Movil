package mx.virgo.app.device

import android.content.Context
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue

/*
 * Apoyo de la suite en dispositivo físico (spec 039). Las pruebas manejan la app real
 * instalada en el celular, sin dobles: lo que se ve aquí es lo que ve el usuario.
 */

/** Espera para cambios de pantalla locales. */
internal const val SCREEN_TIMEOUT_MS = 10_000L

/** Espera para respuestas de la API real. */
internal const val NETWORK_TIMEOUT_MS = 20_000L

internal val targetContext: Context
    get() = InstrumentationRegistry.getInstrumentation().targetContext

internal fun text(resId: Int): String = targetContext.getString(resId)

/** Etiqueta de logcat con la pantalla que había cuando una espera se agotó. */
internal const val LOG_TAG = "VirGoDeviceTest"

/**
 * Espera, sin dormir el hilo, a que aparezca un texto en pantalla. Si no aparece, deja en
 * logcat (`VirGoDeviceTest`) el árbol de la pantalla para saber qué se mostró en su lugar.
 */
internal fun ComposeTestRule.waitForText(
    value: String,
    timeoutMs: Long = SCREEN_TIMEOUT_MS,
) {
    try {
        waitUntil(timeoutMs) { onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty() }
    } catch (timeout: ComposeTimeoutException) {
        onRoot(useUnmergedTree = true).printToLog(LOG_TAG)
        throw AssertionError("No apareció «$value» en ${timeoutMs / MILLIS_PER_SECOND} s", timeout)
    }
}

private const val MILLIS_PER_SECOND = 1_000L

/** Cuenta de pruebas del rol cliente; nunca se guarda en el repositorio. */
internal data class TestAccount(
    val email: String,
    val password: String,
) {
    override fun toString(): String = "TestAccount(<oculta>)"
}

/**
 * Lee la cuenta de los argumentos de instrumentación `virgoEmail` y `virgoPassword`.
 * Sin ellos, la prueba se omite (no falla): así la suite corre en cualquier celular.
 */
internal fun testAccountOrSkip(): TestAccount {
    val arguments = InstrumentationRegistry.getArguments()
    val email = arguments.getString("virgoEmail").orEmpty()
    val password = arguments.getString("virgoPassword").orEmpty()
    assumeTrue(
        "Sin cuenta de pruebas: define VIRGO_E2E_EMAIL y VIRGO_E2E_PASSWORD antes de correr la suite.",
        email.isNotBlank() && password.isNotBlank(),
    )
    return TestAccount(email, password)
}
