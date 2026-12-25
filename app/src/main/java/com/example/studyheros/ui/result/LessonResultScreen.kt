package com.example.studyheros.ui.result

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.ui.components.GradientHeader

private val LESSONS = listOf("Nối cụm với nghĩa", "Điền cụm còn thiếu", "Ghép câu", "Luyện nói")

/** Tổng kết điểm 4 bài của một lượt học. [scores] theo thứ tự [LESSONS]; null = bỏ qua. */
@Composable
fun LessonResultScreen(question: String, scores: List<Int?>, onHome: () -> Unit, onNextQuestion: () -> Unit, modifier: Modifier = Modifier) {
    val average = LessonScore.average(scores)
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Kết quả bài học", question)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Điểm trung bình", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$average", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.ExtraBold, color = scoreColor(average))
                    Text("/100", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            LESSONS.forEachIndexed { i, name ->
                val s = scores.getOrNull(i)
                val speaking = i == LESSONS.lastIndex
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text(
                            when {
                                s == null -> "Bỏ qua"
                                s == 0 && !speaking -> "Trượt · 0"
                                speaking -> "$s (${s}% từ đúng)"
                                else -> "$s"
                            },
                            fontWeight = FontWeight.Bold,
                            color = if (s == null) MaterialTheme.colorScheme.onSurfaceVariant else scoreColor(s),
                        )
                    }
                }
            }
            Text(
                "Bài chơi: đúng hết 100, sai 1 lần 87, 2 lần 73, 3 lần 50, sai 4 lần là trượt. Luyện nói: điểm là % từ nói đúng. Bài bỏ qua tính 0 điểm vào điểm trung bình.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onNextQuestion, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Text("Học câu khác", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(onHome, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Về trang chủ") }
        }
    }
}

@Composable
private fun scoreColor(score: Int) = when {
    score >= 73 -> MaterialTheme.colorScheme.primary
    score >= 50 -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.error
}
