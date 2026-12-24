package com.balloonvpn.feature.home

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.BuddyAvatar
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Choice
import com.balloonvpn.core.designsystem.component.CoinPicture
import com.balloonvpn.core.designsystem.component.Flag
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.IconTap
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.RollingText
import com.balloonvpn.core.designsystem.component.Segments
import com.balloonvpn.core.designsystem.component.Skeleton
import com.balloonvpn.core.designsystem.component.Sparkline
import com.balloonvpn.core.designsystem.component.fitWidth
import com.balloonvpn.core.designsystem.component.narrow
import com.balloonvpn.core.designsystem.component.sky
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.DemoMoment
import com.balloonvpn.core.domain.VpnProblem
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.busyOrOn
import com.balloonvpn.core.domain.server
import com.balloonvpn.core.model.ConnectionMode
import com.balloonvpn.core.model.DomesticRoute
import com.balloonvpn.core.model.Quality
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.ui.Connector
import com.balloonvpn.core.ui.Format
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalConnector
import com.balloonvpn.core.ui.LocalDemo
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.PingText
import com.balloonvpn.core.ui.QualityMark
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.SubscriptionCard
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.icon
import com.balloonvpn.core.ui.rememberNow
import com.balloonvpn.core.ui.travels
import com.balloonvpn.core.ui.words
import java.util.Calendar
import com.balloonvpn.core.ui.R as Ui

@Composable
fun HomeScreen(bottom: PaddingValues, model: HomeViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    var modes by rememberSaveable { mutableStateOf(false) }
    HomeContent(state, bottom, onModes = { modes = true }, onAuto = model::chooseAuto, onSmart = { model.choose(ConnectionMode.SMART) }, onTrial = model::startTrial)
    ModeSheet(modes, state, model::supports, { model.choose(it) }, { model.choose(it) }) { modes = false }
}

@Composable
internal fun HomeContent(state: HomeState, bottom: PaddingValues, onModes: () -> Unit, onAuto: () -> Unit, onSmart: () -> Unit, onTrial: () -> Unit) {
    val nav = LocalNavigator.current
    val connector = LocalConnector.current
    BoxWithConstraints(Modifier.fillMaxSize().sky(strength = if (state.vpn is VpnState.Connected) 1.7f else 1f)) {
        val orb = minOf(240.dp, maxWidth * .56f, maxHeight * .30f).coerceAtLeast(168.dp)
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = Dimens.maxWidth).fillMaxSize().verticalScroll(rememberScrollState())
                .statusBarsPadding().padding(horizontal = Dimens.margin).padding(bottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Header(state)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { ModeChip(state.settings.mode, onModes) }

            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val mood = buddyMood(state.vpn, state.online, state.subscription?.state, state.moment, hour)
            val style = LocalBuddyStyle.current.let { if (state.moment == DemoMoment.BIRTHDAY) it.copy(occasion = "birthday") else it }
            val (title, text) = status(state.vpn)
            Orb(
                state.vpn, mood, style, orb, stringResource(R.string.orb_label), stringResource(title),
                stringResource(if (state.vpn is VpnState.Connected) R.string.orb_disconnect else if (state.vpn.busyOrOn) R.string.orb_cancel else R.string.orb_connect),
                connector::toggle, Modifier.padding(top = 2.dp),
            )
            Status(state, title, text)
            AnimatedVisibility(state.vpn is VpnState.Error) {
                Fixes((state.vpn as? VpnState.Error)?.problem ?: VpnProblem.SERVER_UNREACHABLE, state, connector, onSmart)
            }
            Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!state.online) Note(stringResource(R.string.offline_note), icon = BalloonIcons.WifiOff, color = Balloon.colors.gold)
                Stats(state)
                ServerPanel(state, onAuto)
                val sub = state.subscription
                when {
                    state.loading -> Skeleton(Modifier.fillMaxWidth().height(188.dp), Dimens.card)
                    sub != null -> SubscriptionCard(
                        sub, rememberNow(), Modifier.travels("sub-${sub.id}"), onClick = { nav.go(Route.SubscriptionDetails(sub.id)) },
                        onRenew = { nav.go(Route.Renew(sub.id)) },
                    )
                    else -> NoService(state.trialAvailable, onTrial) { nav.tab(MainTab.STORE) }
                }
            }
        }
    }
}

