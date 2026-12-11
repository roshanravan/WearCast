package com.wearcast.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SmartScanTextTest {
    private val catalog = MasterCatalog.read(
        listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json"))
            .first(File::isFile).readText()
    )

    @Test fun labelsCarryOnlyExtractedFieldsAndProvenance() {
        val draft = scanTextDrafts("Hiking socks\nSize: L\nMaterial: Wool\nCare: Hand wash", ScanKind.LABEL,
            catalog, identifier = "4006381333931").single()
        assertEquals("L", draft.fields["size"])
        assertEquals("label_ocr", draft.fields["material_source"])
        assertEquals("label_ocr", draft.fields["care_source"])
        assertEquals("photo_barcode", draft.fields["barcode_source"])
        assertFalse("water" in draft.fields)
        assertFalse("certification" in draft.fields)
    }

    @Test fun receiptsDropPaymentLinesAndPrices() {
        val text = "Store receipt\n2 hiking socks 20.00\nMilk 4.50\nVISA jacket 4123 4123 4123 4123\nTotal 24.50"
        val draft = scanTextDrafts(text, ScanKind.RECEIPT, catalog).single()
        assertEquals("Hiking socks", draft.name)
        assertEquals(2, draft.quantity)
        assertEquals("receipt_ocr", draft.fields["name_source"])
    }

    @Test fun multilingualReceiptsKeepGarmentsAndDiscardPaymentLines() {
        val text = "Veste de randonnée 45,00 €\nPaiement veste 45,00 €\nChaqueta de montaña 30,00 €\nTarjeta chaqueta 30,00 €"
        assertEquals(
            listOf("Veste de randonnée", "Chaqueta de montaña"),
            scanTextDrafts(text, ScanKind.RECEIPT, catalog).map { it.name }
        )
    }

    @Test fun conflictingLabelFieldsRemainBlankAndAreFlagged() {
        val draft = scanTextDrafts("Hiking socks\nSize: L\nTailLE: M\nSize: L\nMaterial: Wool\nMatière: wool",
            ScanKind.LABEL, catalog).single()
        assertEquals(setOf("size"), draft.ambiguousFields)
        assertFalse("size" in draft.fields)
        assertFalse("size_source" in draft.fields)
        assertEquals("Wool", draft.fields["material"])
    }

    @Test fun batchCandidatesKeepSeparateSourcesAndReportConflicts() {
        val label = scanTextDrafts("Hiking socks\nSize: L", ScanKind.LABEL, catalog, "4006381333931").single()
        val page = label.copy(name = "Hiking sock pair", quantity = 2, fields = mapOf(
            "barcode" to "04006381333931", "size" to "M", "name_source" to "product_page"))
        val other = label.copy(fields = label.fields + ("barcode" to "036000291452"))
        assertEquals(listOf(WardrobeReviewMatch(1, listOf("size", "quantity"))),
            wardrobeReviewMatches(listOf(label, page, other), 0))
        assertEquals("label_ocr", label.fields["name_source"])
        assertEquals("product_page", page.fields["name_source"])
    }
}
