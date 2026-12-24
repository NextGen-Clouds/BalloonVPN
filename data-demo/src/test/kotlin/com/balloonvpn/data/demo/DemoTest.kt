package com.balloonvpn.data.demo

import com.balloonvpn.core.domain.DemoConnection
import com.balloonvpn.core.domain.DemoPayment
import com.balloonvpn.core.domain.DemoSubscription
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Outcome
import com.balloonvpn.core.domain.VpnProblem
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.busyOrOn
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.ActivationState
import com.balloonvpn.core.model.CheckoutOptions
import com.balloonvpn.core.model.NoticeKind
import com.balloonvpn.core.model.Order
import com.balloonvpn.core.model.OrderPurpose
import com.balloonvpn.core.model.PaymentMethod
import com.balloonvpn.core.model.PaymentState
import com.balloonvpn.core.model.Toman
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The demo keeps the rules a real backend and a real tunnel must keep too. Time is simulated. */
@OptIn(ExperimentalCoroutinesApi::class)
class DemoTest {
    private class World(test: TestScope) {
        val phoneOnline = MutableStateFlow(true)
        val store = DemoStore(
            object : DemoStorage {
                override suspend fun load(): DemoState? = null
                override suspend fun save(state: DemoState) = Unit
            },
            DemoContent { File("src/main/assets/demo/$it.json").readText() }, { 1_800_000_000_000 + test.currentTime }, test.backgroundScope, phoneOnline,
        )
        val session = DemoSessions(store)
        val servers = DemoServers(store)
        val engine = DemoVpnEngine(store, servers.list)
        val shop = DemoShop(store)
        val state get() = store.state.value
    }

    private fun world(signedIn: Boolean = true, body: suspend TestScope.(World) -> Unit) = runTest {
        val w = World(this)
        runCurrent()
        if (signedIn) {
            w.session.confirmPhone(DEMO_CUSTOMER_PHONE, DEMO_CODE)
            w.store.update { it.copy(permitted = true) }
            runCurrent()
        }
        body(w)
    }

    // --- the connection

    @Test
    fun `it is connected only after the check of the tunnel`() = world { w ->
        w.engine.connect()
        runCurrent()
        assertEquals(VpnState.Preparing, w.engine.state.value)
        advanceTimeBy(600)
        assertTrue(w.engine.state.value is VpnState.Connecting)
        assertNull("no speed is shown before there is a connection", w.engine.traffic.value.downBps)
        advanceTimeBy(1_800)
        assertTrue(w.engine.state.value is VpnState.Connected)
        assertTrue(w.engine.traffic.value.downBps!! > 0)
    }

    @Test
    fun `cancelling drops the result that comes late`() = world { w ->
        w.engine.connect()
        advanceTimeBy(1_000)
        assertTrue(w.engine.state.value is VpnState.Connecting)
        w.engine.disconnect()
        advanceTimeBy(60_000)
        assertEquals(VpnState.Disconnected, w.engine.state.value)
        assertNull(w.engine.traffic.value.downBps)
    }

    @Test
    fun `tapping many times leaves one connection`() = world { w ->
        repeat(9) { if (it % 2 == 0) w.engine.connect() else w.engine.disconnect(); advanceTimeBy(120) }
        advanceTimeBy(5_000)
        assertTrue(w.engine.state.value is VpnState.Connected)
    }

    @Test
    fun `no permission, no network and no plan each give their own reason`() = world { w ->
        suspend fun reason(change: () -> Unit): VpnProblem? {
            change()
            w.engine.connect()
            advanceTimeBy(5_000)
            return (w.engine.state.value as? VpnState.Error)?.problem
        }
        assertEquals(VpnProblem.PERMISSION, reason { w.store.update { it.copy(permitted = false) } })
        w.store.update { it.copy(permitted = true) }
        assertEquals(VpnProblem.EXPIRED, reason { w.store.scenario.value = w.store.scenario.value.copy(subscription = DemoSubscription.EXPIRED) })
        assertEquals(VpnProblem.TRAFFIC_FINISHED, reason { w.store.scenario.value = w.store.scenario.value.copy(subscription = DemoSubscription.TRAFFIC_FINISHED) })
        assertEquals(VpnProblem.NO_SUBSCRIPTION, reason { w.store.scenario.value = w.store.scenario.value.copy(subscription = DemoSubscription.NONE) })
        assertEquals(VpnProblem.NO_INTERNET, reason { w.phoneOnline.value = false })
    }

    @Test
    fun `a lost connection comes back by itself and says so`() = world { w ->
        w.engine.connect()
        advanceTimeBy(5_000)
        val since = (w.engine.state.value as VpnState.Connected).since
        w.engine.drop()
        runCurrent()
        assertTrue(w.engine.state.value is VpnState.Reconnecting)
        advanceTimeBy(3_000)
        assertEquals(since, (w.engine.state.value as VpnState.Connected).since)
        assertEquals(NoticeKind.CONNECTION, w.state.notices.first().kind)
    }

    @Test
    fun `retries end, and the phone is not kept awake for ever`() = world { w ->
        w.engine.connect()
        advanceTimeBy(5_000)
        w.store.scenario.value = w.store.scenario.value.copy(connection = DemoConnection.FAILS)
        w.engine.drop()
        advanceTimeBy(120_000)
        assertEquals(VpnProblem.SERVER_UNREACHABLE, (w.engine.state.value as VpnState.Error).problem)
    }

