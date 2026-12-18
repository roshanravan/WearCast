package com.wearcast.app

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class WeatherDetailRegistryTest {
    @Test fun directionAndBeaufortPreserveZeroAndRejectInvalidValues() {
        assertEquals("N", windCardinal(0.0))
        assertEquals("N", windCardinal(360.0))
        assertEquals("WSW", windCardinal(247.5))
        assertNull(windCardinal(-1.0))
        assertEquals(0, beaufortForce(0.0))
        assertEquals(6, beaufortForce(10.8 * 3.6))
        assertNull(beaufortForce(Double.NaN))
    }

    @Test fun thermalIndicesUseReferenceDomains() {
        assertEquals(-28.33, calculatedWindChillC(-17.7777778, 15 * 1.609344)!!, 0.6)
        assertNull(calculatedWindChillC(11.0, 50.0))
        assertNull(calculatedWindChillC(0.0, 0.0))
        assertEquals(40.7, calculatedHeatIndexC(32.222222, 70.0)!!, 1.0)
        assertNull(calculatedHeatIndexC(12.0, 80.0))
        assertNull(calculatedHeatIndexC(32.0, -1.0))
    }

    @Test fun localAstronomyMatchesPublishedUsnoReference() {
        val now = Instant.parse("2026-12-18T17:00:00Z")
        val zone = java.time.ZoneId.of("America/New_York")
        val values = astronomyValues(40.71, -74.01, zone, now)
        // USNO public one-day reference 2026-12-18: rise 07:15, set 16:31, moon rise 12:22, set 00:56 (EST).
        fun within(key: String, reference: String, toleranceMinutes: Long) {
            val actual = Instant.ofEpochSecond(values.getValue(key).toLong())
            val expected = Instant.parse(reference)
            assertTrue("$key: $actual", kotlin.math.abs(actual.epochSecond - expected.epochSecond) <= toleranceMinutes * 60)
        }
        within("astro_sunrise_epoch", "2026-12-18T12:15:00Z", 2)
        within("astro_sunset_epoch", "2026-12-18T21:31:00Z", 2)
        within("civil_dawn_epoch", "2026-12-18T11:44:00Z", 2)
        within("moonrise_epoch", "2026-12-18T17:22:00Z", 4)
        within("moonset_epoch", "2026-12-18T05:56:00Z", 4)
        assertEquals("Waxing Gibbous", values["moon_phase"])
        assertEquals(65.0, values.getValue("moon_illumination_pct").toDouble(), 2.0)
        val polar = astronomyValues(78.22, 15.65, java.time.ZoneId.of("Arctic/Longyearbyen"), now)
        assertNull(polar["astro_sunrise_epoch"])
        assertNull(polar["astro_sunset_epoch"])
        assertTrue(polar.getValue("next_sunrise_epoch").toLong() > now.epochSecond)
    }

    @Test fun additionalProviderFieldsRespectUnitsAndIntervalSemantics() {
        val raw = JSONObject("""{"timezone":"UTC","hourly_units":{"pressure_msl":"hPa","rain":"mm","cloud_cover":"bogus"},"hourly":{"time":[1000,4600,8200],"pressure_msl":[1000,1001,1002],"rain":[1,0,2],"cloud_cover":[0,20,50]}}""")
        val supplemental = verifiedAdvancedHourly(raw)
        assertEquals(0.0, supplemental.getJSONArray("rain").getDouble(0), 0.0)
        assertTrue(supplemental.getJSONArray("rain").isNull(2))
        assertEquals(1000.0, supplemental.getJSONArray("pressure_msl").getDouble(0), 0.0)
        assertFalse(supplemental.has("cloud_cover"))
        val grid = JSONObject("""{"skyCover":{"uom":"wmoUnit:percent","values":[{"validTime":"2026-12-18T12:00:00+00:00/PT3H","value":0}]},"quantitativePrecipitation":{"uom":"wmoUnit:mm","values":[{"validTime":"2026-12-18T12:00:00+00:00/PT3H","value":9}]}}""")
        val hours = (12..14).map { ForecastHour(Instant.parse("2026-12-18T${it}:00:00Z"), null, 10.0, null, null) }
        val normalized = normalizeNwsDetailGrid(grid,hours)
        assertEquals(0.0, normalized.getJSONArray("cloud_cover").getDouble(2), 0.0)
        assertTrue(normalized.getJSONArray("nws_precipitation").isNull(0))
        val air = verifiedAirQuality(JSONObject("""{"current_units":{"time":"unixtime","european_aqi":"EAQI","pm2_5":"μg/m³","pm10":"ppm"},"current":{"time":1000,"european_aqi":0,"pm2_5":0,"pm10":5}}"""))
        assertEquals(0.0,air.getDouble("european_aqi"),0.0)
        assertEquals(0.0,air.getDouble("pm2_5"),0.0)
        assertFalse(air.has("pm10"))
    }

    @Test fun frostPointAndWindComponentsRespectDomains() {
        assertEquals(-8.89, calculatedFrostPointC(-10.0)!!, 0.2)
        assertNull(calculatedFrostPointC(5.0))
        val wind = windComponents(20.0,90.0,0)
        assertEquals(20.0,wind.getValue("crosswind_kmh").toDouble(),0.00001)
        assertEquals("Right",wind["crosswind_side"])
        assertEquals(20.0,windComponents(20.0,180.0,0).getValue("tailwind_kmh").toDouble(),0.00001)
        assertEquals(20.0,windComponents(20.0,0.0,0).getValue("headwind_kmh").toDouble(),0.00001)
        val fields = kustomFormulas(1).keys.filter { !it.startsWith("Wardrobe ·") }.filterNot { it.matches(Regex("h[0-9]{2}_(temp_f|weather_icon)|d[0-9]{2}_(high_f|low_f)")) }
        val payload = fields.associateWith { "0" }
        val batches = kustomDispatchKeys(payload, setOf("h01_temp_f", "h01_weather_icon"))
        assertTrue(batches.all { it.size <= 350 })
        assertTrue(batches.flatten().contains("h01_temp_f"))
        assertTrue(batches.flatten().contains("h01_weather_icon"))
    }

    @Test fun indexedForecastPreservesMissingIntervals() {
        val now = Instant.parse("2026-12-18T12:30:00Z")
        val json = JSONObject("""{"timezone":"UTC","hourly":{"time":["2026-12-18T13:00","2026-12-18T15:00"],"temperature_2m":[0,5]}}""")
        val result = indexedForecastValues(json.hourlyForecast(now.toEpochMilli()), now, 6)
        assertEquals("0.0", result["h01_temp_c"])
        assertNull(result["h02_temp_c"])
        assertEquals("5.0", result["h03_temp_c"])
        assertNull(result["h07_start_epoch"])
        assertEquals("2026-12-18", result["d00_date"])
        assertNull(result["d00_high_c"])
        assertTrue(result.keys.all { key -> weatherDetailFields.any { it.key == key } })
        assertTrue(kustomFormulas(1).size - 2 - 24 - 14 - 24 <= 350)
    }

    @Test fun cacheDetailsDistinguishMissingAndZeroAndNeverUseASeparateHour() {
        val now = Instant.parse("2026-12-18T12:30:00Z")
        val json = JSONObject("""{"timezone":"UTC","hourly":{"time":["2026-12-18T12:00","2026-12-18T13:00"],"temperature_2m":[0,1],"dew_point_2m":[0,9],"wind_direction_10m":[360,90],"wind_speed_10m":[0,40],"precipitation":[0,2],"snow_depth":[0,null],"visibility":[null,1000]}}""")
        val values = weatherDetailValues(json, json.hourlyForecast(now.toEpochMilli()), -1, now)
        assertEquals("0.0", values["dewpoint_c"])
        assertEquals("32.0", values["dewpoint_f"])
        assertEquals("0.0", values["snow_depth_cm"])
        assertEquals("N", values["wind_dir_cardinal"])
        assertEquals("0.0", values["precip_mm"])
        assertFalse(values.containsKey("visibility_km"))
        assertFalse(values.containsKey("aqi_us"))
        assertTrue(values.keys.all { key -> weatherDetailFields.any { it.key == key } })
    }
}
