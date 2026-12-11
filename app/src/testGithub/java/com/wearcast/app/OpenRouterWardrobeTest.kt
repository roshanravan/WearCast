package com.wearcast.app

import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class OpenRouterWardrobeTest {
    private fun detail(id: String, price: String = "0") = JSONObject().put("id", id)
        .put("architecture", JSONObject().put("input_modalities", JSONArray(listOf("image"))))
        .put("supported_parameters", JSONArray(listOf("structured_outputs")))
        .put("pricing", JSONObject().put("prompt", "0").put("completion", "0").put("image", price))

    @Test fun freeRecognitionRevalidatesBeforeSendingImage() {
        val provider = WardrobeAiProvider.OPENROUTER
        val model = "fixture/vision:free"
        val paths = mutableListOf<String>()
        val draft = requestWardrobeRecognition(provider, requireNotNull(provider.endpoint("")), "fixture", model,
            byteArrayOf(1, 2, 3), WardrobeAiMode.FREE_ONLY, false) { request, maximum, local ->
            assertFalse(local)
            assertEquals("openrouter.ai", request.url.host)
            assertEquals("Bearer fixture", request.header("Authorization"))
            paths += request.url.pathSegments.last()
            when (request.url.pathSegments.last()) {
                "key" -> JSONObject()
                "models" -> JSONObject().put("data", JSONArray().put(detail(model)))
                "completions" -> {
                    assertEquals(128_000L, maximum)
                    val body = Buffer().also { requireNotNull(request.body).writeTo(it) }
                    assertEquals(0, JSONObject(body.readUtf8()).getJSONObject("provider")
                        .getJSONObject("max_price").getInt("image"))
                    JSONObject().put("choices", JSONArray().put(JSONObject().put("finish_reason", "stop")
                        .put("message", JSONObject().put("content", """{"garments":[{"name":"Jacket","color":"Blue"}]}"""))))
                }
                else -> error("Unexpected URL")
            }
        }.single()
        assertEquals(listOf("key", "models", "completions"), paths)
        assertEquals("openrouter_visual", draft.fields["name_source"])
    }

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

    @Test fun paidRouterRequestsKeepPrivacyRestrictionsAndRequirePaidConsent() {
        val catalog = JSONObject().put("data", JSONArray().put(detail("example/paid", "0.001")))
        assertTrue(freeVisionModels(catalog).isEmpty())
        assertEquals(listOf("example/paid"), openRouterVisionModels(catalog, allowPaid = true))
        val route = openRouterVisionRequest("example/paid", byteArrayOf(1), allowPaid = true).getJSONObject("provider")
        assertFalse(route.has("max_price"))
        assertFalse(route.getBoolean("allow_fallbacks"))
        assertTrue(route.getBoolean("zdr"))
        assertEquals("deny", route.getString("data_collection"))
        val router = WardrobeAiProvider.OPENROUTER
        assertThrows(IllegalArgumentException::class.java) {
            requestWardrobeRecognition(router, requireNotNull(router.endpoint("")), "synthetic-test-key",
                "example/paid", byteArrayOf(1), WardrobeAiMode.PAID_ALLOWED, acceptsPossibleCharges = false)
        }
    }
}
