package com.balloonvpn.core.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import com.balloonvpn.core.model.Bytes
import com.balloonvpn.core.model.OrderPurpose
import com.balloonvpn.core.model.Toman
import kotlinx.serialization.Serializable

enum class MainTab { HOME, SERVERS, STORE, CLUB, PROFILE }

/** Every place in the app. Features name where to go; only the app module knows what is drawn there. */
@Serializable
sealed interface Route {
    @Serializable
    data object Onboarding : Route

    @Serializable
    data class Login(val restore: Boolean = false) : Route

    @Serializable
    data object Main : Route

    @Serializable
    data class ServerDetails(val id: String) : Route

    @Serializable
    data class PlanDetails(val id: String, val renew: String? = null) : Route

    /** The plans again, this time to renew one subscription. */
    @Serializable
    data class Renew(val subscriptionId: String) : Route

    @Serializable
    data class Checkout(val planId: String? = null, val subscriptionId: String? = null, val bytes: Long? = null, val topUp: Long? = null) : Route {
        val purpose: OrderPurpose
            get() = when {
                topUp != null -> OrderPurpose.WalletTopUp(Toman(topUp))
                bytes != null -> OrderPurpose.ExtraTraffic(subscriptionId!!, Bytes(bytes))
                subscriptionId != null -> OrderPurpose.Renewal(planId!!, subscriptionId)
                else -> OrderPurpose.NewService(planId!!)
            }
    }

    @Serializable
    data class Gateway(val orderId: String) : Route

    @Serializable
    data class OrderResult(val orderId: String) : Route

    @Serializable
    data object Orders : Route

    @Serializable
    data object Subscriptions : Route

    @Serializable
    data class SubscriptionDetails(val id: String) : Route

    @Serializable
    data class Devices(val id: String) : Route

    @Serializable
    data class ExtraTraffic(val id: String) : Route

    @Serializable
    data class Usage(val id: String) : Route

    @Serializable
    data object Wallet : Route

    @Serializable
    data object Wardrobe : Route

    @Serializable
    data object Referral : Route

    @Serializable
    data object Support : Route

    @Serializable
    data object Chat : Route

    @Serializable
    data class NewTicket(val topic: String? = null, val text: String? = null) : Route

    @Serializable
    data class TicketDetails(val id: String) : Route

    @Serializable
    data class Guides(val group: String? = null) : Route

    @Serializable
    data object Doctor : Route

    @Serializable
    data object NetworkStatus : Route

    @Serializable
    data object Notices : Route

    @Serializable
    data object EditProfile : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object SplitTunnel : Route

    @Serializable
    data object Sessions : Route

    @Serializable
    data object PinSetup : Route

    @Serializable
    data object SystemVpn : Route

    @Serializable
    data object About : Route

    @Serializable
    data class Legal(val page: String) : Route

    @Serializable
    data object DemoPanel : Route
}

@Stable
interface Navigator {
    fun go(route: Route)
    fun back()

    /** Goes to a tab of the main screen, from anywhere. */
    fun tab(tab: MainTab)

    /** Leaves everything behind, after signing in or out. */
    fun reset(route: Route)

    /** Opens [route] in place of the current screen, so "back" does not return to it. */
    fun replace(route: Route)
}

object NoNavigator : Navigator {
    override fun go(route: Route) = Unit
    override fun back() = Unit
    override fun tab(tab: MainTab) = Unit
    override fun reset(route: Route) = Unit
    override fun replace(route: Route) = Unit
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { NoNavigator }
