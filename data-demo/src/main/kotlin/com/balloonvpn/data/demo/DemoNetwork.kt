package com.balloonvpn.data.demo

import com.balloonvpn.core.domain.AppLock
import com.balloonvpn.core.domain.CheckResult
import com.balloonvpn.core.domain.CheckStep
import com.balloonvpn.core.domain.Connectivity
import com.balloonvpn.core.domain.ConnectionDoctor
import com.balloonvpn.core.domain.DemoConnection
import com.balloonvpn.core.domain.DemoControls
import com.balloonvpn.core.domain.DemoPayment
import com.balloonvpn.core.domain.DemoScenario
import com.balloonvpn.core.domain.DemoSubscription
import com.balloonvpn.core.domain.DoctorReport
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.Outcome
import com.balloonvpn.core.domain.ReleaseRepository
import com.balloonvpn.core.domain.Remedy
import com.balloonvpn.core.domain.ServerRepository
import com.balloonvpn.core.domain.SmartConnect
import com.balloonvpn.core.domain.SupportRepository
import com.balloonvpn.core.domain.ok
import com.balloonvpn.core.model.AppRelease
import com.balloonvpn.core.model.Article
import com.balloonvpn.core.model.ConnectionMode
import com.balloonvpn.core.model.LocalText
import com.balloonvpn.core.model.MINUTE
import com.balloonvpn.core.model.Message
import com.balloonvpn.core.model.MissionAction
import com.balloonvpn.core.model.NetworkStatus
import com.balloonvpn.core.model.Reach
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerChoice
import com.balloonvpn.core.model.SubscriptionState
import com.balloonvpn.core.model.Ticket
import com.balloonvpn.core.model.TicketState
import com.balloonvpn.core.model.TicketTopic
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class DemoServers(private val store: DemoStore, private val random: Random = Random.Default) : ServerRepository {
    private val measured = MutableStateFlow(
        store.content.servers.map { if (it.pingMs != null) it.copy(checkedAt = store.clock.now() - 6 * MINUTE) else it },
    )
    private var stop = false

    /** The plain list, for the parts of the demo that are not a screen. */
    val list: StateFlow<List<Server>> = combine(measured, store.state) { servers, s -> servers.map { it.copy(favorite = it.id in s.favorites) } }
        .stateIn(store.scope, SharingStarted.Eagerly, measured.value)

    override val servers: StateFlow<Load<List<Server>>> = combine(store.loaded, list, store.scenario) { loaded, servers, demo ->
        if (loaded) Load.Ready(servers, stale = demo.offline || demo.backendDown) else Load.Loading
    }.stateIn(store.scope, SharingStarted.Eagerly, Load.Loading)

    override val choice: StateFlow<ServerChoice> = store.view { it.choice }
    override val testing = MutableStateFlow<Float?>(null)

    override suspend fun refresh() = store.request(600) { ok() }

    override suspend fun testAll(): Outcome<Unit> {
        if (testing.value != null) return ok()
        if (!store.online.value) return Outcome.Fail(Failure.OFFLINE)
        stop = false
        val all = measured.value
        try {
            all.forEachIndexed { i, server ->
                testing.value = i.toFloat() / all.size
                delay(110)
                if (stop) return ok()
                if (!store.online.value) return Outcome.Fail(Failure.OFFLINE)
                measured.update { list -> list.map { if (it.id == server.id) measure(it) else it } }
            }
        } finally {
            testing.value = null
        }
        store.update { s -> s.copy(missions = s.missions.map { if (it.action == MissionAction.SPEED_TEST) it.copy(progress = it.goal) else it }) }
        return ok()
    }

    private fun measure(s: Server): Server {
        val now = store.clock.now()
        val base = store.content.servers.first { it.id == s.id }
        val ping = base.pingMs ?: return s.copy(checkedAt = now)
        return s.copy(pingMs = (ping + random.nextInt(-7, 12)).coerceAtLeast(20), jitterMs = (base.jitterMs!! + random.nextInt(-2, 4)).coerceAtLeast(1), checkedAt = now)
    }

    override fun stopTest() {
        stop = true
    }

    override fun setFavorite(serverId: String, favorite: Boolean) =
        store.update { it.copy(favorites = if (favorite) it.favorites + serverId else it.favorites - serverId) }

    override fun choose(choice: ServerChoice) = store.update { it.copy(choice = choice) }
    override fun supports(mode: ConnectionMode) = SmartConnect.best(list.value, mode) != null
}

