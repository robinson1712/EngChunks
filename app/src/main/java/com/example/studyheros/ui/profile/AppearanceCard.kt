package com.example.studyheros.ui.profile

import com.example.studyheros.ui.components.BlockCard
import com.example.studyheros.ui.theme.BlockShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.studyheros.ui.theme.AppFonts
import com.example.studyheros.ui.theme.AppPalettes
import com.example.studyheros.ui.theme.Appearance

/** Chọn màu giao diện (bảng màu) và phông chữ; đổi là áp dụng ngay cho cả app và được lưu lại. */
@Composable
fun AppearanceCard() {
    val context = LocalContext.current
    val palette = Appearance.palette
    val font = Appearance.font
    BlockCard(shape = BlockShape, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Giao diện", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            Text("Màu chủ đạo · ${palette.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AppPalettes.forEach { p ->
                    val selected = p.id == palette.id
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(p.primary)
                            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                            .clickable(onClickLabel = p.name) { Appearance.select(context, p) },
                        contentAlignment = Alignment.Center,
                    ) { if (selected) Text("✓", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }

            Text("Phông chữ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppFonts.forEach { f ->
                    val selected = f.id == font.id
                    Row(
                        Modifier.fillMaxWidth().clip(BlockShape)
                            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant), BlockShape)
                            .clickable { Appearance.select(context, f) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Học tiếng Anh mỗi ngày — Aa", fontFamily = f.family, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        }
                        if (selected) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
