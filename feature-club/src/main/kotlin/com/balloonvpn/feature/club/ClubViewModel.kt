package com.balloonvpn.feature.club

import com.balloonvpn.core.domain.ClubRepository
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.WardrobeRepository
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.BuddyLook
import com.balloonvpn.core.model.Club
import com.balloonvpn.core.model.Referral
import com.balloonvpn.core.model.WardrobeItem
import com.balloonvpn.core.ui.ActionModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

sealed interface ClubEvent {
    data class Coins(val amount: Int, val daily: Boolean = false) : ClubEvent
    data object Redeemed : ClubEvent
    data object Bought : ClubEvent
    data object Worn : ClubEvent
}

@HiltViewModel
class ClubViewModel @Inject constructor(private val club: ClubRepository, private val wardrobe: WardrobeRepository, session: SessionRepository) : ActionModel<ClubEvent>() {
    val state: StateFlow<Load<Club>> = club.club
    val referral: StateFlow<Load<Referral>> = club.referral
    val coins: StateFlow<Int> = club.coins
    val items: StateFlow<List<WardrobeItem>> = wardrobe.items
    val look: StateFlow<BuddyLook> = wardrobe.look
    val signedIn: StateFlow<Boolean> = session.session.map { it.valueOrNull?.access == AccessLevel.FULL }.held(true)

    fun daily() = act("daily", club::claimDaily) { send(ClubEvent.Coins(it, daily = true)) }
    fun mission(id: String) = act(id, { club.claimMission(id) }) { send(ClubEvent.Coins(it)) }
    fun redeem(id: String) = act("redeem", { club.redeem(id) }) { send(ClubEvent.Redeemed) }
    fun buy(id: String) = act("buy", { wardrobe.buy(id) }) { send(ClubEvent.Bought) }
    fun wear(look: BuddyLook) = act("wear", { wardrobe.wear(look) }) { send(ClubEvent.Worn) }
}
