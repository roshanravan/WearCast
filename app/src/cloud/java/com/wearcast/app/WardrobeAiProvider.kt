package com.wearcast.app

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Base64

internal enum class WardrobeAiMode(val label: String) {
    FREE_ONLY("Free only"), PAID_ALLOWED("Paid allowed"), LOCAL_ONLY("Local only")
}

internal enum class WardrobeAiProvider(val label: String, val base: String?, val terms: String) {
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1", "https://openrouter.ai/pricing"),
    GEMINI("Google Gemini", "https://generativelanguage.googleapis.com/v1beta", "https://ai.google.dev/gemini-api/terms"),
    GROQ("Groq", "https://api.groq.com/openai/v1", "https://console.groq.com/docs/your-data"),
    MISTRAL("Mistral AI", "https://api.mistral.ai/v1", "https://mistral.ai/terms/privacy-policy"),
    CUSTOM("Custom HTTPS", null, ""),
    LOCAL("Local network HTTPS", null, "");

    fun available(mode: WardrobeAiMode) = when (mode) {
        WardrobeAiMode.FREE_ONLY -> this == OPENROUTER
        WardrobeAiMode.PAID_ALLOWED -> this != LOCAL
        WardrobeAiMode.LOCAL_ONLY -> this == LOCAL
    }

    fun endpoint(input: String): HttpUrl? {
        base?.let { return it.toHttpUrl() }
        val url = input.trim().toHttpUrlOrNull() ?: return null
        if (!url.isHttps || url.username.isNotEmpty() || url.password.isNotEmpty() ||
            url.query != null || url.fragment != null) return null
        return url.newBuilder().encodedPath(url.encodedPath.trimEnd('/').ifEmpty { "/" }).build()
    }

    fun credentialScope(endpoint: HttpUrl): String {
        if (this == OPENROUTER) return "openrouter"
        if (base != null) return name.lowercase()
        val digest = MessageDigest.getInstance("SHA-256").digest(endpoint.toString().toByteArray())
        return name.lowercase() + "." + digest.joinToString("") { "%02x".format(it) }
    }
}

private val modelIdentifier = Regex("[A-Za-z0-9._:-]+(?:/[A-Za-z0-9._:-]+)*")
internal fun isWardrobeModelId(value: String): Boolean = value.length in 1..160 && modelIdentifier.matches(value) &&
    value.split('/').none { it == "." || it == ".." }

internal fun discoverWardrobeModels(provider: WardrobeAiProvider, endpoint: HttpUrl, key: String,
                                    mode: WardrobeAiMode): List<String> {
    require(provider.available(mode) && provider.endpoint(endpoint.toString()) == endpoint)
    if (provider == WardrobeAiProvider.OPENROUTER) return availableOpenRouterVisionModels(key, mode == WardrobeAiMode.PAID_ALLOWED)
    val body = requestJson(provider.request(endpoint, key, "models").build(), 1_000_000,
        provider.label, provider == WardrobeAiProvider.LOCAL)
    val list = body.optJSONArray(if (provider == WardrobeAiProvider.GEMINI) "models" else "data")
        ?: return emptyList()
    return (0 until list.length()).mapNotNull { index ->
        val entry = list.optJSONObject(index) ?: return@mapNotNull null
        if (provider == WardrobeAiProvider.GEMINI) {
            val actions = entry.optJSONArray("supportedGenerationMethods") ?: return@mapNotNull null
            if ((0 until actions.length()).none { actions.optString(it) == "generateContent" }) return@mapNotNull null
        }
        if (provider == WardrobeAiProvider.MISTRAL &&
            entry.optJSONObject("capabilities")?.opt("vision") == false) return@mapNotNull null
        entry.optString(if (provider == WardrobeAiProvider.GEMINI) "name" else "id")
            .removePrefix(if (provider == WardrobeAiProvider.GEMINI) "models/" else "")
            .takeIf(::isWardrobeModelId)
    }.distinct().take(40)
}

private fun WardrobeAiProvider.request(endpoint: HttpUrl, key: String, vararg path: String): Request.Builder {
    val url = endpoint.newBuilder().apply {
        if (endpoint.encodedPath.endsWith('/')) removePathSegment(endpoint.pathSize - 1)
        path.forEach(::addPathSegment)
    }.build()
    return Request.Builder().url(url).apply {
        if (key.isNotEmpty()) {
            if (this@request == WardrobeAiProvider.GEMINI) header("x-goog-api-key", key)
            else header("Authorization", "Bearer $key")
        }
    }
}

internal fun requestWardrobeRecognition(provider: WardrobeAiProvider, endpoint: HttpUrl, key: String,
                                       model: String, jpeg: ByteArray, mode: WardrobeAiMode,
                                       acceptsPossibleCharges: Boolean): List<WardrobeDraft> {
    require(provider.available(mode) && provider.endpoint(endpoint.toString()) == endpoint)
    require(mode != WardrobeAiMode.PAID_ALLOWED || acceptsPossibleCharges && key.isNotBlank())
    require(isWardrobeModelId(model) && jpeg.size in 1..1_000_000)
    if (provider == WardrobeAiProvider.OPENROUTER) return recognizeCloudGarments(key, model, jpeg, mode == WardrobeAiMode.PAID_ALLOWED)
    val gemini = provider == WardrobeAiProvider.GEMINI
    if (gemini) require('/' !in model)
    val base = if (gemini) provider.request(endpoint, key, "models", "$model:generateContent")
        else provider.request(endpoint, key, "chat", "completions")
    val body = if (gemini) geminiWardrobePayload(jpeg) else compatibleVisionRequest(model, jpeg).apply {
        if (provider == WardrobeAiProvider.MISTRAL) {
            put("response_format", JSONObject().put("type", "json_object"))
            getJSONArray("messages").getJSONObject(0).getJSONArray("content").getJSONObject(0)
                .put("text", "$GARMENT_PROMPT Return JSON in this shape: {\"garments\":[{\"name\":\"\",\"color\":\"\"}]}.")
        }
    }
    val request = base.post(body.toString().toRequestBody("application/json".toMediaType())).build()
    val result = requestJson(request, 128_000, provider.label, provider == WardrobeAiProvider.LOCAL)
    if (!gemini) return parseCloudGarments(result, "ai_visual")
    val candidate = result.getJSONArray("candidates").getJSONObject(0)
    check(candidate.optString("finishReason") == "STOP") { "Gemini returned an incomplete result." }
    return parseGarmentCandidates(candidate.getJSONObject("content").getJSONArray("parts")
        .getJSONObject(0).getString("text"), "ai_visual")
}

internal fun geminiWardrobePayload(jpeg: ByteArray): JSONObject {
    require(jpeg.size in 1..1_000_000)
    val parts = JSONArray().put(JSONObject().put("text", GARMENT_PROMPT))
        .put(JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg")
            .put("data", Base64.getEncoder().encodeToString(jpeg))))
    return JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
        .put("generationConfig", JSONObject().put("maxOutputTokens", 768)
            .put("responseMimeType", "application/json").put("responseJsonSchema", garmentSchema()))
}
