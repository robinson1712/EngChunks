package com.example.studyheros.ui.speaking

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.GameProgress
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
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import androidx.compose.ui.graphics.compositeOver
import com.example.studyheros.R
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.FieldShape
import com.example.studyheros.ui.components.TonalButton
import com.example.studyheros.ui.components.appFieldColors
import com.example.studyheros.ui.theme.readableOn

/** Trạng thái nút micro: rảnh, đang thu giọng, đã thu xong và chờ kết quả nhận dạng. */
private enum class MicState { IDLE, LISTENING, PROCESSING }

/**
 * Nhận dạng giọng nói tiếng Anh (Android SpeechRecognizer); mỗi lần gọi [listen] nghe một lượt.
 * Từ Android 13, app tự thu micro vào [recording] rồi đưa luồng đó cho bộ nhận dạng nên lượt nói nào cũng nghe lại được.
 * Máy cũ hơn, hoặc bộ nhận dạng không đọc luồng app đưa, thì để bộ nhận dạng tự mở micro và không có bản ghi.
 */
private class Listener(context: android.content.Context, private val recording: RecordingViewModel, private val onError: (String) -> Unit) {
    val available = SpeechRecognizer.isRecognitionAvailable(context)
    var state by mutableStateOf(MicState.IDLE)
        private set
    private val recognizer = if (available) SpeechRecognizer.createSpeechRecognizer(context) else null
    private var shareMic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    private var spoke = false
    private var partial: String? = null
    // nghe từ luồng app đưa thì bộ nhận dạng không tự hết giờ khi im lặng
    private val handler = Handler(Looper.getMainLooper())
    private val silenceTimeout = Runnable { stop() }

    fun listen(onText: (String) -> Unit) {
        val rec = recognizer ?: return
        recording.clear()
        spoke = false; partial = null
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                if (state == MicState.IDLE) return // lượt này đã có kết quả hoặc lỗi
                val text = results.text() ?: partial // có máy trả chữ ở onPartialResults rồi gọi onResults rỗng
                if (text == null) fail("Không nghe rõ, hãy thử lại.") else { finish(); onText(text) }
            }
            override fun onError(error: Int) {
                if (state == MicState.IDLE) return
                if (recording.unread) shareMic = false
                fail("Không nhận dạng được giọng nói, hãy thử lại hoặc gõ câu bạn đọc.")
            }
            override fun onEndOfSpeech() = stopCapture()
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() { spoke = true; handler.removeCallbacks(silenceTimeout) }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) { partialResults.text()?.let { partial = it } }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
        if (shareMic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) recording.start()?.let { audio ->
            intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, audio)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, AnswerRecorder.SAMPLE_RATE)
            handler.postDelayed(silenceTimeout, SILENCE_TIMEOUT_MS)
        }
        state = MicState.LISTENING
        rec.startListening(intent)
    }

    /** Người học bấm dừng: chấm phần đã nói. */
    fun stop() {
        stopCapture()
        recognizer?.stopListening()
    }

    fun destroy() {
        recognizer?.destroy()
        finish()
    }

    private fun stopCapture() {
        if (state != MicState.LISTENING) return
        state = MicState.PROCESSING
        recording.stop()
    }

    private fun fail(message: String) {
        finish()
        if (!spoke) recording.clear() // không nói gì: không có gì để nghe lại
        onError(message)
    }

    private fun finish() {
        handler.removeCallbacks(silenceTimeout)
        state = MicState.IDLE
        recording.finish()
    }

    private fun Bundle?.text() = this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }

    private companion object { const val SILENCE_TIMEOUT_MS = 7_000L }
}