    @Test
    fun `losing the network and disconnecting stops the retries`() = world { w ->
        w.engine.connect()
        advanceTimeBy(5_000)
        w.phoneOnline.value = false
        advanceTimeBy(500)
        assertTrue(w.engine.state.value is VpnState.Reconnecting)
        w.engine.disconnect()
        w.phoneOnline.value = true
        advanceTimeBy(60_000)
        assertFalse(w.engine.state.value.busyOrOn)
    }

    // --- orders

    private suspend fun World.order(key: String = "k1", options: CheckoutOptions = CheckoutOptions()): Order =
        (shop.placeOrder(OrderPurpose.NewService(shop.plans.value.valueOrNull!!.maxBy { it.price.amount }.id), options, key) as Outcome.Ok).value

    private fun World.find(id: String) = state.orders.first { it.id == id }

    @Test
    fun `sending the same order twice makes one order`() = world { w ->
        val before = w.state.orders.size
        assertEquals(w.order("same").id, w.order("same").id)
        assertEquals(before + 1, w.state.orders.size)
    }

    @Test
    fun `a bank that answers twice delivers once`() = world { w ->
        val plans = w.state.subscriptions.size
        val order = w.order()
        repeat(3) { w.shop.answer(order.id, DemoPayment.SUCCEEDS) }
        advanceTimeBy(10_000)
        assertEquals(PaymentState.SUCCESSFUL, w.find(order.id).payment)
        assertEquals(ActivationState.ACTIVE, w.find(order.id).activation)
        assertEquals(plans + 1, w.state.subscriptions.size)
    }

    @Test
    fun `a failed or cancelled payment gives nothing and takes nothing`() = world { w ->
        val before = w.state
        for ((i, answer) in listOf(DemoPayment.FAILS, DemoPayment.CANCELLED).withIndex()) {
            val order = w.order("k$i", CheckoutOptions(useWallet = true, useCoins = true))
            w.shop.answer(order.id, answer)
            advanceTimeBy(10_000)
            assertEquals(if (answer == DemoPayment.FAILS) PaymentState.FAILED else PaymentState.CANCELLED, w.find(order.id).payment)
        }
        assertEquals(before.subscriptions, w.state.subscriptions)
        assertEquals(before.balance, w.state.balance)
        assertEquals(before.coins, w.state.coins)
    }

    @Test
    fun `an unknown result is not called a failure, and asking again settles it`() = world { w ->
        val order = w.order()
        w.shop.answer(order.id, DemoPayment.CONNECTION_LOST)
        advanceTimeBy(60_000)
        assertTrue(w.find(order.id).outcomeUnknown)
        assertEquals(PaymentState.PROCESSING, w.find(order.id).payment)
        w.shop.refreshOrder(order.id)
        assertEquals(PaymentState.SUCCESSFUL, w.find(order.id).payment)
        assertEquals(ActivationState.ACTIVE, w.find(order.id).activation)
    }

    // --- the account

    @Test
    fun `a wrong code does not sign in`() = world(signedIn = false) { w ->
        assertEquals(Outcome.Fail(Failure.WRONG_CODE), w.session.confirmPhone(DEMO_CUSTOMER_PHONE, "00000"))
        assertNull(w.state.session)
    }

    @Test
    fun `a subscription link opens that subscription and not the account`() = world(signedIn = false) { w ->
        assertTrue(w.session.openSubscriptionLink("https://example.com/sub/abc") is Outcome.Ok)
        assertEquals(AccessLevel.SUBSCRIPTION_ONLY, w.state.session?.access)
        assertEquals(1, w.state.subscriptions.size)
        assertEquals(0, w.state.balance.amount)
        assertNull(w.state.profile)
        assertTrue(w.state.orders.isEmpty())
        val plan = w.shop.plans.value.valueOrNull!!.first().id
        assertEquals(Outcome.Fail(Failure.SIGN_IN_REQUIRED), w.shop.placeOrder(OrderPurpose.NewService(plan), CheckoutOptions(), "k"))
    }

    @Test
    fun `text that is not a link is refused`() = world(signedIn = false) { w ->
        assertTrue(w.session.openSubscriptionLink("salam") is Outcome.Fail)
        assertNull(w.state.session)
    }

    @Test
    fun `an order paid from the wallet still shows its price`() = world { w ->
        val order = w.state.orders.first { it.method == PaymentMethod.WALLET }
        assertEquals(Toman(0), order.quote.payable)
        assertTrue("the wallet shows the same amount", w.state.transactions.any { it.amount.amount == -order.quote.total.amount })
    }

    @Test
    fun `a gift code works once`() = world { w ->
        val wallet = DemoWallet(w.store)
        assertTrue(wallet.redeemGift("hediye") is Outcome.Ok)
        val after = w.state.balance
        assertEquals(Outcome.Fail(Failure.USED_CODE), wallet.redeemGift("HEDIYE"))
        assertEquals(after, w.state.balance)
    }

    @Test
    fun `signing out leaves nothing of the account on the phone`() = world { w ->
        w.session.signOut()
        assertNull(w.state.profile)
        assertTrue(w.state.subscriptions.isEmpty() && w.state.orders.isEmpty() && w.state.transactions.isEmpty())
    }
}
