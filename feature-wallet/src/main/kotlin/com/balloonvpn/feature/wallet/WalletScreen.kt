package com.balloonvpn.feature.wallet

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.ChipRow
import com.balloonvpn.core.designsystem.component.Choice
import com.balloonvpn.core.designsystem.component.Field
import com.balloonvpn.core.designsystem.component.GiftBox
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.SectionTitle
import com.balloonvpn.core.designsystem.component.SheetFor
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.StatePanel
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.component.Wordmark
import com.balloonvpn.core.designsystem.component.latinDigits
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.WalletRepository
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.Toman
import com.balloonvpn.core.model.TransactionType
import com.balloonvpn.core.model.Wallet
import com.balloonvpn.core.model.WalletTransaction
import com.balloonvpn.core.ui.ActionModel
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.GradientCard
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalDemo
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.icon
import com.balloonvpn.core.ui.words
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import com.balloonvpn.core.ui.R as Ui

@HiltViewModel
class WalletViewModel @Inject constructor(private val repository: WalletRepository, session: SessionRepository) : ActionModel<Toman>() {
    val wallet: StateFlow<Load<Wallet>> = repository.wallet
    val signedIn: StateFlow<Boolean> = session.session.map { it.valueOrNull?.access == AccessLevel.FULL }.held(true)
    private val wrong = MutableStateFlow<Failure?>(null)
    val giftProblem: StateFlow<Failure?> = wrong

    fun gift(code: String) = act("gift", { repository.redeemGift(code) }, { wrong.value = it; true }) { wrong.value = null; send(it) }
    fun clear() { wrong.value = null }
}

private enum class Ask { TOP_UP, GIFT }

@Composable
fun WalletScreen(model: WalletViewModel = hiltViewModel()) {
    val load by model.wallet.collectAsStateWithLifecycle()
    val signedIn by model.signedIn.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val problem by model.giftProblem.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val haptics = Balloon.haptics
    val f = fmt
    val c = Balloon.colors
    var ask by rememberSaveable { mutableStateOf<Ask?>(null) }
    var side by rememberSaveable { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<WalletTransaction?>(null) }
    Listen(model) { ask = null; haptics.success(); overlay.show(f.resources.getString(R.string.gift_done, f.price(it)), ToastKind.COIN) }
    Page(stringResource(R.string.wallet_title), nav::back, stringResource(Ui.string.back)) {
        if (!signedIn) return@Page StatePanel(
            BuddyMood.HOLDING_CARD, stringResource(R.string.wallet_sign_in), stringResource(R.string.wallet_sign_in_text), action = stringResource(R.string.wallet_sign_in_go), onAction = { nav.go(Route.Login()) },
            style = LocalBuddyStyle.current,
        )
        val wallet = load.valueOrNull ?: return@Page SkeletonList(3, 130.dp)
        val shown by animateFloatAsState(wallet.balance.amount.toFloat(), Balloon.motion.slow(700), label = "balance")
        GradientCard {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Wordmark(size = 17.sp, mark = true, color = Color.White, accent = Color(0xFF8FC4FF))
                    Spacer(Modifier.weight(1f))
                    DemoTag(color = Color(0xFFFFD36A))
                }
                Text(stringResource(R.string.wallet_balance), Modifier.padding(top = 26.dp), style = Balloon.type.secondary, color = Color(0xFFC3D2F5))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(f.n(if (shown == wallet.balance.amount.toFloat()) wallet.balance.amount else shown.toLong()), style = Balloon.type.display, color = Color.White)
                    Text(stringResource(Ui.string.unit_toman), Modifier.padding(bottom = 6.dp), style = Balloon.type.body, color = Color(0xFFC3D2F5))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BalloonButton(stringResource(R.string.wallet_top_up), { ask = Ask.TOP_UP }, Modifier.weight(1f), icon = BalloonIcons.Plus, compact = true)
            BalloonButton(stringResource(R.string.wallet_gift), { ask = Ask.GIFT }, Modifier.weight(1f), icon = BalloonIcons.Gift, kind = ButtonKind.SOFT, compact = true)
        }
        Text(stringResource(R.string.wallet_use), style = Balloon.type.caption, color = c.text2)
        SectionTitle(stringResource(R.string.wallet_history))
        if (wallet.transactions.isEmpty()) return@Page StatePanel(BuddyMood.CURIOUS, stringResource(R.string.wallet_empty), stringResource(R.string.wallet_empty_text), style = LocalBuddyStyle.current, buddySize = 150.dp)
        ChipRow(listOf(Triple(0, stringResource(Ui.string.all), null), Triple(1, stringResource(R.string.filter_in), BalloonIcons.ArrowDown), Triple(2, stringResource(R.string.filter_out), BalloonIcons.ArrowUp)), side, { side = it })
        LineGroup(Modifier.animateContentSize()) {
            wallet.transactions.filter { side == 0 || (side == 1) == (it.amount.amount > 0) }.forEachIndexed { i, t ->
                if (i > 0) Hairline()
                val income = t.amount.amount > 0
                Line(
                    stringResource(t.type.words), icon = t.type.icon, detail = f.dateTime(t.at), onClick = { open = t }, arrow = false,
                    trailing = { Text((if (income) "+ " else "− ") + f.price(Toman(kotlin.math.abs(t.amount.amount))), style = Balloon.type.secondary.copy(fontWeight = FontWeight.Bold), color = if (income) c.success else c.text) },
                )
            }
        }
    }
    BalloonSheet(ask == Ask.TOP_UP, { ask = null }, stringResource(R.string.topup_title)) { TopUp { ask = null; nav.go(Route.Checkout(topUp = it)) } }
    BalloonSheet(ask == Ask.GIFT, { ask = null; model.clear() }, stringResource(R.string.gift_title)) {
        var code by rememberSaveable { mutableStateOf("") }
        GiftBox(false, Modifier.size(110.dp).align(Alignment.CenterHorizontally))
        Field(code, { code = it; model.clear() }, stringResource(R.string.gift_label), icon = BalloonIcons.Gift, technical = true, error = problem?.let { stringResource(it.words) }, onIme = { model.gift(code) })
        if (LocalDemo.current.enabled) Text(stringResource(R.string.gift_demo), style = Balloon.type.caption, color = c.gold)
        BalloonButton(stringResource(R.string.gift_apply), { model.gift(code) }, Modifier.fillMaxWidth(), enabled = code.isNotBlank(), loading = busy == "gift")
    }
    SheetFor(open, { open = null }, { stringResource(it.type.words) }) { t ->
        LineGroup {
            Line(stringResource(R.string.tx_amount), value = f.price(t.amount)); Hairline()
            Line(stringResource(R.string.tx_after), value = f.price(t.balanceAfter)); Hairline()
            Line(stringResource(R.string.tx_date), value = f.dateTime(t.at)); Hairline()
            Line(t.note.here()); Hairline()
            Line(stringResource(R.string.tx_id), trailing = { Text(t.id, style = Balloon.type.tech) })
        }
        t.orderId?.let { order -> BalloonButton(stringResource(R.string.tx_order_open), { open = null; nav.go(Route.OrderResult(order)) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, compact = true) }
    }
}

