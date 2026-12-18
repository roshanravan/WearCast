package com.wearcast.app

import org.junit.Assert.*
import org.junit.Test

class GarmentAutofillTest {
    @Test fun categoryMatchesCommonGarments() {
        val cases = mapOf("T-shirt" to ClothingCategory.BASE, "Thermal base layer" to ClothingCategory.BASE,
            "Fleece jacket" to ClothingCategory.MIDDLE, "Waterproof shell" to ClothingCategory.OUTER,
            "Insulated winter coat" to ClothingCategory.OUTER, "Cycling jersey" to ClothingCategory.BASE,
            "Hiking trousers" to ClothingCategory.LOWER, "Running shoes" to ClothingCategory.FOOTWEAR,
            "Winter boots" to ClothingCategory.FOOTWEAR, "Gloves" to ClothingCategory.ACCESSORY,
            "Columbia Hart Mountain II Half-Zip Sweatshirt" to ClothingCategory.MIDDLE)
        cases.forEach { (name, category) -> assertEquals(name, category, classifyGarmentName(name)) }
        assertNull(classifyGarmentName("Mystery product 12345"))
    }

    @Test fun ambiguousNameNeverInventsManufacturerFacts() {
        val fields = describeGarment("Tommy Hilfiger Mens Midweight Crewneck Sweatshirt", "")
        assertEquals("Sweatshirt", fields["subcategory"])
        assertEquals("Crew neck", fields["collar"])
        assertEquals("description", fields["warmth_source"])
        assertFalse(fields.containsKey("material"))
        assertFalse(fields.containsKey("style_number"))
    }

    @Test fun explicitStyleSpecificationsRetainTheirProvenance() {
        val fields = describeGarment("Columbia Hart Mountain II Half-Zip Sweatshirt", """
            Brand: Columbia
            Style number: 1411621
            Material: 60% cotton, 40% polyester
            Fabric: Sueded fleece
            Fabric weight: 280 gsm
            Fit: Regular
            Warmth: Medium
        """.trimIndent())
        assertEquals("1411621", fields["style_number"])
        assertEquals("280 gsm", fields["fabric_weight"])
        assertEquals("60% cotton, 40% polyester", fields["material"])
        assertEquals("pasted_specification", fields["material_source"])
        assertEquals("Partial zip", fields["closure"])
        assertEquals("description", fields["closure_source"])
    }
}
