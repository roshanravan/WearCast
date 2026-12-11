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

    @Test fun templatesUseKnownFieldsAndOnlyCitySlots() {
        val expression = Regex("""[$]br\(wearcast[1-3],[a-z_]+\)[$]""")
        val known = (1..3).flatMap { kustomFormulas(it).values }.toSet()
        for (slot in 1..3) {
            val recipes = kustomRecipes(slot)
            assertEquals(4, recipes.size)
            for ((label, content) in recipes) {
                val formulas = expression.findAll(content).map { it.value }.toList()
                assertTrue(formulas.isNotEmpty() && formulas.all(known::contains))
                if (label != "Two cities") assertTrue(formulas.all { "wearcast$slot," in it })
            }
            assertEquals(listOf("wearcast1", "wearcast2"),
                expression.findAll(recipes.getValue("Two cities")).map { it.value.substringAfter('(').substringBefore(',') }.distinct().toList())
        }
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
