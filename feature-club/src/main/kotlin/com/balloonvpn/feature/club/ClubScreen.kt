package com.balloonvpn.feature.club

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.buddy.BuddyStyle
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.Burst
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Chest
import com.balloonvpn.core.designsystem.component.Choice
import com.balloonvpn.core.designsystem.component.CoinPicture
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Picture
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.ProgressBar
import com.balloonvpn.core.designsystem.component.RollingText
import com.balloonvpn.core.designsystem.component.SectionTitle
import com.balloonvpn.core.designsystem.component.SheetFor
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.StatePanel
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.component.narrow
import com.balloonvpn.core.designsystem.component.sky
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.Club
import com.balloonvpn.core.model.Level
import com.balloonvpn.core.model.Mission
import com.balloonvpn.core.model.MissionAction
import com.balloonvpn.core.model.MissionKind
import com.balloonvpn.core.model.Reward
import com.balloonvpn.core.model.RewardKind
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.Navigator
import com.balloonvpn.core.ui.RetryPanel
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.icon
import com.balloonvpn.core.ui.words
import kotlinx.coroutines.delay
import com.balloonvpn.core.designsystem.R as Art
import com.balloonvpn.core.ui.R as Ui

@Composable
fun ClubScreen(bottom: PaddingValues, model: ClubViewModel = hiltViewModel()) {
    val load by model.state.collectAsStateWithLifecycle()
    val signedIn by model.signedIn.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val haptics = Balloon.haptics
    val f = fmt
    var rain by remember { mutableIntStateOf(0) }
    var asked by remember { mutableStateOf<Reward?>(null) }
    var levels by rememberSaveable { mutableStateOf(false) }
    var history by rememberSaveable { mutableStateOf(false) }
    Listen(model) {
        haptics.success()
        when (it) {
            is ClubEvent.Coins -> { rain++; overlay.show(f.resources.getString(R.string.got_coins, f.n(it.amount)), ToastKind.COIN) }
            else -> { asked = null; rain++; overlay.show(f.resources.getString(R.string.reward_done), ToastKind.GOOD) }
        }
    }
    val club = load.valueOrNull
    Box(Modifier.fillMaxSize().sky(Balloon.colors.gold, .75f)) {
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = Dimens.maxWidth).fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = Dimens.margin).padding(bottom),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.club_title), Modifier.padding(top = 14.dp).semantics { heading() }, style = Balloon.type.title)
            if (!signedIn) return@Column StatePanel(
                BuddyMood.CHEERING, stringResource(R.string.club_sign_in), stringResource(R.string.club_sign_in_text), action = stringResource(R.string.club_sign_in_go), onAction = { nav.go(Route.Login()) },
                style = LocalBuddyStyle.current,
            )
            when (val l = load) {
                is Load.Failed -> return@Column RetryPanel(stringResource(l.reason.words), {})
                Load.Loading -> return@Column SkeletonList(3, 170.dp)
                else -> Unit
            }
            if (club == null) return@Column
            Hero(club, rain) { levels = true }
            Daily(club, busy == "daily", model::daily)
            Missions(club.missions, busy, model::mission)
            SectionTitle(stringResource(R.string.rewards_title))
            club.rewards.chunked(2).forEach { pair ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { RewardCard(it, club.coins, Modifier.weight(1f).fillMaxHeight()) { asked = it } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            LineGroup {
                Line(stringResource(R.string.club_wardrobe), icon = BalloonIcons.Shirt, detail = stringResource(R.string.club_wardrobe_text), onClick = { nav.go(Route.Wardrobe) }); Hairline()
                Line(stringResource(R.string.club_referral), icon = BalloonIcons.Users, detail = stringResource(R.string.club_referral_text), onClick = { nav.go(Route.Referral) }); Hairline()
                Line(stringResource(R.string.club_history), icon = BalloonIcons.Clock, onClick = { history = true })
            }
            Text(stringResource(R.string.club_rules), style = Balloon.type.caption, color = Balloon.colors.text3)
            DemoTag()
        }
        Burst(rain, Modifier.fillMaxSize(), coins = true)
    }
    val coins = club?.coins ?: 0
    SheetFor(asked, { asked = null }, { stringResource(R.string.reward_confirm, it.title.here()) }) { r ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            RewardPicture(r, 96.dp)
            Text(
                if (coins >= r.cost) stringResource(R.string.reward_confirm_text, f.n(r.cost), f.n(coins - r.cost)) else stringResource(R.string.reward_short, f.n(r.cost - coins)),
                Modifier.padding(vertical = 12.dp), style = Balloon.type.secondary, color = Balloon.colors.text2, textAlign = TextAlign.Center,
            )
        }
        BalloonButton(stringResource(R.string.reward_get), { model.redeem(r.id) }, Modifier.fillMaxWidth(), kind = ButtonKind.GOLD, enabled = coins >= r.cost, loading = busy == "redeem")
    }
    BalloonSheet(levels, { levels = false }, stringResource(R.string.club_levels)) {
        val now = club?.progress ?: return@BalloonSheet
        Level.entries.forEach { level ->
            val floor = f.n(club.levelFloors[level] ?: 0)
            Choice(
                stringResource(level.words), level == now.level, { levels = false }, detail = stringResource(R.string.club_level_from, floor) + (club.levelCoins[level]?.takeIf { it > 0 }?.let { " · " + stringResource(R.string.club_level_reward, f.n(it)) } ?: ""),
                trailing = { Picture(level.badge, Modifier.size(42.dp), alpha = if (level <= now.level) 1f else .4f) },
            )
        }
    }
    BalloonSheet(history, { history = false }, stringResource(R.string.club_history)) {
        val entries = club?.history.orEmpty()
        if (entries.isEmpty()) Text(stringResource(R.string.club_history_empty), style = Balloon.type.secondary, color = Balloon.colors.text2)
        else LineGroup {
            entries.take(30).forEachIndexed { i, e ->
                if (i > 0) Hairline()
                Line(e.title.here(), detail = f.dateTime(e.at), trailing = {
                    Text((if (e.amount > 0) "+ " else "− ") + f.n(kotlin.math.abs(e.amount)), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold), color = if (e.amount > 0) Balloon.colors.gold else Balloon.colors.text2)
                })
            }
        }
    }
}

