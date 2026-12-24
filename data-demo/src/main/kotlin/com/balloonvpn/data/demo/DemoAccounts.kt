package com.balloonvpn.data.demo

import com.balloonvpn.core.domain.AccountRepository
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.NoticeRepository
import com.balloonvpn.core.domain.Outcome
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.SettingsRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.TrafficForecast
import com.balloonvpn.core.domain.ok
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.Bytes
import com.balloonvpn.core.model.DAY
import com.balloonvpn.core.model.Device
import com.balloonvpn.core.model.HOUR
import com.balloonvpn.core.model.LoginSession
import com.balloonvpn.core.model.Notice
import com.balloonvpn.core.model.Profile
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.Session
import com.balloonvpn.core.model.Settings
import com.balloonvpn.core.model.Subscription
import com.balloonvpn.core.model.SubscriptionState
import com.balloonvpn.core.model.Tier
import com.balloonvpn.core.model.UsagePoint
import com.balloonvpn.core.model.UsageRange
import com.balloonvpn.core.model.UsageReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.random.Random

/** The number of the demo's existing customer. Any other number opens a new account. */
const val DEMO_CUSTOMER_PHONE = "09120000000"
const val DEMO_CODE = "12345"

class DemoSettings(private val store: DemoStore) : SettingsRepository {
    override val settings: StateFlow<Settings> = store.view { it.settings }
    override fun update(change: (Settings) -> Settings) = store.update { it.copy(settings = change(it.settings)) }
}

class DemoSessions(private val store: DemoStore) : SessionRepository {
    override val session: StateFlow<Load<Session?>> =
        combine(store.loaded, store.state) { loaded, s -> if (loaded) Load.Ready(s.session) else Load.Loading }
            .stateIn(store.scope, SharingStarted.Eagerly, Load.Loading)

    override val trialAvailable: StateFlow<Boolean> = store.view { !it.trialUsed }
    override val loginSessions: Flow<List<LoginSession>> = store.state.map { it.loginSessions }

    override suspend fun requestPhoneCode(phone: String): Outcome<Unit> =
        if (!phone.isMobileNumber()) Outcome.Fail(Failure.INVALID_PHONE) else store.request { ok() }

    override suspend fun confirmPhone(phone: String, code: String) = store.request {
        if (code != DEMO_CODE) Outcome.Fail(Failure.WRONG_CODE) else signIn(phone = phone.toLocalNumber())
    }

    override suspend fun requestEmailCode(email: String): Outcome<Unit> =
        if (!email.isEmail()) Outcome.Fail(Failure.INVALID_EMAIL) else store.request { ok() }

    override suspend fun confirmEmail(email: String, code: String) = store.request {
        if (code != DEMO_CODE) Outcome.Fail(Failure.WRONG_CODE) else signIn(email = email.trim())
    }

    override suspend fun signInWithTelegram() = store.request(900) { signIn(phone = DEMO_CUSTOMER_PHONE) }

    override suspend fun openSubscriptionLink(link: String): Outcome<Unit> {
        val clean = link.trim()
        if (!Regex("^(https?|vless|vmess|trojan|ss)://\\S{6,}$").matches(clean)) return Outcome.Fail(Failure.INVALID_LINK)
        return store.request(700) {
            // the link proves one subscription, so only that one is shown
            val now = store.clock.now()
            val full = store.content.existingCustomer(DemoState(), now)
            val sub = full.subscriptions.firstOrNull { it.link == clean } ?: full.subscriptions.first()
            store.update {
                fresh(it).copy(
                    session = Session(AccessLevel.SUBSCRIPTION_ONLY, sub.id), subscriptions = listOf(sub), activeSubscription = sub.id,
                    devices = full.devices.filter { d -> d.subscriptionId == sub.id }, chat = store.content.chat(now),
                )
            }
            ok()
        }
    }

    override suspend fun continueAsGuest(): Outcome<Unit> {
        store.update { fresh(it).copy(session = Session(AccessLevel.GUEST), chat = store.content.chat(store.clock.now())) }
        return ok()
    }

    override suspend fun startTrial() = store.request(700) {
        if (store.state.value.trialUsed) return@request Outcome.Fail(Failure.ALREADY_CLAIMED)
        val now = store.clock.now()
        val id = store.newId("trial")
        val trial = Subscription(
            id = id, name = if (store.state.value.settings.language.tag == "fa") "تست رایگان" else "Free trial", tier = Tier.VIP,
            total = Bytes.gb(1), used = Bytes(0), startsAt = now, expiresAt = now + DAY, state = SubscriptionState.ACTIVE,
            deviceLimit = 1, link = DemoContent.link(id, 1), canRotateLink = false, trial = true,
        )
        store.update { s ->
            val base = if (s.session == null) fresh(s).copy(session = Session(AccessLevel.GUEST), chat = store.content.chat(now)) else s
            base.copy(subscriptions = base.subscriptions + trial, activeSubscription = id, trialUsed = true)
        }
        ok()
    }

