package com.wearcast.app

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

class PlaceMigrationTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs get() = context.getSharedPreferences("WearCastMigrationFixture", Context.MODE_PRIVATE)

    @Before fun setUp() {
        prefs.edit().clear().commit()
    }

    @After fun tearDown() {
        prefs.edit().clear().commit()
    }

    @Test fun testOfficialReleaseGlobalCacheStaysWithSelectedCity() {
        prefs.edit().putString("lat", "40.71").putString("lon", "-74.01")
            .putString("savedCity", "New York").putString("city", "New York")
            .putString("data", """{"current":{}}""").putInt("aqi", 39)
            .putLong("updated", 1000).putBoolean("fahrenheit", false).putInt("sensitivity", -1).commit()
        val store = PlaceStore(prefs)
        val place = requireNotNull(store.active())
        assertEquals("New York", place.name)
        assertEquals(place.id, store.default()?.id)
        assertEquals(39, store.cache(place.id).aqi)
        assertEquals(1000L, store.cache(place.id).updated)
        assertFalse(store.prefs.getBoolean("fahrenheit", true))
        assertEquals(-1, store.prefs.getInt(temperatureSensitivityKey(WardrobeStore.DEFAULT_PROFILE), 0))
        assertEquals(0, store.prefs.getInt(temperatureSensitivityKey("named-profile"), 0))
        store.prefs.edit().putInt(temperatureSensitivityKey("named-profile"), 1).commit()
        assertEquals(-1, store.prefs.getInt("sensitivity", 0))
        assertEquals(1, store.prefs.getInt(temperatureSensitivityKey("named-profile"), 0))
        assertEquals(store.places(), PlaceStore(prefs).places())
    }

    @Test fun testHomonymsAndLiveGetIndependentCaches() {
        val first = Place("Springfield", 42.1, -72.6)
        val second = Place("Springfield", 39.8, -89.6)
        val store = PlaceStore(prefs)
        store.savePlaces(listOf(first, second))
        store.write(first, CachedWeather("first", 30, 100))
        store.write(second, CachedWeather("second", 70, 200))
        store.write(first, CachedWeather("live", 40, 150), live = true)
        assertEquals("first", store.cache(first.id).json)
        assertEquals("second", store.cache(second.id).json)
        assertEquals("live", store.cache("live:"+first.id).json)
        store.remove(first)
        assertEquals("", store.cache(first.id).json)
        assertEquals("second", store.cache(second.id).json)
    }

    @Test fun testWidgetSettingsAreIndependentAndInheritLegacyAppearance() {
        prefs.edit().putInt("widgetBg", 0xff008800.toInt()).putFloat("widgetSize", 18f).commit()
        val original = WidgetConfig.read(prefs, 100)
        val custom = original.copy(activity = ActivityProfile.HIKING, layout = WidgetLayout.HIKING, fahrenheit = false, font = 22f)
        custom.save(prefs, 100)
        assertEquals(custom, WidgetConfig.read(prefs, 100))
        assertEquals(original, WidgetConfig.read(prefs, 101))
    }
}
