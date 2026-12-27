package com.wearcast.app

internal object AiChannelPolicy {
    const val allowClickableProviderTerms: Boolean = true
    const val allowClickableApiKeyLinks: Boolean = true

    fun providerTermsUrl(provider: WardrobeAiProvider): String = when (provider) {
        WardrobeAiProvider.OPENROUTER -> "https://openrouter.ai/pricing"
        WardrobeAiProvider.GEMINI -> "https://ai.google.dev/gemini-api/terms"
        WardrobeAiProvider.GROQ -> "https://console.groq.com/docs/your-data"
        WardrobeAiProvider.MISTRAL -> "https://mistral.ai/terms/privacy-policy"
        WardrobeAiProvider.CLAUDE -> "https://www.anthropic.com/legal/privacy"
        WardrobeAiProvider.GROK -> "https://x.ai/legal/privacy-policy"
        WardrobeAiProvider.OPENAI -> "https://platform.openai.com/pricing/"
        WardrobeAiProvider.TOGETHER -> "https://www.together.ai/pricing"
        WardrobeAiProvider.CUSTOM, WardrobeAiProvider.LOCAL -> ""
    }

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
            "Local gateway hint: Enter your private-network HTTPS endpoint (for example, an OpenAI-compatible local server). An API key is optional if your local gateway does not require bearer auth."
        WardrobeAiProvider.CUSTOM ->
            "Custom endpoint hint: Enter your custom HTTPS OpenAI-compatible base URL and paste the API key or token issued by your gateway."
        else -> ""
    }

    fun providerSetupNote(provider: WardrobeAiProvider): String = ""
}
