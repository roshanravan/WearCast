package com.wearcast.app

import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.FrameLayout
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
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
                    .put("cloud_cover_high", JSONArray(List(epoch.length()) { 25 }))
                    .put("freezing_level_height", JSONArray(List(epoch.length()) { 1450.0 }))
                    .put("cape", JSONArray(List(epoch.length()) { 180.0 }))
                    .put("lightning_potential", JSONArray(List(epoch.length()) { 12.0 })))
                hourly.put("snowfall", JSONArray(List(epoch.length()) { idx -> if (idx % 24 in 14..16) 1.4 else 0.0 }))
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
                    newYorkForecast.put("wc_synthetic_fixture", "Synthetic particulate & winter routine fixture (US AQI 137)")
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

    @Test fun configureV170Scenario() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val args = InstrumentationRegistry.getArguments()
        val scenario = args.getString("v170Scenario")
        assumeTrue(!scenario.isNullOrBlank())
        val context = instrumentation.targetContext
        check(context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
        check(Build.HARDWARE in setOf("ranchu", "goldfish")) { "Use a dedicated Android emulator." }
        val store = PlaceStore(context)
        val place = checkNotNull(store.active()) { "Seed the base fixture before configuring scenarios." }
        val now = Instant.now()
        val existing = store.cache(place.id)
        check(existing.json.isNotBlank()) { "Missing cached weather for active place." }
        val root = JSONObject(existing.json)
        val epoch = root.getJSONObject("hourly").getJSONArray("epoch_time")
        val edit = store.prefs.edit()

        when (scenario) {
            "pm25_n95" -> {
                val aqiSeries = (0 until epoch.length()).map { idx -> if (idx % 24 in 10..17) 162 else 48 }
                val airDetails = JSONObject()
                    .put("valid_epoch", now.epochSecond)
                    .put("european_aqi", 84.0)
                    .put("pm2_5", 76.2).put("pm10", 98.0).put("ozone", 44.0)
                    .put("nitrogen_dioxide", 22.0).put("sulphur_dioxide", 6.0).put("carbon_monoxide", 420.0)
                    .put("us_aqi_pm2_5", 162.0).put("us_aqi_pm10", 72.0).put("us_aqi_ozone", 40.0)
                    .put("hourly_time", epoch).put("hourly_us_aqi", JSONArray(aqiSeries))
                root.put("wc_air_details", airDetails)
                    .put("wc_aqi_updated", now.toEpochMilli())
                    .put("wc_synthetic_fixture", "Verified PM2.5 wildfire smoke (US AQI 162)")
                store.write(place, CachedWeather(root.toString(), 162, now.toEpochMilli()))
                edit.putString("weather:${place.id}:air:details", airDetails.toString())
                    .putInt("weather:${place.id}:air", 162)
                    .putLong("weather:${place.id}:air:updated", now.toEpochMilli())
                    .putString("weatherDetails.mode", WeatherDetailsMode.VISUAL.name)
                    .putString("theme", "light")
            }
            "ozone_gas" -> {
                val aqiSeries = (0 until epoch.length()).map { idx -> if (idx % 24 in 11..18) 162 else 44 }
                val airDetails = JSONObject()
                    .put("valid_epoch", now.epochSecond)
                    .put("european_aqi", 82.0)
                    .put("pm2_5", 8.4).put("pm10", 18.0).put("ozone", 215.0)
                    .put("nitrogen_dioxide", 28.0).put("sulphur_dioxide", 5.0).put("carbon_monoxide", 180.0)
                    .put("us_aqi_pm2_5", 46.0).put("us_aqi_pm10", 16.0).put("us_aqi_ozone", 162.0)
                    .put("hourly_time", epoch).put("hourly_us_aqi", JSONArray(aqiSeries))
                root.put("wc_air_details", airDetails)
                    .put("wc_aqi_updated", now.toEpochMilli())
                    .put("wc_synthetic_fixture", "Verified Ozone gas smog (US AQI 162)")
                store.write(place, CachedWeather(root.toString(), 162, now.toEpochMilli()))
                edit.putString("weather:${place.id}:air:details", airDetails.toString())
                    .putInt("weather:${place.id}:air", 162)
                    .putLong("weather:${place.id}:air:updated", now.toEpochMilli())
                    .putString("weatherDetails.mode", WeatherDetailsMode.VISUAL.name)
                    .putString("theme", "light")
            }
            "theme_dark" -> edit.putString("theme", "dark").putString("weatherDetails.mode", WeatherDetailsMode.VISUAL.name)
            "theme_amoled" -> edit.putString("theme", "amoled").putString("weatherDetails.mode", WeatherDetailsMode.VISUAL.name)
            "theme_light" -> edit.putString("theme", "light").putString("weatherDetails.mode", WeatherDetailsMode.VISUAL.name)
            "mode_compact" -> edit.putString("theme", "light").putString("weatherDetails.mode", WeatherDetailsMode.COMPACT.name)
            "mode_visual" -> edit.putString("theme", "light").putString("weatherDetails.mode", WeatherDetailsMode.VISUAL.name)
            "mode_professional" -> edit.putString("theme", "light").putString("weatherDetails.mode", WeatherDetailsMode.PROFESSIONAL.name)
            "render_env_widget" -> {
                val config = WidgetConfig.read(store.prefs, -100).copy(
                    layout = WidgetLayout.ENVIRONMENTAL,
                    location = place.id,
                    fahrenheit = true,
                    bg = Color.parseColor("#132026"),
                    fg = Color.parseColor("#F1F5F4"),
                    font = 13f
                )
                val views = WearWidget.views(context, store, 29_901, config, place, existing)
                instrumentation.runOnMainSync {
                    val density = context.resources.displayMetrics.density
                    val widthPx = (340 * density).roundToInt()
                    val heightPx = (240 * density).roundToInt()
                    val container = FrameLayout(context)
                    val view = views.apply(context, container)
                    view.measure(
                        View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
                    )
                    view.layout(0, 0, widthPx, heightPx)
                    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.parseColor("#0D1519"))
                    view.draw(canvas)
                    val out = File(context.getExternalFilesDir(null), "v170-widget-environmental.png")
                    FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    assertTrue("Widget PNG should be non-empty", out.length() > 1000)
                }
            }
        }
        assertTrue(edit.commit())
    }
}

