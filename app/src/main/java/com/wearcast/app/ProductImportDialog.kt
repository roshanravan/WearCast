package com.wearcast.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ProductImportDialog(catalog: ClothingCatalog, onDraft: (WardrobeDraft) -> Unit, onClose: () -> Unit, initialName: String = "") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val searchPrefs = remember(context) { context.getSharedPreferences("productResearch", 0) }
    val cache = remember(context) { context.getSharedPreferences("publishedProducts", 0) }
    val choices = remember { listOf(ProductResearchProvider.OFFLINE, ProductResearchProvider.DIRECT, ProductResearchProvider.SEARXNG) +
        cloudResearchProviders() + ProductResearchProvider.AUTO }
    var selected by remember { mutableStateOf(choices.firstOrNull { it.name == searchPrefs.getString("provider", "") } ?: ProductResearchProvider.OFFLINE) }
    var fallbacks by remember { mutableStateOf(searchPrefs.getString("fallbacks", "").orEmpty().split(",")
        .mapNotNull { name -> choices.firstOrNull { it.name == name && it != ProductResearchProvider.AUTO } }.distinct()) }
    val selectedProviders = if (selected == ProductResearchProvider.AUTO) fallbacks else listOf(selected)
    var query by remember { mutableStateOf(initialName.take(200)) }
    var value by rememberSaveable { mutableStateOf("") }
    var searchAddress by remember { mutableStateOf(searchPrefs.getString("endpoint", "").orEmpty()) }
    var models by remember { mutableStateOf(cloudResearchProviders().associateWith {
        searchPrefs.getString("model.${it.name}", "").orEmpty()
    }) }
    var cloudReady by remember { mutableStateOf(emptyMap<ProductResearchProvider, String>()) }
    var cachedEntries by remember { mutableStateOf(cache.getString("entries", null)) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<ProductSearchResult>()) }
    var grounded by remember { mutableStateOf<ProductResearchOutcome.Grounded?>(null) }
    var pending by remember { mutableStateOf<Pair<String, List<ProductResearchRoute>>?>(null) }
    val url = productPageUrl(value)
    val searchEndpoint = productSearchEndpoint(searchAddress)
    val cached = remember(url, cachedEntries, catalog) { url?.let { readPublishedProductCache(cachedEntries, it.toString(), LocalDate.now(), catalog) } }
    val eligible = mutableMapOf<ProductResearchProvider, ProductResearchRoute>()
    if (query.isNotBlank()) eligible[ProductResearchProvider.OFFLINE] = ProductResearchRoute(ProductResearchProvider.OFFLINE)
    if (url != null) eligible[ProductResearchProvider.DIRECT] = ProductResearchRoute(ProductResearchProvider.DIRECT, url.toString())
    if (searchEndpoint != null && query.isNotBlank()) eligible[ProductResearchProvider.SEARXNG] = ProductResearchRoute(ProductResearchProvider.SEARXNG, searchEndpoint.toString())

    cloudReady.forEach { (provider, model) ->
        if (models[provider] == model && query.isNotBlank()) eligible[provider] = ProductResearchRoute(provider, model)
    }

    fun showDraft(draft: WardrobeDraft) {
        if (draft.fields["name_source"] == "product_page") {
            val encoded = cachePublishedProduct(cachedEntries, draft)
            cache.edit().putString("entries", encoded).apply()
            cachedEntries = encoded
        }
        onDraft(draft)
        onClose()
    }

    fun execute(exact: String, routes: List<ProductResearchRoute>) {
        loading = true
        status = ""
        results = emptyList()
        scope.launch {
            try {
                val run = withContext(Dispatchers.IO) {
                    runProductResearch(routes) { route ->
                        when (route.provider) {
                            ProductResearchProvider.OFFLINE -> ProductResearchOutcome.Draft(WardrobeDraft(
                                exact.take(120), 1, null, describeGarment(exact, "") + ("name_source" to "description")))
                            ProductResearchProvider.DIRECT -> ProductResearchOutcome.Draft(importPublishedProduct(route.configuration, catalog))
                            ProductResearchProvider.SEARXNG -> ProductResearchOutcome.Links(searchPublishedProducts(
                                requireNotNull(productSearchEndpoint(route.configuration)), exact))
                            ProductResearchProvider.GEMINI, ProductResearchProvider.OPENAI -> executeCloudProductResearch(context, route, exact)
                            ProductResearchProvider.AUTO -> error("Invalid research route")
                        }
                    }
                }
                status = run.diagnostics.joinToString(". ")
                when (val outcome = run.outcome) {
                    is ProductResearchOutcome.Draft -> showDraft(outcome.item)
                    is ProductResearchOutcome.Links -> results = outcome.results
                    is ProductResearchOutcome.Grounded -> grounded = outcome
                    null -> status += ". No usable result. Check connection, key, model, quota, and site access, or use offline text."
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { status = "Research failed. Use offline text or manual entry." }
            finally { loading = false }
        }
    }

    AlertDialog(onDismissRequest = { if (!loading) onClose() }, title = { Text("Product research") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Research provider is independent of garment AI recognition. Offline text and direct product URLs need no AI account.")
                choices.forEach { provider ->
                    FilterChip(selected == provider, {
                        selected = provider
                        searchPrefs.edit().putString("provider", provider.name).apply()
                        results = emptyList()
                        status = ""
                    }, { Text(provider.label) }, enabled = !loading)
                }
                if (selected == ProductResearchProvider.AUTO) {
                    Text("Choose the fallback order. Each configured route is tried at most once, stopping at the first usable result.")
                    choices.filter { it != ProductResearchProvider.AUTO }.forEach { provider ->
                        FilterChip(provider in fallbacks, {
                            fallbacks = if (provider in fallbacks) fallbacks - provider else fallbacks + provider
                            searchPrefs.edit().putString("fallbacks", fallbacks.joinToString(",") { it.name }).apply()
                        }, { Text((fallbacks.indexOf(provider).takeIf { it >= 0 }?.let { "${it + 1}. " } ?: "") + provider.label) }, enabled = !loading)
                    }
                }
                if (selectedProviders.any { it != ProductResearchProvider.DIRECT }) {
                    OutlinedTextField(query, { query = it.take(200); results = emptyList() }, label = { Text("Product name") }, enabled = !loading)
                }
                if (ProductResearchProvider.SEARXNG in selectedProviders) {
                    Text("Optional SearXNG uses your own public HTTPS JSON search server. No server or paid plan is supplied by WearCast.")
                    OutlinedTextField(searchAddress, {
                        searchAddress = it.take(500); results = emptyList()
                    }, label = { Text("HTTPS SearXNG /search endpoint") }, enabled = !loading)
                }
                cloudResearchProviders().filter { it in selectedProviders }.forEach { provider ->
                    key(provider) {
                        val model = models[provider].orEmpty()
                        CloudResearchSettings(provider, !loading, model, onModel = {
                            models = models + (provider to it.take(160))
                            searchPrefs.edit().putString("model.${provider.name}", it.take(160)).apply()
                        }, onReady = { ready ->
                            cloudReady = if (ready) cloudReady + (provider to model) else cloudReady - provider
                        })
                    }
                }
                if (ProductResearchProvider.DIRECT in selectedProviders) {
                    Text("Paste a public product page that permits automated retrieval. Review structured specifications before saving.")
                    OutlinedTextField(value, { value = it.take(500); status = "" }, label = { Text("HTTPS product URL") },
                        enabled = !loading, singleLine = true, isError = value.isNotBlank() && url == null)
                    if (url != null) Text("Connects to ${url.host}. Query parameters and fragments are removed.")
                    if (cached != null) TextButton(enabled = !loading, onClick = { showDraft(cached) }) {
                        Text("Use cached specifications (${cached.fields["source_date"]})")
                    }
                }
                if (cachedEntries != null && ProductResearchProvider.DIRECT in selectedProviders) TextButton(enabled = !loading, onClick = {
                    cache.edit().remove("entries").apply(); cachedEntries = null
                }) { Text("Clear product cache") }
                results.forEach { result ->
                    TextButton(enabled = !loading, onClick = {
                        // SearXNG and OpenAI return candidate links. Explicitly select the source for retrieval.
                        execute(query.trim(), listOf(ProductResearchRoute(ProductResearchProvider.DIRECT, result.url)))
                    }) { Text("Read " + result.title + " — " + productPageUrl(result.url)?.host) }
                }
                if (status.isNotBlank()) Text(status)
                if (selected == ProductResearchProvider.AUTO && selectedProviders.any { it !in eligible }) {
                    Text("Configure all selected fallbacks or remove them before running.")
                }
            }
        }, confirmButton = {
            val routes = selectedProviders.mapNotNull { eligible[it] }
            TextButton(enabled = !loading && routes.isNotEmpty() && routes.size == selectedProviders.size, onClick = {
                val exact = query.trim()
                searchEndpoint?.let { searchPrefs.edit().putString("endpoint", it.toString()).apply() }
                if (routes.all { it.provider == ProductResearchProvider.OFFLINE }) execute(exact, routes)
                else pending = exact to routes.toList()
            }) { Text(if (loading) "Researching…" else if (selected == ProductResearchProvider.DIRECT) "Read product data" else "Research product") }
        }, dismissButton = { TextButton(enabled = !loading, onClick = onClose) { Text("Cancel") } })
    pending?.let { (exact, routes) ->
        AlertDialog(onDismissRequest = { pending = null }, title = { Text("Authorize product research") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Product name: $exact")
                    Text("Only these destinations may be used, in this order. The query is sent only to selected search providers. A direct URL fetch sends no wardrobe data.")
                    routes.forEach { route ->
                        Text(route.provider.label + " " + route.configuration +
                            if (route.provider.possibleCharges) " · possible API and search charges" else "")
                    }
                    Text("No other provider will be tried. A usable result ends fallback.")
                }
            }, confirmButton = { TextButton(onClick = { pending = null; execute(exact, routes) }) {
                Text(if (routes.any { it.provider.possibleCharges }) "Authorize and accept possible charges" else "Authorize research")
            } }, dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } })
    }
    grounded?.let { GroundedResearchDialog(it) { grounded = null } }
}