@get:StringRes
val Level.words: Int
    get() = when (this) {
        Level.ROOKIE -> R.string.level_rookie
        Level.EXPLORER -> R.string.level_explorer
        Level.PILOT -> R.string.level_pilot
        Level.CAPTAIN -> R.string.level_captain
        Level.LEGEND -> R.string.level_legend
    }

val Level.badge: Int
    get() = when (this) {
        Level.ROOKIE -> Art.drawable.prop_badge_1
        Level.EXPLORER -> Art.drawable.prop_badge_2
        Level.PILOT -> Art.drawable.prop_badge_3
        Level.CAPTAIN -> Art.drawable.prop_badge_4
        Level.LEGEND -> Art.drawable.prop_badge_5
    }

@Composable
private fun Hero(club: Club, rain: Int, onLevels: () -> Unit) {
    val f = fmt
    val c = Balloon.colors
    val p = club.progress
    var happy by remember { mutableStateOf(false) }
    LaunchedEffect(rain) { if (rain > 0) { happy = true; delay(1_600); happy = false } }
    Panel(Modifier.fillMaxWidth(), glow = c.gold, padding = PaddingValues(18.dp), spacing = 14.dp, fill = Brush.linearGradient(listOf(Color(0xFF0B1738), Color(0xFF1C2A55), Color(0xFF3A2F2A)))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.club_coins), style = Balloon.type.secondary, color = Color(0xFFC3D2F5))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoinPicture(38.dp, spin = happy)
                    RollingText(f.n(club.coins), Balloon.type.display, color = Color.White)
                }
            }
            val small = narrow
            Box(Modifier.size(if (small) 122.dp else 150.dp, if (small) 104.dp else 128.dp)) {
                Buddy(if (happy) BuddyMood.CHEERING else BuddyMood.WAITING, Modifier.align(Alignment.CenterStart).size(if (small) 104.dp else 128.dp), LocalBuddyStyle.current)
                Chest(happy, Modifier.align(Alignment.BottomEnd).size(if (small) 50.dp else 62.dp))
            }
        }
        Row(Modifier.tap(label = stringResource(R.string.club_levels), shrink = .985f, onClick = onLevels), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Picture(p.level.badge, Modifier.size(50.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(p.level.words), Modifier.weight(1f), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    Text(stringResource(R.string.club_points, f.n(p.points)), style = Balloon.type.caption, color = Color(0xFFC3D2F5))
                }
                ProgressBar(p.fraction, color = Color(0xFFFFD36A), track = Color.White.copy(alpha = .16f))
                val next = Level.entries.getOrNull(p.level.ordinal + 1)
                val goal = p.next
                Text(
                    if (next == null || goal == null) stringResource(R.string.club_top) else stringResource(R.string.club_to_next, f.n(goal - p.points), stringResource(next.words)),
                    style = Balloon.type.caption, color = Color(0xFFC3D2F5),
                )
            }
        }
    }
}

