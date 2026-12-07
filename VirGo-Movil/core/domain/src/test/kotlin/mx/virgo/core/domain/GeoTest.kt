package mx.virgo.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoTest {
    @Test
    fun distanceBetweenQueretaroCentroAndJuriquillaIsAboutFifteenKm() {
        val centro = GeoPoint(20.5888, -100.3899)
        val juriquilla = GeoPoint(20.7086, -100.4517)
        val km = Distance.km(centro, juriquilla)
        assertTrue("Distancia fuera de rango: $km", km in 14.0..16.0)
    }

    @Test
    fun samePointIsZero() {
        val point = GeoPoint(20.0, -100.0)
        assertEquals(0.0, Distance.km(point, point), 0.0001)
    }

    @Test
    fun roundsToHalfKilometre() {
        assertEquals(3.0, Distance.roundedKm(3.2)!!, 0.0)
        assertEquals(3.5, Distance.roundedKm(3.3)!!, 0.0)
        assertEquals(0.5, Distance.roundedKm(0.4)!!, 0.0)
        assertNull(Distance.roundedKm(Double.NaN))
        assertNull(Distance.roundedKm(-1.0))
    }

    @Test
    fun zoneMatchesIgnoringCaseAndAccents() {
        val zones = listOf("Juriquilla", "El Marqués", "Centro")
        assertEquals("El Marqués", matchZone(listOf("Fracc. X", "el marques"), zones))
        assertEquals("Juriquilla", matchZone(listOf("JURIQUILLA", "Querétaro"), zones))
        assertNull(matchZone(listOf("Satélite"), zones))
    }

    @Test
    fun invalidCoordinatesAreRejected() {
        assertNull(geoPointOrNull(null, 1.0))
        assertNull(geoPointOrNull(91.0, 1.0))
        assertNull(geoPointOrNull(Double.NaN, 1.0))
        assertEquals(GeoPoint(20.0, -100.0), geoPointOrNull(20.0, -100.0))
    }

    @Test
    fun directionsUseCoordinatesFirstThenAddress() {
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=20.5%2C-100.4",
            directionsUrl(GeoPoint(20.5, -100.4), "Av. Uno 1"),
        )
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=Av.+Uno+1%2C+Quer%C3%A9taro",
            directionsUrl(null, " Av. Uno 1, Querétaro "),
        )
        assertNull(directionsUrl(null, "  "))
    }

    @Test
    fun inMemoryStartPointCanBeClearedAndLookupNoneIsUnavailable() =
        kotlinx.coroutines.test.runTest {
            val store = StartPointStore.InMemory()
            store.save(StartPoint("Satélite", GeoPoint(19.5, -99.2)))
            assertEquals("Satélite", store.load()?.label)
            store.clear()
            assertNull(store.load())
            assertEquals(AddressSearch.Unavailable, AddressLookup.NONE.search("x"))
        }
}

/** `052` RF-04: zona por nombre o por cercanía. */
class ZoneForTest {
    @Test
    fun matchingAreaNameWins() {
        assertEquals("Corregidora", zoneFor(GeoPoint(20.70, -100.45), listOf("El Pueblito", "Corregidora")))
    }

    @Test
    fun otherwiseTheNearestZoneIsUsed() {
        assertEquals("Juriquilla", zoneFor(GeoPoint(20.705, -100.455)))
        assertEquals("Centro", zoneFor(GeoPoint(20.592, -100.393), listOf("Querétaro")))
        assertEquals("El Marqués", zoneFor(GeoPoint(20.61, -100.31)))
    }

    @Test
    fun everyBackendZoneHasACenter() {
        assertEquals(VenueCatalogs.zones.toSet(), ZONE_CENTERS.keys)
    }
}
