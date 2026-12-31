package com.example.studyheros.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import com.example.studyheros.ui.theme.Appearance
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import com.example.studyheros.R
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.HintState

/** Bo góc chung: thẻ lớn, thẻ/ô nhỏ và nút. */
val CardShape = RoundedCornerShape(20.dp)
val TileShape = RoundedCornerShape(16.dp)
val ButtonShape = RoundedCornerShape(16.dp)

/** Khoảng cách lề ngang của mọi màn. */
val ScreenPadding = 20.dp

/** Nút chữ "Bỏ qua ›" dùng ở ba trò chơi và màn Luyện nói. */
@Composable
fun SkipButton(onSkip: () -> Unit, modifier: Modifier = Modifier) {
    // [Nút "Bỏ qua ›"] -> onSkip do màn truyền vào
    TextButton(onSkip, modifier) { Text("Bỏ qua ›", color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

/** Đầu màn hình dùng chung: khối màu chủ đạo bo góc dưới, nút quay lại tròn mờ, tiêu đề chữ trắng. */
@Composable
fun GradientHeader(title: String, subtitle: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    val base = Appearance.palette.primary
    Box(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(lerp(base, Color.White, 0.06f), lerp(base, Color.Black, 0.28f))))
            // vòng tròn trang trí mờ ở góc phải, vẽ nền nên không làm khối cao thêm
            .drawBehind { drawCircle(Color.White.copy(alpha = 0.08f), radius = 85.dp.toPx(), center = Offset(size.width - 25.dp.toPx(), 35.dp.toPx())) },
    ) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = ScreenPadding, end = ScreenPadding, top = 10.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            onBack?.let {
                // [Mũi tên quay lại] -> onBack; không truyền onBack thì không có nút
                FilledIconButton(
                    it, Modifier.padding(end = 14.dp).size(44.dp).semantics { contentDescription = "Quay lại" },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White.copy(alpha = 0.22f)),
                ) { Image(painterResource(R.drawable.ic_back_arrow), null, Modifier.size(26.dp).rotate(-90f)) }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
                if (subtitle.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f), maxLines = 2)
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
}

/** Màn hình thấp: điện thoại xoay ngang. */
@Composable
fun isShortScreen(): Boolean = LocalConfiguration.current.screenHeightDp < 480

/** Chiều cao tối thiểu của thẻ ghi nhớ: [normal] ở màn dọc, thấp hơn khi điện thoại xoay ngang để thấy trọn thẻ. */
@Composable
fun flipCardMinHeight(normal: Dp): Dp = if (isShortScreen()) 112.dp else normal

