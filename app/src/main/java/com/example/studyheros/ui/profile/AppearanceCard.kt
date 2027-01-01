package com.example.studyheros.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.ThemeMode
import com.example.studyheros.ui.theme.AppFonts
import com.example.studyheros.ui.theme.AppPalettes
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.typographyFor
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.studyheros.R
import com.example.studyheros.ui.components.AppIcon

private fun ThemeMode.icon() = when (this) {
    ThemeMode.SYSTEM -> R.drawable.sym_contrast
    ThemeMode.LIGHT -> R.drawable.sym_light_mode
    ThemeMode.DARK -> R.drawable.sym_dark_mode
}

/*
 * THẺ CON CỦA HỒ SƠ: nhóm "Giao diện" (ProfileScreen gọi)
 *
 * THAO TÁC                          | CHẠY GÌ            | KẾT QUẢ
 * Ô "Theo máy" / "Sáng" / "Tối"     | Appearance.select  | Đổi sáng tối cả app, lưu vào máy
 * Chấm màu ở "Màu chủ đạo"          | Appearance.select  | Đổi màu cả app, lưu vào máy
 * Một dòng ở "Phông chữ"            | Appearance.select  | Đổi phông cả app, lưu vào máy
 */
/** Các dòng chọn chế độ sáng/tối, màu chủ đạo và phông chữ; đổi là áp dụng ngay cho cả app và được lưu lại. */
@Composable
fun AppearanceRows() {
    val context = LocalContext.current
    val palette = Appearance.palette
    val font = Appearance.font
    val mode = Appearance.themeMode

    SettingRow(mode.icon(), Fun.Purple, "Chế độ hiển thị", mode.label)
    Row(Modifier.fillMaxWidth().padding(start = 70.dp, end = 16.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.entries.forEach { m ->
            val selected = m == mode
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(14.dp))
                    // [Ô "Theo máy" / "Sáng" / "Tối"] -> Appearance.select
                    .selectable(selected, role = Role.RadioButton) { Appearance.select(context, m) }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppIcon(m.icon(), size = 22.dp, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    m.label, style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    RowDivider()

    SettingRow(R.drawable.sym_palette, Fun.Pink, "Màu chủ đạo", palette.name)
    // sáu ô 48dp không đủ chỗ nếu thụt 70dp như dòng khác; màn rất hẹp thì xuống dòng
    FlowRow(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        AppPalettes.forEach { p ->
            val selected = p.id == palette.id
            // vùng chạm 48dp bọc ngoài chấm màu 36dp
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    // [Chấm màu] -> Appearance.select
                    .selectable(selected, role = Role.RadioButton) { Appearance.select(context, p) }
                    .semantics { contentDescription = p.name },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(36.dp)
                        .then(if (selected) Modifier.border(3.dp, p.primary.copy(alpha = 0.35f), CircleShape) else Modifier)
                        .padding(if (selected) 4.dp else 0.dp)
                        .clip(CircleShape).background(p.primary),
                    contentAlignment = Alignment.Center,
                ) { if (selected) AppIcon(R.drawable.sym_check, size = 18.dp, tint = Color.White) }
            }
        }
    }
    RowDivider()
    SettingRow(R.drawable.sym_text_fields, Fun.Blue, "Phông chữ", font.name)
    Column(Modifier.padding(start = 70.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppFonts.forEach { f ->
            val selected = f.id == font.id
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(14.dp))
                    // [Dòng phông chữ] -> Appearance.select
                    .selectable(selected, role = Role.RadioButton) { Appearance.select(context, f) }.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(f.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Học tiếng Anh mỗi ngày", style = typographyFor(f).titleMedium)
                }
                if (selected) AppIcon(R.drawable.sym_check, size = 20.dp, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
