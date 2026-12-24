package com.balloonvpn.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonMark
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.ProgressBar
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.model.Quality
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.Subscription
import com.balloonvpn.core.model.SubscriptionState
import com.balloonvpn.core.model.Tier
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.delay

/** The time, refreshed every [every] milliseconds while it is on screen. */
@Composable
fun rememberNow(every: Long = 30_000): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(every) {
        while (true) {
            now = System.currentTimeMillis()
            delay(every - now % every.coerceAtMost(1_000))
        }
    }
    return now
}

/** A dark card with a light in one corner and the brand mark, used for subscriptions and the wallet. */
@Composable
fun GradientCard(modifier: Modifier = Modifier, dim: Boolean = false, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val c = Balloon.colors
    val start = if (dim) Color(0xFF1A2030) else c.cardStart
    val end = if (dim) Color(0xFF2C3448) else c.cardEnd
    Box(
        modifier.fillMaxWidth().then(if (onClick != null) Modifier.tap(shrink = .985f, onClick = onClick) else Modifier).clip(Dimens.card)
            .background(Brush.linearGradient(listOf(start, end)))
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .16f), Color.Transparent), Offset(size.width * .92f, 0f), size.width * .55f), size.width * .55f, Offset(size.width * .92f, 0f))
                drawCircle(Color.White.copy(alpha = .05f), size.width * .36f, Offset(size.width * .06f, size.height * 1.15f))
            }
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .22f), Color.White.copy(alpha = .05f))), Dimens.card),
    ) {
        Icon(BalloonMark, null, Modifier.align(Alignment.BottomEnd).size(132.dp).offset(24.dp, 30.dp).graphicsLayer { alpha = .08f }, tint = Color.White)
        content()
    }
}

/** The subscription at a glance: name, what is left of it and until when. */
@Composable
fun SubscriptionCard(
    sub: Subscription,
    now: Long,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    showId: Boolean = false,
    onClick: (() -> Unit)? = null,
    onRenew: (() -> Unit)? = null,
) {
    val f = fmt
    val white = Color.White
    val soft = Color(0xFFC3D2F5)
    GradientCard(modifier, dim = !sub.usable, onClick = onClick) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(sub.name, style = Balloon.type.section, color = white, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(sub.tier.subscriptionWords), style = Balloon.type.caption, color = soft)
                        if (showId) Text(sub.id.uppercase(), style = Balloon.type.tech.copy(fontSize = Balloon.type.caption.fontSize), color = soft.copy(alpha = .75f))
                    }
                }
                if (active) LightPill(stringResource(R.string.sub_active_badge), Color(0xFF7CF2C6))
                else if (sub.state != SubscriptionState.ACTIVE) LightPill(stringResource(sub.state.words), if (sub.state == SubscriptionState.LIMITED || sub.state == SubscriptionState.PENDING_ACTIVATION) Color(0xFFFFD66B) else Color(0xFFFF9DAE))
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(f.decimal(sub.remaining.gigabytes), style = Balloon.type.display.copy(lineHeight = Balloon.type.display.fontSize * 1.15), color = white)
                Text(stringResource(R.string.sub_left_of, stringResource(R.string.unit_gb), f.size(sub.total)), Modifier.weight(1f).padding(bottom = 5.dp), style = Balloon.type.secondary, color = soft)
            }
            ProgressBar(sub.remainingFraction, color = if (sub.remainingFraction < .15f) Color(0xFFFFD66B) else Color(0xFF9CD2FF), track = white.copy(alpha = .16f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(BalloonIcons.Calendar, null, Modifier.size(18.dp), tint = soft)
                val days = sub.daysLeft(now)
                Text(if (days > 0) f.plural(R.plurals.days_left, days) else stringResource(R.string.state_expired), Modifier.weight(1f).padding(horizontal = 7.dp), style = Balloon.type.secondary, color = white)
                if (onRenew != null) {
                    Box(Modifier.tap(onClick = onRenew).clip(Dimens.chip).background(white).padding(horizontal = 18.dp, vertical = 9.dp)) {
                        Text(stringResource(R.string.sub_renew), style = Balloon.type.secondary.copy(fontWeight = FontWeight.Bold), color = Balloon.colors.cardStart)
                    }
                }
            }
        }
    }
}

/** A label on a card that is dark in both themes. */
@Composable
fun LightPill(text: String, color: Color) = Text(
    text, Modifier.clip(Dimens.chip).background(color.copy(alpha = .18f)).border(1.dp, color.copy(alpha = .35f), Dimens.chip).padding(horizontal = 11.dp, vertical = 3.dp),
    style = Balloon.type.caption.copy(fontWeight = FontWeight.Bold), color = color, maxLines = 1,
)

/** Four bars, a colour and a word: never the colour alone. */
@Composable
fun QualityMark(quality: Quality, modifier: Modifier = Modifier, word: Boolean = false, height: Dp = 14.dp) {
    val color = quality.color
    val rest = Balloon.colors.text3.copy(alpha = .45f)
    val label = stringResource(quality.words)
    Row(modifier.semantics(mergeDescendants = true) { if (!word) contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(height * 1.25f, height)) {
            val on = when (quality) { Quality.EXCELLENT -> 4; Quality.GOOD -> 3; Quality.FAIR -> 2; Quality.POOR -> 1; Quality.UNKNOWN -> 0 }
            val w = size.width / 6
            for (i in 0 until 4) {
                val h = size.height * (.34f + .22f * i)
                drawRoundRect(if (i < on) color else rest, Offset(i * w * 1.6f, size.height - h), Size(w, h), CornerRadius(w / 2))
            }
        }
        if (word) Text(label, style = Balloon.type.caption.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

/** 48 ms, or a dash when nobody has measured it. */
@Composable
fun PingText(server: Server, modifier: Modifier = Modifier) {
    Text(server.pingMs?.let { "$it ms" } ?: "—", modifier, style = Balloon.type.tech.copy(fontWeight = FontWeight.Bold), color = server.quality.color, maxLines = 1)
}

@Composable
fun TierPill(tier: Tier, modifier: Modifier = Modifier) = Pill(stringResource(tier.words), if (tier == Tier.VIP) Balloon.colors.gold else Balloon.colors.primary2, modifier)

/** Black on white in both themes, because scanners expect it. */
@Composable
fun QrCode(text: String, modifier: Modifier = Modifier) {
    val matrix = remember(text) { QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0)) }
    val label = stringResource(R.string.qr_label)
    Canvas(modifier.clip(Dimens.cardSmall).background(Color.White).padding(18.dp).semantics { contentDescription = label }) {
        val cell = size.minDimension / matrix.width
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) drawRect(Color(0xFF0B1020), Offset(x * cell, y * cell), Size(cell + .6f, cell + .6f))
        }
    }
}

/** The label that stays on everything that is only played. */
@Composable
fun DemoTag(modifier: Modifier = Modifier, text: String = stringResource(R.string.demo_tag), color: Color = Balloon.colors.gold) {
    if (LocalDemo.current.enabled) Pill(text, color, modifier)
}

@Composable
fun RetryPanel(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(BalloonIcons.WifiOff, null, Modifier.size(36.dp), tint = Balloon.colors.text2)
        Text(message, style = Balloon.type.body, color = Balloon.colors.text2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        BalloonButton(stringResource(R.string.retry), onRetry, kind = ButtonKind.SOFT, compact = true, icon = BalloonIcons.Refresh)
    }
}