@Composable
private fun Daily(club: Club, busy: Boolean, onClaim: () -> Unit) {
    val f = fmt
    val c = Balloon.colors
    Panel(Modifier.fillMaxWidth(), spacing = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.daily_title), Modifier.weight(1f), style = Balloon.type.section)
            Pill(stringResource(R.string.daily_streak, f.n(club.streak)), c.gold, icon = BalloonIcons.Bolt)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            club.week.forEach { day ->
                val said = stringResource(R.string.daily_day, f.n(day.day)) + "، " + f.plural(Ui.plurals.coins, day.coins) + "، " +
                    stringResource(if (day.claimed) R.string.daily_state_claimed else if (day.today) R.string.daily_state_today else R.string.daily_state_wait)
                val live = day.today && !day.claimed
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = said }.clip(RoundedCornerShape(14.dp))
                        .background(if (live) c.gold.copy(alpha = .20f) else if (day.claimed) c.success.copy(alpha = .12f) else c.text.copy(alpha = .05f))
                        .border(1.dp, if (live) c.gold else Color.Transparent, RoundedCornerShape(14.dp)).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(f.n(day.day), style = Balloon.type.caption, color = c.text2)
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        if (day.claimed) Icon(BalloonIcons.Check, null, Modifier.size(20.dp), tint = c.success)
                        else if (day.day == 7) Picture(Art.drawable.prop_chest, Modifier.size(28.dp))
                        else CoinPicture(23.dp)
                    }
                    Text(f.n(day.coins), style = Balloon.type.caption.copy(fontWeight = FontWeight.Bold), color = if (day.claimed) c.success else c.text)
                }
            }
        }
        val today = club.week.firstOrNull { it.today }
        if (club.canClaimToday) BalloonButton(stringResource(R.string.daily_claim, f.n(today?.coins ?: 0)), onClaim, Modifier.fillMaxWidth(), kind = ButtonKind.GOLD, compact = true, loading = busy)
        else Text(stringResource(R.string.daily_done), style = Balloon.type.secondary, color = c.text2)
        Text(stringResource(R.string.daily_seventh), style = Balloon.type.caption, color = c.text3)
    }
}

