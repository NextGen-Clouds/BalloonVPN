package com.balloonvpn.feature.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.balloonvpn.core.designsystem.component.Picture
import com.balloonvpn.core.designsystem.component.Wordmark
import com.balloonvpn.core.designsystem.theme.Balloon
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import com.balloonvpn.core.designsystem.R as Art

/**
 * A point of light becomes a balloon, rises a little, and the name appears under it. It lasts
 * 1.2 seconds and hides nothing: the saved session is read from the phone at the same time.
 */
@Composable
fun SplashScreen(ready: Boolean, onDone: () -> Unit) {
    val reduced = Balloon.motion.reduced
    val t = remember { Animatable(if (reduced) 1f else 0f) }
    val finish by rememberUpdatedState(onDone)
    val isReady by rememberUpdatedState(ready)
    LaunchedEffect(Unit) {
        if (reduced) delay(400) else t.animateTo(1f, tween(1_200, easing = LinearEasing))
        snapshotFlow { isReady }.first { it }
        finish()
    }
    SplashFrame(t.value)
}

@Composable
internal fun SplashFrame(t: Float) {
    val c = Balloon.colors
    fun part(from: Float, to: Float) = FastOutSlowInEasing.transform(((t - from) / (to - from)).coerceIn(0f, 1f))
    val grow = part(.12f, .55f)
    val rise = part(.45f, 1f)
    val words = part(.55f, .95f)
    Box(Modifier.fillMaxSize().background(Color(0xFF050810)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val at = center - Offset(0f, 70.dp.toPx() + 26.dp.toPx() * rise)
            val spark = part(0f, .2f)
            val r = size.minDimension * (.12f + .62f * grow)
            drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = .16f + .36f * spark), c.primary.copy(alpha = .07f * spark), Color.Transparent), at, r), r, at)
            drawCircle(Color.White.copy(alpha = spark * (1 - grow)), 5.dp.toPx() * (.4f + .6f * spark), at)
            for (i in 0 until 18) {
                val a = i * 2.399f
                val d = 70.dp.toPx() + 150.dp.toPx() * part(.2f + i % 5 * .03f, 1f) * (.55f + i % 4 * .15f)
                drawCircle(c.light.copy(alpha = grow * (1 - rise) * .8f), (1f + i % 3 * .6f).dp.toPx(), at + Offset(cos(a) * d, sin(a) * d))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Picture(Art.drawable.prop_balloon, Modifier.size(170.dp).graphicsLayer { val s = .06f + .94f * grow; scaleX = s; scaleY = s; alpha = part(.12f, .3f); translationY = -26.dp.toPx() * rise; rotationZ = -5f * (1 - rise) })
            Column(Modifier.padding(top = 6.dp).graphicsLayer { alpha = words; translationY = 14.dp.toPx() * (1 - words) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Wordmark(size = 34.sp, color = Color.White)
                Text(stringResource(R.string.slogan), Modifier.padding(top = 8.dp), style = Balloon.type.secondary, color = Color(0xFFA9B8D8))
            }
        }
    }
}
