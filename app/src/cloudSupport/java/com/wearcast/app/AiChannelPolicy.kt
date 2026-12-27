package com.wearcast.app

internal object AiChannelPolicy {
    const val allowClickableProviderTerms: Boolean = true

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

    fun providerSetupNote(provider: WardrobeAiProvider): String = ""
}
