package com.wearcast.app

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class ActivityPlanningTest {
    private val start = Instant.parse("2026-11-01T04:00:00Z")
    private fun hour(index: Long, rain: Double? = 10.0, gusts: Double? = 15.0, code: Int? = 0) =
        ForecastHour(start.plusSeconds(index * 3600), 12.0, 13.0, rain, 10.0,
            gusts = gusts, visibility = 10000.0, daylight = true, code = code)
    private fun forecast(vararg indices: Long) =
        HourlyForecast(ZoneId.of("America/New_York"), indices.map { hour(it) }, start, null)

    @Test fun partialAndGappedWindows() {
        val f = forecast(0, 1, 3)
        assertEquals(2, f.window(start.plusSeconds(1800), Duration.ofMinutes(90)).size)
        assertTrue(f.window(start.plusSeconds(1800), Duration.ofMinutes(91)).isEmpty())
        assertTrue(f.window(start.minusSeconds(1), Duration.ofMinutes(30)).isEmpty())
    }

    @Test fun fallBackHoursAreDistinctAndContiguous() {
        val f = forecast(0, 1, 2, 3)
        val hours = f.window(start, Duration.ofHours(4))
        assertEquals(listOf(0, 1, 1, 2), hours.map { it.start.atZone(f.zone).hour })
        assertEquals(LocalDate.of(2026, 11, 1), hours.last().start.atZone(f.zone).toLocalDate())
    }

    @Test fun overnightWindowCrossesCalendarDate() {
        val f = forecast(-1, 0, 1)
        val hours = f.window(start.minusSeconds(3600), Duration.ofHours(3))
        assertEquals(2, hours.map { it.start.atZone(f.zone).toLocalDate() }.distinct().size)
    }

    @Test fun missingFieldsDoNotProduceFalseFavorableReasons() {
        val f = forecast(0).copy(hours = listOf(hour(0, null, null, null)), updated = null)
        val assessment = ActivityPlanner.assess(f, ActivityRequest(), start, start)!!
        assertTrue(assessment.incomplete)
        assertTrue(assessment.stale)
        assertTrue(assessment.reasons.isEmpty())
        assertTrue(ActivityPlanner.suggest(f, ActivityRequest(), start).isEmpty())
    }

    @Test fun prioritizesLowerRiskWindowsAndAvoidsDuplicates() {
        val f = forecast(0, 1, 2, 3, 4, 5).copy(hours = listOf(hour(0, 90.0, 80.0, 95), hour(1), hour(2), hour(3), hour(4), hour(5)))
        val request = ActivityRequest(ActivityProfile.CYCLING, duration = Duration.ofHours(2))
        val windows = ActivityPlanner.suggest(f, request, start)
        assertEquals(Instant.parse("2026-11-01T05:00:00Z"), windows.first().start)
        assertTrue(windows.zipWithNext().all { (a, b) -> a.end <= b.start || b.end <= a.start })
        assertTrue(windows.none { it.start == start })
    }
}
