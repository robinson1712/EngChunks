package com.example.studyheros.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.example.studyheros.R
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.Chunk
import com.example.studyheros.domain.HintState

/** Đầu màn hình dùng chung: nút quay lại tròn, tiêu đề lớn trên nền chuyển sắc. */
@Composable
fun SkipButton(onSkip: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onSkip, modifier) { Text("Bỏ qua ›") }
}

@Composable
fun GradientHeader(title: String, subtitle: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            onBack?.let {
                FilledIconButton(
                    it, Modifier.padding(end = 12.dp).semantics { contentDescription = "Quay lại" },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface),
                ) { Image(painterResource(R.drawable.ic_back_arrow), null, Modifier.size(28.dp).rotate(-90f)) }
            }
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
