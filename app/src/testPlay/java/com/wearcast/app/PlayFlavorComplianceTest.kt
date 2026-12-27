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

    @Test fun playFlavorReplacesClickableAiBillingLinksWithPlainTextAndCopyHelper() {
        assertFalse(AiChannelPolicy.allowClickableProviderTerms)
        assertFalse(AiChannelPolicy.allowClickableApiKeyLinks)
        WardrobeAiProvider.entries.forEach { provider ->
            assertEquals("Provider ${provider.name} must not expose clickable billing URL in Play", "", AiChannelPolicy.providerTermsUrl(provider))
            val note = AiChannelPolicy.providerSetupNote(provider)
            assertTrue("Provider ${provider.name} must provide plain-text setup instructions", note.isNotBlank())
            assertFalse("Plain-text note must not embed raw http(s) billing links", note.contains("http://") || note.contains("https://"))
        }

        assertEquals("https://aistudio.google.com/apikey", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.GEMINI))
        assertEquals("https://openrouter.ai/keys", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.OPENROUTER))
        assertEquals("https://console.groq.com/keys", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.GROQ))
        assertEquals("https://console.mistral.ai/api-keys", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.MISTRAL))
        assertEquals("https://platform.claude.com/settings/keys", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.CLAUDE))
        assertEquals("https://console.x.ai", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.GROK))
        assertEquals("https://platform.openai.com/api-keys", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.OPENAI))
        assertEquals("https://api.together.ai/settings/projects/~current/api-keys", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.TOGETHER))
        assertEquals("", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.CUSTOM))
        assertEquals("", AiChannelPolicy.providerApiKeyUrl(WardrobeAiProvider.LOCAL))
        assertTrue(AiChannelPolicy.providerApiKeyHint(WardrobeAiProvider.CUSTOM).isNotBlank())
        assertTrue(AiChannelPolicy.providerApiKeyHint(WardrobeAiProvider.LOCAL).isNotBlank())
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
