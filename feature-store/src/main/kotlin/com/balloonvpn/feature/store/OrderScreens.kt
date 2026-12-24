package com.balloonvpn.feature.store

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.Burst
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Choice
import com.balloonvpn.core.designsystem.component.GiftBox
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.SectionTitle
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.Spinner
import com.balloonvpn.core.designsystem.component.StatePanel
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.domain.DemoPayment
import com.balloonvpn.core.model.ActivationState
import com.balloonvpn.core.model.Order
import com.balloonvpn.core.model.OrderPurpose
import com.balloonvpn.core.model.PaymentState
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalConnector
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.color
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.icon
import com.balloonvpn.core.ui.words
import kotlinx.coroutines.delay
import com.balloonvpn.core.ui.R as Ui

/** Stands in for the bank. It exists only in the demo, asks for nothing and says so. */
@Composable
fun GatewayScreen(orderId: String, model: OrderViewModel = hiltViewModel()) {
    val nav = LocalNavigator.current
    val f = fmt
    LaunchedEffect(orderId) { model.open(orderId) }
    val order by model.order.collectAsStateWithLifecycle()
    val end: (DemoPayment) -> Unit = { model.answer(it); nav.replace(Route.OrderResult(orderId)) }
    BackHandler { end(DemoPayment.CANCELLED) }
    Page(stringResource(R.string.gateway_title), { end(DemoPayment.CANCELLED) }, stringResource(Ui.string.back), glow = Balloon.colors.gold) {
        Note(stringResource(R.string.gateway_note), color = Balloon.colors.gold)
        LineGroup {
            Line(stringResource(R.string.gateway_order), trailing = { Text(orderId, style = Balloon.type.tech) })
            Hairline()
            Line(stringResource(R.string.gateway_amount), value = order?.let { f.price(it.quote.payable) })
        }
        SectionTitle(stringResource(R.string.gateway_question))
        Choice(stringResource(R.string.gateway_success), false, { end(DemoPayment.SUCCEEDS) }, detail = stringResource(R.string.gateway_success_text), icon = BalloonIcons.Check)
        Choice(stringResource(R.string.gateway_slow), false, { end(DemoPayment.SLOW_ACTIVATION) }, detail = stringResource(R.string.gateway_slow_text), icon = BalloonIcons.Clock)
        Choice(stringResource(R.string.gateway_lost), false, { end(DemoPayment.CONNECTION_LOST) }, detail = stringResource(R.string.gateway_lost_text), icon = BalloonIcons.WifiOff)
        Choice(stringResource(R.string.gateway_fail), false, { end(DemoPayment.FAILS) }, detail = stringResource(R.string.gateway_fail_text), icon = BalloonIcons.Warning)
        BalloonButton(stringResource(R.string.gateway_cancel), { end(DemoPayment.CANCELLED) }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    }
}

/** Where an order stands. Payment and activation are two steps, and an unknown answer is never called a failure. */
@Composable
fun OrderResultScreen(orderId: String, model: OrderViewModel = hiltViewModel()) {
    val nav = LocalNavigator.current
    val connector = LocalConnector.current
    val haptics = Balloon.haptics
    val busy by model.busy.collectAsStateWithLifecycle()
    val order by model.order.collectAsStateWithLifecycle()
    LaunchedEffect(orderId) { model.open(orderId) }
    Listen(model)
    val o = order
    val leave = { nav.tab(MainTab.HOME) }
    val finished = o?.payment == PaymentState.SUCCESSFUL && o.activation == ActivationState.ACTIVE
    LaunchedEffect(finished) { if (finished) haptics.success() }
    BackHandler(onBack = leave)
    Page(stringResource(R.string.gateway_order), leave, stringResource(Ui.string.back)) {
        if (o == null) return@Page SkeletonList(3)
        val topUp = o.quote.purpose is OrderPurpose.WalletTopUp
        AnimatedContent(Triple(o.payment, o.activation, o.outcomeUnknown), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "order") { (payment, activation, unknown) ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                when (payment) {
                    PaymentState.SUCCESSFUL -> when (activation) {
                        ActivationState.ACTIVE -> Gift(
                            if (topUp) stringResource(R.string.result_topup) else stringResource(R.string.result_success),
                            if (topUp) stringResource(R.string.result_topup_text, fmt.price(o.quote.payable)) else stringResource(R.string.result_success_text),
                        ) {
                            if (topUp) BalloonButton(stringResource(R.string.result_wallet), { nav.replace(Route.Wallet) }, Modifier.fillMaxWidth())
                            else {
                                BalloonButton(stringResource(R.string.result_connect), { model.use(o); nav.tab(MainTab.HOME); connector.connect() }, Modifier.fillMaxWidth(), icon = BalloonIcons.Power)
                                BalloonButton(stringResource(R.string.result_service), { nav.replace(o.subscriptionId?.let { Route.SubscriptionDetails(it) } ?: Route.Subscriptions) }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
                            }
                        }
                        ActivationState.DELAYED -> StatePanel(
                            BuddyMood.WORKING, stringResource(R.string.result_activating), stringResource(R.string.result_delayed_text), action = stringResource(R.string.result_check), onAction = model::check,
                            second = stringResource(R.string.result_support), onSecond = { nav.go(Route.NewTicket("PAYMENT", o.id)) }, style = LocalBuddyStyle.current,
                        )
                        else -> StatePanel(BuddyMood.WORKING, stringResource(R.string.result_activating), stringResource(R.string.result_activating_text), style = LocalBuddyStyle.current)
                    }
                    PaymentState.PROCESSING -> if (unknown) StatePanel(
                        BuddyMood.SEARCHING, stringResource(R.string.result_unknown), stringResource(R.string.result_unknown_text), action = stringResource(R.string.result_check), onAction = model::check,
                        second = stringResource(R.string.result_support), onSecond = { nav.go(Route.NewTicket("PAYMENT", o.id)) }, style = LocalBuddyStyle.current,
                    ) else {
                        StatePanel(BuddyMood.SEARCHING, stringResource(R.string.result_working), stringResource(R.string.result_working_text), style = LocalBuddyStyle.current)
                        Spinner()
                    }
                    PaymentState.FAILED -> StatePanel(
                        BuddyMood.WORRIED, stringResource(R.string.result_failed), stringResource(R.string.result_failed_text), action = stringResource(R.string.result_again), onAction = { nav.replace(again(o.quote.purpose)) },
                        second = stringResource(R.string.result_support), onSecond = { nav.go(Route.NewTicket("PAYMENT", o.id)) }, style = LocalBuddyStyle.current,
                    )
                    PaymentState.CANCELLED -> StatePanel(
                        BuddyMood.CURIOUS, stringResource(R.string.result_cancelled), stringResource(R.string.result_cancelled_text), action = stringResource(R.string.result_again), onAction = { nav.replace(again(o.quote.purpose)) },
                        second = stringResource(R.string.result_home), onSecond = leave, style = LocalBuddyStyle.current,
                    )
                    PaymentState.PENDING -> StatePanel(
                        BuddyMood.HOLDING_CARD, stringResource(R.string.result_pending), stringResource(R.string.result_pending_text), action = stringResource(R.string.result_pay), onAction = { nav.replace(Route.Gateway(o.id)) },
                        second = stringResource(R.string.gateway_cancel), onSecond = model::cancel, style = LocalBuddyStyle.current,
                    )
                    PaymentState.REFUNDED -> StatePanel(BuddyMood.HOLDING_CARD, stringResource(R.string.result_refunded), stringResource(R.string.result_refunded_text), action = stringResource(R.string.result_wallet), onAction = { nav.replace(Route.Wallet) }, style = LocalBuddyStyle.current)
                }
            }
        }
        if (busy == "check") Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Spinner() }
        Steps(o, topUp)
        DemoTag(text = stringResource(Ui.string.demo_simulated))
    }
}

