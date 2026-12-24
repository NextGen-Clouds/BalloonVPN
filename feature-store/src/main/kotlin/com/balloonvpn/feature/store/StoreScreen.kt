package com.balloonvpn.feature.store

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.ChipRow
import com.balloonvpn.core.designsystem.component.CoinPicture
import com.balloonvpn.core.designsystem.component.Flag
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.SectionTitle
import com.balloonvpn.core.designsystem.component.Segments
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.StatePanel
import com.balloonvpn.core.designsystem.component.sky
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.Plan
import com.balloonvpn.core.model.PlanBadge
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.GradientCard
import com.balloonvpn.core.ui.LightPill
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.RetryPanel
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.subscriptionWords
import com.balloonvpn.core.ui.travels
import com.balloonvpn.core.ui.words
import kotlinx.coroutines.flow.map
import com.balloonvpn.core.ui.R as Ui

@Composable
fun StoreScreen(bottom: PaddingValues, model: StoreViewModel = hiltViewModel()) {
    Box(Modifier.fillMaxSize().sky().statusBarsPadding(), contentAlignment = Alignment.TopCenter) { Plans(model, null, bottom) }
}

/** The same plans, to renew one subscription. */
@Composable
fun RenewScreen(subscriptionId: String, model: StoreViewModel = hiltViewModel()) {
    val nav = LocalNavigator.current
    val subs by model.subscriptions.collectAsStateWithLifecycle()
    val sub = subs.firstOrNull { it.id == subscriptionId }
    LaunchedEffect(sub?.tier) { sub?.let { model.tier(it.tier) } }
    Page(stringResource(R.string.store_renew_title, sub?.name.orEmpty()), nav::back, stringResource(Ui.string.back), scrolls = false) {
        Plans(model, subscriptionId, WindowInsets.navigationBars.asPaddingValues(), 0.dp)
    }
}

@Composable
private fun Plans(model: StoreViewModel, renew: String?, bottom: PaddingValues, edge: Dp = Dimens.margin) {
    val state by model.state.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val f = fmt
    Listen(model)
    LazyColumn(
        Modifier.widthIn(max = Dimens.maxWidth).fillMaxSize(), contentPadding = PaddingValues(start = edge, end = edge, top = 8.dp, bottom = bottom.calculateBottomPadding() + 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item("head") {
            if (renew != null) Note(stringResource(R.string.store_renew_text), icon = BalloonIcons.Check, color = Balloon.colors.success)
            else Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.store_title), Modifier.semantics { heading() }, style = Balloon.type.title)
                    Text(stringResource(R.string.store_text), Modifier.padding(top = 4.dp), style = Balloon.type.secondary, color = Balloon.colors.text2)
                    DemoTag(Modifier.padding(top = 8.dp), stringResource(R.string.store_prices))
                }
                Buddy(BuddyMood.HOLDING_CARD, Modifier.size(148.dp), LocalBuddyStyle.current)
            }
        }
        when (val load = state.load) {
            Load.Loading -> item("loading") { SkeletonList(3, 150.dp) }
            is Load.Failed -> item("failed") { RetryPanel(stringResource(load.reason.words), model::refresh) }
            is Load.Ready -> {
                item("tabs") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Segments(state.tiers.map { it to stringResource(it.words) }, state.tier, model::tier)
                        if (state.months.size > 1) ChipRow(state.months.map { Triple(it, f.plural(Ui.plurals.months, it), null) }, state.month, model::month)
                    }
                }
                items(state.plans, key = { it.id }) { plan -> PlanCard(plan, Modifier.animateItem()) { nav.go(Route.PlanDetails(plan.id, renew)) } }
                if (state.plans.isEmpty()) item("empty") { StatePanel(BuddyMood.CURIOUS, stringResource(R.string.store_empty), stringResource(R.string.store_empty_text), style = LocalBuddyStyle.current) }
            }
        }
    }
}

@get:StringRes
private val PlanBadge.words: Int
    get() = when (this) {
        PlanBadge.BALLOON_PICK -> R.string.badge_balloon
        PlanBadge.POPULAR -> R.string.badge_popular
        PlanBadge.BEST_VALUE -> R.string.badge_value
        PlanBadge.SPECIAL_OFFER -> R.string.badge_offer
    }

