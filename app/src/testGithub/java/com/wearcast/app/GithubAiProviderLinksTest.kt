package com.wearcast.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GithubAiProviderLinksTest {
    @Test fun githubFlavorExposesClickableApiKeyLinksForAllCloudProviders() {
        assertEquals("GitHub", BuildConfig.DISTRIBUTION_CHANNEL)
        assertTrue(AiChannelPolicy.allowClickableApiKeyLinks)
        assertTrue(AiChannelPolicy.allowClickableProviderTerms)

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
}
