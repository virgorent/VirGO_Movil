package mx.virgo.app.device

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import mx.virgo.app.MainActivity
import mx.virgo.app.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Grupo Visitante (spec 039): la app abre sin sesión y se navega el acceso. */
@RunWith(AndroidJUnit4::class)
class VisitorFlowDeviceTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun pressSystemBack() {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun appOpensOnVisitorHomeWithoutSession() {
        compose.waitForText(text(R.string.guest_brand))
        compose.onNodeWithText(text(R.string.guest_brand)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.guest_login)).assertIsDisplayed()
    }

    @Test
    fun visitorOpensLoginAndReturnsHome() {
        compose.waitForText(text(R.string.guest_login))
        compose.onNodeWithText(text(R.string.guest_login)).performClick()

        compose.waitForText(text(R.string.login_title))
        compose.onNodeWithText(text(R.string.login_submit)).performScrollTo().assertIsDisplayed()

        pressSystemBack()
        compose.waitForText(text(R.string.guest_brand))
        compose.onNodeWithText(text(R.string.guest_login)).assertIsDisplayed()
    }

    @Test
    fun visitorReachesRegisterFromLogin() {
        compose.waitForText(text(R.string.guest_login))
        compose.onNodeWithText(text(R.string.guest_login)).performClick()
        compose.waitForText(text(R.string.login_title))

        compose.onNodeWithText(text(R.string.register_switch_register)).performScrollTo().performClick()

        compose.waitForText(text(R.string.register_title))
        compose.onNodeWithText(text(R.string.field_name)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.field_phone)).performScrollTo().assertIsDisplayed()
    }
}