private fun again(purpose: OrderPurpose) = when (purpose) {
    is OrderPurpose.NewService -> Route.Checkout(planId = purpose.planId)
    is OrderPurpose.Renewal -> Route.Checkout(planId = purpose.planId, subscriptionId = purpose.subscriptionId)
    is OrderPurpose.ExtraTraffic -> Route.Checkout(subscriptionId = purpose.subscriptionId, bytes = purpose.traffic.value)
    is OrderPurpose.WalletTopUp -> Route.Checkout(topUp = purpose.amount.amount)
}

/** Buddy opens his present. */
@Composable
private fun Gift(title: String, text: String, buttons: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(350); open = true }
    Box(contentAlignment = Alignment.Center) {
        Box(Modifier.size(300.dp, 250.dp)) {
            Buddy(BuddyMood.CHEERING, Modifier.align(Alignment.TopCenter).size(230.dp), LocalBuddyStyle.current)
            GiftBox(open, Modifier.align(Alignment.BottomCenter).size(112.dp))
        }
        Burst(if (open) 1 else 0, Modifier.size(340.dp, 280.dp))
    }
    Text(title, Modifier.semantics { heading() }, style = Balloon.type.title, textAlign = TextAlign.Center)
    Text(text, Modifier.padding(top = 6.dp, bottom = 18.dp), style = Balloon.type.secondary, color = Balloon.colors.text2, textAlign = TextAlign.Center)
    buttons()
}