@Composable
private fun Missions(missions: List<Mission>, busy: String?, onClaim: (String) -> Unit) {
    val nav = LocalNavigator.current
    val f = fmt
    val c = Balloon.colors
    SectionTitle(stringResource(R.string.missions_title))
    LineGroup(Modifier.animateContentSize()) {
        // what can be collected comes first and what is over goes last
        missions.sortedBy { if (it.done && !it.claimed) 0 else if (!it.claimed) 1 else 2 }.forEachIndexed { i, m ->
            if (i > 0) Hairline()
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBubble(m.action.icon, if (m.claimed) c.success else c.gold, 40.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(m.title.here(), style = Balloon.type.body.copy(fontWeight = FontWeight.SemiBold), color = if (m.claimed) c.text2 else c.text)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CoinPicture(15.dp)
                        Text(f.n(m.coins) + " · " + stringResource(if (m.kind == MissionKind.DAILY) R.string.missions_daily else R.string.missions_once), style = Balloon.type.caption, color = c.text2)
                    }
                    if (m.goal > 1 && !m.claimed) ProgressBar(m.progress.toFloat() / m.goal, height = 5.dp, color = c.gold)
                }
                if (m.claimed) Pill(stringResource(R.string.mission_done), c.success, icon = BalloonIcons.Check)
                else if (m.done) BalloonButton(stringResource(R.string.mission_claim), { onClaim(m.id) }, kind = ButtonKind.GOLD, compact = true, loading = busy == m.id)
                else if (m.action != MissionAction.NONE) BalloonButton(stringResource(R.string.mission_go), { m.action.open(nav) }, kind = ButtonKind.SOFT, compact = true)
            }
        }
    }
}

private val MissionAction.icon: ImageVector
    get() = when (this) {
        MissionAction.CONNECT -> BalloonIcons.Power
        MissionAction.PROFILE -> BalloonIcons.Person
        MissionAction.STORE -> BalloonIcons.Bag
        MissionAction.REFERRAL -> BalloonIcons.Users
        MissionAction.SPEED_TEST -> BalloonIcons.Gauge
        MissionAction.WARDROBE -> BalloonIcons.Shirt
        MissionAction.NONE -> BalloonIcons.Star
    }

private fun MissionAction.open(nav: Navigator) = when (this) {
    MissionAction.CONNECT -> nav.tab(MainTab.HOME)
    MissionAction.PROFILE -> nav.go(Route.EditProfile)
    MissionAction.STORE -> nav.tab(MainTab.STORE)
    MissionAction.REFERRAL -> nav.go(Route.Referral)
    MissionAction.SPEED_TEST -> nav.tab(MainTab.SERVERS)
    MissionAction.WARDROBE -> nav.go(Route.Wardrobe)
    MissionAction.NONE -> Unit
}

@Composable
private fun RewardPicture(reward: Reward, size: Dp) {
    val item = reward.itemId
    when (reward.kind) {
        RewardKind.OUTFIT -> Buddy(BuddyMood.WAITING, Modifier.size(size), BuddyStyle(outfit = item ?: "classic"), animate = false)
        RewardKind.SEASONAL -> Buddy(BuddyMood.WAITING, Modifier.size(size), BuddyStyle(occasion = item), animate = false)
        RewardKind.DISCOUNT, RewardKind.WALLET -> Picture(Art.drawable.prop_bank_card, Modifier.size(size))
        RewardKind.DAYS -> Picture(Art.drawable.prop_clock, Modifier.size(size))
        RewardKind.TRAFFIC -> Picture(Art.drawable.prop_balloon, Modifier.size(size))
        RewardKind.THEME -> Picture(Art.drawable.prop_gift_box, Modifier.size(size))
    }
}

@Composable
private fun RewardCard(reward: Reward, coins: Int, modifier: Modifier, onClick: () -> Unit) {
    val f = fmt
    val c = Balloon.colors
    val gone = reward.stock == 0
    Panel(modifier, onClick = { if (!gone) onClick() }, shape = Dimens.cardSmall, padding = PaddingValues(14.dp)) {
        Box(Modifier.fillMaxWidth().height(78.dp).alpha(if (gone) .4f else 1f), contentAlignment = Alignment.Center) { RewardPicture(reward, 74.dp) }
        Text(reward.title.here(), Modifier.padding(top = 8.dp), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(reward.detail.here(), style = Balloon.type.caption, color = c.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            CoinPicture(20.dp)
            Text(f.n(reward.cost), Modifier.weight(1f), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold), color = if (coins >= reward.cost && !gone) c.gold else c.text3)
            reward.stock?.let { Text(if (gone) stringResource(R.string.reward_gone) else stringResource(R.string.reward_stock, f.n(it)), style = Balloon.type.caption, color = c.text3) }
        }
    }
}
