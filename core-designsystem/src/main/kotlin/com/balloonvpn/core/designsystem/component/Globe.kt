package com.balloonvpn.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.R
import com.balloonvpn.core.designsystem.buddy.rememberSeconds
import com.balloonvpn.core.designsystem.theme.Balloon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.DataInputStream
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class GlobePoint(val id: String, val lat: Double, val lon: Double, val strong: Boolean = false)

/** Where the globe is turned to. */
@Stable
class GlobeState(lat: Float, lon: Float) {
    internal var lat by mutableFloatStateOf(lat)
    internal var lon by mutableFloatStateOf(lon)
    internal var zoom by mutableFloatStateOf(1f)
    internal val hold = MutatorMutex()

    /** Turns the shorter way round until the place faces the reader. */
    suspend fun focus(lat: Double, lon: Double, zoom: Float = 1.25f, motion: com.balloonvpn.core.designsystem.theme.Motion) = hold.mutate {
        val fromLat = this.lat
        val fromLon = this.lon
        val fromZoom = this.zoom
        val turn = ((lon.toFloat() - fromLon + 540f) % 360f) - 180f
        val toLat = lat.toFloat().coerceIn(-60f, 60f)
        Animatable(0f).animateTo(1f, motion.slow(900)) {
            this@GlobeState.lat = fromLat + (toLat - fromLat) * value
            this@GlobeState.lon = fromLon + turn * value
            this@GlobeState.zoom = fromZoom + (zoom - fromZoom) * value
        }
    }

    internal fun fling(scope: CoroutineScope, degreesPerSecond: Offset) = scope.launch {
        hold.mutate {
            var before = Offset.Zero
            val x = AnimationState(0f, degreesPerSecond.x)
            x.animateDecay(exponentialDecay(frictionMultiplier = 1.4f)) {
                lon -= value - before.x
                before = Offset(value, 0f)
            }
        }
    }
}

@Composable
fun rememberGlobeState(lat: Double = 40.0, lon: Double = 30.0) = remember { GlobeState(lat.toFloat(), lon.toFloat()) }

private class Vector(val x: Float, val y: Float, val z: Float)

private fun vector(lat: Double, lon: Double): Vector {
    val f = lat * PI / 180
    val l = lon * PI / 180
    return Vector((cos(f) * sin(l)).toFloat(), sin(f).toFloat(), (cos(f) * cos(l)).toFloat())
}

/** Turns a point of the unit sphere so that the state's place faces the reader. */
private class Turn(lat: Float, lon: Float) {
    private val sa = sin(lat * PI / 180).toFloat()
    private val ca = cos(lat * PI / 180).toFloat()
    private val so = sin(lon * PI / 180).toFloat()
    private val co = cos(lon * PI / 180).toFloat()
    var x = 0f
    var y = 0f
    var z = 0f
    fun of(px: Float, py: Float, pz: Float) {
        x = px * co - pz * so
        val depth = px * so + pz * co
        y = py * ca - depth * sa
        z = py * sa + depth * ca
    }
}

/**
 * The night-blue earth: thin lines, land as points of light, and the servers on it. It turns
 * with a finger, zooms with two, and needs no location permission.
 */
