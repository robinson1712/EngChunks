package com.example.studyheros.ui.speaking

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.Chunk
import com.example.studyheros.domain.SpeechGrade
import com.example.studyheros.domain.SpeechScore
import com.example.studyheros.domain.SpeechScorer
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.SkipButton

/**
 * Luyện nói: mỗi cụm đã chọn có 1 câu (câu ví dụ của cụm), đọc lần lượt từng câu.
 * Mỗi câu ghi âm, chuyển thành chữ và chấm theo số chữ sai; xong câu cuối thì trả về lời nói của từng câu.
 */
@Composable
fun SpeakingScreen(chunks: List<Chunk>, onBack: () -> Unit, onDone: (transcripts: List<String>) -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var index by remember { mutableIntStateOf(0) }
    val spoken = remember { mutableStateListOf<String>() }
    val chunk = chunks[index]
    val isLast = index == chunks.lastIndex
    var message by remember { mutableStateOf<String?>(null) }
    var transcript by remember { mutableStateOf("") }
    var score by remember { mutableStateOf<SpeechScore?>(null) }
    var listening by remember { mutableStateOf(false) }
    val sttAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    val recognizer = remember { if (sttAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null }

    fun listen() {
        val rec = recognizer ?: return
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                listening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (text == null) { message = "Không nghe rõ, hãy thử lại."; return }
                transcript = text.replaceFirstChar(Char::uppercase) + "."
                score = SpeechScorer.score(chunks[index].example, text)
            }
            override fun onError(error: Int) { listening = false; message = "Không nhận dạng được giọng nói, hãy thử lại hoặc gõ câu trả lời." }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        message = null; score = null; listening = true
        rec.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US"))
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) listen() else message = "Cần cấp quyền micro để ghi âm. Bạn có thể bật trong Cài đặt của máy."
    }
    DisposableEffect(Unit) { onDispose { recognizer?.destroy() } }

    fun next() {
        spoken += transcript
        if (isLast) { onDone(spoken.toList()); return }
        index++; transcript = ""; score = null; message = null
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Luyện nói", "Câu ${index + 1}/${chunks.size} · Đọc to câu bên dưới, app sẽ chấm số chữ đúng", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Câu ${index + 1}/${chunks.size}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    Text(chunk.example, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    if (chunk.exampleVi.isNotBlank()) Text(chunk.exampleVi, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Cụm: ${chunk.text}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (sttAvailable) Button(
                onClick = {
                    if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) listen()
                    else permission.launch(Manifest.permission.RECORD_AUDIO)
                },
                enabled = !listening, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
            ) { Text(if (listening) "Đang nghe…" else "🎙 Bắt đầu ghi âm", Modifier.padding(vertical = 6.dp)) }
            else Text("Máy không hỗ trợ nhận dạng giọng nói, hãy gõ câu trả lời bên dưới.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(transcript, { transcript = it; score = null }, label = { Text("Kết quả") }, modifier = Modifier.fillMaxWidth(), minLines = 3,
                visualTransformation = redWords(score?.wrongRanges.orEmpty(), MaterialTheme.colorScheme.error))
            score?.let { ScoreCard(it) }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp)) {
            Button(onClick = ::next, enabled = transcript.isNotBlank() && !listening, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text(if (isLast) "Xong" else "Câu tiếp theo", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold)
            }
            SkipButton(onSkip, Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun ScoreCard(s: SpeechScore) {
    val color = when (s.grade) {
        SpeechGrade.EXCELLENT, SpeechGrade.GOOD -> MaterialTheme.colorScheme.primary
        SpeechGrade.FAIR, SpeechGrade.PASS -> MaterialTheme.colorScheme.tertiary
        SpeechGrade.FAIL -> MaterialTheme.colorScheme.error
    }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${s.grade.label} · ${s.percent} điểm (${s.percent}% từ đúng)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = color)
        }
    }
}

/** Tô đỏ các chữ nói sai; không đổi độ dài văn bản nên con trỏ vẫn đúng. */
private fun redWords(ranges: List<IntRange>, color: androidx.compose.ui.graphics.Color) = androidx.compose.ui.text.input.VisualTransformation { text ->
    val styled = androidx.compose.ui.text.buildAnnotatedString {
        append(text.text)
        ranges.filter { it.last < text.length }.forEach {
            addStyle(androidx.compose.ui.text.SpanStyle(color = color, fontWeight = FontWeight.Bold), it.first, it.last + 1)
        }
    }
    androidx.compose.ui.text.input.TransformedText(styled, androidx.compose.ui.text.input.OffsetMapping.Identity)
}
