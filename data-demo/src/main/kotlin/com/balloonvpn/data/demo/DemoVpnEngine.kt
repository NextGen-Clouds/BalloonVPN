package com.balloonvpn.data.demo

import com.balloonvpn.core.domain.DemoConnection
import com.balloonvpn.core.domain.DemoSubscription
import com.balloonvpn.core.domain.RetryPolicy
import com.balloonvpn.core.domain.SmartConnect
import com.balloonvpn.core.domain.TunnelTraffic
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.VpnProblem
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.model.ConnectionMode
import com.balloonvpn.core.model.LocalText
import com.balloonvpn.core.model.Notice
import com.balloonvpn.core.model.NoticeKind
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerChoice
import com.balloonvpn.core.model.SubscriptionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

/**
 * Plays out a connection without making one. No packet leaves the phone through it.
 *
 * It keeps the rules of [VpnEngine]: one job at a time, so a cancelled attempt can never
 * report success later, and a limited number of retries that stop at a manual disconnect.
 */
class DemoVpnEngine(
    private val store: DemoStore,
    private val servers: StateFlow<List<Server>>,
    private val random: Random = Random.Default,
) : VpnEngine {
    override val state = MutableStateFlow<VpnState>(VpnState.Idle)
    override val traffic = MutableStateFlow(TunnelTraffic())
    override val permitted: StateFlow<Boolean> = store.view { it.permitted }

    private var job: Job? = null

    init {
        store.scope.launch {
            store.online.collect { online ->
                val now = state.value
                if (!online && now is VpnState.Connected) start { recover(now.server, now.since) }
            }
        }
    }

    override fun connect() = start { open(tried = emptySet()) }

    override fun disconnect() {
        val wasOn = state.value is VpnState.Connected || state.value is VpnState.Reconnecting
        start {
            if (wasOn) {
                state.value = VpnState.Disconnecting
                delay(350)
            }
            state.value = VpnState.Disconnected
        }
    }

    override fun onPermissionResult(granted: Boolean) {
        store.update { it.copy(permitted = granted) }
        if (granted) connect() else state.value = VpnState.Error(VpnProblem.PERMISSION, null)
    }

    /** Pretends the server went away while connected. */
    fun drop() {
        val now = state.value as? VpnState.Connected ?: return
        start { recover(now.server, now.since) }
    }

    private fun start(work: suspend () -> Unit) {
        job?.cancel()
        traffic.value = TunnelTraffic()
        job = store.scope.launch { work() }
    }

    private suspend fun open(tried: Set<String>) {
        state.value = VpnState.Preparing
        delay(550)
        val problem = when {
            !store.online.value -> VpnProblem.NO_INTERNET
            else -> subscriptionProblem()
        }
        if (problem != null) return fail(problem, null)
        if (!permitted.value) return fail(VpnProblem.PERMISSION, null)
        val target = pick(tried) ?: return fail(VpnProblem.NO_MATCHING_SERVER, null)
        state.value = VpnState.Connecting(target)
        delay(1_700)
        if (store.scenario.value.connection == DemoConnection.FAILS) return fail(VpnProblem.SERVER_UNREACHABLE, target)
        hold(target, store.clock.now())
    }

    private suspend fun hold(server: Server, since: Long) {
        state.value = VpnState.Connected(server, since)
        store.update { s ->
            s.copy(
                lastServer = server.id,
                missions = s.missions.map { if (it.action == com.balloonvpn.core.model.MissionAction.CONNECT) it.copy(progress = it.goal) else it },
            )
        }
        val top = (server.throughputMbps ?: 40.0) * 125_000
        var tick = 0
        var history = emptyList<Long>()
        while (true) {
            if (store.scenario.value.connection == DemoConnection.DROPS && tick == 8) return recover(server, since)
            val wave = 0.55 + 0.30 * sin(tick / 3.1) + 0.15 * sin(tick / 1.3)
            val down = (top * wave * (0.8 + random.nextDouble() * 0.4)).toLong().coerceAtLeast(20_000)
            history = (history + down).takeLast(40)
            traffic.value = TunnelTraffic(down, (down * (0.10 + random.nextDouble() * 0.08)).toLong(), server.pingMs?.plus(random.nextInt(-3, 6)), history)
            tick++
            delay(1_000)
        }
    }

    private suspend fun recover(server: Server, since: Long) {
        traffic.value = TunnelTraffic()
        val settings = store.state.value.settings
        if (!settings.autoReconnect) return fail(if (store.online.value) VpnProblem.SERVER_UNREACHABLE else VpnProblem.NO_INTERNET, server)
        val policy = RetryPolicy(maxAttempts = settings.maxRetries)
        var target = server
        var attempt = 1
        while (true) {
            val wait = policy.delayBefore(attempt) ?: break
            state.value = VpnState.Reconnecting(target, attempt, policy.maxAttempts)
            delay(wait + 600)
            if (store.online.value && store.scenario.value.connection != DemoConnection.FAILS) {
                if (store.scenario.value.connection == DemoConnection.DROPS) store.scenario.value = store.scenario.value.copy(connection = DemoConnection.WORKS)
                val back = Notice(store.newId("n"), NoticeKind.CONNECTION, LocalText("دوباره وصل شدی", "You're back online"), LocalText("اتصالت به صورت خودکار برقرار شد", "Your connection was restored automatically"), store.clock.now())
                store.update { it.copy(notices = listOf(back) + it.notices) }
                return hold(target, since)
            }
            if (attempt >= 2 && settings.switchServerOnFailure && store.online.value) pick(setOf(server.id))?.let { target = it }
            attempt++
        }
        fail(if (store.online.value) VpnProblem.SERVER_UNREACHABLE else VpnProblem.NO_INTERNET, target)
    }

    private fun fail(problem: VpnProblem, server: Server?) {
        state.value = VpnState.Error(problem, server)
    }

    private fun subscriptionProblem(): VpnProblem? {
        when (store.scenario.value.subscription) {
            DemoSubscription.EXPIRED -> return VpnProblem.EXPIRED
            DemoSubscription.TRAFFIC_FINISHED -> return VpnProblem.TRAFFIC_FINISHED
            DemoSubscription.NONE -> return VpnProblem.NO_SUBSCRIPTION
            DemoSubscription.HEALTHY -> Unit
        }
        val s = store.state.value
        val active = s.subscriptions.firstOrNull { it.id == s.activeSubscription } ?: return VpnProblem.NO_SUBSCRIPTION
        return when (active.state) {
            SubscriptionState.EXPIRED -> VpnProblem.EXPIRED
            SubscriptionState.TRAFFIC_FINISHED -> VpnProblem.TRAFFIC_FINISHED
            SubscriptionState.DISABLED, SubscriptionState.PENDING_ACTIVATION -> VpnProblem.NO_SUBSCRIPTION
            else -> if (active.expiresAt <= store.clock.now()) VpnProblem.EXPIRED else null
        }
    }

    private fun pick(except: Set<String>): Server? {
        val s = store.state.value
        val list = servers.value
        val fixed = (s.choice as? ServerChoice.Fixed)?.let { c -> list.firstOrNull { it.id == c.serverId } }
        if (fixed != null && fixed.id !in except) return fixed.takeIf { it.reach == com.balloonvpn.core.model.Reach.ONLINE }
        val mode = if (s.settings.mode == ConnectionMode.MANUAL) ConnectionMode.SMART else s.settings.mode
        return SmartConnect.best(list, mode, except)
    }

}
