package com.wearcast.app

import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class VisualFixtureProbe {
    @Test fun seedOfficialAlertPreview() {
        val args = InstrumentationRegistry.getArguments()
        val state = args.getString("alertPreview")
        assumeTrue(state in setOf("clear", "severe"))
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        check(context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
        check(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val store = PlaceStore(context)
        check(store.places().map(Place::name).toSet() == setOf("New York", "Oslo"))
        val place = checkNotNull(store.active())
        check(place.name == "New York")
        val now = Instant.now()
        val payload = JSONArray()
        if (state == "severe") {
            payload.put(JSONObject().put("id", "synthetic-warning").put("title", "Tornado Warning")
                .put("issuer", "Synthetic test fixture").put("severity", "Extreme").put("area", "Synthetic test area")
                .put("effective", now.toString()).put("expires", now.plusSeconds(1800).toString())
                .put("url", "https://www.weather.gov/alerts"))
        }
        val key = "weather:alerts:${place.id}"
        assertTrue(store.prefs.edit().putBoolean("weatherAlerts", true).putString(key, payload.toString())
            .putLong("$key:updated", now.toEpochMilli()).commit())
    }

    @Test fun generatedDemoForecastHasStableCoverage() {
        val instant = Instant.parse("2026-12-10T15:00:00Z")
        val zone = ZoneId.of("America/New_York")
        val first = visualForecast(instant, zone, false)
        assertEquals(first.toString(), visualForecast(instant, zone, false).toString())
        val forecast = first.hourlyForecast(instant.toEpochMilli())
        assertEquals(zone, forecast.zone)
        assertEquals(7, forecast.byLocalDay().size)
        assertTrue(forecast.hours.any { (it.rain ?: 0.0) >= 40 })
    }

    @Test fun seedEmptyDebugEmulator() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val arguments = InstrumentationRegistry.getArguments()
        assumeTrue(arguments.getString("visualFixture") == "manual")
        val context = instrumentation.targetContext
        check(context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
        check(Build.HARDWARE in setOf("ranchu", "goldfish")) { "Use a dedicated Android emulator." }
        val observed = Instant.parse(requireNotNull(arguments.getString("fixtureObservedAt")))
        val store = PlaceStore(context)
        val wardrobe = WardrobeStore(context)
        wardrobe.use {
            val default = WardrobeStore.DEFAULT_PROFILE
            check(store.places().isEmpty() && it.profiles().size == 1 && it.items(default).isEmpty()) {
                "The visual fixture requires an empty debug installation."
            }
            val newYork = Place("New York", 40.71, -74.01)
            val oslo = Place("Oslo", 59.91, 10.75)
            store.savePlaces(listOf(newYork, oslo))
            val newYorkForecast = visualForecast(observed, ZoneId.of("America/New_York"), false)
            if (arguments.getString("weatherUi") == "true" || arguments.getString("v170Ui") == "true") {
                newYorkForecast.put("wc_requested_lat", newYork.lat).put("wc_requested_lon", newYork.lon)
                val hourly = newYorkForecast.getJSONObject("hourly")
                val epoch = hourly.getJSONArray("epoch_time")
                hourly.put("dew_point_2m", JSONArray(List(epoch.length()) { 6 }))
                    .put("visibility", JSONArray(List(epoch.length()) { 16000 }))
                    .put("wind_direction_10m", JSONArray(List(epoch.length()) { 315 }))
                    .put("wind_speed_10m", JSONArray(List(epoch.length()) { 24 }))
                    .put("wind_gusts_10m", JSONArray(List(epoch.length()) { 42 }))
                    .put("uv_index", JSONArray(List(epoch.length()) { idx -> if (idx % 24 in 10..15) 7 else if (idx % 24 in 8..17) 3 else 0 }))
                    .put("precipitation", JSONArray(List(epoch.length()) { idx -> if (idx % 24 in 12..14) 2.2 else 0.0 }))
                newYorkForecast.put("wc_advanced_hourly", JSONObject().put("epoch_time", epoch)
                    .put("pressure_msl", JSONArray(List(epoch.length()) { idx -> 1015.0 + (idx % 6) * 0.6 }))
                    .put("surface_pressure", JSONArray(List(epoch.length()) { 1014.0 }))
                    .put("cloud_cover", JSONArray(List(epoch.length()) { 72 }))
                    .put("cloud_cover_low", JSONArray(List(epoch.length()) { 40 }))
                    .put("cloud_cover_mid", JSONArray(List(epoch.length()) { 55 }))
                    .put("cloud_cover_high", JSONArray(List(epoch.length()) { 25 })))
                if (arguments.getString("v170Ui") == "true") {
                    val aqiSeries = (0 until epoch.length()).map { idx ->
                        when (idx % 24) {
                            in 12..15 -> 137
                            in 16..19 -> 42
                            else -> 68
                        }
                    }
                    val airDetails = JSONObject()
                        .put("valid_epoch", observed.epochSecond)
                        .put("european_aqi", 62.0)
                        .put("pm2_5", 49.0).put("pm10", 58.0).put("ozone", 42.0)
                        .put("nitrogen_dioxide", 18.0).put("sulphur_dioxide", 4.0).put("carbon_monoxide", 210.0)
                        .put("us_aqi_pm2_5", 137.0).put("us_aqi_pm10", 52.0).put("us_aqi_ozone", 38.0)
                        .put("hourly_time", epoch).put("hourly_us_aqi", JSONArray(aqiSeries))
                    newYorkForecast.put("wc_air_details", airDetails)
                    store.prefs.edit()
                        .putBoolean("weatherAirAdvanced:${newYork.id}", true)
                        .putString("weather:${newYork.id}:air:details", airDetails.toString())
                        .putInt("weather:${newYork.id}:air", 137)
                        .putLong("weather:${newYork.id}:air:updated", observed.toEpochMilli())
                        .putString(lifestylePrefsKey(default), LifestyleProfile(
                            id = default,
                            preset = LifestylePreset.MOSTLY_DRIVING,
                            exposureBucket = ExposureDuration.BRIEF,
                            vehicleClimate = ClimateControl.HEATED,
                            outsideStops = true
                        ).encode())
                        .commit()
                }
                store.prefs.edit().putBoolean("home.weatherSnapshot", true)
                    .putString("home.weatherFields", defaultSnapshotChoices.joinToString("|"))
                    .putBoolean("weatherAdvanced:${newYork.id}", true).putInt("setup.step", -1).commit()
            }
            val nyAqi = if (arguments.getString("v170Ui") == "true") 137 else 39
            store.write(newYork, CachedWeather(newYorkForecast.toString(), nyAqi, observed.toEpochMilli()))
            store.write(oslo, CachedWeather(visualForecast(observed, ZoneId.of("Europe/Oslo"), true)
                .toString(), 21, observed.toEpochMilli()))
            val alternate = WeatherRegistry.nws
            val alternateKey = "weather:${newYork.id}:source:${alternate.id}"
            val alternateForecast = visualForecast(observed, ZoneId.of("America/New_York"), true)
                .put("wc_source", alternate.id).put("wc_issued", observed.minusSeconds(1800).toString())
            check(store.prefs.edit().putString(alternateKey, alternateForecast.toString())
                .putLong("$alternateKey:updated", observed.toEpochMilli()).commit())
            check(store.prefs.edit().putString("defaultPlace", newYork.id).putString("activePlace", newYork.id)
                .putString("mode", "city").commit())
            WidgetConfig.read(store.prefs, 90_999).copy(location = oslo.id, layout = WidgetLayout.HIKING,
                fahrenheit = false, font = 19f).save(store.prefs, 90_999)

            val catalog = MasterCatalog.get(context)
            val garments = listOf("fleece-midlayer", "waterproof-shell", "warm-socks", "moto-protective-riding-gloves")
                .mapIndexed { index, id ->
                    val item = catalog.item(id)
                    WardrobeItem(profileId = default, catalogId = id, name = item.name, category = item.category,
                        availability = if (index == 2) GarmentAvailability.LAUNDRY else GarmentAvailability.READY, favorite = index == 0)
                }
            garments.forEach(it::save)
            it.saveOutfit(default, "Cool morning layers", garments.take(2).map(WardrobeItem::id).toSet())
            val traveler = it.addProfile("Jamie")
            val socks = catalog.item("lightweight-socks")
            it.save(WardrobeItem(profileId = traveler.id, catalogId = socks.id, name = socks.name, category = socks.category, quantity = 3))
        }
    }

    @Test fun verifiesExistingFixtureAfterInPlaceUpgrade() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        assumeTrue(InstrumentationRegistry.getArguments().getString("visualFixture") == "verify-retention")
        val context = instrumentation.targetContext
        check(context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
        check(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val places = PlaceStore(context)
        assertEquals(setOf("New York", "Oslo"), places.places().map(Place::name).toSet())
        assertEquals("New York", places.default()?.name)
        assertEquals("New York", places.active()?.name)
        val widget = WidgetConfig.read(places.prefs, 90_999)
        assertEquals(places.places().single { it.name == "Oslo" }.id, widget.location)
        assertEquals(WidgetLayout.HIKING, widget.layout)
        assertEquals(false, widget.fahrenheit)
        assertEquals(19f, widget.font)
        WardrobeStore(context).use { store ->
            val default = WardrobeStore.DEFAULT_PROFILE
            assertEquals(4, store.items(default).size)
            assertEquals("Cool morning layers", store.outfits(default).single().name)
            val traveler = store.profiles().single { it.name == "Jamie" }
            assertEquals(3, store.items(traveler.id).single().quantity)
        }
    }
}

private fun visualForecast(observed: Instant, zone: ZoneId, snowy: Boolean): JSONObject {
    val today = observed.atZone(zone).toLocalDate()
    val start = today.atStartOfDay(zone).toInstant()
    val end = today.plusDays(7).atStartOfDay(zone).toInstant()
    val times = generateSequence(start) { it.plus(1, ChronoUnit.HOURS).takeIf { next -> next < end } }.toList()
    val localHours = times.map { it.atZone(zone).hour }
    val warmest = if (snowy) 1 else 18
    val coolest = if (snowy) -6 else 6
    val temperature = localHours.map { if (it in 11..17) warmest else coolest }
    val apparent = temperature.map { it - if (snowy) 4 else 2 }
    val rain = localHours.map { if (it in 14..17) 80 else 10 }
    val wind = localHours.map { if (it in 14..17) 31 else 12 }
    val weather = localHours.map { if (it in 14..17) (if (snowy) 73 else 61) else 3 }
    val daylight = localHours.map { if (it in 7..18) 1 else 0 }
    val hour = times.indexOfLast { it <= observed }.coerceAtLeast(0)
    val days = (0L..6L).map(today::plusDays)
    return JSONObject().put("timezone", zone.id).put("elevation", if (snowy) 27 else 10)
        .put("wc_source", WeatherRegistry.best.id).put("wc_issued", observed.toString())
        .put("wc_aqi_updated", observed.toEpochMilli())
        .put("current", JSONObject().put("temperature_2m", temperature[hour])
            .put("apparent_temperature", apparent[hour]).put("weather_code", weather[hour])
            .put("wind_speed_10m", wind[hour]).put("is_day", daylight[hour]))
        .put("hourly", JSONObject().put("time", JSONArray(times.map { it.atZone(zone).toLocalDateTime().toString() }))
            .put("epoch_time", JSONArray(times.map(Instant::getEpochSecond)))
            .put("temperature_2m", JSONArray(temperature)).put("apparent_temperature", JSONArray(apparent))
            .put("precipitation_probability", JSONArray(rain)).put("wind_speed_10m", JSONArray(wind))
            .put("wind_gusts_10m", JSONArray(wind.map { it + 12 })).put("weather_code", JSONArray(weather))
            .put("wind_direction_10m", JSONArray(times.map { 270 })).put("is_day", JSONArray(daylight))
            .put("relative_humidity_2m", JSONArray(times.map { 73 })).put("uv_index", JSONArray(daylight.map { it * 4 })))
        .put("daily", JSONObject().put("time", JSONArray(days.map { it.toString() }))
            .put("temperature_2m_max", JSONArray(days.map { warmest })).put("temperature_2m_min", JSONArray(days.map { coolest }))
            .put("sunrise", JSONArray(days.map { it.atTime(7, 0).atZone(zone).toEpochSecond() }))
            .put("sunset", JSONArray(days.map { it.atTime(18, 0).atZone(zone).toEpochSecond() })))
}
