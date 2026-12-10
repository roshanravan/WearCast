package com.wearcast.app

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ForecastDataTest {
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