/** Thẻ phẳng, viền mảnh, bo 20dp: nền chung cho mọi khối nội dung. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = CardShape,
    border: BorderStroke? = null,
    container: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        Modifier.fillMaxWidth().clip(shape).then(modifier),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = container),
        border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(0.dp),
        content = content,
    )
}

/** Ô vuông bo góc màu đặc theo [tint] (chuyển sắc nhẹ), chứa biểu tượng (emoji hoặc chữ trắng). */
@Composable
fun IconBadge(icon: String, tint: Color, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(size / 3.2f))
            .background(Brush.linearGradient(listOf(lerp(tint, Color.White, 0.15f), lerp(tint, Color.Black, 0.12f)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(icon, style = if (size > 48.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

/** Nhãn nhỏ dạng viên thuốc, nền nhạt theo [color]. */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text, modifier.clip(CircleShape).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = color,
    )
}

/** Tiêu đề một mục trong màn. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

/** Độ dày gờ 3D phía dưới nút; bấm vào thì nút lún xuống bằng đúng độ dày này. */
private val ButtonLip = 4.dp

/** Nút chính 3D: cao 52dp, có gờ màu đậm bên dưới, bấm thì lún xuống. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val base = MaterialTheme.colorScheme.primary
    Button3D(
        onClick, modifier, enabled,
        face = base, lip = lerp(base, Color.Black, 0.3f), content = MaterialTheme.colorScheme.onPrimary,
    ) { Text(text, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall) }
}

/** Nút phụ 3D: nền trắng viền mảnh, gờ xám bên dưới, cùng kích thước với [PrimaryButton]. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button3D(
        onClick, modifier, enabled,
        face = MaterialTheme.colorScheme.surface, lip = MaterialTheme.colorScheme.outlineVariant, content = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) { Text(text, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall) }
}

@Composable
private fun Button3D(
    onClick: () -> Unit, modifier: Modifier, enabled: Boolean,
    face: Color, lip: Color, content: Color, border: BorderStroke? = null,
    label: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val down = if (pressed || !enabled) ButtonLip else 0.dp
    Box(modifier.fillMaxWidth()) {
        // gờ đậm: lộ ra bên dưới mặt nút
        Box(Modifier.matchParentSize().padding(top = ButtonLip).clip(ButtonShape).background(if (enabled) lip else Color.Transparent))
        Box(
            Modifier.fillMaxWidth().padding(bottom = ButtonLip).offset(y = down).heightIn(min = 52.dp).clip(ButtonShape)
                .background(if (enabled) face else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                .then(if (border != null && enabled) Modifier.border(border, ButtonShape) else Modifier)
                // [Bấm nút 3D] -> onClick của PrimaryButton hoặc SecondaryButton
                .clickable(interactionSource = interaction, indication = ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides if (enabled) content else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)) { label() }
        }
    }
}

/** Hai nút tự chấm "Chưa nhớ" / "Đã nhớ" nằm cạnh nhau. */
@Composable
fun RecallButtons(onAnswer: (remembered: Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SecondaryButton("Chưa nhớ", { onAnswer(false) }, Modifier.weight(1f))
        PrimaryButton("Đã nhớ", { onAnswer(true) }, Modifier.weight(1f))
    }
}

/** Vùng nút cố định ở đáy màn, chừa thanh điều hướng của hệ thống. */
@Composable
fun BottomActions(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = ScreenPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally, content = content,
    )
}

/** Thanh tiến độ dày, bo tròn đầu. */
@Composable
fun AppProgress(progress: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
        color = color,
        trackColor = color.copy(alpha = 0.14f),
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** Trạng thái rỗng / hoàn thành: biểu tượng lớn trong vòng tròn, tiêu đề và mô tả căn giữa. */
@Composable
fun EmptyState(icon: String, title: String, body: String? = null, modifier: Modifier = Modifier, extra: @Composable ColumnScope.() -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(icon, style = MaterialTheme.typography.displaySmall) }
        Text(title, Modifier.padding(top = 20.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        body?.let {
            Text(it, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        extra()
    }
}

/** Nút loa tròn: bấm để nghe (lại) tiếng Anh. */
@Composable
fun SpeakButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)
            // [Nút loa 🔊] -> onClick do màn truyền vào
            .clickable(role = Role.Button, onClickLabel = "Nghe", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text("🔊") }
}

/** Ô lựa chọn trong các trò chơi: viền/nền đổi theo trạng thái đúng, sai, đang chọn. */
enum class TileState { Idle, Selected, Correct, Wrong }

/** [onSpeak] khác null thì ô có thêm nút loa ở mép phải (ô phải rộng hết hàng). */
@Composable
fun ChoiceTile(
    text: String,
    state: TileState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: RoundedCornerShape = TileShape,
    onSpeak: (() -> Unit)? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    val (border, fill, ink) = when (state) {
        TileState.Wrong -> Triple(Wrong, Wrong.copy(alpha = 0.16f), Wrong)
        TileState.Correct -> Triple(Correct, Correct.copy(alpha = 0.14f), Correct)
        TileState.Selected -> Triple(primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onSurface)
        TileState.Idle -> Triple(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface)
    }
    Card(
        // [Ô lựa chọn] -> onClick; ô đã đúng thì không bấm được nữa
        onClick = onClick, enabled = enabled && state != TileState.Correct,
        modifier = modifier, shape = shape,
        border = BorderStroke(if (state == TileState.Idle) 1.dp else 2.dp, border),
        colors = CardDefaults.cardColors(containerColor = fill, contentColor = ink, disabledContainerColor = fill, disabledContentColor = ink),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        if (onSpeak == null) Text(
            // căn giữa thay vì fillMaxWidth: ô tự co theo chữ khi nằm trong FlowRow
            text, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 14.dp, horizontal = 12.dp),
            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
            // nghĩa người học tự nhập có thể dài
            style = if (text.length > 80) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge,
            maxLines = 8, overflow = TextOverflow.Ellipsis,
        ) else Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(40.dp)) // cân với nút loa để chữ vẫn nằm giữa ô
            Text(
                text, Modifier.weight(1f).padding(vertical = 14.dp, horizontal = 4.dp),
                textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge,
            )
            SpeakButton(onSpeak, size = 40.dp)
        }
    }
}

private val Correct = com.example.studyheros.ui.theme.Teal500
private val Wrong = com.example.studyheros.ui.theme.Rose500

/** Nút + nội dung gợi ý 3 mức cho [chunk]; [onChange] nhận trạng thái mới khi người học xin thêm gợi ý. */
@Composable
fun HintBar(chunk: Chunk, hints: HintState, onChange: (HintState) -> Unit, modifier: Modifier = Modifier) {
    val level = hints.level(chunk.id)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (level > 0) Text(
            "💡 " + HintState.text(chunk, level),
            Modifier.fillMaxWidth().clip(TileShape).background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)).padding(horizontal = 14.dp, vertical = 10.dp),
            color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium,
            maxLines = 5, overflow = TextOverflow.Ellipsis,
        )
        // [Nút "💡 Gợi ý (n/3)"] -> hints.next; hết 3 mức thì khoá
        TextButton(onClick = { onChange(hints.next(chunk.id)) }, enabled = level < HintState.MAX) {
            Text("💡 Gợi ý ($level/${HintState.MAX})", fontWeight = FontWeight.SemiBold)
        }
    }
}
