package com.wearcast.app

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

private const val ENGLISH_MODEL_BYTES = 4_113_088L
private val ocrMonitor = Any()

internal fun readWardrobeImageText(context: Context, bitmap: Bitmap): String = synchronized(ocrMonitor) {
    val modelRoot = File(context.noBackupFilesDir, "wardrobe-ocr-4.1.0")
    val tessdata = File(modelRoot, "tessdata")
    check(tessdata.isDirectory || tessdata.mkdirs()) { "Could not set up offline text recognition." }
    val model = File(tessdata, "eng.traineddata")
    if (model.length() != ENGLISH_MODEL_BYTES) {
        val temporary = File.createTempFile("eng-", ".tmp", tessdata)
        try {
            context.assets.open("ocr/eng.traineddata").use { input ->
                temporary.outputStream().use { output -> input.copyTo(output) }
            }
            check(temporary.length() == ENGLISH_MODEL_BYTES && temporary.renameTo(model))
        } finally {
            temporary.delete()
        }
    }
    val reader = TessBaseAPI()
    try {
        check(reader.init(modelRoot.absolutePath, "eng")) { "Offline text recognition could not start." }
        reader.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
        reader.setImage(bitmap)
        reader.getUTF8Text().orEmpty().trim().take(6000)
    } finally {
        reader.recycle()
    }
}
