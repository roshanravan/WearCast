package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SettingsBackupTest {
    private val password = "synthetic-test-password".toCharArray()
    private fun fixture() = JSONObject().put("format", "wearcast-settings").put("schema", 1)
        .put("preferences", JSONObject().put("theme", "amoled").put("fahrenheit", false)
            .put("type.body", 1.25).put("home.hidden", JSONArray(listOf("Weather"))))
        .put("savedCities", JSONArray().put(JSONObject().put("id", "599139:107522")
            .put("name", "Oslo").put("latitude", 59.9139).put("longitude", 10.7522)))
        .put("ai", JSONObject().put("enabled", true).put("model.gemini", "gemini-3.5-flash-lite"))
        .put("productResearch", JSONObject().put("provider", "GEMINI"))
        .put("credentials", JSONObject().put("gemini", "synthetic-api-key-only"))

    @Test fun authenticatedRoundTripAndUniqueSaltNonce() {
        val first = SettingsBackupCrypto.encrypt(fixture(), password)
        val second = SettingsBackupCrypto.encrypt(fixture(), password)
        assertNotEquals(first.getString("salt"), second.getString("salt"))
        assertNotEquals(first.getString("nonce"), second.getString("nonce"))
        assertFalse(first.toString().contains("synthetic-api-key-only"))
        val plan = validateSettingsBackup(SettingsBackupCrypto.decrypt(first, password), true, true)
        assertEquals("synthetic-api-key-only", plan.credentials.getValue("gemini"))
        assertEquals(1.25f, plan.groups[SettingsGroup.GENERAL]?.get("type.body"))
        assertEquals(setOf("Weather"), plan.groups[SettingsGroup.GENERAL]?.get("home.hidden"))
        assertTrue((plan.groups[SettingsGroup.CITIES]?.get("places") as String).contains("Oslo"))
    }

    @Test fun wrongPasswordTamperingAndUnsupportedVersionReject() {
        val envelope = SettingsBackupCrypto.encrypt(fixture(), password)
        assertTrue(runCatching { SettingsBackupCrypto.decrypt(envelope, "incorrect-test-password".toCharArray()) }.isFailure)
        val tampered = JSONObject(envelope.toString())
        val bytes = java.util.Base64.getDecoder().decode(tampered.getString("ciphertext"))
        bytes[0] = (bytes[0].toInt() xor 1).toByte()
        tampered.put("ciphertext", java.util.Base64.getEncoder().encodeToString(bytes))
        assertTrue(runCatching { SettingsBackupCrypto.decrypt(tampered, password) }.isFailure)
        assertTrue(runCatching { SettingsBackupCrypto.decrypt(envelope.put("schema", 2), password) }.isFailure)
    }

    @Test fun standardLegacyBackupCannotSupplyCredentialsAndFossSkipsCloud() {
        assertTrue(runCatching { validateSettingsBackup(fixture(), false, true) }.isFailure)
        val standard = fixture().apply { remove("credentials"); remove("productResearch") }
        val plan = validateSettingsBackup(standard, false, true)
        assertTrue(plan.credentials.isEmpty())
        assertEquals("amoled", plan.groups[SettingsGroup.GENERAL]?.get("theme"))
        val foss = validateSettingsBackup(fixture(), true, false)
        assertTrue(foss.credentials.isEmpty())
        assertFalse(SettingsGroup.AI in foss.availableGroups)
        assertEquals("OFFLINE", foss.groups[SettingsGroup.RESEARCH]?.get("provider"))
    }

    @Test fun malformedTypedPreferencesAndInvalidCredentialScopeReject() {
        val malformed = fixture().apply { getJSONObject("preferences").put("fahrenheit", "false") }
        assertTrue(runCatching { validateSettingsBackup(malformed, true, true) }.isFailure)
        val unsupported = fixture().apply { getJSONObject("credentials").put("../../bad", "synthetic-key") }
        assertTrue(runCatching { validateSettingsBackup(unsupported, true, true) }.isFailure)
    }
}
