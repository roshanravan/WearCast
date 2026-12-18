package com.wearcast.app

import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TravelPackingTest {
    private val now = Instant.parse("2026-12-10T10:00:00Z")
    private val city = Place("New York", 40.7, -74.0)
    private val stop = PackingStop(city, LocalDate.parse("2026-12-10"), LocalDate.parse("2026-12-14"))
    private val zone = ZoneId.of("America/New_York")
    private val hour = ForecastHour(now.plusSeconds(3600), 3.0, 3.0, 85.0, 30.0)
    private val catalog = MasterCatalog.read(
        listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
            .first(File::isFile).readText()
    )

    @Test fun forecastRequiresFreshDataInsideTheTripAndFutureHours() {
        val lastNight = hour.copy(start = Instant.parse("2026-12-10T03:00:00Z"))
        val afterTrip = hour.copy(start = Instant.parse("2026-12-15T05:00:00Z"))
        val forecast = HourlyForecast(zone, listOf(lastNight, hour, afterTrip), now, null)
        assertEquals(listOf(hour), packingForecastHours(stop, forecast, now))
        assertTrue(packingForecastHours(stop, forecast.copy(updated = now.minusSeconds(20_000)), now).isEmpty())
    }

    @Test fun laundryChangesQuantitiesAndOnlyReadyOwnedItemsCount() {
        val forecast = HourlyForecast(zone, listOf(hour), now, null)
        val baseline = RecommendationEngine(catalog).recommend(ActivityRequest(), listOf(hour))
        val socks = baseline.items.first { it.category == ClothingCategory.SOCKS }
        val profile = WardrobeProfile(WardrobeStore.DEFAULT_PROFILE, "Primary traveler")
        val ready = WardrobeItem(profileId = profile.id, catalogId = socks.id, name = socks.name,
            category = socks.category, quantity = 2)
        val traveler = PackingTraveler(profile, 0, listOf(ready,
            ready.copy(availability = GarmentAvailability.LAUNDRY, quantity = 3)))
        fun build(laundry: Boolean) = generatePackingList("Winter trip", listOf(stop),
            listOf(PackingActivity(ActivityRequest(ActivityProfile.MOTORCYCLING))), listOf(traveler), laundry,
            mapOf(city.id to forecast), catalog, now)
        val plan = build(false)
        assertTrue(plan.notes.single().contains("1 of 5"))
        assertEquals(5, plan.rows.first { it.name == socks.name }.quantity)
        assertEquals(2, plan.rows.first { it.name == socks.name }.ready)
        assertEquals(3, build(true).rows.first { it.name == socks.name }.quantity)
        assertTrue(plan.rows.any { it.name.contains("helmet", ignoreCase = true) })
        assertEquals(plan, PackingList.read(plan.json()))
    }

    @Test fun winterTravelKeepsProfileSpecificThermalNames() {
        val cold = hour.copy(apparent=-5.0,temperature=-5.0)
        val forecast = HourlyForecast(zone,listOf(cold),now,null)
        val travelers = listOf(PackingTraveler(WardrobeProfile(WardrobeStore.DEFAULT_PROFILE,"Men"),0,emptyList(),setOf("men","strict_matching")),
            PackingTraveler(WardrobeProfile("fixture-women","Women"),0,emptyList(),setOf("women","strict_matching")))
        val plan = generatePackingList("Winter",listOf(stop),emptyList(),travelers,false,mapOf(city.id to forecast),catalog,now)
        assertTrue(plan.rows.any { it.traveler=="Men" && "Long johns" in it.name })
        assertTrue(plan.rows.any { it.traveler=="Women" && "Thermal base-layer leggings" in it.name })
        assertTrue("Thermal leggings" !in plan.shareText())
    }

    @Test fun destinationSpecificActivityAndIdenticalTravelerNicknamesStaySeparate() {
        val other = stop.copy(place = Place("Oslo", 59.9, 10.8))
        val travelers = List(2) { index ->
            PackingTraveler(WardrobeProfile("fixture-$index", "Sam"), 0, emptyList())
        }
        val plan = generatePackingList("Trip", listOf(stop, other),
            listOf(PackingActivity(ActivityRequest(ActivityProfile.MOTORCYCLING), other)),
            travelers, false, emptyMap(), catalog, now)
        assertTrue(plan.notes.first().contains("general preparation"))
        assertTrue(plan.notes.last().contains("Motorcycling"))
        assertTrue(plan.combinations.none { "New York · Motorcycling" in it })
        assertEquals(setOf("Sam (1)", "Sam (2)"), plan.rows.map(PackingRow::traveler).toSet())
    }
}
