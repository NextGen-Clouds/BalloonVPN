package com.balloonvpn.core.designsystem.buddy

import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Light on a screen. Every shape has the same number of points, so any one can turn into any other. */
enum class Eyes { OPEN, HAPPY, CLOSED, SLEEPY, WORRIED, WIDE, HEART, STAR }

internal const val EYE_POINTS = 60

/** The left eye, in model units around its centre, y pointing down. The right eye is its mirror image. */
internal fun eyeShape(eyes: Eyes): FloatArray = FloatArray(EYE_POINTS * 2).also { out ->
    for (i in 0 until EYE_POINTS) {
        val a = 2 * PI * i / EYE_POINTS
        val c = cos(a)
        val s = sin(a)
        val (x, y) = when (eyes) {
            Eyes.OPEN -> 0.138 * c to 0.192 * s
            Eyes.WIDE -> 0.158 * c to 0.212 * s
            Eyes.HAPPY -> bar(c, s, half = 0.185, rise = 0.165, thick = 0.040)
            Eyes.CLOSED -> bar(c, s, half = 0.165, rise = -0.070, thick = 0.028)
            Eyes.SLEEPY -> 0.145 * c to maxOf(0.155 * s, -0.012 - 0.03 * c)
            Eyes.WORRIED -> 0.146 * c to maxOf(0.190 * s, -0.095 - 0.42 * 0.146 * c)
            Eyes.HEART -> {
                val t = a + PI / 2
                0.0118 * 16 * sin(t).pow(3) to -0.0118 * (13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t))
            }
            Eyes.STAR -> (0.145 + 0.058 * cos(4 * a)).let { r -> r * 1.05 * c to r * 1.15 * s }
        }
        out[i * 2] = x.toFloat()
        out[i * 2 + 1] = y.toFloat()
    }
}

/** A bent bar with round ends. */
private fun bar(c: Double, s: Double, half: Double, rise: Double, thick: Double): Pair<Double, Double> {
    val middle = -rise * (1 - c * c) + rise / 2
    val edge = (abs(s) * 2.6).coerceAtMost(1.0)
    // the sides of an arch lean, so the thickness follows them
    val lean = 1 + 1.1 * abs(rise) / half * abs(c)
    return half * c * (1 + if (s > 0) -0.06 else 0.0) to middle + (if (s >= 0) 1 else -1) * edge * thick * lean
}

/** Writes the shape between [from] and [to] into [path], in canvas pixels. */
internal fun eyePath(path: Path, from: FloatArray, to: FloatArray, t: Float, cx: Float, cy: Float, unit: Float, open: Float, mirror: Boolean) {
    path.rewind()
    fun x(i: Int): Float {
        val v = from[i * 2] + (to[i * 2] - from[i * 2]) * t
        return cx + (if (mirror) -v else v) * unit
    }
    fun y(i: Int) = cy + (from[i * 2 + 1] + (to[i * 2 + 1] - from[i * 2 + 1]) * t) * unit * open
    path.moveTo(x(0), y(0))
    for (i in 1 until EYE_POINTS) path.lineTo(x(i), y(i))
    path.close()
}
