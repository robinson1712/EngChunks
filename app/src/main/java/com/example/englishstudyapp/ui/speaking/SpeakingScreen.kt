package com.example.englishstudyapp.ui.speaking

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.englishstudyapp.domain.SpeakingHints
import android.Manifest
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.data.Question
import com.example.englishstudyapp.domain.ChunkMatcher
import com.example.englishstudyapp.domain.SessionRules
import com.example.englishstudyapp.ui.common.rememberDictation
import com.example.englishstudyapp.ui.components.GradientHeader
import java.io.File

/** Luyện nói: xin quyền micro, ghi âm câu trả lời, nghe lại. */
@Composable
fun SpeakingScreen(question: Question, chunks: List<Chunk>, onBack: () -> Unit, onDone: (transcript: String, selfConfirmed: Boolean) -> Unit, modifier: Modifier = Modifier, keywords: List<String> = emptyList()) {
    val context = LocalContext.current
    val file = remember { File(context.cacheDir, "answer.m4a") }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var hasRecording by remember { mutableStateOf(file.exists()) }
    var message by remember { mutableStateOf<String?>(null) }
    var transcript by remember { mutableStateOf("") }
    var needRetry by remember { mutableStateOf(false) }
    var hint by rememberSaveable { mutableIntStateOf(0) }
    val dictation = rememberDictation(
        onText = { transcript = (transcript.trim() + " " + it.replaceFirstChar(Char::uppercase) + ".").trim() },
        onMessage = { message = it },
    )

    fun stopRecording() {
        recorder?.let { runCatching { it.stop() }.onFailure { file.delete(); hasRecording = false }.onSuccess { hasRecording = true }; it.release() }
        recorder = null
    }

    fun startRecording() {
        player?.release(); player = null
        runCatching {
            recorder = MediaRecorder(context).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(file.absolutePath)
                prepare(); start()
            }
            message = null
        }.onFailure { recorder?.release(); recorder = null; message = "Không thể ghi âm trên thiết bị này." }
    }

    fun play() {
        player?.release()
        player = runCatching {
            MediaPlayer().apply { setDataSource(file.absolutePath); prepare(); setOnCompletionListener { player = null; it.release() }; start() }
        }.getOrElse { message = "Không phát lại được bản ghi."; null }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRecording() else message = "Cần cấp quyền micro để ghi âm. Bạn có thể bật trong Cài đặt của máy."
    }
    DisposableEffect(Unit) { onDispose { runCatching { recorder?.stop() }; recorder?.release(); player?.release() } }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Luyện nói", if (chunks.isEmpty()) "Trả lời 2–4 câu theo ý của bạn" else "Trả lời 2–4 câu, cố dùng các cụm đã chọn", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(question.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    // Chỉ nhắc từ khoá, không hiện cả câu, để người học tự nói.
                    if (keywords.isNotEmpty()) Text("Từ khoá của bạn: " + keywords.joinToString(" · "), color = MaterialTheme.colorScheme.primary)
                    if (chunks.isNotEmpty()) Text("Cụm gợi ý: " + chunks.joinToString(", ") { it.text }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { hint = minOf(hint + 1, SpeakingHints.FRAMES) }, enabled = hint < SpeakingHints.FRAMES) { Text("Gợi ý ($hint/${SpeakingHints.FRAMES})") }
                TextButton(onClick = { hint = SpeakingHints.PHRASES }) { Text("Cụm từ") }
                if (hint > 0) TextButton(onClick = { hint = 0 }) { Text("Ẩn") }
            }
            if (hint > 0) Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpeakingHints.lines(question, chunks.ifEmpty { com.example.englishstudyapp.data.ContentRepository.chunks(question).take(3) }, transcript, hint).forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                }
            }
            val recording = recorder != null
            Button(
                onClick = {
                    if (recording) stopRecording()
                    else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) startRecording()
                    else { permission.launch(Manifest.permission.RECORD_AUDIO) }
                },
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
            ) { Text(if (recording) "⏹ Dừng ghi" else "🎙 Bắt đầu ghi âm", Modifier.padding(vertical = 6.dp)) }
            OutlinedButton(onClick = ::play, enabled = hasRecording && !recording, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text("▶ Nghe lại", Modifier.padding(vertical = 6.dp))
            }
            if (dictation != null) OutlinedButton(
                onClick = dictation.start,
                enabled = !recording && !dictation.listening, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
            ) { Text(if (dictation.listening) "Đang nghe…" else "🗣 Nói để chuyển thành chữ", Modifier.padding(vertical = 6.dp)) }
            else Text("Máy không hỗ trợ nhận dạng giọng nói, hãy gõ câu trả lời bên dưới.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(transcript, { transcript = it }, label = { Text("Câu trả lời (2–4 câu)") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            Text("${ChunkMatcher.sentenceCount(transcript)} câu", color = if (ChunkMatcher.lengthOk(transcript)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            if (needRetry) {
                SessionRules.retryHint(transcript, chunks)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                OutlinedButton(onClick = { onDone(transcript, true) }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) { Text("Tôi đã nói đủ, tiếp tục") }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp)) {
            Button(onClick = { if (SessionRules.isComplete(transcript, chunks, false)) onDone(transcript, false) else needRetry = true }, enabled = ChunkMatcher.lengthOk(transcript) && recorder == null, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Xong", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
