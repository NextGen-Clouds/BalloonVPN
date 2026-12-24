package com.balloonvpn.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.buddy.BuddyStyle
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens

/** The night sky behind every screen, with one quiet light above. */
@Composable
fun Modifier.sky(glow: Color = Balloon.colors.primary, strength: Float = 1f): Modifier {
    val c = Balloon.colors
    return drawBehind {
        drawRect(Brush.verticalGradient(listOf(c.background2, c.background), 0f, size.height * .6f))
        val r = size.width * .95f
        drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = (if (c.dark) .13f else .10f) * strength), Color.Transparent), Offset(size.width / 2, -r * .15f), r), r, Offset(size.width / 2, -r * .15f))
    }
}

/** A card. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    label: String? = null,
    shape: Shape = Dimens.card,
    glow: Color? = null,
    fill: Brush? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    spacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Balloon.colors
    val surface = fill ?: Brush.verticalGradient(listOf(if (c.dark) c.elevated else c.card, c.card))
    val edge = if (glow != null) Brush.verticalGradient(listOf(glow.copy(alpha = .95f), glow.copy(alpha = .35f)))
    else Brush.verticalGradient(listOf(if (c.dark) c.sheen.copy(alpha = .10f) else c.border, c.border.copy(alpha = c.border.alpha * .7f)))
    Column(
        modifier
            .then(if (glow != null) Modifier.drawBehind {
                drawRoundRect(
                    Brush.radialGradient(listOf(glow.copy(alpha = if (c.dark) .28f else .18f), Color.Transparent), center, size.maxDimension * .62f),
                    Offset(-14.dp.toPx(), -14.dp.toPx()), androidx.compose.ui.geometry.Size(size.width + 28.dp.toPx(), size.height + 28.dp.toPx()),
                    androidx.compose.ui.geometry.CornerRadius(38.dp.toPx()),
                )
            } else Modifier)
            .then(if (onClick != null) Modifier.tap(label = label, shrink = .985f, onClick = onClick) else Modifier)
            .clip(shape)
            .background(surface)
            .border(if (glow != null) 1.4.dp else 1.dp, edge, shape)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** Title, way back and actions of an inner screen, over a page that scrolls. */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)?,
    backLabel: String,
    modifier: Modifier = Modifier,
    glow: Color = Balloon.colors.primary,
    actions: @Composable RowScope.() -> Unit = {},
    bottom: (@Composable BoxScope.() -> Unit)? = null,
    scrolls: Boolean = true,
    spacing: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().sky(glow).statusBarsPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar(title, onBack, backLabel, Modifier.widthIn(max = Dimens.maxWidth), actions)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = Dimens.maxWidth).fillMaxSize()
                    .then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = Dimens.margin)
                    .then(if (scrolls) Modifier.padding(top = 8.dp, bottom = if (bottom == null) 32.dp else 16.dp).then(if (bottom == null) Modifier.navigationBarsPadding() else Modifier) else Modifier),
                verticalArrangement = Arrangement.spacedBy(spacing),
                content = content,
            )
        }
        if (bottom != null) {
            val c = Balloon.colors
            Box(
                Modifier.fillMaxWidth().drawBehind { drawRect(Brush.verticalGradient(listOf(c.background.copy(alpha = 0f), c.background)), Offset(0f, -28.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 28.dp.toPx())); drawRect(c.background) }
                    .navigationBarsPadding().padding(start = Dimens.margin, end = Dimens.margin, top = 8.dp, bottom = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.widthIn(max = Dimens.maxWidth).fillMaxWidth(), content = bottom) }
        }
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, backLabel: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconTap(BalloonIcons.Back, backLabel, onBack) else Spacer(Modifier.size(6.dp))
        Text(
            title, Modifier.weight(1f).padding(horizontal = 10.dp).semantics { heading() },
            style = Balloon.type.subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f).semantics { heading() }, style = Balloon.type.section)
        if (action != null) {
            Text(action, Modifier.tap(onClick = onAction).padding(horizontal = 8.dp, vertical = 10.dp), style = Balloon.type.secondary, color = Balloon.colors.primary2)
        }
    }
}

