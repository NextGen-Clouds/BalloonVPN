package com.balloonvpn.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balloonvpn.core.domain.AccountRepository
import com.balloonvpn.core.domain.ClubRepository
import com.balloonvpn.core.domain.Connectivity
import com.balloonvpn.core.domain.DemoControls
import com.balloonvpn.core.domain.DemoMoment
import com.balloonvpn.core.domain.DemoSubscription
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.NoticeRepository
import com.balloonvpn.core.domain.ServerRepository
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.SettingsRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.TunnelTraffic
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.ConnectionMode
import com.balloonvpn.core.model.DomesticRoute
import com.balloonvpn.core.model.Notice
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerChoice
import com.balloonvpn.core.model.Settings
import com.balloonvpn.core.model.Subscription
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeState(
    val vpn: VpnState = VpnState.Idle,
    val traffic: TunnelTraffic = TunnelTraffic(),
    val online: Boolean = true,
    val name: String? = null,
    val vip: Boolean = false,
    val signedIn: Boolean = false,
    val coins: Int = 0,
    val unread: Int = 0,
    val subscription: Subscription? = null,
    val loading: Boolean = true,
    val auto: Boolean = true,
    /** The chosen server, or the one Balloon would take right now. */
    val server: Server? = null,
    val settings: Settings = Settings(),
    val trialAvailable: Boolean = false,
    val moment: DemoMoment = DemoMoment.NORMAL,
)

private class Around(val online: Boolean, val moment: DemoMoment, val hidden: Boolean, val trial: Boolean, val coins: Int)
private class Route(val auto: Boolean, val server: Server?)
private class Me(val name: String?, val vip: Boolean, val signedIn: Boolean, val unread: Int)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val engine: VpnEngine,
    private val servers: ServerRepository,
    subscriptions: SubscriptionRepository,
    account: AccountRepository,
    private val session: SessionRepository,
    notices: NoticeRepository,
    club: ClubRepository,
    private val settings: SettingsRepository,
    connectivity: Connectivity,
    demo: DemoControls,
) : ViewModel() {
    private val around: Flow<Around> = combine(connectivity.online, demo.scenario, session.trialAvailable, club.coins) { online, scenario, trial, coins ->
        Around(online, scenario.moment, scenario.subscription == DemoSubscription.NONE, trial, coins)
    }
    private val route: Flow<Route> = combine(servers.servers, servers.choice, settings.settings) { list, choice, s ->
        val all = list.valueOrNull.orEmpty()
        val fixed = (choice as? ServerChoice.Fixed)?.let { c -> all.firstOrNull { it.id == c.serverId } }
        Route(fixed == null, fixed ?: com.balloonvpn.core.domain.SmartConnect.best(all, s.mode))
    }
    private val me: Flow<Me> = combine(account.profile, notices.notices) { p, n ->
        Me(p?.firstName?.takeIf { it.isNotBlank() }, p?.vip == true, p != null, n.count { !it.read })
    }

    private val service = combine(subscriptions.subscriptions, subscriptions.activeId) { list, active -> list to list.valueOrNull?.firstOrNull { it.id == active } }

    val state: StateFlow<HomeState> = combine(
        combine(engine.state, engine.traffic, ::Pair), around, route, combine(me, settings.settings, ::Pair), service,
    ) { (vpn, traffic), a, r, (m, s), (list, active) ->
        HomeState(
            vpn = vpn, traffic = traffic, online = a.online, name = m.name, vip = m.vip, signedIn = m.signedIn, coins = a.coins, unread = m.unread,
            subscription = active.takeIf { !a.hidden }, loading = list is Load.Loading, auto = r.auto, server = r.server, settings = s,
            trialAvailable = a.trial, moment = a.moment,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    fun supports(mode: ConnectionMode) = servers.supports(mode)
    fun choose(mode: ConnectionMode) = settings.update { it.copy(mode = mode) }
    fun choose(route: DomesticRoute) = settings.update { it.copy(domestic = route) }
    fun chooseAuto() = servers.choose(ServerChoice.Auto)
    fun startTrial() {
        viewModelScope.launch { session.startTrial() }
    }
}

@HiltViewModel
class NoticesViewModel @Inject constructor(private val repository: NoticeRepository) : ViewModel() {
    val notices: StateFlow<List<Notice>> = repository.notices
    fun read(id: String) = repository.markRead(id)
    fun readAll() = repository.markAllRead()
}
