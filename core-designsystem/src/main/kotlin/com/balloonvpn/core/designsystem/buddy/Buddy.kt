package com.balloonvpn.core.designsystem.buddy

import android.content.res.Resources
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.balloonvpn.core.designsystem.R
import com.balloonvpn.core.designsystem.theme.Balloon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** What Buddy is doing. Screens choose a mood, never a pose, so he behaves the same everywhere. */
enum class BuddyMood {
    /** Sitting on the ground, waiting. */
    WAITING,

    /** Getting up from the ground. */
    RISING,

    /** Floating, happy. */
    FLOATING,

    /** Looking around while a new route is found. */
    SEARCHING,
    WORRIED,

    /** Under a small rain cloud: there is no internet. */
    RAINED_ON,

    /** Beside a clock: the subscription ran out. */
    OUT_OF_TIME,

    /** Looking at an empty balloon: the traffic ran out. */
    OUT_OF_AIR,
    WAVING,
    CHEERING,

    /** Behind a laptop: an update is being installed. */
    WORKING,
    SLEEPY,
    HOLDING_CARD,
    HOLDING_BALLOON,
    CURIOUS,
}

data class BuddyStyle(val outfit: String = "classic", val accessory: String? = null, val occasion: String? = null)

private class Pose(
    /** 0 stands, 1 sits. */
    val bend: Float,
    /** How far he is off the ground, in model units. */
    val lift: Float = 0f,
    val left: Float = 0f,
    val right: Float = 0f,
    val openLeft: Boolean = false,
    val openRight: Boolean = false,
    val tilt: Float = 0f,
    val eyes: Eyes = Eyes.OPEN,
    val lookX: Float = 0f,
    val lookY: Float = 0f,
    val brows: Boolean = false,
)

private fun pose(mood: BuddyMood) = when (mood) {
    BuddyMood.WAITING -> Pose(bend = 1f)
    BuddyMood.RISING -> Pose(bend = .15f, lift = .16f, left = 24f, right = 24f, eyes = Eyes.WIDE, lookY = -.03f)
    BuddyMood.FLOATING -> Pose(bend = .32f, lift = .34f, left = 34f, right = 34f, openLeft = true, openRight = true, eyes = Eyes.HAPPY)
    BuddyMood.SEARCHING -> Pose(bend = 0f, lift = .08f, left = 10f, right = 10f, eyes = Eyes.OPEN)
    BuddyMood.WORRIED -> Pose(bend = 0f, left = 14f, right = 14f, tilt = -4f, eyes = Eyes.WORRIED, brows = true)
    BuddyMood.RAINED_ON -> Pose(bend = 1f, tilt = -3f, eyes = Eyes.WORRIED, brows = true, lookY = -.03f)
    BuddyMood.OUT_OF_TIME -> Pose(bend = 1f, tilt = 5f, eyes = Eyes.SLEEPY, lookX = .07f, lookY = .02f)
    BuddyMood.OUT_OF_AIR -> Pose(bend = 1f, tilt = 6f, eyes = Eyes.WORRIED, brows = true, lookX = .08f, lookY = .06f)
    BuddyMood.WAVING -> Pose(bend = 0f, left = 98f, openLeft = true, tilt = 4f, eyes = Eyes.HAPPY)
    BuddyMood.CHEERING -> Pose(bend = 0f, lift = .1f, left = 100f, right = 100f, openLeft = true, openRight = true, eyes = Eyes.HAPPY)
    BuddyMood.WORKING -> Pose(bend = 1f, eyes = Eyes.OPEN, lookY = .07f)
    BuddyMood.SLEEPY -> Pose(bend = 1f, tilt = 7f, eyes = Eyes.CLOSED)
    BuddyMood.HOLDING_CARD -> Pose(bend = 0f, right = 92f, left = 12f, tilt = -4f, eyes = Eyes.HAPPY)
    BuddyMood.HOLDING_BALLOON -> Pose(bend = 0f, right = 96f, left = 30f, openLeft = true, tilt = -5f, eyes = Eyes.HAPPY)
    BuddyMood.CURIOUS -> Pose(bend = 0f, left = 8f, right = 8f, tilt = 6f, eyes = Eyes.OPEN, lookX = .05f)
}

