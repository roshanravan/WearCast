package com.wearcast.app

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ProductResearchTest {
    @Test fun searchResultsAreOnlyCandidatePublicHttpsPages() {
        val response = JSONObject("""{"results":[
            {"title":"Manufacturer garment","url":"https://example.com/product?tracking=1"},
            {"title":"Duplicate","url":"https://example.com/product"},
            {"title":"Unsafe","url":"https://192.168.0.1/product"},
            {"title":"Insecure","url":"http://example.com/product"},
            {"title":"Other","url":"https://example.org/item"}]}""")
        assertEquals(listOf("https://example.com/product", "https://example.org/item"), parseProductSearch(response).map { it.url })
        assertNull(productSearchEndpoint("https://example.com/"))
        val endpoint = requireNotNull(productSearchEndpoint("https://example.com/search"))
        val request = productSearchRequest(endpoint, "Fleece & jacket")
        assertEquals("Fleece & jacket garment specifications", request.url.queryParameter("q"))
        assertEquals("json", request.url.queryParameter("format"))
        assertNull(request.header("Authorization"))
        assertNull(request.header("Cookie"))
    }
}
