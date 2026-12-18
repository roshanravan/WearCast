package com.wearcast.app

import okhttp3.HttpUrl
import okhttp3.Request
import org.json.JSONObject

internal data class ProductSearchResult(val title: String, val url: String)

/** No built-in public search server: use an explicitly configured SearXNG JSON endpoint. */
internal fun productSearchEndpoint(value: String): HttpUrl? =
    productPageUrl(value)?.takeIf { it.encodedPath.endsWith("/search") }

internal fun parseProductSearch(body: JSONObject): List<ProductSearchResult> {
    val results = body.optJSONArray("results") ?: return emptyList()
    return (0 until minOf(results.length(), 40)).mapNotNull { index ->
        val row = results.optJSONObject(index) ?: return@mapNotNull null
        val url = productPageUrl(row.optString("url")) ?: return@mapNotNull null
        val title = row.optString("title").trim().take(180).filterNot(Char::isISOControl)
        if (title.isBlank()) null else ProductSearchResult(title, url.toString())
    }.distinctBy { it.url }.take(8)
}

internal fun productSearchRequest(endpoint: HttpUrl, name: String): Request {
    require(productSearchEndpoint(endpoint.toString()) == endpoint)
    require(name.isNotBlank() && name.length <= 200)
    val url = endpoint.newBuilder().addQueryParameter("q", "$name garment specifications")
        .addQueryParameter("format", "json").addQueryParameter("categories", "general")
        .addQueryParameter("safesearch", "1").build()
    return Request.Builder().url(url).header("Accept", "application/json").build()
}

internal fun searchPublishedProducts(endpoint: HttpUrl, name: String): List<ProductSearchResult> {
    return productClient.newCall(productSearchRequest(endpoint, name)).execute().use { response ->
        check(response.isSuccessful) { "The search server did not return results. Check its JSON search configuration." }
        parseProductSearch(JSONObject(response.boundedText(512_000)))
    }
}
