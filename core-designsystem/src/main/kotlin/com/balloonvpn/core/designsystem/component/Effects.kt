package com.balloonvpn.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.R
import com.balloonvpn.core.designsystem.buddy.BuddyImages
import com.balloonvpn.core.designsystem.buddy.rememberPicture
import com.balloonvpn.core.designsystem.buddy.rememberSeconds
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

internal val coinFrames = listOf(
    R.drawable.prop_coin_00, R.drawable.prop_coin_01, R.drawable.prop_coin_02, R.drawable.prop_coin_03, R.drawable.prop_coin_04, R.drawable.prop_coin_05,
    R.drawable.prop_coin_06, R.drawable.prop_coin_07, R.drawable.prop_coin_08, R.drawable.prop_coin_09, R.drawable.prop_coin_10, R.drawable.prop_coin_11,
)

/** A picture from the 3D set, fitted into the space it gets. */
@Composable
fun Picture(id: Int, modifier: Modifier = Modifier, alpha: Float = 1f) {
    val image = rememberPicture(id)
    Canvas(modifier) { image?.let { fit(it, size, alpha) } }
}

private fun DrawScope.fit(image: ImageBitmap, box: Size, alpha: Float = 1f) {
    val k = minOf(box.width / image.width, box.height / image.height)
    val w = image.width * k
    val h = image.height * k
    drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(((box.width - w) / 2).roundToInt(), ((box.height - h) / 2).roundToInt()), IntSize(w.roundToInt(), h.roundToInt()), alpha)
}

/** The 3D coin. It turns when [spin] is on. */
@Composable
fun CoinPicture(size: Dp, modifier: Modifier = Modifier, spin: Boolean = false) {
    val turning = spin && !Balloon.motion.reduced
    if (!turning) return Picture(R.drawable.prop_coin_00, modifier.size(size))
    val seconds = rememberSeconds(true)
    val resources = LocalResources.current
    Canvas(modifier.size(size)) {
        val f = (seconds.value * 11f).toInt()
        // a turn, then a rest facing the reader
        val frame = (f % 40).let { if (it < 24) it % 12 else 0 }
        fit(BuddyImages.decode(resources, coinFrames[frame]), this.size)
    }
}

private class Bit(random: Random, val coin: Boolean) {
    val angle = random.nextDouble(PI * 1.12, PI * 1.88).toFloat()
    val speed = random.nextDouble(.55, 1.25).toFloat()
    val spin = random.nextDouble(-540.0, 540.0).toFloat()
    val size = random.nextDouble(.7, 1.3).toFloat()
    val tone = random.nextInt(5)
    val phase = random.nextInt(12)
    val delay = random.nextFloat() * .12f
}

/** Confetti, or golden coins, thrown once each time [play] grows. */
@Composable
fun Burst(play: Int, modifier: Modifier = Modifier, coins: Boolean = false, amount: Int = if (coins) 16 else 46) {
    if (Balloon.motion.reduced) return
    val t = remember { Animatable(1f) }
    val bits = remember(play) { val r = Random(play * 31 + 5); List(amount) { Bit(r, coins) } }
    LaunchedEffect(play) {
        if (play > 0) {
            t.snapTo(0f)
            t.animateTo(1f, tween(if (coins) 1_500 else 1_900, easing = LinearEasing))
        }
    }
    val resources = LocalResources.current
    val c = Balloon.colors
    val tones = listOf(c.primary2, c.light, Color(0xFF9B5CFF), c.success, c.gold)
    Canvas(modifier.fillMaxSize().clearAndSetSemantics { }) {
        val now = t.value
        if (now <= 0f || now >= 1f) return@Canvas
        val from = Offset(size.width / 2, size.height * .62f)
        val reach = size.minDimension * .95f
        bits.forEach { b ->
            val life = ((now - b.delay) / (1 - b.delay)).coerceIn(0f, 1f)
            if (life <= 0f) return@forEach
            val out = 1 - (1 - life) * (1 - life)
            val x = from.x + cos(b.angle) * reach * b.speed * out * .75f
            val y = from.y + sin(b.angle) * reach * b.speed * out + reach * 1.25f * life * life
            val fade = ((1 - life) * 3.2f).coerceIn(0f, 1f)
            if (b.coin) {
                val s = 26.dp.toPx() * b.size
                val image = BuddyImages.decode(resources, coinFrames[(life * 30 + b.phase).toInt() % 12])
                drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset((x - s / 2).roundToInt(), (y - s / 2).roundToInt()), IntSize(s.roundToInt(), s.roundToInt()), fade)
            } else {
                val s = 8.dp.toPx() * b.size
                rotate(b.spin * life, Offset(x, y)) {
                    drawRoundRect(tones[b.tone], Offset(x - s / 2, y - s * .3f), Size(s, s * .6f), androidx.compose.ui.geometry.CornerRadius(s * .16f), alpha = fade)
                }
            }
        }
    }
}

/** The gift box. Its lid flies off when [open] becomes true. */
@Composable
fun GiftBox(open: Boolean, modifier: Modifier = Modifier) {
    val box = rememberPicture(R.drawable.prop_gift_box)
    val lid = rememberPicture(R.drawable.prop_gift_lid)
    val lift = remember { Animatable(if (open) 1f else 0f) }
    val shake = remember { Animatable(0f) }
    val still = Balloon.motion.reduced
    LaunchedEffect(open) {
        if (still) return@LaunchedEffect lift.snapTo(if (open) 1f else 0f)
        if (!open) return@LaunchedEffect lift.snapTo(0f)
        repeat(3) { shake.animateTo(1f, tween(55)); shake.animateTo(-1f, tween(70)) }
        launch { shake.animateTo(0f, tween(60)) }
        lift.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .55f, stiffness = 140f))
    }
    Canvas(modifier) {
        if (box == null || lid == null) return@Canvas
        rotate(shake.value * 3f, Offset(size.width / 2, size.height * .9f)) {
            fit(box, size)
            val up = lift.value
            rotate(-16f * up, Offset(size.width * .3f, size.height * .3f)) {
                drawContext.transform.translate(-size.width * .10f * up, -size.height * .34f * up)
                fit(lid, size)
                drawContext.transform.translate(size.width * .10f * up, size.height * .34f * up)
            }
        }
    }
}

