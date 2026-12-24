package com.balloonvpn.data.demo

import com.balloonvpn.core.domain.DemoPayment
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.Outcome
import com.balloonvpn.core.domain.StoreRepository
import com.balloonvpn.core.domain.WalletRepository
import com.balloonvpn.core.domain.map
import com.balloonvpn.core.domain.ok
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.ActivationState
import com.balloonvpn.core.model.Bytes
import com.balloonvpn.core.model.CheckoutOptions
import com.balloonvpn.core.model.CoinEntry
import com.balloonvpn.core.model.DAY
import com.balloonvpn.core.model.LocalText
import com.balloonvpn.core.model.Notice
import com.balloonvpn.core.model.NoticeKind
import com.balloonvpn.core.model.Order
import com.balloonvpn.core.model.OrderPurpose
import com.balloonvpn.core.model.PaymentMethod
import com.balloonvpn.core.model.PaymentState
import com.balloonvpn.core.model.Plan
import com.balloonvpn.core.model.Quote
import com.balloonvpn.core.model.Subscription
import com.balloonvpn.core.model.SubscriptionState
import com.balloonvpn.core.model.Tier
import com.balloonvpn.core.model.Toman
import com.balloonvpn.core.model.TransactionType
import com.balloonvpn.core.model.Wallet
import com.balloonvpn.core.model.WalletTransaction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Plays the shop, the bank and the activation. No money moves. */
class DemoShop(private val store: DemoStore) : StoreRepository {
    private val catalog get() = store.content.catalog

    override val plans: StateFlow<Load<List<Plan>>> = combine(store.loaded, store.scenario) { loaded, demo ->
        when {
            !loaded -> Load.Loading
            demo.backendDown -> Load.Failed(Failure.SERVER)
            else -> Load.Ready(catalog.plans, stale = demo.offline)
        }
    }.stateIn(store.scope, SharingStarted.Eagerly, Load.Loading)

    override val methods = MutableStateFlow(listOf(PaymentMethod.GATEWAY, PaymentMethod.CARD_TRANSFER))
    override val orders: Flow<List<Order>> = store.state.map { s -> s.orders.sortedByDescending { it.createdAt } }
    override fun order(id: String): Flow<Order?> = store.state.map { s -> s.orders.firstOrNull { it.id == id } }
    override suspend fun refresh() = store.request { ok() }

    override suspend fun quote(purpose: OrderPurpose, options: CheckoutOptions): Outcome<Quote> =
        store.request(if (options.coupon == null) 200 else 450) { price(purpose, options) }

    private fun price(purpose: OrderPurpose, options: CheckoutOptions): Outcome<Quote> {
        val s = store.state.value
        val plan = when (purpose) {
            is OrderPurpose.NewService -> catalog.plans.first { it.id == purpose.planId }
            is OrderPurpose.Renewal -> catalog.plans.first { it.id == purpose.planId }
            else -> null
        }
        val price = when (purpose) {
            is OrderPurpose.ExtraTraffic -> Toman((purpose.traffic.gigabytes * catalog.extraTrafficPerGb).toLong())
            is OrderPurpose.WalletTopUp -> purpose.amount
            else -> plan!!.price
        }
        val original = plan?.originalPrice ?: price
        val code = options.coupon?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val percent = when {
            code == null -> 0
            code in s.usedCoupons -> return Outcome.Fail(Failure.USED_CODE)
            code == "CLUB10" && s.clubCoupon -> 10
            else -> catalog.coupons[code] ?: return Outcome.Fail(Failure.INVALID_CODE)
        }
        var rest = price
        val couponOff = Toman(rest.amount * percent / 100)
        rest -= couponOff
        val topUp = purpose is OrderPurpose.WalletTopUp
        val coins = if (!options.useCoins || topUp) 0 else minOf(s.coins.toLong(), (rest.amount * catalog.maxCoinShare / catalog.coinValue).toLong()).toInt()
        val coinOff = Toman(coins * catalog.coinValue)
        rest -= coinOff
        val fromWallet = if (!options.useWallet || topUp) Toman(0) else minOf(s.balance, rest)
        rest -= fromWallet
        return Outcome.Ok(
            Quote(
                purpose = purpose, traffic = plan?.traffic ?: (purpose as? OrderPurpose.ExtraTraffic)?.traffic, months = plan?.months, tier = plan?.tier,
                original = original, discount = original - price, couponCode = code, couponDiscount = couponOff, coinsUsed = coins, coinDiscount = coinOff,
                walletUsed = fromWallet, payable = rest, coinsEarned = plan?.coins ?: 0,
            ),
        )
    }

