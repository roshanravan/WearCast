package com.wearcast.app

import android.text.Html
import java.net.InetAddress
import java.net.Proxy
import java.net.UnknownHostException
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.TimeUnit
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject

private const val MAX_PRODUCT_PAGE = 1_000_000L
private const val MAX_ROBOTS = 128_000L
private val jsonScripts = Regex("""<script\b[^>]*\btype\s*=\s*["']application/ld\+json["'][^>]*>(.*?)</script\s*>""",
    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

internal fun productPageUrl(value: String): HttpUrl? {
    val url = value.trim().takeIf { it.length <= 500 }?.toHttpUrlOrNull() ?: return null
    if (!url.isHttps || url.port != 443 || url.username.isNotEmpty() || url.password.isNotEmpty() ||
        '.' !in url.host || url.host.all { it.isDigit() || it == '.' } ||
        url.host.endsWith(".local") || url.host.endsWith(".localhost") || url.host.endsWith(".internal")) return null
    return url.newBuilder().query(null).fragment(null).build()
}

internal fun publicProductAddress(address: InetAddress): Boolean {
    val bytes = address.address
    if (bytes.size != 4 || address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
        address.isSiteLocalAddress || address.isMulticastAddress) return false
    val a = bytes[0].toInt() and 255
    val b = bytes[1].toInt() and 255
    val c = bytes[2].toInt() and 255
    return a in 1..223 && !(a == 100 && b in 64..127) &&
        !(a == 192 && (b == 0 || (b == 88 && c == 99))) &&
        !(a == 198 && (b in 18..19 || (b == 51 && c == 100))) &&
        !(a == 203 && b == 0 && c == 113)
}

internal val productClient by lazy {
    OkHttpClient.Builder().proxy(Proxy.NO_PROXY).followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false).callTimeout(12, TimeUnit.SECONDS)
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = Dns.SYSTEM.lookup(hostname)
                .filter(::publicProductAddress).ifEmpty { throw UnknownHostException("Product page needs a public IPv4 address.") }
        }).build()
}

internal fun Response.boundedText(maximum: Long): String {
    val body = requireNotNull(body)
    require(body.contentLength() <= maximum) { "Published page is too large." }
    val data = Buffer()
    val source = body.source()
    while (true) {
        val count = source.read(data, minOf(8192, maximum + 1 - data.size))
        if (count < 0) return data.readUtf8()
        require(data.size <= maximum) { "Published page is too large." }
    }
}

internal fun robotsAllowsProduct(path: String, robots: String): Boolean {
    var applies = false
    var hasRules = false
    for (raw in robots.lineSequence()) {
        val line = raw.substringBefore('#').trim()
        val key = line.substringBefore(':').trim().lowercase(Locale.ROOT)
        val value = line.substringAfter(':', "").trim()
        if (key == "user-agent") {
            if (hasRules) applies = false
            hasRules = false
            applies = applies || value == "*" || value.equals("WearCast", ignoreCase = true)
        } else if (key == "allow" || key == "disallow") {
            hasRules = true
            if (!applies || key != "disallow" || value.isEmpty()) continue
            val prefix = value.substringBefore('*').removeSuffix("$")
            if (path.startsWith(prefix)) return false
        }
    }
    return true
}

internal fun importPublishedProduct(value: String, catalog: ClothingCatalog): WardrobeDraft {
    val url = requireNotNull(productPageUrl(value)) { "Use a public HTTPS manufacturer product URL." }
    fun request(destination: HttpUrl) = Request.Builder().url(destination)
        .header("User-Agent", "WearCast/1.5 (roshanravan@omg.lol)").build()
    val robotsUrl = url.newBuilder().encodedPath("/robots.txt").build()
    productClient.newCall(request(robotsUrl)).execute().use {
        when {
            it.isSuccessful -> require(robotsAllowsProduct(url.encodedPath, it.boundedText(MAX_ROBOTS))) {
                "This site disallows automated access to the product page."
            }
            it.code == 404 || it.code == 410 -> Unit
            else -> error("This site's access rules could not be checked. Use manual entry.")
        }
    }
    return productClient.newCall(request(url)).execute().use {
        check(it.isSuccessful && it.body?.contentType()?.subtype in setOf("html", "xhtml+xml")) {
            "Could not read a public HTML page. Paste its final URL or enter the garment manually."
        }
        requireNotNull(parsePublishedProduct(it.boundedText(MAX_PRODUCT_PAGE), url.toString(), LocalDate.now(), catalog)) {
            "No unique structured product record was found. Enter the garment manually."
        }
    }
}