@Composable
fun Globe(
    state: GlobeState,
    points: List<GlobePoint>,
    description: String,
    modifier: Modifier = Modifier,
    selected: String? = null,
    /** The place the route starts from. It is a country, never the position of the phone. */
    home: GlobePoint? = null,
    routes: List<GlobePoint> = emptyList(),
    connected: Boolean = false,
    spin: Boolean = false,
    onSelect: ((String) -> Unit)? = null,
    radius: Float = .46f,
) {
    val c = Balloon.colors
    val resources = LocalResources.current
    val land = remember {
        DataInputStream(resources.openRawResource(R.raw.land).buffered()).use { input ->
            val n = input.readUnsignedShort()
            FloatArray(n * 3).also { out ->
                for (i in 0 until n) {
                    val v = vector(input.readShort() / 100.0, input.readShort() / 100.0)
                    out[i * 3] = v.x; out[i * 3 + 1] = v.y; out[i * 3 + 2] = v.z
                }
            }
        }
    }
    val grid = remember {
        buildList {
            for (lon in 0 until 360 step 30) add((-90..90 step 6).map { vector(it.toDouble(), lon.toDouble()) })
            for (lat in -60..60 step 30) add((0..360 step 6).map { vector(lat.toDouble(), it.toDouble()) })
        }
    }
    val buckets = remember { Array(3) { FloatArray(land.size) } }
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true; strokeCap = android.graphics.Paint.Cap.ROUND } }
    val moving = !Balloon.motion.reduced
    val seconds = rememberSeconds(moving)
    val scope = rememberCoroutineScope()
    val pick by rememberUpdatedState(onSelect)
    val shown by rememberUpdatedState(points)
    val path = remember { Path() }

    LaunchedEffect(spin, moving) {
        if (!spin || !moving) return@LaunchedEffect
        var last = seconds.value
        androidx.compose.runtime.snapshotFlow { seconds.value }.collect {
            state.lon += (it - last) * 7f
            last = it
        }
    }

    val touch = if (onSelect == null && spin) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val r = min(size.width, size.height) * radius
            var moved = 0f
            val tracker = VelocityTracker()
            scope.launch { state.hold.mutate { } } // stops a running turn
            while (true) {
                val event = awaitPointerEvent()
                val pan = event.calculatePan()
                val zoom = event.calculateZoom()
                moved += pan.getDistance() + kotlin.math.abs(zoom - 1f) * 200f
                if (moved > viewConfiguration.touchSlop) {
                    val degrees = 57.3f / (r * state.zoom)
                    state.lon -= pan.x * degrees
                    state.lat = (state.lat + pan.y * degrees).coerceIn(-70f, 70f)
                    state.zoom = (state.zoom * zoom).coerceIn(.8f, 3.2f)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
                event.changes.firstOrNull()?.let { tracker.addPosition(it.uptimeMillis, it.position) }
                if (event.changes.none { it.pressed }) break
            }
            if (moved <= viewConfiguration.touchSlop) {
                val turn = Turn(state.lat, state.lon)
                val full = r * state.zoom
                shown.mapNotNull { p ->
                    val v = vector(p.lat, p.lon)
                    turn.of(v.x, v.y, v.z)
                    if (turn.z < .05f) null else p to (Offset(size.width / 2 + turn.x * full, size.height / 2 - turn.y * full) - down.position).getDistance()
                }.minByOrNull { it.second }?.takeIf { it.second < 30.dp.toPx() }?.let { pick?.invoke(it.first.id) }
            } else {
                val v = tracker.calculateVelocity()
                state.fling(scope, Offset(v.x, v.y) * (57.3f / (r * state.zoom)))
            }
        }
    }

    Canvas(modifier.semantics { contentDescription = description }.then(touch)) {
        val r = min(size.width, size.height) * radius * state.zoom
        val mid = center
        val turn = Turn(state.lat, state.lon)
        // Air around the earth. The gradient is a fifth wider than the circle: some graphics drivers
        // draw stray points where a gradient is asked for a colour beyond its end.
        val air = r * 1.24f
        val haze = c.primary.copy(alpha = if (c.dark) .30f else .22f)
        drawCircle(
            Brush.radialGradient(0f to Color.Transparent, .70f / 1.2f to Color.Transparent, .80f / 1.2f to haze, 1f / 1.2f to Color.Transparent, 1f to Color.Transparent, center = mid, radius = air * 1.2f),
            air, mid,
        )
        drawCircle(
            Brush.radialGradient(
                if (c.dark) listOf(Color(0xFF1B3275), Color(0xFF0D1838), Color(0xFF070B18)) else listOf(Color(0xFF3C66C8), Color(0xFF1D3A86), Color(0xFF13265C)),
                mid - Offset(r * .32f, r * .38f), r * 1.35f,
            ),
            r, mid,
        )
        grid.forEach { line ->
            path.rewind()
            var open = false
            line.forEach { v ->
                turn.of(v.x, v.y, v.z)
                if (turn.z > 0f) {
                    val x = mid.x + turn.x * r
                    val y = mid.y - turn.y * r
                    if (open) path.lineTo(x, y) else path.moveTo(x, y)
                    open = true
                } else {
                    open = false
                }
            }
            drawPath(path, Color(0xFF7FA8FF).copy(alpha = .10f), style = Stroke(1.dp.toPx() * .7f))
        }
        val counts = IntArray(3)
        for (i in land.indices step 3) {
            turn.of(land[i], land[i + 1], land[i + 2])
            if (turn.z <= .02f) continue
            val b = if (turn.z > .62f) 2 else if (turn.z > .28f) 1 else 0
            buckets[b][counts[b]++] = mid.x + turn.x * r
            buckets[b][counts[b]++] = mid.y - turn.y * r
        }
        val dot = r * .0148f
        for (b in 0..2) {
            paint.color = Color(0xFF8DB8FF).copy(alpha = floatArrayOf(.16f, .38f, .66f)[b]).toArgb()
            paint.strokeWidth = dot * floatArrayOf(.75f, .92f, 1.08f)[b]
            drawContext.canvas.nativeCanvas.drawPoints(buckets[b], 0, counts[b], paint)
        }

        val s = seconds.value
        if (home != null) routes.forEach { to ->
            val strong = to.id == selected
            route(turn, vector(home.lat, home.lon), vector(to.lat, to.lon), mid, r, if (strong && connected) c.success else if (c.dark) c.light else Color(0xFF9CD6FF), strong, if (moving) s else .55f, path)
        }
        points.forEach { p ->
            val v = vector(p.lat, p.lon)
            turn.of(v.x, v.y, v.z)
            if (turn.z < .03f) return@forEach
            val at = Offset(mid.x + turn.x * r, mid.y - turn.y * r)
            val on = p.id == selected
            val color = if (on && connected) Color(0xFF36E6A0) else if (on) Color.White else Color(0xFF65C7FF)
            val fade = (turn.z * 3f).coerceIn(0f, 1f)
            val size = (if (on) 5.5f else if (p.strong) 4.2f else 3.2f).dp.toPx()
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = .55f * fade), Color.Transparent), at, size * 3.4f), size * 3.4f, at)
            if (on && moving) {
                val t = s * .7f % 1f
                drawCircle(color.copy(alpha = (1 - t) * .7f), size * (1f + 3.2f * t), at, style = Stroke(1.5.dp.toPx()))
            }
            drawCircle(color.copy(alpha = fade), size * .62f, at)
        }
        if (home != null) {
            val v = vector(home.lat, home.lon)
            turn.of(v.x, v.y, v.z)
            if (turn.z > .03f) {
                val at = Offset(mid.x + turn.x * r, mid.y - turn.y * r)
                drawCircle(Color.White.copy(alpha = .9f), 3.dp.toPx(), at)
                drawCircle(Color.White.copy(alpha = .4f), 7.dp.toPx(), at, style = Stroke(1.2.dp.toPx()))
            }
        }
    }
}