    override suspend fun placeOrder(purpose: OrderPurpose, options: CheckoutOptions, requestKey: String): Outcome<Order> = store.request {
        val s = store.state.value
        s.orderKeys[requestKey]?.let { id -> return@request Outcome.Ok(s.orders.first { it.id == id }) }
        if (s.session?.access != AccessLevel.FULL) return@request Outcome.Fail(Failure.SIGN_IN_REQUIRED)
        price(purpose, options).map { quote ->
            val now = store.clock.now()
            val order = Order(
                id = store.newId("ORD"), quote = quote, method = if (quote.payable.amount == 0L) PaymentMethod.WALLET else options.method,
                payment = PaymentState.PENDING, activation = ActivationState.WAITING, createdAt = now, updatedAt = now,
            )
            store.update { it.copy(orders = it.orders + order, orderKeys = it.orderKeys + (requestKey to order.id)) }
            if (quote.payable.amount == 0L) answer(order.id, DemoPayment.SUCCEEDS)
            order
        }
    }

    override suspend fun cancelOrder(id: String): Outcome<Unit> {
        change(id) { if (it.payment == PaymentState.PENDING) it.copy(payment = PaymentState.CANCELLED) else it }
        return ok()
    }

    override suspend fun refreshOrder(id: String): Outcome<Order> = store.request(700) {
        val order = store.state.value.orders.first { it.id == id }
        when {
            order.outcomeUnknown -> settle(id)
            order.payment == PaymentState.SUCCESSFUL && order.activation == ActivationState.DELAYED -> activate(id)
        }
        Outcome.Ok(store.state.value.orders.first { it.id == id })
    }

    fun answer(orderId: String, answer: DemoPayment) {
        store.scope.launch {
            val order = store.state.value.orders.firstOrNull { it.id == orderId } ?: return@launch
            if (order.payment != PaymentState.PENDING) return@launch // the bank called twice
            when (answer) {
                DemoPayment.CANCELLED -> change(orderId) { it.copy(payment = PaymentState.CANCELLED) }
                DemoPayment.FAILS -> {
                    change(orderId) { it.copy(payment = PaymentState.PROCESSING) }
                    delay(900)
                    change(orderId) { it.copy(payment = PaymentState.FAILED) }
                }
                DemoPayment.CONNECTION_LOST -> change(orderId) { it.copy(payment = PaymentState.PROCESSING, outcomeUnknown = true) }
                DemoPayment.SLOW_ACTIVATION, DemoPayment.SUCCEEDS -> {
                    change(orderId) { it.copy(payment = PaymentState.PROCESSING) }
                    delay(900)
                    settle(orderId, slow = answer == DemoPayment.SLOW_ACTIVATION)
                }
            }
        }
    }

    private suspend fun settle(id: String, slow: Boolean = false) {
        change(id) { it.copy(payment = PaymentState.SUCCESSFUL, outcomeUnknown = false, activation = ActivationState.ACTIVATING) }
        if (slow) return change(id) { it.copy(activation = ActivationState.DELAYED) }
        delay(800)
        activate(id)
    }