/** A clock for drawing only: reading it repaints, and never recomposes. It stops with the screen. */
@Composable
fun rememberSeconds(running: Boolean): State<Float> {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var start = -1L
        var last = 0L
        val before = seconds.floatValue
        while (true) withFrameNanos { now ->
            if (start < 0) start = now
            // 60 pictures a second are enough for a character, also on a 120 Hz screen
            if (now - last > 15_000_000) {
                last = now
                seconds.floatValue = before + (now - start) / 1e9f
            }
        }
    }
    return seconds
}

/**
 * Balloon Buddy. The rendered layers of the 3D model are moved like a puppet, and the eyes are
 * drawn as light on the screen of the helmet. With reduced motion he holds the pose of his mood.
 */
@Composable
fun Buddy(
    mood: BuddyMood,
    modifier: Modifier = Modifier,
    style: BuddyStyle = BuddyStyle(),
    shadow: Boolean = true,
    animate: Boolean = true,
) {
    val moving = animate && !Balloon.motion.reduced
    val pose = pose(mood)
    val soft: FiniteAnimationSpec<Float> = if (moving) spring(dampingRatio = .72f, stiffness = 90f) else snap()
    val slow: FiniteAnimationSpec<Float> = if (moving) spring(dampingRatio = .9f, stiffness = 55f) else snap()
    val bend by animateFloatAsState(pose.bend, slow, label = "bend")
    val lift by animateFloatAsState(pose.lift, slow, label = "lift")
    val left by animateFloatAsState(pose.left, soft, label = "left")
    val right by animateFloatAsState(pose.right, soft, label = "right")
    val tilt by animateFloatAsState(pose.tilt, soft, label = "tilt")
    val lookX by animateFloatAsState(pose.lookX, soft, label = "lookX")
    val lookY by animateFloatAsState(pose.lookY, soft, label = "lookY")
    val brows by animateFloatAsState(if (pose.brows) 1f else 0f, soft, label = "brows")

    var from by remember { mutableStateOf(eyeShape(pose.eyes)) }
    var to by remember { mutableStateOf(from) }
    val morph = remember { Animatable(1f) }
    LaunchedEffect(pose.eyes) {
        val next = eyeShape(pose.eyes)
        if (next.contentEquals(to)) return@LaunchedEffect
        val t = morph.value
        from = FloatArray(next.size) { from[it] + (to[it] - from[it]) * t }
        to = next
        if (moving) {
            morph.snapTo(0f)
            morph.animateTo(1f, tween(320))
        } else {
            morph.snapTo(1f)
        }
    }

    val lids = remember { Animatable(1f) }
    val blinks = moving && pose.eyes in setOf(Eyes.OPEN, Eyes.WIDE, Eyes.WORRIED, Eyes.SLEEPY)
    LaunchedEffect(blinks) {
        lids.snapTo(1f)
        val random = Random(mood.ordinal + 7)
        while (blinks) {
            kotlinx.coroutines.delay(random.nextLong(2_200, 5_200))
            repeat(if (random.nextInt(5) == 0) 2 else 1) {
                lids.animateTo(.06f, tween(70))
                lids.animateTo(1f, tween(110))
            }
        }
    }

    val dressed = remember(style) { style.known() }
    val worn = remember(dressed, mood) { worn(mood, dressed) }
    val layers = remember(dressed.outfit, worn) { layers(dressed.outfit, worn) }
    val pictures = rememberPictures(layers)
    val prop = prop(mood, dressed)
    val propPicture = prop?.let { rememberPicture(it) }
    val seconds = rememberSeconds(moving)
    val path = remember { Path() }
    val shadowColor = if (Balloon.colors.dark) Color(0xFF02030A) else Color(0xFF3B4A73)
    val outfit = dressed.outfit

    Canvas(modifier.aspectRatio(1f)) {
        val ready = pictures ?: return@Canvas
        paint(mood, pose, Joints(bend, lift, left, right, tilt, lookX, lookY, brows), Look(from, to, morph.value, lids.value), seconds.value, outfit, worn, ready, propPicture, if (shadow) shadowColor else null, moving, path)
    }
}

