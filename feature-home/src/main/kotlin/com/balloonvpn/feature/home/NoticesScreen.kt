package com.balloonvpn.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.ChipRow
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.IconTap
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.StatePanel
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.model.Notice
import com.balloonvpn.core.model.NoticeKind
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.Navigator
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.rememberNow
import com.balloonvpn.core.ui.R as Ui

private enum class Group(val title: Int, val kinds: Set<NoticeKind>) {
    ALL(R.string.notices_all, NoticeKind.entries.toSet()),
    SERVICE(R.string.notices_service, setOf(NoticeKind.TRAFFIC, NoticeKind.EXPIRY, NoticeKind.PAYMENT, NoticeKind.UPDATE, NoticeKind.OUTAGE, NoticeKind.CONNECTION)),
    CLUB(R.string.notices_club, setOf(NoticeKind.REWARD, NoticeKind.DAILY, NoticeKind.OFFER)),
    SUPPORT(R.string.notices_support, setOf(NoticeKind.SUPPORT)),
}

@Composable
fun NoticesScreen(model: NoticesViewModel = hiltViewModel()) {
    val nav = LocalNavigator.current
    val notices by model.notices.collectAsStateWithLifecycle()
    var group by rememberSaveable { mutableStateOf(Group.ALL) }
    val shown = notices.filter { it.kind in group.kinds }
    Page(
        stringResource(R.string.notices_title), nav::back, stringResource(Ui.string.back), scrolls = false,
        actions = { if (notices.any { !it.read }) IconTap(BalloonIcons.Check, stringResource(R.string.notices_read_all), model::readAll) },
    ) {
        ChipRow(Group.entries.map { Triple(it, stringResource(it.title), null) }, group, { group = it })
        if (shown.isEmpty()) return@Page StatePanel(BuddyMood.SLEEPY, stringResource(R.string.notices_empty), stringResource(R.string.notices_empty_text), style = LocalBuddyStyle.current)
        val now = rememberNow()
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shown, key = { it.id }) { NoticeRow(it, now, Modifier.animateItem()) { model.read(it.id); follow(it, nav) } }
        }
    }
}

private fun follow(notice: Notice, nav: Navigator) = when (notice.kind) {
    NoticeKind.TRAFFIC, NoticeKind.EXPIRY, NoticeKind.PAYMENT -> nav.go(Route.Subscriptions)
    NoticeKind.REWARD, NoticeKind.DAILY -> nav.tab(MainTab.CLUB)
    NoticeKind.OFFER -> nav.tab(MainTab.STORE)
    NoticeKind.SUPPORT -> nav.go(Route.Support)
    NoticeKind.OUTAGE -> nav.go(Route.NetworkStatus)
    NoticeKind.UPDATE -> nav.go(Route.About)
    NoticeKind.CONNECTION -> nav.tab(MainTab.HOME)
}

@Composable
private fun NoticeRow(notice: Notice, now: Long, modifier: Modifier, onClick: () -> Unit) {
    val c = Balloon.colors
    val (icon, tint) = look(notice.kind)
    val unread = stringResource(R.string.notices_unread)
    Panel(modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBubble(icon, tint, 42.dp)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(notice.title.here(), Modifier.weight(1f), style = Balloon.type.body.copy(fontWeight = if (notice.read) FontWeight.Medium else FontWeight.Bold))
                    if (!notice.read) Box(Modifier.size(8.dp).clip(CircleShape).background(c.primary2).semantics { contentDescription = unread })
                }
                Text(notice.body.here(), style = Balloon.type.secondary, color = c.text2)
                Text(fmt.ago(notice.at, now), Modifier.padding(top = 4.dp), style = Balloon.type.caption, color = c.text3)
            }
        }
    }
}

@Composable
private fun look(kind: NoticeKind): Pair<ImageVector, Color> = Balloon.colors.let { c ->
    when (kind) {
        NoticeKind.TRAFFIC -> BalloonIcons.Gauge to c.gold
        NoticeKind.EXPIRY -> BalloonIcons.Clock to c.gold
        NoticeKind.PAYMENT -> BalloonIcons.Receipt to c.success
        NoticeKind.REWARD, NoticeKind.DAILY -> BalloonIcons.Gift to c.gold
        NoticeKind.SUPPORT -> BalloonIcons.Headset to c.primary2
        NoticeKind.UPDATE -> BalloonIcons.Rocket to c.primary2
        NoticeKind.OUTAGE -> BalloonIcons.Warning to c.error
        NoticeKind.OFFER -> BalloonIcons.Ticket to c.primary2
        NoticeKind.CONNECTION -> BalloonIcons.Shield to c.success
    }
}
