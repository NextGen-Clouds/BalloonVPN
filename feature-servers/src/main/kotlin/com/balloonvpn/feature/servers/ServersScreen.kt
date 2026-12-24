package com.balloonvpn.feature.servers

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.ChipRow
import com.balloonvpn.core.designsystem.component.Choice
import com.balloonvpn.core.designsystem.component.Field
import com.balloonvpn.core.designsystem.component.Flag
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.IconTap
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.ProgressBar
import com.balloonvpn.core.designsystem.component.Segments
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.StatePanel
import com.balloonvpn.core.designsystem.component.Tick
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.component.narrow
import com.balloonvpn.core.designsystem.component.rememberTyped
import com.balloonvpn.core.designsystem.component.sky
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.server
import com.balloonvpn.core.model.Reach
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerChoice
import com.balloonvpn.core.model.Tier
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalConnector
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.PingText
import com.balloonvpn.core.ui.QualityMark
import com.balloonvpn.core.ui.RetryPanel
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.TierPill
import com.balloonvpn.core.ui.color
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.rememberNow
import com.balloonvpn.core.ui.words
import com.balloonvpn.core.ui.R as Ui

@Composable
fun ServersScreen(bottom: PaddingValues, model: ServersViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val overlay = LocalOverlay.current
    val nav = LocalNavigator.current
    val connector = LocalConnector.current
    val f = fmt
    val refreshed = stringResource(R.string.servers_refreshed)
    var map by rememberSaveable { mutableStateOf(false) }
    var sorting by rememberSaveable { mutableStateOf(false) }
    Listen(model) { overlay.show(refreshed, ToastKind.GOOD) }

    val pick: (Server?) -> Unit = { server ->
        model.choose(server?.id)
        // a new choice while connected moves the connection; otherwise it is only remembered
        if (state.vpn is VpnState.Connected && server?.id != state.vpn.server?.id) connector.connect()
        overlay.show(f.resources.getString(R.string.selected_message, server?.let { "${f.text(it.country.name)} · ${it.name}" } ?: f.resources.getString(R.string.servers_auto)))
    }

    Column(Modifier.fillMaxSize().sky().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = Dimens.maxWidth).padding(horizontal = Dimens.margin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.servers_title), Modifier.weight(1f).semantics { heading() }, style = Balloon.type.title)
                Segments(listOf(false to stringResource(R.string.servers_list), true to stringResource(R.string.servers_map)), map, { map = it }, Modifier.width(172.dp))
            }
            if (!state.online) Note(stringResource(R.string.servers_offline), icon = BalloonIcons.WifiOff, color = Balloon.colors.gold)
        }
        AnimatedContent(map, Modifier.weight(1f).fillMaxWidth(), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "view") { isMap ->
            if (isMap) ServerMap(state, bottom, pick) { nav.go(Route.ServerDetails(it.id)) }
            else ServerList(state, busy, bottom, model, { sorting = true }, pick) { nav.go(Route.ServerDetails(it.id)) }
        }
    }
    BalloonSheet(sorting, { sorting = false }, stringResource(R.string.sort_title)) {
        listOf(ServerSort.PING to R.string.sort_ping, ServerSort.QUALITY to R.string.sort_quality, ServerSort.LOAD to R.string.sort_load, ServerSort.NAME to R.string.sort_name).forEach { (sort, name) ->
            Choice(stringResource(name), state.sort == sort, { model.sort(sort); sorting = false })
        }
    }
}