/*
 * MÀN: Luyện nói (đọc to từng câu mẫu, app nhận dạng và chấm)
 *
 * AI MỞ MÀN NÀY
 *  - Xong hoặc bỏ qua trò Ghép câu, hoặc mở lại lượt đang dở: AppRoot (Screen.Speak).
 *  - Trò cuối của "Ôn tập toàn diện": ReviewGameScreen (điểm nói không lưu, không vào lịch ôn).
 * Cụm và tiến độ đã lưu do AppRoot truyền vào. Tiến độ báo ra qua onProgress; đọc xong hoặc bỏ qua thì AppRoot gọi
 * LessonViewModel.finish -> SessionResultStore (session_results), ScheduleStore (vocab_progress), ProgressStore (progress, day_xp).
 * Bản ghi âm do RecordingViewModel giữ, chỉ là tệp tạm trên máy.
 *
 * THAO TÁC TRÊN MÀN            | CHẠY GÌ                           | KẾT QUẢ
 * Nút micro                    | askAndListen (xin quyền, listen)  | ghi âm và nhận dạng, hiện điểm
 * Nút micro khi đang nghe      | Listener.stop                     | dừng, chấm phần đã nói
 * "Nghe lại"                   | RecordingViewModel.play           | phát bản ghi
 * "Dừng"                       | RecordingViewModel.stopPlaying    | dừng phát
 * Ô "Câu bạn đã đọc"           | transcript = chữ gõ               | sửa hoặc gõ tay, bỏ điểm đang hiện
 * "Câu tiếp theo"              | next                              | giữ lời đã đọc, sang câu kế
 * "Xem kết quả" (câu cuối)     | next, onDone                      | chấm cả bài, sang Kết quả
 * "Bỏ qua"                     | onSkip                            | bỏ cả bài nói, sang Kết quả
 * Mũi tên quay lại             | onBack                            | về Ghép câu
 */

/**
 * Luyện nói: mỗi cụm đã chọn có 1 câu mẫu, đọc to lần lượt; mỗi câu nhận dạng thành chữ và chấm theo số chữ sai.
 * Bấm micro là ghi âm luôn lượt nói đó để nghe lại; nói lại thì thay bản ghi, sang câu khác thì xoá.
 * Tiến độ (câu đang đọc, lời đã nói) lưu qua [onProgress]; đọc hết thì trả lời đọc từng câu qua [onDone].
 */
