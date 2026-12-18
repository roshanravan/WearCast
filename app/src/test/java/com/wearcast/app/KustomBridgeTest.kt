package com.wearcast.app

import java.io.File
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KustomBridgeTest {
    @Test fun everySlotAndWardrobeFieldHasACopyableFormula() {
        val publicFields = ("version updated_epoch freshness city temp_c feels_c high_c low_c temp_f feels_f high_f low_f " +
            "weather_code wind_kmh gust_kmh wind_mph gust_mph rain_chance humidity uv aqi provider units " +
            "base middle outer lower footwear socks accessories weather_protection outfit activity duration_minutes equipment precautions advice_mode " +
            "weather_condition weather_icon advice_epoch carry weather_precautions clothing_timeline rain_protection uv_protection")
            .split(' ')
        for (slot in 1..3) {
            val expected = publicFields.associateWith { "${'$'}br(wearcast$slot,$it)${'$'}" } +
                listOf("version", "favorites").associate { "Wardrobe · $it" to "${'$'}br(wearcast_wardrobe,$it)${'$'}" }
            assertEquals(expected, kustomFormulas(slot).filterKeys { it in expected })
            assertEquals(expected.size + weatherDetailFields.size, kustomFormulas(slot).size)
        }
    }

    @Test fun templatesAndBuilderSupportUnitsOrderAndMissingValues() {
        for (slot in 1..3) {
            val templates = kustomTemplateFields(slot)
            assertEquals(31, templates.size)
            for (fields in templates.values) for (imperial in listOf(false, true)) {
                assertTrue(kustomText(fields, imperial, labels = true, multiline = true, precision = 1).isNotBlank())
            }
        }
        val fields = listOf(KustomField(2, "temp_c"), KustomField(3, "wind_kmh"))
        val content = kustomText(fields, imperial = true, labels = false, multiline = false, separator = " | ")
        assertEquals("${'$'}if(tc(len, br(wearcast2,temp_f))=0, \"\", \"\" + br(wearcast2,temp_f) + \" °F\")${'$'} | " +
            "${'$'}if(tc(len, br(wearcast3,wind_mph))=0, \"\", \"\" + br(wearcast3,wind_mph) + \" mph\")${'$'}", content)
        val missing = kustomText(fields, imperial = false, labels = true, multiline = true, showMissing = true)
        assertTrue(missing.contains("if(tc(len, br(wearcast2,temp_c))=0"))
        assertTrue(missing.contains("Slot 3 Wind speed"))
        assertTrue(kustomText(fields, imperial = true, labels = false, multiline = false, precision = 1)
            .contains("mu(round, br(wearcast2,temp_f), 1)"))
        val preview = kustomText(fields, imperial = true, labels = false, multiline = true) {
            if (it.key == "temp_f") "41" else null
        }
        assertEquals("41 °F\n—", preview)
        assertEquals("0 °F\n—", kustomText(fields, imperial = true, labels = false, multiline = true) {
            if (it.key == "temp_f") "0" else ""
        })
    }

    @Test fun completePayloadMatchesLibraryAndConvertsAllPairedUnits() {
        val now = Instant.parse("2026-12-10T10:00:00Z")
        val cached = CachedWeather("""
            {"timezone":"UTC","wc_aqi_updated":${now.toEpochMilli()},
             "current":{"temperature_2m":0,"apparent_temperature":-10,"weather_code":3,
                        "wind_speed_10m":16.09344,"wind_gusts_10m":32.18688,"relative_humidity_2m":72},
             "hourly":{"time":["2026-12-10T10:00"],"precipitation_probability":[0],"uv_index":[1]},
             "daily":{"time":["2026-12-10"],"temperature_2m_max":[10],"temperature_2m_min":[-18]}}
        """.trimIndent(), 0, now.toEpochMilli())
        val values = kustomValues(Place("Fixture", 40.0, -70.0), cached, ::readCatalog,
            ActivityRequest(ActivityProfile.HIKING), weather = true, clothing = true, now = now)
        val dayPreparationFields = setOf("carry", "weather_precautions", "clothing_timeline")
        assertEquals(kustomFormulas(1).keys.filterNot { it.startsWith("Wardrobe ·") || it in dayPreparationFields || weatherDetailFields.any { field -> field.key == it } }.toSet(), values.keys)
        assertEquals("Overcast", values["weather_condition"])
        assertEquals("overcast", values["weather_icon"])
        assertEquals(now.epochSecond.toString(), values["advice_epoch"])
        val expected = mapOf("temp_c" to 0.0, "temp_f" to 32.0, "feels_c" to -10.0, "feels_f" to 14.0,
            "high_c" to 10.0, "high_f" to 50.0, "low_c" to -18.0, "low_f" to -0.4,
            "wind_kmh" to 16.09344, "wind_mph" to 10.0, "gust_kmh" to 32.18688, "gust_mph" to 20.0,
            "rain_chance" to 0.0, "aqi" to 0.0, "humidity" to 72.0, "uv" to 1.0, "weather_code" to 3.0)
        expected.forEach { (key, value) -> assertEquals(key, value, values.getValue(key).toDouble(), 0.00001) }
    }

    @Test fun weatherAndClothingCanBeSharedIndependently() {
        val now = Instant.parse("2026-12-10T10:00:00Z")
        val cached = CachedWeather("""{"timezone":"UTC","current":{"temperature_2m":4.1}}""", -1, now.toEpochMilli())
        val city = Place("Test city", 40.0, -70.0)
        val request = ActivityRequest(ActivityProfile.CYCLING)
        val noCatalog = { error("Only fresh clothing advice should load the catalog") }
        val weather = kustomValues(city, cached, noCatalog, request, weather = true, clothing = false, now = now)
        assertEquals("4.1", weather["temp_c"])
        assertFalse(weather.containsKey("outfit"))
        val clothes = kustomValues(city, cached, ::readCatalog, request, weather = false, clothing = true, now = now)
        assertEquals("Cycling", clothes["activity"])
        assertFalse(clothes.containsKey("city"))
        val stale = kustomValues(city, cached, noCatalog, request, weather = false, clothing = true, now = now.plusSeconds(20_000))
        assertEquals("stale", stale["freshness"])
        assertFalse(stale.containsKey("outfit"))
    }

    @Test fun currentClothingMatchesSharedEngineAndIgnoresEarlierColdHours() {
        val now = Instant.parse("2026-12-14T18:15:00Z")
        val json = """{"timezone":"UTC","current":{"time":"2026-12-14T18:00","temperature_2m":19},
            "hourly":{"time":["2026-12-14T07:00","2026-12-14T18:00"],"temperature_2m":[-15,19]}}"""
        val cached = CachedWeather(json, -1, now.toEpochMilli())
        val request = ActivityRequest()
        val city = Place("Fixture", 40.0, -70.0)
        val mode = RecommendationMode.CURRENT_NOW
        val payload = kustomValues(city, cached, ::readCatalog, request, true, true, now, mode)
        val expected = RecommendationEngine(readCatalog())
            .recommend(request, listOf(ForecastHour(Instant.parse("2026-12-14T18:00:00Z"), null, 19.0, null, null)))
        assertEquals(mode.label, payload["advice_mode"])
        assertEquals(expected.lines().joinToString(" · "), payload["outfit"])
        val fullDay = kustomValues(city, cached, ::readCatalog, request, true, true, now, RecommendationMode.FULL_DAY)
        assertNotEquals(payload["outfit"], fullDay["outfit"])
        assertTrue(fullDay.getValue("clothing_timeline").startsWith("18:00 Evening"))
        assertFalse(payload.containsKey("clothing_timeline"))
    }

    @Test fun currentModeUsesOneWeatherSampleForTemperatureWindAndCondition() {
        val now = Instant.parse("2026-12-14T18:15:00Z")
        val data = CachedWeather("""{
            "timezone":"UTC",
            "current":{"time":"2026-12-14T07:00","temperature_2m":-10,"wind_speed_10m":5,"weather_code":0},
            "hourly":{"time":["2026-12-14T18:00"],"temperature_2m":[12],"wind_speed_10m":[25],"weather_code":[63]}
        }""", -1, now.toEpochMilli())
        val payload = kustomValues(Place("Fixture", 40.0, -70.0), data, ::readCatalog, ActivityRequest(),
            weather = true, clothing = true, now = now, adviceMode = RecommendationMode.CURRENT_NOW)
        assertEquals("12.0", payload["temp_c"])
        assertEquals("25.0", payload["wind_kmh"])
        assertEquals("63", payload["weather_code"])
    }

    private fun readCatalog() = MasterCatalog.read(
        listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
            .first(File::isFile).readText()
    )
}
