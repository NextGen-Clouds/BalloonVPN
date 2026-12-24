package com.balloonvpn.core.model

import kotlinx.serialization.Serializable

enum class PlanBadge { BALLOON_PICK, POPULAR, BEST_VALUE, SPECIAL_OFFER }

@Serializable
data class Plan(
    val id: String,
    val tier: Tier,
    val months: Int,
    val traffic: Bytes,
    val price: Toman,
    val originalPrice: Toman? = null,
    val devices: Int,
    val countries: List<String>,
    val features: List<LocalText>,
    val coins: Int,
    val badge: PlanBadge? = null,
) {
    val discountPercent: Int
        get() = originalPrice?.takeIf { it > price }?.let { ((it.amount - price.amount) * 100 / it.amount).toInt() } ?: 0
    val pricePerGb: Toman get() = Toman((price.amount / traffic.gigabytes).toLong())
}

enum class PaymentMethod { GATEWAY, WALLET, CARD_TRANSFER, CRYPTO }

enum class PaymentState { PENDING, PROCESSING, SUCCESSFUL, FAILED, CANCELLED, REFUNDED }

/** Paying and switching the service on are separate steps, and are shown separately. */
enum class ActivationState { WAITING, ACTIVATING, ACTIVE, DELAYED }

@Serializable
sealed interface OrderPurpose {
    @Serializable
    data class NewService(val planId: String) : OrderPurpose

    @Serializable
    data class Renewal(val planId: String, val subscriptionId: String) : OrderPurpose

    @Serializable
    data class ExtraTraffic(val subscriptionId: String, val traffic: Bytes) : OrderPurpose

    @Serializable
    data class WalletTopUp(val amount: Toman) : OrderPurpose
}

/** What the backend says an order will cost. The app never works out a price itself. */
@Serializable
data class Quote(
    val purpose: OrderPurpose,
    val traffic: Bytes?,
    val months: Int?,
    val tier: Tier?,
    val original: Toman,
    val discount: Toman,
    val couponCode: String? = null,
    val couponDiscount: Toman = Toman(0),
    val coinsUsed: Int = 0,
    val coinDiscount: Toman = Toman(0),
    val walletUsed: Toman = Toman(0),
    val payable: Toman,
    val coinsEarned: Int,
) {
    /** What the order costs, wallet included. [payable] is only the part left for the bank. */
    val total: Toman get() = walletUsed + payable
}

data class CheckoutOptions(
    val coupon: String? = null,
    val useWallet: Boolean = false,
    val useCoins: Boolean = false,
    val method: PaymentMethod = PaymentMethod.GATEWAY,
)

@Serializable
data class Order(
    val id: String,
    val quote: Quote,
    val method: PaymentMethod,
    val payment: PaymentState,
    val activation: ActivationState,
    val createdAt: Long,
    val updatedAt: Long,
    val subscriptionId: String? = null,
    /** True when the answer from the bank has not reached us, so nobody may call it a failure. */
    val outcomeUnknown: Boolean = false,
)

enum class TransactionType { DEPOSIT, PURCHASE, RENEWAL, REFUND, REWARD, GIFT, ADJUSTMENT }

@Serializable
data class WalletTransaction(
    val id: String,
    val type: TransactionType,
    /** Positive adds to the balance. */
    val amount: Toman,
    val balanceAfter: Toman,
    val at: Long,
    val note: LocalText,
    val orderId: String? = null,
)

data class Wallet(val balance: Toman, val transactions: List<WalletTransaction>)
