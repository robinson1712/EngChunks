package com.example.studyheros.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.annotation.DrawableRes
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.compositeOver
import com.example.studyheros.ui.theme.readableOn

/** Bo góc chung: thẻ lớn, thẻ/ô nhỏ và nút. */
val CardShape = RoundedCornerShape(20.dp)
val TileShape = RoundedCornerShape(16.dp)
val ButtonShape = RoundedCornerShape(16.dp)

/** Khoảng cách lề ngang của mọi màn. */
val ScreenPadding = 20.dp

/** Nút chữ "Bỏ qua" dùng ở ba trò chơi và màn Luyện nói. */
@Composable
fun SkipButton(onSkip: () -> Unit, modifier: Modifier = Modifier) {
    // [Nút "Bỏ qua"] -> onSkip do màn truyền vào
    TextButton(onSkip, modifier) {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Text("Bỏ qua", color = color)
        AppIcon(R.drawable.sym_chevron_right, size = 18.dp, tint = color)
    }
}

/** Đầu màn hình dùng chung: khối màu chủ đạo bo góc dưới, nút quay lại tròn mờ, tiêu đề chữ trắng. */
@Composable
fun GradientHeader(title: String, subtitle: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    val base = Appearance.palette.primary
    OnColorStatusBar()
    Box(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Brush.linearGradient(listOf(lerp(base, Color.White, 0.06f), lerp(base, Color.Black, 0.28f))))
            // vòng tròn trang trí mờ ở góc phải, vẽ nền nên không làm khối cao thêm
            .drawBehind { drawCircle(Color.White.copy(alpha = 0.06f), radius = 85.dp.toPx(), center = Offset(size.width - 25.dp.toPx(), 35.dp.toPx())) },
    ) {
        Row(
            // nút quay lại đã chừa 4dp quanh vòng tròn nên lề trái bớt lại cho thẳng với nội dung bên dưới
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = if (onBack != null) 14.dp else ScreenPadding, end = ScreenPadding, top = 10.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            onBack?.let {
                // [Mũi tên quay lại] -> onBack; không truyền onBack thì không có nút
                IconButton(it, Modifier.padding(end = 10.dp).size(48.dp).semantics { contentDescription = "Quay lại" }) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        AppIcon(R.drawable.sym_arrow_back, size = 22.dp, tint = Color.White)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

/** Nền chuyển sắc đậm theo màu chủ đạo của thẻ nổi bật (chuỗi ngày, kết quả, hạng của bạn); chữ trên nền này màu trắng. */
fun heroBrush(): Brush {
    val base = Appearance.palette.primary
    return Brush.linearGradient(listOf(lerp(base, Color.White, 0.08f), lerp(base, Color.Black, 0.3f)))
}

/** Nhãn nhỏ dạng viên thuốc, nền nhạt theo [color]; có [icon] thì đứng trước chữ. */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null) {
    val ink = color.readableOn(color.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surface))
    Row(
        modifier.clip(CircleShape).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon?.let { AppIcon(it, size = 14.dp, tint = ink) }
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = ink)
    }
}

/** Tiêu đề một mục trong màn. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

/** Độ dày gờ 3D phía dưới nút; bấm vào thì nút lún xuống bằng đúng độ dày này. */
private val ButtonLip = 4.dp

