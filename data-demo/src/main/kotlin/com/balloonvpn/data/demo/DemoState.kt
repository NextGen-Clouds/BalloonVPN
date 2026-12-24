package com.balloonvpn.data.demo

import com.balloonvpn.core.model.ActivationState
import com.balloonvpn.core.model.Article
import com.balloonvpn.core.model.BuddyLook
import com.balloonvpn.core.model.Bytes
import com.balloonvpn.core.model.CoinEntry
import com.balloonvpn.core.model.DAY
import com.balloonvpn.core.model.Device
import com.balloonvpn.core.model.HOUR
import com.balloonvpn.core.model.Incident
import com.balloonvpn.core.model.Level
import com.balloonvpn.core.model.LocalText
import com.balloonvpn.core.model.LoginSession
import com.balloonvpn.core.model.Message
import com.balloonvpn.core.model.Mission
import com.balloonvpn.core.model.Notice
import com.balloonvpn.core.model.NoticeKind
import com.balloonvpn.core.model.Order
import com.balloonvpn.core.model.OrderPurpose
import com.balloonvpn.core.model.PaymentMethod
import com.balloonvpn.core.model.PaymentState
import com.balloonvpn.core.model.Plan
import com.balloonvpn.core.model.Profile
import com.balloonvpn.core.model.Quote
import com.balloonvpn.core.model.ReferralEntry
import com.balloonvpn.core.model.Reward
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerChoice
import com.balloonvpn.core.model.Session
import com.balloonvpn.core.model.Settings
import com.balloonvpn.core.model.StatusComponent
import com.balloonvpn.core.model.Subscription
import com.balloonvpn.core.model.SubscriptionState
import com.balloonvpn.core.model.Ticket
import com.balloonvpn.core.model.TicketState
import com.balloonvpn.core.model.TicketTopic
import com.balloonvpn.core.model.Tier
import com.balloonvpn.core.model.Toman
import com.balloonvpn.core.model.TransactionType
import com.balloonvpn.core.model.WalletTransaction
import com.balloonvpn.core.model.WardrobeItem
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/** Everything the demo remembers. It plays the part of the backend's database and is saved on the phone. */
@Serializable
data class DemoState(
    val settings: Settings = Settings(),
    val session: Session? = null,
    val profile: Profile? = null,
    val subscriptions: List<Subscription> = emptyList(),
    val activeSubscription: String? = null,
    val devices: List<Device> = emptyList(),
    val loginSessions: List<LoginSession> = emptyList(),
    val favorites: Set<String> = setOf("de-vip-01"),
    val choice: ServerChoice = ServerChoice.Auto,
    val lastServer: String? = null,
    val permitted: Boolean = false,
    val trialUsed: Boolean = false,
    val balance: Toman = Toman(0),
    val transactions: List<WalletTransaction> = emptyList(),
    val orders: List<Order> = emptyList(),
    /** Which button press made which order, so a repeated one makes nothing new. */
    val orderKeys: Map<String, String> = emptyMap(),
    val usedGifts: Set<String> = emptySet(),
    val usedCoupons: Set<String> = emptySet(),
    val clubCoupon: Boolean = false,
    val coins: Int = 0,
    val points: Int = 0,
    val streak: Int = 0,
    val lastClaimDay: Long? = null,
    val missions: List<Mission> = emptyList(),
    val coinHistory: List<CoinEntry> = emptyList(),
    val soldRewards: Map<String, Int> = emptyMap(),
    val owned: Set<String> = setOf("classic"),
    val look: BuddyLook = BuddyLook(),
    val notices: List<Notice> = emptyList(),
    val tickets: List<Ticket> = emptyList(),
    val chat: List<Message> = emptyList(),
    val referrals: List<ReferralEntry> = emptyList(),
    val invited: Int = 0,
    val nextId: Int = 1,
)

internal val demoJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
    allowStructuredMapKeys = true
}

@Serializable
class Catalog(
    val plans: List<Plan>,
    val extraTrafficPerGb: Long,
    /** Toman that one coin takes off. */
    val coinValue: Long,
    val maxCoinShare: Double,
    val coupons: Map<String, Int>,
    val giftCodes: Map<String, Long>,
)

@Serializable
class ClubRules(
    val daily: List<Int>,
    val levels: Map<Level, Int>,
    val levelCoins: Map<Level, Int>,
    val missions: List<Mission>,
    val rewards: List<Reward>,
)

