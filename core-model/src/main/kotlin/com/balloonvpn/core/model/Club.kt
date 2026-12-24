package com.balloonvpn.core.model

import kotlinx.serialization.Serializable

enum class Level { ROOKIE, EXPLORER, PILOT, CAPTAIN, LEGEND }

data class LevelProgress(val level: Level, val points: Int, val floor: Int, val next: Int?) {
    val fraction: Float get() = next?.let { ((points - floor).toFloat() / (it - floor)).coerceIn(0f, 1f) } ?: 1f
}

data class DailyReward(val day: Int, val coins: Int, val claimed: Boolean, val today: Boolean)

enum class MissionKind { DAILY, ONCE }

enum class MissionAction { CONNECT, PROFILE, STORE, REFERRAL, SPEED_TEST, WARDROBE, NONE }

@Serializable
data class Mission(
    val id: String,
    val title: LocalText,
    val coins: Int,
    val kind: MissionKind,
    val action: MissionAction,
    val progress: Int = 0,
    val goal: Int = 1,
    val claimed: Boolean = false,
) {
    val done: Boolean get() = progress >= goal
}

enum class RewardKind { TRAFFIC, DAYS, DISCOUNT, WALLET, OUTFIT, THEME, SEASONAL }

@Serializable
data class Reward(
    val id: String,
    val kind: RewardKind,
    val title: LocalText,
    val detail: LocalText,
    val cost: Int,
    /** Null when there is no limit. */
    val stock: Int? = null,
    val amount: Long = 0,
    val itemId: String? = null,
)

@Serializable
data class CoinEntry(val id: String, val title: LocalText, val amount: Int, val at: Long)

data class Club(
    val coins: Int,
    val progress: LevelProgress,
    val streak: Int,
    val week: List<DailyReward>,
    val missions: List<Mission>,
    val rewards: List<Reward>,
    val history: List<CoinEntry>,
    val levelCoins: Map<Level, Int>,
    /** The points each level starts at. */
    val levelFloors: Map<Level, Int>,
) {
    val canClaimToday: Boolean get() = week.any { it.today && !it.claimed }
}

enum class WardrobeSlot { OUTFIT, ACCESSORY, OCCASION }

enum class Rarity { COMMON, RARE, EPIC, SEASONAL }

enum class ItemAccess { OWNED, FOR_SALE, MISSION, VIP_ONLY, OUT_OF_SEASON }

@Serializable
data class WardrobeItem(
    val id: String,
    val slot: WardrobeSlot,
    val name: LocalText,
    val rarity: Rarity,
    val price: Int? = null,
    /** How to get it, in words, when it is not simply for sale. */
    val condition: LocalText? = null,
    val access: ItemAccess,
)

@Serializable
data class BuddyLook(val outfit: String = "classic", val accessory: String? = null, val occasion: String? = null)

@Serializable
data class ReferralEntry(val id: String, val name: String, val joinedAt: Long, val bought: Boolean, val coins: Int)

data class Referral(
    val code: String,
    val link: String,
    val invited: Int,
    val entries: List<ReferralEntry>,
    val coinsPerFriend: Int,
    val rules: List<LocalText>,
) {
    val joined get() = entries.size
    val purchases get() = entries.count { it.bought }
    val earned get() = entries.sumOf { it.coins }
}
