package com.example.studyheros.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.studyheros.R

/** Biểu tượng một màu từ res/drawable. [description] null khi biểu tượng chỉ trang trí hoặc đứng cạnh chữ đã nói đủ. */
@Composable
fun AppIcon(@DrawableRes icon: Int, modifier: Modifier = Modifier, size: Dp = 24.dp, tint: Color = LocalContentColor.current, description: String? = null) {
    Icon(painterResource(icon), description, modifier.size(size), tint)
}

/** Mũi tên ở mép phải của thẻ hoặc dòng bấm được. Chỉ trang trí. */
@Composable
fun Chevron(modifier: Modifier = Modifier) {
    AppIcon(R.drawable.sym_chevron_right, modifier, 22.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
}

/** Nút chữ có biểu tượng nhỏ phía trước, cùng màu chữ. */
@Composable
fun IconTextButton(text: String, @DrawableRes icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(onClick, modifier, enabled) {
        AppIcon(icon, Modifier.padding(end = 6.dp), 18.dp)
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

/** Nút nền nhạt màu chủ đạo có biểu tượng phía trước: "Nghe", "Nghe lại". */
@Composable
fun TonalButton(text: String, @DrawableRes icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    FilledTonalButton(onClick, modifier, enabled, shape = ButtonShape) {
        AppIcon(icon, Modifier.padding(end = 6.dp), 18.dp)
        Text(text)
    }
}

/** Ô chọn cách luyện: nút 3D nền surface, biểu tượng màu chủ đạo ở trên, chữ ở dưới. Xếp ba ô một hàng bằng weight(1f). */
@Composable
fun ModeButton(text: String, @DrawableRes icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Button3D(
        onClick, modifier, enabled = true, face = c.surface, lip = c.outlineVariant, content = c.onSurface,
        border = BorderStroke(1.5.dp, c.outlineVariant), minHeight = 68.dp, verticalPadding = 10.dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AppIcon(icon, size = 24.dp, tint = c.primary)
            Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}