private const val LEAST = 10_000L
private const val MOST = 50_000_000L

@Composable
private fun TopUp(onContinue: (Long) -> Unit) {
    val f = fmt
    var amount by rememberSaveable { mutableLongStateOf(200_000L) }
    var typed by rememberSaveable { mutableStateOf("") }
    listOf(listOf(50_000L, 100_000L), listOf(200_000L, 500_000L)).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { Choice(f.price(Toman(it)), typed.isEmpty() && amount == it, { amount = it; typed = "" }, Modifier.weight(1f)) } }
    }
    Field(typed, { t -> typed = t.latinDigits().filter(Char::isDigit).take(9); typed.toLongOrNull()?.let { amount = it } }, stringResource(R.string.topup_other), icon = BalloonIcons.Edit, technical = true, keyboard = KeyboardType.Number)
    val good = amount in LEAST..MOST
    Text(stringResource(R.string.topup_limits, f.price(Toman(LEAST)), f.price(Toman(MOST))), style = Balloon.type.caption, color = if (good) Balloon.colors.text2 else Balloon.colors.error)
    BalloonButton(stringResource(R.string.topup_continue) + " · " + f.price(Toman(amount)), { onContinue(amount) }, Modifier.fillMaxWidth(), enabled = good)
}

@get:StringRes
private val TransactionType.words: Int
    get() = when (this) {
        TransactionType.DEPOSIT -> R.string.tx_deposit
        TransactionType.PURCHASE -> R.string.tx_purchase
        TransactionType.RENEWAL -> R.string.tx_renewal
        TransactionType.REFUND -> R.string.tx_refund
        TransactionType.REWARD -> R.string.tx_reward
        TransactionType.GIFT -> R.string.tx_gift
        TransactionType.ADJUSTMENT -> R.string.tx_adjustment
    }

private val TransactionType.icon: ImageVector
    get() = when (this) {
        TransactionType.DEPOSIT -> BalloonIcons.ArrowDown
        TransactionType.PURCHASE -> BalloonIcons.Bag
        TransactionType.RENEWAL -> BalloonIcons.Refresh
        TransactionType.REFUND -> BalloonIcons.Receipt
        TransactionType.REWARD -> BalloonIcons.Trophy
        TransactionType.GIFT -> BalloonIcons.Gift
        TransactionType.ADJUSTMENT -> BalloonIcons.Sliders
    }
