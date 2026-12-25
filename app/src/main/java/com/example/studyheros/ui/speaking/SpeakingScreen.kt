package com.example.studyheros.ui.speaking

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.ChunkMatcher
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.SessionRules
import com.example.studyheros.domain.SpeechGrade
import com.example.studyheros.domain.SpeechScore
import com.example.studyheros.domain.SpeechScorer
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SkipButton
import com.example.studyheros.ui.components.TileShape
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500

/** Kết quả luyện nói: lời đọc từng câu mẫu, câu tự trả lời và người học có tự xác nhận đã trả lời đủ hay không. */
data class SpeakingResult(val readings: List<String>, val answer: String, val selfConfirmed: Boolean)

/** Nhận dạng giọng nói tiếng Anh (Android SpeechRecognizer); mỗi lần gọi [listen] nghe một lượt. */
private class Listener(context: android.content.Context, private val onListening: (Boolean) -> Unit, private val onError: (String) -> Unit) {
    val available = SpeechRecognizer.isRecognitionAvailable(context)
    private val recognizer = if (available) SpeechRecognizer.createSpeechRecognizer(context) else null

    fun listen(onText: (String) -> Unit) {
        val rec = recognizer ?: return
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                onListening(false)
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (text == null) onError("Không nghe rõ, hãy thử lại.") else onText(text)
            }
            override fun onError(error: Int) { onListening(false); onError("Không nhận dạng được giọng nói, hãy thử lại hoặc gõ câu trả lời.") }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onListening(true)
        rec.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US"),
        )
    }

    fun destroy() = recognizer?.destroy()
}

/**
 * Luyện nói hai phần.
 * 1. Đọc mẫu: mỗi cụm đã chọn có 1 câu ví dụ, đọc lần lượt; mỗi câu nhận dạng thành chữ và chấm theo số chữ sai.
 * 2. Tự trả lời câu hỏi bằng lời của mình (nói hoặc gõ): cần ≥ [SessionRules.MIN_WORDS] từ và dùng ≥ 1 cụm đã chọn;
 *    chưa đủ thì được nhắc nói thêm, hoặc tự xác nhận đã trả lời xong.
 * Cả hai phần đều ghi âm được để nghe lại. Tiến độ (câu đang đọc, lời đã nói, câu trả lời đang soạn) lưu qua [onProgress].
 */