/** The demo's content. It is read from assets/demo, so no price and no server is written in code. */
class DemoContent(private val read: (String) -> String) {
    val servers: List<Server> by lazy { demoJson.decodeFromString(read("servers")) }
    val catalog: Catalog by lazy { demoJson.decodeFromString(read("catalog")) }
    val club: ClubRules by lazy { demoJson.decodeFromString(read("club")) }
    val wardrobe: List<WardrobeItem> by lazy { demoJson.decodeFromString(read("wardrobe")) }
    val articles: List<Article> by lazy { demoJson.decodeFromString(read("articles")) }
    private val account by lazy { tree("account") }
    private val support by lazy { tree("support") }
    private val status by lazy { tree("status") }

    val referralCode get() = account["referral"]["code"].text
    val referralLink get() = account["referral"]["link"].text
    val referralCoins get() = account["referral"]["coins"].jsonPrimitive.int
    val referralRules get() = account["referral"]["rules"].jsonArray.map { it.local }
    val chatAnswers get() = support["answers"].jsonArray.map { it.local }
    val statusComponents: List<StatusComponent> get() = demoJson.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(StatusComponent.serializer()), status["components"])

    fun incidents(now: Long) = status["incidents"].jsonArray.map {
        val o = it.jsonObject
        Incident(
            id = it["id"].text, title = it["title"].local, body = it["body"].local,
            startedAt = now - it["started"].jsonPrimitive.long * HOUR,
            resolvedAt = o["resolved"]?.let { r -> now - r.jsonPrimitive.long * HOUR },
            estimatedEnd = o["eta"]?.let { e -> now + e.jsonPrimitive.long * HOUR },
            planned = o["planned"]?.jsonPrimitive?.boolean ?: false,
        )
    }

    fun chat(now: Long) = support["chat"].jsonArray.mapIndexed { i, m -> message("c$i", m.jsonArray, now) }

    /** The account of an existing customer, with a service in every state that matters. */
    fun existingCustomer(base: DemoState, now: Long): DemoState {
        val p = account["profile"]
        val club = tree("club")
        return base.copy(
            profile = Profile(
                id = p["id"].text, firstName = p["firstName"].text, lastName = p["lastName"].text, phone = p["phone"].text,
                email = p["email"].text.ifEmpty { null }, telegram = p["telegram"].text,
                joinedAt = now - p["joinedDaysAgo"].jsonPrimitive.long * DAY, vip = p["vip"].jsonPrimitive.boolean,
            ),
            subscriptions = account["subscriptions"].jsonArray.map {
                val id = it["id"].text
                Subscription(
                    id = id, name = it["name"].text, tier = Tier.valueOf(it["tier"].text),
                    total = Bytes.gb(it["totalGb"].jsonPrimitive.double), used = Bytes.gb(it["usedGb"].jsonPrimitive.double),
                    startsAt = now - it["startedDaysAgo"].jsonPrimitive.long * DAY,
                    expiresAt = now + it["daysLeft"].jsonPrimitive.long * DAY - 2 * HOUR,
                    state = SubscriptionState.valueOf(it["state"].text), deviceLimit = it["deviceLimit"].jsonPrimitive.int, link = link(id, 1),
                )
            },
            activeSubscription = account["subscriptions"].jsonArray.first()["id"].text,
            devices = account["devices"].jsonArray.mapIndexed { i, d ->
                val r = d.jsonArray
                Device("d$i", r[0].text, r[1].text, r[2].text, now - r[3].jsonPrimitive.long * HOUR, r[4].jsonPrimitive.boolean, r[5].jsonPrimitive.boolean)
            },
            loginSessions = account["sessions"].jsonArray.mapIndexed { i, s ->
                val r = s.jsonArray
                LoginSession("s$i", r[0].text, r[1].local, now - r[2].jsonPrimitive.long * HOUR, r[3].jsonPrimitive.boolean)
            },
            orders = account["orders"].jsonArray.mapIndexed { i, o ->
                val r = o.jsonArray
                val plan = catalog.plans.first { it.id == r[0].text }
                val method = PaymentMethod.valueOf(r[1].text)
                val at = now - r[2].jsonPrimitive.long * HOUR
                val byWallet = if (method == PaymentMethod.WALLET) plan.price else Toman(0)
                val quote = Quote(
                    OrderPurpose.NewService(plan.id), plan.traffic, plan.months, plan.tier, plan.originalPrice ?: plan.price, Toman((plan.originalPrice ?: plan.price).amount - plan.price.amount),
                    walletUsed = byWallet, payable = Toman(plan.price.amount - byWallet.amount), coinsEarned = plan.coins,
                )
                val payment = PaymentState.valueOf(r[3].text)
                Order("ORD-${2481 - i * 137}", quote, method, payment, if (payment == PaymentState.SUCCESSFUL) ActivationState.ACTIVE else ActivationState.WAITING, at, at + 40_000, r[4].jsonPrimitive.contentOrNull)
            },
            balance = Toman(account["wallet"]["balance"].jsonPrimitive.long),
            transactions = account["wallet"]["transactions"].jsonArray.mapIndexed { i, t ->
                val r = t.jsonArray
                WalletTransaction("TX-${9120 - i * 7}", TransactionType.valueOf(r[0].text), Toman(r[1].jsonPrimitive.long), Toman(r[2].jsonPrimitive.long), now - r[4].jsonPrimitive.long * HOUR, r[3].local)
            },
            coins = account["coins"].jsonPrimitive.int, points = account["points"].jsonPrimitive.int, streak = account["streak"].jsonPrimitive.int,
            lastClaimDay = now / DAY - 1,
            missions = this.club.missions,
            coinHistory = club["history"].jsonArray.mapIndexed { i, h ->
                val r = h.jsonArray
                CoinEntry("h$i", LocalText(r[0].text, r[1].text), r[2].jsonPrimitive.int, now - r[3].jsonPrimitive.long * HOUR)
            },
            owned = wardrobe.filter { it.access == com.balloonvpn.core.model.ItemAccess.OWNED }.map { it.id }.toSet(),
            notices = notices(now),
            tickets = support["tickets"].jsonArray.map { t ->
                Ticket(
                    id = t["id"].text, title = t["title"].local, topic = TicketTopic.valueOf(t["topic"].text), state = TicketState.valueOf(t["state"].text),
                    createdAt = now - t["hoursAgo"].jsonPrimitive.long * HOUR, subscriptionName = t.jsonObject["subscriptionName"]?.text,
                    messages = t["messages"].jsonArray.mapIndexed { i, m -> message("m$i", m.jsonArray, now) },
                )
            },
            chat = chat(now),
            referrals = account["referral"]["entries"].jsonArray.mapIndexed { i, e ->
                val r = e.jsonArray
                ReferralEntry("r$i", r[0].text, now - r[2].jsonPrimitive.long * HOUR, r[3].jsonPrimitive.boolean, r[4].jsonPrimitive.int)
            },
            invited = account["referral"]["invited"].jsonPrimitive.int,
        )
    }

    /** An account that was opened a moment ago. */
    fun newCustomer(base: DemoState, now: Long, phone: String?, email: String?) = base.copy(
        profile = Profile("BLN-${50_000 + (now % 9_999)}", "", "", phone, email, null, now, vip = false),
        missions = club.missions.map { it.copy(progress = 0, claimed = false) },
        chat = chat(now),
        loginSessions = existingCustomer(base, now).loginSessions.filter { it.current },
        lastClaimDay = null,
    )

    private fun notices(now: Long) = tree("notices").jsonArray.mapIndexed { i, n ->
        Notice("n$i", NoticeKind.valueOf(n["kind"].text), n["title"].local, n["body"].local, now - (n["hoursAgo"].jsonPrimitive.double * HOUR).toLong(), n["read"].jsonPrimitive.boolean)
    }

    private fun message(id: String, r: JsonArray, now: Long) =
        Message(id, r[0].jsonPrimitive.boolean, LocalText(r[1].text, r[2].text), now - (r[3].jsonPrimitive.double * HOUR).toLong())

    private fun tree(name: String): JsonElement = demoJson.parseToJsonElement(read(name))
    private operator fun JsonElement.get(key: String): JsonElement = jsonObject.getValue(key)
    private val JsonElement.text get() = jsonPrimitive.content
    private val JsonElement.local get() = LocalText(this["fa"].text, this["en"].text)

    companion object {
        /** Not a working address: example.com is reserved for examples. */
        fun link(subscriptionId: String, version: Int) =
            "https://example.com/sub/${subscriptionId.lowercase().removePrefix("sub-")}-demo$version"
    }
}
