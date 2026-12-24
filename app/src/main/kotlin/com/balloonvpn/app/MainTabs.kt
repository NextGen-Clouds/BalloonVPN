package com.balloonvpn.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.balloonvpn.core.designsystem.component.Backdrop
import com.balloonvpn.core.designsystem.component.behindGlass
import com.balloonvpn.core.designsystem.component.glass
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.icon
import com.balloonvpn.feature.club.ClubScreen
import com.balloonvpn.feature.home.HomeScreen
import com.balloonvpn.feature.profile.ProfileScreen
import com.balloonvpn.feature.servers.ServersScreen
import com.balloonvpn.feature.store.StoreScreen

private val bar = RoundedCornerShape(30.dp)

private class Place(val tab: MainTab, val name: Int, val icon: ImageVector)

private val places = listOf(
    Place(MainTab.HOME, R.string.tab_home, BalloonIcons.Home),
    Place(MainTab.SERVERS, R.string.tab_servers, BalloonIcons.Globe),
    Place(MainTab.STORE, R.string.tab_store, BalloonIcons.Bag),
    Place(MainTab.CLUB, R.string.tab_club, BalloonIcons.Trophy),
    Place(MainTab.PROFILE, R.string.tab_profile, BalloonIcons.Person),
)

/** The five places of the app under one floating glass bar. Each keeps its state and scroll position. */
@Composable
internal fun MainTabs(tab: MutableState<MainTab>) {
    val saved = rememberSaveableStateHolder()
    val backdrop = remember { Backdrop() }
    val motion = Balloon.motion
    BackHandler(tab.value != MainTab.HOME) { tab.value = MainTab.HOME }
    val safe = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottom = PaddingValues(bottom = Dimens.navHeight + safe + 34.dp)
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            tab.value, Modifier.fillMaxSize().behindGlass(backdrop),
            transitionSpec = { (fadeIn(motion.fade()) + scaleIn(motion.fade(), .985f)).togetherWith(fadeOut(motion.fade())) }, label = "tab",
        ) { now ->
            saved.SaveableStateProvider(now.name) {
                when (now) {
                    MainTab.HOME -> HomeScreen(bottom)
                    MainTab.SERVERS -> ServersScreen(bottom)
                    MainTab.STORE -> StoreScreen(bottom)
                    MainTab.CLUB -> ClubScreen(bottom)
                    MainTab.PROFILE -> ProfileScreen(bottom)
                }
            }
        }
        GlassBar(tab.value, backdrop, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 14.dp).padding(bottom = 10.dp)) { tab.value = it }
    }
}

@Composable
private fun GlassBar(now: MainTab, backdrop: Backdrop, modifier: Modifier, onPick: (MainTab) -> Unit) {
    val c = Balloon.colors
    val index = places.indexOfFirst { it.tab == now }
    val at by animateFloatAsState(index.toFloat(), if (Balloon.motion.reduced) snap() else spring(.72f, 420f), label = "marker")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier.widthIn(max = 520.dp).fillMaxWidth().height(Dimens.navHeight)
            .shadow(22.dp, bar, ambientColor = Color.Black.copy(alpha = .5f), spotColor = Color.Black.copy(alpha = .5f))
            .glass(backdrop, bar)
            .drawBehind {
                // the light travels to the chosen place
                val w = size.width / places.size
                val slot = if (rtl) places.size - 1 - at else at
                val middle = Offset(w * (slot + .5f), size.height * .5f)
                drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = .34f), Color.Transparent), middle, w * .72f), w * .72f, middle)
                val line = Size(22.dp.toPx(), 3.dp.toPx())
                drawRoundRect(c.primary2, Offset(middle.x - line.width / 2, size.height - 9.dp.toPx()), line, CornerRadius(line.height))
            }
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        places.forEach { p ->
            val on = p.tab == now
            val tint by animateColorAsState(if (on) c.primary2 else c.text2, Balloon.motion.fade(), label = "tint")
            val lift by animateFloatAsState(if (on) 1f else 0f, Balloon.motion.press(), label = "lift")
            Column(
                Modifier.weight(1f).fillMaxHeight().tap(role = Role.Tab, shrink = .93f) { onPick(p.tab) }.semantics(mergeDescendants = true) { selected = on },
                Arrangement.Center, Alignment.CenterHorizontally,
            ) {
                Icon(p.icon, null, Modifier.size(24.dp).graphicsLayer { val s = 1f + .1f * lift; scaleX = s; scaleY = s; translationY = -2.dp.toPx() * lift }, tint = tint)
                Text(stringResource(p.name), Modifier.padding(top = 3.dp, bottom = 4.dp), style = Balloon.type.caption.copy(fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium), color = tint, maxLines = 1)
            }
        }
    }
}
