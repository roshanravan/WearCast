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

    @Test fun experienceSettingsRoundTripWithoutChangingLegacyData() {
        prefs.edit().putBoolean("enabled", true).putString("theme","amoled")
            .putInt("minutes",60).putString("defaultPlace","fixture").apply()
        val home = Dashboard("Custom",sections.reversed(),setOf("Metrics"),setOf("Custom:Metrics"))
        val live = Studio("Custom", false, liveFields.reversed(), setOf("Source"), "Advice")
        home.save(prefs)
        live.save(prefs)
        assertEquals(home, Dashboard.read(prefs))
        assertEquals(live, Studio.read(prefs))
        assertTrue(prefs.getBoolean("enabled",false))
        assertEquals(60,prefs.getInt("minutes",0))
        assertEquals("amoled",prefs.getString("theme",null))
        assertEquals("fixture",prefs.getString("defaultPlace",null))
    }

    @Test fun savedPlannerDefaultsStayWithinTheSelectedWardrobeProfile() {
        val first = PlannerPreferences(context, "fixture-${java.util.UUID.randomUUID()}")
        val second = PlannerPreferences(context, "fixture-${java.util.UUID.randomUUID()}")
        val bike = PlannerDefaults(ActivityProfile.CYCLING, "Road", Exertion.INTENSE, 120)
        val walk = PlannerDefaults(ActivityProfile.WALKING, "Casual", Exertion.LIGHT, 30)
        try {
            first.save(bike)
            assertNull(second.read())
            second.save(walk)
            assertEquals(bike, first.read())
            assertEquals(walk, second.read())
            first.clear()
            assertNull(first.read())
            assertEquals(walk, second.read())
        } finally {
            first.clear()
            second.clear()
        }
    }

    @Test fun namedMotorcyclesKeepLegacyAndOtherVariantSettingsIndependent() {
        prefs.edit().putInt("Urban.speed", 47).commit()
        val bikes = MotorcycleSetups(prefs)
        assertEquals(47, bikes.read("Urban").speedKmh)
        val city = bikes.create("City bike")
        val trip = bikes.create("Touring bike")
        bikes.save("Urban", city, MotorcycleSetup(51))
        val touring = MotorcycleSetup(86, restMinutes = 45, luggageLiters = 32, elevationGainMeters = 550)
        bikes.save("Highway", city, touring)
        bikes.save("Urban", trip, MotorcycleSetup(36))
        assertEquals(36, bikes.read("Urban").speedKmh)
        assertEquals(touring, bikes.read("Highway"))
        assertEquals(51, bikes.read("Urban", city).speedKmh)
        bikes.delete(trip)
        assertEquals(47, bikes.read("Urban").speedKmh)
        assertEquals(86, bikes.read("Highway").speedKmh)
        assertFalse(trip in bikes.profiles())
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

    @Test fun startupCitySnapshotPreservesSelectionAndFallback() {
        val first = Place("New York", 40.71, -74.01)
        val second = Place("Oslo", 59.91, 10.75)
        val store = PlaceStore(prefs)
        store.savePlaces(listOf(first, second))
        val snapshot = store.places()
        prefs.edit().putString("defaultPlace", second.id).putString("activePlace", first.id).commit()
        assertEquals(first, store.active(snapshot))
        assertEquals(second, store.default(snapshot))
        prefs.edit().putString("activePlace", "missing").commit()
        assertEquals(second, store.active(snapshot))
        prefs.edit().putString("defaultPlace", "missing").commit()
        assertEquals(first, store.active(snapshot))
        assertNull(store.active(emptyList()))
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
        assertEquals(RecommendationMode.ACTIVITY_WINDOW, original.adviceMode)
        val custom = original.copy(activity = ActivityProfile.HIKING, layout = WidgetLayout.HIKING,
            fahrenheit = false, font = 22f, adviceMode = RecommendationMode.CURRENT_NOW)
        custom.save(prefs, 100)
        assertEquals(custom, WidgetConfig.read(prefs, 100))
        assertEquals(original, WidgetConfig.read(prefs, 101))
    }

    @Test fun typographyRoundTripsAndKeepsDefaultWidgetPreferences() {
        assertEquals(WearTypeSettings(), WearTypeSettings.read(prefs))
        val before = WidgetConfig.read(prefs, 100)
        val custom = WearTypeSettings("Serif", 1.2f, 1.1f, bold = true, hex = "#112233")
        custom.save(prefs)
        assertEquals(custom, WearTypeSettings.read(prefs))
        assertEquals(before, WidgetConfig.read(prefs, 100))
        WearTypeSettings().save(prefs)
        assertEquals(WearTypeSettings(), WearTypeSettings.read(prefs))
    }
}
