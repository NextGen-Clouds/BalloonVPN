package com.balloonvpn.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.theme.Balloon
import kotlin.math.max

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, height: Dp = 8.dp, color: Color? = null, track: Color = Balloon.colors.text.copy(alpha = .10f)) {
    val c = Balloon.colors
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), Balloon.motion.slow(700), label = "progress")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(track).semantics { progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f) }) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(CircleShape).background(if (color != null) Brush.linearGradient(listOf(color, color)) else Brush.horizontalGradient(listOf(c.primary, c.light))))
    }
}

/** The part that is left, as a ring. What goes in the middle is up to the caller. */
@Composable
fun Ring(fraction: Float, modifier: Modifier = Modifier, stroke: Dp = 14.dp, from: Color = Balloon.colors.primary, to: Color = Balloon.colors.light, content: @Composable BoxScope.() -> Unit) {
    val c = Balloon.colors
    val grown = remember { Animatable(0f) }
    val motion = Balloon.motion
    LaunchedEffect(fraction) { grown.animateTo(fraction.coerceIn(0f, 1f), motion.slow(900)) }
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = stroke.toPx()
            val box = Size(size.width - w, size.height - w)
            val at = Offset(w / 2, w / 2)
            drawArc(c.text.copy(alpha = .07f), 0f, 360f, false, at, box, style = Stroke(w))
            if (grown.value > .004f) rotate(-90f) {
                drawArc(Brush.sweepGradient(0f to from, grown.value.coerceAtLeast(.05f) to to, 1f to to), 0f, 360f * grown.value, false, at, box, style = Stroke(w * 1.7f, cap = StrokeCap.Round), alpha = .13f)
                drawArc(Brush.sweepGradient(0f to from, grown.value.coerceAtLeast(.05f) to to, 1f to to), 1f, (360f * grown.value - 1f).coerceAtLeast(.1f), false, at, box, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

/** Two stacked amounts for each bar. A tap on a bar selects it. */
@Composable
fun Bars(values: List<Pair<Float, Float>>, selected: Int?, onSelect: (Int?) -> Unit, label: String, modifier: Modifier = Modifier) {
    val c = Balloon.colors
    val grown = remember { Animatable(0f) }
    val motion = Balloon.motion
    val haptics = Balloon.haptics
    LaunchedEffect(values) { grown.snapTo(0f); grown.animateTo(1f, motion.slow(650)) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(
        modifier.fillMaxWidth().semantics { contentDescription = label }.pointerInput(values, rtl) {
            detectTapGestures { at ->
                val x = if (rtl) size.width - at.x else at.x
                val i = (x / size.width * values.size).toInt().coerceIn(0, values.lastIndex)
                haptics.tick()
                onSelect(i.takeIf { it != selected })
            }
        },
    ) {
        if (values.isEmpty()) return@Canvas
        val top = max(values.maxOf { it.first + it.second }, .0001f)
        for (i in 1..3) drawLine(c.border, Offset(0f, size.height * i / 4), Offset(size.width, size.height * i / 4), 1.dp.toPx())
        val slot = size.width / values.size
        val w = (slot * .62f).coerceAtMost(26.dp.toPx())
        values.forEachIndexed { i, (down, up) ->
            val cx = slot * (i + .5f)
            val x = (if (rtl) size.width - cx else cx) - w / 2
            val dim = if (selected == null || selected == i) 1f else .32f
            val hDown = (size.height * down / top * grown.value).coerceAtLeast(if (down > 0) 3f else 0f)
            val hUp = size.height * up / top * grown.value
            val r = CornerRadius(w * .32f)
            if (hUp > 1f) drawRoundRect(c.light, Offset(x, size.height - hDown - hUp), Size(w, hUp + (if (hDown > w) w * .5f else 0f)), r, alpha = dim)
            drawRoundRect(Brush.verticalGradient(listOf(c.primary2, c.primary), size.height - hDown, size.height), Offset(x, size.height - hDown), Size(w, hDown), r, alpha = dim)
        }
    }
}

/** The last seconds of the download speed. */
@Composable
fun Sparkline(values: List<Long>, modifier: Modifier = Modifier, color: Color = Balloon.colors.primary2) {
    val line = remember { Path() }
    val area = remember { Path() }
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val top = values.max().coerceAtLeast(1).toFloat()
        line.rewind()
        val step = size.width / (values.size - 1)
        fun y(i: Int) = size.height * (1 - .9f * values[i] / top)
        line.moveTo(0f, y(0))
        for (i in 1 until values.size) line.cubicTo(step * (i - .5f), y(i - 1), step * (i - .5f), y(i), step * i, y(i))
        area.rewind()
        area.addPath(line)
        area.lineTo(size.width, size.height)
        area.lineTo(0f, size.height)
        area.close()
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = .28f), Color.Transparent)))
        drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
