package com.balloonvpn.feature.servers

import com.balloonvpn.core.domain.Connectivity
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.ServerRepository
import com.balloonvpn.core.domain.SettingsRepository
import com.balloonvpn.core.domain.SmartConnect
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.Country
import com.balloonvpn.core.model.Quality
import com.balloonvpn.core.model.Reach
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerChoice
import com.balloonvpn.core.model.ServerFeature
import com.balloonvpn.core.ui.ActionModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

enum class ServerFilter { ALL, RECOMMENDED, FAVORITES, GAMING, STREAMING, LOW_PING }

enum class ServerSort { PING, QUALITY, LOAD, NAME }

/** One country with the servers that passed the filter. */
data class CountryServers(val country: Country, val servers: List<Server>) {
    val bestPing: Int? = servers.mapNotNull { s -> s.pingMs.takeIf { s.reach == Reach.ONLINE } }.minOrNull()
    val load: Int? = servers.mapNotNull { it.loadPercent }.takeIf { it.isNotEmpty() }?.average()?.toInt()
    val reach: Reach = when {
        servers.any { it.reach == Reach.ONLINE } -> Reach.ONLINE
        servers.any { it.reach == Reach.MAINTENANCE } -> Reach.MAINTENANCE
        servers.any { it.reach == Reach.OFFLINE } -> Reach.OFFLINE
        else -> Reach.UNKNOWN
    }
    val quality: Quality = servers.minByOrNull { it.pingMs ?: Int.MAX_VALUE }?.quality ?: Quality.UNKNOWN
}

data class ServersState(
    val query: String = "",
    val filter: ServerFilter = ServerFilter.ALL,
    val sort: ServerSort = ServerSort.PING,
    val load: Load<List<Server>> = Load.Loading,
    val groups: List<CountryServers> = emptyList(),
    val choice: ServerChoice = ServerChoice.Auto,
    val best: Server? = null,
    val vpn: VpnState = VpnState.Idle,
    val testing: Float? = null,
    val online: Boolean = true,
) {
    val all get() = load.valueOrNull.orEmpty()
    val lastTest: Long? get() = all.mapNotNull { it.checkedAt }.maxOrNull()
    val chosen: Server? get() = (choice as? ServerChoice.Fixed)?.let { c -> all.firstOrNull { it.id == c.serverId } } ?: best
}

internal fun arrange(servers: List<Server>, query: String, filter: ServerFilter, sort: ServerSort): List<CountryServers> {
    val q = query.trim().lowercase()
    val shown = servers.filter { s ->
        val words = listOf(s.name, s.city.fa, s.city.en, s.country.name.fa, s.country.name.en, s.country.code)
        (q.isEmpty() || words.any { q in it.lowercase() }) && when (filter) {
            ServerFilter.ALL -> true
            ServerFilter.RECOMMENDED -> s.recommended
            ServerFilter.FAVORITES -> s.favorite
            ServerFilter.GAMING -> ServerFeature.GAMING in s.features
            ServerFilter.STREAMING -> ServerFeature.STREAMING in s.features
            ServerFilter.LOW_PING -> s.reach == Reach.ONLINE && (s.pingMs ?: Int.MAX_VALUE) < 100
        }
    }
    // what has not been measured goes last; it is never treated as good
    val order: Comparator<Server> = when (sort) {
        ServerSort.PING, ServerSort.NAME -> compareBy { if (it.reach == Reach.ONLINE) it.pingMs ?: 9_000 else 9_999 }
        ServerSort.QUALITY -> compareBy<Server> { it.quality.ordinal }.thenBy { it.pingMs ?: 9_000 }
        ServerSort.LOAD -> compareBy { it.loadPercent ?: 999 }
    }
    val groups = shown.sortedWith(order).groupBy { it.country.code }.values.map { CountryServers(it.first().country, it) }
    return if (sort == ServerSort.NAME) groups.sortedBy { it.country.name.fa } else groups
}

@HiltViewModel
class ServersViewModel @Inject constructor(
    private val repository: ServerRepository,
    private val settings: SettingsRepository,
    engine: VpnEngine,
    connectivity: Connectivity,
) : ActionModel<Unit>() {
    private data class Look(val query: String = "", val filter: ServerFilter = ServerFilter.ALL, val sort: ServerSort = ServerSort.PING)

    private val look = MutableStateFlow(Look())

    val state: StateFlow<ServersState> = combine(
        look, repository.servers, combine(repository.choice, settings.settings, ::Pair), combine(repository.testing, connectivity.online, ::Pair), engine.state,
    ) { l, load, (choice, s), (testing, online), vpn ->
        val all = load.valueOrNull.orEmpty()
        ServersState(l.query, l.filter, l.sort, load, arrange(all, l.query, l.filter, l.sort), choice, SmartConnect.best(all, s.mode), vpn, testing, online)
    }.held(ServersState())

    fun search(text: String) = look.update { it.copy(query = text) }
    fun filter(filter: ServerFilter) = look.update { it.copy(filter = filter) }
    fun sort(sort: ServerSort) = look.update { it.copy(sort = sort) }
    fun showAll() = look.update { it.copy(query = "", filter = ServerFilter.ALL) }
    fun favorite(server: Server) = repository.setFavorite(server.id, !server.favorite)
    fun choose(id: String?) = repository.choose(if (id == null) ServerChoice.Auto else ServerChoice.Fixed(id))
    fun test() = act("test", repository::testAll)
    fun stop() = repository.stopTest()
    fun refresh() = act("refresh", repository::refresh) { send(Unit) }
}
