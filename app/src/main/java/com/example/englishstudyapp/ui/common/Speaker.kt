package com.example.englishstudyapp.ui.common

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/** Câu yêu cầu đọc trước khi máy đọc sẵn sàng được giữ lại và đọc ngay khi xong khởi tạo. */
private class Voice {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: Pair<String, Float>? = null

    fun open(context: Context) {
        tts = TextToSpeech(context) { status ->
            if (status != TextToSpeech.SUCCESS) return@TextToSpeech
            tts?.language = Locale.US
            ready = true
            pending?.let { (text, rate) -> say(text, rate) }
            pending = null
        }
    }

    fun say(text: String, rate: Float) {
        if (!ready) { pending = text to rate; return }
        tts?.setSpeechRate(rate)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "engchunks")
    }

    fun close() {
        ready = false
        tts?.shutdown()
        tts = null
    }
}

/** Trả về hàm đọc tiếng Anh kèm tốc độ (1 = thường) bằng TextToSpeech của hệ thống; tự giải phóng khi rời màn hình. */
@Composable
fun rememberRateSpeaker(): (String, Float) -> Unit {
    val context = LocalContext.current
    val voice = remember { Voice() }
    DisposableEffect(Unit) {
        voice.open(context)
        onDispose { voice.close() }
    }
    return voice::say
}

/** Như [rememberRateSpeaker] ở tốc độ thường. */
@Composable
fun rememberSpeaker(): (String) -> Unit {
    val say = rememberRateSpeaker()
    return { say(it, 1f) }
}