/** Buddy as one still picture, for places Compose cannot draw in: widgets and notifications. */
fun buddyPicture(resources: Resources, mood: BuddyMood, wanted: BuddyStyle, size: Int): Bitmap {
    val style = wanted.known()
    val pose = pose(mood)
    val worn = worn(mood, style)
    val images = layers(style.outfit, worn).associateWith { BuddyImages.decode(resources, it) }
    val prop = prop(mood, style)?.let { BuddyImages.decode(resources, it) }
    val eyes = eyeShape(pose.eyes)
    val picture = ImageBitmap(size, size)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(picture), Size(size.toFloat(), size.toFloat())) {
        paint(mood, pose, Joints(pose.bend, pose.lift, pose.left, pose.right, pose.tilt, pose.lookX, pose.lookY, if (pose.brows) 1f else 0f), Look(eyes, eyes, 1f, 1f), 0f, style.outfit, worn, images, prop, null, false, Path())
    }
    return picture.asAndroidBitmap()
}

/** Where every joint is at this moment. */
private class Joints(val bend: Float, val lift: Float, val left: Float, val right: Float, val tilt: Float, val lookX: Float, val lookY: Float, val brows: Float)

/** The shape of the eyes, on the way from one to another. */
private class Look(val from: FloatArray, val to: FloatArray, val morph: Float, val lids: Float)

private val propOccasions = setOf("yalda", "balloonday")

/** Leaves out what this version of the app has no picture for, such as a new outfit the backend already sells. */
private fun BuddyStyle.known() = BuddyStyle(
    outfit.takeIf { "base_$it" in BuddyRig.parts } ?: "classic", accessory?.takeIf { "acc_$it" in BuddyRig.parts }, occasion?.takeIf { it in propOccasions || "acc_$it" in BuddyRig.parts },
)

private fun worn(mood: BuddyMood, style: BuddyStyle): List<String> {
    val hat = style.occasion?.takeIf { it !in propOccasions }
    return buildList {
        if (style.outfit == "ninja") add("headband")
        style.accessory?.takeIf { hat == null || it !in setOf("cap", "crown") }?.let(::add)
        (if (mood == BuddyMood.SLEEPY && hat == null) "nightcap" else hat)?.let(::add)
    }
}

private fun layers(outfit: String, worn: List<String>): List<Int> = (
    listOf("base_$outfit", "collar_$outfit", "arm_l_$outfit", "arm_r_$outfit", "open_l_$outfit", "open_r_$outfit", "head") +
        worn.map { "acc_$it" } + (if ("backpack" in worn) listOf("acc_backpack_back") else emptyList()) +
        List(BuddyRig.LEG_FRAMES) { "legs_${outfit}_%02d".format(java.util.Locale.ROOT, it) }
    ).map { BuddyRig.parts.getValue(it).image }

@DrawableRes
private fun prop(mood: BuddyMood, style: BuddyStyle): Int? = when (mood) {
    BuddyMood.RAINED_ON -> R.drawable.prop_cloud
    BuddyMood.OUT_OF_TIME -> R.drawable.prop_clock
    BuddyMood.OUT_OF_AIR -> R.drawable.prop_empty_balloon
    BuddyMood.WORKING -> R.drawable.prop_laptop
    BuddyMood.HOLDING_CARD -> R.drawable.prop_bank_card
    BuddyMood.HOLDING_BALLOON -> R.drawable.prop_balloon
    else -> when (style.occasion) {
        "balloonday" -> R.drawable.prop_balloon
        "yalda" -> R.drawable.prop_yalda
        "nowruz" -> R.drawable.prop_haftsin
        else -> null
    }
}

