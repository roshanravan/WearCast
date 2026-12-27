package com.wearcast.app

/**
 * Google Play BYOK AI policy: keeps all user-configured AI adapters working while avoiding
 * clickable external provider billing/signup links. Official API key console URLs are displayed
 * strictly as non-clickable plain text with a clipboard Copy URL helper.
 */
internal object AiChannelPolicy {
    const val allowClickableProviderTerms: Boolean = false
    const val allowClickableApiKeyLinks: Boolean = false

    fun providerTermsUrl(provider: WardrobeAiProvider): String = ""

    fun providerApiKeyUrl(provider: WardrobeAiProvider): String = when (provider) {
        WardrobeAiProvider.GEMINI -> "https://aistudio.google.com/apikey"
        WardrobeAiProvider.OPENROUTER -> "https://openrouter.ai/keys"
        WardrobeAiProvider.GROQ -> "https://console.groq.com/keys"
        WardrobeAiProvider.MISTRAL -> "https://console.mistral.ai/api-keys"
        WardrobeAiProvider.CLAUDE -> "https://platform.claude.com/settings/keys"
        WardrobeAiProvider.GROK -> "https://console.x.ai"
        WardrobeAiProvider.OPENAI -> "https://platform.openai.com/api-keys"
        WardrobeAiProvider.TOGETHER -> "https://api.together.ai/settings/projects/~current/api-keys"
        WardrobeAiProvider.CUSTOM, WardrobeAiProvider.LOCAL -> ""
    }

    fun providerApiKeyHint(provider: WardrobeAiProvider): String = when (provider) {
        WardrobeAiProvider.LOCAL ->
            "Local gateway hint: Enter your private-network HTTPS endpoint with a trusted certificate. An API key is optional if your local server does not require bearer auth."
        WardrobeAiProvider.CUSTOM ->
            "Custom endpoint hint: Enter your custom HTTPS OpenAI-compatible base URL and paste a personal API key issued by your gateway."
        else -> ""
    }

    fun providerSetupNote(provider: WardrobeAiProvider): String = when (provider) {
        WardrobeAiProvider.LOCAL ->
            "Setup: Run a compatible local HTTPS endpoint on your private network with a trusted certificate, enter its HTTPS URL, and select an installed vision/JSON model."
        WardrobeAiProvider.CUSTOM ->
            "Setup: Enter your custom HTTPS OpenAI-compatible base URL, paste a personal API key generated in your own account, and enter a compatible model ID."
        else ->
            "Setup (${provider.label}): Copy the console URL below into your browser to create a restricted API key in your own ${provider.label} account, then paste it here. WearCast does not sell API access or process provider accounts."
    }
}
