package com.wearcast.app

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ForecastDataTest {
    @Test fun currentObservationDoesNotUseDailyExtremesOrRainChances() {
        val now = Instant.parse("2026-12-14T18:20:00Z")
        val payload = JSONObject("""{
            "timezone":"UTC","current_kind":"Observation",
            "current":{"time":"2026-12-14T18:00:00","temperature_2m":18},
            "hourly":{"time":["2026-12-14T06:00","2026-12-14T18:00"],
                      "temperature_2m":[-10,20],"precipitation_probability":[90,80]}
        }""")
        val result = requireNotNull(payload.weatherForNow(payload.hourlyForecast(now.toEpochMilli()), now))
        assertEquals(CurrentWeatherBasis.OBSERVATION, result.basis)
        assertEquals(18.0, result.hour.temperature!!, 0.0)
        assertNull(result.hour.rain)
        assertFalse(result.stale)
    }

    @Test fun expiredModelUsesOnlyCoveringHourAndLabelsStaleCache() {
        val now = Instant.parse("2026-12-14T18:20:00Z")
        val payload = JSONObject("""{
            "timezone":"UTC","current":{"time":"2026-12-14T06:00","temperature_2m":-10},
            "hourly":{"time":["2026-12-14T18:00","2026-12-14T19:00"],"temperature_2m":[20,21]}
        }""")
        val forecast = payload.hourlyForecast(0)
        val result = requireNotNull(payload.weatherForNow(forecast, now))
        assertEquals(CurrentWeatherBasis.HOURLY, result.basis)
        assertEquals(20.0, result.hour.temperature!!, 0.0)
        assertTrue(result.stale)
        assertNull(payload.weatherForNow(forecast, Instant.parse("2026-12-14T20:00:00Z")))
    }

    @Test fun currentObservationUsesHourlyContextWithoutReplacingObservedPrecipitation() {
        val now = Instant.parse("2026-12-14T18:20:00Z")
        val payload = JSONObject("""{
            "timezone":"UTC","current_kind":"Observation",
            "current":{"time":"2026-12-14T18:00:00","temperature_2m":0,"weather_code":3},
            "hourly":{"time":["2026-12-14T18:00"],"precipitation":[4],
                      "wind_speed_10m":[55],"wind_gusts_10m":[50],"visibility":[800],"snow_depth":[0.1]}
        }""")
        val forecast = payload.hourlyForecast(now.toEpochMilli())
        val current = requireNotNull(payload.weatherForNow(forecast, now)).hour
        assertEquals(55.0, current.peakWind()!!, 0.0)
        assertFalse(current.hasPrecipitation())
        val rules = prepareForLater(forecast, current, now)
        assertTrue(rules.precautions.any { it.contains("traction") })
        assertTrue(rules.precautions.any { it.contains("Strong wind") })
        assertTrue(rules.precautions.any { it.contains("Visibility") })
    }

    @Test fun laterRainIsACarryCueAndThunderstormsPrioritizeShelter() {
        val now = Instant.parse("2026-12-14T18:20:00Z")
        val payload = JSONObject("""{
            "timezone":"UTC","hourly":{"time":["2026-12-14T18:00","2026-12-14T19:00"],
            "temperature_2m":[16,14],"precipitation_probability":[0,70],"weather_code":[0,61]}}
        """)
        val forecast = payload.hourlyForecast(now.toEpochMilli())
        val current = requireNotNull(payload.weatherForNow(forecast, now))
        assertFalse(current.hour.hasPrecipitation())
        val rain = prepareForLater(forecast, current.hour, now)
        assertEquals(1, rain.carry.size)
        assertFalse(rain.carry.single().contains("umbrella"))
        val calm = forecast.copy(hours = forecast.hours.map { it.copy(wind = 12.0) })
        assertTrue(prepareForLater(calm, current.hour, now).carry.single().contains("umbrella"))
        assertFalse(prepareForLater(calm, current.hour, now, ActivityRequest(ActivityProfile.CYCLING))
            .carry.single().contains("umbrella"))
        assertTrue(rain.precautions.isEmpty())
        val storm = forecast.copy(hours = forecast.hours.map { it.copy(code = 95) })
        val preparation = prepareForLater(storm, current.hour, now)
        assertTrue(preparation.carry.isEmpty())
        assertTrue(preparation.precautions.single().contains("move indoors"))
        assertTrue(prepareForLater(forecast.copy(updated = null), current.hour, now).carry.isEmpty())
    }

    @Test fun uvPrecautionsDistinguishCurrentDaylightFromLaterExposure() {
        val now = Instant.parse("2026-06-01T14:30:00Z")
        val current = ForecastHour(now, 20.0, 20.0, null, null, uv = 8.0, daylight = true)
        val later = current.copy(start = now.plusSeconds(1800))
        val forecast = HourlyForecast(java.time.ZoneOffset.UTC, emptyList(), now, null)
        assertTrue(prepareForLater(forecast, current, now).precautions.single().contains("indicated now"))
        assertTrue(prepareForLater(forecast, current.copy(daylight = false), now).precautions.isEmpty())
        val planned = prepareForLater(forecast.copy(hours = listOf(later)), current.copy(uv = 1.0), now)
        assertTrue(planned.precautions.single().contains("is forecast"))
        assertTrue(planned.carry.single().contains("sunscreen"))
    }

    @Test fun combinedWeatherPrecautionsKeepHazardsAndCarryAdviceDistinct() {
        val now = Instant.parse("2026-06-01T14:30:00Z")
        val dry = ForecastHour(now, 20.0, 20.0, null, null, daylight = true, code = 0)
        val later = dry.copy(start = now.plusSeconds(1800))
        val forecast = HourlyForecast(java.time.ZoneOffset.UTC, emptyList(), now, null)
        val windDrivenRain = prepareForLater(forecast.copy(hours = listOf(later.copy(code = 61, gusts = 55.0))),
            dry, now)
        assertTrue(windDrivenRain.carry.single().contains("waterproof shell"))
        assertFalse(windDrivenRain.carry.single().contains("umbrella"))
        assertTrue(windDrivenRain.precautions.single().contains("Strong wind"))
        val freezingFog = prepareForLater(forecast, dry.copy(code = 48, visibility = 500.0), now)
        assertTrue(freezingFog.precautions.single().contains("Visibility"))
        val ice = prepareForLater(forecast, dry.copy(code = 66, temperature = -1.0, snowDepth = 0.1), now)
        assertTrue(ice.precautions.single().contains("Freezing rain"))
        val heatAndPoorAir = prepareForLater(forecast, dry.copy(apparent = 38.0, humidity = 90.0), now, aqi = 160)
        assertTrue(heatAndPoorAir.carry.single().contains("water"))
        assertTrue(heatAndPoorAir.precautions.any { it.contains("High heat") })
        assertTrue(heatAndPoorAir.precautions.any { it.contains("Unhealthy air quality") })
        assertFalse(heatAndPoorAir.precautions.any { it.contains("smoke", ignoreCase = true) })
    }

    @Test fun clothingAlertQuietHoursSupportMidnightAndExclusiveEnd() {
        assertTrue(isQuietMinute(0, 22 * 60, 7 * 60))
        assertTrue(isQuietMinute(22 * 60, 22 * 60, 7 * 60))
        assertFalse(isQuietMinute(7 * 60, 22 * 60, 7 * 60))
        assertTrue(isQuietMinute(13 * 60, 12 * 60, 14 * 60))
        assertFalse(isQuietMinute(13 * 60, 13 * 60, 13 * 60))
    }

    @Test fun clothingAlertsIgnoreBandJitterAndUnknownWeather() {
        val cold = ForecastHour(Instant.EPOCH, 7.0, null, null, null, uv = 1.0, code = 0)
        val previous = clothingAlertState(cold, null)
        val jitter = clothingAlertState(cold.copy(apparent = 9.0), previous)
        assertTrue(clothingAlertMessages(previous, jitter).isEmpty())
        val changed = clothingAlertState(cold.copy(apparent = 27.0, uv = 5.0, code = 61), previous)
        assertEquals(2, changed.thermalBand)
        assertEquals(3, clothingAlertMessages(previous, changed).size)
        assertTrue(clothingAlertMessages(changed, changed).isEmpty())
        val missing = clothingAlertState(cold.copy(apparent = null, uv = null, code = null), previous)
        assertTrue(clothingAlertMessages(previous, missing).isEmpty())
    }

    @Test fun clothingAlertsDetectLaterRainAndFilterWindAndFreezingJitter() {
        val dry = ForecastHour(Instant.EPOCH, 4.0, 4.0, null, 40.0, code = 0)
        val ordinary = clothingAlertState(dry, null, listOf(dry))
        val exposed = dry.copy(temperature = -0.5, gusts = 55.0)
        val changed = clothingAlertState(exposed, ordinary, listOf(dry.copy(rain = 80.0)))
        val messages = clothingAlertMessages(ordinary, changed)
        assertEquals(3, messages.size)
        assertTrue(messages.any { it.contains("Rain is possible soon") })
        assertTrue(messages.any { it.contains("Strong winds") })
        assertTrue(messages.any { it.contains("Freezing") })
        val jitter = clothingAlertState(dry.copy(temperature = 0.5, gusts = 47.0), changed, listOf(dry.copy(rain = 80.0)))
        assertTrue(clothingAlertMessages(changed, jitter).isEmpty())
    }

    @Test fun groupsEpochHoursByLocalDateAndKeepsMissingValues() {
        val root = JSONObject("""{
          "timezone":"America/New_York","hourly":{
            "time":["2026-11-01T00:00","2026-11-01T01:00","2026-11-01T01:00","2026-11-01T02:00"],
            "epoch_time":[1793505600,1793509200,1793512800,1793516400],
            "apparent_temperature":[1,null,3,4]}}""")
        val forecast = root.hourlyForecast(100)
        assertEquals(4, forecast.byLocalDay().getValue(LocalDate.parse("2026-11-01")).size)
        assertNull(forecast.hours[1].apparent)
        assertNull(forecast.hours[0].rain)
        assertEquals(4, forecast.window(Instant.parse("2026-11-01T04:00:00Z"), Duration.ofHours(4)).size)
    }

    @Test fun preUpgradeIsoCacheRemainsUsable() {
        val root = JSONObject("""{"timezone":"Asia/Kolkata","hourly":{"time":["2026-12-10T00:00"],"apparent_temperature":[18.5]}}""")
        val forecast = root.hourlyForecast(0)
        assertEquals(Instant.parse("2026-12-09T18:30:00Z"), forecast.hours.single().start)
        assertEquals(18.5, forecast.hours.single().apparent!!, 0.001)
        assertTrue(forecast.isStale(Instant.EPOCH))
    }
    @Test fun skipsNonexistentSpringTimeWithoutBreakingElapsedCoverage() {
        val root = JSONObject("""{"timezone":"America/New_York","hourly":{
            "time":["2026-03-08T01:00","2026-03-08T02:00","2026-03-08T03:00"],
            "apparent_temperature":[1,2,3]}}""")
        val forecast = root.hourlyForecast(0)
        val hours = forecast.window(Instant.parse("2026-03-08T06:00:00Z"), Duration.ofHours(2))
        assertEquals(listOf(1, 3), hours.map { it.start.atZone(forecast.zone).hour })
    }
}