@Composable
private fun Header(state: HomeState) {
    val nav = LocalNavigator.current
    val c = Balloon.colors
    val f = fmt
    Row(Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        val account = stringResource(R.string.home_profile)
        BuddyAvatar(46.dp, Modifier.semantics { contentDescription = account }.tap(shrink = .92f) { nav.tab(MainTab.PROFILE) }, LocalBuddyStyle.current)
        Column(Modifier.weight(1f).padding(horizontal = if (narrow) 8.dp else 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    state.name?.let { stringResource(R.string.home_hello, it) } ?: stringResource(R.string.home_hello_guest),
                    Modifier.weight(1f, fill = false), style = Balloon.type.section, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (state.vip && !narrow) Pill(stringResource(Ui.string.tier_vip), c.gold)
            }
            if (LocalDemo.current.enabled) {
                Text(stringResource(R.string.demo_note), Modifier.tap(shrink = 1f) { nav.go(Route.DemoPanel) }.fitWidth(), style = Balloon.type.caption, color = c.gold, maxLines = 1, softWrap = false)
            }
        }
        if (state.signedIn) {
            val coins = stringResource(R.string.home_coins, f.n(state.coins))
            Row(
                Modifier.semantics(mergeDescendants = true) { contentDescription = coins }.tap(shrink = .94f) { nav.tab(MainTab.CLUB) }.clip(Dimens.chip).background(c.elevated).border(1.dp, c.border, Dimens.chip)
                    .heightIn(min = 40.dp).padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                CoinPicture(20.dp)
                RollingText(f.n(state.coins), Balloon.type.secondary.copy(fontWeight = FontWeight.Bold))
            }
        }
        IconTap(
            BalloonIcons.Bell, if (state.unread > 0) stringResource(R.string.home_notices_unread, f.n(state.unread)) else stringResource(R.string.home_notices),
            { nav.go(Route.Notices) }, Modifier.padding(start = 4.dp), badge = state.unread > 0,
        )
    }
}

@Composable
private fun ModeChip(mode: ConnectionMode, onClick: () -> Unit) {
    val c = Balloon.colors
    val name = stringResource(mode.words)
    val label = stringResource(R.string.home_mode, name)
    Row(
        Modifier.semantics(mergeDescendants = true) { contentDescription = label }.tap(shrink = .95f, onClick = onClick).clip(Dimens.chip).background(c.elevated).border(1.dp, c.border, Dimens.chip)
            .heightIn(min = 40.dp).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(mode.icon, null, Modifier.size(18.dp), tint = c.primary2)
        Text(name, style = Balloon.type.secondary.copy(fontWeight = FontWeight.SemiBold))
        Icon(BalloonIcons.Down, null, Modifier.size(15.dp), tint = c.text2)
    }
}

/** The title and the line under it for every state. */
private fun status(vpn: VpnState): Pair<Int, Int> = when (vpn) {
    VpnState.Idle, VpnState.Disconnected -> R.string.off_title to R.string.off_text
    VpnState.Preparing -> R.string.preparing_title to R.string.connecting_text
    is VpnState.Connecting -> R.string.connecting_title to R.string.connecting_text
    is VpnState.Connected -> R.string.on_title to R.string.on_text
    is VpnState.Reconnecting -> R.string.again_title to R.string.again_text
    VpnState.Disconnecting -> R.string.disconnecting_title to R.string.off_text
    is VpnState.Error -> R.string.error_title to vpn.problem.words
}

@get:StringRes
private val VpnProblem.words: Int
    get() = when (this) {
        VpnProblem.NO_INTERNET -> R.string.error_no_internet
        VpnProblem.NO_SUBSCRIPTION -> R.string.error_no_subscription
        VpnProblem.EXPIRED -> R.string.error_expired
        VpnProblem.TRAFFIC_FINISHED -> R.string.error_empty
        VpnProblem.SERVER_UNREACHABLE -> R.string.error_unreachable
        VpnProblem.PERMISSION -> R.string.error_permission
        VpnProblem.TIMEOUT -> R.string.error_timeout
        VpnProblem.NO_MATCHING_SERVER -> R.string.error_no_match
    }

