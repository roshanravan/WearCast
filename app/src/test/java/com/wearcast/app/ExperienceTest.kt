package com.wearcast.app

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate

class ExperienceTest {
    @Test fun setupSkipsUpgradesAndRestoredPreferences() {
        assertTrue(needsSetup(1,1,false,setOf("placeSchema","places")))
        assertFalse(needsSetup(1,2,false,emptySet()))
        assertFalse(needsSetup(1,1,true,emptySet()))
        assertFalse(needsSetup(1,1,false,setOf("notify")))
    }
    @Test fun presetsRetainCustomOrderAndVisibility() {
        val home = Dashboard("Custom",sections.reversed(),setOf("Metrics"))
        assertEquals(sections.reversed().dropLast(1),home.visible)
        val minimal = home.copy(mode = "Minimal")
        assertEquals(listOf("Metrics"),minimal.visible)
        assertEquals(home,minimal.copy(mode = "Custom"))
        assertFalse("What to Wear Now" in sections)
    }

    @Test fun customNotificationKeepsAdviceAndEstimate() {
        val data = mapOf("Outer" to "Rain shell","Footwear" to "Boots","Source" to "Provider")
        val studio = Studio("Custom",false,listOf("Source","Footwear","Outer"),setOf("Source"),"Go outside")
        val result = studio.format(data,"Hourly forecast estimate",listOf("Dangerous heat"))
        assertEquals("Go outside",result.title)
        assertEquals("Rain shell · Boots",result.collapsed)
        assertEquals("Boots · Rain shell\nDangerous heat\nHourly forecast estimate",result.expanded)
        val hidden = studio.copy(hidden = liveFields.toSet()).format(data,"Estimate", emptyList())
        assertTrue(hidden.expanded.contains("Rain shell"))
        assertFalse(hidden.expanded.contains("Provider"))
    }

    @Test fun detailedMetadataFollowsGarments() {
        val fields = liveFields.associateWith { it }
        val text = Studio("Detailed").format(fields,"Model",emptyList())
        assertTrue(text.expanded.indexOf("Equipment") < text.expanded.indexOf("Location"))
        assertTrue(text.expanded.contains("🥾 Footwear"))
        assertFalse(Studio("Minimal").format(fields,"Model",emptyList()).expanded.contains("Source"))
    }

    @Test fun futureDatesRespectBothNewYorkDstTransitions() {
        val zone = ZoneId.of("America/New_York")
        for (day in listOf(LocalDate.parse("2026-03-08"),LocalDate.parse("2026-11-01"))) {
            val start = day.atStartOfDay(zone).toInstant()
            val hours = (0..240).map { ForecastHour(start.plusSeconds(it*3600L), null, 10.0,null,null) }
            val forecast = HourlyForecast(zone,hours,null,null)
            val days = forecast.byLocalDay()
            assertEquals(if(day.monthValue==3) 23 else 25,days.getValue(day).size)
            val future = futureDays(days,day)
            assertEquals(day.plusDays(1),future.first().key)
            assertEquals(7,future.size)
            assertTrue(futureDays(days.filterKeys { it == day },day).isEmpty())
        }
    }

    @Test fun rainAndUvAvoidThresholdChatter() {
        val hour = ForecastHour(Instant.EPOCH,20.0,20.0,35.0,0.0,uv=2.7)
        val previous = ClothingAlertState(1,false,true,rainAhead=true)
        val state = clothingAlertState(hour,previous,listOf(hour))
        assertEquals(true,state.uv)
        assertEquals(true,state.rainAhead)
        assertTrue(clothingAlertMessages(previous,state).isEmpty())
    }
}
