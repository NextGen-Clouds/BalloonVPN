package com.balloonvpn.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.balloonvpn.core.designsystem.component.Overlay
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Outcome
import com.balloonvpn.core.model.ConnectionMode
import com.balloonvpn.core.model.PaymentMethod
import com.balloonvpn.core.model.PaymentState
import com.balloonvpn.core.model.Quality
import com.balloonvpn.core.model.Reach
import com.balloonvpn.core.model.SubscriptionState
import com.balloonvpn.core.model.Tier

@get:StringRes
val Failure.words: Int
    get() = when (this) {
        Failure.OFFLINE -> R.string.fail_offline
        Failure.TIMEOUT -> R.string.fail_timeout
        Failure.SERVER -> R.string.fail_server
        Failure.MAINTENANCE -> R.string.fail_maintenance
        Failure.INVALID_PHONE -> R.string.fail_phone
        Failure.INVALID_EMAIL -> R.string.fail_email
        Failure.WRONG_CODE -> R.string.fail_code
        Failure.INVALID_LINK -> R.string.fail_link
        Failure.UNKNOWN_LINK -> R.string.fail_unknown_link
        Failure.INVALID_CODE -> R.string.fail_coupon
        Failure.USED_CODE -> R.string.fail_used
        Failure.NOT_ENOUGH_COINS -> R.string.fail_coins
        Failure.NOT_ENOUGH_BALANCE -> R.string.fail_balance
        Failure.OUT_OF_STOCK -> R.string.fail_stock
        Failure.ALREADY_CLAIMED -> R.string.fail_claimed
        Failure.SIGN_IN_REQUIRED -> R.string.fail_sign_in
    }

/** Says what went wrong, or runs [good] with the answer. */
inline fun <T> Outcome<T>.tell(overlay: Overlay, format: Format, good: (T) -> Unit = {}) = when (this) {
    is Outcome.Ok -> good(value)
    is Outcome.Fail -> overlay.show(format.resources.getString(reason.words), ToastKind.BAD)
}

@get:StringRes
val Tier.words: Int
    get() = when (this) {
        Tier.VIP -> R.string.tier_vip
        Tier.ECONOMIC -> R.string.tier_economic
        Tier.DEDICATED -> R.string.tier_dedicated
    }

@get:StringRes
val Tier.subscriptionWords: Int
    get() = when (this) {
        Tier.VIP -> R.string.sub_vip
        Tier.ECONOMIC -> R.string.sub_economic
        Tier.DEDICATED -> R.string.sub_dedicated
    }

@get:StringRes
val SubscriptionState.words: Int
    get() = when (this) {
        SubscriptionState.ACTIVE -> R.string.state_active
        SubscriptionState.EXPIRED -> R.string.state_expired
        SubscriptionState.LIMITED -> R.string.state_limited
        SubscriptionState.DISABLED -> R.string.state_disabled
        SubscriptionState.PENDING_ACTIVATION -> R.string.state_pending
        SubscriptionState.TRAFFIC_FINISHED -> R.string.state_no_traffic
    }

val SubscriptionState.color: Color
    @Composable get() = when (this) {
        SubscriptionState.ACTIVE -> Balloon.colors.success
        SubscriptionState.LIMITED, SubscriptionState.PENDING_ACTIVATION -> Balloon.colors.gold
        SubscriptionState.DISABLED -> Balloon.colors.text2
        else -> Balloon.colors.error
    }

@get:StringRes
val Quality.words: Int
    get() = when (this) {
        Quality.EXCELLENT -> R.string.quality_excellent
        Quality.GOOD -> R.string.quality_good
        Quality.FAIR -> R.string.quality_fair
        Quality.POOR -> R.string.quality_poor
        Quality.UNKNOWN -> R.string.quality_unknown
    }

val Quality.color: Color
    @Composable get() = when (this) {
        Quality.EXCELLENT, Quality.GOOD -> Balloon.colors.success
        Quality.FAIR -> Balloon.colors.gold
        Quality.POOR -> Balloon.colors.error
        Quality.UNKNOWN -> Balloon.colors.text3
    }

@get:StringRes
val Reach.words: Int
    get() = when (this) {
        Reach.ONLINE -> R.string.reach_online
        Reach.MAINTENANCE -> R.string.reach_maintenance
        Reach.OFFLINE -> R.string.reach_offline
        Reach.UNKNOWN -> R.string.reach_unknown
    }

val Reach.color: Color
    @Composable get() = when (this) {
        Reach.ONLINE -> Balloon.colors.success
        Reach.MAINTENANCE -> Balloon.colors.gold
        Reach.OFFLINE -> Balloon.colors.error
        Reach.UNKNOWN -> Balloon.colors.text3
    }

@get:StringRes
val ConnectionMode.words: Int
    get() = when (this) {
        ConnectionMode.SMART -> R.string.mode_smart
        ConnectionMode.GAMING -> R.string.mode_gaming
        ConnectionMode.STREAMING -> R.string.mode_streaming
        ConnectionMode.DOWNLOAD -> R.string.mode_download
        ConnectionMode.BATTERY -> R.string.mode_battery
        ConnectionMode.ROUTING -> R.string.mode_routing
        ConnectionMode.MANUAL -> R.string.mode_manual
    }

val ConnectionMode.icon: ImageVector
    get() = when (this) {
        ConnectionMode.SMART -> BalloonIcons.Sparkle
        ConnectionMode.GAMING -> BalloonIcons.Gamepad
        ConnectionMode.STREAMING -> BalloonIcons.Play
        ConnectionMode.DOWNLOAD -> BalloonIcons.Download
        ConnectionMode.BATTERY -> BalloonIcons.Battery
        ConnectionMode.ROUTING -> BalloonIcons.Route
        ConnectionMode.MANUAL -> BalloonIcons.Sliders
    }

@get:StringRes
val PaymentMethod.words: Int
    get() = when (this) {
        PaymentMethod.GATEWAY -> R.string.method_gateway
        PaymentMethod.WALLET -> R.string.method_wallet
        PaymentMethod.CARD_TRANSFER -> R.string.method_card
        PaymentMethod.CRYPTO -> R.string.method_crypto
    }

val PaymentMethod.icon: ImageVector
    get() = when (this) {
        PaymentMethod.GATEWAY -> BalloonIcons.Globe
        PaymentMethod.WALLET -> BalloonIcons.Wallet
        PaymentMethod.CARD_TRANSFER -> BalloonIcons.Card
        PaymentMethod.CRYPTO -> BalloonIcons.Coin
    }

@get:StringRes
val PaymentState.words: Int
    get() = when (this) {
        PaymentState.PENDING -> R.string.pay_pending
        PaymentState.PROCESSING -> R.string.pay_processing
        PaymentState.SUCCESSFUL -> R.string.pay_successful
        PaymentState.FAILED -> R.string.pay_failed
        PaymentState.CANCELLED -> R.string.pay_cancelled
        PaymentState.REFUNDED -> R.string.pay_refunded
    }

val PaymentState.color: Color
    @Composable get() = when (this) {
        PaymentState.SUCCESSFUL -> Balloon.colors.success
        PaymentState.FAILED -> Balloon.colors.error
        PaymentState.PENDING, PaymentState.PROCESSING -> Balloon.colors.gold
        else -> Balloon.colors.text2
    }