@Composable
fun LessonSpeakingScreen(
    chunks: List<Chunk>,
    onBack: () -> Unit,
    onDone: (List<String>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    progress: GameProgress = GameProgress(),
    onProgress: ((GameProgress) -> Unit)? = null,
    recording: RecordingViewModel = viewModel(),
    /** Chữ đứng trước dòng phụ của đầu màn ("Bước 5/5"). */
    step: String? = null,
) {
    val context = LocalContext.current
    // lượt dở của bản cũ có thể đã đọc hết các câu (đang ở phần tự trả lời): mở lại ở câu cuối
    val start = remember { progress.spoken.take(chunks.size) }
    var index by remember { mutableIntStateOf(start.size.coerceAtMost(chunks.lastIndex)) }
    val spoken = remember { mutableStateListOf<String>().apply { addAll(start.take(index)) } }
    var message by remember { mutableStateOf<String?>(null) }
    var transcript by remember { mutableStateOf(start.getOrNull(index) ?: progress.draft) }
    // lời vừa nhận dạng của câu đang đọc: giữ khi xoay màn hình để chấm lại đúng điểm đó
    var heard by rememberSaveable { mutableStateOf<String?>(null) }
    val chunk = chunks[index]
    val score = remember(heard, index) { heard?.let { SpeechScorer.score(chunk.example, it) } }
    val listener = remember { Listener(context, recording) { message = it } }
    val listening = listener.state != MicState.IDLE
    DisposableEffect(Unit) { onDispose { listener.destroy() } }
    LaunchedEffect(index, transcript) {
        onProgress?.invoke(GameProgress(index = index, spoken = spoken.toList(), draft = transcript))
    }

    fun listen() {
        message = null; heard = null
        listener.listen { text ->
            transcript = text.replaceFirstChar(Char::uppercase) + "."
            heard = text
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) listen() else message = "Cần cấp quyền micro để luyện nói. Bạn có thể bật trong Cài đặt của máy."
    }
    fun askAndListen() {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) listen()
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun next() {
        if (index == chunks.lastIndex) { onDone(spoken + transcript); return }
        spoken += transcript
        recording.clear()
        index++; transcript = ""; heard = null; message = null
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader("Luyện nói", listOfNotNull(step, "Câu ${index + 1}/${chunks.size} · đọc to câu bên dưới").joinToString(" · "), onBack = onBack)
        AppProgress(index / chunks.size.toFloat(), Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppCard {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill(chunk.text, MaterialTheme.colorScheme.primary)
                    Text(chunk.example, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    if (chunk.exampleVi.isNotBlank()) Text(chunk.exampleVi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // [Nút micro, nút nghe lại] nằm trong MicButton
            MicButton(listener, recording, ::askAndListen)
            // [Ô "Câu bạn đã đọc"] gõ tay được; sửa chữ thì bỏ lời vừa nhận dạng nên điểm cũng ẩn
            AppCard { OutlinedTextField(
                transcript, { transcript = it; heard = null }, label = { Text("Câu bạn đã đọc") }, minLines = 3,
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
                shape = FieldShape, visualTransformation = redWords(score?.wrongRanges.orEmpty(), MaterialTheme.colorScheme.error),
                colors = appFieldColors(),
            ) }
            score?.let { ScoreCard(it) }
            message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        }
        BottomActions {
            // [Nút "Câu tiếp theo" hoặc "Xem kết quả"] -> next(); chỉ bấm được khi ô chữ có nội dung và micro đang rảnh
            PrimaryButton(if (index == chunks.lastIndex) "Xem kết quả" else "Câu tiếp theo", ::next, enabled = transcript.isNotBlank() && !listening)
            // [Nút "Bỏ qua"] -> onSkip; bỏ toàn bộ bài nói (kể cả câu đã đọc) và kết thúc lượt học
            SkipButton(onSkip)
        }
    }
}

/** Nút micro: chạm để nói (ghi âm luôn), chạm lần nữa để dừng; nói xong thì hiện nút nghe lại ngay bên dưới. */
@Composable
private fun MicButton(listener: Listener, recording: RecordingViewModel, onClick: () -> Unit) {
    if (!listener.available) {
        Text("Máy không hỗ trợ nhận dạng giọng nói, hãy gõ vào ô bên dưới.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val state = listener.state
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val primary = MaterialTheme.colorScheme.primary
        // [Nút micro] đang nghe (hình vuông) -> listener.stop; lúc rảnh (hình micro) -> askAndListen; khoá khi đang nhận dạng
        FilledIconButton(
            onClick = if (state == MicState.LISTENING) listener::stop else onClick, enabled = state != MicState.PROCESSING,
            modifier = Modifier.size(84.dp).semantics { contentDescription = if (state == MicState.LISTENING) "Dừng nói" else "Bắt đầu nói" },
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = if (state == MicState.LISTENING) Rose500 else primary, contentColor = Color.White,
                disabledContainerColor = primary.copy(alpha = 0.45f),
            ),
        ) { AppIcon(if (state == MicState.LISTENING) R.drawable.sym_stop else R.drawable.sym_mic, size = 36.dp) }
        Text(
            when (state) {
                MicState.LISTENING -> "Đang nghe… chạm để dừng"
                MicState.PROCESSING -> "Đang nhận dạng…"
                MicState.IDLE -> "Chạm để đọc"
            },
            Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge,
            color = if (state == MicState.IDLE) MaterialTheme.colorScheme.onSurfaceVariant else primary,
        )
        if (recording.has && state == MicState.IDLE) {
            // [Nút "Nghe lại" / "Dừng"] -> recording.play / stopPlaying; chỉ hiện khi có bản ghi và micro đang rảnh
            TonalButton(
                if (recording.playing) "Dừng" else "Nghe lại", if (recording.playing) R.drawable.sym_stop else R.drawable.sym_play_arrow,
                if (recording.playing) recording::stopPlaying else recording::play, Modifier.padding(top = 8.dp),
            )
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
    val ink = color.readableOn(color.copy(alpha = 0.08f).compositeOver(MaterialTheme.colorScheme.surface))
    AppCard(border = BorderStroke(1.dp, color.copy(alpha = 0.5f)), container = color.copy(alpha = 0.08f)) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.grade.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink)
                Text("${s.percent}% từ nói đúng", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${s.percent}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = ink)
        }
    }
}

/** Tô đỏ các chữ nói sai; không đổi độ dài văn bản nên con trỏ vẫn đúng. */
private fun redWords(ranges: List<IntRange>, color: Color) = androidx.compose.ui.text.input.VisualTransformation { text ->
    val styled = androidx.compose.ui.text.buildAnnotatedString {
        append(text.text)
        ranges.filter { it.last < text.length }.forEach {
            addStyle(androidx.compose.ui.text.SpanStyle(color = color, fontWeight = FontWeight.Bold), it.first, it.last + 1)
        }
    }
    androidx.compose.ui.text.input.TransformedText(styled, androidx.compose.ui.text.input.OffsetMapping.Identity)
}
