package com.balloonvpn.core.domain

import com.balloonvpn.core.model.AppRelease
import com.balloonvpn.core.model.Article
import com.balloonvpn.core.model.BuddyLook
import com.balloonvpn.core.model.CheckoutOptions
import com.balloonvpn.core.model.Club
import com.balloonvpn.core.model.Device
import com.balloonvpn.core.model.InstalledApp
import com.balloonvpn.core.model.LoginSession
import com.balloonvpn.core.model.Message
import com.balloonvpn.core.model.NetworkStatus
import com.balloonvpn.core.model.Notice
import com.balloonvpn.core.model.Order
import com.balloonvpn.core.model.OrderPurpose
import com.balloonvpn.core.model.PaymentMethod
import com.balloonvpn.core.model.Plan
import com.balloonvpn.core.model.Profile
import com.balloonvpn.core.model.Quote
import com.balloonvpn.core.model.Referral
import com.balloonvpn.core.model.Reward
import com.balloonvpn.core.model.Session
import com.balloonvpn.core.model.Settings
import com.balloonvpn.core.model.Subscription
import com.balloonvpn.core.model.Ticket
import com.balloonvpn.core.model.TicketTopic
import com.balloonvpn.core.model.Toman
import com.balloonvpn.core.model.UsageRange
import com.balloonvpn.core.model.UsageReport
import com.balloonvpn.core.model.Wallet
import com.balloonvpn.core.model.WardrobeItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/*
 * Everything the interface needs from the Balloon backend. A screen depends on these and on
 * nothing behind them, so the demo data can be replaced without touching a screen.
 * PasarGuard is never called from the app: it sits behind the Balloon API.
 */

interface SessionRepository {
    /** Loading until the saved session has been read. It is read from the phone, never from the network. */
    val session: StateFlow<Load<Session?>>
    suspend fun requestPhoneCode(phone: String): Outcome<Unit>
    suspend fun confirmPhone(phone: String, code: String): Outcome<Unit>
    suspend fun requestEmailCode(email: String): Outcome<Unit>
    suspend fun confirmEmail(email: String, code: String): Outcome<Unit>
    suspend fun signInWithTelegram(): Outcome<Unit>

    /** Opens the one subscription the link belongs to. It does not open the account. */
    suspend fun openSubscriptionLink(link: String): Outcome<Unit>
    suspend fun continueAsGuest(): Outcome<Unit>
    suspend fun startTrial(): Outcome<Unit>
    val trialAvailable: StateFlow<Boolean>
    val loginSessions: Flow<List<LoginSession>>
    suspend fun endLoginSession(id: String): Outcome<Unit>
    suspend fun endAllOtherSessions(): Outcome<Unit>
    suspend fun signOut(everywhere: Boolean = false): Outcome<Unit>
    suspend fun deleteAccount(): Outcome<Unit>
}

interface AccountRepository {
    val profile: StateFlow<Profile?>
    suspend fun save(firstName: String, lastName: String, email: String, birthday: String): Outcome<Unit>
    suspend fun requestPhoneChange(phone: String): Outcome<Unit>
    suspend fun confirmPhoneChange(phone: String, code: String): Outcome<Unit>
    suspend fun linkTelegram(): Outcome<Unit>
}

interface SubscriptionRepository {
    val subscriptions: StateFlow<Load<List<Subscription>>>
    val activeId: StateFlow<String?>
    fun activate(id: String)
    suspend fun refresh(): Outcome<Unit>
    suspend fun rename(id: String, name: String): Outcome<Unit>
    suspend fun rotateLink(id: String): Outcome<Unit>
    fun devices(id: String): Flow<List<Device>>
    suspend fun removeDevice(id: String): Outcome<Unit>
    suspend fun renameDevice(id: String, name: String): Outcome<Unit>
    suspend fun usage(id: String, range: UsageRange): Outcome<UsageReport>
}

interface StoreRepository {
    val plans: StateFlow<Load<List<Plan>>>

    /** The ways to pay that the backend has switched on. */
    val methods: StateFlow<List<PaymentMethod>>
    val orders: Flow<List<Order>>
    suspend fun refresh(): Outcome<Unit>
    suspend fun quote(purpose: OrderPurpose, options: CheckoutOptions): Outcome<Quote>

