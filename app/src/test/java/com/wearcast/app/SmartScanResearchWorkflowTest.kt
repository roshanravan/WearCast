package com.wearcast.app

import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class SmartScanResearchWorkflowTest {
    private val catalog = MasterCatalog.read(listOf(File("src/main/assets/catalog.json"),
        File("app/src/main/assets/catalog.json")).first(File::isFile).readText())
    private val url = "https://www.columbia.com/p/mens-hart-mountain-ii-half-zip-1411621.html"

    @Test fun fallbackUsesOnlyApprovedRoutesAndStopsOnSuccess() = runBlocking {
        val routes = listOf(ProductResearchRoute(ProductResearchProvider.SEARXNG, "https://fixture.example/search"),
            ProductResearchRoute(ProductResearchProvider.OPENAI, "fixture-model"),
            ProductResearchRoute(ProductResearchProvider.OFFLINE))
        val actual = mutableListOf<ProductResearchProvider>()
        val run = runProductResearch(routes) { route ->
            actual += route.provider
            when (route.provider) {
                ProductResearchProvider.SEARXNG -> ProductResearchOutcome.Links(emptyList())
                ProductResearchProvider.OPENAI -> ProductResearchOutcome.Links(listOf(ProductSearchResult("Columbia", url)))
                else -> error("Should stop before offline fallback")
            }
        }
        assertEquals(listOf(ProductResearchProvider.SEARXNG, ProductResearchProvider.OPENAI), run.attempted)
        assertEquals(run.attempted, actual)
        assertTrue(run.outcome is ProductResearchOutcome.Links)
    }

    @Test fun failedPaidRouteCanFallBackOnlyToExplicitOfflineRoute() = runBlocking {
        val routes = listOf(ProductResearchRoute(ProductResearchProvider.GEMINI, "fixture"), ProductResearchRoute(ProductResearchProvider.OFFLINE))
        val run = runProductResearch(routes) { route ->
            if (route.provider == ProductResearchProvider.GEMINI) error("Simulated quota")
            ProductResearchOutcome.Draft(wardrobeDrafts("Tommy Hilfiger Mens Midweight Crewneck Sweatshirt", catalog).single())
        }
        val draft = (run.outcome as ProductResearchOutcome.Draft).item
        assertEquals(ClothingCategory.MIDDLE, draft.identifiedCategory())
        assertEquals("Crew neck", draft.fields["collar"])
        assertFalse(draft.fields.containsKey("material"))
        assertFalse(draft.fields.containsKey("style_number"))
        assertEquals(routes.map { it.provider }, run.attempted)
    }

    @Test fun productGroupOnlyImportsStyleCommonData() {
        val html = """<script type="application/ld+json">{"@type":"ProductGroup","url":"$url",
            "name":"Men's Hart Mountain II Half Zip","productGroupID":"1411621","mpn":"1411621",
            "brand":{"name":"Columbia"},"description":"Half-zip pullover sweatshirt",
            "variesBy":["https://schema.org/color","https://schema.org/size"],
            "hasVariant":[{"@type":"Product","sku":"1","mpn":"1411621","color":"Blue","size":"M"},
            {"@type":"Product","sku":"2","mpn":"1411621","color":"Black","size":"L"}]}</script>
            <h4>Materials</h4><ul><li>60% cotton, 40% polyester sueded fleece</li></ul>
            <table><tr><td>Fit</td><td>Regular Fit</td></tr><tr><td>Warmth Level</td><td>Medium Warmth</td></tr>
            <tr><td>Fleece Weight</td><td>280 gsm</td></tr></table>"""
        val draft = requireNotNull(parsePublishedProduct(html, url, LocalDate.parse("2026-12-10"), catalog) { it })
        assertEquals("1411621", draft.fields["style_number"])
        assertEquals("280 gsm", draft.fields["fabric_weight"])
        assertEquals("60% cotton, 40% polyester sueded fleece", draft.fields["material"])
        assertEquals("Medium Warmth", draft.fields["warmth"])
        assertEquals(ClothingCategory.MIDDLE, draft.identifiedCategory())
        assertFalse(draft.fields.keys.any { it in setOf("sku", "color", "size", "barcode") })
        assertNull(parsePublishedProduct(html.replace("schema.org/color", "schema.org/material"), url, LocalDate.now(), catalog) { it })
        val cached = requireNotNull(readPublishedProductCache(cachePublishedProduct(null, draft), url, LocalDate.parse("2026-12-10"), catalog))
        assertEquals(ClothingCategory.MIDDLE, cached.identifiedCategory())
        assertEquals("description", cached.fields["category_hint_source"])
        val conflicting = html.replace("<table>", "<table><tr><td>Fit</td><td>Slim Fit</td></tr>")
        assertNull(parsePublishedProduct(conflicting, url, LocalDate.now(), catalog) { it }!!.fields["fit"])
    }

    @Test fun liveColumbiaNetworkThroughAppImporter() {
        assumeTrue("Opt into a live public manufacturer request", System.getenv("WEARCAST_LIVE_MANUFACTURER_NETWORK") == "1")
        val draft = importPublishedProduct(url, catalog) { it }
        assertEquals("1411621", draft.fields["style_number"])
        assertEquals("280 gsm", draft.fields["fabric_weight"])
        assertEquals("60% cotton, 40% polyester sueded fleece", draft.fields["material"])
        assertEquals(ClothingCategory.MIDDLE, draft.identifiedCategory())
        assertFalse(draft.fields.containsKey("sku"))
    }

    @Test fun capturedLiveColumbiaManufacturerPage() {
        val capture = System.getenv("WEARCAST_LIVE_PRODUCT_CAPTURE")
        assumeTrue("Set WEARCAST_LIVE_PRODUCT_CAPTURE to a permitted manufacturer HTTP capture", !capture.isNullOrBlank())
        val file = File(requireNotNull(capture))
        assertTrue(file.isFile)
        val draft = requireNotNull(parsePublishedProduct(file.readText(), url, LocalDate.now(), catalog) { it })
        assertEquals("1411621", draft.fields["style_number"])
        assertEquals("Columbia", draft.fields["brand"])
        assertEquals("Hart Mountain II", draft.fields["model"])
        assertEquals("60% cotton, 40% polyester sueded fleece", draft.fields["material"])
        assertEquals("280 gsm", draft.fields["fabric_weight"])
        assertEquals("Medium Warmth", draft.fields["warmth"])
        assertEquals("Regular Fit", draft.fields["fit"])
        val garment = WardrobeItem(profileId = WardrobeStore.DEFAULT_PROFILE, name = draft.name,
            category = draft.proposedCategory(), fields = draft.fields)
        assertNull(wardrobeMatch(catalog.item("fleece-midlayer"), listOf(garment), catalog))
        assertEquals(ClothingCategory.MIDDLE, draft.identifiedCategory())
        assertFalse(draft.fields.keys.any { it in setOf("sku", "color", "size", "barcode") })
        System.getenv("WEARCAST_PRODUCT_CACHE_OUTPUT")?.takeIf(String::isNotBlank)?.let {
            File(it).writeText(cachePublishedProduct(null, draft))
        }
    }
}
