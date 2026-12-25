package com.example.studyheros.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.XpStreak

// cam: ngày đã học; ngày chưa tới là xám nhạt tính theo theme (xem todo bên dưới)
private val StreakDone = Color(0xFFFF8A3D)

/**
 * Chuỗi streak dạng rắn 3 cột × 7 hàng (21 ngày một vòng): xanh là ngày đã học, xám là ngày chưa tới.
 * Nối các ô liền nhau; đường nối xanh khi cả hai ô đều xanh.
 */
@Composable
fun StreakChain(streak: Int, bestStreak: Int, modifier: Modifier = Modifier, showHeader: Boolean = true) {
    Column(
        modifier.semantics { contentDescription = "Chuỗi $streak ngày liên tiếp, kỷ lục $bestStreak ngày" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (showHeader) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(StreakDone), contentAlignment = Alignment.Center) {
                Text("⚡", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            Column {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("$streak", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    Text("ngày liên tiếp", Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Kỷ lục $bestStreak ngày", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val todo = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f).compositeOver(MaterialTheme.colorScheme.surface)
        val filled = XpStreak.chainFilled(streak)
        val cols = XpStreak.CHAIN_COLS
        val rows = XpStreak.CHAIN_ROWS
        val dx = 52.dp
        val dy = 40.dp
        val r = 14.dp
        Canvas(Modifier.size(width = dx * (cols - 1) + r * 2, height = dy * (rows - 1) + r * 2).testTag("streak_chain")) {
            fun center(step: Int): Offset {
                val (c, row) = XpStreak.chainCell(step)
                return Offset(r.toPx() + c * dx.toPx(), r.toPx() + row * dy.toPx())
            }
            val line = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            for (s in 0 until XpStreak.CHAIN_SIZE - 1) {
                drawLine(if (s + 1 < filled) StreakDone else todo, center(s), center(s + 1), strokeWidth = line.width, cap = StrokeCap.Round)
            }
            for (s in 0 until XpStreak.CHAIN_SIZE) {
                val c = center(s)
                val done = s < filled
                drawCircle(if (done) StreakDone else todo, r.toPx(), c)
                if (done) {
                    val k = r.toPx()
                    val tick = Path().apply {
                        moveTo(c.x - k * 0.42f, c.y + k * 0.02f)
                        lineTo(c.x - k * 0.1f, c.y + k * 0.34f)
                        lineTo(c.x + k * 0.46f, c.y - k * 0.32f)
                    }
                    drawPath(tick, Color.White, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}
