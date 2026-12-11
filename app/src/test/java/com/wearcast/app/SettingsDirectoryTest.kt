package com.wearcast.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsDirectoryTest {
    @Test fun findsCategoriesByLabelAndDescriptionAcrossCaseAndWhitespace() {
        assertEquals(listOf(SettingsArea.APPEARANCE), settingsSearch("  WALLPAPER  unitS "))
        assertEquals(listOf(SettingsArea.BACKUP), settingsSearch("export JSON"))
        assertEquals(listOf(SettingsArea.WIDGETS), settingsSearch("KWGT"))
        assertEquals(listOf(SettingsArea.APPEARANCE), settingsSearch("dark mode"))
        assertEquals(listOf(SettingsArea.ABOUT), settingsSearch("app updates"))
        assertEquals(SettingsArea.entries.toList(), settingsSearch(" "))
        assertTrue(settingsSearch("unlisted fixture").isEmpty())
    }
}
