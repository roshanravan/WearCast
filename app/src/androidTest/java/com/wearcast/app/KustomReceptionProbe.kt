package com.wearcast.app

import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Manual, weather-only sender for the Option A receiver test. */
class KustomReceptionProbe {
    @Test
    fun cachedSynchronizationDispatchesChangesOnceAndRespectsOptOut() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("kustomSync") == "fixture")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        check(android.os.Build.HARDWARE in setOf("ranchu", "goldfish"))
        context.packageManager.getPackageInfo("org.kustom.widget", 0)
        val store = PlaceStore(context)
        val cities = store.places()
        check(cities.map(Place::name).toSet() == setOf("New York", "Oslo")) { "Use the isolated synthetic fixture." }
        val place = cities.first { it.name == "New York" }
        val cache = store.cache(place.id)
        val now = Instant.now()
        val forecast = JSONObject(cache.json).hourlyForecast(cache.updated)
        check(!forecast.isStale(now) && forecast.hours.any { !it.start.isBefore(now) }) {
            "Seed the isolated fixture with the current UTC timestamp before running this probe."
        }
        val repository = WeatherRepository.get(context)
        val requestCounts = WeatherVendor.entries.map(repository::requestCount)
        val prefs = context.getSharedPreferences("kustomBridge", 0)
        val prior = prefs.all
        try {
            val configured = prefs.edit().clear().putBoolean("enabled", true).putBoolean("auto", true)
            (1..3).forEach { configured.putString("city.$it", place.id) }
            check(configured.commit())
            syncKustomFromSavedCities(context)
            val revisions = (1..3).associateWith { checkNotNull(prefs.getString("revision.$it", null)) }
            assertTrue(prefs.getLong("dispatch.time", 0) > 0)
            assertEquals(3, prefs.getInt("dispatch.slot", 0))
            prefs.edit().putLong("dispatch.time", -1).commit()
            syncKustomFromSavedCities(context)
            assertEquals(-1L, prefs.getLong("dispatch.time", 0))

            prefs.edit().putBoolean("clothing", true).commit()
            updateKustomFromCache(context, place, cache)
            revisions.forEach { (slot, revision) -> assertNotEquals(revision, prefs.getString("revision.$slot", null)) }
            val planRevision = prefs.getString("revision.1", null)
            prefs.edit().putString("adviceMode", RecommendationMode.CURRENT_NOW.name).commit()
            syncKustomFromSavedCities(context)
            assertNotEquals(planRevision, prefs.getString("revision.1", null))
            prefs.edit().putLong("dispatch.time", -1).commit()
            syncKustomFromSavedCities(context, afterBoot = true)
            if (android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.BOOT_COUNT, -1) >= 0) {
                assertEquals(-1L, prefs.getLong("dispatch.time", 0))
            }
            updateKustomFromCache(context, place, cache.copy(updated = 0))
            assertTrue(prefs.getString("revision.1", "").orEmpty().endsWith(kustomRevision(emptyMap())))
            assertTrue(prefs.getString("status", "").orEmpty().contains("Empty slot"))
            prefs.edit().putBoolean("auto", false).putLong("dispatch.time", -1).commit()
            updateKustomFromCache(context, place, cache.copy(updated = 0))
            assertEquals(-1L, prefs.getLong("dispatch.time", 0))
            assertTrue(!prefs.getBoolean("wardrobeShared", false))
            assertEquals(requestCounts, WeatherVendor.entries.map(repository::requestCount))
        } finally {
            val edit = prefs.edit().clear()
            for ((key, value) in prior) when (value) {
                is Long -> edit.putLong(key, value)
                is Int -> edit.putInt(key, value)
                is Boolean -> edit.putBoolean(key, value)
                is String -> edit.putString(key, value)
            }
            edit.commit()
        }
    }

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
