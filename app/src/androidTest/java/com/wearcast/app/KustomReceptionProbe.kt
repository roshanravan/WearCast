package com.wearcast.app

import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Manual, weather-only sender for the Option A receiver test. */
class KustomReceptionProbe {
    @Test
    fun revisionTracksFreshnessAndClearedFields() {
        val fresh = mapOf("freshness" to "current", "aqi" to "41", "outfit" to "Rain shell")
        assertNotEquals(kustomRevision(fresh), kustomRevision(fresh - "aqi"))
        assertNotEquals(kustomRevision(fresh), kustomRevision(fresh - "outfit"))
        assertNotEquals(kustomRevision(fresh), kustomRevision(fresh + ("freshness" to "stale")))
        assertEquals(kustomRevision(fresh - "aqi"), kustomRevision(fresh + ("aqi" to "")))
        assertEquals(kustomRevision(fresh), kustomRevision(fresh.toList().reversed().toMap()))
    }

    @Test
    fun sendCachedTemperature() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("kustomReception") == "manual")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val place = checkNotNull(PlaceStore(context).active()) { "Load a public test city in WearCast first." }
        val snapshot = WeatherRepository.get(context).cached(place)
        check(snapshot.available) { "Load a cached forecast first." }
        val current = JSONObject(snapshot.cached.json).getJSONObject("current").getDouble("temperature_2m")
        check(current.isFinite())
        val action = "org.kustom.action."
        val intent = Intent(action + "SEND_VAR").setPackage("org.kustom.widget")
            .putExtra(action + "EXT_NAME", "wearcast_trial")
            .putExtra(action + "VAR_NAME", "temp_c")
            .putExtra(action + "VAR_VALUE", current.toString())
        context.sendBroadcast(intent)
        println("Sent cached temperature $current °C. Inspect the KWGT renderer for reception.")
    }
}
