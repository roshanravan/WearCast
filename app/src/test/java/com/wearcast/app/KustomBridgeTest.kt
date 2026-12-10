package com.wearcast.app

import java.io.File
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class KustomBridgeTest {
    @Test fun weatherAndClothingCanBeSharedIndependently() {
        val now = Instant.parse("2026-12-10T10:00:00Z")
        val cached = CachedWeather("""{"timezone":"UTC","current":{"temperature_2m":4.1}}""", -1, now.toEpochMilli())
        val catalog = MasterCatalog.read(
            listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
                .first(File::isFile).readText()
        )
        val city = Place("Test city", 40.0, -70.0)
        val request = ActivityRequest(ActivityProfile.CYCLING)
        val weather = kustomValues(city, cached, catalog, request, weather = true, clothing = false, now = now)
        assertEquals("4.1", weather["temp_c"])
        assertFalse(weather.containsKey("outfit"))
        val clothes = kustomValues(city, cached, catalog, request, weather = false, clothing = true, now = now)
        assertEquals("Cycling", clothes["activity"])
        assertFalse(clothes.containsKey("city"))
        val stale = kustomValues(city, cached, catalog, request, weather = false, clothing = true, now = now.plusSeconds(20_000))
        assertEquals("stale", stale["freshness"])
        assertFalse(stale.containsKey("outfit"))
    }
}
