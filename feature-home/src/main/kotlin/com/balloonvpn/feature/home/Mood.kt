package com.balloonvpn.feature.home

import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.domain.DemoMoment
import com.balloonvpn.core.domain.VpnProblem
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.model.SubscriptionState

/**
 * How Buddy feels about the connection. It only follows the state of the tunnel: no animation
 * ever changes that state.
 */
fun buddyMood(vpn: VpnState, online: Boolean, subscription: SubscriptionState?, moment: DemoMoment, hour: Int): BuddyMood = when (vpn) {
    is VpnState.Preparing, is VpnState.Connecting -> BuddyMood.RISING
    is VpnState.Connected -> BuddyMood.FLOATING
    is VpnState.Reconnecting -> BuddyMood.SEARCHING
    is VpnState.Error -> when (vpn.problem) {
        VpnProblem.NO_INTERNET -> BuddyMood.RAINED_ON
        VpnProblem.EXPIRED -> BuddyMood.OUT_OF_TIME
        VpnProblem.TRAFFIC_FINISHED -> BuddyMood.OUT_OF_AIR
        VpnProblem.NO_SUBSCRIPTION, VpnProblem.PERMISSION -> BuddyMood.CURIOUS
        else -> BuddyMood.WORRIED
    }
    VpnState.Idle, VpnState.Disconnected, VpnState.Disconnecting -> when {
        moment == DemoMoment.UPDATING -> BuddyMood.WORKING
        !online -> BuddyMood.RAINED_ON
        subscription == SubscriptionState.EXPIRED -> BuddyMood.OUT_OF_TIME
        subscription == SubscriptionState.TRAFFIC_FINISHED -> BuddyMood.OUT_OF_AIR
        moment == DemoMoment.NIGHT || (moment == DemoMoment.NORMAL && hour in 0..5) -> BuddyMood.SLEEPY
        else -> BuddyMood.WAITING
    }
}
