package com.example.studyheros.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.StudyCalendar
import java.time.LocalDate
import java.time.YearMonth
import com.example.studyheros.R

// 4 mức xanh: học càng nhiều XP trong ngày càng đậm
private val Levels = listOf(Color(0xFF9BE9A8), Color(0xFF40C463), Color(0xFF30A14E), Color(0xFF216E39))
private val WeekDays = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
private val Cell = 30.dp
private val Gap = 6.dp
private val CellShape = RoundedCornerShape(7.dp)

/*
 * LỊCH HỌC THEO THÁNG (một phần của màn Hồ sơ)
 *
 * AI DÙNG
 *  - ProfileScreen. Dữ liệu (ngày đã học kèm XP) do nơi gọi đưa vào; lịch không lưu gì.
 *
 * THAO TÁC           | CHẠY GÌ                        | KẾT QUẢ
 * Mũi tên trái       | onMonthChange(tháng trước)     | Xem tháng trước
 * Mũi tên phải       | onMonthChange(tháng sau)       | Xem tháng sau; khoá khi đang ở tháng hiện tại
 */
/**
 * Lịch học của [month]: mỗi cột là một tuần, mỗi ô là một ngày, tô xanh theo XP trong [days].
 * Mũi tên chuyển tháng trước/sau; không đi quá tháng của [today].
 */
@Composable
fun StudyCalendarView(
    month: YearMonth,
    days: Map<LocalDate, Int>,
    today: LocalDate,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val studied = StudyCalendar.daysIn(month, days)
    val empty = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface)
    val future = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.06f).compositeOver(MaterialTheme.colorScheme.surface)
    Column(
        modifier.fillMaxWidth().semantics { contentDescription = "Tháng ${month.monthValue}/${month.year}: học $studied ngày" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // [Mũi tên trái] -> onMonthChange(tháng trước)
            FilledTonalIconButton(onClick = { onMonthChange(month.minusMonths(1)) }, modifier = Modifier.size(48.dp).testTag("calendar_prev")) {
                AppIcon(R.drawable.sym_chevron_left, description = "Tháng trước")
            }
            Text(
                "Tháng ${month.monthValue}, ${month.year}", Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            // [Mũi tên phải] -> onMonthChange(tháng sau); khoá khi đang ở tháng hiện tại
            FilledTonalIconButton(
                enabled = month < YearMonth.from(today),
                onClick = { onMonthChange(month.plusMonths(1)) },
                modifier = Modifier.size(48.dp).testTag("calendar_next"),
            ) {
                AppIcon(R.drawable.sym_chevron_right, description = "Tháng sau")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
            Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
                WeekDays.forEach { d ->
                    Box(Modifier.size(width = 26.dp, height = Cell), contentAlignment = Alignment.CenterStart) {
                        Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            StudyCalendar.weeks(month).forEach { week ->
                Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
                    week.forEach { date ->
                        when {
                            date == null -> Box(Modifier.size(Cell))
                            else -> {
                                val level = StudyCalendar.level(days[date])
                                val color = when {
                                    level > 0 -> Levels[level - 1]
                                    date.isAfter(today) -> future
                                    else -> empty
                                }
                                var m = Modifier.size(Cell).clip(CellShape).background(color)
                                if (date == today) m = m.border(2.dp, MaterialTheme.colorScheme.primary, CellShape)
                                Box(m, contentAlignment = Alignment.Center) {
                                    Text(
                                        "${date.dayOfMonth}", style = MaterialTheme.typography.labelSmall,
                                        color = if (level >= 2) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (level == 1) 0.9f else 0.6f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (studied == 0) "Chưa học ngày nào" else "Đã học $studied ngày",
                Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ít", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                (listOf(empty) + Levels).forEach { Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(it)) }
                Text("Nhiều", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