private fun DrawScope.paint(
    mood: BuddyMood, pose: Pose, j: Joints, look: Look, s: Float, outfit: String, worn: List<String>, ready: Map<Int, ImageBitmap>, propPicture: ImageBitmap?, shadow: Color?, moving: Boolean, path: Path,
) {
    val unit = BuddyRig.UNIT
    val airborne = (j.lift / .34f).coerceIn(0f, 1f)
    // one float cycle takes 4 seconds; on the ground he only breathes
    val wave = sin(s * 2 * PI.toFloat() / 4f)
    val up = j.lift * unit + wave * airborne * 16f
    val breath = sin(s * 2 * PI.toFloat() / 3.4f)
    val glance = if (mood == BuddyMood.SEARCHING || mood == BuddyMood.WORRIED) sin(s * 1.7f).let { it * abs(it) } * .11f else 0f
    val sway = sin(s * 2 * PI.toFloat() / 5f) * (1.2f + airborne * 2.4f)
    val hello = if (mood == BuddyMood.WAVING) sin(s * 7f) * 13f else 0f
    val joy = if (mood == BuddyMood.CHEERING) sin(s * 6f) * 7f else 0f

    fun DrawScope.layer(name: String) {
        val part = BuddyRig.parts.getValue(name)
        val image = ready[part.image] ?: return
        drawImage(image, topLeft = Offset(part.x.toFloat(), part.y.toFloat()))
    }

    withTransform({ scale(size.width / BuddyRig.CANVAS, size.height / BuddyRig.CANVAS, Offset.Zero) }) {
        val sitting = j.bend > .5f
        if (shadow != null) {
            val ground = if (sitting) BuddyRig.SEAT.y + 62f else BuddyRig.SOLES.y + 22f
            val w = 330f * (1 - airborne * .45f)
            drawOval(
                Brush.radialGradient(listOf(shadow.copy(alpha = .55f - airborne * .3f), Color.Transparent), Offset(512f, ground), w / 2),
                Offset(512f - w / 2, ground - w * .10f), Size(w, w * .2f),
            )
        }
        translate(0f, -up) {
            if (propPicture != null) backProp(mood, propPicture, s, up, j.bend, hand(j.right - sway + joy))
            if ("backpack" in worn) layer("acc_backpack_back")
            val frame = (j.bend * (BuddyRig.LEG_FRAMES - 1)).roundToInt().coerceIn(0, BuddyRig.LEG_FRAMES - 1)
            val legs = "legs_${outfit}_" + frame.toString().padStart(2, '0')
            if (j.bend <= .3f) rotate(sway * airborne, BuddyRig.SEAT) { layer(legs) }
            scale(1f, 1f + breath * .006f, BuddyRig.SEAT) { layer("base_$outfit") }

            val l = j.left + sway + hello + joy
            val r = j.right - sway + joy
            fun arm(angle: Float, side: Int) {
                val name = (if (side < 0) (if (pose.openLeft) "open_l" else "arm_l") else if (pose.openRight) "open_r" else "arm_r") + "_$outfit"
                // the layer hangs at 26 degrees; a positive angle lifts the hand away from the body
                rotate(if (side < 0) angle else -angle, if (side < 0) BuddyRig.SHOULDER_LEFT else BuddyRig.SHOULDER_RIGHT) { layer(name) }
            }
            arm(l, -1)
            arm(r, 1)
            if ("backpack" in worn) layer("acc_backpack")
            if ("stethoscope" in worn) layer("acc_stethoscope")
            if (j.bend > .3f) layer(legs)

            rotate(j.tilt + breath * .5f + wave * airborne * 1.6f, BuddyRig.NECK) {
                translate(0f, breath * 2f) {
                    layer("head")
                    drawEyes(path, look.from, look.to, look.morph, look.lids, (j.lookX + glance) * unit, j.lookY * unit, j.brows)
                    worn.forEach { if (it != "backpack" && it != "stethoscope") layer("acc_$it") }
                }
            }
            layer("collar_$outfit")
            if (propPicture != null) frontProp(mood, propPicture, s, hand(r))
            if (mood == BuddyMood.SLEEPY) sleepLetters(s, moving)
        }
    }
}

private val eyeGlow = Color(0xFF9B5CFF)
private val eyeTop = Color(0xFFF1EAFF)
private val eyeBottom = Color(0xFFB892FF)

