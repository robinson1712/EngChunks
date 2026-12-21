package com.example.englishstudyapp.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

enum class GiotMood { IDLE, HAPPY, THINK }

private val Ink = Color(0xFF17324D)

/** Linh vật "Giọt": giọt nước có mặt, nảy nhẹ một lần mỗi khi đổi tâm trạng. */
@Composable
fun GiotMascot(modifier: Modifier = Modifier, mood: GiotMood = GiotMood.IDLE, size: Dp = 72.dp) {
    // Máy tắt hiệu ứng thì Animatable tự nhảy tới đích.
    val scale = remember { Animatable(1f) }
    LaunchedEffect(mood) {
        scale.snapTo(0.8f)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    Canvas(
        modifier.size(size)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .semantics { contentDescription = "Giọt" },
    ) {
        val w = this.size.width
        val h = this.size.height
        val drop = Path().apply {
            moveTo(w * 0.5f, h * 0.03f)
            cubicTo(w * 0.62f, h * 0.22f, w * 0.9f, h * 0.42f, w * 0.9f, h * 0.63f)
            cubicTo(w * 0.9f, h * 0.85f, w * 0.72f, h * 0.97f, w * 0.5f, h * 0.97f)
            cubicTo(w * 0.28f, h * 0.97f, w * 0.1f, h * 0.85f, w * 0.1f, h * 0.63f)
            cubicTo(w * 0.1f, h * 0.42f, w * 0.38f, h * 0.22f, w * 0.5f, h * 0.03f)
            close()
        }
        drawPath(drop, Brush.verticalGradient(listOf(Color(0xFFCDEBFB), Color(0xFF6FB6EA))))
        drawOval(Color.White.copy(alpha = 0.7f), Offset(w * 0.26f, h * 0.4f), Size(w * 0.14f, h * 0.1f))

        val line = Stroke(w * 0.045f, cap = StrokeCap.Round)
        for (x in listOf(0.36f, 0.64f)) {
            if (mood == GiotMood.HAPPY) drawArc(Ink, 200f, 140f, false, Offset(w * (x - 0.07f), h * 0.56f), Size(w * 0.14f, h * 0.12f), style = line)
            else drawCircle(Ink, w * 0.05f, Offset(w * x, h * (if (mood == GiotMood.THINK) 0.58f else 0.61f)))
            drawCircle(Color(0x55E8748A), w * 0.06f, Offset(w * (if (x < 0.5f) x - 0.1f else x + 0.1f), h * 0.73f))
        }
        if (mood == GiotMood.THINK) drawLine(Ink, Offset(w * 0.44f, h * 0.76f), Offset(w * 0.56f, h * 0.74f), line.width, StrokeCap.Round)
        else drawArc(Ink, 20f, 140f, false, Offset(w * 0.39f, h * 0.64f), Size(w * 0.22f, h * 0.15f), style = line)
    }
}

private class Piece(val x: Float, val delay: Float, val drift: Float, val spin: Float, val color: Color)

/** Pháo giấy rơi một lần rồi tắt. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val pieces = remember {
        val colors = listOf(Color(0xFF3E95D6), Color(0xFF7CC4F5), Color(0xFF46987C), Color(0xFF9AD9C2), Color(0xFF8E9BE8))
        List(48) { Piece(Random.nextFloat(), Random.nextFloat() * 0.35f, Random.nextFloat() - 0.5f, Random.nextFloat() * 720f, colors[it % colors.size]) }
    }
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(1f, tween(1800, easing = LinearEasing)) }
    if (time.value < 1f) Canvas(modifier) {
        pieces.forEach { p ->
            val t = ((time.value - p.delay) / (1f - p.delay)).coerceAtLeast(0f)
            if (t == 0f) return@forEach
            val at = Offset((p.x + p.drift * t * 0.2f) * size.width, t * size.height * 0.75f)
            rotate(p.spin * t, at) { drawRect(p.color.copy(alpha = 1f - t * t), at, Size(8.dp.toPx(), 12.dp.toPx())) }
        }
    }
}
