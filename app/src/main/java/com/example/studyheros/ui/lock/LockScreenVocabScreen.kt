package com.example.studyheros.ui.lock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.work.LockWord
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val ClockFormat = DateTimeFormatter.ofPattern("HH:mm")
private val DateFormat = DateTimeFormatter.ofPattern("EEEE, d 'tháng' M", Locale.forLanguageTag("vi"))

/*
 * MÀN: Trang từ vựng trên màn hình khoá (đồng hồ, một từ và các nút chấm)
 *
 * AI MỞ MÀN NÀY
 *  - Tắt màn hình khi công tắc "Trang từ vựng khi bật màn hình" đang bật: LockPageService mở LockScreenVocabActivity,
 *    bật màn hình lại là thấy.
 * Từ lấy từ LockScreenNotifier.word qua LockScreenVocabViewModel; cùng một từ với thông báo và widget.
 *
 * THAO TÁC TRÊN MÀN           | CHẠY GÌ                  | KẾT QUẢ
 * Vuốt sang trái              | turn(true) -> vm.turn    | Sang từ sau
 * Vuốt sang phải              | turn(false) -> vm.turn   | Về từ đã xem trước đó
 * Vuốt lên, hoặc nút Back     | onSwipedUp               | Trang trượt đi, điện thoại hỏi mật khẩu
 * "Hiện nghĩa"                | vm.reveal                | Hiện nghĩa của từ
 * "Chưa nhớ" / "Đã nhớ"       | vm.answer                | Ghi lịch ôn, sang từ tiếp theo
 * "Từ khác"                   | turn(true) -> vm.turn    | Sang từ sau, không chấm
 */
/**
 * Trang toàn màn hình: đồng hồ, từ vựng, nút chấm. Vuốt (quá 1/4 màn hình hoặc hất nhanh) sang trái để tới từ sau, sang phải
 * để về từ trước, lên trên thì trang trượt đi rồi gọi [onSwipedUp].
 */
@Composable
fun LockScreenVocabScreen(vm: LockScreenVocabViewModel, onSwipedUp: () -> Unit) {
    val scope = rememberCoroutineScope()
    // trang thứ hai để trống: thấy hình nền của điện thoại
    val pages = rememberPagerState { 2 }
    LaunchedEffect(pages.settledPage) { if (pages.settledPage == 1) onSwipedUp() }
    // [Nút Back] -> trượt trang lên, giống vuốt lên
    BackHandler { scope.launch { pages.animateScrollToPage(1) } }
    // [Vuốt lên] -> onSwipedUp (qua LaunchedEffect ở trên)
    VerticalPager(pages, Modifier.fillMaxSize(), flingBehavior = PagerDefaults.flingBehavior(pages, snapPositionalThreshold = 0.25f)) {
        if (it == 0) VocabPage(vm)
    }
}

@Composable
private fun VocabPage(vm: LockScreenVocabViewModel) {
    val word by vm.word.collectAsState()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val fling = with(LocalDensity.current) { 600.dp.toPx() }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val width = constraints.maxWidth.toFloat()
        // từ cũ trượt ra, đổi từ xong thì từ mới trượt vào từ phía đối diện
        fun turn(forward: Boolean) = scope.launch {
            val out = if (forward) -width else width
            offset.animateTo(out, tween(150))
            vm.turn(forward).join()
            offset.snapTo(-out)
            offset.animateTo(0f)
        }
        val drag = rememberDraggableState { d -> scope.launch { offset.snapTo(offset.value + d) } }
        Column(
            Modifier.fillMaxSize()
                .vocabWallpaper()
                // [Vuốt ngang] -> turn: kéo quá 1/4 màn hình hoặc hất nhanh thì đổi từ
                .draggable(drag, Orientation.Horizontal, onDragStopped = { v ->
                    // hất ngược chiều đang kéo là đổi ý, trả từ về chỗ cũ
                    val go = if (abs(v) > fling) v * offset.value > 0 else abs(offset.value) > width / 4
                    if (go) turn(forward = offset.value < 0) else scope.launch { offset.animateTo(0f) }
                })
                .safeDrawingPadding().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Clock()
            Column(
                Modifier.weight(1f).fillMaxWidth().graphicsLayer { translationX = offset.value }.verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) { word?.let { WordText(it) } }
            word?.let { Actions(it, vm, onNext = { turn(forward = true) }) }
            Spacer(Modifier.heightIn(min = 16.dp))
            Text("‹  Vuốt ngang để đổi từ  ›", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
            Text("Vuốt lên để mở khoá", Modifier.padding(top = 4.dp), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Nền chuyển sắc theo bảng màu của app, đủ tối để chữ trắng luôn đọc được. */
@Composable
private fun Modifier.vocabWallpaper(): Modifier {
    val p = Appearance.palette
    val top = lerp(p.primary, p.night, 0.35f)
    return background(Brush.verticalGradient(listOf(top, p.nightTop, p.night))).drawBehind {
        drawCircle(Color.White.copy(alpha = 0.05f), size.width * 0.55f, Offset(size.width * 0.95f, size.height * 0.12f))
        drawCircle(p.primaryDark.copy(alpha = 0.08f), size.width * 0.7f, Offset(0f, size.height * 0.85f))
    }
}

@Composable
private fun Clock() {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(1_000) } }
    Text(DateFormat.format(now).replaceFirstChar { it.uppercase() }, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.titleMedium)
    Text(ClockFormat.format(now), color = Color.White, fontSize = 72.sp, lineHeight = 80.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun WordText(word: LockWord) {
    val e = word.entry
    Text(word.note, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelLarge)
    Text(
        e.word, Modifier.padding(top = 12.dp), color = Color.White, textAlign = TextAlign.Center,
        fontSize = if (e.word.length > 14) 34.sp else 46.sp, lineHeight = if (e.word.length > 14) 42.sp else 54.sp, fontWeight = FontWeight.Bold,
    )
    Text(
        if (word.revealed) e.meaning else "Bạn còn nhớ nghĩa của từ này không?", Modifier.padding(top = 20.dp),
        color = Color.White.copy(alpha = if (word.revealed) 1f else 0.7f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
private fun Actions(word: LockWord, vm: LockScreenVocabViewModel, onNext: () -> Unit) {
    val id = word.entry.id
    val soft = ButtonDefaults.buttonColors(Color.White.copy(alpha = 0.18f), Color.White)
    val strong = ButtonDefaults.buttonColors(Color.White, Appearance.palette.night)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val m = Modifier.weight(1f).heightIn(min = 52.dp)
        if (word.revealed) {
            // [Nút "Chưa nhớ"] -> vm.answer(id, false); hiện khi đã mở nghĩa
            Button({ vm.answer(id, false) }, m, colors = soft) { Text("Chưa nhớ") }
            // [Nút "Đã nhớ"] -> vm.answer(id, true)
            Button({ vm.answer(id, true) }, m, colors = strong) { Text("Đã nhớ") }
        // [Nút "Hiện nghĩa"] -> vm.reveal; hiện khi chưa mở nghĩa
        } else Button({ vm.reveal(id) }, m, colors = strong) { Text("Hiện nghĩa") }
    }
    // [Nút "Từ khác"] -> onNext, tức turn(forward = true)
    TextButton(onNext) { Text("Từ khác", color = Color.White) }
}
