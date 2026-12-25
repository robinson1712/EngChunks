package com.example.studyheros.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.CardStore
import com.example.studyheros.data.ProgressStore
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.RecallButtons
import com.example.studyheros.ui.components.ScreenPadding
import java.time.LocalDate

/** Ôn hôm nay: lần lượt các thẻ đến hạn, tự chấm nhớ/chưa nhớ rồi cập nhật lịch ôn. */
@Composable
fun ReviewScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { CardStore(context) }
    val today = remember { LocalDate.now(XpStreak.VN) }
    val queue = remember { Notebook.due(store.all(), today) }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Ôn hôm nay", if (queue.isEmpty()) "Không có thẻ cần ôn" else "Thẻ ${minOf(index + 1, queue.size)}/${queue.size}", onBack = onBack)
        Column(Modifier.weight(1f).padding(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            when {
                queue.isEmpty() -> EmptyState("🌤", "Hôm nay không có thẻ nào đến hạn", "Học thêm một bài mới hoặc quay lại vào ngày mai nhé!")
                index >= queue.size -> EmptyState("🎉", "Xong ${queue.size} thẻ", "+${XpStreak.reviewXp(queue.size)} XP · lịch ôn đã được cập nhật")
                else -> {
                    AppProgress(index / queue.size.toFloat())
                    AppCard(Modifier.heightIn(min = 240.dp)) {
                        Column(
                            Modifier.fillMaxWidth().heightIn(min = 240.dp).padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        ) {
                            Text(queue[index].text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text(
                                if (revealed) queue[index].meaning else "Bạn còn nhớ nghĩa của cụm này không?",
                                style = if (revealed) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                                color = if (revealed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (revealed) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
        BottomActions {
            if (index < queue.size) {
                if (!revealed) PrimaryButton("Hiện nghĩa", { revealed = true })
                else RecallButtons({ ok ->
                    val c = queue[index]
                    store.upsert(c.copy(schedule = SpacedRepetition.review(c.schedule, ok, today)))
                    ProgressStore(context).record(XpStreak.reviewXp(1), today)
                    index++; revealed = false
                })
            } else PrimaryButton("Về trang chủ", onBack)
        }
    }
}