/** A line of a menu or a settings list. */
@Composable
fun Line(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    detail: String? = null,
    value: String? = null,
    tint: Color? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    arrow: Boolean = onClick != null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = Balloon.colors
    val ink = tint ?: c.text
    Row(
        modifier.fillMaxWidth().then(if (onClick != null) Modifier.tap(enabled = enabled, shrink = .985f, onClick = onClick) else Modifier)
            .heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) IconBubble(icon, tint ?: c.primary2)
        Column(Modifier.weight(1f)) {
            Text(title, style = Balloon.type.body, color = if (enabled) ink else c.text3)
            if (detail != null) Text(detail, style = Balloon.type.caption, color = c.text2)
        }
        if (value != null) Text(value, style = Balloon.type.secondary, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp))
        trailing?.invoke()
        if (arrow) Icon(BalloonIcons.Forward, null, Modifier.size(18.dp), tint = c.text3)
    }
}

@Composable
fun IconBubble(icon: ImageVector, tint: Color = Balloon.colors.primary2, size: Dp = 38.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(RoundedCornerShape(size * .34f)).background(tint.copy(alpha = if (Balloon.colors.dark) .13f else .10f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(size * .54f), tint = tint)
    }
}

/** Lines that belong together. */
@Composable
fun LineGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Panel(modifier.fillMaxWidth(), padding = PaddingValues(vertical = 6.dp), content = content)
}

@Composable
fun Hairline(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Balloon.colors.border))

@Composable
fun Pill(text: String, color: Color = Balloon.colors.primary2, modifier: Modifier = Modifier, icon: ImageVector? = null, solid: Boolean = false) {
    val c = Balloon.colors
    Row(
        modifier.clip(CircleShape).background(if (solid) color else color.copy(alpha = if (c.dark) .15f else .11f)).padding(horizontal = 10.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (solid) c.onPrimary else color
        if (icon != null) Icon(icon, null, Modifier.size(14.dp), tint = ink)
        Text(text, style = Balloon.type.caption.copy(fontWeight = FontWeight.Bold), color = ink, maxLines = 1)
    }
}

/** A grey shape the size of what is coming. */
@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: Shape = Dimens.cardSmall) {
    val c = Balloon.colors
    val base = if (c.dark) c.elevated else c.background2
    if (Balloon.motion.reduced) return Box(modifier.clip(shape).background(base))
    val x by rememberInfiniteTransition(label = "shimmer").animateFloat(-1f, 2f, infiniteRepeatable(tween(1_300, easing = LinearEasing), RepeatMode.Restart), label = "x")
    Box(modifier.clip(shape).background(base).drawWithContent {
        drawContent()
        drawRect(Brush.linearGradient(listOf(Color.Transparent, c.text.copy(alpha = .07f), Color.Transparent), Offset(size.width * x, 0f), Offset(size.width * (x + .7f), size.height)))
    })
}

@Composable
fun SkeletonList(rows: Int = 4, height: Dp = 92.dp) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    repeat(rows) { Skeleton(Modifier.fillMaxWidth().height(height)) }
}

/** Nothing here, something failed, or something is missing: Buddy, a sentence and the way out. */
@Composable
fun StatePanel(
    mood: BuddyMood,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    second: String? = null,
    onSecond: () -> Unit = {},
    style: BuddyStyle = BuddyStyle(),
    buddySize: Dp = 200.dp,
) {
    Column(modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Buddy(mood, Modifier.size(buddySize), style)
        Text(title, style = Balloon.type.subtitle, textAlign = TextAlign.Center)
        Text(text, Modifier.padding(top = 6.dp).widthIn(max = 320.dp), style = Balloon.type.secondary, color = Balloon.colors.text2, textAlign = TextAlign.Center)
        if (action != null) BalloonButton(action, onAction, Modifier.padding(top = 20.dp).widthIn(min = 200.dp))
        if (second != null) BalloonButton(second, onSecond, Modifier.padding(top = 4.dp), kind = ButtonKind.QUIET)
    }
}

/** A sentence that needs to be noticed: demo labels, stale data, warnings. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier, icon: ImageVector = BalloonIcons.Info, color: Color = Balloon.colors.primary2, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().clip(Dimens.cardSmall).background(color.copy(alpha = if (Balloon.colors.dark) .10f else .08f)).border(1.dp, color.copy(alpha = .22f), Dimens.cardSmall).padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = color)
        Text(text, Modifier.weight(1f), style = Balloon.type.secondary, color = Balloon.colors.text)
        if (action != null) Text(action, Modifier.tap(onClick = onAction).padding(6.dp), style = Balloon.type.secondary.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

/** A phone too thin for everything a normal one shows in a row. */
val narrow: Boolean
    @Composable get() = LocalWindowInfo.current.containerDpSize.width < 360.dp
