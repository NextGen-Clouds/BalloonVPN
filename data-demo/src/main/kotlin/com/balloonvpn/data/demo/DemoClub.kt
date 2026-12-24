package com.balloonvpn.data.demo

import com.balloonvpn.core.domain.ClubRepository
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.Outcome
import com.balloonvpn.core.domain.WardrobeRepository
import com.balloonvpn.core.domain.ok
import com.balloonvpn.core.model.BuddyLook
import com.balloonvpn.core.model.Bytes
import com.balloonvpn.core.model.Club
import com.balloonvpn.core.model.CoinEntry
import com.balloonvpn.core.model.DAY
import com.balloonvpn.core.model.DailyReward
import com.balloonvpn.core.model.ItemAccess
import com.balloonvpn.core.model.Level
import com.balloonvpn.core.model.LevelProgress
import com.balloonvpn.core.model.LocalText
import com.balloonvpn.core.model.Referral
import com.balloonvpn.core.model.Reward
import com.balloonvpn.core.model.RewardKind
import com.balloonvpn.core.model.SubscriptionState
import com.balloonvpn.core.model.Toman
import com.balloonvpn.core.model.TransactionType
import com.balloonvpn.core.model.WalletTransaction
import com.balloonvpn.core.model.WardrobeItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.TimeZone

class DemoClub(private val store: DemoStore) : ClubRepository {
    private val rules get() = store.content.club

    override val coins: StateFlow<Int> = store.view { it.coins }

    override val club: StateFlow<Load<Club>> = combine(store.loaded, store.state) { loaded, s ->
        if (!loaded) return@combine Load.Loading
        val today = today()
        val claimedToday = s.lastClaimDay == today
        val streak = if (claimedToday || s.lastClaimDay == today - 1) s.streak else 0
        val done = if (claimedToday) (streak - 1) % 7 + 1 else streak % 7
        Load.Ready(
            Club(
                coins = s.coins, progress = progress(s.points), streak = streak,
                week = rules.daily.mapIndexed { i, coins -> DailyReward(i + 1, coins, claimed = i < done, today = i == if (claimedToday) done - 1 else done) },
                missions = s.missions,
                rewards = rules.rewards.map { r -> r.copy(stock = r.stock?.minus(s.soldRewards[r.id] ?: 0)) },
                history = s.coinHistory, levelCoins = rules.levelCoins, levelFloors = rules.levels,
            ),
        )
    }.stateIn(store.scope, SharingStarted.Eagerly, Load.Loading)

    override val referral: StateFlow<Load<Referral>> = combine(store.loaded, store.state) { loaded, s ->
        if (!loaded) return@combine Load.Loading
        val c = store.content
        Load.Ready(Referral(c.referralCode, c.referralLink, s.invited, s.referrals, c.referralCoins, c.referralRules))
    }.stateIn(store.scope, SharingStarted.Eagerly, Load.Loading)

    override suspend fun claimDaily(): Outcome<Int> = store.request(300) {
        val today = today()
        val s = store.state.value
        if (s.lastClaimDay == today) return@request Outcome.Fail(Failure.ALREADY_CLAIMED)
        val streak = if (s.lastClaimDay == today - 1) s.streak + 1 else 1
        val coins = rules.daily[(streak - 1) % 7]
        earn(coins, LocalText("ورود روزانه", "Daily check-in")) { it.copy(streak = streak, lastClaimDay = today) }
        Outcome.Ok(coins)
    }

    override suspend fun claimMission(id: String): Outcome<Int> = store.request(300) {
        val m = store.state.value.missions.firstOrNull { it.id == id }
        if (m == null || !m.done || m.claimed) return@request Outcome.Fail(Failure.ALREADY_CLAIMED)
        earn(m.coins, m.title) { s -> s.copy(missions = s.missions.map { if (it.id == id) it.copy(claimed = true) else it }) }
        Outcome.Ok(m.coins)
    }