/** A line of light over the surface, highest in the middle of the way. */
private fun DrawScope.route(turn: Turn, a: Vector, b: Vector, mid: Offset, r: Float, color: Color, strong: Boolean, s: Float, path: Path) {
    val dot = (a.x * b.x + a.y * b.y + a.z * b.z).coerceIn(-1f, 1f)
    val angle = acos(dot)
    if (angle < .01f) return
    val height = .10f + angle * .16f
    val steps = 48
    fun at(t: Float): Offset? {
        val ka = sin((1 - t) * angle) / sin(angle)
        val kb = sin(t * angle) / sin(angle)
        val up = 1 + height * sin(t * PI.toFloat())
        turn.of((a.x * ka + b.x * kb) * up, (a.y * ka + b.y * kb) * up, (a.z * ka + b.z * kb) * up)
        // behind the earth, unless it shows above the edge
        return if (turn.z < 0f && sqrt(turn.x * turn.x + turn.y * turn.y) < 1f) null else Offset(mid.x + turn.x * r, mid.y - turn.y * r)
    }
    path.rewind()
    var open = false
    for (i in 0..steps) {
        val p = at(i / steps.toFloat())
        if (p == null) open = false else {
            if (open) path.lineTo(p.x, p.y) else path.moveTo(p.x, p.y)
            open = true
        }
    }
    drawPath(path, color.copy(alpha = if (strong) .30f else .16f), style = Stroke((if (strong) 7 else 4).dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, color.copy(alpha = if (strong) .95f else .45f), style = Stroke((if (strong) 2.2f else 1.3f).dp.toPx(), cap = StrokeCap.Round, pathEffect = if (strong) null else PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
    if (strong) at((s * .55f) % 1f)?.let {
        drawCircle(Brush.radialGradient(listOf(Color.White, color.copy(alpha = .5f), Color.Transparent), it, 9.dp.toPx()), 9.dp.toPx(), it)
    }
}
