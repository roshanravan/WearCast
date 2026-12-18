package com.wearcast.app

import java.io.File
import java.net.InetAddress
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ProductPageImportTest {
    @Test fun rejectsLocalDestinationsAndRemovesParameters() {
        assertNull(productPageUrl("http://example.org/product/1"))
        assertNull(productPageUrl("https://user:pass@example.org/product/1"))
        assertNull(productPageUrl("https://192.168.1.1/product"))
        assertNull(productPageUrl("https://example.org:8080/product"))
        assertEquals("https://example.org/product", productPageUrl("https://example.org/product?session=secret#x").toString())
        listOf("127.0.0.1", "172.16.0.1", "100.64.0.1", "169.254.169.254", "::1", "::ffff:192.168.0.1").forEach {
            assertFalse(publicProductAddress(InetAddress.getByName(it)))
        }
        assertTrue(publicProductAddress(InetAddress.getByName("8.8.8.8")))
        assertFalse(robotsAllowsProduct("/product/12", "User-agent: *\nDisallow: /product/"))
        assertTrue(robotsAllowsProduct("/product/12", "User-agent: ExampleBot\nDisallow: /"))
        assertTrue(robotsAllowsProduct("/p/item.html", "User-agent: *\nDisallow: /*About-Us*\nDisallow: /account*"))
        assertFalse(robotsAllowsProduct("/p/About-Us/item", "User-agent: *\nDisallow: /*About-Us*"))
        assertTrue(robotsAllowsProduct("/p/public/item", "User-agent: *\nDisallow: /p/\nAllow: /p/public/"))
        assertFalse(robotsAllowsProduct("/p/exact", "User-agent: *\nDisallow: /p/exact$"))
        assertTrue(robotsAllowsProduct("/p/exact/child", "User-agent: *\nDisallow: /p/exact$"))
        assertFalse(robotsAllowsProduct("/p/item", "User-agent: *\nAllow: /\nUser-agent: WearCast\nDisallow: /p/"))
        assertTrue(robotsAllowsProduct("/p/item", "User-agent: *\nDisallow: /\nUser-agent: WearCast\nAllow: /p/"))
    }

    @Test fun readsOnlyThePublishedStructuredProductFields() {
        val catalog = MasterCatalog.read(
            listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
                .first(File::isFile).readText()
        )
        val fixture = """<script type="application/ld+json">{"@graph":[{"@type":"Product",
            "name":"Wool hiking socks","brand":{"name":"Example"},"mpn":"A1","material":"Wool",
            "gtin13":"4006381333931","additionalProperty":[{"name":"Fabric weight","value":"280 gsm"}],"description":"Waterproof certified product"}]}</script>"""
        val draft = parsePublishedProduct(fixture, "https://example.org/product", LocalDate.parse("2026-12-10"), catalog) { it }!!
        assertEquals("Wool", draft.fields["material"])
        assertEquals("A1", draft.fields["style_number"])
        assertEquals("280 gsm", draft.fields["fabric_weight"])
        assertEquals("product_page", draft.fields["fabric_weight_source"])
        assertEquals("product_page", draft.fields["material_source"])
        assertEquals("2026-12-10", draft.fields["source_date"])
        assertEquals("4006381333931", draft.fields["barcode"])
        assertEquals("product_page", draft.fields["barcode_source"])
        val invalid = fixture.replace("4006381333931", "4006381333932")
        assertFalse("barcode" in parsePublishedProduct(invalid, "https://example.org/product",
            LocalDate.parse("2026-12-10"), catalog) { it }!!.fields)
        val ambiguous = fixture.replace("\"gtin13\"", "\"gtin12\":\"036000291452\",\"gtin13\"")
        assertFalse("barcode" in parsePublishedProduct(ambiguous, "https://example.org/product",
            LocalDate.parse("2026-12-10"), catalog) { it }!!.fields)
        assertFalse("certification" in draft.fields)
        assertFalse("water" in draft.fields)
        val differentVariant = fixture.replace("\"Wool\",", "\"Cotton\",")
        assertNull(parsePublishedProduct(fixture + differentVariant, "https://example.org/product", LocalDate.parse("2026-12-10"), catalog) { it })
        val numericWeight = fixture.replace("\"value\":\"280 gsm\"", "\"value\":280,\"unitText\":\"gsm\"")
        assertEquals("280 gsm", parsePublishedProduct(numericWeight, "https://example.org/product", LocalDate.parse("2026-12-10"), catalog) { it }!!.fields["fabric_weight"])
    }

    @Test fun cachePreservesOriginalSourceAndRejectsStaleOrDifferentProducts() {
        val catalog = MasterCatalog.read(
            listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
                .first(File::isFile).readText()
        )
        val url = "https://example.org/product"
        val date = LocalDate.parse("2026-12-10")
        val draft = WardrobeDraft("Hiking socks", 1, null, mapOf("source_url" to url,
            "source_date" to date.toString(), "name_source" to "product_page", "material" to "Wool",
            "material_source" to "product_page"))
        val encoded = cachePublishedProduct(null, draft)
        assertEquals(draft.fields, readPublishedProductCache(encoded, url, date.plusDays(14), catalog)!!.fields)
        assertNull(readPublishedProductCache(encoded, url, date.plusDays(15), catalog))
        assertNull(readPublishedProductCache(encoded, "$url/other", date, catalog))
        assertNull(readPublishedProductCache(encoded, url, date.minusDays(1), catalog))
        assertNull(readPublishedProductCache("invalid", url, date, catalog))
        assertEquals(1, org.json.JSONArray(cachePublishedProduct(encoded, draft)).length())
    }
    @Test fun productCodesCompareAcrossEquivalentGtinWidths() {
        assertEquals("36000291452", canonicalProductCode("036000291452"))
        assertEquals(canonicalProductCode("036000291452"), canonicalProductCode("00036000291452"))
        assertNull(canonicalProductCode("036000291453"))
        assertNull(canonicalProductCode("00000000"))
    }
}