@Composable
private fun ServerList(
    state: ServersState, busy: String?, bottom: PaddingValues, model: ServersViewModel, onSort: () -> Unit, onPick: (Server?) -> Unit, onDetails: (Server) -> Unit,
) {
    val f = fmt
    val c = Balloon.colors
    val now = rememberNow()
    var open by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val searching = state.query.isNotBlank() || state.filter != ServerFilter.ALL
    LazyColumn(
        Modifier.widthIn(max = Dimens.maxWidth).fillMaxSize(), contentPadding = PaddingValues(start = Dimens.margin, end = Dimens.margin, top = 12.dp, bottom = bottom.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item("search") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val (query, search) = rememberTyped(state.query, model::search)
                Field(
                    query, search, stringResource(Ui.string.search), hint = stringResource(R.string.servers_search), icon = BalloonIcons.Search, showLabel = false, ime = ImeAction.Search,
                    trailing = if (query.isNotEmpty()) ({ IconTap(BalloonIcons.Close, stringResource(Ui.string.clear), { search("") }, filled = false, size = 36.dp) }) else null,
                )
                ChipRow(
                    listOf(
                        Triple(ServerFilter.ALL, stringResource(Ui.string.all), null), Triple(ServerFilter.RECOMMENDED, stringResource(R.string.filter_recommended), BalloonIcons.Sparkle),
                        Triple(ServerFilter.FAVORITES, stringResource(R.string.filter_favorites), BalloonIcons.Star), Triple(ServerFilter.GAMING, stringResource(R.string.filter_gaming), BalloonIcons.Gamepad),
                        Triple(ServerFilter.STREAMING, stringResource(R.string.filter_streaming), BalloonIcons.Play), Triple(ServerFilter.LOW_PING, stringResource(R.string.filter_low_ping), BalloonIcons.Bolt),
                    ),
                    state.filter, model::filter,
                )
                val tested = state.testing?.let { stringResource(R.string.test_running, f.percent((it * 100).toInt())) } ?: stringResource(R.string.test_last, f.ago(state.lastTest, now))
                if (narrow) Text(tested, style = Balloon.type.caption, color = c.text2)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (narrow) Spacer(Modifier.weight(1f)) else Text(tested, Modifier.weight(1f), style = Balloon.type.caption, color = c.text2)
                    if (state.testing != null) BalloonButton(stringResource(R.string.test_stop), model::stop, kind = ButtonKind.QUIET, compact = true)
                    else BalloonButton(stringResource(R.string.test_all), model::test, kind = ButtonKind.SOFT, compact = true, icon = BalloonIcons.Gauge, enabled = state.online)
                    IconTap(BalloonIcons.Refresh, stringResource(R.string.servers_refresh), model::refresh, enabled = busy == null)
                    IconTap(BalloonIcons.Sort, stringResource(R.string.sort_title), onSort)
                }
                AnimatedVisibility(state.testing != null) { ProgressBar(state.testing ?: 1f, height = 4.dp) }
            }
        }
        when (val load = state.load) {
            Load.Loading -> item("loading") { SkeletonList(5, 84.dp) }
            is Load.Failed -> item("failed") { RetryPanel(stringResource(load.reason.words), model::refresh) }
            is Load.Ready -> {
                if (!searching) item("auto") { AutoRow(state.choice == ServerChoice.Auto, state.best) { onPick(null) } }
                items(state.groups, key = { it.country.code }) { group ->
                    val code = group.country.code
                    CountryCard(
                        group, code in open || searching, state, now, Modifier.animateItem(), { open = if (code in open) open - code else open + code }, onPick, onDetails, model::favorite,
                    )
                }
                if (state.groups.isEmpty()) item("none") {
                    val stars = state.filter == ServerFilter.FAVORITES && state.query.isBlank()
                    StatePanel(
                        BuddyMood.CURIOUS, stringResource(if (stars) R.string.none_favorites else R.string.none_title), stringResource(if (stars) R.string.none_favorites_text else R.string.none_text),
                        action = stringResource(R.string.none_clear), onAction = model::showAll, style = LocalBuddyStyle.current, buddySize = 170.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoRow(selected: Boolean, best: Server?, onClick: () -> Unit) {
    Panel(Modifier.fillMaxWidth(), onClick = onClick, glow = if (selected) Balloon.colors.primary else null, padding = PaddingValues(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBubble(BalloonIcons.Sparkle, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.servers_auto), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold))
                Text(
                    if (best != null) stringResource(R.string.servers_auto_now, "${best.country.name.here()} · ${best.name}") else stringResource(R.string.servers_auto_text),
                    style = Balloon.type.caption, color = Balloon.colors.text2,
                )
            }
            Tick(selected, round = true)
        }
    }
}

@Composable
private fun CountryCard(
    group: CountryServers, open: Boolean, state: ServersState, now: Long, modifier: Modifier, onToggle: () -> Unit, onPick: (Server) -> Unit, onDetails: (Server) -> Unit, onFavorite: (Server) -> Unit,
) {
    val f = fmt
    val c = Balloon.colors
    val name = group.country.name.here()
    val turn by animateFloatAsState(if (open) 180f else 0f, Balloon.motion.card(), label = "arrow")
    val holds = group.servers.any { it.id == state.chosen?.id }
    Column(modifier.fillMaxWidth().clip(Dimens.card).background(c.card).border(1.dp, if (holds) c.primary2.copy(alpha = .45f) else c.border, Dimens.card)) {
        Row(
            Modifier.fillMaxWidth().tap(label = stringResource(if (open) R.string.collapse else R.string.expand, name), shrink = .985f, onClick = onToggle).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Flag(group.country.code, 44.dp)
            Column(Modifier.weight(1f)) {
                Text(name, style = Balloon.type.body.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                val load = group.load?.let { " · " + stringResource(R.string.load, f.percent(it)) }.orEmpty()
                Text(f.plural(Ui.plurals.servers, group.servers.size) + load, style = Balloon.type.caption, color = c.text2, maxLines = if (narrow) 2 else 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                if (group.reach == Reach.ONLINE) {
                    Text(group.bestPing?.let { "$it ms" } ?: "—", style = Balloon.type.tech.copy(fontWeight = FontWeight.Bold), color = group.quality.color)
                    Text(stringResource(R.string.best_ping), style = Balloon.type.caption, color = c.text3)
                } else Pill(stringResource(group.reach.words), group.reach.color)
            }
            Icon(BalloonIcons.Down, null, Modifier.size(18.dp).rotate(turn), tint = c.text2)
        }
        AnimatedVisibility(open, enter = expandVertically(Balloon.motion.card()) + fadeIn(Balloon.motion.fade()), exit = shrinkVertically(Balloon.motion.card()) + fadeOut(Balloon.motion.fade())) {
            Column {
                group.servers.forEach { server ->
                    Hairline()
                    ServerRow(server, server.id == (state.choice as? ServerChoice.Fixed)?.serverId, state.vpn is VpnState.Connected && state.vpn.server.id == server.id, now, { onPick(server) }, { onDetails(server) }, { onFavorite(server) })
                }
            }
        }
    }
}

@Composable
private fun ServerRow(server: Server, chosen: Boolean, connected: Boolean, now: Long, onPick: () -> Unit, onDetails: () -> Unit, onFavorite: () -> Unit) {
    val f = fmt
    val c = Balloon.colors
    val open = server.reach == Reach.ONLINE || server.reach == Reach.UNKNOWN
    Row(
        Modifier.fillMaxWidth().background(if (chosen) c.primary.copy(alpha = .10f) else Color.Transparent).tap(enabled = open, shrink = .985f, onClick = onPick).padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(server.name, style = Balloon.type.body.copy(fontWeight = FontWeight.SemiBold), color = if (open) c.text else c.text2, maxLines = 1)
                if (connected) Pill(stringResource(R.string.in_use), c.success) else if (server.tier == Tier.VIP) TierPill(server.tier)
            }
            val load = server.loadPercent?.let { stringResource(R.string.load, f.percent(it)) }
            Text(listOfNotNull(server.city.here(), load, f.ago(server.checkedAt, now)).joinToString(" · "), style = Balloon.type.caption, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (server.reach == Reach.ONLINE || server.reach == Reach.UNKNOWN) Column(horizontalAlignment = Alignment.End) { PingText(server); QualityMark(server.quality, height = 11.dp) }
        else Pill(stringResource(server.reach.words), server.reach.color)
        Row {
            IconTap(
                if (server.favorite) BalloonIcons.StarFilled else BalloonIcons.Star, stringResource(if (server.favorite) R.string.favorite_remove else R.string.favorite_add), onFavorite,
                tint = if (server.favorite) c.gold else c.text2, filled = false, size = 40.dp,
            )
            IconTap(BalloonIcons.Info, stringResource(R.string.details), onDetails, tint = c.text2, filled = false, size = 40.dp)
        }
    }
}
