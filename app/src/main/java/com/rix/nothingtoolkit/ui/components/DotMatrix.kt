/**
 * Dot-matrix building blocks in Nothing's visual language: dot grid background, dot progress bar
 * (with seeking and Live Update marks), dot ring, pulsing live dot, dot equalizer and the
 * "pixels turning on" reveal used when the capsule expands.
 */
package com.rix.nothingtoolkit.ui.components

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rix.nothingtoolkit.ui.theme.LocalAccent
import com.rix.nothingtoolkit.ui.theme.LocalCapsuleColors
import com.rix.nothingtoolkit.ui.theme.NColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DotGridBackground(
    modifier: Modifier = Modifier,
    spacing: Dp = 14.dp,
    radius: Dp = 1.dp,
    color: Color = NColors.Gray700,
) {
    Canvas(modifier) {
        val step = spacing.toPx()
        val r = radius.toPx()
        var y = step / 2
        while (y < size.height) {
            var x = step / 2
            while (x < size.width) {
                drawCircle(color, r, Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
fun DotProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    dotSize: Dp = 4.dp,
    gap: Dp = 3.dp,
    activeColor: Color = LocalCapsuleColors.current.content,
    inactiveColor: Color = LocalCapsuleColors.current.track,
    headColor: Color = activeColor,
    marks: List<Float> = emptyList(),
    onSeek: ((Float) -> Unit)? = null,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val shown = (dragFraction ?: progress).coerceIn(0f, 1f)
    val gestures = if (onSeek == null) Modifier else Modifier
        .pointerInput(Unit) {
            detectTapGestures { onSeek((it.x / size.width).coerceIn(0f, 1f)) }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { dragFraction = (it.x / size.width).coerceIn(0f, 1f) },
                onDragEnd = { dragFraction?.let(onSeek); dragFraction = null },
                onDragCancel = { dragFraction = null },
                onHorizontalDrag = { change, _ ->
                    dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                },
            )
        }
    val a11y = Modifier.semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
        if (onSeek != null) setProgress { value -> onSeek(value.coerceIn(0f, 1f)); true }
    }
    Canvas(modifier.then(a11y).then(gestures)) {
        val d = dotSize.toPx()
        val step = d + gap.toPx()
        val count = ((size.width + gap.toPx()) / step).toInt().coerceAtLeast(1)
        val start = (size.width - (count * step - gap.toPx())) / 2 + d / 2
        val lit = (shown * count).roundToInt()
        val cy = size.height / 2
        for (i in 0 until count) {
            val color = when {
                i < lit - 1 -> activeColor
                i == lit - 1 -> headColor
                else -> inactiveColor
            }
            drawCircle(color, d / 2, Offset(start + i * step, cy))
        }
        for (m in marks) {
            val i = (m.coerceIn(0f, 1f) * (count - 1)).roundToInt()
            val c = Offset(start + i * step, cy)
            drawCircle(if (i < lit) headColor else inactiveColor, d * 0.95f, c, style = Stroke(d * 0.45f))
        }
    }
}

@Composable
fun DotRingProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
    dots: Int = 24,
    dotSize: Dp = 3.dp,
    activeColor: Color = LocalCapsuleColors.current.primary,
    inactiveColor: Color = LocalCapsuleColors.current.track,
) {
    val spin = if (progress == null) {
        rememberInfiniteTransition(label = "ring").animateFloat(
            initialValue = 0f,
            targetValue = dots.toFloat(),
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
            label = "spin",
        ).value
    } else 0f
    val a11y = Modifier.semantics {
        progressBarRangeInfo = if (progress != null) ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
        else ProgressBarRangeInfo.Indeterminate
    }
    Canvas(modifier.then(a11y)) {
        val r = dotSize.toPx() / 2
        val radius = size.minDimension / 2 - r
        val c = center
        val head = floor(spin).toInt()
        for (i in 0 until dots) {
            val a = 2 * PI * i / dots - PI / 2
            val on = if (progress != null) {
                i < (progress.coerceIn(0f, 1f) * dots).roundToInt()
            } else {
                ((i - head + dots) % dots) < dots / 4
            }
            drawCircle(
                if (on) activeColor else inactiveColor,
                r,
                Offset(c.x + radius * cos(a).toFloat(), c.y + radius * sin(a).toFloat()),
            )
        }
    }
}

@Composable
fun LiveDot(modifier: Modifier = Modifier, size: Dp = 6.dp, color: Color = LocalAccent.current.color, pulsing: Boolean = true) {
    val alpha = if (pulsing) {
        rememberInfiniteTransition(label = "live").animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "alpha",
        ).value
    } else 1f
    Canvas(modifier.size(size)) { drawCircle(color.copy(alpha = color.alpha * alpha)) }
}

@Composable
fun DotEqualizer(
    playing: Boolean,
    modifier: Modifier = Modifier,
    columns: Int = 4,
    rows: Int = 4,
    dotSize: Dp = 3.dp,
    gap: Dp = 2.dp,
    color: Color = LocalCapsuleColors.current.primary,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val durations = intArrayOf(430, 610, 370, 520, 470, 580)
    val levels = List(columns) { i ->
        transition.animateFloat(
            initialValue = 0.15f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durations[i % durations.size]), RepeatMode.Reverse),
            label = "col$i",
        )
    }
    val w = dotSize * columns + gap * (columns - 1)
    val h = dotSize * rows + gap * (rows - 1)
    Canvas(modifier.size(w, h)) {
        val d = dotSize.toPx()
        val step = d + gap.toPx()
        for (c in 0 until columns) {
            val level = if (playing) levels[c].value else 0.15f
            val lit = (level * rows).roundToInt().coerceIn(1, rows)
            for (r in 0 until rows) {
                val on = (rows - r) <= lit
                drawCircle(
                    if (on) color else color.copy(alpha = 0.22f),
                    d / 2,
                    Offset(c * step + d / 2, r * step + d / 2),
                )
            }
        }
    }
}

fun Modifier.dotMatrixReveal(progress: () -> Float, cell: Dp = 6.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val p = progress()
        if (p >= 1f) return@drawWithContent
        val s = cell.toPx()
        val mask = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(0f, 0f, size.width, size.height))
            var y = s / 2
            while (y < size.height + s) {
                val local = (p * 1.6f - (y / size.height) * 0.6f).coerceIn(0f, 1f)
                val r = s * 0.5f * local
                if (r > 0.2f) {
                    var x = s / 2
                    while (x < size.width + s) {
                        addOval(Rect(Offset(x, y), r))
                        x += s
                    }
                }
                y += s
            }
        }
        drawPath(mask, Color.Black, blendMode = BlendMode.DstOut)
    }

@Composable
fun DotReveal(enabled: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (!enabled) {
        Box(modifier) { content() }
        return
    }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(460, easing = LinearEasing)) }
    Box(modifier.dotMatrixReveal({ reveal.value })) { content() }
}
