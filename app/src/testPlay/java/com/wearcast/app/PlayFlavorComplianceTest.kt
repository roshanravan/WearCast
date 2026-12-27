package com.wearcast.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayFlavorComplianceTest {
    @Test fun playFlavorDisablesSelfUpdaterAndInstallerKeywords() {
        assertEquals("Google Play", BuildConfig.DISTRIBUTION_CHANNEL)
        assertFalse(UpdateManager.supportsInAppUpdates)
        assertFalse(UpdateManager.aboutAreaLabel.contains("update", ignoreCase = true))
        assertFalse(UpdateManager.aboutAreaKeywords.contains("APK", ignoreCase = true))
        assertFalse(UpdateManager.aboutAreaKeywords.contains("installer", ignoreCase = true))
        assertTrue(settingsSearch("APK").isEmpty())
        assertTrue(settingsSearch("installer").isEmpty())
    }

    @Test fun playFlavorReplacesClickableAiBillingLinksWithPlainTextInstructions() {
        assertFalse(AiChannelPolicy.allowClickableProviderTerms)
        WardrobeAiProvider.entries.forEach { provider ->
            assertEquals("Provider ${provider.name} must not expose clickable billing URL in Play", "", AiChannelPolicy.providerTermsUrl(provider))
            val note = AiChannelPolicy.providerSetupNote(provider)
            assertTrue("Provider ${provider.name} must provide plain-text setup instructions", note.isNotBlank())
            assertFalse("Plain-text note must not embed raw http(s) billing links", note.contains("http://") || note.contains("https://"))
        }
    }

    @Test fun environmentalWordingRemainsNonMedicalPublicStandardGuidance() {
        assertTrue(ENVIRONMENTAL_DISCLAIMER.contains("does not provide medical advice", ignoreCase = true))
        assertFalse(ENVIRONMENTAL_DISCLAIMER.contains("asthma", ignoreCase = true))
        assertFalse(ENVIRONMENTAL_DISCLAIMER.contains("diagnos", ignoreCase = true))
        EnvironmentalAudience.entries.forEach { audience ->
            assertFalse(audience.label.contains("asthma", ignoreCase = true))
            assertFalse(audience.summary.contains("asthma", ignoreCase = true))
        }
    }
}
