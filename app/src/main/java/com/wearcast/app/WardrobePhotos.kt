package com.wearcast.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File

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
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
    val image = requireNotNull(context.contentResolver.openInputStream(uri)).use {
        requireNotNull(BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }))
    }
    return try {
        val output = ByteArrayOutputStream()
        // A new raster JPEG excludes source EXIF metadata and location information.
        check(image.compress(Bitmap.CompressFormat.JPEG, 80, output))
        require(output.size() in 1..1_000_000)
        output.toByteArray()
    } finally {
        image.recycle()
    }
}