    override suspend fun endLoginSession(id: String) = store.request {
        store.update { s -> s.copy(loginSessions = s.loginSessions.filterNot { it.id == id && !it.current }) }
        ok()
    }

    override suspend fun endAllOtherSessions() = store.request {
        store.update { s -> s.copy(loginSessions = s.loginSessions.filter { it.current }) }
        ok()
    }

    override suspend fun signOut(everywhere: Boolean): Outcome<Unit> {
        store.update { fresh(it) }
        return ok()
    }

    override suspend fun deleteAccount() = store.request(900) { signOut() }

    private fun signIn(phone: String? = null, email: String? = null): Outcome<Unit> {
        val now = store.clock.now()
        store.update {
            val base = fresh(it).copy(session = Session(AccessLevel.FULL))
            if (phone == DEMO_CUSTOMER_PHONE) store.content.existingCustomer(base, now) else store.content.newCustomer(base, now, phone, email)
        }
        return ok()
    }

    /** Leaves nothing of the last account behind, and keeps what belongs to the phone. */
    private fun fresh(s: DemoState) = DemoState(settings = s.settings, permitted = s.permitted, trialUsed = s.trialUsed, nextId = s.nextId)
}

internal fun String.isMobileNumber() = Regex("^(0|\\+?98)?9\\d{9}$").matches(filterNot { it.isWhitespace() })
internal fun String.toLocalNumber() = "0" + filter { it.isDigit() }.takeLast(10)
internal fun String.isEmail() = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$").matches(trim())

class DemoAccount(private val store: DemoStore) : AccountRepository {
    override val profile: StateFlow<Profile?> = store.view { it.profile }

    override suspend fun save(firstName: String, lastName: String, email: String, birthday: String): Outcome<Unit> {
        if (email.isNotBlank() && !email.isEmail()) return Outcome.Fail(Failure.INVALID_EMAIL)
        return store.request {
            store.update { s ->
                val p = s.profile?.copy(firstName = firstName.trim(), lastName = lastName.trim(), email = email.trim().ifEmpty { null }, birthday = birthday.trim().ifEmpty { null })
                val complete = p != null && p.firstName.isNotEmpty() && p.lastName.isNotEmpty() && p.email != null
                s.copy(profile = p, missions = s.missions.map { if (it.id == "profile" && complete) it.copy(progress = 1) else it })
            }
            ok()
        }
    }

    override suspend fun requestPhoneChange(phone: String): Outcome<Unit> =
        if (!phone.isMobileNumber()) Outcome.Fail(Failure.INVALID_PHONE) else store.request { ok() }

    override suspend fun confirmPhoneChange(phone: String, code: String) = store.request {
        if (code != DEMO_CODE) return@request Outcome.Fail(Failure.WRONG_CODE)
        store.update { it.copy(profile = it.profile?.copy(phone = phone.toLocalNumber())) }
        ok()
    }

    override suspend fun linkTelegram() = store.request(900) {
        store.update { it.copy(profile = it.profile?.copy(telegram = "@balloon_demo")) }
        ok()
    }
}

class DemoSubscriptions(private val store: DemoStore, private val servers: StateFlow<List<Server>>) : SubscriptionRepository {
    override val subscriptions: StateFlow<Load<List<Subscription>>> =
        combine(store.loaded, store.state, store.scenario) { loaded, s, demo ->
            if (!loaded) return@combine Load.Loading
            Load.Ready(s.subscriptions.map { if (it.id == s.activeSubscription) it.seenIn(demo.subscription) else it }, stale = demo.backendDown || demo.offline)
        }.stateIn(store.scope, SharingStarted.Eagerly, Load.Loading)

    override val activeId: StateFlow<String?> = store.view { it.activeSubscription }

    private fun Subscription.seenIn(demo: com.balloonvpn.core.domain.DemoSubscription) = when (demo) {
        com.balloonvpn.core.domain.DemoSubscription.EXPIRED -> copy(state = SubscriptionState.EXPIRED, expiresAt = store.clock.now() - DAY)
        com.balloonvpn.core.domain.DemoSubscription.TRAFFIC_FINISHED -> copy(state = SubscriptionState.TRAFFIC_FINISHED, used = total)
        else -> this
    }