@Composable
private fun Steps(order: Order, topUp: Boolean) {
    val f = fmt
    LineGroup {
        Line(stringResource(R.string.order_id), trailing = { Text(order.id, style = Balloon.type.tech) })
        Hairline()
        Line(stringResource(R.string.gateway_amount), value = f.price(order.quote.payable))
        Hairline()
        Line(stringResource(R.string.step_payment), icon = order.method.icon, detail = stringResource(order.method.words), trailing = { Pill(stringResource(if (order.outcomeUnknown) Ui.string.reach_unknown else order.payment.words), order.payment.color) })
        if (!topUp) {
            Hairline()
            Line(
                stringResource(R.string.step_activation), icon = BalloonIcons.Bolt,
                trailing = {
                    when (order.activation) {
                        ActivationState.WAITING -> Pill(stringResource(R.string.step_wait), Balloon.colors.text2)
                        ActivationState.ACTIVATING -> Pill(stringResource(R.string.step_activating), Balloon.colors.gold)
                        ActivationState.DELAYED -> Pill(stringResource(R.string.step_delayed), Balloon.colors.gold)
                        ActivationState.ACTIVE -> Pill(stringResource(R.string.step_active), Balloon.colors.success)
                    }
                },
            )
        }
    }
}

@Composable
fun OrdersScreen(model: StoreViewModel = hiltViewModel()) {
    val nav = LocalNavigator.current
    val f = fmt
    val orders by model.orders.collectAsStateWithLifecycle()
    Page(stringResource(R.string.orders_title), nav::back, stringResource(Ui.string.back), scrolls = false) {
        val list = orders ?: return@Page SkeletonList(4)
        if (list.isEmpty()) return@Page StatePanel(
            BuddyMood.HOLDING_CARD, stringResource(R.string.orders_empty), stringResource(R.string.orders_empty_text), action = stringResource(R.string.orders_see_plans), onAction = { nav.tab(MainTab.STORE) },
            style = LocalBuddyStyle.current,
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.id }) { o ->
                Panel(Modifier.fillMaxWidth(), onClick = { nav.go(Route.OrderResult(o.id)) }, padding = PaddingValues(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBubble(if (o.quote.purpose is OrderPurpose.WalletTopUp) BalloonIcons.Wallet else BalloonIcons.Receipt, o.payment.color, 42.dp)
                        Column(Modifier.weight(1f)) {
                            Text(listOfNotNull(stringResource(o.quote.purpose.words), o.quote.traffic?.let { f.size(it) }).joinToString(" · "), style = Balloon.type.body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(f.dateTime(o.createdAt), style = Balloon.type.caption, color = Balloon.colors.text2)
                            Text(o.id, style = Balloon.type.tech.copy(fontSize = 12.sp), color = Balloon.colors.text3)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(f.price(o.quote.payable), style = Balloon.type.secondary.copy(fontWeight = FontWeight.Bold))
                            Pill(stringResource(o.payment.words), o.payment.color)
                        }
                    }
                }
            }
        }
    }
}
