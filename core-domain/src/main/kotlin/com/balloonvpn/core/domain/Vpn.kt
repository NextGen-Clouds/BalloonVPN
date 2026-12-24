package com.balloonvpn.core.domain

import com.balloonvpn.core.model.ConnectionMode
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerChoice
import kotlinx.coroutines.flow.StateFlow

/**
 * The one source of truth about the tunnel. Home, the notification, the widgets and the
 * quick settings tile all read [state].
 *
 * The demo implements it with a script. The real one wraps an Android VpnService and Xray-core.
 * Rules an implementation must keep:
 *  - [VpnState.Connected] is set only after traffic really passed through the tunnel.
 *  - A result that arrives after [disconnect] or a newer [connect] is dropped.
 *  - Retries follow [RetryPolicy] and stop when the user disconnects.
 */
interface VpnEngine {
    val state: StateFlow<VpnState>
    val traffic: StateFlow<TunnelTraffic>

    /** Whether Android has let this app create a VPN. */
    val permitted: StateFlow<Boolean>

    fun connect()
    fun disconnect()

    /** Called with the answer to the system's VPN question. */
    fun onPermissionResult(granted: Boolean)
}

sealed interface VpnState {
    data object Idle : VpnState

    /** Checking the subscription and choosing a server. */
    data object Preparing : VpnState
    data class Connecting(val server: Server) : VpnState
    data class Connected(val server: Server, val since: Long) : VpnState
    data class Reconnecting(val server: Server, val attempt: Int, val maxAttempts: Int) : VpnState
    data object Disconnecting : VpnState
    data object Disconnected : VpnState
    data class Error(val problem: VpnProblem, val server: Server?) : VpnState
}

enum class VpnProblem { NO_INTERNET, NO_SUBSCRIPTION, EXPIRED, TRAFFIC_FINISHED, SERVER_UNREACHABLE, PERMISSION, TIMEOUT, NO_MATCHING_SERVER }

val VpnState.server: Server?
    get() = when (this) {
        is VpnState.Connecting -> server
        is VpnState.Connected -> server
        is VpnState.Reconnecting -> server
        is VpnState.Error -> server
        else -> null
    }

/** True while a tap should stop what is going on instead of starting something. */
val VpnState.busyOrOn: Boolean
    get() = this is VpnState.Preparing || this is VpnState.Connecting || this is VpnState.Connected || this is VpnState.Reconnecting

/** Null means it has not been measured. */
data class TunnelTraffic(val downBps: Long? = null, val upBps: Long? = null, val pingMs: Int? = null, val history: List<Long> = emptyList())

/** Growing waits with a limit, so a dead route is not tried for ever. */
data class RetryPolicy(val maxAttempts: Int = 4, val firstDelayMs: Long = 1_000, val factor: Double = 2.0, val maxDelayMs: Long = 15_000) {
    /** The wait before attempt [attempt] (from 1), or null when it is time to stop. */
    fun delayBefore(attempt: Int): Long? {
        if (attempt < 1 || attempt > maxAttempts) return null
        var wait = firstDelayMs.toDouble()
        repeat(attempt - 1) { wait *= factor }
        return wait.toLong().coerceAtMost(maxDelayMs)
    }
}

interface ServerRepository {
    val servers: StateFlow<Load<List<Server>>>
    val choice: StateFlow<ServerChoice>

    /** The part of a test that is done, from 0 to 1, or null when no test runs. */
    val testing: StateFlow<Float?>
    suspend fun refresh(): Outcome<Unit>
    suspend fun testAll(): Outcome<Unit>
    fun stopTest()
    fun setFavorite(serverId: String, favorite: Boolean)
    fun choose(choice: ServerChoice)

    /** False when no reachable server suits the mode, so the app can say so. */
    fun supports(mode: ConnectionMode): Boolean
}

interface Connectivity {
    val online: StateFlow<Boolean>
}
