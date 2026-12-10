package com.wearcast.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MotorcyclingTest {
    @Test fun relativeAirflowUsesMeteorologicalWindDirection() {
        val headwind = estimatedRidingAirflow(100.0, 20.0, 0, 0.0)
        val tailwind = estimatedRidingAirflow(100.0, 20.0, 0, 180.0)
        val sidewind = estimatedRidingAirflow(100.0, 20.0, 0, 90.0)
        assertEquals(120.0, headwind.high, 0.001)
        assertEquals(80.0, tailwind.high, 0.001)
        assertEquals(kotlin.math.hypot(100.0, 20.0), sidewind.high, 0.001)
        assertEquals(20.0, requireNotNull(sidewind.crosswind), 0.001)
    }

    @Test fun missingHeadingOrDirectionProducesARange() {
        val unknown = estimatedRidingAirflow(30.0, 60.0, null, 0.0)
        assertEquals(30.0, unknown.low, 0.001)
        assertEquals(90.0, unknown.high, 0.001)
        assertNull(unknown.crosswind)
        assertEquals(unknown, estimatedRidingAirflow(30.0, 60.0, 0, null))
    }
}
