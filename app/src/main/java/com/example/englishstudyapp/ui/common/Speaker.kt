package com.example.englishstudyapp.ui.common

import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/** Trả về hàm đọc tiếng Anh bằng TextToSpeech của hệ thống; tự giải phóng khi rời màn hình. */
@Composable
fun rememberSpeaker(): (String) -> Unit {
    val context = LocalContext.current
    val engine = remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        var tts: TextToSpeech? = null
        tts = TextToSpeech(context) { status -> if (status == TextToSpeech.SUCCESS) tts?.language = Locale.US }
        engine.value = tts
        onDispose { tts.shutdown() }
    }
    return { text -> engine.value?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "engchunks") }
}
