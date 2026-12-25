package com.example.studyheros.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.ui.components.AppCard

/** Bảng màu vui dùng cho các ô biểu tượng ở màn Hồ sơ. */
object Fun {
    val Orange = Color(0xFFFF8A3D)
    val Yellow = Color(0xFFFFC23D)
    val Purple = Color(0xFF8B5CF6)
    val Pink = Color(0xFFF0508C)
    val Blue = Color(0xFF3B82F6)
    val Green = Color(0xFF22B573)
    val Red = Color(0xFFEF4444)
}

/** Nhóm cài đặt: tiêu đề nhỏ phía trên, các dòng nằm chung một thẻ. */
@Composable
fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            title.uppercase(), Modifier.padding(start = 8.dp, bottom = 8.dp),
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AppCard(content = content)
    }
}

/** Ô vuông bo góc màu đặc, chứa emoji: biểu tượng của một dòng cài đặt. */
@Composable
fun IconTile(icon: String, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color), contentAlignment = Alignment.Center) {
        Text(icon, style = MaterialTheme.typography.titleMedium)
    }
}

/** Một dòng cài đặt: biểu tượng màu, tiêu đề + mô tả, phần điều khiển bên phải. */
@Composable
fun SettingRow(
    icon: String,
    color: Color,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    trailing: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, color)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = titleColor)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        trailing()
    }
}

/** Đường kẻ mảnh giữa các dòng trong một nhóm, thụt vào bằng bề rộng biểu tượng. */
@Composable
fun RowDivider() {
    Box(Modifier.padding(start = 70.dp).fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)))
}
