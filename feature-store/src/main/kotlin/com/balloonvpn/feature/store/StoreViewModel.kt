package com.balloonvpn.feature.store

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.balloonvpn.core.domain.ClubRepository
import com.balloonvpn.core.domain.DemoControls
import com.balloonvpn.core.domain.DemoPayment
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.Outcome
import com.balloonvpn.core.domain.ServerRepository
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.StoreRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.WalletRepository
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.CheckoutOptions
import com.balloonvpn.core.model.Country
import com.balloonvpn.core.model.Order
import com.balloonvpn.core.model.OrderPurpose
import com.balloonvpn.core.model.PaymentMethod
import com.balloonvpn.core.model.Plan
import com.balloonvpn.core.model.Quote
import com.balloonvpn.core.model.Subscription
import com.balloonvpn.core.model.Tier
import com.balloonvpn.core.model.Toman
import com.balloonvpn.core.ui.ActionModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StoreState(
    val load: Load<List<Plan>> = Load.Loading,
    val tiers: List<Tier> = emptyList(),
    val tier: Tier = Tier.VIP,
    val months: List<Int> = emptyList(),
    val month: Int = 1,
    val plans: List<Plan> = emptyList(),
)

@HiltViewModel
class StoreViewModel @Inject constructor(private val store: StoreRepository, subscriptions: SubscriptionRepository, servers: ServerRepository) : ActionModel<Unit>() {
    private val pick = MutableStateFlow<Pair<Tier?, Int?>>(null to null)

    /** The tabs come from the catalogue: a length or category without plans is not offered. */
    val state: StateFlow<StoreState> = combine(store.plans, pick) { load, (wantedTier, wantedMonth) ->
        val all = load.valueOrNull.orEmpty()
        val tiers = Tier.entries.filter { t -> all.any { it.tier == t } }
        val tier = wantedTier?.takeIf { it in tiers } ?: tiers.firstOrNull() ?: Tier.VIP
        val months = all.filter { it.tier == tier }.map { it.months }.distinct().sorted()
        val month = wantedMonth?.takeIf { it in months } ?: months.firstOrNull() ?: 1
        StoreState(load, tiers, tier, months, month, all.filter { it.tier == tier && it.months == month }.sortedBy { it.traffic })
    }.held(StoreState())

    val subscriptions: StateFlow<List<Subscription>> = subscriptions.subscriptions.map { it.valueOrNull.orEmpty() }.held(emptyList())
    val countries: StateFlow<Map<String, Country>> = servers.servers.map { load -> load.valueOrNull.orEmpty().associate { it.country.code to it.country } }.held(emptyMap())
    val orders: StateFlow<List<Order>?> = store.orders.map<List<Order>, List<Order>?> { it }.held(null)

    fun tier(tier: Tier) { pick.value = tier to pick.value.second }
    fun month(month: Int) { pick.value = pick.value.first to month }
    fun refresh() = act("refresh", store::refresh)
}

enum class CheckoutEvent { TO_BANK, TO_RESULT, COUPON_APPLIED }

data class CheckoutState(
    val options: CheckoutOptions = CheckoutOptions(),
    val quote: Quote? = null,
    val couponProblem: Failure? = null,
    val problem: Failure? = null,
    val orderId: String? = null,
)

@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val store: StoreRepository, session: SessionRepository, wallet: WalletRepository, club: ClubRepository, subscriptions: SubscriptionRepository, private val saved: SavedStateHandle,
) : ActionModel<CheckoutEvent>() {
    private val inner = MutableStateFlow(CheckoutState())
    val state: StateFlow<CheckoutState> = inner
    val methods: StateFlow<List<PaymentMethod>> = store.methods
    val signedIn: StateFlow<Boolean> = session.session.map { it.valueOrNull?.access == AccessLevel.FULL }.held(true)
    val balance: StateFlow<Toman> = wallet.wallet.map { it.valueOrNull?.balance ?: Toman(0) }.held(Toman(0))
    val coins: StateFlow<Int> = club.coins
    val subscriptions: StateFlow<List<Subscription>> = subscriptions.subscriptions.map { it.valueOrNull.orEmpty() }.held(emptyList())

    private var purpose: OrderPurpose? = null
    private var quoting: Job? = null

    fun open(purpose: OrderPurpose) {
        if (this.purpose == purpose) return
        this.purpose = purpose
        ask(inner.value.options)
    }

    fun retry() = ask(inner.value.options)
    fun method(method: PaymentMethod) = ask(inner.value.options.copy(method = method))
    fun wallet(use: Boolean) = ask(inner.value.options.copy(useWallet = use))
    fun coins(use: Boolean) = ask(inner.value.options.copy(useCoins = use))
    fun removeCoupon() = ask(inner.value.options.copy(coupon = null))
    fun coupon(code: String) = ask(inner.value.options.copy(coupon = code.trim()), isCoupon = true)
    fun clearCouponProblem() = inner.update { it.copy(couponProblem = null) }

    /** Every change is priced by the backend. The newest question wins. */
    private fun ask(options: CheckoutOptions, isCoupon: Boolean = false) {
        val p = purpose ?: return
        quoting?.cancel()
        if (!isCoupon) inner.update { it.copy(options = options, problem = null) }
        saved["key"] = UUID.randomUUID().toString()
        quoting = viewModelScope.launch {
            when (val answer = store.quote(p, options)) {
                is Outcome.Ok -> {
                    inner.update { it.copy(options = options, quote = answer.value, problem = null, couponProblem = null) }
                    if (isCoupon) send(CheckoutEvent.COUPON_APPLIED)
                }
                is Outcome.Fail -> inner.update { if (isCoupon) it.copy(couponProblem = answer.reason) else it.copy(problem = answer.reason) }
            }
        }
    }

    /** The same key goes with every press for the same basket, so two presses make one order. */
    fun pay() {
        val p = purpose ?: return
        val key: String = saved["key"] ?: UUID.randomUUID().toString().also { saved["key"] = it }
        act("pay", { store.placeOrder(p, inner.value.options, key) }) { order ->
            inner.update { it.copy(orderId = order.id) }
            send(if (order.quote.payable.amount > 0) CheckoutEvent.TO_BANK else CheckoutEvent.TO_RESULT)
        }
    }
}

@HiltViewModel
class OrderViewModel @Inject constructor(private val store: StoreRepository, private val demo: DemoControls, private val subscriptions: SubscriptionRepository) : ActionModel<Unit>() {
    private val id = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val order: StateFlow<Order?> = id.filterNotNull().flatMapLatest(store::order).held(null)

    fun open(orderId: String) { id.value = orderId }
    fun check() = act("check", { store.refreshOrder(id.value!!) })
    fun cancel() = act("cancel", { store.cancelOrder(id.value!!) })
    fun answer(answer: DemoPayment) = demo.answerPayment(id.value!!, answer)

    /** What was just bought is what "connect now" should use. */
    fun use(order: Order) { order.subscriptionId?.let(subscriptions::activate) }
}
