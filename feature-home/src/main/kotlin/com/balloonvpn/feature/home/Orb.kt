package com.balloonvpn.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.buddy.BuddyStyle
import com.balloonvpn.core.designsystem.buddy.rememberSeconds
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.busyOrOn
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The heart of the app: Buddy inside his circle, held by a string to the power button. The whole
 * circle is one target. [size] is the width of the circle; the rings reach a little further.
 */
@Composable
fun Orb(vpn: VpnState, mood: BuddyMood, style: BuddyStyle, size: Dp, label: String, status: String, action: String, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val c = Balloon.colors
    val motion = Balloon.motion
    val haptics = Balloon.haptics
    val working = vpn is VpnState.Preparing || vpn is VpnState.Connecting || vpn is VpnState.Reconnecting
    val on = vpn is VpnState.Connected
    val broken = vpn is VpnState.Error

    // a short tremble when it starts, a clear one when it is really there
    var before by remember { mutableStateOf(vpn::class) }
    LaunchedEffect(vpn::class) {
        if (before != vpn::class) when (vpn) {
            is VpnState.Preparing -> haptics.tick()
            is VpnState.Connected -> haptics.success()
            is VpnState.Error -> haptics.reject()
            else -> Unit
        }
        before = vpn::class
    }

    val light by animateFloatAsState(if (on) 1f else if (working) .62f else .24f, tween(700), label = "light")
    val busy by animateFloatAsState(if (working) 1f else 0f, tween(500), label = "busy")
    val lifted by animateFloatAsState(if (on) 1f else 0f, tween(900), label = "lifted")
    val ring by animateColorAsState(if (on) c.success else if (broken) c.error else c.primary2, tween(600), label = "ring")
    val seconds = rememberSeconds(!motion.reduced && (working || on))
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !motion.reduced) .965f else 1f, motion.press(), label = "press")
    val string = remember { Path() }

    Box(
        modifier.size(size * 1.36f, size * 1.30f).graphicsLayer { scaleX = scale; scaleY = scale },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.toPx() / 2
            val s = seconds.value
            drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = (if (c.dark) .50f else .34f) * light), c.primary.copy(alpha = .12f * light), Color.Transparent), center, r * 1.36f), r * 1.36f)
            for (i in 0..2) {
                val rr = r * (1.05f + i * .115f)
                val outer = i == 2
                val base = if (outer && (on || broken)) ring else c.primary2
                val alpha = (if (c.dark) .20f else .28f) - i * .05f + light * .14f
                drawCircle(base.copy(alpha = if (outer && on) .85f else alpha.coerceIn(.06f, 1f)), rr, style = Stroke((if (outer && on) 2f else 1.2f).dp.toPx()))
                if (busy > .01f) {
                    val turn = s * (70f + i * 34f) * (if (i % 2 == 0) 1 else -1) + i * 120f
                    drawArc(
                        Brush.sweepGradient(listOf(Color.Transparent, c.light.copy(alpha = busy)), center), turn, 78f, false,
                        center - Offset(rr, rr), Size(rr * 2, rr * 2), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                    val a = ((turn + 78f) * PI / 180).toFloat()
                    drawCircle(Color.White.copy(alpha = busy), 2.4.dp.toPx(), center + Offset(cos(a) * rr, sin(a) * rr))
                }
            }
            if (!motion.reduced && (busy > .01f || lifted > .01f)) for (i in 0 until 22) {
                val seed = i * 2.399f
                if (working) {
                    // towards the middle while a route is being looked for
                    val t = (s * (.34f + i % 5 * .05f) + i * .137f) % 1f
                    val d = r * (1.34f - .62f * t)
                    drawCircle(c.light.copy(alpha = busy * sin(t * PI.toFloat()) * .9f), (1.2f + i % 3 * .7f).dp.toPx(), center + Offset(cos(seed) * d, sin(seed) * d))
                } else {
                    // upwards once it is there
                    val t = (s * (.12f + i % 5 * .025f) + i * .137f) % 1f
                    val x = cos(seed) * r * 1.05f
                    drawCircle(c.light.copy(alpha = lifted * sin(t * PI.toFloat()) * .7f), (1.1f + i % 3 * .7f).dp.toPx(), Offset(center.x + x + sin(s + i) * 6f, center.y + r * (1.0f - 2.0f * t)))
                }
            }
            // the glass disc
            val top = if (c.dark) lerp(Color(0xFF141C33), Color(0xFF173374), light) else lerp(Color(0xFFFFFFFF), Color(0xFFD5E4FF), light)
            val low = if (c.dark) lerp(Color(0xFF0B0F1B), Color(0xFF0D1838), light) else lerp(Color(0xFFE4ECFB), Color(0xFFB9D0FF), light)
            drawCircle(Brush.verticalGradient(listOf(top, low), center.y - r, center.y + r), r)
            drawCircle(Brush.radialGradient(listOf(c.light.copy(alpha = .26f * light), Color.Transparent), center + Offset(0f, r * .55f), r), r)
            drawCircle(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.dark) .28f else .9f), Color.White.copy(alpha = .03f)), center.y - r, center.y + r), r, style = Stroke(1.2.dp.toPx()))
            // the string: loose while he sits, tight when he flies
            val end = center + Offset(0f, r * .90f)
            val start = center + Offset(0f, r * (.62f - .18f * lifted))
            val slack = (1 - lifted) * r * .16f
            string.rewind()
            string.moveTo(start.x, start.y)
            string.cubicTo(start.x + slack, start.y + (end.y - start.y) * .3f, end.x - slack * 1.6f, start.y + (end.y - start.y) * .7f, end.x, end.y)
            drawPath(string, c.light.copy(alpha = .30f + .4f * light), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        }
        Buddy(mood, Modifier.size(size * 1.06f).offset(y = size * -.045f), style)
        // half of the button hangs out of the circle and has to answer as well
        PowerMark(vpn, ring, Modifier.align(Alignment.Center).offset(y = size * .5f).clearAndSetSemantics { }.clickable(source, null) { haptics.press(); onTap() })
        Box(
            Modifier.size(size).clip(CircleShape)
                .semantics { contentDescription = label; stateDescription = status }
                .clickable(source, null, onClickLabel = action, role = Role.Button) { haptics.press(); onTap() },
        )
    }
}

@Composable
private fun PowerMark(vpn: VpnState, ring: Color, modifier: Modifier) {
    val c = Balloon.colors
    val busy = vpn.busyOrOn && vpn !is VpnState.Connected
    val fill by animateColorAsState(if (vpn is VpnState.Connected) c.success else if (vpn is VpnState.Error) c.error else c.primary, tween(500), label = "fill")
    Box(modifier.size(54.dp).clip(CircleShape).background(c.background).border(1.dp, ring.copy(alpha = .5f), CircleShape), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(lerp(fill, Color.White, .14f), fill))),
            contentAlignment = Alignment.Center,
        ) { Icon(if (busy) BalloonIcons.Close else BalloonIcons.Power, null, Modifier.size(21.dp), tint = if (vpn is VpnState.Connected && c.dark) Color(0xFF04271A) else Color.White) }
    }
}