    /** [requestKey] names one press of the pay button. Sending it twice returns the same order. */
    suspend fun placeOrder(purpose: OrderPurpose, options: CheckoutOptions, requestKey: String): Outcome<Order>
    fun order(id: String): Flow<Order?>

    /** Asks the backend again. Used on the way back from the bank and after the network returns. */
    suspend fun refreshOrder(id: String): Outcome<Order>
    suspend fun cancelOrder(id: String): Outcome<Unit>
}

interface WalletRepository {
    val wallet: StateFlow<Load<Wallet>>
    suspend fun redeemGift(code: String): Outcome<Toman>
}

interface ClubRepository {
    val club: StateFlow<Load<Club>>
    val coins: StateFlow<Int>
    suspend fun claimDaily(): Outcome<Int>
    suspend fun claimMission(id: String): Outcome<Int>
    suspend fun redeem(rewardId: String): Outcome<Reward>
    val referral: StateFlow<Load<Referral>>
}

interface WardrobeRepository {
    val items: StateFlow<List<WardrobeItem>>
    val look: StateFlow<BuddyLook>
    suspend fun buy(itemId: String): Outcome<Unit>
    suspend fun wear(look: BuddyLook): Outcome<Unit>
}

interface SupportRepository {
    val articles: StateFlow<List<Article>>
    val tickets: StateFlow<List<Ticket>>
    val chat: StateFlow<List<Message>>
    val agentTyping: StateFlow<Boolean>
    suspend fun openTicket(title: String, topic: TicketTopic, text: String, subscription: String?, hasImage: Boolean): Outcome<Ticket>
    suspend fun reply(ticketId: String, text: String): Outcome<Unit>
    suspend fun closeTicket(ticketId: String): Outcome<Unit>
    suspend fun say(text: String): Outcome<Unit>
    val status: StateFlow<Load<NetworkStatus>>
    suspend fun refreshStatus(): Outcome<Unit>
}

interface NoticeRepository {
    val notices: StateFlow<List<Notice>>
    fun markRead(id: String)
    fun markAllRead()
}

interface SettingsRepository {
    val settings: StateFlow<Settings>
    fun update(change: (Settings) -> Settings)
}

/** The lock on the app itself. The PIN never leaves the phone and is not stored readably. */
interface AppLock {
    val locked: StateFlow<Boolean>

    /** After several wrong tries, the time (in epoch milliseconds) when the next one counts. */
    val retryAt: StateFlow<Long>
    suspend fun setPin(pin: String)
    suspend fun clearPin()
    suspend fun unlock(pin: String): Boolean
    fun unlockWithBiometric()
    fun lock()
}

interface PhoneApps {
    suspend fun installed(): List<InstalledApp>
}

interface ReleaseRepository {
    val currentVersion: String

    /** Null when the installed version is the newest. */
    suspend fun check(): Outcome<AppRelease?>
}

enum class CheckStep { INTERNET, SUBSCRIPTION, TRAFFIC, SERVERS, DNS, PERMISSION, TUNNEL, BACKGROUND, PROFILE, ADVICE }

enum class CheckResult { WAITING, RUNNING, GOOD, WARNING, BAD, SKIPPED }

enum class Remedy { NONE, CONNECT_SUGGESTED, RENEW, BUY_TRAFFIC, OPEN_NETWORK, ALLOW_VPN, ALLOW_BACKGROUND, CONTACT_SUPPORT, CHOOSE_PLAN }

data class DoctorReport(
    val steps: Map<CheckStep, CheckResult>,
    val finished: Boolean,
    val remedy: Remedy = Remedy.NONE,
    val problemCountry: com.balloonvpn.core.model.Country? = null,
    /** Set only when that server answered. */
    val suggested: com.balloonvpn.core.model.Server? = null,
)

interface ConnectionDoctor {
    fun examine(): Flow<DoctorReport>

    /** The text that would be sent, for the user to read first. It holds no key, link or address. */
    fun report(report: DoctorReport): String
    suspend fun send(report: String): Outcome<Unit>
}
