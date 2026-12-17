package com.example.englishstudyapp.ui.speaking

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
import com.example.englishstudyapp.ui.components.GradientHeader
import java.io.File

/** Luyện nói: xin quyền micro, ghi âm câu trả lời, nghe lại. */
@Composable
fun SpeakingScreen(question: Question, chunks: List<Chunk>, onBack: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val file = remember { File(context.cacheDir, "answer.m4a") }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var hasRecording by remember { mutableStateOf(file.exists()) }
    var message by remember { mutableStateOf<String?>(null) }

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
        GradientHeader("Luyện nói", "Trả lời 2–4 câu, cố dùng các cụm đã chọn", onBack = onBack)
        Column(Modifier.weight(1f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(question.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Cụm gợi ý: " + chunks.joinToString(", ") { it.text }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val recording = recorder != null
            Button(
                onClick = {
                    if (recording) stopRecording()
                    else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) startRecording()
                    else permission.launch(Manifest.permission.RECORD_AUDIO)
                },
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
            ) { Text(if (recording) "⏹ Dừng ghi" else "🎙 Bắt đầu ghi âm", Modifier.padding(vertical = 6.dp)) }
            OutlinedButton(onClick = ::play, enabled = hasRecording && !recording, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text("▶ Nghe lại", Modifier.padding(vertical = 6.dp))
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp)) {
            Button(onClick = onDone, enabled = hasRecording && recorder == null, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Xong", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
