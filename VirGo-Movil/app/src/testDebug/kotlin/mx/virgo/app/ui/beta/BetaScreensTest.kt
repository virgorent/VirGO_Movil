package mx.virgo.app.ui.beta

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import mx.virgo.core.designsystem.theme.VirGoTheme
import mx.virgo.core.domain.Venue
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h800dp")
class BetaScreensTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun emptyCatalogOffersAccountActionsWithoutSamples() {
        var loggedIn = false
        compose.setContent {
            VirGoTheme {
                BetaCatalogContent(
                    BetaCatalogState(loading = false),
                    onRefresh = {},
                    onLogin = { loggedIn = true },
                    onRegister = {},
                )
            }
        }
        compose.onNodeWithText("Aún no hay salones publicados").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Casa Oliva").assertDoesNotExist()
        compose.onNodeWithText("Recorrer pantallas de muestra", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Entrar").performClick()
        compose.runOnIdle { assertTrue(loggedIn) }
    }

    @Test
    fun catalogErrorAllowsRetryWithoutPretendingToBeEmpty() {
        var retried = false
        compose.setContent {
            VirGoTheme {
                BetaCatalogContent(
                    BetaCatalogState(loading = false, failed = true),
                    onRefresh = { retried = true },
                )
            }
        }
        compose.onNodeWithText("No pudimos cargar los salones").assertIsDisplayed()
        compose.onNodeWithText("Aún no hay salones publicados").assertDoesNotExist()
        compose.onNodeWithText("Volver a intentar").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(retried) }
    }

    @Test
    fun catalogLoadingDoesNotClaimItIsEmpty() {
        compose.setContent {
            VirGoTheme { BetaCatalogContent(BetaCatalogState(), onRefresh = {}) }
        }
        compose.onNodeWithText("Cargando salones…").assertIsDisplayed()
        compose.onNodeWithText("Aún no hay salones publicados").assertDoesNotExist()
        compose.onNodeWithText("Volver a intentar").assertDoesNotExist()
    }

    @Test
    fun realCatalogDoesNotInventMissingCapacityOrOfferTransactions() {
        val venue = Venue("real-id", "Publicado por API", null, "Centro", 0, 0.0, 0, null, null)
        compose.setContent {
            VirGoTheme {
                BetaCatalogContent(BetaCatalogState(loading = false, venues = listOf(venue)), onRefresh = {})
            }
        }
        compose.onNodeWithText("Publicado por API").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hasta 0 personas").assertDoesNotExist()
        // `059` RF-05: sin etiqueta «Próximamente» en las tarjetas.
        compose.onNodeWithText("Próximamente").assertDoesNotExist()
        compose.onNodeWithText("Reservar").assertDoesNotExist()
    }
}
