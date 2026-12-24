package com.balloonvpn.feature.store

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSwitch
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Choice
import com.balloonvpn.core.designsystem.component.CoinPicture
import com.balloonvpn.core.designsystem.component.Field
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.RollingText
import com.balloonvpn.core.designsystem.component.SectionTitle
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.model.OrderPurpose
import com.balloonvpn.core.model.Quote
import com.balloonvpn.core.model.Toman
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalDemo
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.RetryPanel
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.icon
import com.balloonvpn.core.ui.subscriptionWords
import com.balloonvpn.core.ui.words
import com.balloonvpn.core.ui.R as Ui

@Composable
fun CheckoutScreen(route: Route.Checkout, model: CheckoutViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val signedIn by model.signedIn.collectAsStateWithLifecycle()
    val methods by model.methods.collectAsStateWithLifecycle()
    val balance by model.balance.collectAsStateWithLifecycle()
    val coins by model.coins.collectAsStateWithLifecycle()
    val subs by model.subscriptions.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val demo = LocalDemo.current
    val f = fmt
    val c = Balloon.colors
    LaunchedEffect(route) { model.open(route.purpose) }
    Listen(model) { event ->
        val id = state.orderId
        when (event) {
            CheckoutEvent.TO_BANK -> if (id != null) nav.replace(if (demo.enabled) Route.Gateway(id) else Route.OrderResult(id))
            CheckoutEvent.TO_RESULT -> if (id != null) nav.replace(Route.OrderResult(id))
            CheckoutEvent.COUPON_APPLIED -> overlay.show(f.resources.getString(R.string.checkout_applied, model.state.value.options.coupon.orEmpty().uppercase()), ToastKind.GOOD)
        }
    }
    val quote = state.quote
    val topUp = route.topUp != null
    Page(
        stringResource(R.string.checkout_title), nav::back, stringResource(Ui.string.back),
        bottom = {
            if (!signedIn) BalloonButton(stringResource(R.string.checkout_sign_in_go), { nav.go(Route.Login()) }, Modifier.fillMaxWidth())
            else BalloonButton(
                if (quote == null) stringResource(R.string.checkout_title) else if (quote.payable.amount == 0L) stringResource(R.string.checkout_pay_wallet) else stringResource(R.string.checkout_pay, f.price(quote.payable)),
                model::pay, Modifier.fillMaxWidth(), enabled = quote != null && state.problem == null, loading = busy == "pay",
            )
        },
    ) {
        state.problem?.let { return@Page RetryPanel(stringResource(it.words), model::retry) }
        if (quote == null) return@Page SkeletonList(3, 130.dp)
        SectionTitle(stringResource(R.string.checkout_summary))
        Panel(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBubble(if (topUp) BalloonIcons.Wallet else BalloonIcons.Balloon, size = 46.dp)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(quote.purpose.words), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold))
                    val about = listOfNotNull(quote.tier?.let { stringResource(it.subscriptionWords) }, quote.traffic?.let { f.size(it) }, quote.months?.let { f.plural(Ui.plurals.months, it) }).joinToString(" · ")
                    if (about.isNotEmpty()) Text(about, style = Balloon.type.secondary, color = c.text2)
                    subs.firstOrNull { it.id == route.subscriptionId }?.let { Text(stringResource(R.string.checkout_service) + ": " + it.name, style = Balloon.type.caption, color = c.text2) }
                }
            }
        }
        if (!signedIn) Note(stringResource(R.string.checkout_sign_in_text), icon = BalloonIcons.Lock)
        if (!topUp) {
            CouponRow(state, quote, model)
            LineGroup {
                Line(
                    stringResource(R.string.checkout_wallet), icon = BalloonIcons.Wallet, detail = stringResource(R.string.checkout_wallet_text, f.price(balance)), enabled = balance.amount > 0,
                    trailing = { BalloonSwitch(state.options.useWallet, if (balance.amount > 0) model::wallet else null, label = stringResource(R.string.checkout_wallet)) },
                )
                Hairline()
                Line(
                    stringResource(R.string.checkout_coins), icon = BalloonIcons.Coin, detail = stringResource(R.string.checkout_coins_text, f.plural(Ui.plurals.coins, coins)), enabled = coins > 0,
                    trailing = { BalloonSwitch(state.options.useCoins, if (coins > 0) model::coins else null, label = stringResource(R.string.checkout_coins)) },
                )
            }
        }
        AnimatedVisibility(quote.payable.amount > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle(stringResource(R.string.checkout_method))
                methods.forEach { Choice(stringResource(it.words), state.options.method == it, { model.method(it) }, icon = it.icon) }
            }
        }
        Panel(Modifier.fillMaxWidth(), spacing = 10.dp) {
            Amount(R.string.checkout_original, f.price(quote.original))
            Off(R.string.checkout_discount, quote.discount)
            Off(R.string.checkout_coupon_off, quote.couponDiscount)
            Off(R.string.checkout_coins_off, quote.coinDiscount)
            Off(R.string.checkout_wallet_off, quote.walletUsed)
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.checkout_total), Modifier.weight(1f), style = Balloon.type.section)
                RollingText(f.price(quote.payable), Balloon.type.subtitle.copy(fontWeight = FontWeight.Bold))
            }
        }
        if (quote.coinsEarned > 0) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CoinPicture(24.dp)
            Text(stringResource(R.string.plan_coins, f.n(quote.coinsEarned)), style = Balloon.type.secondary, color = c.gold)
        }
        Note(stringResource(R.string.checkout_safe), icon = BalloonIcons.ShieldCheck)
        DemoTag(text = stringResource(Ui.string.demo_simulated))
    }
}

@get:StringRes
internal val OrderPurpose.words: Int
    get() = when (this) {
        is OrderPurpose.NewService -> R.string.checkout_new
        is OrderPurpose.Renewal -> R.string.checkout_renewal
        is OrderPurpose.ExtraTraffic -> R.string.checkout_extra
        is OrderPurpose.WalletTopUp -> R.string.checkout_topup
    }

@Composable
private fun CouponRow(state: CheckoutState, quote: Quote, model: CheckoutViewModel) {
    var code by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val apply = { focus.clearFocus(); model.coupon(code) }
    val used = quote.couponCode
    if (used != null) Note(stringResource(R.string.checkout_applied, used), icon = BalloonIcons.Ticket, color = Balloon.colors.success, action = stringResource(R.string.checkout_remove), onAction = { code = ""; model.removeCoupon() })
    else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Field(
            code, { code = it; model.clearCouponProblem() }, stringResource(R.string.checkout_coupon), hint = stringResource(R.string.checkout_coupon_hint), icon = BalloonIcons.Ticket, technical = true,
            error = state.couponProblem?.let { stringResource(it.words) }, onIme = apply,
            trailing = { BalloonButton(stringResource(R.string.checkout_apply), apply, kind = ButtonKind.QUIET, compact = true, enabled = code.isNotBlank()) },
        )
        if (LocalDemo.current.enabled) Text(stringResource(R.string.checkout_coupon_demo), style = Balloon.type.caption, color = Balloon.colors.gold)
    }
}

@Composable
private fun Amount(name: Int, value: String, color: Color = Balloon.colors.text) = Row {
    Text(stringResource(name), Modifier.weight(1f), style = Balloon.type.secondary, color = Balloon.colors.text2)
    Text(value, style = Balloon.type.secondary, color = color)
}

@Composable
private fun Off(name: Int, amount: Toman) = AnimatedVisibility(amount.amount > 0) { Amount(name, "− " + fmt.price(amount), Balloon.colors.success) }
