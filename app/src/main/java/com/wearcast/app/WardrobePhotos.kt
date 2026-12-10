package com.wearcast.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

internal fun newWardrobeCapture(context: Context): File {
    val directory = File(context.cacheDir, "wardrobe-capture")
    check(directory.isDirectory || directory.mkdirs())
    directory.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }
        ?.forEach { it.delete() }
    return File.createTempFile("capture-", ".jpg", directory)
}

internal fun normalizedWardrobePhoto(context: Context, uri: Uri): ByteArray {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    requireNotNull(context.contentResolver.openInputStream(uri)).use { BitmapFactory.decodeStream(it, null, bounds) }
    require(bounds.outWidth > 0 && bounds.outHeight > 0)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight).toLong() > 2048L * sample) sample *= 2
    val orientation = try {
        context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    } catch (_: IOException) {
        null
    }
    val image = requireNotNull(context.contentResolver.openInputStream(uri)).use {
        requireNotNull(BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }))
    }
    return try {
        val oriented = orientPhoto(image, orientation)
        try {
            val output = ByteArrayOutputStream()
            // Apply orientation to the pixels and strip the source EXIF, including location.
            check(oriented.compress(Bitmap.CompressFormat.JPEG, 80, output))
            require(output.size() in 1..1_000_000)
            output.toByteArray()
        } finally {
            if (oriented !== image) oriented.recycle()
        }
    } finally {
        image.recycle()
    }
}

private fun orientPhoto(image: Bitmap, orientation: Int?): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> matrix.setValues(floatArrayOf(0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f))
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> matrix.setValues(floatArrayOf(0f, -1f, 0f, -1f, 0f, 0f, 0f, 0f, 1f))
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
        else -> return image
    }
    return Bitmap.createBitmap(image, 0, 0, image.width, image.height, matrix, true)
}