class DemoConnectivity(store: DemoStore) : Connectivity {
    override val online: StateFlow<Boolean> = store.online
}

class DemoDoctor(private val store: DemoStore, private val servers: DemoServers, private val engine: DemoVpnEngine) : ConnectionDoctor {
    override fun examine(): Flow<DoctorReport> = flow {
        val steps = CheckStep.entries.associateWith { CheckResult.WAITING }.toMutableMap()
        suspend fun check(step: CheckStep, ms: Long = 420, answer: () -> CheckResult): CheckResult {
            steps[step] = CheckResult.RUNNING
            emit(DoctorReport(steps.toMap(), finished = false))
            delay(ms)
            return answer().also { steps[step] = it }
        }

        val demo = store.scenario.value
        val internet = check(CheckStep.INTERNET) { if (store.online.value) CheckResult.GOOD else CheckResult.BAD }
        if (internet == CheckResult.BAD) {
            CheckStep.entries.filter { it != CheckStep.INTERNET && it != CheckStep.ADVICE }.forEach { steps[it] = CheckResult.SKIPPED }
            steps[CheckStep.ADVICE] = CheckResult.GOOD
            emit(DoctorReport(steps.toMap(), finished = true, remedy = Remedy.OPEN_NETWORK))
            return@flow
        }
        val s = store.state.value
        val sub = s.subscriptions.firstOrNull { it.id == s.activeSubscription }?.takeIf { demo.subscription != DemoSubscription.NONE }
        val expired = demo.subscription == DemoSubscription.EXPIRED || sub?.state == SubscriptionState.EXPIRED
        val empty = demo.subscription == DemoSubscription.TRAFFIC_FINISHED || sub?.state == SubscriptionState.TRAFFIC_FINISHED
        check(CheckStep.SUBSCRIPTION) { if (sub == null || expired) CheckResult.BAD else CheckResult.GOOD }
        check(CheckStep.TRAFFIC) { if (sub == null) CheckResult.SKIPPED else if (empty) CheckResult.BAD else if (sub.remainingFraction < .15f) CheckResult.WARNING else CheckResult.GOOD }
        val failing = demo.connection != DemoConnection.WORKS
        check(CheckStep.SERVERS, 900) { if (failing) CheckResult.WARNING else CheckResult.GOOD }
        check(CheckStep.DNS) { CheckResult.GOOD }
        check(CheckStep.PERMISSION) { if (s.permitted) CheckResult.GOOD else CheckResult.WARNING }
        check(CheckStep.TUNNEL, 800) {
            when {
                failing -> CheckResult.BAD
                engine.state.value is com.balloonvpn.core.domain.VpnState.Connected -> CheckResult.GOOD
                else -> CheckResult.SKIPPED
            }
        }
        check(CheckStep.BACKGROUND) { CheckResult.WARNING }
        check(CheckStep.PROFILE) { if (demo.backendDown) CheckResult.WARNING else CheckResult.GOOD }
        check(CheckStep.ADVICE, 500) { CheckResult.GOOD }
        val best = SmartConnect.rank(servers.list.value, ConnectionMode.SMART).firstOrNull { it.country.code != "DE" }
        val remedy = when {
            sub == null -> Remedy.CHOOSE_PLAN
            expired -> Remedy.RENEW
            empty -> Remedy.BUY_TRAFFIC
            failing && best != null -> Remedy.CONNECT_SUGGESTED
            !s.permitted -> Remedy.ALLOW_VPN
            else -> Remedy.ALLOW_BACKGROUND
        }
        val germany = servers.list.value.first { it.country.code == "DE" }.country
        emit(DoctorReport(steps.toMap(), true, remedy, germany.takeIf { failing }, best?.takeIf { failing && it.reach == Reach.ONLINE }))
    }

    override fun report(report: DoctorReport): String = buildString {
        appendLine("BalloonVPN ${DemoReleases.VERSION}")
        appendLine("Android API ${android.os.Build.VERSION.SDK_INT}")
        appendLine("mode: ${store.state.value.settings.mode.name.lowercase()}")
        report.steps.forEach { (step, result) -> if (step != CheckStep.ADVICE) appendLine("${step.name.lowercase()}: ${result.name.lowercase()}") }
        append("suggestion: ${report.remedy.name.lowercase()}")
    }

