package com.wearcast.app

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class WeatherIntelligenceTest {
    private val now = Instant.parse("2026-12-10T15:00:00Z")
    private val ny = Place("New York", 40.71, -74.01)

    @Test fun warningPresentationSeparatesProductTypeSeverityAndFeedAvailability() {
        fun alert(title: String, severity: String) =
            OfficialAlert("id", title, "NWS", severity, now, now.plusSeconds(3600), "", "", "")
        val warning = alert("Tornado Warning", "Extreme")
        val watch = alert("Tornado Watch", "Severe")
        val advisory = alert("Wind Advisory", "Moderate")
        assertEquals(AlertPresentation.CLEAR, AlertReading(emptyList(), true).presentation())
        assertEquals(AlertPresentation.UNAVAILABLE, AlertReading(listOf(warning), false).presentation())
        assertEquals(AlertPresentation.ADVISORY, AlertReading(listOf(advisory), true).presentation())
        assertEquals(AlertPresentation.WATCH, AlertReading(listOf(watch, advisory), true).presentation())
        assertEquals(AlertPresentation.WARNING, AlertReading(listOf(warning.copy(severity = "Moderate")), true).presentation())
        assertEquals(AlertPresentation.SEVERE_WARNING, AlertReading(listOf(warning, watch), true).presentation())
    }

    @Test fun missingOrCorruptAlertCacheIsNotTreatedAsAnEmptyFeed() {
        val stamp = now.toEpochMilli()
        assertEquals(AlertPresentation.CLEAR, cachedAlertReading("[]", stamp, now).presentation())
        for (payload in listOf(null, "bad JSON", "[false]", "[{}]")) {
            assertEquals(AlertPresentation.UNAVAILABLE, cachedAlertReading(payload, stamp, now).presentation())
        }
        assertEquals(AlertPresentation.UNAVAILABLE, cachedAlertReading("[]", stamp + 1, now).presentation())
    }

    @Test fun nwsNormalizesUnitsAndKeepsAbsentFieldsUnknown() {
        val period = JSONObject("""{"startTime":"2026-12-10T10:00:00-05:00","endTime":"2026-12-10T11:00:00-05:00",
            "temperature":50,"temperatureUnit":"F","windSpeed":"8 to 12 mph","windDirection":"NW",
            "shortForecast":"Freezing Rain","isDaytime":true,"probabilityOfPrecipitation":{"value":null}}""")
        val hour = requireNotNull(nwsHour(period))
        assertEquals(now, hour.start)
        assertEquals(10.0, hour.temperature!!, .001)
        assertEquals(19.3121, hour.wind!!, .001)
        assertEquals(66, hour.code)
        assertNull(hour.apparent)
        assertNull(hour.rain)
        assertNull(hour.gusts)
        assertNull(hour.precipitationMm)
        assertNull(nwsHour(period.put("endTime", "2026-12-10T12:00:00-05:00")))
    }

    @Test fun accumulatedFieldsMoveToTheirCoveredHour() {
        val root = JSONObject().put("timezone", "America/New_York").put("hourly", JSONObject()
            .put("time", JSONArray(listOf(now.epochSecond, now.epochSecond + 3600)))
            .put("temperature_2m", JSONArray(listOf(10, 11)))
            .put("precipitation", JSONArray(listOf(0, 2.5)))
            .put("precipitation_probability", JSONArray(listOf(1, 82))))
        val hours = normalizeOpenMeteo(root).hourlyForecast(now.toEpochMilli()).hours
        assertEquals(10.0, hours.first().temperature!!, .001)
        assertEquals(2.5, hours.first().precipitationMm!!, .001)
        assertEquals(82.0, hours.first().rain!!, .001)
        assertNull(hours.last().rain)
    }

    @Test fun fallbackMustBeIndependentEligibleAndExplicitlyEnabled() {
        val paris = Place("Paris", 48.86, 2.35)
        val hrrr = requireNotNull(WeatherRegistry.choice("hrrr"))
        assertEquals(WeatherRegistry.nws, WeatherFallback.secondary(hrrr, ny, true))
        assertNull(WeatherFallback.secondary(hrrr, paris, true))
        assertNull(WeatherFallback.secondary(hrrr, ny, false))
        assertEquals(WeatherRegistry.best, WeatherFallback.secondary(WeatherRegistry.nws, ny, true))
        assertTrue(hrrr.eligible(ny))
        assertFalse(hrrr.eligible(paris))
    }

    @Test fun comparesOnlyPairedHoursAndFlagsRainDifference() {
        val zone = ZoneId.of("UTC")
        val first = ForecastHour(now, null, 10.0, 15.0, 18.0)
        val second = first.copy(rain = 70.0, gusts = 40.0)
        val a = HourlyForecast(zone, listOf(first, first.copy(start = now.plusSeconds(3600))), now, null)
        val b = HourlyForecast(zone, listOf(second), now, null)
        val result = ForecastComparisonEngine.compare(a, b, now, now.plusSeconds(7200), "A", "B")
        assertEquals(1, result.overlap)
        assertTrue(result.fields.single { it.label == "Rain probability" }.materialDifference)
        assertEquals(1, result.fields.single { it.label == "Rain probability" }.pairedHours)
        assertFalse(result.fields.single { it.label == "Gusts" }.comparable)
        assertEquals(0, result.fields.single { it.label == "Gusts" }.pairedHours)
        assertTrue(result.advice.any { "waterproof shell" in it })
    }

    @Test fun officialAlertsHonorUpdateCancellationDeduplicationAndExpiry() {
        fun feature(id: String, type: String, expires: Instant, reference: String? = null): JSONObject {
            val props = JSONObject().put("id", id).put("event", "Flood Warning")
                .put("messageType", type).put("expires", expires.toString())
            if (reference != null) props.put("references", JSONArray().put(JSONObject().put("identifier", reference)))
            return JSONObject().put("id", "https://api.weather.gov/alerts/$id").put("properties", props)
        }
        val future = now.plusSeconds(7200)
        val recent = feature("updated", "Update", future, "original")
        val features = JSONArray(listOf(feature("original", "Alert", future), recent, recent,
            feature("cancelled", "Alert", future), feature("cancel", "Cancel", future, "cancelled"),
            feature("expired", "Alert", now)))
        val alerts = activeNwsAlerts(JSONObject().put("features", features), now)
        assertEquals(listOf("updated"), alerts.map { it.id })
        val forecast = HourlyForecast(ZoneId.of("UTC"), listOf(ForecastHour(now, 10.0, 10.0, 0.0, 10.0)), now, null)
        assertTrue(ActivityPlanner.suggest(forecast, ActivityRequest(duration = Duration.ofHours(1)), now, alerts).isEmpty())
    }

    @Test fun parsesRetryAfterAndSummarizesAvailableMembers() {
        assertEquals(120000L, retryAfterMillis("120", now.toEpochMilli()))
        assertEquals(60000L, retryAfterMillis("Thu, 10 Dec 2026 15:01:00 GMT", now.toEpochMilli()))
        assertNull(retryAfterMillis("later", now.toEpochMilli()))
        val raw = JSONObject().put("hourly", JSONObject().put("time", JSONArray(listOf(now.epochSecond)))
            .put("temperature_2m_member01", JSONArray(listOf(5.0))).put("temperature_2m_member02", JSONArray(listOf(9.0)))
            .put("temperature_2m_member03", JSONArray().put(JSONObject.NULL)))
        assertEquals(listOf(EnsembleRange(now, 2, 5.0, 9.0)), ensembleRanges(raw, now))
    }
}