private fun DrawScope.drawEyes(path: Path, from: FloatArray, to: FloatArray, morph: Float, open: Float, dx: Float, dy: Float, brows: Float) {
    val unit = BuddyRig.UNIT
    for (side in 0..1) {
        val c = if (side == 0) BuddyRig.EYE_LEFT else BuddyRig.EYE_RIGHT
        val x = c.x + dx
        val y = c.y + dy
        drawCircle(Brush.radialGradient(listOf(eyeGlow.copy(alpha = .34f), Color.Transparent), Offset(x, y), unit * .36f), unit * .36f, Offset(x, y))
        eyePath(path, from, to, morph, x, y, unit, open, mirror = side == 1)
        for ((width, alpha) in listOf(22f to .12f, 12f to .20f, 5f to .34f)) {
            drawPath(path, eyeGlow.copy(alpha = alpha), style = Stroke(width, join = StrokeJoin.Round))
        }
        drawPath(path, Brush.verticalGradient(listOf(eyeTop, eyeBottom), y - unit * .17f, y + unit * .17f))
        if (brows > .01f) {
            val m = if (side == 0) 1f else -1f
            val a = Offset(x - .150f * unit * m, y - .190f * unit)
            val b = Offset(x + .085f * unit * m, y - .275f * unit)
            path.rewind()
            path.moveTo(a.x, a.y)
            path.quadraticTo((a.x + b.x) / 2 + .02f * unit * m, a.y - .045f * unit, b.x, b.y)
            drawPath(path, eyeGlow.copy(alpha = .3f * brows), style = Stroke(16f, cap = StrokeCap.Round))
            drawPath(path, eyeBottom.copy(alpha = brows), style = Stroke(6.5f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.picture(image: ImageBitmap, x: Float, y: Float, width: Float) {
    val height = width * image.height / image.width
    drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(x.roundToInt(), y.roundToInt()), IntSize(width.roundToInt(), height.roundToInt()))
}

/** Where the right hand is when that arm is lifted by [angle]. */
private fun hand(angle: Float): Offset {
    val a = (26f + angle) * PI.toFloat() / 180f
    val reach = .66f * BuddyRig.UNIT
    return BuddyRig.SHOULDER_RIGHT + Offset(sin(a) * reach, kotlin.math.cos(a) * reach)
}

private fun DrawScope.backProp(mood: BuddyMood, image: ImageBitmap, s: Float, up: Float, bend: Float, hand: Offset) {
    val floor = BuddyRig.SOLES.y - (if (bend > .5f) 78f else 0f) + up
    when (mood) {
        BuddyMood.OUT_OF_TIME -> rotate(sin(s * 9f) * (if (s % 4f < .7f) 4f else 0f), Offset(815f, floor)) { picture(image, 712f, floor - 200f, 205f) }
        BuddyMood.RAINED_ON, BuddyMood.OUT_OF_AIR, BuddyMood.WORKING, BuddyMood.HOLDING_CARD, BuddyMood.HOLDING_BALLOON -> Unit
        else -> if (image.width > image.height * 1.05f) picture(image, 640f, floor - 150f, 250f) else heldBalloon(image, s, hand, Offset(hand.x + 95f, 330f))
    }
}

private fun DrawScope.heldBalloon(image: ImageBitmap, s: Float, hand: Offset, knot: Offset) {
    val drift = sin(s * 1.3f) * 9f
    val end = Offset(knot.x + drift, knot.y)
    val string = Path().apply {
        moveTo(hand.x, hand.y)
        cubicTo(hand.x + 40f, hand.y - 90f, end.x - 45f, end.y + 95f, end.x, end.y)
    }
    drawPath(string, Color(0xFFCBBEF5), style = Stroke(4f, cap = StrokeCap.Round))
    val w = 178f
    picture(image, end.x - w / 2, end.y - w * image.height / image.width + 4f, w)
}

private fun DrawScope.frontProp(mood: BuddyMood, image: ImageBitmap, s: Float, hand: Offset) {
    when (mood) {
        BuddyMood.RAINED_ON -> {
            val x = 338f + sin(s * .9f) * 10f
            for (i in 0 until 10) {
                val t = (s * .8f + i * .37f) % 1f
                val drop = Offset(x + 34f + i * 31f, 150f + t * 210f)
                drawLine(Color(0xFF3E8BFF).copy(alpha = (.95f * (1 - t * t))), drop, drop + Offset(-5f, 27f), 7f, StrokeCap.Round)
            }
            picture(image, x, -34f, 350f)
        }
        BuddyMood.OUT_OF_AIR -> picture(image, 690f, BuddyRig.SOLES.y - 116f, 240f)
        BuddyMood.WORKING -> picture(image, 372f, BuddyRig.SOLES.y - 262f, 280f)
        BuddyMood.HOLDING_CARD -> rotate(sin(s * 2f) * 3f, hand) { picture(image, hand.x - 62f, hand.y - 128f, 215f) }
        BuddyMood.HOLDING_BALLOON -> heldBalloon(image, s, hand, Offset(hand.x + 92f, 300f))
        else -> Unit
    }
}

private fun DrawScope.sleepLetters(s: Float, moving: Boolean) {
    for (i in 0 until 3) {
        val t = if (moving) (s * .28f + i / 3f) % 1f else .2f + i * .28f
        val size = 20f + 26f * t
        val x = 742f + 70f * t + sin(t * 7f) * 8f
        val y = 250f - 170f * t
        val z = Path().apply {
            moveTo(x, y)
            lineTo(x + size, y)
            lineTo(x, y + size)
            lineTo(x + size, y + size)
        }
        drawPath(z, Color(0xFFB892FF).copy(alpha = sin(t * PI.toFloat())), style = Stroke(6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
