package com.example.studyheros.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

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
/** Một tab của thanh điều hướng dưới: mỗi tab có màu riêng. */
class NavItem(val label: String, val icon: Int, val color: Color, val selected: Boolean, val onClick: () -> Unit)

/** Thanh điều hướng nổi bo tròn, có bóng; tab đang chọn hiện ô màu đặc với biểu tượng trắng, nhô lên nhẹ. */
@Composable
fun FunNavBar(items: List<NavItem>, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
            .shadow(16.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f))
            .clip(shape).background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { NavTab(it, Modifier.weight(1f)) }
    }
}

@Composable
private fun NavTab(item: NavItem, modifier: Modifier) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val bg by animateColorAsState(if (item.selected) item.color else Color.Transparent, label = "tabBg")
    val tint by animateColorAsState(if (item.selected) Color.White else muted, label = "tabTint")
    val textColor by animateColorAsState(if (item.selected) item.color else muted, label = "tabText")
    val lift by animateDpAsState(if (item.selected) (-3).dp else 0.dp, label = "tabLift")
    Column(
        modifier
            // [Tab: chữ trong item.label] -> item.onClick (AppRoot đổi màn)
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Tab, onClick = item.onClick)
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.offset(y = lift).size(width = 52.dp, height = 34.dp).clip(RoundedCornerShape(14.dp))
                .background(
                    if (item.selected) Brush.linearGradient(listOf(lerp(bg, Color.White, 0.15f), lerp(bg, Color.Black, 0.12f)))
                    else Brush.linearGradient(listOf(bg, bg)),
                ),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(item.icon), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.height(4.dp))
        Text(
            item.label, maxLines = 1, color = textColor, style = MaterialTheme.typography.labelMedium,
            fontWeight = if (item.selected) FontWeight.ExtraBold else FontWeight.Medium,
        )
    }
}
