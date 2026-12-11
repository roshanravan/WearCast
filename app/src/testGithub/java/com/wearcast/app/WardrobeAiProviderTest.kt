package com.wearcast.app

import java.net.InetAddress
import org.junit.Assert.*
import org.junit.Test

class WardrobeAiProviderTest {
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
