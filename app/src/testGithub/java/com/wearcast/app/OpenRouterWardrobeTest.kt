package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class OpenRouterWardrobeTest {
    private fun detail(id: String, price: String = "0") = JSONObject().put("id", id)
        .put("architecture", JSONObject().put("input_modalities", JSONArray(listOf("image"))))
        .put("supported_parameters", JSONArray(listOf("structured_outputs")))
        .put("pricing", JSONObject().put("prompt", "0").put("completion", "0").put("image", price))

    @Test fun excludesPaidUnpricedAndUnsupportedModels() {
        val eligible = JSONObject().put("data", JSONArray()
            .put(detail("example/eligible:free")).put(detail("example/paid"))
            .put(detail("example/paid-images:free", "0.001")).put(detail("example/unknown:free", "unknown"))
            .put(detail("example/no-schema:free").put("supported_parameters", JSONArray())))
        assertEquals(listOf("example/eligible:free"), freeVisionModels(eligible))
    }

    @Test fun requestsHaveZeroCapsNoFallbackAndNoSafetyFields() {
        val payload = freeVisionRequest("example/eligible:free", byteArrayOf(1, 2, 3))
        val routes = payload.getJSONObject("provider")
        assertFalse(routes.getBoolean("allow_fallbacks"))
        assertTrue(routes.getBoolean("zdr"))
        val caps = routes.getJSONObject("max_price")
        listOf("prompt", "completion", "image", "request").forEach { assertEquals(0, caps.getInt(it)) }
        assertFalse(payload.has("models"))
        val visual = """{"garments":[{"name":"Hiking shell","color":"Blue","water":"waterproof","certification":"claimed"}]}"""
        val reply = JSONObject().put("choices", JSONArray().put(JSONObject().put("finish_reason", "stop")
            .put("message", JSONObject().put("content", visual))))
        val item = parseCloudGarments(reply).single()
        assertEquals("openrouter_visual", item.fields["name_source"])
        assertFalse("water" in item.fields)
        assertFalse("certification" in item.fields)
    }
}
