package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import okio.Buffer

class ProductGroundingTest {
    @Test fun geminiGroundingUsesStatelessInteractionsAndSeparateKeyHeader() {
        val route = ProductResearchRoute(ProductResearchProvider.GEMINI, "fixture-model")
        val request = researchProviderRequest(route, "Synthetic fleece", "fixture-secret")
        assertEquals("/v1beta/interactions", request.url.encodedPath)
        assertEquals("fixture-secret", request.header("x-goog-api-key"))
        assertNull(request.header("Authorization"))
        assertEquals("2026-05-20", request.header("Api-Revision"))
        val payload = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
        assertFalse(payload.getBoolean("store"))
        assertEquals("google_search", payload.getJSONArray("tools").getJSONObject(0).getString("type"))
        assertFalse(payload.has("photos"))
    }

    @Test fun groundedPresentationKeepsSearchSuggestionsAndEscapesModelText() {
        val response = JSONObject("""{"status":"completed","steps":[
          {"type":"google_search_call","arguments":{"queries":["fleece"]}},
          {"type":"google_search_result","result":[{"search_suggestions":"<div>Google suggestion</div>"}]},
          {"type":"model_output","content":[{"type":"text","text":"Source <script>","annotations":[
           {"type":"url_citation","url":"https://manufacturer.example/style","start_index":0,"end_index":6}]}]}]}""")
        val result = requireNotNull(parseGeminiProductResearch(response))
        assertTrue(result.html.contains("<div>Google suggestion</div>"))
        assertTrue(result.html.contains("href=\"https://manufacturer.example/style\">Source</a>"))
        assertTrue(result.html.contains("&lt;script&gt;"))
        assertFalse(result.html.contains("<script>"))
        assertNull(parseGeminiProductResearch(JSONObject("""{"status":"completed","steps":[{"type":"model_output","content":[{"type":"text","text":"Uncited product"}]}]}""")))
    }

    @Test fun openAiSearchRequestUsesSelectedIndependentModelAndCitationsOnly() {
        val route = ProductResearchRoute(ProductResearchProvider.OPENAI, "research-model")
        val request = researchProviderRequest(route, "Synthetic fleece", "fixture-secret")
        val payload = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
        assertEquals("research-model", payload.getString("model"))
        assertEquals("web_search", payload.getJSONArray("tools").getJSONObject(0).getString("type"))
        assertFalse(payload.getBoolean("store"))
        assertEquals("Bearer fixture-secret", request.header("Authorization"))
        assertEquals("/v1/responses", request.url.encodedPath)
        val response = JSONObject("""{"status":"completed","output":[{"type":"message","role":"assistant","content":[{"type":"output_text",
            "text":"https://invented.example/product","annotations":[{"type":"url_citation","url":"https://manufacturer.example/style","title":"Style"}]}]}]}""")
        assertEquals(listOf("https://manufacturer.example/style"), parseOpenAiProductSources(response).map { it.url })
    }
}
