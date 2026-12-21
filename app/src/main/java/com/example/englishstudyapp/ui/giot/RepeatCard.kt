package com.example.englishstudyapp.ui.giot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.domain.ChunkMatcher
import com.example.englishstudyapp.domain.RepeatCheck
import com.example.englishstudyapp.domain.RepeatResult
import com.example.englishstudyapp.ui.common.rememberDictation
import com.example.englishstudyapp.ui.common.rememberRateSpeaker

/** Nghe một câu rồi nhắc lại: từ nói được tô xanh, từ còn thiếu mờ đi. Không nói được thì gõ. */
@Composable
fun RepeatCard(sentence: String, phrases: List<Chunk>, onResult: (RepeatResult) -> Unit = {}) {
    val speak = rememberRateSpeaker()
    var result by remember(sentence) { mutableStateOf<RepeatResult?>(null) }
    var typed by remember(sentence) { mutableStateOf("") }
    var message by remember(sentence) { mutableStateOf<String?>(null) }
    fun check(said: String) {
        val r = RepeatCheck.compare(sentence, said)
        result = r
        onResult(r)
    }
    val dictation = rememberDictation(onText = ::check, onMessage = { message = it })
    LaunchedEffect(sentence) { speak(sentence, 1f) }

    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(Modifier.fillMaxWidth()) {
            val checked = result
            Text(
                buildAnnotatedString {
                    if (checked != null) checked.words.forEachIndexed { i, word ->
                        if (i > 0) append(" ")
                        withStyle(SpanStyle(color = if (word.ok) scheme.secondary else scheme.outline)) { append(word.text) }
                    } else {
                        append(sentence)
                        phrases.mapNotNull { ChunkMatcher.span(sentence, it) }.forEach {
                            addStyle(SpanStyle(color = scheme.primary, background = scheme.primaryContainer), it.first, it.last + 1)
                        }
                    }
                },
                Modifier.padding(20.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { speak(sentence, 1f) }) { Text("🔊 Nghe lại") }
            TextButton(onClick = { speak(sentence, 0.7f) }) { Text("🐢 Chậm hơn") }
        }
        if (dictation != null) Button(
            onClick = if (dictation.listening) dictation.stop else dictation.start,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text(if (dictation.listening) "⏹ Chạm để dừng" else "🎙 Chạm để nhắc câu") }
        result?.let {
            Text(
                if (it.complete) "Bạn nhắc trọn câu!" else "Còn thiếu: ${it.missing}. Bạn thử lại nhé.",
                color = if (it.complete) scheme.secondary else scheme.onSurfaceVariant,
            )
        }
        message?.let { Text(it, color = scheme.error) }
        // Máy không nghe được thì vẫn luyện được bằng cách gõ lại câu.
        if (dictation == null || message != null) {
            OutlinedTextField(typed, { typed = it }, Modifier.fillMaxWidth(), label = { Text("Gõ lại câu bạn vừa nói") })
            TextButton(onClick = { check(typed) }, enabled = typed.isNotBlank()) { Text("Kiểm tra") }
        }
    }
}
