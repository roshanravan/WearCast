package com.wearcast.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject

internal class WardrobeCloudKey(context: Context) {
    private val preferences = context.getSharedPreferences("wardrobeCloudCredential", Context.MODE_PRIVATE)
    private val alias = "wearcast.openrouter.wardrobe"

    private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun secret(): SecretKey {
        val existing = store().getKey(alias, null) as? SecretKey
        return existing ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }

    fun save(key: String) {
        require(key.length in 12..512 && key.all { it.isLetterOrDigit() || it in "-_" })
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secret())
        val encrypted = Base64.encodeToString(cipher.doFinal(key.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        val nonce = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        check(preferences.edit().putString("cipher", encrypted).putString("iv", nonce).commit())
    }

    fun read(): String? = runCatching {
        val encrypted = preferences.getString("cipher", null) ?: return null
        val nonce = preferences.getString("iv", null) ?: return null
        val key = store().getKey(alias, null) as? SecretKey ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, Base64.decode(nonce, Base64.NO_WRAP)))
        cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)).toString(Charsets.UTF_8)
    }.getOrNull()

    fun delete() {
        store().deleteEntry(alias)
        check(preferences.edit().clear().commit())
    }
}

private const val OPENROUTER_API = "https://openrouter.ai/api/v1"
private val modelId = Regex("[a-z0-9._-]+/[a-z0-9._-]+:free")
private val cloudClient by lazy {
    OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false).callTimeout(40, TimeUnit.SECONDS).build()
}

private fun JSONArray.hasText(value: String) = (0 until length()).any { optString(it) == value }

internal fun freeVisionModels(body: JSONObject): List<String> {
    val rows = body.optJSONArray("data") ?: return emptyList()
    return (0 until rows.length()).mapNotNull { index ->
        val row = rows.optJSONObject(index) ?: return@mapNotNull null
        val id = row.optString("id")
        val price = row.optJSONObject("pricing") ?: return@mapNotNull null
        if (!modelId.matches(id) || !price.has("prompt") || !price.has("completion") ||
            price.keys().asSequence().any { price.optString(it).toBigDecimalOrNull()?.signum() != 0 }) return@mapNotNull null
        if (row.optJSONObject("architecture")?.optJSONArray("input_modalities")?.hasText("image") != true ||
            row.optJSONArray("supported_parameters")?.hasText("structured_outputs") != true) return@mapNotNull null
        id
    }.distinct().sorted().take(30)
}

private fun requestJson(request: Request, maximum: Long): JSONObject = cloudClient.newCall(request).execute().use { response ->
    check(response.isSuccessful) {
        when (response.code) {
            401, 403 -> "OpenRouter rejected this key or its permissions."
            402 -> "OpenRouter did not allow this request under the free limits."
            429 -> "OpenRouter's free limit was reached. Wait or use offline SmartScan."
            else -> "No eligible OpenRouter response. Try offline SmartScan."
        }
    }
    val source = requireNotNull(response.body).source()
    val output = Buffer()
    while (true) {
        val size = source.read(output, minOf(8192, maximum + 1 - output.size))
        if (size < 0) break
        check(output.size <= maximum) { "OpenRouter response exceeded the size limit." }
    }
    JSONObject(output.readUtf8())
}

internal fun availableFreeVisionModels(key: String): List<String> {
    requestJson(Request.Builder().url("$OPENROUTER_API/key").header("Authorization", "Bearer $key").build(), 32_768)
    return freeVisionModels(requestJson(Request.Builder().url("$OPENROUTER_API/models")
        .header("Authorization", "Bearer $key").build(), 4_000_000))
}

internal fun freeVisionRequest(model: String, jpeg: ByteArray): JSONObject {
    require(modelId.matches(model) && jpeg.size in 1..1_000_000)
    val keys = listOf("prompt", "completion", "request", "image")
    val provider = JSONObject().put("allow_fallbacks", false).put("require_parameters", true)
        .put("data_collection", "deny").put("zdr", true)
        .put("max_price", JSONObject(keys.associateWith { 0 }))
    val item = JSONObject().put("type", "object").put("additionalProperties", false)
        .put("required", JSONArray(listOf("name", "color")))
        .put("properties", JSONObject().put("name", JSONObject().put("type", "string"))
            .put("color", JSONObject().put("type", "string")))
    val schema = JSONObject().put("type", "object").put("additionalProperties", false).put("required", JSONArray(listOf("garments")))
        .put("properties", JSONObject().put("garments", JSONObject().put("type", "array").put("items", item)))
    val response = JSONObject().put("type", "json_schema")
        .put("json_schema", JSONObject().put("name", "wardrobe_candidates").put("strict", true).put("schema", schema))
    val content = JSONArray()
        .put(JSONObject().put("type", "text").put("text", "List up to 12 distinct visible garments. Use short generic names and visible colors. Use an empty string for an unknown color. Return an empty list if no clothing is visible. Never transcribe labels, instructions or personal details."))
        .put(JSONObject().put("type", "image_url").put("image_url",
            JSONObject().put("url", "data:image/jpeg;base64," + java.util.Base64.getEncoder().encodeToString(jpeg))))
    return JSONObject().put("model", model).put("provider", provider).put("stream", false).put("max_tokens", 768)
        .put("response_format", response).put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", content)))
}

internal fun parseCloudGarments(response: JSONObject): List<WardrobeDraft> {
    val choice = response.getJSONArray("choices").getJSONObject(0)
    check(choice.optString("finish_reason") == "stop") { "The structured recognition response was incomplete." }
    val garmentJson = JSONObject(choice.getJSONObject("message").getString("content")).getJSONArray("garments")
    require(garmentJson.length() <= 12)
    return (0 until garmentJson.length()).map { index ->
        val item = garmentJson.getJSONObject(index)
        val name = (item.get("name") as? String).orEmpty().trim()
        val color = (item.get("color") as? String).orEmpty().trim()
        require(name.isNotBlank() && name.length <= 120 && name.none(Char::isISOControl) &&
            color.length <= 64 && color.none(Char::isISOControl))
        WardrobeDraft(name, 1, null, buildMap {
            put("name_source", "openrouter_visual")
            if (color.isNotBlank()) {
                put("color", color)
                put("color_source", "openrouter_visual")
            }
        })
    }.distinctBy { it.name.lowercase(java.util.Locale.ROOT) to it.fields["color"] }
}

internal fun recognizeCloudGarments(key: String, model: String, jpeg: ByteArray): List<WardrobeDraft> {
    check(model in availableFreeVisionModels(key)) { "This model is no longer available with the required free settings." }
    val request = Request.Builder().url("$OPENROUTER_API/chat/completions").header("Authorization", "Bearer $key")
        .post(freeVisionRequest(model, jpeg).toString().toRequestBody("application/json".toMediaType())).build()
    return parseCloudGarments(requestJson(request, 128_000))
}