    /** Hands over what was bought. An order that is already active is left alone. */
    private fun activate(id: String) = store.update { s ->
        val order = s.orders.firstOrNull { it.id == id } ?: return@update s
        if (order.activation == ActivationState.ACTIVE || order.payment != PaymentState.SUCCESSFUL) return@update s
        val now = store.clock.now()
        val q = order.quote
        val fa = s.settings.language.tag == "fa"
        var subs = s.subscriptions
        var active = s.activeSubscription
        var subId: String? = null
        when (val p = q.purpose) {
            is OrderPurpose.NewService -> {
                subId = "sub-${id.takeLast(4)}"
                subs = subs + Subscription(
                    id = subId, name = if (fa) "سرویس جدید" else "New service", tier = q.tier ?: Tier.VIP, total = q.traffic!!, used = Bytes(0),
                    startsAt = now, expiresAt = now + q.months!! * 30 * DAY, state = SubscriptionState.ACTIVE,
                    deviceLimit = catalog.plans.first { it.id == p.planId }.devices, link = DemoContent.link(subId, 1),
                )
                if (subs.firstOrNull { it.id == active }?.usable != true) active = subId
            }
            is OrderPurpose.Renewal -> {
                subId = p.subscriptionId
                subs = subs.map {
                    if (it.id != subId) return@map it
                    // unused traffic and days are kept when the subscription still works
                    val keep = it.usable
                    it.copy(
                        total = if (keep) it.total + q.traffic!! else q.traffic!!, used = if (keep) it.used else Bytes(0), startsAt = if (keep) it.startsAt else now,
                        expiresAt = (if (keep) it.expiresAt else now) + q.months!! * 30 * DAY, state = SubscriptionState.ACTIVE, trial = false,
                    )
                }
            }
            is OrderPurpose.ExtraTraffic -> {
                subId = p.subscriptionId
                subs = subs.map { if (it.id == subId) it.copy(total = it.total + p.traffic, state = if (it.expiresAt > now) SubscriptionState.ACTIVE else it.state) else it }
            }
            is OrderPurpose.WalletTopUp -> Unit
        }
        var balance = s.balance
        val tx = mutableListOf<WalletTransaction>()
        fun entry(type: TransactionType, amount: Toman, note: LocalText) {
            balance += amount
            tx.add(0, WalletTransaction("TX-${id.takeLast(4)}${tx.size}", type, amount, balance, now, note, id))
        }
        if (q.purpose is OrderPurpose.WalletTopUp) entry(TransactionType.DEPOSIT, q.payable, LocalText("افزایش اعتبار", "Added credit"))
        if (q.walletUsed.amount > 0) {
            entry(if (q.purpose is OrderPurpose.Renewal) TransactionType.RENEWAL else TransactionType.PURCHASE, Toman(-q.walletUsed.amount), LocalText("پرداخت سفارش $id", "Paid for order $id"))
        }
        val coinLog = buildList {
            if (q.coinsUsed > 0) add(CoinEntry("$id-u", LocalText("تخفیف خرید", "Order discount"), -q.coinsUsed, now))
            if (q.coinsEarned > 0) add(CoinEntry("$id-e", LocalText("سکه‌ی خرید", "Coins for your order"), q.coinsEarned, now))
        }
        val done = q.purpose !is OrderPurpose.WalletTopUp
        s.copy(
            subscriptions = subs, activeSubscription = active ?: subId, balance = balance, transactions = tx + s.transactions,
            coins = s.coins - q.coinsUsed + q.coinsEarned, points = s.points + q.coinsEarned, coinHistory = coinLog + s.coinHistory,
            usedCoupons = q.couponCode?.let { s.usedCoupons + it } ?: s.usedCoupons, clubCoupon = s.clubCoupon && q.couponCode != "CLUB10",
            orders = s.orders.map { if (it.id == id) it.copy(activation = ActivationState.ACTIVE, subscriptionId = subId, updatedAt = now) else it },
            missions = s.missions.map { if (it.id == (if (q.purpose is OrderPurpose.Renewal) "renew" else "first-buy") && done) it.copy(progress = 1) else it },
            notices = if (!done) s.notices else listOf(
                Notice("n-$id", NoticeKind.PAYMENT, LocalText("خریدت انجام شد", "Order complete"), LocalText("سفارش $id فعال شد", "Order $id is active"), now),
            ) + s.notices,
        )
    }

    private fun change(id: String, edit: (Order) -> Order) = store.update { s ->
        s.copy(orders = s.orders.map { if (it.id == id) edit(it).copy(updatedAt = store.clock.now()) else it })
    }
}

class DemoWallet(private val store: DemoStore) : WalletRepository {
    override val wallet: StateFlow<Load<Wallet>> = combine(store.loaded, store.state) { loaded, s ->
        if (loaded) Load.Ready(Wallet(s.balance, s.transactions)) else Load.Loading
    }.stateIn(store.scope, SharingStarted.Eagerly, Load.Loading)

    override suspend fun redeemGift(code: String): Outcome<Toman> = store.request {
        val clean = code.trim().uppercase()
        val amount = store.content.catalog.giftCodes[clean] ?: return@request Outcome.Fail(Failure.INVALID_CODE)
        if (clean in store.state.value.usedGifts) return@request Outcome.Fail(Failure.USED_CODE)
        val now = store.clock.now()
        store.update {
            val balance = it.balance + Toman(amount)
            it.copy(
                balance = balance, usedGifts = it.usedGifts + clean,
                transactions = listOf(WalletTransaction("TX-G${it.usedGifts.size}", TransactionType.GIFT, Toman(amount), balance, now, LocalText("کد هدیه $clean", "Gift code $clean"))) + it.transactions,
            )
        }
        Outcome.Ok(Toman(amount))
    }
}
