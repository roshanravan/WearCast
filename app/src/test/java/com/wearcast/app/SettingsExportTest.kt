package com.wearcast.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsExportTest {
    @Test fun exportsUserChoicesWithoutWeatherCachesOrDeviceLocation() {
        for (key in listOf("activePlace", "defaultPlace", "type.body", "weatherPreference:1:2",
            "weatherAlerts", "sensitivity.profile", "widget:17:adviceMode")) {
            assertTrue(key, isExportableGeneralSetting(key))
        }
        for (key in listOf("liveLat", "liveLon", "weather:1:2:source:best", "widget:17:runtime")) {
            assertFalse(key, isExportableGeneralSetting(key))
        }
    }

    @Test fun exportsAiConfigurationWithoutCredentialsOrUsageHistory() {
        for (key in listOf("mode", "provider.FREE_ONLY", "endpoint.LOCAL", "model.openrouter", "limit.LOCAL")) {
            assertTrue(key, isExportableAiSetting(key))
        }
        for (key in listOf("apiKey", "credential.openrouter", "attempts.LOCAL", "usageHistory")) {
            assertFalse(key, isExportableAiSetting(key))
        }
    }
}