@Composable
private fun Status(state: HomeState, title: Int, text: Int) {
    val c = Balloon.colors
    val f = fmt
    val motion = Balloon.motion
    AnimatedContent(
        title to text, Modifier.fillMaxWidth().padding(top = 14.dp).semantics { liveRegion = LiveRegionMode.Polite },
        transitionSpec = { (fadeIn(motion.fade()) + slideInVertically(motion.card()) { it / 5 }) togetherWith fadeOut(motion.fade()) }, label = "status",
    ) { (head, line) ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(head), style = Balloon.type.title, color = if (head == R.string.on_title) c.success else if (head == R.string.error_title) c.error else c.text, textAlign = TextAlign.Center)
            val vpn = state.vpn
            if (head == R.string.on_title && vpn is VpnState.Connected) {
                RollingText(Format.clock(rememberNow(1_000) - vpn.since), Balloon.type.tech.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold), Modifier.padding(vertical = 2.dp))
            }
            Text(stringResource(line), Modifier.widthIn(max = 320.dp), style = Balloon.type.secondary, color = c.text2, textAlign = TextAlign.Center)
            if (head == R.string.again_title && vpn is VpnState.Reconnecting) Text(stringResource(R.string.again_count, f.n(vpn.attempt), f.n(vpn.maxAttempts)), style = Balloon.type.caption, color = c.text3)
            else if (head == R.string.connecting_title || head == R.string.preparing_title) Text(stringResource(R.string.connecting_cancel), style = Balloon.type.caption, color = c.text3)
        }
    }
}

/** What to do about a failure. The first button is the one that solves it. */
@Composable
private fun Fixes(problem: VpnProblem, state: HomeState, connector: Connector, onSmart: () -> Unit) {
    val nav = LocalNavigator.current
    val sub = state.subscription
    val first: Pair<Int, () -> Unit> = when (problem) {
        VpnProblem.NO_SUBSCRIPTION -> R.string.error_see_plans to { nav.tab(MainTab.STORE) }
        VpnProblem.EXPIRED -> R.string.error_renew to { if (sub != null) nav.go(Route.Renew(sub.id)) else nav.tab(MainTab.STORE) }
        VpnProblem.TRAFFIC_FINISHED -> R.string.error_more_traffic to { if (sub != null) nav.go(Route.ExtraTraffic(sub.id)) else nav.tab(MainTab.STORE) }
        VpnProblem.NO_MATCHING_SERVER -> R.string.error_smart to { onSmart(); connector.connect() }
        else -> R.string.error_retry to { connector.connect() }
    }
    Column(Modifier.fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BalloonButton(stringResource(first.first), first.second, Modifier.fillMaxWidth(), icon = if (first.first == R.string.error_retry) BalloonIcons.Refresh else null)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BalloonButton(stringResource(R.string.error_doctor), { nav.go(Route.Doctor) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = BalloonIcons.Pulse, compact = true)
            BalloonButton(stringResource(R.string.error_server), { nav.tab(MainTab.SERVERS) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = BalloonIcons.Globe, compact = true)
        }
    }
}

@Composable
private fun Stats(state: HomeState) {
    val f = fmt
    val t = state.traffic
    Panel(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Stat(BalloonIcons.ArrowDown, stringResource(Ui.string.speed_down), f.speed(t.downBps.takeIf { state.settings.showSpeed }), Balloon.colors.primary2, Modifier.weight(1f))
            Box(Modifier.size(1.dp, 34.dp).background(Balloon.colors.border))
            Stat(BalloonIcons.ArrowUp, stringResource(Ui.string.speed_up), f.speed(t.upBps.takeIf { state.settings.showSpeed }), Balloon.colors.light, Modifier.weight(1f))
            Box(Modifier.size(1.dp, 34.dp).background(Balloon.colors.border))
            Stat(BalloonIcons.Pulse, stringResource(Ui.string.ping), t.pingMs?.let { it.toString() to "ms" }, Balloon.colors.success, Modifier.weight(1f))
        }
        AnimatedVisibility(state.settings.showSpeed && t.history.size > 3) {
            Sparkline(t.history, Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 12.dp).height(34.dp))
        }
    }
}

