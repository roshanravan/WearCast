package com.wearcast.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ProductImportDialog(catalog: ClothingCatalog, onDraft: (WardrobeDraft) -> Unit, onClose: () -> Unit, initialName: String = "") {
    var value by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var query by remember { mutableStateOf(initialName.take(200)) }
    var searchAddress by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<ProductSearchResult>()) }
    val searchPrefs = remember(context) { context.getSharedPreferences("productResearch", 0) }
    LaunchedEffect(Unit) { searchAddress = searchPrefs.getString("endpoint", "").orEmpty() }
    val searchEndpoint = productSearchEndpoint(searchAddress)
    val cache = remember(context) { context.getSharedPreferences("publishedProducts", 0) }
    var cachedEntries by remember { mutableStateOf(cache.getString("entries", null)) }
    val url = productPageUrl(value)
    val cached = remember(url, cachedEntries, catalog) { url?.let { readPublishedProductCache(cachedEntries, it.toString(), LocalDate.now(), catalog) } }

    fun readProduct(address: String) {
        loading = true; status = ""
        scope.launch {
            try {
                val draft = withContext(Dispatchers.IO) { importPublishedProduct(address, catalog) }
                val encoded = cachePublishedProduct(cachedEntries, draft)
                cache.edit().putString("entries", encoded).apply()
                cachedEntries = encoded
                onDraft(draft)
                onClose()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: IllegalArgumentException) {
                status = failure.message ?: "Product data could not be read. Use manual entry."
            } catch (failure: IllegalStateException) {
                status = failure.message ?: "Product data could not be read. Use manual entry."
            } catch (_: Exception) {
                status = "Could not connect to the product site. Check the address or use manual entry."
            } finally { loading = false }
        }
    }

    AlertDialog(onDismissRequest = onClose, title = { Text("Product research") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Find product pages using your own SearXNG search server. No default server or paid service is selected.")
                OutlinedTextField(query, { query = it.take(200); results = emptyList() }, label = { Text("Product name") }, enabled = !loading)
                OutlinedTextField(searchAddress, { searchAddress = it.take(500); results = emptyList() }, label = { Text("HTTPS SearXNG /search endpoint") }, enabled = !loading)
                TextButton(enabled = !loading && query.isNotBlank() && searchEndpoint != null, onClick = {
                    val endpoint = requireNotNull(searchEndpoint)
                    val name = query.trim()
                    loading = true; status = ""; results = emptyList()
                    searchPrefs.edit().putString("endpoint", endpoint.toString()).apply()
                    scope.launch {
                        try {
                            results = withContext(Dispatchers.IO) { searchPublishedProducts(endpoint, name) }
                            if (results.isEmpty()) status = "No compatible product links found."
                        } catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { status = "Search failed. Check the configured endpoint and JSON access." }
                        finally { loading = false }
                    }
                }) { Text("Search product name (send to server)") }
                CloudProductSearch(query, enabled = !loading) { results = it }
                results.forEach { result ->
                    TextButton(enabled = !loading, onClick = { value = result.url }) { Text(result.title + " — " + productPageUrl(result.url)?.host) }
                }
                Text("Paste a public product page that permits automated access. WearCast reads structured product details and sends no wardrobe data. Review the result before saving.")
                OutlinedTextField(value, { value = it.take(500); status = "" }, label = { Text("HTTPS product URL") },
                    enabled = !loading, singleLine = true, isError = value.isNotBlank() && url == null)
                if (url != null) Text("Connects to ${url.host}. Query parameters and fragments are removed.")
                if (cached != null) TextButton(enabled = !loading, onClick = { onDraft(cached); onClose() }) {
                    Text("Use cached specifications (${cached.fields["source_date"]})")
                }
                if (cachedEntries != null) TextButton(enabled = !loading, onClick = {
                    cache.edit().remove("entries").apply(); cachedEntries = null
                }) { Text("Clear product cache") }
                if (status.isNotBlank()) Text(status)
            }
        },
        confirmButton = {
            TextButton(enabled = url != null && !loading, onClick = {
                readProduct(requireNotNull(url).toString())
            }) { Text(if (loading) "Reading…" else "Read product data") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } })
}
