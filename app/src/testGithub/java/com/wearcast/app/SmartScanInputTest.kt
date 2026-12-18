package com.wearcast.app

import okhttp3.Request
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SmartScanInputTest {
    private val garment = """{"garments":[{"name":"Fleece","color":"Blue","category_hint":"MIDDLE","material":"fabricated","closure":"zip"}]}"""

    private fun response(provider: WardrobeAiProvider): JSONObject = when (provider) {
        WardrobeAiProvider.GEMINI -> JSONObject().put("candidates", JSONArray().put(JSONObject()
            .put("finishReason", "STOP").put("content", JSONObject().put("parts", JSONArray()
                .put(JSONObject().put("thought", true).put("text", "ignored"))
                .put(JSONObject().put("text", garment.take(30))).put(JSONObject().put("text", garment.drop(30)))))))
        else -> JSONObject().put("status", "completed").put("output", JSONArray().put(JSONObject()
            .put("type", "message").put("role", "assistant").put("content", JSONArray()
                .put(JSONObject().put("type", "output_text").put("text", garment)))))
    }

    private fun run(provider: WardrobeAiProvider, photos: List<ByteArray>, inspect: (JSONArray) -> Unit): WardrobeDraft =
        requestWardrobeRecognition(provider, requireNotNull(provider.endpoint("")), "fixture", "fixture-model",
            photos, WardrobeAiMode.PAID_ALLOWED, true, "Synthetic fleece") { request: Request, _, _ ->
            val body = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
            val parts = if (provider == WardrobeAiProvider.GEMINI) body.getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
                else body.getJSONArray("input").getJSONObject(0).getJSONArray("content")
            inspect(parts)
            response(provider)
        }.single()

    @Test fun geminiTextOnlyHasNoPhotoAndUnverifiedProvenance() {
        val result = run(WardrobeAiProvider.GEMINI, emptyList()) { assertEquals(1, it.length()); assertFalse(it.toString().contains("inlineData")) }
        assertEquals("ai_text", result.fields["closure_source"])
        assertFalse(result.fields.containsKey("material"))
    }

    @Test fun openAiTextOnlyHasNoPhotoAndUnverifiedProvenance() {
        val result = run(WardrobeAiProvider.OPENAI, emptyList()) { assertEquals(1, it.length()); assertFalse(it.toString().contains("input_image")) }
        assertEquals("ai_text", result.fields["closure_source"])
    }

    @Test fun geminiMultiplePhotosAreIndividualInlineJpegs() {
        val result = run(WardrobeAiProvider.GEMINI, listOf(byteArrayOf(1), byteArrayOf(2))) {
            assertEquals(3, it.length())
            assertEquals("AQ==", it.getJSONObject(1).getJSONObject("inlineData").getString("data"))
            assertEquals("Ag==", it.getJSONObject(2).getJSONObject("inlineData").getString("data"))
        }
        assertEquals("ai_visual", result.fields["closure_source"])
    }

    @Test fun openAiMultiplePhotosAreIndividualImageParts() {
        val result = run(WardrobeAiProvider.OPENAI, listOf(byteArrayOf(1), byteArrayOf(2))) {
            assertEquals(3, it.length())
            assertEquals("data:image/jpeg;base64,AQ==", it.getJSONObject(1).getString("image_url"))
            assertEquals("data:image/jpeg;base64,Ag==", it.getJSONObject(2).getString("image_url"))
        }
        assertEquals("ai_visual", result.fields["closure_source"])
    }

    @Test fun webResearchAcceptsCitationsOnly() {
        val request = openAiProductSearchPayload("fixture-model", "Fleece")
        assertEquals("web_search", request.getJSONArray("tools").getJSONObject(0).getString("type"))
        assertFalse(request.getBoolean("store"))
        val body = JSONObject("""{"status":"completed","output":[{"type":"message","role":"assistant","content":[{"type":"output_text","text":"https://fabricated.example/product","annotations":[{"type":"url_citation","title":"Source","url":"https://manufacturer.example/product"},{"type":"url_citation","url":"https://192.168.0.1/private"}]}]}]}""")
        assertEquals(listOf("https://manufacturer.example/product"), parseOpenAiProductSources(body).map { it.url })
    }
}