internal fun parsePublishedProduct(html: String, source: String, date: LocalDate, catalog: ClothingCatalog,
    clean: (String) -> String = { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString() }): WardrobeDraft? {
    fun elements(node: Any?, depth: Int): Sequence<JSONObject> = sequence {
        if (depth > 6) return@sequence
        when (node) {
            is JSONArray -> for (i in 0 until minOf(node.length(), 100)) yieldAll(elements(node.opt(i), depth + 1))
            is JSONObject -> {
                val type = node.opt("@type")
                val types = when (type) {
                    is JSONArray -> (0 until type.length()).map(type::optString)
                    is String -> listOf(type)
                    else -> emptyList()
                }
                if (types.any { it.substringAfterLast('/').substringAfterLast(':') == "Product" }) yield(node)
                yieldAll(elements(node.opt("@graph"), depth + 1))
                yieldAll(elements(node.opt("mainEntity"), depth + 1))
            }
        }
    }
    val products = jsonScripts.findAll(html).take(16).flatMap { match ->
        val json = match.groupValues[1].trim()
        val parsed = runCatching {
            if (json.startsWith("[")) JSONArray(json) else JSONObject(json)
        }.getOrNull()
        elements(parsed, 0)
    }.distinctBy { it.toString() }.take(2).toList()
    val product = products.singleOrNull() ?: return null
    fun text(value: Any?, limit: Int = 120): String? {
        val raw = (value as? String) ?: (value as? JSONObject)?.optString("name") ?: return null
        return clean(raw.take(2000)).replace(Regex("\\s+"), " ").trim().take(limit).takeIf(String::isNotEmpty)
    }
    val name = text(product.opt("name")) ?: return null
    val fields = mutableMapOf("source_url" to source, "source_date" to date.toString(), "name_source" to "product_page")
    val identifiers = listOf("gtin", "gtin8", "gtin12", "gtin13", "gtin14").mapNotNull { key ->
        val number = (product.opt(key) as? String)?.trim() ?: return@mapNotNull null
        val expected = key.removePrefix("gtin").toIntOrNull()
        number.takeIf { (expected == null || it.length == expected) && canonicalProductCode(it) != null }
    }.distinctBy(::canonicalProductCode)
    identifiers.singleOrNull()?.let { barcode ->
        fields["barcode"] = barcode
        fields["barcode_source"] = "product_page"
    }
    for ((key, value) in mapOf(
        "brand" to product.opt("brand"), "model" to (product.opt("model") ?: product.opt("mpn")), "style_number" to product.opt("mpn"),
        "sku" to product.opt("sku"),
        "material" to product.opt("material"), "size" to product.opt("size"), "color" to product.opt("color")
    )) {
        val detail = text(value) ?: continue
        fields[key] = detail
        fields["${key}_source"] = "product_page"
    }
    val extras = product.opt("additionalProperty")
    val properties = when (extras) {
        is JSONArray -> (0 until extras.length().coerceAtMost(50)).mapNotNull(extras::optJSONObject)
        is JSONObject -> listOf(extras)
        else -> emptyList()
    }
    val labels = mapOf("fit" to "fit", "fabric weight" to "fabric_weight", "fabric" to "construction",
        "warmth" to "warmth", "warmth level" to "warmth", "insulation" to "insulation", "garment type" to "subcategory", "subcategory" to "subcategory", "style number" to "style_number",
        "sleeve length" to "sleeve", "collar" to "collar", "closure" to "closure")
    val structured = properties.mapNotNull { property ->
        val key = labels[property.optString("name").trim().lowercase(java.util.Locale.ROOT)] ?: return@mapNotNull null
        val raw = property.opt("value")
        val numeric = (raw as? Number)?.let { number -> property.optString("unitText").takeIf { it.isNotBlank() }?.let { "$number $it" } }
        val value = text(numeric ?: raw) ?: return@mapNotNull null
        key to value
    }.groupBy({ it.first }, { it.second })
    for ((key, values) in structured) {
        val value = values.distinct().singleOrNull() ?: continue
        if (key !in fields) {
            fields[key] = value
            fields["${key}_source"] = "product_page"
        }
    }
    return WardrobeDraft(name, 1, catalog.items.firstOrNull { it.name.equals(name, ignoreCase = true) }, fields)
}

internal fun canonicalProductCode(raw: String): String? {
    val value = raw.trim()
    if (value.length !in setOf(8, 12, 13, 14) || value.any { it !in '0'..'9' } || value.all { it == '0' }) return null
    val checksum = value.reversed().withIndex().sumOf { (index, digit) ->
        digit.digitToInt() * if (index % 2 == 0) 1 else 3
    }
    return value.trimStart('0').takeIf { checksum % 10 == 0 }
}
