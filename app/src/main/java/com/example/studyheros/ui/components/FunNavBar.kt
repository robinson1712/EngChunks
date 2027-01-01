package com.example.studyheros.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ripple
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.style.TextAlign
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.readableOn

/*
 * THANH ĐIỀU HƯỚNG DƯỚI (không phải một màn)
 *
 * AI DÙNG
 *  - AppRoot: chỉ hiện ở bốn màn gốc của bốn tab.
 *
 * THAO TÁC TRÊN THANH               | CHẠY GÌ           | KẾT QUẢ
 * "Trang chủ"                       | item.onClick      | Mở Trang chủ
 * "Flash card"                      | item.onClick      | Mở Flash card
 * "Ôn tập"                          | item.onClick      | Mở Ôn tập
 * "Hồ sơ"                           | item.onClick      | Mở Hồ sơ
 */
/** Một tab của thanh điều hướng dưới. */
class NavItem(val label: String, @DrawableRes val icon: Int, val selected: Boolean, val onClick: () -> Unit)

/** Thanh điều hướng sát đáy, rộng hết màn; tab đang chọn tô màu chủ đạo. Xoay ngang thì thấp lại, biểu tượng nằm cạnh chữ. */
@Composable
fun FunNavBar(items: List<NavItem>, modifier: Modifier = Modifier) {
    val short = isShortScreen()
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        // chừa vùng hệ thống nằm trong nền để dưới thanh không lộ dải màu khác
        Row(Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            items.forEach { NavTab(it, short, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun NavTab(item: NavItem, short: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val chosen = if (Appearance.isDark()) scheme.primaryContainer else scheme.primary.copy(alpha = 0.14f).compositeOver(scheme.surface)
    val bg by animateColorAsState(if (item.selected) chosen else chosen.copy(alpha = 0f), label = "tabBg")
    val tint = if (item.selected) scheme.primary.readableOn(chosen, 3f) else scheme.onSurfaceVariant
    val textColor = if (item.selected) scheme.primary.readableOn(scheme.surface) else scheme.onSurfaceVariant
    // ripple chỉ vẽ trên viên bọc biểu tượng, còn vùng bấm là cả ô
    val interaction = remember { MutableInteractionSource() }
    val tab = modifier
        // [Tab: chữ trong item.label] -> item.onClick (AppRoot đổi màn)
        .selectable(item.selected, interaction, indication = null, role = Role.Tab, onClick = item.onClick)
    val icon = @Composable { AppIcon(item.icon, size = 24.dp, tint = tint) }
    val label = @Composable {
        Text(
            item.label, color = textColor, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2,
            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
    if (short) Box(tab.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier.clip(CircleShape).background(bg).indication(interaction, ripple()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) { icon(); label() }
    } else Column(
        tab.heightIn(min = 64.dp).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier.size(width = 56.dp, height = 32.dp).clip(CircleShape).background(bg).indication(interaction, ripple()),
            contentAlignment = Alignment.Center,
        ) { icon() }
        label()
    }
}
