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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.SpeechGrade
import com.example.studyheros.domain.SpeechScore
import com.example.studyheros.domain.SpeechScorer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.TileShape
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import com.example.studyheros.ui.components.SkipButton

/**
 * Luyện nói: mỗi cụm đã chọn có 1 câu (câu ví dụ của cụm), đọc lần lượt từng câu.
 * Mỗi câu ghi âm, chuyển thành chữ và chấm theo số chữ sai; xong câu cuối thì trả về lời nói của từng câu.
 */
@Composable
fun SpeakingScreen(
    chunks: List<Chunk>,
    onBack: () -> Unit,
    onDone: (transcripts: List<String>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    /** Tiến độ đã lưu (câu thứ mấy, lời đã nói, chữ đang gõ) để mở lại đúng câu; [onProgress] nhận tiến độ mới. */
    progress: GameProgress = GameProgress(),
    onProgress: ((GameProgress) -> Unit)? = null,
) {
    val context = LocalContext.current
    val start = remember { progress.spoken.take(chunks.lastIndex).let { it to it.size } }
    var index by remember { mutableIntStateOf(start.second) }
    val spoken = remember { mutableStateListOf<String>().apply { addAll(start.first) } }
    val chunk = chunks[index]
    val isLast = index == chunks.lastIndex
    var message by remember { mutableStateOf<String?>(null) }
    var transcript by remember { mutableStateOf(progress.draft) }
    LaunchedEffect(index, transcript) { onProgress?.invoke(GameProgress(index = index, spoken = spoken.toList(), draft = transcript)) }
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
        GradientHeader("Luyện nói", "Câu ${index + 1}/${chunks.size} · đọc to câu bên dưới", onBack = onBack)
        AppProgress(index / chunks.size.toFloat(), Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppCard {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill(chunk.text, MaterialTheme.colorScheme.primary)
                    Text(chunk.example, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    if (chunk.exampleVi.isNotBlank()) Text(chunk.exampleVi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (sttAvailable) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                val primary = MaterialTheme.colorScheme.primary
                FilledIconButton(
                    onClick = {
                        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) listen()
                        else permission.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    enabled = !listening,
                    modifier = Modifier.size(84.dp).semantics { contentDescription = "Bắt đầu ghi âm" },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = primary, disabledContainerColor = primary.copy(alpha = 0.45f)),
                ) { Text("🎙", style = MaterialTheme.typography.headlineMedium) }
                Text(
                    if (listening) "Đang nghe…" else "Chạm để ghi âm",
                    Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge,
                    color = if (listening) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else Text("Máy không hỗ trợ nhận dạng giọng nói, hãy gõ câu trả lời bên dưới.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                transcript, { transcript = it; score = null }, label = { Text("Câu bạn đã nói") }, modifier = Modifier.fillMaxWidth(), minLines = 3,
                shape = TileShape, visualTransformation = redWords(score?.wrongRanges.orEmpty(), MaterialTheme.colorScheme.error),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
            score?.let { ScoreCard(it) }
            message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        }
        BottomActions {
            PrimaryButton(if (isLast) "Xong" else "Câu tiếp theo", ::next, enabled = transcript.isNotBlank() && !listening)
            SkipButton(onSkip)
        }
    }
}

@Composable
private fun ScoreCard(s: SpeechScore) {
    val color = when (s.grade) {
        SpeechGrade.EXCELLENT, SpeechGrade.GOOD -> Teal500
        SpeechGrade.FAIR, SpeechGrade.PASS -> Amber500
        SpeechGrade.FAIL -> Rose500
    }
    AppCard(border = BorderStroke(1.dp, color.copy(alpha = 0.5f)), container = color.copy(alpha = 0.08f)) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.grade.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
                Text("${s.percent}% từ nói đúng", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${s.percent}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = color)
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