    override suspend fun redeem(rewardId: String): Outcome<Reward> = store.request(500) {
        val s = store.state.value
        val r = rules.rewards.first { it.id == rewardId }
        val left = r.stock?.minus(s.soldRewards[r.id] ?: 0)
        val active = s.subscriptions.firstOrNull { it.id == s.activeSubscription }
        when {
            s.coins < r.cost -> return@request Outcome.Fail(Failure.NOT_ENOUGH_COINS)
            left == 0 -> return@request Outcome.Fail(Failure.OUT_OF_STOCK)
            r.itemId != null && r.itemId in s.owned -> return@request Outcome.Fail(Failure.ALREADY_CLAIMED)
            r.kind in setOf(RewardKind.TRAFFIC, RewardKind.DAYS) && active == null -> return@request Outcome.Fail(Failure.SIGN_IN_REQUIRED)
        }
        earn(-r.cost, r.title) { st ->
            val sold = st.copy(soldRewards = st.soldRewards + (r.id to (st.soldRewards[r.id] ?: 0) + 1))
            when (r.kind) {
                RewardKind.TRAFFIC -> sold.copy(subscriptions = sold.subscriptions.map {
                    if (it.id == st.activeSubscription) it.copy(total = it.total + Bytes.gb(r.amount.toInt()), state = if (it.state == SubscriptionState.TRAFFIC_FINISHED) SubscriptionState.ACTIVE else it.state) else it
                })
                RewardKind.DAYS -> sold.copy(subscriptions = sold.subscriptions.map { if (it.id == st.activeSubscription) it.copy(expiresAt = it.expiresAt + r.amount * DAY) else it })
                RewardKind.DISCOUNT -> sold.copy(clubCoupon = true)
                RewardKind.WALLET -> {
                    val balance = sold.balance + Toman(r.amount)
                    sold.copy(balance = balance, transactions = listOf(WalletTransaction("TX-C${sold.transactions.size}", TransactionType.REWARD, Toman(r.amount), balance, store.clock.now(), r.title)) + sold.transactions)
                }
                else -> sold.copy(owned = sold.owned + r.itemId!!)
            }
        }
        Outcome.Ok(r)
    }

    private fun earn(coins: Int, title: LocalText, also: (DemoState) -> DemoState) = store.update { s ->
        val now = store.clock.now()
        also(s).copy(
            coins = s.coins + coins, points = s.points + coins.coerceAtLeast(0),
            coinHistory = listOf(CoinEntry("c$now-${s.coinHistory.size}", title, coins, now)) + s.coinHistory,
        )
    }

    private fun progress(points: Int): LevelProgress {
        val level = Level.entries.last { points >= rules.levels.getValue(it) }
        val next = Level.entries.getOrNull(level.ordinal + 1)?.let(rules.levels::getValue)
        return LevelProgress(level, points, rules.levels.getValue(level), next)
    }

    /** Days turn over at midnight on the phone. */
    private fun today() = store.clock.now().let { (it + TimeZone.getDefault().getOffset(it)) / DAY }
}

class DemoWardrobe(private val store: DemoStore) : WardrobeRepository {
    override val items: StateFlow<List<WardrobeItem>> = store.view { s ->
        store.content.wardrobe.map { if (it.id in s.owned) it.copy(access = ItemAccess.OWNED) else if (it.access == ItemAccess.OWNED) it.copy(access = if (it.price != null) ItemAccess.FOR_SALE else ItemAccess.VIP_ONLY) else it }
    }
    override val look: StateFlow<BuddyLook> = store.view { it.look }

    override suspend fun buy(itemId: String): Outcome<Unit> = store.request(400) {
        val s = store.state.value
        val item = store.content.wardrobe.first { it.id == itemId }
        val price = item.price ?: return@request Outcome.Fail(Failure.OUT_OF_STOCK)
        if (itemId in s.owned) return@request ok()
        if (s.coins < price) return@request Outcome.Fail(Failure.NOT_ENOUGH_COINS)
        store.update {
            it.copy(coins = it.coins - price, owned = it.owned + itemId, coinHistory = listOf(CoinEntry("w-$itemId", item.name, -price, store.clock.now())) + it.coinHistory)
        }
        ok()
    }

    override suspend fun wear(look: BuddyLook): Outcome<Unit> {
        store.update { s -> s.copy(look = look, missions = s.missions.map { if (it.id == "dress") it.copy(progress = 1) else it }) }
        return ok()
    }
}
