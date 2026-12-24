package com.balloonvpn.feature.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Flag
import com.balloonvpn.core.designsystem.component.Globe
import com.balloonvpn.core.designsystem.component.GlobePoint
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconTap
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.rememberGlobeState
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.server
import com.balloonvpn.core.model.Reach
import com.balloonvpn.core.model.ServerFeature
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalConnector
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.QualityMark
import com.balloonvpn.core.ui.TierPill
import com.balloonvpn.core.ui.color
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.rememberNow
import com.balloonvpn.core.ui.words
import com.balloonvpn.core.ui.R as Ui

@Composable
fun ServerDetailsScreen(id: String, model: ServersViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val connector = LocalConnector.current
    val f = fmt
    val c = Balloon.colors
    val server = state.all.firstOrNull { it.id == id }
    val connected = state.vpn is VpnState.Connected
    val here = connected && state.vpn.server?.id == id
    val open = server != null && (server.reach == Reach.ONLINE || server.reach == Reach.UNKNOWN)
    Listen(model)
    Page(
        server?.name.orEmpty(), nav::back, stringResource(Ui.string.back),
        actions = {
            if (server != null) IconTap(
                if (server.favorite) BalloonIcons.StarFilled else BalloonIcons.Star, stringResource(if (server.favorite) R.string.favorite_remove else R.string.favorite_add), { model.favorite(server) },
                tint = if (server.favorite) c.gold else c.text,
            )
        },
        bottom = {
            if (server != null) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BalloonButton(
                    stringResource(if (here) R.string.details_connected else if (!open) R.string.details_closed else if (connected) R.string.details_switch else R.string.details_connect),
                    { model.choose(id); connector.connect(); nav.tab(MainTab.HOME) }, Modifier.fillMaxWidth(), enabled = open && !here, icon = if (here) BalloonIcons.Check else BalloonIcons.Power,
                )
                if (!connected && open) BalloonButton(stringResource(R.string.details_choose), { model.choose(id); nav.back() }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET, compact = true)
            }
        },
    ) {
        if (server == null) return@Page SkeletonList(4)
        val point = GlobePoint(server.id, server.lat, server.lon, true)
        val route = stringResource(R.string.map_route, server.country.name.here())
        Globe(
            rememberGlobeState(server.lat - 4, server.lon + 14), listOf(point), route, Modifier.fillMaxWidth().height(230.dp), selected = server.id, home = GlobePoint("ir", 35.7, 51.4), routes = listOf(point),
            connected = here, radius = .62f,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Flag(server.country.code, 54.dp)
            Column(Modifier.weight(1f)) {
                Text("${server.country.name.here()} · ${server.city.here()}", style = Balloon.type.subtitle)
                Text(route, style = Balloon.type.caption, color = c.text2)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TierPill(server.tier)
            if (ServerFeature.GAMING in server.features) Pill(stringResource(R.string.details_gaming), icon = BalloonIcons.Gamepad)
            if (ServerFeature.STREAMING in server.features) Pill(stringResource(R.string.details_streaming), icon = BalloonIcons.Play)
        }
        val now = rememberNow()
        val dash = stringResource(Ui.string.unknown_value)
        LineGroup {
            Fact(R.string.details_status) { Text(stringResource(server.reach.words), style = Balloon.type.body, color = server.reach.color) }
            Fact(R.string.details_quality) { QualityMark(server.quality, word = true) }
            Fact(R.string.details_ping) { Tech(server.pingMs?.let { "$it ms" } ?: dash) }
            Fact(R.string.details_jitter) { Tech(server.jitterMs?.let { "$it ms" } ?: dash) }
            Fact(R.string.details_loss) { Tech(server.lossPercent?.let { "$it%" } ?: dash) }
            Fact(R.string.details_speed) { Tech(server.throughputMbps?.let { "${it.toInt()} Mbps" } ?: dash) }
            Fact(R.string.details_load) { Tech(server.loadPercent?.let { "$it%" } ?: dash) }
            Fact(R.string.details_success) { Tech(server.successRate?.let { "${(it * 100).toInt()}%" } ?: dash) }
            Fact(R.string.details_checked, last = true) { Text(f.ago(server.checkedAt, now), style = Balloon.type.secondary, color = c.text2) }
        }
        DemoTag()
    }
}

@Composable
private fun Tech(text: String) = Text(text, style = Balloon.type.tech)

@Composable
private fun Fact(name: Int, last: Boolean = false, value: @Composable () -> Unit) {
    Line(stringResource(name), trailing = value)
    if (!last) Hairline()
}
