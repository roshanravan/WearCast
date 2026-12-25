package com.wearcast.app

import org.junit.Assert.*
import org.junit.Test

class WeatherDetailsAppearanceTest {
    @Test fun sourcePlusIsAlwaysPinnedLastAndCollapsedByDefault() {
        val defaultSettings = WeatherDetailsSettings()
        assertEquals(WeatherDetailsMode.VISUAL, defaultSettings.mode)
        assertEquals(WeatherDetailSection.SOURCE_PLUS, defaultSettings.orderedSections().last())
        assertTrue(WeatherDetailSection.SOURCE_PLUS in defaultSettings.collapsed)

        // Attempting to move Source+ up does nothing
        val attemptedMove = defaultSettings.moveSection(WeatherDetailSection.SOURCE_PLUS, -5)
        assertEquals(WeatherDetailSection.SOURCE_PLUS, attemptedMove.orderedSections().last())

        // Even if customOrder puts Source+ first, orderedSections() still pins Source+ last
        val hostile = WeatherDetailsSettings(
            mode = WeatherDetailsMode.PROFESSIONAL,
            customOrder = listOf(WeatherDetailSection.SOURCE_PLUS, WeatherDetailSection.WIND, WeatherDetailSection.TEMPERATURE)
        )
        assertEquals(WeatherDetailSection.SOURCE_PLUS, hostile.orderedSections().last())
        assertEquals(WeatherDetailSection.WIND, hostile.orderedSections().first())

        // Reordering movable sections preserves Source+ last
        val moved = defaultSettings.moveSection(WeatherDetailSection.TEMPERATURE, 2)
        assertEquals(WeatherDetailSection.SOURCE_PLUS, moved.orderedSections().last())
        assertEquals(WeatherDetailSection.TEMPERATURE, moved.orderedSections()[2])
    }
}
