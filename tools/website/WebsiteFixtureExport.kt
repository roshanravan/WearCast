package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.ZoneId

class WebsiteFixtureExport {
    @Test fun exportFixtures() {
        val now = Instant.parse("2026-12-25T15:00:00Z")
        val zone = ZoneId.of("America/New_York")
        val hour = ForecastHour(now, -1.0, 3.0, 70.0, 28.0, uv = 1.0, daylight = true)
        val weather = listOf(hour)
        val request = ActivityRequest(style = setOf("unisex"))
        val catalog = MasterCatalog.read(File("src/main/assets/catalog.json").readText())
        val outfit = RecommendationEngine(catalog).recommend(request, weather)
        val lifestyles = LifestylePreset.entries.map { preset ->
            val profile = LifestyleProfile(
                preset = preset,
                exposureBucket = if (preset == LifestylePreset.CUSTOM) ExposureDuration.MODERATE else ExposureDuration.UNKNOWN,
                indoorClimate = if (preset == LifestylePreset.CUSTOM) ClimateControl.HEATED else ClimateControl.UNKNOWN
            )
            val active = resolveActiveLifestyle(profile, null, "default", "nyc", zone, now)
            val plan = resolveLifestyleGuidance(outfit, request, weather, active)
            JSONObject().put("title", preset.label).put("summary", preset.summary)
                .put("context", JSONObject(active.effective.encode()))
                .put("groups", JSONObject().apply {
                    ItemPlacement.entries.forEach { placement ->
                        put(placement.label, JSONArray(plan.byPlacement(placement).map { it.displayName }))
                    }
                }).put("notes", JSONArray(plan.notes))
        }
        data class Case(val name:String, val us:Int=-1, val eu:Double?=null, val pollutant:String?=null,
                        val audience:EnvironmentalAudience?=null, val stale:Boolean=false, val warning:Boolean=false)
        val cases = listOf(Case("Good", 40), Case("Moderate", 75), Case("Verified PM2.5", 162, pollutant="pm2_5"),
            Case("Ozone",162,pollutant="ozone"), Case("Unknown pollutant",162),
            Case("Infant under two",162,pollutant="pm2_5",audience=EnvironmentalAudience.INFANT_UNDER_2),
            Case("Child or teen",162,pollutant="pm2_5",audience=EnvironmentalAudience.CHILD_TEEN),
            Case("Sensitive audience", 120, pollutant="pm2_5", audience=EnvironmentalAudience.POLLUTION_SENSITIVE),
            Case("European AQI",eu=72.0), Case("Missing data"), Case("Stale reading",162,pollutant="pm2_5",stale=true),
            Case("Official warning",162,pollutant="pm2_5",warning=true))
        val environmental = cases.map { case ->
            val observed = if (case.stale) now.minusSeconds(86400) else now
            val details = JSONObject().put("valid_epoch", observed.epochSecond)
            case.eu?.let { details.put("european_aqi", it) }
            case.pollutant?.let { details.put("us_aqi_" + it, case.us) }
            val root = JSONObject().put("timezone", zone.id)
                .put("wc_aqi_updated", if (case.eu != null) 0L else observed.toEpochMilli())
                .put("wc_aqi_source", "Open-Meteo / CAMS").put("wc_air_details", details)
            val alerts = if (case.warning) listOf(OfficialAlert("synthetic", "Wildfire warning", "NWS", "Extreme",
                now.minusSeconds(600), now.plusSeconds(3600), "Example area", "https://www.weather.gov/alerts", "Follow official instructions.")) else emptyList()
            val advisory = evaluateEnvironmentalAdvisory(root, HourlyForecast(zone, weather, now, 10.0), case.us, now,
                alerts = alerts, audiences = setOfNotNull(case.audience), advancedAirEnabled = true, unavoidableOutdoors = true)
            JSONObject().put("title", case.name).put("headline", advisory.headline)
                .put("scheme", advisory.activeAqiScheme?.label ?: "Unavailable")
                .put("category", advisory.usAqiCategory?.label ?: advisory.euAqiCategory?.label ?: "Unavailable")
                .put("value", advisory.usAqi.value?.toString() ?: advisory.euAqi.value?.toString() ?: "Unavailable")
                .put("freshness", if (case.eu != null) advisory.euAqi.freshnessLabel else advisory.usAqi.freshnessLabel)
                .put("color", (advisory.usAqiCategory?.colorHex ?: advisory.euAqiCategory?.colorHex)?.toString(16)?.takeLast(6) ?: "").put("pollutant", advisory.dominantPollutant.name)
                .put("actions", JSONArray(advisory.actions)).put("limitations", JSONArray(advisory.limitations))
                .put("gear", JSONArray(advisory.recommendedGear.map { it.gear.displayName + " (" + it.status.name + ")" }))
        }
        val guide = "V1.7.0_PRACTICAL_EXAMPLES.md"
        val practical = buildList {
            fun record(title: String, input: String, advice: List<String>, file: String = guide) {
                add(JSONObject().put("cells", JSONArray(listOf(title, input, advice.joinToString(" · "))))
                    .put("guide", file).put("release", "1.7.0").put("format", "comparison"))
            }
            for (presentation in listOf("men", "women", "unisex")) {
                for (matching in listOf("flexible", "strict_matching")) {
                    val dry = listOf(hour.copy(rain = 0.0, wind = 8.0))
                    val result = RecommendationEngine(catalog).recommend(ActivityRequest(style = setOf(presentation, matching)), dry)
                    record("Cold-weather comparison: " + presentation + " / " + matching.replace('_', ' '),
                        "3 °C, feels −1 °C, dry, wind 8 km/h", result.lines(), "PERSONAL_CLOTHING_INTELLIGENCE.md")
                }
            }
            for ((activity, variant) in listOf(ActivityProfile.CYCLING to "Road", ActivityProfile.HIKING to "Trail",
                ActivityProfile.RUNNING to "Jogging", ActivityProfile.WALKING to "Commuting")) {
                val result = RecommendationEngine(catalog).recommend(ActivityRequest(activity, variant), weather)
                record(activity.label + " · " + variant, "3 °C, feels −1 °C, 70% rain, wind 28 km/h",
                    result.lines(), "activities/README.md")
            }
            val city = Place("New York", 40.7, -74.0)
            val stop = PackingStop(city, now.atZone(zone).toLocalDate(), now.atZone(zone).toLocalDate().plusDays(2))
            val traveler = PackingTraveler(WardrobeProfile(WardrobeStore.DEFAULT_PROFILE, "Example traveler"), 0, emptyList())
            val plan = generatePackingList("Winter trip", listOf(stop),
                listOf(PackingActivity(ActivityRequest(ActivityProfile.HIKING, "Trail"))), listOf(traveler), false,
                mapOf(city.id to HourlyForecast(zone, listOf(hour.copy(start = now.plusSeconds(3600))), now, null)), catalog, now)
            record("Travel packing · winter hiking in New York", "3-day trip, one eligible forecast hour, no laundry",
                plan.rows.map { it.quantity.toString() + " × " + it.name } + plan.notes, "SCENARIOS.md")
        }
        File("../site/verified-fixtures.json").writeText(JSONObject().put("version", "1.7.0")
            .put("weather", "3 °C, feels −1 °C, 70% rain, wind 28 km/h")
            .put("lifestyle", JSONArray(lifestyles)).put("environment", JSONArray(environmental))
            .put("practical", JSONArray(practical)).toString(2))
    }
}
