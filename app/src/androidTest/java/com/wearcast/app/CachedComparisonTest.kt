package com.wearcast.app

import androidx.test.platform.app.InstrumentationRegistry
import java.time.Duration
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CachedComparisonTest {
    @Test fun cachedComparisonUsesOnlyBothNamedSourcesAndDoesNotFetch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = PlaceStore(context)
        val repository = WeatherRepository.get(context)
        val place = Place("Synthetic comparison", 40.712345, -74.006543)
        val fetchTime = Instant.now()
        val hour = fetchTime.truncatedTo(java.time.temporal.ChronoUnit.HOURS)
        val best = WeatherRegistry.best
        val second = WeatherRegistry.choices.first { it != best && it.vendor == best.vendor && it.eligible(place) }
        val keys = listOf(best, second).map { "weather:${place.id}:source:${it.id}" }
        fun content(choice: WeatherChoice, rain: Double) = JSONObject()
            .put("timezone", "America/New_York")
            .put("wc_source", choice.id)
            .put("wc_issued", hour.minusSeconds(1800).toString())
            .put("hourly", JSONObject().put("epoch_time", JSONArray(listOf(hour.epochSecond)))
                .put("time", JSONArray(listOf(hour.toString())))
                .put("temperature_2m", JSONArray(listOf(12.0)))
                .put("precipitation_probability", JSONArray(listOf(rain))))
            .toString()
        val counts = WeatherVendor.entries.map(repository::requestCount)
        try {
            store.prefs.edit().putString(keys[0], content(best, 10.0)).putLong("${keys[0]}:updated", fetchTime.toEpochMilli())
                .putString(keys[1], content(second, 70.0)).putLong("${keys[1]}:updated", fetchTime.minusSeconds(86_400).toEpochMilli())
                .commit()
            val comparison = repository.compare(place, false, best, second, hour, Duration.ofHours(1), cachedOnly = true)
            assertEquals(1, comparison.overlap)
            assertEquals(hour.minusSeconds(1800), comparison.firstSource?.issued)
            assertFalse(requireNotNull(comparison.firstSource).stale)
            assertTrue(requireNotNull(comparison.secondSource).stale)
            assertTrue(comparison.fields.single { it.label == "Rain probability" }.materialDifference)
            store.prefs.edit().remove(keys[1]).remove("${keys[1]}:updated").commit()
            assertTrue(runCatching {
                repository.compare(place, false, best, second, hour, Duration.ofHours(1), cachedOnly = true)
            }.isFailure)
            assertEquals(counts, WeatherVendor.entries.map(repository::requestCount))
        } finally {
            store.prefs.edit().also { editor ->
                keys.forEach { editor.remove(it).remove("$it:updated") }
            }.commit()
        }
    }
}
