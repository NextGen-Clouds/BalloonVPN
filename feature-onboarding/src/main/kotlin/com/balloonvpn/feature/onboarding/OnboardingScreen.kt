package com.balloonvpn.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.buddy.rememberSeconds
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Chest
import com.balloonvpn.core.designsystem.component.CoinPicture
import com.balloonvpn.core.designsystem.component.GiftBox
import com.balloonvpn.core.designsystem.component.Globe
import com.balloonvpn.core.designsystem.component.GlobePoint
import com.balloonvpn.core.designsystem.component.PageDots
import com.balloonvpn.core.designsystem.component.Wordmark
import com.balloonvpn.core.designsystem.component.rememberGlobeState
import com.balloonvpn.core.designsystem.component.sky
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.ui.fmt
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Three pages. Every picture follows the finger, so the pages feel like one scene. */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    val f = fmt
    val pages = listOf(R.string.intro_1_title to R.string.intro_1_text, R.string.intro_2_title to R.string.intro_2_text, R.string.intro_3_title to R.string.intro_3_text)
    val last = pager.currentPage == 2
    val slow = Balloon.motion.slow<Float>(420)
    // pictures run ahead of their page, to the left in English and to the right in Persian
    val way = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    BackHandler(pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1, animationSpec = slow) } }
    Column(Modifier.fillMaxSize().sky(strength = 1.4f).systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            Wordmark(Modifier.padding(start = 8.dp), size = 18.sp, mark = true)
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(!last, enter = fadeIn(), exit = fadeOut()) { BalloonButton(stringResource(R.string.intro_skip), onDone, kind = ButtonKind.QUIET, compact = true) }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1) { page ->
            val offset = (pager.currentPage - page + pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
            val live = pager.settledPage == page || abs(offset) < .99f
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    // the world reaches out of its square, 38 % of it above and below together
                    val side = minOf(maxWidth, maxHeight / 1.38f, 460.dp)
                    Box(Modifier.size(side).graphicsLayer { val s = 1f - .16f * abs(offset); scaleX = s; scaleY = s }, contentAlignment = Alignment.Center) {
                        when (page) {
                            0 -> World(side, offset * way, live)
                            1 -> Paths(side, offset * way, live)
                            else -> Treasure(side, offset * way, last)
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 28.dp).heightIn(min = 104.dp).graphicsLayer { alpha = 1f - 1.4f * abs(offset); translationX = offset * way * -60.dp.toPx() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(pages[page].first), Modifier.semantics { heading() }, style = Balloon.type.title.copy(fontSize = 26.sp), textAlign = TextAlign.Center)
                    Text(stringResource(pages[page].second), Modifier.padding(top = 10.dp).widthIn(max = 340.dp), style = Balloon.type.body, color = Balloon.colors.text2, textAlign = TextAlign.Center)
                }
            }
        }
        val where = stringResource(R.string.intro_page, f.n(pager.currentPage + 1), f.n(3))
        PageDots(3, pager.currentPage + pager.currentPageOffsetFraction, Modifier.padding(vertical = 18.dp).semantics { contentDescription = where })
        BalloonButton(
            stringResource(if (last) R.string.intro_go else R.string.intro_next), { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1, animationSpec = slow) } },
            Modifier.widthIn(max = Dimens.maxWidth).fillMaxWidth().padding(horizontal = Dimens.margin), icon = if (last) BalloonIcons.Rocket else null,
        )
        Spacer(Modifier.size(18.dp))
    }
}

private val cities = listOf(
    GlobePoint("tr", 41.0, 28.97, true), GlobePoint("de", 50.11, 8.68, true), GlobePoint("nl", 52.37, 4.9), GlobePoint("fi", 60.17, 24.94),
    GlobePoint("fr", 48.85, 2.35), GlobePoint("ru", 55.75, 37.62), GlobePoint("ae", 25.2, 55.27),
)

/** Buddy stands on the earth and light runs between the countries. */
@Composable
private fun World(side: Dp, offset: Float, live: Boolean) {
    val globe = rememberGlobeState(28.0, 30.0)
    Globe(
        globe, cities, "", Modifier.size(side * 1.02f).offset(y = side * .24f).graphicsLayer { translationX = offset * -40.dp.toPx() },
        home = GlobePoint("ir", 35.7, 51.4), routes = cities, connected = live, spin = false,
    )
    Buddy(BuddyMood.WAVING, Modifier.size(side * .60f).offset(y = side * -.20f).graphicsLayer { translationX = offset * -150.dp.toPx() }, animate = live)
}

