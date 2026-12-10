package com.wearcast.app

import android.graphics.Bitmap
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer

internal fun scanWardrobeIdentifier(image: Bitmap): String? {
    val pixels = IntArray(image.width * image.height)
    image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
    val luminance = RGBLuminanceSource(image.width, image.height, pixels)
    val result = try {
        MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(luminance)),
            mapOf(DecodeHintType.TRY_HARDER to true, DecodeHintType.ALSO_INVERTED to true))
    } catch (_: NotFoundException) {
        return null
    }
    return result.text.trim().takeIf { it.isNotBlank() && it.length <= 500 && it.none(Char::isISOControl) }
}
