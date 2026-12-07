package mx.virgo.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NearbyQueryTest {
    @Test
    fun coordinatesAreRoundedToTwoDecimals() {
        val query = NearbyQuery.of(20.58789, -100.38321)!!
        assertEquals(20.59, query.latitude, 0.0)
        assertEquals(-100.38, query.longitude, 0.0)
        assertEquals(NearbyQuery.DEFAULT_RADIUS_KM, query.radiusKm, 0.0)
    }

    @Test
    fun radiusStaysWithinBackendLimits() {
        assertEquals(0.5, NearbyQuery.of(20.0, -100.0, 0.1)!!.radiusKm, 0.0)
        assertEquals(50.0, NearbyQuery.of(20.0, -100.0, 80.0)!!.radiusKm, 0.0)
        assertEquals(25.0, NearbyQuery.of(20.0, -100.0, 25.0)!!.radiusKm, 0.0)
    }

    @Test
    fun invalidCoordinatesAreRejected() {
        assertNull(NearbyQuery.of(91.0, 0.0))
        assertNull(NearbyQuery.of(0.0, -181.0))
        assertNull(NearbyQuery.of(Double.NaN, 0.0))
    }
}
