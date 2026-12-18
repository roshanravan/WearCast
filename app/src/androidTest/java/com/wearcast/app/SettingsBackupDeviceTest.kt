package com.wearcast.app

import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Only run these portable-transfer cases on fresh disposable test installations. */
class SettingsBackupDeviceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val arguments get() = InstrumentationRegistry.getArguments()
    private val password = "synthetic-backup-device-password".toCharArray()
    private val filename = "synthetic-settings-backup.json"
    private val key = "synthetic-gemini-key-only"

    @Test fun exportSyntheticPortableBackup() {
        assumeTrue(arguments.getString("backupPhase") == "export" && backupSupportsCloud)
        context.getSharedPreferences("MainActivity", 0).edit().putString("theme", "amoled").putBoolean("fahrenheit", false)
            .putString("style1.family", "full,women,style_evening,strict_matching,aesthetic-goth,prefercolor-navy,convenience-machine_washable")
            .putStringSet("home.hidden", setOf("Weather")).commit()
        val oslo = Place("Oslo", 59.9139, 10.7522)
        PlaceStore(context).savePlaces(listOf(oslo))
        context.getSharedPreferences("MainActivity", 0).edit().putBoolean("home.weatherSnapshot", true)
            .putString("home.weatherFields", "wind_kmh|uv").putBoolean("weatherAdvanced:${oslo.id}", true)
            .putBoolean("weatherAirAdvanced:${oslo.id}", true).putInt("weatherHeading:${oslo.id}", 90).commit()
        context.getSharedPreferences("kustomBridge", 0).edit().putBoolean("weatherDetails", true)
            .putInt("forecastHours", 12).putBoolean("forecastImperial", true).putBoolean("forecastIcons", true).commit()
        context.getSharedPreferences("wardrobeAi", 0).edit().putString("model.gemini", "synthetic-model").commit()
        context.getSharedPreferences("productResearch", 0).edit().putString("provider", "GEMINI").putString("model.GEMINI", "synthetic-research-model").commit()
        WardrobeCloudKey(context, "gemini").save(key)
        WardrobeCloudKey(context, "openai").save("synthetic-openai-key-only")
        val standard = settingsExport(context).toString()
        assertFalse(standard.contains(key))
        assertFalse(standard.contains("credentials"))
        val encrypted = SettingsBackupCrypto.encrypt(settingsExport(context, true), password).toString()
        assertFalse(encrypted.contains(key))
        assertFalse(encrypted.contains("synthetic-openai-key-only"))
        File(context.filesDir, filename).writeText(encrypted)
    }

    @Test fun importOnIndependentInstallation() {
        assumeTrue(arguments.getString("backupPhase") == "import" && backupSupportsCloud)
        val gemini = WardrobeCloudKey(context, "gemini")
        val openai = WardrobeCloudKey(context, "openai")
        assertNull(gemini.read())
        assertNull(openai.read())
        val existingItem = WardrobeItem(profileId = WardrobeStore.DEFAULT_PROFILE, name = "Synthetic retained shell", category = ClothingCategory.OUTER)
        WardrobeStore(context).use { store ->
            store.save(existingItem)
            store.saveOutfit(WardrobeStore.DEFAULT_PROFILE, "Synthetic retained outfit", setOf(existingItem.id))
        }
        val envelope = JSONObject(File(context.filesDir, filename).readText())
        val plan = validateSettingsBackup(SettingsBackupCrypto.decrypt(envelope, password), true)
        val mandatory = setOf(SettingsGroup.CITIES, SettingsGroup.GENERAL, SettingsGroup.AI, SettingsGroup.RESEARCH, SettingsGroup.KWGT, SettingsGroup.CREDENTIALS)
        gemini.save("synthetic-existing-key")
        WardrobeCloudKey(context, "groq").save("synthetic-unlisted-key")
        restoreSettings(context, plan, mandatory, replaceCredentials = false)
        assertEquals("synthetic-existing-key", gemini.read())
        assertEquals("synthetic-openai-key-only", openai.read())
        assertEquals("synthetic-unlisted-key", WardrobeCloudKey(context, "groq").read())
        restoreSettings(context, plan, setOf(SettingsGroup.CREDENTIALS), replaceCredentials = true)
        assertEquals(key, gemini.read())
        assertEquals("synthetic-unlisted-key", WardrobeCloudKey(context, "groq").read())
        assertEquals("amoled", context.getSharedPreferences("MainActivity", 0).getString("theme", null))
        assertEquals(setOf("full","women","style_evening","strict_matching","aesthetic-goth","prefercolor-navy","convenience-machine_washable"), context.getSharedPreferences("MainActivity", 0).personalStyle("family"))
        assertEquals(setOf("Weather"), context.getSharedPreferences("MainActivity", 0).getStringSet("home.hidden", null))
        assertFalse(context.getSharedPreferences("MainActivity", 0).getBoolean("fahrenheit", true))
        val oslo = PlaceStore(context).places().single()
        assertEquals("Oslo", oslo.name)
        val preferences = context.getSharedPreferences("MainActivity", 0)
        assertTrue(preferences.getBoolean("home.weatherSnapshot", false))
        assertEquals("wind_kmh|uv", preferences.getString("home.weatherFields", null))
        assertTrue(preferences.getBoolean("weatherAdvanced:${oslo.id}", false))
        assertTrue(preferences.getBoolean("weatherAirAdvanced:${oslo.id}", false))
        assertEquals(90, preferences.getInt("weatherHeading:${oslo.id}", -1))
        val kwgt = context.getSharedPreferences("kustomBridge", 0)
        assertTrue(kwgt.getBoolean("weatherDetails", false))
        assertEquals(12, kwgt.getInt("forecastHours", 0))
        assertTrue(kwgt.getBoolean("forecastImperial", false))
        assertTrue(kwgt.getBoolean("forecastIcons", false))
        assertEquals("synthetic-model", context.getSharedPreferences("wardrobeAi", 0).getString("model.gemini", null))
        assertEquals("synthetic-research-model", context.getSharedPreferences("productResearch", 0).getString("model.GEMINI", null))
        assertTrue(runCatching { SettingsBackupCrypto.decrypt(envelope, "synthetic-invalid-password".toCharArray()) }.isFailure)
        assertEquals(key, gemini.read())
        WardrobeStore(context).use { store ->
            assertEquals(existingItem.id, store.items(WardrobeStore.DEFAULT_PROFILE).single().id)
            assertEquals("Synthetic retained outfit", store.outfits(WardrobeStore.DEFAULT_PROFILE).single().name)
        }
    }
}
