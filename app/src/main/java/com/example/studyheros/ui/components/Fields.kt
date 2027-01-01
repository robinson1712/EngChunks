package com.example.studyheros.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.readableOn

/** Bo góc của mọi ô nhập. */
val FieldShape = RoundedCornerShape(16.dp)

/** Màu của mọi ô nhập (truyền vào OutlinedTextField cùng [FieldShape]): nền surface, viền giữa outlineVariant và outline, đang nhập thì viền primary, lỗi thì viền error. */
@Composable
fun appFieldColors(): TextFieldColors {
    val c = MaterialTheme.colorScheme
    // riêng outlineVariant thì quá nhạt khi ô nằm trong thẻ cùng màu nền
    val border = lerp(c.outlineVariant, c.outline, 0.5f)
    return OutlinedTextFieldDefaults.colors(
        unfocusedContainerColor = c.surface, focusedContainerColor = c.surface,
        disabledContainerColor = c.surface, errorContainerColor = c.surface,
        unfocusedBorderColor = border, disabledBorderColor = c.outlineVariant,
        focusedBorderColor = c.primary, errorBorderColor = c.error,
    )
}

/**
 * Chọn một trong vài mục loại trừ nhau: rãnh nhạt theo màu chủ đạo, mục đang chọn là viên surface nổi trên rãnh, chữ màu chủ đạo.
 * Cao 48dp, các mục rộng bằng nhau. Mỗi mục là một nút role Tab, có trạng thái selected cho TalkBack.
 * Bấm mục đang chọn vẫn gọi [onSelect] như nút hai lựa chọn cũ.
 */
@Composable
fun AppSegmented(options: List<String>, selected: Int, onSelect: (index: Int) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    // rãnh trong suốt để luôn đậm hơn nền trang một chút; pha với surface thì nhạt hơn cả nền
    val track = scheme.primary.copy(alpha = 0.12f)
    val dark = Appearance.isDark()
    val pill = if (dark) scheme.primaryContainer else scheme.surface
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(track).padding(horizontal = 4.dp).selectableGroup()) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            val fill by animateColorAsState(if (on) pill else pill.copy(alpha = 0f), label = "segment")
            // lề trên dưới nằm trong mục để vùng bấm đủ 48dp dù viên chọn thấp hơn
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .selectable(on, role = Role.Tab) { onSelect(i) }
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 40.dp)
                        .then(if (on) Modifier.shadow(1.dp, RoundedCornerShape(10.dp)) else Modifier)
                        .clip(RoundedCornerShape(10.dp)).background(fill).padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, textAlign = TextAlign.Center, maxLines = 2, style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = if (on) scheme.primary.readableOn(pill) else scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
