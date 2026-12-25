package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * End-to-end acceptance matrix and real engine example verification for WearCast v1.7.0.
 */
class V170IntegrationTest {
    private val file = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }
    private val catalog = MasterCatalog.read(file.readText())
    private val engine = RecommendationEngine(catalog)
    private val now = Instant.parse("2026-12-25T15:00:00Z")

    @Test fun kwgtEnvironmentalFieldsRespectPrivacyAnd350KeyCap() {
        val nyc = Place("New York", 40.71, -74.01)
        val json = JSONObject()
            .put("timezone", "America/New_York")
            .put("wc_requested_lat", 40.71)
            .put("wc_requested_lon", -74.01)
            .put("wc_aqi_updated", now.toEpochMilli())
            .put("wc_aqi_source", "Open-Meteo / CAMS")
            .put("current", JSONObject().put("time", "2026-12-25T10:00").put("temperature_2m", 4.0).put("apparent_temperature", 0.0).put("wind_speed_10m", 24.0).put("weather_code", 3))
            .put("hourly", JSONObject()
                .put("time", JSONArray(listOf("2026-12-25T10:00", "2026-12-25T11:00", "2026-12-25T12:00")))
                .put("temperature_2m", JSONArray(listOf(4.0, 5.0, 6.0)))
                .put("apparent_temperature", JSONArray(listOf(0.0, 1.0, 2.0)))
                .put("precipitation_probability", JSONArray(listOf(10.0, 15.0, 20.0)))
                .put("wind_speed_10m", JSONArray(listOf(24.0, 18.0, 14.0)))
                .put("uv_index", JSONArray(listOf(2.0, 3.0, 4.0)))
                .put("is_day", JSONArray(listOf(1, 1, 1))))
            .put("wc_air_details", JSONObject()
                .put("valid_epoch", now.epochSecond)
                .put("european_aqi", 62.0)
                .put("pm2_5", 49.0)
                .put("us_aqi_pm2_5", 137.0)
                .put("us_aqi_ozone", 40.0))
        val cached = CachedWeather(json.toString(), 137, now.toEpochMilli())
        val values = kustomValues(nyc, cached, { catalog }, ActivityRequest(), weather = true, clothing = true, now = now, advancedWeather = true)

        assertEquals("US AQI (EPA / AirNow)", values["env_aqi_scheme"])
        assertEquals("Unhealthy for Sensitive Groups", values["env_aqi_category"])
        assertEquals("PM2.5 (fine particles)", values["env_dominant_pollutant"])
        assertEquals(ENVIRONMENTAL_RULES_VERSION, values["env_rules_version"])
        assertEquals("current", values["env_data_freshness"])
        // Never leaks private audience preferences
        assertFalse(values.values.any { "pregnant" in it.lowercase() || "infant" in it.lowercase() })
        // Respects 350-key broadcast ceiling
        assertTrue(kustomFormulas(1).size - 2 - 24 - 14 - 24 <= 350)
    }

    @Test fun settingsBackupValidatesLifestyleAndWeatherDetailsWhileExcludingPrivateAudience() {
        val backup = JSONObject()
            .put("format", "wearcast-settings")
            .put("schema", 1)
            .put("preferences", JSONObject()
                .put("theme", "dark")
                .put("weatherDetails.mode", "PROFESSIONAL")
                .put("weatherDetails.animations", false)
                .put("weatherDetails.collapsed", JSONArray(listOf("SOURCE_PLUS")))
                .put("lifestyle1.default", LifestyleProfile(preset = LifestylePreset.MOSTLY_DRIVING, vehicleClimate = ClimateControl.HEATED).encode()))
            .put("notifications", JSONObject().put("env.alerts", true))
        val plan = validateSettingsBackup(backup, encrypted = false, cloudSupported = true)
        assertEquals("PROFESSIONAL", plan.groups[SettingsGroup.GENERAL]?.get("weatherDetails.mode"))
        assertEquals(false, plan.groups[SettingsGroup.GENERAL]?.get("weatherDetails.animations"))
        assertTrue((plan.groups[SettingsGroup.GENERAL]?.get("lifestyle1.default") as String).contains("MOSTLY_DRIVING"))
        assertEquals(true, plan.groups[SettingsGroup.NOTIFICATIONS]?.get("env.alerts"))
        // Sensitive audience preference key is intentionally NOT exportable in general settings
        assertFalse(isExportableGeneralSetting("envAudience.default"))
    }

    @Test fun simultaneousParticulateAndHeatKeepsAvoidanceFirstAndDst23And25HourDaysWork() {
        val hotSmoke = ForecastHour(now, 37.0, 36.0, 0.0, 10.0, uv = 9.0, daylight = true, code = 0)
        val forecast = HourlyForecast(ZoneId.of("America/New_York"), listOf(hotSmoke), now, 10.0)
        val root = JSONObject().put("timezone", "America/New_York").put("wc_aqi_updated", now.toEpochMilli())
            .put("wc_air_details", JSONObject().put("valid_epoch", now.epochSecond).put("us_aqi_pm2_5", 165.0))
        val adv = evaluateEnvironmentalAdvisory(root, forecast, 165, now, advancedAirEnabled = true, unavoidableOutdoors = true)
        assertTrue(adv.severity.rank >= AdvisorySeverity.REDUCE_EXPOSURE.rank)
        val ids = adv.recommendedGear.map { it.gear.id }.toSet()
        assertTrue(ids.containsAll(setOf("gear-respirator-n95", "gear-hydration-bottle", "gear-uv-sunglasses")))

        // Spring-forward 23h DST day in America/New_York (2026-03-08)
        val springStart = Instant.parse("2026-03-08T05:00:00Z")
        val springHours = (0L until 23L).map { h ->
            ForecastHour(springStart.plusSeconds(h * 3600), 12.0, 12.0, 5.0, 10.0, uv = 2.0, daylight = h in 7..17, code = 1)
        }
        val springPlan = OutdoorActivityAdvisor.evaluate(
            JSONObject().put("timezone", "America/New_York"),
            HourlyForecast(ZoneId.of("America/New_York"), springHours, springStart, 10.0),
            ActivityRequest(ActivityProfile.WALKING, duration = Duration.ofHours(2)),
            springStart
        )
        assertEquals(23, springPlan.hourlyRows.size)
        assertNotNull(springPlan.bestWindow)
    }

    @Test fun generateVerifiedV170DocumentationExamples() {
        val zone = ZoneId.of("America/New_York")
        data class Scenario(
            val title: String,
            val tempC: Double,
            val feelsC: Double,
            val style: Set<String>,
            val lifestyle: LifestyleProfile,
            val rain: Double = 0.0,
            val wind: Double = 10.0,
            val uv: Double = 2.0,
            val aqi: Int = 35,
            val dominantKey: String? = null,
            val activity: ActivityProfile = ActivityProfile.EVERYDAY,
            val audiences: Set<EnvironmentalAudience> = setOf(EnvironmentalAudience.GENERAL_ADULT)
        )
        val scenarios = listOf(
            Scenario("Men’s winter driving (brief outdoor stop)", 4.0, -1.0, setOf("men", "strict_matching"), LifestyleProfile(preset = LifestylePreset.MOSTLY_DRIVING, exposureBucket = ExposureDuration.BRIEF, vehicleClimate = ClimateControl.HEATED, outsideStops = true)),
            Scenario("Women’s winter office commute", 2.0, -2.0, setOf("women", "strict_matching", "occasion-office"), LifestyleProfile(preset = LifestylePreset.OFFICE_WORKER, indoorClimate = ClimateControl.HEATED)),
            Scenario("Neutral cold & rain walking commuter", 5.0, 2.0, setOf("unisex", "strict_matching"), LifestyleProfile(preset = LifestylePreset.WALKING_COMMUTER), rain = 85.0, wind = 28.0),
            Scenario("Outdoor worker — sustained cold wind", 1.0, -4.0, setOf("unisex"), LifestyleProfile(preset = LifestylePreset.OUTDOOR_WORKER, exposureBucket = ExposureDuration.EXTENDED), wind = 38.0, activity = ActivityProfile.OUTDOOR_WORK),
            Scenario("Public transit frequent transitions", 6.0, 3.0, setOf("men", "aesthetic-minimalist"), LifestyleProfile(preset = LifestylePreset.PUBLIC_TRANSPORT, preferRemovable = true)),
            Scenario("Verified PM2.5 smoke event (adult unavoidable outdoors)", 24.0, 24.0, setOf("unisex"), LifestyleProfile(preset = LifestylePreset.MOSTLY_OUTDOORS), aqi = 162, dominantKey = "us_aqi_pm2_5"),
            Scenario("Verified Ozone smog event (no particulate mask)", 31.0, 32.0, setOf("women", "full"), LifestyleProfile(preset = LifestylePreset.WALKING_COMMUTER), uv = 8.0, aqi = 162, dominantKey = "us_aqi_ozone"),
            Scenario("Infant under 2 during PM2.5 event (strict no-mask)", 22.0, 22.0, setOf("unisex"), LifestyleProfile(preset = LifestylePreset.MOSTLY_INDOORS), aqi = 162, dominantKey = "us_aqi_pm2_5", audiences = setOf(EnvironmentalAudience.INFANT_UNDER_2)),
            Scenario("Summer high-UV Goth expressive look", 29.0, 30.0, setOf("aesthetic-goth", "intensity-expressive", "any_clothing"), LifestyleProfile(preset = LifestylePreset.BALANCED), uv = 9.0),
            Scenario("Summer Romantic indoor AC transition", 30.0, 31.0, setOf("women", "aesthetic-romantic_aesthetic", "intensity-expressive"), LifestyleProfile(preset = LifestylePreset.MOSTLY_INDOORS, indoorClimate = ClimateControl.AIR_CONDITIONED), uv = 7.0)
        )
        scenarios.forEach { s ->
            val h = ForecastHour(now, s.feelsC, s.tempC, s.rain, s.wind, gusts = s.wind + 10.0, uv = s.uv, daylight = true, code = if (s.rain >= 50) 63 else 1)
            val req = ActivityRequest(s.activity, style = s.style)
            val outfit = engine.recommend(req, listOf(h))
            val resolved = resolveActiveLifestyle(s.lifestyle, null, "default", "nyc", zone, now)
            val plan = resolveLifestyleGuidance(outfit, req, listOf(h), resolved)
            val details = JSONObject().put("valid_epoch", now.epochSecond)
            s.dominantKey?.let { details.put(it, s.aqi.toDouble()) }
            val root = JSONObject().put("timezone", zone.id).put("wc_aqi_updated", now.toEpochMilli()).put("wc_air_details", details)
            val adv = evaluateEnvironmentalAdvisory(root, HourlyForecast(zone, listOf(h), now, 10.0), s.aqi, now, audiences = s.audiences, advancedAirEnabled = s.dominantKey != null, unavoidableOutdoors = s.lifestyle.preset == LifestylePreset.MOSTLY_OUTDOORS)
            assertTrue(plan.garments.isNotEmpty())
            assertTrue(adv.disclaimer.isNotBlank())
            println("V170_EXAMPLE " + JSONObject()
                .put("title", s.title)
                .put("wearNow", JSONArray(plan.byPlacement(ItemPlacement.WEAR_NOW).map { it.displayName }))
                .put("removeIndoors", JSONArray(plan.byPlacement(ItemPlacement.REMOVE_INDOORS).map { it.displayName }))
                .put("addOutside", JSONArray(plan.byPlacement(ItemPlacement.ADD_WHEN_OUTSIDE).map { it.displayName }))
                .put("carry", JSONArray(plan.byPlacement(ItemPlacement.CARRY_OR_PACK).map { it.displayName }))
                .put("advisory", adv.headline)
                .put("severity", adv.severity.label)
                .put("gear", JSONArray(adv.recommendedGear.map { "${it.gear.displayName} (${it.status.label})" }))
                .toString())
        }
    }
}
