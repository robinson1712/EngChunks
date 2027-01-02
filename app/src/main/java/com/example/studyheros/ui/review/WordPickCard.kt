package com.example.studyheros.ui.review

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.ui.components.AppCard

/**
 * Thẻ một từ có ô tick: từ, nghĩa và dòng [note]; đang chọn thì có viền. Chạm cả thẻ hay ô tick đều gọi [onToggle].
 * Dùng ở màn Chọn từ và màn Từ cần ôn.
 */
@Composable
internal fun WordPickCard(item: ReviewItem, picked: Boolean, note: String, onToggle: () -> Unit) {
    // [Chạm thẻ từ] -> onToggle
    AppCard(Modifier.clickable(onClick = onToggle), border = if (picked) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(item.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            // [Ô tick] -> onToggle, giống chạm cả thẻ
            Checkbox(picked, { onToggle() })
        }
    }
}
