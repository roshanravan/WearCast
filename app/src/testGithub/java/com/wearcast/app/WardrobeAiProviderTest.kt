package com.wearcast.app

import java.net.InetAddress
import okhttp3.Request
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class WardrobeAiProviderTest {
    @Test fun usageHistoryBoundsEntriesAndPersistsOnlyAnonymousRouteOutcomes() {
        var encoded: String? = "invalid"
        repeat(24) { index ->
            encoded = appendWardrobeAiUsage(encoded, WardrobeAiUsage(
                index + 1L, WardrobeAiProvider.OPENROUTER, WardrobeAiMode.FREE_ONLY, WardrobeAiOutcome.SUGGESTIONS
            ))
        }
        val rows = readWardrobeAiUsage(encoded)
        assertEquals((24L downTo 5L).toList(), rows.map { it.time })
        val entries = org.json.JSONArray(encoded)
        for (i in 0 until entries.length()) {
            assertEquals(setOf("time", "provider", "mode", "outcome"), entries.getJSONObject(i).keySet())
        }
        assertTrue(readWardrobeAiUsage("[{\"provider\":\"invalid\"}]").isEmpty())
    }

    @Test fun diagnosticsClassifyHttpFailureWithoutIncludingRawResponse() {
        val cases = mapOf(401 to WardrobeAiOutcome.AUTHENTICATION, 402 to WardrobeAiOutcome.BILLING,
            403 to WardrobeAiOutcome.AUTHENTICATION, 429 to WardrobeAiOutcome.RATE_LIMIT,
            400 to WardrobeAiOutcome.INVALID_REQUEST, 404 to WardrobeAiOutcome.MODEL_UNAVAILABLE,
            500 to WardrobeAiOutcome.FAILED)
        cases.forEach { (status, expected) ->
            val failure = wardrobeHttpFailure("Fixture", status)
            assertEquals(expected, failure.outcome)
            assertEquals(status, failure.httpStatus)
            assertTrue(failure.message.orEmpty().contains("HTTP $status"))
            val history = appendWardrobeAiUsage(null, WardrobeAiUsage(1L, WardrobeAiProvider.GEMINI,
                WardrobeAiMode.PAID_ALLOWED, failure.outcome, failure.httpStatus))
            val entry = readWardrobeAiUsage(history).single()
            assertEquals(expected, entry.outcome)
            assertEquals(status, entry.httpStatus)
            assertFalse(history.contains("Fixture"))
        }
        val olderEntry = """[{"time":1,"provider":"GEMINI","mode":"PAID_ALLOWED","outcome":"UNSUPPORTED"}]"""
        assertNull(readWardrobeAiUsage(olderEntry).single().httpStatus)
    }

    @Test fun structuredErrorCodesDistinguishQuotaRateBillingAndModelFailures() {
        val cases = listOf(
            Triple(429, "insufficient_quota", WardrobeAiOutcome.QUOTA),
            Triple(429, "rate_limit_exceeded", WardrobeAiOutcome.THROTTLED),
            Triple(400, "model_deprecated", WardrobeAiOutcome.MODEL_UNAVAILABLE),
            Triple(400, "API_KEY_INVALID", WardrobeAiOutcome.AUTHENTICATION),
            Triple(403, "BILLING_DISABLED", WardrobeAiOutcome.BILLING)
        )
        for ((status, code, expected) in cases) {
            val body = JSONObject().put("error", JSONObject().put("code", code).put("message", "private-test-value"))
            val failure = wardrobeHttpFailure("Fixture", status, body)
            assertEquals(expected, failure.outcome)
            assertFalse(failure.message.orEmpty().contains("private-test-value"))
        }
        for ((id, expected) in listOf("RequestsPerDay" to WardrobeAiOutcome.QUOTA, "RequestsPerMinute" to WardrobeAiOutcome.THROTTLED)) {
            val body = JSONObject("""{"error":{"details":[{"@type":"type.googleapis.com/google.rpc.QuotaFailure","violations":[{"quotaId":"$id"}]}]}}""")
            assertEquals(expected, wardrobeHttpFailure("Gemini", 429, body).outcome)
        }
        assertEquals(WardrobeAiOutcome.RATE_LIMIT, wardrobeHttpFailure("Gemini", 429, JSONObject("""{"error":{"status":"RESOURCE_EXHAUSTED"}}""")).outcome)
    }
    @Test fun photoAuthorizationIsSpecificToCostModeEndpointAndSelectedImage() {
        val router = WardrobeAiProvider.OPENROUTER
        val endpoint = requireNotNull(router.endpoint(""))
        val free = WardrobePhotoRoute(WardrobeAiMode.FREE_ONLY, router, endpoint, "fixture/vision:free", "content://photo/1")
        assertNotEquals(free, free.copy(mode = WardrobeAiMode.PAID_ALLOWED))
        assertNotEquals(free, free.copy(photo = "content://photo/2"))
        assertNotEquals(free, free.copy(description = "A different garment"))
        assertNotEquals(free, free.copy(model = "fixture/other:free"))
        assertNotEquals(free, free.copy(endpoint = endpoint.newBuilder().addPathSegment("different").build()))
        assertTrue(router.acceptsModel(free.mode, free.model))
        assertFalse(router.acceptsModel(free.mode, "fixture/paid"))
        assertTrue(router.acceptsModel(WardrobeAiMode.PAID_ALLOWED, "fixture/paid"))
        assertFalse(WardrobeAiProvider.GEMINI.acceptsModel(WardrobeAiMode.PAID_ALLOWED, "models/gemini-fixture"))
    }

    @Test fun richVisualSuggestionsKeepOnlyAllowedProperties() {
        val fixture = """{"garments":[{"name":"Sweatshirt","color":"Blue","category_hint":"MIDDLE","closure":"Half zip","brand":"Example","material":"100% cotton","certification":"Certified"}]}"""
        val draft = parseGarmentCandidates(fixture, "ai_visual").single()
        assertEquals(ClothingCategory.MIDDLE, draft.proposedCategory())
        assertEquals("Half zip", draft.fields["closure"])
        assertEquals("ai_visual", draft.fields["closure_source"])
        assertFalse("material" in draft.fields)
        assertFalse("certification" in draft.fields)
    }
    private val fixtureGarments = """{"garments":[{"name":"Jacket","color":"Blue"}]}"""

    private fun runFixture(
        provider: WardrobeAiProvider,
        response: JSONObject,
        inspect: (Request, JSONObject, Boolean) -> Unit
    ): List<WardrobeDraft> {
        val endpoint = requireNotNull(provider.endpoint("https://127.0.0.1:8443/v1"))
        val local = provider == WardrobeAiProvider.LOCAL
        return requestWardrobeRecognition(provider, endpoint, if (local) "" else "fixture", "fixture-model",
            byteArrayOf(1, 2, 3), if (local) WardrobeAiMode.LOCAL_ONLY else WardrobeAiMode.PAID_ALLOWED, !local,
            description = "Synthetic half-zip garment"
        ) { request, maximum, restrictedTransport ->
            assertEquals(128_000L, maximum)
            val body = Buffer().also { requireNotNull(request.body).writeTo(it) }
            val payload = JSONObject(body.readUtf8())
            assertTrue(payload.toString().contains("Synthetic half-zip garment"))
            inspect(request, payload, restrictedTransport)
            response
        }
    }

    @Test fun geminiNativeContractRejectsIncompleteCandidates() {
        val candidate = JSONObject().put("finishReason", "STOP").put("content",
            JSONObject().put("parts", listOf(mapOf("text" to fixtureGarments))))
        val response = JSONObject().put("candidates", listOf(candidate))
        assertEquals("Jacket", runFixture(WardrobeAiProvider.GEMINI, response) { request, body, local ->
            assertFalse(local)
            assertEquals("/v1beta/models/fixture-model:generateContent", request.url.encodedPath)
            assertEquals("fixture", request.header("x-goog-api-key"))
            assertNull(request.header("Authorization"))
            assertEquals("application/json", body.getJSONObject("generationConfig").getString("responseMimeType"))
        }.single().name)
        assertThrows(IllegalStateException::class.java) {
            runFixture(WardrobeAiProvider.GEMINI, response.put("candidates",
                listOf(candidate.put("finishReason", "MAX_TOKENS")))) { _, _, _ -> }
        }
    }

    @Test fun claudeNativeContractSendsOnlyTheFixtureAndRejectsIncompleteOutput() {
        val response = JSONObject().put("stop_reason", "end_turn").put("content", listOf(
            mapOf("type" to "text", "text" to fixtureGarments)))
        assertEquals("Jacket", runFixture(WardrobeAiProvider.CLAUDE, response) { request, body, local ->
            assertFalse(local)
            assertEquals("https://api.anthropic.com/v1/messages", request.url.toString())
            assertEquals("fixture", request.header("x-api-key"))
            assertEquals("2023-06-01", request.header("anthropic-version"))
            assertNull(request.header("Authorization"))
            assertEquals("json_schema", body.getJSONObject("output_config").getJSONObject("format").getString("type"))
            val parts = body.getJSONArray("messages").getJSONObject(0).getJSONArray("content")
            assertEquals(2, parts.length())
            assertEquals("AQID", parts.getJSONObject(0).getJSONObject("source").getString("data"))
        }.single().name)
        assertThrows(IllegalStateException::class.java) {
            runFixture(WardrobeAiProvider.CLAUDE, response.put("stop_reason", "max_tokens")) { _, _, _ -> }
        }
    }

    @Test fun responsesContractDisablesConversationStorageAndRejectsRefusals() {
        for ((provider, host) in listOf(WardrobeAiProvider.GROK to "api.x.ai", WardrobeAiProvider.OPENAI to "api.openai.com")) {
            val output = JSONObject().put("type", "message").put("role", "assistant")
                .put("content", listOf(mapOf("type" to "output_text", "text" to fixtureGarments)))
            val response = JSONObject().put("status", "completed").put("output", listOf(output))
            assertEquals("Blue", runFixture(provider, response) { request, body, local ->
                assertFalse(local)
                assertEquals("https://$host/v1/responses", request.url.toString())
                assertEquals("Bearer fixture", request.header("Authorization"))
                assertFalse(body.getBoolean("store"))
                assertFalse(body.has("previous_response_id"))
                assertFalse(body.has("tools"))
                val parts = body.getJSONArray("input").getJSONObject(0).getJSONArray("content")
                assertEquals("data:image/jpeg;base64,AQID", parts.getJSONObject(1).getString("image_url"))
            }.single().fields["color"])
            output.put("content", listOf(mapOf("type" to "refusal", "refusal" to "fixture")))
            assertThrows(IllegalStateException::class.java) {
                runFixture(provider, response.put("output", listOf(output))) { _, _, _ -> }
            }
        }
    }

    @Test fun compatibleProvidersRunCompleteSyntheticRecognition() {
        val response = JSONObject().put("choices", listOf(
            mapOf("finish_reason" to "stop", "message" to mapOf("content" to fixtureGarments))))
        for (provider in listOf(WardrobeAiProvider.GROQ, WardrobeAiProvider.MISTRAL, WardrobeAiProvider.TOGETHER,
            WardrobeAiProvider.CUSTOM, WardrobeAiProvider.LOCAL)) {
            assertEquals("Jacket", runFixture(provider, response) { request, body, local ->
                assertEquals(provider == WardrobeAiProvider.LOCAL, local)
                assertTrue(request.url.encodedPath.endsWith("/v1/chat/completions"))
                if (provider == WardrobeAiProvider.TOGETHER) assertEquals("api.together.ai", request.url.host)
                assertEquals(if (local) null else "Bearer fixture", request.header("Authorization"))
                assertEquals(if (provider == WardrobeAiProvider.MISTRAL) "json_object" else "json_schema",
                    body.getJSONObject("response_format").getString("type"))
            }.single().name)
        }
    }

    @Test fun routingModesAreDistinct() {
        fun routes(mode: WardrobeAiMode) = WardrobeAiProvider.entries.filter { it.available(mode) }
        assertEquals(listOf(WardrobeAiProvider.OPENROUTER), routes(WardrobeAiMode.FREE_ONLY))
        assertEquals(listOf(WardrobeAiProvider.LOCAL), routes(WardrobeAiMode.LOCAL_ONLY))
        assertTrue(WardrobeAiProvider.GROQ in routes(WardrobeAiMode.PAID_ALLOWED))
        assertFalse(WardrobeAiProvider.LOCAL in routes(WardrobeAiMode.PAID_ALLOWED))
    }

    @Test fun credentialsCannotFollowEndpointEdits() {
        val custom = WardrobeAiProvider.CUSTOM
        assertNull(custom.endpoint("http://example.com/v1"))
        assertNull(custom.endpoint("https://user:password@example.com/v1"))
        assertNull(custom.endpoint("https://example.com/v1?key=bad"))
        assertNull(custom.endpoint("https://example.com/v1#hidden"))
        assertNotNull(WardrobeAiProvider.LOCAL.endpoint("https://127.0.0.1:8443/v1"))
        val a = requireNotNull(custom.endpoint("https://example.com/v1"))
        val b = requireNotNull(custom.endpoint("https://other.example.com/v1"))
        assertNotEquals(custom.credentialScope(a), custom.credentialScope(b))
        assertFalse(isWardrobeModelId("../other"))
    }

    @Test fun mistralUsesASeparateFixedHostAndRequiresPaidConsent() {
        val provider = WardrobeAiProvider.MISTRAL
        val endpoint = requireNotNull(provider.endpoint("https://misleading.example/v1"))
        assertEquals("https://api.mistral.ai/v1", endpoint.toString())
        assertEquals("mistral", provider.credentialScope(endpoint))
        assertTrue(provider.available(WardrobeAiMode.PAID_ALLOWED))
        assertFalse(provider.available(WardrobeAiMode.FREE_ONLY))
        assertThrows(IllegalArgumentException::class.java) {
            requestWardrobeRecognition(provider, endpoint, "fixture", "fixture-model", byteArrayOf(1),
                WardrobeAiMode.PAID_ALLOWED, acceptsPossibleCharges = false)
        }
    }

    @Test fun localRoutingOnlyAcceptsLoopbackAndPrivateAddresses() {
        fun local(vararg bytes: Int) = isLocalAiAddress(InetAddress.getByAddress(bytes.map(Int::toByte).toByteArray()))
        assertTrue(local(127, 0, 0, 1))
        assertTrue(local(192, 168, 1, 50))
        assertTrue(local(172, 31, 5, 2))
        assertFalse(local(172, 32, 5, 2))
        assertFalse(local(169, 254, 169, 254))
        assertFalse(local(8, 8, 8, 8))
        assertTrue(isLocalAiAddress(InetAddress.getByName("fd00::1")))
        assertFalse(isLocalAiAddress(InetAddress.getByName("fe80::1")))
    }

    @Test fun geminiRequestContainsOnlyTheProcessedImageAndBoundedSchema() {
        val request = geminiWardrobePayload(byteArrayOf(1, 2, 3))
        val parts = request.getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
        assertEquals(2, parts.length())
        assertEquals("AQID", parts.getJSONObject(1).getJSONObject("inlineData").getString("data"))
        assertEquals("application/json", request.getJSONObject("generationConfig").getString("responseMimeType"))
        val draft = parseGarmentCandidates("""{"garments":[{"name":"Shell","color":"Blue","certification":"invented"}]}""", "ai_visual").single()
        assertEquals("ai_visual", draft.fields["name_source"])
        assertFalse(draft.fields.containsKey("certification"))
    }
}
