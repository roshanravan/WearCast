package com.wearcast.app

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import org.junit.Assert.assertEquals
import org.junit.Test

class WardrobeBarcodeTest {
    @Test
    fun scansQrAndEanWithoutNetwork() {
        val cases = listOf(BarcodeFormat.QR_CODE to "https://example.com/product", BarcodeFormat.EAN_13 to "5901234123457")
        for ((format, value) in cases) {
            val matrix = MultiFormatWriter().encode(value, format, 320, 320)
            val pixels = IntArray(matrix.width * matrix.height) { i ->
                if (matrix[i % matrix.width, i / matrix.width]) Color.BLACK else Color.WHITE
            }
            val image = Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
            try {
                assertEquals(value, scanWardrobeIdentifier(image))
            } finally {
                image.recycle()
            }
        }
    }
}
