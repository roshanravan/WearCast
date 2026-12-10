package com.wearcast.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WardrobePhotoTest {
    @Test
    fun normalizesPixelsAndRemovesSourceMetadata() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File.createTempFile("wearcast-photo-test-", ".jpg", context.cacheDir)
        try {
            val pixels = IntArray(48 * 32) { index -> if (index % 48 < 24) Color.RED else Color.BLUE }
            val bitmap = Bitmap.createBitmap(pixels, 48, 32, Bitmap.Config.ARGB_8888)
            try {
                source.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)) }
            } finally {
                bitmap.recycle()
            }
            ExifInterface(source.path).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                setAttribute(ExifInterface.TAG_ARTIST, "Synthetic garment fixture")
                saveAttributes()
            }

            val result = normalizedWardrobePhoto(context, Uri.fromFile(source))
            val rendered = requireNotNull(BitmapFactory.decodeByteArray(result, 0, result.size))
            try {
                assertEquals(32, rendered.width)
                assertEquals(48, rendered.height)
                val top = rendered.getPixel(16, 8)
                val bottom = rendered.getPixel(16, 39)
                assertTrue(Color.red(top) > Color.blue(top))
                assertTrue(Color.blue(bottom) > Color.red(bottom))
            } finally {
                rendered.recycle()
            }
            result.inputStream().use {
                val metadata = ExifInterface(it)
                assertNull(metadata.getAttribute(ExifInterface.TAG_ARTIST))
                val orientation = metadata.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_UNDEFINED)
                assertTrue(orientation == ExifInterface.ORIENTATION_UNDEFINED ||
                    orientation == ExifInterface.ORIENTATION_NORMAL)
            }
        } finally {
            source.delete()
        }
    }
}
