package mx.virgo.core.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import mx.virgo.core.designsystem.theme.VirGoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class VirGoRefreshContainerTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun accessibleActionWorksWithContentEmptyAndErrorStates() {
        val content = mutableStateOf("Lista cargada")
        var refreshes = 0
        compose.setContent {
            VirGoTheme {
                VirGoRefreshContainer(false, { refreshes++ }) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        if (content.value.isNotEmpty()) Text(content.value)
                    }
                }
            }
        }
        listOf("Lista cargada", "", "No se pudo cargar").forEach { state ->
            compose.runOnIdle { content.value = state }
            compose
                .onNodeWithText("Actualizar")
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
                .performClick()
        }
        compose.runOnIdle { assertEquals(3, refreshes) }
    }

    @Test
    fun refreshingDisablesAlternativeUntilSuccessFailureOrCancellationClearsState() {
        val refreshing = mutableStateOf(true)
        var refreshes = 0
        compose.setContent {
            VirGoTheme {
                VirGoRefreshContainer(refreshing.value, { refreshes++ }) { Text("Contenido anterior") }
            }
        }
        compose.onNodeWithText("Actualizando").assertIsNotEnabled()
        compose.onNodeWithText("Contenido anterior").assertIsDisplayed()
        compose.runOnIdle { refreshing.value = false }
        compose.onNodeWithText("Actualizar").performClick()
        compose.runOnIdle { assertEquals(1, refreshes) }
    }

    @Test
    fun gestureUsesExistingPageScrollWithLoadedEmptyAndErrorContent() {
        val content = mutableStateOf("Lista cargada")
        var refreshes = 0
        compose.setContent {
            VirGoTheme {
                VirGoRefreshContainer(false, { refreshes++ }) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .testTag("pageScroll")
                            .verticalScroll(rememberScrollState()),
                    ) {
                        if (content.value.isNotEmpty()) Text(content.value)
                    }
                }
            }
        }
        listOf("Lista cargada", "", "No se pudo cargar").forEach { state ->
            var previous = 0
            compose.runOnIdle {
                content.value = state
                previous = refreshes
            }
            compose.onNodeWithTag("pageScroll").performTouchInput { swipeDown() }
            compose.runOnIdle { assertTrue(refreshes > previous) }
        }
    }
}
