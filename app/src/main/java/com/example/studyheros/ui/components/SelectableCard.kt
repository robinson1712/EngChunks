package com.example.studyheros.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.example.studyheros.R

/** Thẻ chọn được (vòng tròn dấu tích bên trái, viền và nền đổi khi đã chọn); [content] là nội dung, [trailing] nằm sát mép phải. */
@Composable
fun SelectableCard(
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    AppCard(
        // [Cả thẻ] chạm -> onToggle
        modifier.toggleable(selected, role = Role.Checkbox) { onToggle() },
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        container = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(if (selected) primary else MaterialTheme.colorScheme.surface)
                    .border(2.dp, if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (selected) AppIcon(R.drawable.sym_check, size = 18.dp, tint = MaterialTheme.colorScheme.onPrimary) }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp), content = content)
            trailing()
        }
    }
}