/** The treasure chest of the club. */
@Composable
fun Chest(open: Boolean, modifier: Modifier = Modifier) {
    val pop = remember { Animatable(1f) }
    val still = Balloon.motion.reduced
    LaunchedEffect(open) {
        if (open && !still) {
            pop.snapTo(.86f)
            pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .42f, stiffness = 260f))
        }
    }
    Picture(if (open) R.drawable.prop_chest_open else R.drawable.prop_chest, modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
}

/** Digits roll when the number changes. */
@Composable
fun RollingText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Balloon.colors.text) {
    if (Balloon.motion.reduced) return Text(text, modifier.fitWidth(), style = style, color = color, maxLines = 1, softWrap = false)
    Row(modifier.fitWidth().clearAndSetSemantics { contentDescription = text }) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row {
                text.forEachIndexed { i, ch ->
                    // counted from the end, so a new digit in front does not move the others
                    androidx.compose.runtime.key(text.length - i) {
                        AnimatedContent(ch, transitionSpec = { (slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(200))) togetherWith (slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(140))) }, label = "digit") {
                            Text(it.toString(), style = style, color = color, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Makes one line smaller when it has no room, instead of cutting a number in half. */
fun Modifier.fitWidth(): Modifier = layout { content, limits ->
    val line = content.measure(limits.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val shrink = if (limits.hasBoundedWidth && line.width > limits.maxWidth) limits.maxWidth / line.width.toFloat() else 1f
    layout((line.width * shrink).toInt().coerceAtLeast(limits.minWidth), line.height) {
        line.placeWithLayer(0, 0) { scaleX = shrink; scaleY = shrink; transformOrigin = TransformOrigin(0f, .5f) }
    }
}

/** The page marker of the introduction: the current dot is a bar. */
@Composable
fun PageDots(count: Int, position: Float, modifier: Modifier = Modifier) {
    val c = Balloon.colors
    Row(modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            val near = (1f - kotlin.math.abs(position - i)).coerceIn(0f, 1f)
            Box(Modifier.size(width = 8.dp + 18.dp * near, height = 8.dp).clip(CircleShape).background(androidx.compose.ui.graphics.lerp(c.text3.copy(alpha = .5f), c.primary2, near)))
        }
    }
}

private val flags = mapOf(
    "de" to R.drawable.flag_de, "tr" to R.drawable.flag_tr, "fi" to R.drawable.flag_fi, "nl" to R.drawable.flag_nl, "fr" to R.drawable.flag_fr, "ru" to R.drawable.flag_ru,
    "us" to R.drawable.flag_us, "gb" to R.drawable.flag_gb, "ca" to R.drawable.flag_ca, "se" to R.drawable.flag_se, "ch" to R.drawable.flag_ch, "at" to R.drawable.flag_at,
    "it" to R.drawable.flag_it, "es" to R.drawable.flag_es, "pl" to R.drawable.flag_pl, "ae" to R.drawable.flag_ae, "sg" to R.drawable.flag_sg, "jp" to R.drawable.flag_jp,
    "in" to R.drawable.flag_in, "kr" to R.drawable.flag_kr, "hk" to R.drawable.flag_hk, "au" to R.drawable.flag_au, "br" to R.drawable.flag_br, "ro" to R.drawable.flag_ro,
    "cz" to R.drawable.flag_cz, "dk" to R.drawable.flag_dk, "no" to R.drawable.flag_no, "be" to R.drawable.flag_be, "ie" to R.drawable.flag_ie, "ua" to R.drawable.flag_ua,
    "am" to R.drawable.flag_am, "kz" to R.drawable.flag_kz, "ge" to R.drawable.flag_ge, "az" to R.drawable.flag_az, "lu" to R.drawable.flag_lu,
)

/** The picture of a flag, or null for a country without one. */
fun flagOf(code: String): Int? = flags[code.lowercase()]

@Composable
fun Flag(code: String, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val flag = flagOf(code)
    if (flag != null) return Picture(flag, modifier.size(size).clip(CircleShape))
    Box(modifier.size(size).clip(CircleShape).background(Balloon.colors.primary.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
        Icon(BalloonIcons.Globe, null, Modifier.size(size * .56f), tint = Balloon.colors.primary2)
    }
}

/** Buddy's face for a list or a header, inside a circle. */
@Composable
fun BuddyAvatar(size: Dp, modifier: Modifier = Modifier, style: com.balloonvpn.core.designsystem.buddy.BuddyStyle = com.balloonvpn.core.designsystem.buddy.BuddyStyle(), animate: Boolean = false) {
    val c = Balloon.colors
    Box(modifier.size(size).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.primary.copy(alpha = .42f), c.primary.copy(alpha = .14f))))) {
        com.balloonvpn.core.designsystem.buddy.Buddy(
            com.balloonvpn.core.designsystem.buddy.BuddyMood.CURIOUS, Modifier.offset(y = size * .30f).align(Alignment.Center).padding(0.dp).graphicsLayer { scaleX = 1.42f; scaleY = 1.42f },
            style, shadow = false, animate = animate,
        )
    }
}
