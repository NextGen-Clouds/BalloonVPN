package com.balloonvpn.feature.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Flag
import com.balloonvpn.core.designsystem.component.Globe
import com.balloonvpn.core.designsystem.component.GlobePoint
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.rememberGlobeState
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.map
import com.balloonvpn.core.domain.server
import com.balloonvpn.core.model.Reach
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerChoice
import com.balloonvpn.core.ui.PingText
import com.balloonvpn.core.ui.QualityMark
import com.balloonvpn.core.ui.here
import kotlinx.coroutines.flow.first

private val iran = GlobePoint("ir", 35.7, 51.4)

/** The earth with every country on it. Everything the globe can do, the row of countries can do too. */
@Composable
internal fun ServerMap(state: ServersState, bottom: PaddingValues, onPick: (Server) -> Unit, onDetails: (Server) -> Unit) {
    val motion = Balloon.motion
    val countries = remember(state.all) { state.all.groupBy { it.country.code }.values.map { CountryServers(it.first().country, it.sortedBy { s -> s.pingMs ?: 9_999 }) } }
    var code by rememberSaveable { mutableStateOf(state.chosen?.country?.code) }
    val shown = countries.firstOrNull { it.country.code == code } ?: countries.firstOrNull { it.country.code == state.chosen?.country?.code }
    val server = shown?.servers?.let { list -> list.firstOrNull { it.id == state.chosen?.id } ?: list.first() }
    val globe = rememberGlobeState(shown?.country?.lat ?: 40.0, shown?.country?.lon ?: 30.0)
    LaunchedEffect(shown?.country?.code) { shown?.let { globe.focus(it.country.lat - 8, it.country.lon + 8, motion = motion) } }
    val points = remember(countries) { countries.map { g -> GlobePoint(g.country.code, g.servers.first().lat, g.servers.first().lon, g.reach == Reach.ONLINE) } }
    val live = state.vpn is VpnState.Connected && state.vpn.server.country.code == shown?.country?.code
    Column(Modifier.fillMaxSize().padding(bottom = bottom.calculateBottomPadding()), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Globe(
                globe, points, stringResource(R.string.map_label), Modifier.fillMaxSize(), selected = shown?.country?.code, home = iran,
                routes = listOfNotNull(points.firstOrNull { it.id == shown?.country?.code }), connected = live, onSelect = { code = it },
            )
            Text(
                stringResource(R.string.map_hint), Modifier.padding(top = 8.dp).clip(CircleShape).background(Balloon.colors.background.copy(alpha = .78f)).padding(horizontal = 12.dp, vertical = 4.dp),
                style = Balloon.type.caption, color = Balloon.colors.text2,
            )
        }
        Column(Modifier.widthIn(max = Dimens.maxWidth), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyRow(contentPadding = PaddingValues(horizontal = Dimens.margin), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(countries, key = { it.country.code }) { g ->
                    val on = g.country.code == shown?.country?.code
                    Row(
                        Modifier.tap(shrink = .95f) { code = g.country.code }.clip(Dimens.chip).background(if (on) Balloon.colors.primary.copy(alpha = .22f) else Balloon.colors.elevated)
                            .border(1.dp, if (on) Balloon.colors.primary2 else Balloon.colors.border, Dimens.chip).heightIn(min = 40.dp).padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Flag(g.country.code, 22.dp)
                        Text(g.country.name.here(), style = Balloon.type.secondary)
                    }
                }
            }
            if (server != null) Panel(Modifier.padding(horizontal = Dimens.margin).fillMaxWidth(), padding = PaddingValues(14.dp)) {
                Row(Modifier.tap(label = stringResource(R.string.details), shrink = .985f) { onDetails(server) }, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Flag(server.country.code, 44.dp)
                    Column(Modifier.weight(1f)) {
                        Text("${server.country.name.here()} · ${server.city.here()}", style = Balloon.type.body.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.map_route, server.country.name.here()), style = Balloon.type.caption, color = Balloon.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(horizontalAlignment = Alignment.End) { PingText(server); QualityMark(server.quality, height = 11.dp) }
                }
                val open = server.reach == Reach.ONLINE
                BalloonButton(
                    stringResource(if (live && state.vpn.server.id == server.id) R.string.details_connected else if (!open) R.string.details_closed else R.string.chosen.takeIf { state.chosen?.id == server.id && state.choice != ServerChoice.Auto } ?: R.string.details_choose),
                    { onPick(server) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.SOFT, compact = true, enabled = open && !(state.choice as? ServerChoice.Fixed)?.serverId.equals(server.id),
                )
            }
        }
    }
}