private fun visualForecast(observed: Instant, zone: ZoneId, snowy: Boolean): JSONObject {
    val today = observed.atZone(zone).toLocalDate()
    val start = today.atStartOfDay(zone).toInstant()
    val end = today.plusDays(7).atStartOfDay(zone).toInstant()
    val times = generateSequence(start) { it.plus(1, ChronoUnit.HOURS).takeIf { next -> next < end } }.toList()
    val localHours = times.map { it.atZone(zone).hour }
    val warmest = if (snowy) 1.0 else 18.0
    val coolest = if (snowy) -6.0 else 6.0
    val midTemp = (warmest + coolest) / 2.0
    val ampTemp = (warmest - coolest) / 2.0
    val temperature = localHours.map { h ->
        val wave = sin((h - 9.0) * PI / 12.0)
        ((midTemp + ampTemp * wave) * 10.0).roundToInt() / 10.0
    }
    val apparent = temperature.map { ((it - if (snowy) 3.5 else 2.2) * 10.0).roundToInt() / 10.0 }
    val rain = localHours.map { h ->
        when (h) {
            in 14..16 -> 80
            13, 17 -> 55
            12, 18 -> 30
            else -> 10
        }
    }
    val wind = localHours.map { h ->
        when (h) {
            in 13..17 -> 31
            in 9..12, in 18..20 -> 20
            else -> 13
        }
    }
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