    override fun activate(id: String) = store.update { it.copy(activeSubscription = id) }
    override suspend fun refresh() = store.request { ok() }

    override suspend fun rename(id: String, name: String) = store.request(250) {
        store.update { s -> s.copy(subscriptions = s.subscriptions.map { if (it.id == id) it.copy(name = name.trim()) else it }) }
        ok()
    }

    override suspend fun rotateLink(id: String) = store.request(700) {
        store.update { s ->
            s.copy(
                subscriptions = s.subscriptions.map {
                    if (it.id != id) it else it.copy(link = DemoContent.link(id, it.link.substringAfterLast("demo").toInt() + 1))
                },
                devices = s.devices.filterNot { it.subscriptionId == id && !it.current },
            )
        }
        ok()
    }

    override fun devices(id: String): Flow<List<Device>> = store.state.map { s -> s.devices.filter { it.subscriptionId == id } }

    override suspend fun removeDevice(id: String) = store.request(300) {
        store.update { s -> s.copy(devices = s.devices.filterNot { it.id == id }) }
        ok()
    }

    override suspend fun renameDevice(id: String, name: String) = store.request(250) {
        store.update { s -> s.copy(devices = s.devices.map { if (it.id == id) it.copy(name = name.trim()) else it }) }
        ok()
    }

    override suspend fun usage(id: String, range: UsageRange) = store.request(350) {
        val sub = store.state.value.subscriptions.firstOrNull { it.id == id } ?: return@request Outcome.Fail(Failure.SERVER)
        val now = store.clock.now()
        val daily = dailyUsage(sub, now)
        val points = when (range) {
            UsageRange.TODAY -> hourly(daily.last(), now)
            UsageRange.WEEK -> daily.takeLast(7)
            UsageRange.MONTH -> daily.takeLast(30)
            UsageRange.PERIOD -> daily.filter { it.at >= sub.startsAt - DAY }
        }
        val current = daily.filter { it.at >= sub.startsAt - DAY }.map { it.total.value }
        val device = 0.72
        Outcome.Ok(
            UsageReport(
                range = range, points = points,
                topServer = servers.value.firstOrNull { it.id == (store.state.value.lastServer ?: "de-vip-01") },
                averageSpeedBps = if (sub.used.value == 0L) null else 3_400_000,
                deviceDown = Bytes((points.sumOf { it.down.value } * device).toLong()),
                deviceUp = Bytes((points.sumOf { it.up.value } * device).toLong()),
                daysUntilEmpty = if (sub.usable) TrafficForecast.daysUntilEmpty(sub.remaining.value, current) else null,
            ),
        )
    }

    /** Thirty days that look like a person's, and whose current period adds up to what the server counted. */
    private fun dailyUsage(sub: Subscription, now: Long): List<UsagePoint> {
        val random = Random(sub.id.hashCode())
        val today = now / DAY
        val inPeriod = ((now - sub.startsAt) / DAY).toInt().coerceIn(0, 29) + 1
        val shape = List(30) { 0.45 + random.nextDouble() * 1.1 }
        val sum = shape.takeLast(inPeriod).sum()
        val scale = if (sub.used.value == 0L) 0.0 else sub.used.value / sum
        return shape.mapIndexed { i, k ->
            val total = (k * scale).toLong()
            val up = (total * (0.09 + random.nextDouble() * 0.07)).toLong()
            UsagePoint((today - 29 + i) * DAY, Bytes(total - up), Bytes(up), if (total == 0L) 0 else (70 + k * 190).toInt())
        }
    }

    private fun hourly(day: UsagePoint, now: Long): List<UsagePoint> {
        val start = now / DAY * DAY
        val hours = ((now - start) / HOUR).toInt() + 1
        val random = Random(start)
        val shape = List(hours) { h -> (if (h in 1..6) 0.1 else 1.0) * (0.3 + random.nextDouble()) }
        val sum = shape.sum()
        return shape.mapIndexed { h, k ->
            UsagePoint(start + h * HOUR, Bytes((day.down.value * k / sum).toLong()), Bytes((day.up.value * k / sum).toLong()), (day.connectedMinutes * k / sum).toInt().coerceAtMost(60))
        }
    }
}

class DemoNotices(private val store: DemoStore) : NoticeRepository {
    override val notices: StateFlow<List<Notice>> = store.view { s -> s.notices.sortedByDescending { it.at } }
    override fun markRead(id: String) = store.update { s -> s.copy(notices = s.notices.map { if (it.id == id) it.copy(read = true) else it }) }
    override fun markAllRead() = store.update { s -> s.copy(notices = s.notices.map { it.copy(read = true) }) }
}