@Composable
private fun Stat(icon: ImageVector, name: String, value: Pair<String, String>?, tint: Color, modifier: Modifier) {
    val said = "$name ${value?.let { "${it.first} ${it.second}" } ?: "—"}"
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = said }, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(14.dp), tint = tint)
            Text(name, style = Balloon.type.caption, color = Balloon.colors.text2, maxLines = 1)
        }
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                Text(value?.first ?: "—", style = Balloon.type.tech.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                if (value != null) Text(value.second, Modifier.padding(bottom = 2.dp), style = Balloon.type.tech.copy(fontSize = 11.sp), color = Balloon.colors.text2, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ServerPanel(state: HomeState, onAuto: () -> Unit) {
    val nav = LocalNavigator.current
    val c = Balloon.colors
    val server: Server? = state.vpn.server ?: state.server
    Panel(Modifier.fillMaxWidth(), onClick = { nav.tab(MainTab.SERVERS) }, label = stringResource(R.string.server_change), padding = PaddingValues(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (server != null) Flag(server.country.code, 44.dp) else IconBubble(BalloonIcons.Globe, size = 44.dp)
            Column(Modifier.weight(1f)) {
                if (server != null) {
                    Text("${server.country.name.here()} · ${server.city.here()}", style = Balloon.type.body.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(server.name, style = Balloon.type.tech.copy(fontSize = 12.sp), color = c.text2, maxLines = 1)
                        if (server.quality != Quality.UNKNOWN) QualityMark(server.quality, height = 11.dp)
                        PingText(server)
                    }
                } else {
                    Text(stringResource(R.string.server_auto), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold))
                    Text(stringResource(R.string.server_auto_text), style = Balloon.type.caption, color = c.text2)
                }
            }
            val auto = stringResource(R.string.server_auto)
            Row(
                Modifier.semantics(mergeDescendants = true) { contentDescription = auto }.tap(enabled = !state.auto, shrink = .94f, onClick = onAuto).clip(Dimens.chip)
                    .background(if (state.auto) c.primary.copy(alpha = .16f) else Color.Transparent).border(1.dp, if (state.auto) c.primary2.copy(alpha = .4f) else c.border, Dimens.chip)
                    .heightIn(min = 34.dp).padding(horizontal = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(BalloonIcons.Sparkle, null, Modifier.size(15.dp), tint = if (state.auto) c.primary2 else c.text2)
                Text(stringResource(R.string.server_auto_short), style = Balloon.type.caption.copy(fontWeight = FontWeight.Bold), color = if (state.auto) c.primary2 else c.text2)
            }
            Icon(BalloonIcons.Forward, null, Modifier.size(18.dp), tint = c.text3)
        }
    }
}

@Composable
private fun NoService(trial: Boolean, onTrial: () -> Unit, onPlans: () -> Unit) {
    Panel(Modifier.fillMaxWidth(), glow = Balloon.colors.primary, spacing = 4.dp, padding = PaddingValues(18.dp)) {
        Text(stringResource(R.string.sub_none), style = Balloon.type.section)
        Text(stringResource(R.string.sub_none_text), style = Balloon.type.secondary, color = Balloon.colors.text2)
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BalloonButton(stringResource(R.string.sub_see_plans), onPlans, Modifier.weight(1f), compact = true)
            if (trial) BalloonButton(stringResource(R.string.sub_trial), onTrial, Modifier.weight(1f), kind = ButtonKind.SOFT, compact = true)
        }
    }
}

@Composable
internal fun ModeSheet(visible: Boolean, state: HomeState, supports: (ConnectionMode) -> Boolean, onMode: (ConnectionMode) -> Unit, onDomestic: (DomesticRoute) -> Unit, onClose: () -> Unit) {
    val connector = LocalConnector.current
    var changed by rememberSaveable { mutableStateOf(false) }
    BalloonSheet(visible, { changed = false; onClose() }, stringResource(R.string.mode_title)) {
        ConnectionMode.entries.forEach { mode ->
            val possible = supports(mode)
            Choice(
                stringResource(mode.words), mode == state.settings.mode, { onMode(mode); changed = true }, icon = mode.icon, enabled = possible,
                detail = stringResource(if (!possible) R.string.mode_unavailable else mode.about),
            )
            AnimatedVisibility(mode == ConnectionMode.ROUTING && state.settings.mode == mode) {
                Column(Modifier.padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.mode_domestic), style = Balloon.type.caption, color = Balloon.colors.text2)
                    Segments(listOf(DomesticRoute.DIRECT to stringResource(R.string.mode_direct), DomesticRoute.TUNNEL to stringResource(R.string.mode_tunnel)), state.settings.domestic, onDomestic)
                }
            }
        }
        AnimatedVisibility(changed && state.vpn is VpnState.Connected) {
            Note(stringResource(R.string.mode_reconnect), action = stringResource(R.string.mode_reconnect_action), onAction = { changed = false; onClose(); connector.connect() })
        }
    }
}

@get:StringRes
private val ConnectionMode.about: Int
    get() = when (this) {
        ConnectionMode.SMART -> R.string.mode_smart_text
        ConnectionMode.GAMING -> R.string.mode_gaming_text
        ConnectionMode.STREAMING -> R.string.mode_streaming_text
        ConnectionMode.DOWNLOAD -> R.string.mode_download_text
        ConnectionMode.BATTERY -> R.string.mode_battery_text
        ConnectionMode.ROUTING -> R.string.mode_routing_text
        ConnectionMode.MANUAL -> R.string.mode_manual_text
    }
