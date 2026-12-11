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
}
