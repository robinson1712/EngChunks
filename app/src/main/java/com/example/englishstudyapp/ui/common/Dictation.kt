package com.example.englishstudyapp.ui.common

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

class Dictation(val listening: Boolean, val start: () -> Unit, val stop: () -> Unit)

/** Nói thành chữ tiếng Anh bằng bộ nhận dạng của máy; trả null khi máy không hỗ trợ. */
@Composable
fun rememberDictation(onText: (String) -> Unit, onMessage: (String?) -> Unit): Dictation? {
    val context = LocalContext.current
    val recognizer = remember { if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null }
    var listening by remember { mutableStateOf(false) }
    val text by rememberUpdatedState(onText)
    val message by rememberUpdatedState(onMessage)
    DisposableEffect(Unit) { onDispose { recognizer?.destroy() } }

    fun listen() {
        val rec = recognizer ?: return
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                listening = false
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { text(it) }
            }
            override fun onError(error: Int) { listening = false; message("Không nhận dạng được giọng nói, hãy thử lại hoặc gõ câu trả lời.") }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        message(null)
        listening = true
        rec.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US"),
        )
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) listen() else message("Cần cấp quyền micro. Bạn có thể bật trong Cài đặt của máy.")
    }
    if (recognizer == null) return null
    return Dictation(
        listening,
        start = {
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) listen()
            else permission.launch(Manifest.permission.RECORD_AUDIO)
        },
        stop = { recognizer.stopListening() },
    )
}
