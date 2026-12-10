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
    }

    @Test fun readsOnlyThePublishedStructuredProductFields() {
        val catalog = MasterCatalog.read(
            listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
                .first(File::isFile).readText()
        )
        val fixture = """<script type="application/ld+json">{"@graph":[{"@type":"Product",
            "name":"Wool hiking socks","brand":{"name":"Example"},"mpn":"A1","material":"Wool",
            "description":"Waterproof certified product"}]}</script>"""
        val draft = parsePublishedProduct(fixture, "https://example.org/product", LocalDate.parse("2026-12-10"), catalog) { it }!!
        assertEquals("Wool", draft.fields["material"])
        assertEquals("product_page", draft.fields["material_source"])
        assertEquals("2026-12-10", draft.fields["source_date"])
        assertFalse("certification" in draft.fields)
        assertFalse("water" in draft.fields)
    }
}
