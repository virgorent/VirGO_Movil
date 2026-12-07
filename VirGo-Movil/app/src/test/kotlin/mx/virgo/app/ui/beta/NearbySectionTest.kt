package mx.virgo.app.ui.beta

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import mx.virgo.app.location.Coordinates
import mx.virgo.core.designsystem.theme.VirGoTheme
import mx.virgo.core.domain.Venue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w393dp-h2000dp")
class NearbySectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val near = Venue("near", "Jardín Cerca", null, "Juriquilla", 100, 0.0, 0, 20.58, -100.38, distanceKm = 2.44)
    private val noCoords = Venue("far", "Sin coordenadas", null, "Centro", 80, 0.0, 0, null, null, distanceKm = 7.0)
    private var mapPinsShown: List<MapPin>? = null

    private fun show(
        state: BetaCatalogState,
        actions: NearbyActions = NearbyActions(),
    ) {
        compose.setContent {
            CompositionLocalProvider(
                LocalNearbyMap provides { pins, _, _, modifier -> mapPinsShown = pins.also { Box(modifier) } },
            ) {
                VirGoTheme { BetaCatalogContent(state, onRefresh = {}, onOpenVenue = {}, nearby = actions) }
            }
        }
    }

    @Test
    fun onlyVenuesWithCoordinatesBecomePins() {
        assertEquals(listOf(MapPin("near", 20.58, -100.38)), mapPins(listOf(near, noCoords)))
    }

    @Test
    fun activeNearbyShowsDistanceRadiusAndMap() {
        show(
            BetaCatalogState(
                loading = false,
                venues = listOf(near, noCoords),
                nearby = NearbyStatus.ACTIVE,
                userLocation = Coordinates(20.59, -100.38),
            ),
        )
        compose.onNodeWithText("25 km").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("a ~2.5 km", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Mapa con 1 salones cercanos", substring = true).assertIsDisplayed()
        assertEquals(1, mapPinsShown?.size)
    }

    @Test
    fun nearMeChipStartsSearchAndUnavailableShowsNotice() {
        var asked = 0
        show(
            BetaCatalogState(
                loading = false,
                venues = listOf(noCoords),
                nearby = NearbyStatus.UNAVAILABLE,
            ),
            NearbyActions(onNearMe = {
                asked++
            }),
        )
        compose.onNodeWithText("No pudimos usar tu ubicación", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cerca de mí").performClick()
        assertEquals(1, asked)
        assertEquals(null, mapPinsShown)
    }

    @Test
    fun radiusChipReportsSelection() {
        var chosen = 0.0
        show(
            BetaCatalogState(loading = false, venues = listOf(near), nearby = NearbyStatus.ACTIVE),
            NearbyActions(onRadius = { chosen = it }),
        )
        compose.onNodeWithText("50 km").performScrollTo().performClick()
        assertEquals(50.0, chosen, 0.0)
    }
}
