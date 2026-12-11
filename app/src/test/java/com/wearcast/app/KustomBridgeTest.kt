package com.wearcast.app

import java.io.File
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KustomBridgeTest {
    @Test fun everySlotAndWardrobeFieldHasACopyableFormula() {
        val publicFields = ("version updated_epoch freshness city temp_c feels_c high_c low_c temp_f feels_f high_f low_f " +
            "weather_code wind_kmh gust_kmh wind_mph gust_mph rain_chance humidity uv aqi provider units " +
            "base middle outer lower footwear socks accessories weather_protection outfit activity duration_minutes equipment precautions")
            .split(' ')
        for (slot in 1..3) {
            val expected = publicFields.associateWith { "${'$'}br(wearcast$slot,$it)${'$'}" } +
                listOf("version", "favorites").associate { "Wardrobe · $it" to "${'$'}br(wearcast_wardrobe,$it)${'$'}" }
            assertEquals(expected, kustomFormulas(slot))
        }
    }

    @Test fun templatesAndBuilderSupportUnitsOrderAndMissingValues() {
        for (slot in 1..3) {
            val templates = kustomTemplateFields(slot)
            assertEquals(16, templates.size)
            for (fields in templates.values) for (imperial in listOf(false, true)) {
                assertTrue(kustomText(fields, imperial, labels = true, multiline = true, precision = 1).isNotBlank())
            }
        }
        val fields = listOf(KustomField(2, "temp_c"), KustomField(3, "wind_kmh"))
        val content = kustomText(fields, imperial = true, labels = false, multiline = false, separator = " | ")
        assertEquals("${'$'}br(wearcast2,temp_f)${'$'} °F | ${'$'}br(wearcast3,wind_mph)${'$'} mph", content)
        val missing = kustomText(fields, imperial = false, labels = true, multiline = true, showMissing = true)
        assertTrue(missing.contains("if(br(wearcast2,temp_c)"))
        assertTrue(missing.contains("Slot 3 Wind speed"))
        assertTrue(kustomText(fields, imperial = true, labels = false, multiline = false, precision = 1)
            .contains("mu(round, br(wearcast2,temp_f), 1)"))
        val preview = kustomText(fields, imperial = true, labels = false, multiline = true) {
            if (it.key == "temp_f") "41" else null
        }
        assertEquals("41 °F\n—", preview)
    }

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