@Composable
private fun PlanCard(plan: Plan, modifier: Modifier, onClick: () -> Unit) {
    val f = fmt
    val c = Balloon.colors
    val pick = plan.badge == PlanBadge.BALLOON_PICK
    Panel(modifier.fillMaxWidth().travels("plan-${plan.id}"), onClick = onClick, label = stringResource(R.string.plan_details), glow = if (pick) c.primary else null, padding = PaddingValues(18.dp)) {
        if (plan.badge != null || plan.discountPercent > 0) Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            plan.badge?.let { Pill(stringResource(it.words), if (it == PlanBadge.SPECIAL_OFFER) c.gold else c.primary2, solid = pick, icon = if (pick) BalloonIcons.Balloon else null) }
            if (plan.discountPercent > 0) Pill(stringResource(R.string.plan_discount, f.percent(plan.discountPercent)), c.success)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(f.decimal(plan.traffic.gigabytes), style = Balloon.type.display)
                    Text(stringResource(Ui.string.unit_gb), Modifier.padding(bottom = 6.dp), style = Balloon.type.secondary, color = c.text2)
                }
                Text(f.plural(Ui.plurals.months, plan.months) + " · " + f.plural(Ui.plurals.devices, plan.devices), style = Balloon.type.secondary, color = c.text2)
            }
            Column(horizontalAlignment = Alignment.End) {
                plan.originalPrice?.takeIf { it > plan.price }?.let { was ->
                    val said = stringResource(R.string.plan_was, f.price(was))
                    Text(f.n(was.amount), Modifier.semantics { contentDescription = said }, style = Balloon.type.caption.copy(textDecoration = TextDecoration.LineThrough), color = c.text3)
                }
                Text(f.price(plan.price), style = Balloon.type.section.copy(fontWeight = FontWeight.Bold))
                Text(stringResource(R.string.plan_per_gb, f.price(plan.pricePerGb)), style = Balloon.type.caption, color = c.text2)
            }
        }
        if (pick) BalloonButton(stringResource(R.string.plan_buy), onClick, Modifier.fillMaxWidth().padding(top = 14.dp), compact = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanDetailsScreen(id: String, renew: String?, model: StoreViewModel = hiltViewModel()) {
    val nav = LocalNavigator.current
    val f = fmt
    val c = Balloon.colors
    val state by model.state.collectAsStateWithLifecycle()
    val countries by model.countries.collectAsStateWithLifecycle()
    val plan = state.load.valueOrNull?.firstOrNull { it.id == id }
    Page(
        stringResource(R.string.plan_details), nav::back, stringResource(Ui.string.back),
        bottom = { BalloonButton(stringResource(if (renew != null) R.string.plan_renew_go else R.string.plan_continue), { nav.go(Route.Checkout(planId = id, subscriptionId = renew)) }, Modifier.fillMaxWidth(), enabled = plan != null) },
    ) {
        if (plan == null) return@Page SkeletonList(3, 130.dp)
        GradientCard(Modifier.travels("plan-${plan.id}")) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(plan.tier.subscriptionWords), Modifier.weight(1f), style = Balloon.type.section, color = Color.White)
                    plan.badge?.let { LightPill(stringResource(it.words), Color(0xFF9CD2FF)) }
                }
                Text(f.size(plan.traffic), style = Balloon.type.display, color = Color.White)
                Text(f.plural(Ui.plurals.months, plan.months), style = Balloon.type.body, color = Color(0xFFC3D2F5))
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(f.price(plan.price), style = Balloon.type.subtitle, color = Color.White)
                    if (plan.discountPercent > 0) LightPill(stringResource(R.string.plan_discount, f.percent(plan.discountPercent)), Color(0xFF7CF2C6))
                }
            }
        }
        LineGroup {
            Line(stringResource(R.string.plan_traffic), icon = BalloonIcons.Gauge, value = f.size(plan.traffic)); Hairline()
            Line(stringResource(R.string.plan_period), icon = BalloonIcons.Calendar, value = f.plural(Ui.plurals.months, plan.months)); Hairline()
            Line(stringResource(R.string.plan_devices), icon = BalloonIcons.Phone, value = f.n(plan.devices)); Hairline()
            Line(stringResource(R.string.checkout_original), icon = BalloonIcons.Receipt, value = f.price(plan.price), detail = stringResource(R.string.plan_per_gb, f.price(plan.pricePerGb)))
        }
        SectionTitle(stringResource(R.string.plan_features))
        Panel(Modifier.fillMaxWidth(), spacing = 10.dp) {
            plan.features.forEach { feature ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(BalloonIcons.Check, null, Modifier.size(18.dp), tint = c.success)
                    Text(feature.here(), style = Balloon.type.body)
                }
            }
        }
        SectionTitle(stringResource(R.string.plan_countries))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            plan.countries.forEach { code ->
                Row(Modifier.clip(Dimens.chip).background(c.elevated).border(1.dp, c.border, Dimens.chip).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Flag(code, 20.dp)
                    Text(countries[code]?.name?.here() ?: code, style = Balloon.type.secondary)
                }
            }
        }
        if (plan.coins > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            CoinPicture(32.dp)
            Text(stringResource(R.string.plan_coins, f.n(plan.coins)), style = Balloon.type.secondary, color = c.gold)
        }
        DemoTag(text = stringResource(R.string.store_prices))
    }
}
