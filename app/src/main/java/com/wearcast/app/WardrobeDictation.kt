package com.wearcast.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

private enum class DictationLanguage(val label: String, val tag: String?) {
    DEVICE("Device default", null),
    ENGLISH("English", "en"),
    FRENCH("Français", "fr"),
    SPANISH("Español", "es")
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun WardrobeDictation(onTranscript: (String) -> Unit) {
    val context = LocalContext.current
    val available = remember(context) {
        Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    }
    var speech by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var message by remember { mutableStateOf("") }
    var language by rememberSaveable { mutableStateOf(DictationLanguage.DEVICE) }
    DisposableEffect(Unit) {
        onDispose { speech?.destroy(); speech = null }
    }
    fun start() {
        if (!available || speech != null || Build.VERSION.SDK_INT < 31) return
        try {
            val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            speech = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (speech === recognizer) message = "Listening…"
                }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    if (speech === recognizer) message = "Transcribing…"
                }
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onError(error: Int) {
                    if (speech !== recognizer) return
                    speech = null
                    recognizer.destroy()
                    message = when (error) {
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                            "This device has no offline speech model for this language. You can type instead."
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "No words were recognized. Try again or type the description."
                        else -> "Offline dictation couldn't finish. Try again or type the description."
                    }
                }
                override fun onResults(results: Bundle?) {
                    if (speech !== recognizer) return
                    speech = null
                    recognizer.destroy()
                    val transcript = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { it.isNotBlank() }
                    message = if (transcript == null) "No words were recognized." else "Review the transcript before continuing."
                    if (transcript != null) onTranscript(transcript)
                }
            })
            val deviceLocale = context.resources.configuration.locales[0] ?: Locale.getDefault()
            val languageTag = language.tag?.takeUnless { it == deviceLocale.language } ?: deviceLocale.toLanguageTag()
            message = "Starting offline dictation…"
            recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true))
        } catch (_: Exception) {
            speech?.destroy()
            speech = null
            message = "Offline dictation is unavailable. You can type instead."
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) start() else message = "Microphone permission was declined. You can type instead."
    }
    if (available) {
        Text("Speech language")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DictationLanguage.entries.forEach { option ->
                FilterChip(language == option, { language = option; message = "" },
                    { Text(option.label) }, enabled = speech == null)
            }
        }
    }
    if (available) TextButton(onClick = {
        if (speech != null) {
            val recognizer = speech
            speech = null
            recognizer?.cancel()
            recognizer?.destroy()
            message = "Dictation canceled."
        } else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    }) { Text(if (speech == null) "Dictate offline" else "Cancel dictation") }
    else Text("Offline dictation requires Android 12 or later and an installed on-device speech service.")
    if (message.isNotBlank()) Text(message)
}
