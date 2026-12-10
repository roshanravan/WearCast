package com.wearcast.app

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject
import java.util.UUID

class WeatherSelectionTest {
    @Test
    fun eachSourceKeepsItsAttributionAndRespectsLocationAndFallbackSettings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "weather-selection-test-${UUID.randomUUID()}"
        val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        val selection = WeatherSelection(PlaceStore(prefs))
        val newYork = Place("New York", 40.71, -74.01)
        val oslo = Place("Oslo", 59.91, 10.75)
        try {
            assertEquals(WeatherRegistry.best, selection.primary(newYork))
            assertEquals(10, WeatherRegistry.choices.map { it.id }.distinct().size)
            for (choice in WeatherRegistry.choices) {
                assertTrue(prefs.edit().putString("weatherPreference", choice.id).commit())
                assertEquals(choice, selection.primary(newYork))
                val regional = choice.id in setOf("nws", "hrrr")
                assertEquals(if (regional) WeatherRegistry.best else choice, selection.primary(oslo))
                assertEquals(choice.sourceLabel, JSONObject().put("wc_source", choice.id).sourceName())
                assertNull(WeatherFallback.secondary(choice, newYork, false))
                val alternative = if (choice.vendor == WeatherVendor.NWS) WeatherRegistry.best else WeatherRegistry.nws
                assertEquals(alternative, WeatherFallback.secondary(choice, newYork, true))
            }
            assertTrue(prefs.edit().putString("weatherPreference", "best")
                .putString("weatherPreference:${newYork.id}", "nws").commit())
            assertEquals(WeatherRegistry.nws, selection.primary(newYork))
            assertEquals(WeatherRegistry.best, selection.preferred(oslo))
            assertNull(WeatherFallback.secondary(selection.primary(oslo), oslo, true))
        } finally {
            context.deleteSharedPreferences(name)
        }
    }
}
