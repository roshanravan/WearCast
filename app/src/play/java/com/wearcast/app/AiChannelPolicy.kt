package com.wearcast.app

/**
 * Google Play BYOK AI policy: keeps all user-configured AI adapters working while replacing
 * clickable external provider billing/signup links with plain-text setup instructions.
 */
internal object AiChannelPolicy {
    const val allowClickableProviderTerms: Boolean = false

    fun providerTermsUrl(provider: WardrobeAiProvider): String = ""

    fun providerSetupNote(provider: WardrobeAiProvider): String = when (provider) {
        WardrobeAiProvider.LOCAL ->
            "Setup: Run a compatible local HTTPS endpoint on your private network with a trusted certificate, enter its HTTPS URL, and select an installed vision/JSON model."
        WardrobeAiProvider.CUSTOM ->
            "Setup: Enter your custom HTTPS OpenAI-compatible base URL, paste a personal API key generated in your own account, and enter a compatible model ID."
        else ->
            "Setup (${provider.label}): Create or sign in to your own ${provider.label} developer account in a separate browser, review their terms and usage policies, generate a restricted API key, and paste it below. WearCast does not sell API access or process provider accounts."
    }
}
