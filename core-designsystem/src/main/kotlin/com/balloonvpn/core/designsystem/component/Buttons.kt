package com.balloonvpn.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens

enum class ButtonKind { PRIMARY, SOFT, OUTLINE, QUIET, DANGER, GOLD }

@Composable
fun BalloonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
) {
    val c = Balloon.colors
    val shape = if (compact) RoundedCornerShape(14.dp) else Dimens.button
    val ink = when (kind) {
        ButtonKind.PRIMARY -> c.onPrimary
        ButtonKind.GOLD -> Color(0xFF2A1D00)
        ButtonKind.DANGER -> c.error
        ButtonKind.SOFT -> if (c.dark) c.light else c.primary
        else -> c.text
    }
    val fill = when (kind) {
        ButtonKind.PRIMARY -> Brush.linearGradient(listOf(c.primary, c.primary2))
        ButtonKind.GOLD -> Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFF6BD43)))
        ButtonKind.SOFT -> Brush.linearGradient(listOf(c.primary.copy(alpha = .16f), c.primary.copy(alpha = .11f)))
        ButtonKind.DANGER -> Brush.linearGradient(listOf(c.error.copy(alpha = .15f), c.error.copy(alpha = .10f)))
        else -> null
    }
    val lit = kind == ButtonKind.PRIMARY && enabled && !compact
    Box(
        modifier
            .alpha(if (enabled) 1f else .42f)
            .drawBehind {
                if (lit) {
                    // a round light pressed flat, so that it fades out on every side
                    val middle = Offset(size.width / 2, size.height * .9f)
                    val wide = size.width * .54f
                    scale(1f, size.height * .72f / wide, middle) {
                        drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = if (c.dark) .5f else .38f), c.primary.copy(alpha = if (c.dark) .16f else .12f), Color.Transparent), middle, wide), wide, middle)
                    }
                }
            }
            .tap(enabled = enabled && !loading, onClick = onClick)
            .clip(shape)
            .then(if (fill != null) Modifier.background(fill) else Modifier)
            .then(if (kind == ButtonKind.OUTLINE) Modifier.border(1.dp, c.border, shape) else Modifier)
            .heightIn(min = if (compact) 40.dp else Dimens.buttonHeight)
            .padding(horizontal = if (compact) 16.dp else 20.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(loading, transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(120)) }, label = "loading") { busy ->
            Box(contentAlignment = Alignment.Center) {
                if (busy) {
                    Spinner(ink, 22.dp)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (icon != null) Icon(icon, null, Modifier.size(if (compact) 18.dp else 21.dp), tint = ink)
                        Text(
                            text, style = if (compact) Balloon.type.secondary.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) else Balloon.type.button,
                            color = ink, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Spinner(color: Color = Balloon.colors.primary2, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    val turn by rememberInfiniteTransition(label = "spin").animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "turn")
    Canvas(modifier.size(size)) {
        val w = this.size.minDimension * .12f
        drawArc(color.copy(alpha = .2f), 0f, 360f, false, Offset(w, w), androidx.compose.ui.geometry.Size(this.size.width - 2 * w, this.size.height - 2 * w), style = Stroke(w))
        drawArc(color, turn, 96f, false, Offset(w, w), androidx.compose.ui.geometry.Size(this.size.width - 2 * w, this.size.height - 2 * w), style = Stroke(w, cap = StrokeCap.Round))
    }
}

/** A round button with nothing but an icon. [label] is what a screen reader says. */
@Composable
fun IconTap(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Balloon.colors.text,
    filled: Boolean = true,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    badge: Boolean = false,
) {
    val c = Balloon.colors
    Box(modifier.defaultMinSize(Dimens.touch, Dimens.touch).semantics { contentDescription = label }.tap(enabled = enabled, shrink = .9f, onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(size).then(if (filled) Modifier.clip(CircleShape).background(c.elevated).border(1.dp, c.border, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, Modifier.size(22.dp).alpha(if (enabled) 1f else .4f), tint = tint) }
        if (badge) Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(9.dp).clip(CircleShape).background(c.background).padding(1.5.dp).clip(CircleShape).background(c.error))
    }
}

@Composable
fun BalloonSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, label: String? = null) {
    val c = Balloon.colors
    val t by androidx.compose.animation.core.animateFloatAsState(if (checked) 1f else 0f, Balloon.motion.press(), label = "switch")
    val haptics = Balloon.haptics
    val toggle = if (onChange == null) Modifier else Modifier.switchable(checked) { haptics.tick(); onChange(it) }
    Canvas(modifier.then(toggle).then(if (label == null) Modifier else Modifier.semantics { contentDescription = label }).padding(vertical = 8.dp).size(50.dp, 30.dp)) {
        val r = size.height / 2
        val off = if (c.dark) Color(0xFF262E42) else Color(0xFFD3DAE8)
        drawRoundRect(androidx.compose.ui.graphics.lerp(off, c.primary, t.coerceIn(0f, 1f)), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r))
        val from = r
        val to = size.width - r
        val x = from + (to - from) * t
        val cx = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - x else x
        drawCircle(Color.White, r * .74f, Offset(cx, r))
    }
}

private fun Modifier.switchable(checked: Boolean, onChange: (Boolean) -> Unit) =
    toggleable(value = checked, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = onChange)

@Composable
fun Tick(checked: Boolean, modifier: Modifier = Modifier, round: Boolean = false) {
    val c = Balloon.colors
    val t by androidx.compose.animation.core.animateFloatAsState(if (checked) 1f else 0f, Balloon.motion.press(), label = "tick")
    val shape = if (round) CircleShape else RoundedCornerShape(8.dp)
    Box(modifier.size(24.dp).clip(shape).border(1.5.dp, if (checked) c.primary else c.text3, shape).background(c.primary.copy(alpha = t.coerceIn(0f, 1f))), contentAlignment = Alignment.Center) {
        Icon(com.balloonvpn.core.designsystem.icon.BalloonIcons.Check, null, Modifier.size(16.dp).alpha(t.coerceIn(0f, 1f)), tint = c.onPrimary)
    }
}
