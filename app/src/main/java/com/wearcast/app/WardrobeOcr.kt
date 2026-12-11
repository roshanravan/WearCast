package com.wearcast.app

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

internal enum class WardrobeOcrLanguage(val label: String, val code: String, val modelBytes: Long) {
    ENGLISH("English", "eng", 4_113_088),
    FRENCH("Français", "fra", 1_130_365),
    SPANISH("Español", "spa", 2_294_433)
}

private val ocrMonitor = Any()

internal fun readWardrobeImageText(
    context: Context,
    bitmap: Bitmap,
    language: WardrobeOcrLanguage = WardrobeOcrLanguage.ENGLISH
): String = synchronized(ocrMonitor) {
    val modelRoot = File(context.noBackupFilesDir, "wardrobe-ocr-4.1.0")
    val tessdata = File(modelRoot, "tessdata")
    check(tessdata.isDirectory || tessdata.mkdirs()) { "Could not set up offline text recognition." }
    val model = File(tessdata, "${language.code}.traineddata")
    if (model.length() != language.modelBytes) {
        val temporary = File.createTempFile("${language.code}-", ".tmp", tessdata)
        try {
            context.assets.open("ocr/${model.name}").use { input ->
                temporary.outputStream().use { output -> input.copyTo(output) }
            }
            check(temporary.length() == language.modelBytes && temporary.renameTo(model))
        } finally {
            temporary.delete()
        }
    }
    val reader = TessBaseAPI()
    try {
        check(reader.init(modelRoot.absolutePath, language.code)) { "Offline text recognition could not start." }
        reader.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
        reader.setImage(bitmap)
        reader.getUTF8Text().orEmpty().trim().take(6000)
    } finally {
        reader.recycle()
    }
}
