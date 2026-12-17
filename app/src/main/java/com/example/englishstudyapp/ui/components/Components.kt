package com.example.englishstudyapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.domain.HintState
import com.example.englishstudyapp.ui.theme.Indigo600
import com.example.englishstudyapp.ui.theme.Violet500

/** Đầu màn hình dạng gradient dùng chung cho mọi màn. */
@Composable
fun GradientHeader(title: String, subtitle: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(Indigo600, Violet500)))
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        onBack?.let { TextButton(it, contentPadding = PaddingValues(0.dp)) { Text("← Quay lại", color = Color.White) } }
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
    }
}

/** Nút + nội dung gợi ý 3 mức cho [chunk]; [onChange] nhận trạng thái mới khi người học xin thêm gợi ý. */
@Composable
fun HintBar(chunk: Chunk, hints: HintState, onChange: (HintState) -> Unit, modifier: Modifier = Modifier) {
    val level = hints.level(chunk.id)
    Column(modifier) {
        if (level > 0) Text("💡 " + HintState.text(chunk, level), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        TextButton(onClick = { onChange(hints.next(chunk.id)) }, enabled = level < HintState.MAX) {
            Text("Gợi ý ($level/${HintState.MAX})")
        }
    }
}