/** Nút chính 3D: cao 52dp, có gờ màu đậm bên dưới, bấm thì lún xuống. [loading] thì khoá và hiện vòng quay thay chữ. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, @DrawableRes icon: Int? = null, loading: Boolean = false) {
    val base = MaterialTheme.colorScheme.primary
    Button3D(
        onClick, modifier, enabled && !loading,
        face = base, lip = lerp(base, Color.Black, 0.3f), content = MaterialTheme.colorScheme.onPrimary,
    ) { ButtonLabel(text, icon, loading) }
}

/** Nút phụ 3D: nền trắng viền mảnh, gờ xám bên dưới, cùng kích thước với [PrimaryButton]. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, @DrawableRes icon: Int? = null, loading: Boolean = false) {
    Button3D(
        onClick, modifier, enabled && !loading,
        face = MaterialTheme.colorScheme.surface, lip = MaterialTheme.colorScheme.outlineVariant, content = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) { ButtonLabel(text, icon, loading) }
}

@Composable
private fun ButtonLabel(text: String, @DrawableRes icon: Int?, loading: Boolean) {
    LoadingBox(loading) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            icon?.let { AppIcon(it, size = 20.dp) }
            Text(text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        }
    }
}

/** Đang [loading] thì vòng quay đè lên [content] đã ẩn, nhờ vậy nút không đổi chiều cao. */
@Composable
internal fun LoadingBox(loading: Boolean, content: @Composable () -> Unit) {
    Box(contentAlignment = Alignment.Center) {
        Box(if (loading) Modifier.alpha(0f) else Modifier) { content() }
        if (loading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
    }
}

/** Khung nút 3D dùng chung cho nút chính, nút phụ, ô cách luyện và nút Google. */
@Composable
internal fun Button3D(
    onClick: () -> Unit, modifier: Modifier, enabled: Boolean,
    face: Color, lip: Color, content: Color, border: BorderStroke? = null,
    minHeight: Dp = 52.dp, verticalPadding: Dp = 14.dp,
    label: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // khoá thì mặt nút đứng yên, chỉ mất gờ
    val down = if (pressed && enabled) ButtonLip else 0.dp
    // nơi gọi ép chiều cao (fillMaxHeight) thì mặt nút cũng cao theo
    Box(modifier.fillMaxWidth(), propagateMinConstraints = true) {
        // gờ đậm: lộ ra bên dưới mặt nút
        Box(Modifier.matchParentSize().padding(top = ButtonLip).clip(ButtonShape).background(if (enabled) lip else Color.Transparent))
        Box(
            Modifier.fillMaxWidth().padding(bottom = ButtonLip).offset(y = down).heightIn(min = minHeight).clip(ButtonShape)
                .background(if (enabled) face else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                .then(if (border != null && enabled) Modifier.border(border, ButtonShape) else Modifier)
                // [Bấm nút 3D] -> onClick của nơi gọi
                .clickable(interactionSource = interaction, indication = ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = verticalPadding),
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
fun EmptyState(
    @DrawableRes icon: Int, title: String, body: String? = null, modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary, extra: @Composable ColumnScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // vòng tròn màu thẻ chứ không pha theo tint: nền trang cũng ngả màu chủ đạo nên vòng pha màu gần như chìm mất
        val surface = MaterialTheme.colorScheme.surface
        Box(
            Modifier.size(88.dp).clip(CircleShape).background(surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { AppIcon(icon, size = 40.dp, tint = tint.readableOn(surface, 3f)) }
        Text(title, Modifier.padding(top = 20.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        body?.let {
            Text(it, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        extra()
    }
}

/** Nút loa tròn: bấm để nghe (lại) tiếng Anh. [size] là cỡ vòng tròn; vùng chạm luôn ít nhất 48dp. */
@Composable
fun SpeakButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier.size(maxOf(size, 48.dp)).clip(CircleShape)
            // [Nút loa] -> onClick do màn truyền vào
            .clickable(role = Role.Button, onClickLabel = "Nghe", onClick = onClick)
            .semantics { contentDescription = "Nghe" },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            AppIcon(R.drawable.sym_volume_up, size = 20.dp, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Ô lựa chọn trong các trò chơi: viền/nền đổi theo trạng thái đúng, sai, đang chọn. */
enum class TileState { Idle, Selected, Correct, Wrong }

/** [onSpeak] khác null thì ô có thêm nút loa ở mép phải (ô phải rộng hết hàng). Cha cho `fillMaxHeight` thì chữ vẫn nằm giữa ô. */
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
        TileState.Wrong -> Triple(Wrong, Wrong.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.surface), Wrong)
        TileState.Correct -> Triple(Correct, Correct.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface), Correct)
        TileState.Selected -> Triple(primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onSurface)
        TileState.Idle -> Triple(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface)
    }
    // Surface thay cho Card: Card xếp con trong Column nên ô bị kéo cao bằng ô bên cạnh thì chữ dồn lên trên
    Surface(
        // [Ô lựa chọn] -> onClick; ô đã đúng thì không bấm được nữa
        onClick = onClick, enabled = enabled && state != TileState.Correct,
        modifier = modifier, shape = shape, color = fill, contentColor = ink.readableOn(fill),
        border = BorderStroke(if (state == TileState.Idle) 1.dp else 2.dp, border),
    ) {
        if (onSpeak == null) Box(contentAlignment = Alignment.Center) { Text(
            // không fillMaxWidth: ô tự co theo chữ khi nằm trong FlowRow; rộng ít nhất 48dp để từ ngắn ("an") không bị chèn lề vùng chạm
            text, Modifier.widthIn(min = 48.dp).padding(vertical = 14.dp, horizontal = 12.dp),
            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
            // nghĩa người học tự nhập có thể dài
            style = if (text.length > 80) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge,
            maxLines = 8, overflow = TextOverflow.Ellipsis,
        ) } else Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(48.dp)) // cân với nút loa để chữ vẫn nằm giữa ô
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
        // nền đục: vàng trong suốt đè lên nền trang màu xanh thì ra xám đục
        val colors = badgeColors(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.surface, Appearance.isDark())
        if (level > 0) Row(
            Modifier.fillMaxWidth().clip(TileShape).background(colors.container).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppIcon(R.drawable.sym_lightbulb, size = 20.dp, tint = colors.content)
            Text(
                HintState.text(chunk, level), color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 5, overflow = TextOverflow.Ellipsis,
            )
        }
        // [Nút "Gợi ý (n/3)"] -> hints.next; hết 3 mức thì khoá
        IconTextButton("Gợi ý ($level/${HintState.MAX})", R.drawable.sym_lightbulb, { onChange(hints.next(chunk.id)) }, enabled = level < HintState.MAX)
    }
}
