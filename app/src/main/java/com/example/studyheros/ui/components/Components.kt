package com.example.studyheros.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.R
import com.example.studyheros.data.Chunk
import com.example.studyheros.domain.HintState
import com.example.studyheros.ui.theme.BlockOrange
import com.example.studyheros.ui.theme.BlockShape

/** Màu thanh tiêu đề của block: xanh đậm khi sáng, xanh tối khi tối (chữ trắng ở cả hai). */
@Composable
fun blockHeaderColor(): Color =
    if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary

/** Thẻ phẳng góc vuông có viền mảnh, thay cho Card bo tròn đổ bóng. */
@Composable
fun BlockCard(
    modifier: Modifier = Modifier,
    shape: Shape = BlockShape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(0.dp),
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    content: @Composable ColumnScope.() -> Unit,
) = Card(modifier, shape, colors, elevation, border, content)

/**
 * Khối có thanh tiêu đề màu chủ đạo (như "Câu 1 · Trả lời ngắn" trên web):
 * [title] chữ trắng đậm, [tag] cam bên cạnh, [actions] (thường là [BlockChip]) ở bên phải.
 */
@Composable
fun BlockSection(
    title: String,
    modifier: Modifier = Modifier,
    tag: String? = null,
    onClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val header = blockHeaderColor()
    BlockCard(
        modifier.then(if (onClick != null) Modifier.clip(BlockShape).clickable(onClick = onClick) else Modifier),
        border = BorderStroke(1.dp, header),
    ) {
        Row(
            Modifier.fillMaxWidth().background(header).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, Modifier.weight(1f, fill = false), color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
            tag?.let { BlockTag(it) }
            Spacer(Modifier.weight(1f))
            actions()
        }
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/** Nhãn nhỏ nền đặc (mặc định cam, như "Trả lời ngắn"). */
@Composable
fun BlockTag(text: String, color: Color = BlockOrange, modifier: Modifier = Modifier) {
    Text(
        text, modifier.background(color, RoundedCornerShapeSmall).padding(horizontal = 6.dp, vertical = 2.dp),
        color = Color.White, style = MaterialTheme.typography.labelSmall,
    )
}

/** Nút nhỏ có viền, chữ in hoa (như "MỨC 1", "SỬA", "XÓA"); [selected] thì nền đặc màu chủ đạo. */
@Composable
fun BlockChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    color: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
) {
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier.clip(BlockShape)
            .background(if (selected) color else surface)
            .border(1.dp, if (selected) color else MaterialTheme.colorScheme.outlineVariant, BlockShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text.uppercase(), style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else if (color == MaterialTheme.colorScheme.primary) MaterialTheme.colorScheme.onSurface else color,
        )
    }
}

private val RoundedCornerShapeSmall = androidx.compose.foundation.shape.RoundedCornerShape(3.dp)

@Composable
fun SkipButton(onSkip: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onSkip, modifier) { Text("BỎ QUA ›") }
}

/** Đầu màn hình dùng chung kiểu thanh trên của web: nền trắng, nút quay lại ô vuông xanh, tiêu đề in hoa màu chủ đạo. */
@Composable
fun GradientHeader(title: String, subtitle: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                onBack?.let {
                    Box(
                        Modifier.padding(end = 12.dp).size(40.dp).clip(BlockShape).background(blockHeaderColor())
                            .clickable(onClick = it).semantics { contentDescription = "Quay lại" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(painterResource(R.drawable.ic_back_arrow), null, Modifier.size(24.dp).rotate(-90f), colorFilter = ColorFilter.tint(Color.White))
                    }
                }
                Text(title.uppercase(), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Nút + nội dung gợi ý 3 mức cho [chunk]; [onChange] nhận trạng thái mới khi người học xin thêm gợi ý. */
@Composable
fun HintBar(chunk: Chunk, hints: HintState, onChange: (HintState) -> Unit, modifier: Modifier = Modifier) {
    val level = hints.level(chunk.id)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (level > 0) Text("💡 " + HintState.text(chunk, level), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        BlockChip("Gợi ý ($level/${HintState.MAX})", onClick = if (level < HintState.MAX) ({ onChange(hints.next(chunk.id)) }) else null)
    }
}
