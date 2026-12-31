package com.example.studyheros.ui.result

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.IconBadge
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500

private val LESSONS = listOf("🔗" to "Nối cụm với nghĩa", "✏️" to "Điền cụm còn thiếu", "🧩" to "Ghép câu", "🎙" to "Luyện nói")

/*
 * MÀN: Kết quả bài học (điểm 4 bài và điểm trung bình)
 *
 * AI MỞ MÀN NÀY
 *  - Xong hoặc bỏ qua bài Luyện nói: AppRoot (Screen.Result), điểm lấy từ LessonViewModel.finish.
 * Màn chỉ hiển thị, không lưu gì: lượt học đã được lưu trước khi mở màn.
 *
 * THAO TÁC TRÊN MÀN                                | CHẠY GÌ          | KẾT QUẢ
 * "Học bài khác" (bài tự tạo ghi "Về bài học")     | onNextQuestion   | về Chọn bài học, hoặc danh sách từ của bài tự tạo
 * "Về trang chủ"                                   | onHome           | về Trang chủ
 */
/** Tổng kết điểm 4 bài của một lượt học. [scores] theo thứ tự [LESSONS]; null = bỏ qua. */
@Composable
fun LessonResultScreen(lesson: String, scores: List<Int?>, onHome: () -> Unit, onNextQuestion: () -> Unit, modifier: Modifier = Modifier, nextLabel: String = "Học bài khác") {
    val average = LessonScore.average(scores)
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Kết quả bài học", lesson)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScoreHero(average)
            LESSONS.forEachIndexed { i, (icon, name) ->
                val s = scores.getOrNull(i)
                val speaking = i == LESSONS.lastIndex
                val color = if (s == null) MaterialTheme.colorScheme.onSurfaceVariant else scoreColor(s)
                AppCard {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon, color, 40.dp)
                        Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    when {
                                        s == null -> "Bỏ qua"
                                        s == 0 && !speaking -> "Trượt"
                                        speaking -> "$s · ${s}% từ đúng"
                                        else -> "$s"
                                    },
                                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color,
                                )
                            }
                            AppProgress((s ?: 0) / 100f, color = color)
                        }
                    }
                }
            }
            Text(
                "Bài chơi: đúng hết 100, sai 1 lần 87, 2 lần 73, 3 lần 50, sai 4 lần là trượt. Luyện nói: điểm là % từ đọc đúng, tính trung bình các câu. Bài bỏ qua tính 0 điểm vào điểm trung bình.",
                Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BottomActions {
            // [Nút "Học bài khác" hoặc "Về bài học"] -> onNextQuestion
            PrimaryButton(nextLabel, onNextQuestion)
            // [Nút "Về trang chủ"] -> onHome
            SecondaryButton("Về trang chủ", onHome)
        }
    }
}

/** Thẻ màu chủ đạo, điểm trung bình lớn ở giữa kèm lời nhận xét. */
@Composable
private fun ScoreHero(average: Int) {
    val base = Appearance.palette.primary
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(lerp(base, Color.White, 0.08f), lerp(base, Color.Black, 0.3f))))
            .padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            when { average >= 87 -> "🏆"; average >= 73 -> "🎉"; average >= 50 -> "👍"; else -> "💪" },
            style = MaterialTheme.typography.displaySmall,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$average", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("/100", Modifier.padding(start = 4.dp, bottom = 12.dp), style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.8f))
        }
        Text(
            when { average >= 87 -> "Xuất sắc!"; average >= 73 -> "Làm tốt lắm!"; average >= 50 -> "Khá ổn, cố thêm chút nữa"; else -> "Luyện thêm lần nữa nhé" },
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White,
        )
        Text("Điểm trung bình 4 bài", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
    }
}

private fun scoreColor(score: Int) = when {
    score >= 73 -> Teal500
    score >= 50 -> Amber500
    else -> Rose500
}