    override suspend fun send(report: String) = store.request(600) { ok() }
}

class DemoSupport(private val store: DemoStore) : SupportRepository {
    override val articles: StateFlow<List<Article>> = MutableStateFlow(store.content.articles)
    override val tickets: StateFlow<List<Ticket>> = store.view { s -> s.tickets.sortedByDescending { it.messages.last().at } }
    override val chat: StateFlow<List<Message>> = store.view { it.chat }
    override val agentTyping = MutableStateFlow(false)
    private val statusAt = MutableStateFlow(store.clock.now() - 2 * MINUTE)

    override val status: StateFlow<Load<NetworkStatus>> = combine(store.scenario, store.online, statusAt) { demo, online, at ->
        Load.Ready(NetworkStatus(store.content.statusComponents, store.content.incidents(at), at, live = online && !demo.backendDown))
    }.stateIn(store.scope, SharingStarted.Eagerly, Load.Loading)

    override suspend fun refreshStatus() = store.request(600) {
        statusAt.value = store.clock.now()
        ok()
    }

    private fun mine(text: String) = Message(store.newId("msg"), true, LocalText(text, text), store.clock.now())

    override suspend fun openTicket(title: String, topic: TicketTopic, text: String, subscription: String?, hasImage: Boolean) = store.request {
        val ticket = Ticket(store.newId("T"), LocalText(title, title), topic, TicketState.OPEN, store.clock.now(), subscription, hasImage, listOf(mine(text)))
        store.update { it.copy(tickets = listOf(ticket) + it.tickets) }
        Outcome.Ok(ticket)
    }

    override suspend fun reply(ticketId: String, text: String) = store.request(300) {
        val m = mine(text)
        store.update { s -> s.copy(tickets = s.tickets.map { if (it.id == ticketId) it.copy(messages = it.messages + m, state = TicketState.IN_PROGRESS) else it }) }
        ok()
    }

    override suspend fun closeTicket(ticketId: String) = store.request(300) {
        store.update { s -> s.copy(tickets = s.tickets.map { if (it.id == ticketId) it.copy(state = TicketState.CLOSED) else it }) }
        ok()
    }

    override suspend fun say(text: String): Outcome<Unit> {
        if (!store.online.value) return Outcome.Fail(Failure.OFFLINE)
        val m = mine(text)
        store.update { it.copy(chat = it.chat + m) }
        store.scope.launch {
            delay(700)
            agentTyping.value = true
            delay(1_600)
            agentTyping.value = false
            val turn = store.state.value.chat.count { !it.fromUser } - 1
            val answer = store.content.chatAnswers.let { it[turn.coerceIn(0, it.lastIndex)] }
            store.update { it.copy(chat = it.chat + Message("a${it.chat.size}", false, answer, store.clock.now())) }
        }
        return ok()
    }
}

class DemoReleases(private val store: DemoStore) : ReleaseRepository {
    override val currentVersion = VERSION

    override suspend fun check(): Outcome<AppRelease?> = store.request(700) {
        Outcome.Ok(
            if (store.scenario.value.moment != com.balloonvpn.core.domain.DemoMoment.UPDATING) null
            else AppRelease(
                "0.2.0", required = false,
                notes = listOf(LocalText("اتصال سریع‌تر روی اینترنت همراه", "Faster connection on mobile data"), LocalText("سرورهای جدید فنلاند", "New servers in Finland"), LocalText("رفع چند اشکال کوچک", "Several small fixes")),
            ),
        )
    }

    companion object {
        const val VERSION = "0.1.0"
    }
}

class DemoSwitches(private val store: DemoStore, private val shop: DemoShop, private val engine: DemoVpnEngine, private val lock: AppLock) : DemoControls {
    override val enabled = true
    override val scenario: StateFlow<DemoScenario> = store.scenario
    override fun set(change: (DemoScenario) -> DemoScenario) = store.scenario.update(change)
    override fun answerPayment(orderId: String, answer: DemoPayment) = shop.answer(orderId, answer)
    override fun dropConnection() = engine.drop()
    override suspend fun reset() {
        engine.disconnect()
        lock.clearPin()
        store.reset()
    }
}
