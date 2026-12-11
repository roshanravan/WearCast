package com.wearcast.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test

class WardrobeOcrTest {
    @Test fun extractsAnEnglishClothingLabelFromPixels() {
        assertLabel(WardrobeOcrLanguage.ENGLISH, "Wool hiking socks", "Size: Large", "Material: Wool", "Large", "Wool")
    }

    @Test fun extractsFrenchAndSpanishLabelsFromPixels() {
        assertLabel(WardrobeOcrLanguage.FRENCH, "Veste de randonnée", "Taille: Large", "Matière: Laine", "Large", "Laine")
        assertLabel(WardrobeOcrLanguage.SPANISH, "Chaqueta de montaña", "Talla: Grande", "Composición: Algodón", "Grande", "Algodón")
    }

    private fun assertLabel(
        language: WardrobeOcrLanguage,
        title: String,
        sizeLine: String,
        materialLine: String,
        size: String,
        material: String
    ) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(800, 320, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 54f }
            listOf(title, sizeLine, materialLine).forEachIndexed { index, line ->
                canvas.drawText(line, 42f, 80f + index * 90f, paint)
            }
            val text = readWardrobeImageText(context, bitmap, language)
            assertTrue(text, text.contains(title, ignoreCase = true))
            val draft = scanTextDrafts(text, ScanKind.LABEL, MasterCatalog.get(context)).single()
            assertTrue(text, draft.fields.getValue("size").equals(size, ignoreCase = true))
            assertTrue(text, draft.fields.getValue("material").equals(material, ignoreCase = true))
            val category = if (language == WardrobeOcrLanguage.ENGLISH) ClothingCategory.SOCKS else ClothingCategory.OUTER
            assertTrue(text, draft.proposedCategory() == category)
        } finally {
            bitmap.recycle()
        }
    }
}
