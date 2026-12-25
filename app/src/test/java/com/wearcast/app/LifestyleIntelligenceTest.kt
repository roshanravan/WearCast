package com.wearcast.app

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class LifestyleIntelligenceTest {
    private val catalog by lazy {
        val file = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }
        MasterCatalog.read(file.readText())
    }
    private val engine by lazy { RecommendationEngine(catalog) }

    private fun hour(tempC: Double, feelsC: Double = tempC, rain: Double = 0.0, wind: Double = 10.0, uv: Double = 1.0) =
        ForecastHour(Instant.parse("2026-12-25T14:00:00Z"), feelsC, tempC, rain, wind, uv = uv, daylight = true)

    @Test fun balancedDefaultPreservesExactLegacyOutput() {
        val weather = listOf(hour(4.0, 0.0))
        val request = ActivityRequest(style = setOf("men", "strict_matching"))
        val base = engine.recommend(request, weather)
        val resolved = resolveActiveLifestyle(LifestyleProfile(), null, "default", "nyc", ZoneId.of("America/New_York"), weather.first().start)
        val plan = resolveLifestyleGuidance(base, request, weather, resolved)
        assertFalse(plan.changedFromLegacy)
        assertEquals(base.items.map { it.id }, plan.garments.map { it.item.id })
        assertEquals(base.lines(), plan.summaryLines())
    }

    @Test fun coldDrivingBriefStopRetainsThermalProtectionAndMenLabels() {
        val weather = listOf(hour(4.0, -1.0))
        val request = ActivityRequest(style = setOf("men", "strict_matching"))
        val base = engine.recommend(request, weather)
        val driving = LifestyleProfile(
            preset = LifestylePreset.MOSTLY_DRIVING,
            exposureBucket = ExposureDuration.BRIEF,
            vehicleClimate = ClimateControl.HEATED,
            outsideStops = true
        )
        val resolved = resolveActiveLifestyle(driving, null, "default", "nyc", ZoneId.of("America/New_York"), weather.first().start)
        val plan = resolveLifestyleGuidance(base, request, weather, resolved)

        assertTrue(plan.changedFromLegacy)
        assertEquals(base.items.map { it.id }.toSet(), plan.garments.map { it.item.id }.toSet())
        assertTrue(plan.garments.any { it.item.id == "thermal-leggings" && it.displayName == "Long johns (men’s thermal bottoms)" })
        assertTrue(plan.byPlacement(ItemPlacement.REMOVE_INDOORS).any { it.item.category == ClothingCategory.OUTER })
        assertTrue(plan.byPlacement(ItemPlacement.ADD_WHEN_OUTSIDE).any { it.item.id in setOf("warm-hat", "insulated-gloves") })
        assertTrue(plan.notes.any { "not guaranteed protection" in it })
    }

    @Test fun allTenPresetsProduceDeterministicDistinctGuidanceWithoutLosingProtection() {
        val weather = listOf(hour(3.0, -1.0, rain = 70.0, wind = 28.0))
        val request = ActivityRequest(style = setOf("unisex"))
        val base = engine.recommend(request, weather)
        val zone = ZoneId.of("America/New_York")
        val now = weather.first().start
        for (preset in LifestylePreset.entries) {
            val profile = LifestyleProfile(
                preset = preset,
                exposureBucket = if (preset == LifestylePreset.CUSTOM) ExposureDuration.MODERATE else ExposureDuration.UNKNOWN,
                indoorClimate = if (preset == LifestylePreset.CUSTOM) ClimateControl.HEATED else ClimateControl.UNKNOWN
            )
            val resolved = resolveActiveLifestyle(profile, null, "default", "nyc", zone, now)
            val first = resolveLifestyleGuidance(base, request, weather, resolved)
            val second = resolveLifestyleGuidance(base, request, weather, resolved)
            assertEquals(first, second)
            assertEquals(base.items.map { it.id }.toSet(), first.garments.map { it.item.id }.toSet())
            if (preset == LifestylePreset.OUTDOOR_WORKER) {
                assertTrue(first.notes.any { "workplace PPE" in it })
            }
        }
    }

    @Test fun todayOverrideExpiresAtLocalMidnightAndIsolatesProfileAndLocation() {
        val nyc = ZoneId.of("America/New_York")
        val morning = Instant.parse("2026-12-25T15:00:00Z") // 10:00 EST
        val beforeMidnight = Instant.parse("2026-12-26T04:59:59Z") // 23:59:59 EST
        val afterMidnight = Instant.parse("2026-12-26T05:00:00Z") // 00:00:00 EST Dec 26
        val durable = LifestyleProfile(id = "p1", preset = LifestylePreset.OFFICE_WORKER)
        val override = TodayLifestyleOverride.forToday(
            profileId = "p1",
            locationId = "nyc",
            zoneId = nyc,
            now = morning,
            profile = LifestyleProfile(id = "p1", preset = LifestylePreset.MOSTLY_OUTDOORS, exposureBucket = ExposureDuration.EXTENDED)
        )
        assertTrue(resolveActiveLifestyle(durable, override, "p1", "nyc", nyc, beforeMidnight).isOverride)
        assertFalse(resolveActiveLifestyle(durable, override, "p1", "nyc", nyc, afterMidnight).isOverride)
        assertFalse(resolveActiveLifestyle(durable, override, "p2", "nyc", nyc, morning).isOverride)
        assertFalse(resolveActiveLifestyle(durable, override, "p1", "oslo", nyc, morning).isOverride)
    }

    @Test fun drivingPresetNeverRelaxesMotorcycleProtection() {
        val weather = listOf(hour(6.0, 2.0, rain = 80.0, wind = 35.0))
        val motoReq = ActivityRequest(ActivityProfile.MOTORCYCLING, "Daily commuting", duration = Duration.ofHours(1))
        val base = engine.recommend(motoReq, weather)
        val driving = LifestyleProfile(preset = LifestylePreset.MOSTLY_DRIVING, vehicleClimate = ClimateControl.HEATED)
        val resolved = resolveActiveLifestyle(driving, null, "default", "nyc", ZoneId.of("UTC"), weather.first().start)
        val plan = resolveLifestyleGuidance(base, motoReq, weather, resolved)
        assertEquals(base.items.map { it.id }, plan.garments.map { it.item.id })
        assertTrue(plan.garments.filter { it.item.role == EquipmentRole.ESSENTIAL }.all { it.placement == ItemPlacement.WEAR_NOW })
        assertTrue(plan.notes.any { "never replace motorcycle protective equipment" in it })
    }

    @Test fun profileEncodeDecodeAndValidationRoundTrip() {
        val original = LifestyleProfile(
            id = "p1",
            preset = LifestylePreset.CUSTOM,
            exposureBucket = ExposureDuration.MODERATE,
            optionalMinutes = 75,
            outsideStops = true,
            commuteSegments = true,
            indoorClimate = ClimateControl.AIR_CONDITIONED,
            vehicleClimate = ClimateControl.HEATED,
            optionalIndoorTempC = 21.0,
            preferRemovable = true,
            heatedSeats = true,
            perPeriodExposure = mapOf("morning" to ExposureDuration.BRIEF, "evening" to ExposureDuration.EXTENDED),
            updatedAt = 1798200000000L
        )
        val encoded = original.encode()
        assertTrue(LifestyleProfile.isValidJson(encoded))
        assertEquals(original, LifestyleProfile.decode("p1", encoded))
        assertEquals(LifestyleProfile(id = "p1"), LifestyleProfile.decode("p1", "{not-json"))
        assertFalse(LifestyleProfile.isValidJson("{not-json"))
        assertTrue(isExportableGeneralSetting("lifestyle1.default"))
    }
}
