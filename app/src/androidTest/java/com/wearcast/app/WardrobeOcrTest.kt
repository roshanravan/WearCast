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
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(800, 320, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 54f }
            listOf("Wool hiking socks", "Size: Large", "Material: Wool").forEachIndexed { index, line ->
                canvas.drawText(line, 42f, 80f + index * 90f, paint)
            }
            val text = readWardrobeImageText(context, bitmap)
            assertTrue(text.contains("hiking socks", ignoreCase = true))
            val draft = scanTextDrafts(text, ScanKind.LABEL, MasterCatalog.get(context)).single()
            assertTrue(draft.fields.getValue("size").equals("Large", ignoreCase = true))
            assertTrue(draft.fields.getValue("material").equals("Wool", ignoreCase = true))
        } finally {
            bitmap.recycle()
        }
    }
}