@Composable
fun SpeakingScreen(
    question: Question,
    chunks: List<Chunk>,
    onBack: () -> Unit,
    onDone: (SpeakingResult) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    progress: GameProgress = GameProgress(),
    onProgress: ((GameProgress) -> Unit)? = null,
) {
    val context = LocalContext.current
    // index = chunks.size nghĩa là đã đọc xong, đang ở phần tự trả lời
    val start = remember { progress.spoken.take(chunks.size) }
    var index by remember { mutableIntStateOf(start.size) }
    val spoken = remember { mutableStateListOf<String>().apply { addAll(start) } }
    val answering = index >= chunks.size
    var message by remember { mutableStateOf<String?>(null) }
    var transcript by remember { mutableStateOf(if (answering) "" else progress.draft) }
    var answer by remember { mutableStateOf(if (answering) progress.draft else "") }
    var score by remember { mutableStateOf<SpeechScore?>(null) }
    var listening by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf<String?>(null) }
    val listener = remember { Listener(context, { listening = it }, { message = it }) }
    val recorder = remember { AnswerRecorder(context) }
    // rời màn (xong bài, bỏ qua, quay lại) thì xoá bản ghi; app bị tắt giữa chừng thì bản ghi còn để nghe tiếp
    DisposableEffect(Unit) { onDispose { listener.destroy(); recorder.clear() } }
    LaunchedEffect(index, transcript, answer) {
        onProgress?.invoke(GameProgress(index = index, spoken = spoken.toList(), draft = if (answering) answer else transcript))
    }

    // việc cần micro: xin quyền trước, được cấp thì làm luôn
    var pendingMic by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) pendingMic?.invoke() else message = "Cần cấp quyền micro để ghi âm. Bạn có thể bật trong Cài đặt của máy."
        pendingMic = null
    }
    fun withMic(action: () -> Unit) {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) action()
        else { pendingMic = action; permission.launch(Manifest.permission.RECORD_AUDIO) }
    }

    fun listenReading() = withMic {
        message = null; score = null
        listener.listen { text ->
            transcript = text.replaceFirstChar(Char::uppercase) + "."
            score = SpeechScorer.score(chunks[index].example, text)
        }
    }

    // nói nhiều lượt thì nối tiếp vào câu trả lời
    fun listenAnswer() = withMic {
        message = null
        listener.listen { text -> answer = SessionRules.appendSpoken(answer, text) }
    }

    fun nextReading() {
        spoken += transcript
        recorder.clear()
        index++; transcript = ""; score = null; message = null
    }

    fun submit(confirmed: Boolean) {
        val hint = SessionRules.retryHint(answer, chunks)
        if (!confirmed && hint != null) { retry = hint; return }
        onDone(SpeakingResult(spoken.toList(), answer.trim(), confirmed && hint != null))
    }

    val subtitle = if (answering) "Phần 2 · tự trả lời câu hỏi" else "Phần 1 · câu ${index + 1}/${chunks.size} · đọc to câu bên dưới"
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Luyện nói", subtitle, onBack = onBack)
        AppProgress(index / (chunks.size + 1f), Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (!answering) {
                val chunk = chunks[index]
                AppCard {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Pill(chunk.text, MaterialTheme.colorScheme.primary)
                        Text(chunk.example, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (chunk.exampleVi.isNotBlank()) Text(chunk.exampleVi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                MicButton(listener.available, listening, "Chạm để đọc", ::listenReading)
                OutlinedTextField(
                    transcript, { transcript = it; score = null }, label = { Text("Câu bạn đã đọc") }, modifier = Modifier.fillMaxWidth(), minLines = 3,
                    shape = TileShape, visualTransformation = redWords(score?.wrongRanges.orEmpty(), MaterialTheme.colorScheme.error),
                    colors = fieldColors(),
                )
                score?.let { ScoreCard(it) }
            } else {
                AnswerPanel(question, chunks, answer)
                MicButton(listener.available, listening, "Chạm để nói câu trả lời", ::listenAnswer)
                OutlinedTextField(
                    answer, { answer = it }, label = { Text("Câu trả lời của bạn") }, modifier = Modifier.fillMaxWidth(), minLines = 4,
                    shape = TileShape, colors = fieldColors(),
                    supportingText = { Text("${ChunkMatcher.wordCount(answer)}/${SessionRules.MIN_WORDS} từ · có thể nói nhiều lần hoặc gõ thêm") },
                )
            }
            key(index) { RecorderBar(recorder, ::withMic, enabled = !listening, onError = { message = it }) }
            message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        }
        BottomActions {
            if (!answering) PrimaryButton(if (index == chunks.lastIndex) "Sang phần tự trả lời" else "Câu tiếp theo", ::nextReading, enabled = transcript.isNotBlank() && !listening)
            else PrimaryButton("Nộp câu trả lời", { submit(false) }, enabled = answer.isNotBlank() && !listening)
            SkipButton(onSkip)
        }
    }

    retry?.let { hint ->
        AlertDialog(
            onDismissRequest = { retry = null },
            title = { Text("Chưa đủ điều kiện") },
            text = { Text("$hint\n\nBạn có thể nói thêm, hoặc tự xác nhận nếu đã trả lời xong theo ý mình.") },
            confirmButton = { TextButton({ retry = null }) { Text("Nói thêm") } },
            dismissButton = { TextButton({ retry = null; submit(true) }) { Text("Mình đã trả lời xong") } },
        )
    }
}

/** Câu hỏi, gợi ý ý trả lời, các cụm cần dùng (tô xanh khi đã dùng) và câu trả lời mẫu (bấm để xem). */
@Composable
private fun AnswerPanel(question: Question, chunks: List<Chunk>, answer: String) {
    val used = ChunkMatcher.usedChunks(answer, chunks).map { it.id }.toSet()
    var showSample by remember { mutableStateOf(false) }
    AppCard {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(question.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                question.hint.ifBlank { "Trả lời 2–4 câu bằng lời của bạn, dùng ít nhất 1 cụm đã chọn." },
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Cụm nên dùng (${used.size}/${chunks.size} đã dùng)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chunks.forEach { c -> Pill((if (c.id in used) "✓ " else "") + c.text, if (c.id in used) Teal500 else MaterialTheme.colorScheme.primary) }
            }
            if (question.sampleAnswer.isNotBlank()) {
                TextButton({ showSample = !showSample }) { Text(if (showSample) "Ẩn câu trả lời mẫu" else "Xem câu trả lời mẫu") }
                if (showSample) Text(question.sampleAnswer, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun MicButton(available: Boolean, listening: Boolean, label: String, onClick: () -> Unit) {
    if (!available) {
        Text("Máy không hỗ trợ nhận dạng giọng nói, hãy gõ vào ô bên dưới.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val primary = MaterialTheme.colorScheme.primary
        FilledIconButton(
            onClick = onClick, enabled = !listening,
            modifier = Modifier.size(84.dp).semantics { contentDescription = "Bắt đầu nhận dạng giọng nói" },
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = primary, disabledContainerColor = primary.copy(alpha = 0.45f)),
        ) { Text("🎙", style = MaterialTheme.typography.headlineMedium) }
        Text(
            if (listening) "Đang nghe…" else label, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge,
            color = if (listening) primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Ghi âm giọng mình rồi nghe lại để tự sửa phát âm. */
@Composable
private fun RecorderBar(recorder: AnswerRecorder, withMic: (() -> Unit) -> Unit, enabled: Boolean, onError: (String) -> Unit) {
    var recording by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var has by remember { mutableStateOf(recorder.hasRecording) }
    AppCard {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (recording) "⏺ Đang ghi âm…" else if (has) "Đã có bản ghi" else "Ghi âm để nghe lại", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (recording) FilledTonalButton({ has = recorder.stop(); recording = false; if (!has) onError("Bản ghi quá ngắn, hãy ghi lại.") }) { Text("⏹ Dừng") }
            else OutlinedButton(enabled = enabled && !playing, onClick = {
                withMic { if (recorder.start()) { recording = true; has = false } else onError("Không ghi âm được, micro có thể đang bận.") }
            }) { Text("⏺ Ghi") }
            if (has && !recording) {
                if (playing) FilledTonalButton({ recorder.stopPlaying(); playing = false }) { Text("⏸ Dừng") }
                else FilledTonalButton({ playing = recorder.play { playing = false } }) { Text("▶ Nghe lại") }
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
)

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
