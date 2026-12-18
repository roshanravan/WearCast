package com.wearcast.app

import kotlinx.coroutines.ensureActive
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

internal enum class ProductResearchProvider(val label: String, val possibleCharges: Boolean = false) {
    OFFLINE("Offline text"), DIRECT("Direct manufacturer URL"), SEARXNG("SearXNG"),
    OPENAI("OpenAI web search", true), GEMINI("Gemini Google Search", true), AUTO("Automatic fallback")
}

internal data class ProductResearchRoute(val provider: ProductResearchProvider, val configuration: String = "")
internal sealed interface ProductResearchOutcome {
    data class Links(val results: List<ProductSearchResult>) : ProductResearchOutcome
    data class Grounded(val html: String) : ProductResearchOutcome
    data class Draft(val item: WardrobeDraft) : ProductResearchOutcome
}

internal data class ProductResearchRun(val outcome: ProductResearchOutcome?, val attempted: List<ProductResearchProvider>, val diagnostics: List<String>)
internal class ProductResearchException(val diagnostic: String) : IllegalStateException(diagnostic)

/** Try only the exact routes shown in the user's confirmation, once each. */
internal suspend fun runProductResearch(
    routes: List<ProductResearchRoute>,
    execute: suspend (ProductResearchRoute) -> ProductResearchOutcome?
): ProductResearchRun {
    require(routes.size <= 5 && routes.map { it.provider }.distinct().size == routes.size)
    require(routes.none { it.provider == ProductResearchProvider.AUTO })
    val attempted = mutableListOf<ProductResearchProvider>()
    val diagnostics = mutableListOf<String>()
    for (route in routes) {
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        attempted += route.provider
        val outcome = try { execute(route) }
        catch (failure: kotlinx.coroutines.CancellationException) { throw failure }
        catch (failure: ProductResearchException) { diagnostics += "${route.provider.label}: ${failure.diagnostic}"; continue }
        catch (_: java.io.IOException) { diagnostics += "${route.provider.label}: Connection failed"; continue }
        catch (_: IllegalArgumentException) { diagnostics += "${route.provider.label}: Input or site access rejected"; continue }
        catch (_: Exception) { diagnostics += "${route.provider.label}: Request or response failed"; continue }
        if (outcome != null && (outcome !is ProductResearchOutcome.Links || outcome.results.isNotEmpty())) {
            diagnostics += "${route.provider.label}: Result received"
            return ProductResearchRun(outcome, attempted, diagnostics)
        }
        diagnostics += "${route.provider.label}: No usable result"
    }
    return ProductResearchRun(null, attempted, diagnostics)
}
