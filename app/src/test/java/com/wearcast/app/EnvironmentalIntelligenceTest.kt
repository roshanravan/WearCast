package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class EnvironmentalIntelligenceTest {
    private val now = Instant.parse("2026-12-25T15:00:00Z")

    private fun baseForecast(hours: List<ForecastHour>) =
        HourlyForecast(ZoneId.of("America/New_York"), hours, now, 10.0)

    private fun sampleHour(
        offsetHours: Long = 0,
        tempC: Double? = 18.0,
        rain: Double? = 10.0,
        wind: Double? = 12.0,
        uv: Double? = 2.0,
        code: Int? = 1,
        daylight: Boolean? = true,
        visibility: Double? = 16000.0
    ) = ForecastHour(
        start = now.plusSeconds(offsetHours * 3600),
        apparent = tempC,
        temperature = tempC,
        rain = rain,
        wind = wind,
        gusts = wind?.plus(5.0),
        windDirection = 315.0,
        visibility = visibility,
        uv = uv,
        humidity = 55.0,
        dewPoint = 8.0,
        daylight = daylight,
        code = code,
        precipitationMm = if ((rain ?: 0.0) >= 60.0) 3.0 else 0.0
    )

    private fun rootWithAir(usSub: Map<String, Double> = emptyMap(), euAqi: Double? = null, pollen: Map<String, Double> = emptyMap()): JSONObject {
        val details = JSONObject().put("valid_epoch", now.epochSecond)
        usSub.forEach { (k, v) -> details.put(k, v) }
        euAqi?.let { details.put("european_aqi", it) }
        pollen.forEach { (k, v) -> details.put(k, v) }
        return JSONObject()
            .put("timezone", "America/New_York")
            .put("wc_aqi_updated", now.toEpochMilli())
            .put("wc_aqi_source", "Open-Meteo / CAMS")
            .put("wc_air_details", details)
    }

    @Test fun usAqiBoundariesAndEpa2024Pm25BreakpointsAreAccurate() {
        assertEquals(UsAqiCategory.GOOD, UsAqiCategory.from(0))
        assertEquals(UsAqiCategory.GOOD, UsAqiCategory.from(50))
        assertEquals(UsAqiCategory.MODERATE, UsAqiCategory.from(51))
        assertEquals(UsAqiCategory.MODERATE, UsAqiCategory.from(100))
        assertEquals(UsAqiCategory.UNHEALTHY_FOR_SENSITIVE, UsAqiCategory.from(101))
        assertEquals(UsAqiCategory.UNHEALTHY_FOR_SENSITIVE, UsAqiCategory.from(150))
        assertEquals(UsAqiCategory.UNHEALTHY, UsAqiCategory.from(151))
        assertEquals(UsAqiCategory.UNHEALTHY, UsAqiCategory.from(200))
        assertEquals(UsAqiCategory.VERY_UNHEALTHY, UsAqiCategory.from(201))
        assertEquals(UsAqiCategory.VERY_UNHEALTHY, UsAqiCategory.from(300))
        assertEquals(UsAqiCategory.HAZARDOUS, UsAqiCategory.from(301))
        assertEquals(UsAqiCategory.HAZARDOUS, UsAqiCategory.from(620))
        assertNull(UsAqiCategory.from(-1))
        assertNull(UsAqiCategory.from(null))

        // Updated EPA May 2024 PM2.5 24-hour breakpoints: 9.0 -> 50, 9.1 -> 51, 35.4 -> 100, 35.5 -> 101, 55.4 -> 150, 125.4 -> 200
        assertEquals(50, calculateEpa2024Pm25Aqi(9.0))
        assertEquals(51, calculateEpa2024Pm25Aqi(9.1))
        assertEquals(100, calculateEpa2024Pm25Aqi(35.4))
        assertEquals(101, calculateEpa2024Pm25Aqi(35.5))
        assertEquals(150, calculateEpa2024Pm25Aqi(55.4))
        assertEquals(200, calculateEpa2024Pm25Aqi(125.4))
        assertTrue(calculateEpa2024Pm25Aqi(350.0)!! > 500)
        assertNull(calculateEpa2024Pm25Aqi(-2.0))
    }

    @Test fun euAqiScaleIsStrictlySeparateFromUsAqi() {
        assertEquals(EuAqiCategory.GOOD, EuAqiCategory.from(0.0))
        assertEquals(EuAqiCategory.FAIR, EuAqiCategory.from(25.0))
        assertEquals(EuAqiCategory.MODERATE, EuAqiCategory.from(45.0))
        assertEquals(EuAqiCategory.POOR, EuAqiCategory.from(65.0))
        assertEquals(EuAqiCategory.VERY_POOR, EuAqiCategory.from(85.0))
        assertEquals(EuAqiCategory.EXTREMELY_POOR, EuAqiCategory.from(115.0))
        assertNull(EuAqiCategory.from(-5.0))

        // US AQI unavailable, EU AQI 72 (Poor) must NOT be mislabeled as US Moderate!
        val root = rootWithAir(euAqi = 72.0).apply { put("wc_aqi_updated", 0L) }
        val advisory = evaluateEnvironmentalAdvisory(
            root = root,
            forecast = baseForecast(listOf(sampleHour())),
            rawUsAqi = -1,
            now = now,
            advancedAirEnabled = true
        )
        assertEquals(AqiScheme.EU_EAQI, advisory.activeAqiScheme)
        assertEquals(EuAqiCategory.POOR, advisory.euAqiCategory)
        assertNull(advisory.usAqiCategory)
        assertTrue(advisory.headline.contains("EU AQI 72"))
    }

    @Test fun particulateDominantOffersConditionalAdultRespiratorButExcludesInfantsMinorsAndGases() {
        val forecast = baseForecast(listOf(sampleHour()))

        // 1. Verified PM2.5 dominant AQI 162 -> Adult unavoidable outdoors gets conditional N95 respirator
        val pmRoot = rootWithAir(usSub = mapOf("us_aqi_pm2_5" to 162.0, "us_aqi_ozone" to 42.0))
        val adultPm = evaluateEnvironmentalAdvisory(pmRoot, forecast, 162, now, advancedAirEnabled = true, unavoidableOutdoors = true)
        assertEquals(DominantPollutant.PM2_5, adultPm.dominantPollutant)
        assertTrue(adultPm.recommendedGear.any { it.gear.id == "gear-respirator-n95" && it.status == GearRecommendationStatus.CONDITIONAL })

        // 2. Infant under 2 -> STRICTLY NO respirator or mask
        val infantPm = evaluateEnvironmentalAdvisory(pmRoot, forecast, 162, now, audiences = setOf(EnvironmentalAudience.INFANT_UNDER_2), advancedAirEnabled = true, unavoidableOutdoors = true)
        assertFalse(infantPm.recommendedGear.any { it.gear.id == "gear-respirator-n95" })
        assertTrue(infantPm.actions.any { "under age 2 must NEVER wear masks" in it })

        // 3. Child / teen only -> NO auto-assigned adult respirator
        val childPm = evaluateEnvironmentalAdvisory(pmRoot, forecast, 162, now, audiences = setOf(EnvironmentalAudience.CHILD_TEEN), advancedAirEnabled = true, unavoidableOutdoors = true)
        assertFalse(childPm.recommendedGear.any { it.gear.id == "gear-respirator-n95" })
        assertTrue(childPm.actions.any { "NIOSH does not approve child-sized respirators" in it })

        // 4. Ozone dominant AQI 162 -> NO particulate respirator & explicit action + limitation
        val ozoneRoot = rootWithAir(usSub = mapOf("us_aqi_ozone" to 162.0, "us_aqi_pm2_5" to 38.0))
        val adultOzone = evaluateEnvironmentalAdvisory(ozoneRoot, forecast, 162, now, advancedAirEnabled = true, unavoidableOutdoors = true)
        assertEquals(DominantPollutant.OZONE, adultOzone.dominantPollutant)
        assertFalse(adultOzone.recommendedGear.any { it.gear.id == "gear-respirator-n95" })
        assertTrue(adultOzone.actions.any { "do NOT filter gases" in it })
        assertTrue(adultOzone.limitations.any { "do NOT filter gases" in it })

        // 5. Unknown dominant pollutant (no subindices) -> NO particulate respirator!
        val unknownRoot = JSONObject().put("timezone", "America/New_York").put("wc_aqi_updated", now.toEpochMilli())
        val adultUnknown = evaluateEnvironmentalAdvisory(unknownRoot, forecast, 162, now, advancedAirEnabled = false, unavoidableOutdoors = true)
        assertEquals(DominantPollutant.UNKNOWN, adultUnknown.dominantPollutant)
        assertFalse(adultUnknown.recommendedGear.any { it.gear.id == "gear-respirator-n95" })

        // 6. Official severe warning overrides respirator guidance
        val severeAlert = OfficialAlert(
            id = "nws-1", title = "Air Quality / Wildfire Warning", issuer = "NWS", severity = "Extreme",
            effective = now.minusSeconds(600), expires = now.plusSeconds(7200),
            area = "Metro", url = "https://www.weather.gov/alerts", instructions = "Evacuate or shelter indoors immediately."
        )
        val alertPm = evaluateEnvironmentalAdvisory(pmRoot, forecast, 162, now, alerts = listOf(severeAlert), advancedAirEnabled = true, unavoidableOutdoors = true)
        assertEquals(AdvisorySeverity.AVOID_OR_OFFICIAL_ALERT, alertPm.severity)
        assertFalse(alertPm.recommendedGear.any { it.gear.id == "gear-respirator-n95" })
    }

    @Test fun pollenHonestUnavailableVsRealZeroAndGearCatalogDistinctFromClothing() {
        val file = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }
        val clothingIds = MasterCatalog.read(file.readText()).items.map { it.id }.toSet()
        assertTrue(ProtectiveEquipmentCatalog.allIds().intersect(clothingIds).isEmpty())

        val forecast = baseForecast(listOf(sampleHour()))
        val noPollen = evaluateEnvironmentalAdvisory(rootWithAir(), forecast, 30, now, advancedAirEnabled = true)
        assertTrue(noPollen.pollenStatus.contains("Unavailable does not mean zero"))

        val zeroPollen = evaluateEnvironmentalAdvisory(rootWithAir(pollen = mapOf("grass_pollen" to 0.0)), forecast, 30, now, advancedAirEnabled = true)
        assertEquals(0.0, zeroPollen.pollenReadings["Grass"])
        assertTrue(zeroPollen.pollenStatus.contains("0 grains/m³"))
    }

    @Test fun uvCategoriesAndProtectionGearMatchEpaWho() {
        assertEquals(UvCategory.LOW, UvCategory.from(0.0))
        assertEquals(UvCategory.LOW, UvCategory.from(2.0))
        assertEquals(UvCategory.MODERATE, UvCategory.from(3.0))
        assertEquals(UvCategory.HIGH, UvCategory.from(7.0))
        assertEquals(UvCategory.VERY_HIGH, UvCategory.from(9.0))
        assertEquals(UvCategory.EXTREME, UvCategory.from(11.4))

        val highUv = evaluateEnvironmentalAdvisory(rootWithAir(), baseForecast(listOf(sampleHour(uv = 8.5))), 25, now)
        assertEquals(UvCategory.VERY_HIGH, highUv.uvCategory)
        val gearIds = highUv.recommendedGear.map { it.gear.id }.toSet()
        assertTrue(gearIds.containsAll(setOf("gear-uv-sunglasses", "gear-sun-hat-upf", "gear-sunscreen")))
    }

    @Test fun outdoorActivityAdvisorExcludesSevereHazardsAndNeverClaimsSafe() {
        // Hours 0..1 have thunderstorm (disqualifying), Hours 2..3 are clear & calm, Hours 4..5 have heavy rain
        val hours = listOf(
            sampleHour(0, tempC = 20.0, rain = 90.0, code = 95),
            sampleHour(1, tempC = 20.0, rain = 80.0, code = 95),
            sampleHour(2, tempC = 21.0, rain = 5.0, wind = 10.0, uv = 2.0, code = 1),
            sampleHour(3, tempC = 21.0, rain = 5.0, wind = 10.0, uv = 2.0, code = 1),
            sampleHour(4, tempC = 19.0, rain = 85.0, code = 65),
            sampleHour(5, tempC = 19.0, rain = 85.0, code = 65)
        )
        val root = JSONObject().put("timezone", "America/New_York").put("wc_aqi_updated", now.toEpochMilli())
            .put("wc_air_details", JSONObject().put("valid_epoch", now.epochSecond)
                .put("hourly_time", JSONArray(hours.map { it.start.epochSecond }))
                .put("hourly_us_aqi", JSONArray(listOf(40, 40, 28, 30, 45, 45))))
        val plan = OutdoorActivityAdvisor.evaluate(
            root = root,
            forecast = baseForecast(hours),
            request = ActivityRequest(ActivityProfile.WALKING, duration = Duration.ofHours(2)),
            now = now
        )
        assertNotNull(plan.bestWindow)
        assertEquals(hours[2].start, plan.bestWindow!!.start)
        assertEquals(HazardTier.FAVORABLE, plan.bestWindow!!.worstTier)
        assertFalse(plan.statusSummary.contains("safe to go", ignoreCase = true))
        assertTrue(plan.bestWindow!!.label.contains("Comparatively favorable"))
    }

    @Test fun staleAirDataAndEuAqiExclusionsAreHandledSafely() {
        val hours = listOf(sampleHour(0), sampleHour(1))
        val staleTimestamp = now.minusSeconds(WeatherService.STALE_MILLIS / 1000 + 3600).toEpochMilli()
        val staleRoot = JSONObject().put("timezone", "America/New_York").put("wc_aqi_updated", staleTimestamp)
            .put("wc_air_details", JSONObject().put("valid_epoch", now.minusSeconds(15000).epochSecond)
                .put("hourly_time", JSONArray(hours.map { it.start.epochSecond }))
                .put("hourly_us_aqi", JSONArray(listOf(25, 25))))
        // Stale AQI must NOT be treated as favorable air quality in advisory or OutdoorActivityAdvisor
        val staleAdv = evaluateEnvironmentalAdvisory(staleRoot, baseForecast(hours), 25, now, advancedAirEnabled = true)
        assertEquals(AvailabilityReason.STALE, staleAdv.usAqi.availability)
        assertNull(staleAdv.usAqi.value)
        val stalePlan = OutdoorActivityAdvisor.evaluate(
            root = staleRoot,
            forecast = baseForecast(hours),
            request = ActivityRequest(ActivityProfile.WALKING, duration = Duration.ofHours(1)),
            now = now,
            rawUsAqi = 25
        )
        assertTrue(stalePlan.hourlyRows.all { it.air == HazardTier.UNKNOWN })

        // EU AQI Very Poor with Ozone dominant -> NO particulate respirator & explicit gas action
        val euOzoneRoot = rootWithAir(euAqi = 85.0).apply {
            put("wc_aqi_updated", 0L)
            getJSONObject("wc_air_details").put("european_aqi_ozone", 85.0).put("european_aqi_pm2_5", 20.0)
        }
        val euOzone = evaluateEnvironmentalAdvisory(euOzoneRoot, baseForecast(hours), -1, now, advancedAirEnabled = true)
        assertEquals(EuAqiCategory.VERY_POOR, euOzone.euAqiCategory)
        assertFalse(euOzone.recommendedGear.any { it.gear.id == "gear-respirator-n95" })
        assertTrue(euOzone.actions.any { "do NOT filter gases" in it })

        // EU AQI Poor with PM2.5 + Infant under 2 -> strict no-mask action & no respirator
        val euPmRoot = rootWithAir(euAqi = 68.0).apply {
            put("wc_aqi_updated", 0L)
            getJSONObject("wc_air_details").put("european_aqi_pm2_5", 68.0)
        }
        val euInfant = evaluateEnvironmentalAdvisory(euPmRoot, baseForecast(hours), -1, now, audiences = setOf(EnvironmentalAudience.INFANT_UNDER_2), advancedAirEnabled = true)
        assertFalse(euInfant.recommendedGear.any { it.gear.id == "gear-respirator-n95" })
        assertTrue(euInfant.actions.any { "under age 2 must NEVER wear masks" in it })

        // Wardrobe matching: READY non-respiratory item matches, LAUNDRY does not, respirator NEVER auto-matched
        val readyGlasses = WardrobeItem(profileId = "default", catalogId = "sunglasses", name = "Polarized shades", category = ClothingCategory.ACCESSORY, availability = GarmentAvailability.READY)
        val laundryBoots = WardrobeItem(profileId = "default", catalogId = "insulated-winter-boots", name = "Snow boots", category = ClothingCategory.FOOTWEAR, availability = GarmentAvailability.LAUNDRY)
        assertEquals("Polarized shades", ProtectiveEquipmentCatalog.findOwnedMatch(ProtectiveEquipmentCatalog.gear("gear-uv-sunglasses"), listOf(readyGlasses, laundryBoots)))
        assertNull(ProtectiveEquipmentCatalog.findOwnedMatch(ProtectiveEquipmentCatalog.gear("gear-winter-traction"), listOf(readyGlasses, laundryBoots)))
        assertNull(ProtectiveEquipmentCatalog.findOwnedMatch(ProtectiveEquipmentCatalog.gear("gear-respirator-n95"), listOf(readyGlasses)))
    }
}