/** Several routes of light, one of them chosen. */
@Composable
private fun Paths(side: Dp, offset: Float, live: Boolean) {
    val c = Balloon.colors
    val seconds = rememberSeconds(live && !Balloon.motion.reduced)
    val line = remember { Path() }
    val piece = remember { Path() }
    val measure = remember { PathMeasure() }
    Canvas(Modifier.size(side).graphicsLayer { translationX = offset * -30.dp.toPx() }) {
        val s = seconds.value
        for (i in 0..4) {
            val chosen = i == 2
            val x = size.width * (.09f + i * .205f)
            val top = size.height * listOf(.17f, .08f, .035f, .10f, .20f)[i]
            line.rewind()
            line.moveTo(size.width / 2, size.height * .80f)
            line.cubicTo(size.width / 2, size.height * .56f, x, size.height * .56f, x, top)
            drawPath(line, if (chosen) c.primary.copy(alpha = .35f) else c.primary2.copy(alpha = .22f), style = Stroke((if (chosen) 12 else 2).dp.toPx(), cap = StrokeCap.Round))
            if (chosen) drawPath(line, Brush.verticalGradient(listOf(c.light, c.primary)), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            measure.setPath(line, false)
            val run = (s * (if (chosen) .62f else .2f) + i * .21f) % 1f
            piece.rewind()
            measure.getSegment(measure.length * run, measure.length * (run + (if (chosen) .16f else .06f)).coerceAtMost(1f), piece, true)
            drawPath(piece, if (chosen) Color.White else c.light.copy(alpha = .6f), style = Stroke((if (chosen) 5f else 2.4f).dp.toPx(), cap = StrokeCap.Round))
            val end = Offset(x, top)
            if (chosen) drawCircle(Brush.radialGradient(listOf(c.success.copy(alpha = .55f), Color.Transparent), end, 34.dp.toPx()), 34.dp.toPx(), end)
            drawCircle(if (chosen) c.success else c.primary2.copy(alpha = .55f), (if (chosen) 10 else 6).dp.toPx(), end)
            drawCircle(c.background, (if (chosen) 4 else 2).dp.toPx(), end)
        }
        drawOval(Brush.radialGradient(listOf(c.primary.copy(alpha = .45f), Color.Transparent), Offset(size.width / 2, size.height * .87f), size.width * .34f), Offset(size.width * .16f, size.height * .79f), Size(size.width * .68f, size.height * .17f))
    }
    Buddy(BuddyMood.CURIOUS, Modifier.size(side * .66f).offset(y = side * .22f).graphicsLayer { translationX = offset * -140.dp.toPx() }, animate = live)
}

/** Coins around him and a chest at his feet. */
@Composable
private fun Treasure(side: Dp, offset: Float, open: Boolean) {
    val seconds = rememberSeconds(open && !Balloon.motion.reduced)
    val glow = Balloon.colors.gold
    Canvas(Modifier.size(side)) { drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = .20f), Color.Transparent), center, size.minDimension * .5f)) }
    val coins = listOf(Triple(-.36f, -.27f, 46), Triple(.36f, -.31f, 54), Triple(-.41f, .05f, 34), Triple(.42f, -.02f, 38), Triple(-.16f, -.42f, 30), Triple(.15f, -.44f, 34))
    coins.forEachIndexed { i, (x, y, size) ->
        CoinPicture(size.dp, Modifier.offset(side * x, side * y).graphicsLayer { translationX = offset * -(60 + i * 26).dp.toPx(); translationY = sin(seconds.value * 1.6f + i) * 7.dp.toPx() }, spin = open)
    }
    Buddy(BuddyMood.CHEERING, Modifier.size(side * .72f).offset(y = side * .02f).graphicsLayer { translationX = offset * -130.dp.toPx() }, animate = open)
    Chest(open, Modifier.size(side * .30f).offset(side * -.30f, side * .30f).graphicsLayer { translationX = offset * -190.dp.toPx() })
    GiftBox(false, Modifier.size(side * .27f).offset(side * .31f, side * .31f).graphicsLayer { translationX = offset * -230.dp.toPx() })
}
