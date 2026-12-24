package com.balloonvpn.core.domain

import com.balloonvpn.core.model.ConnectionMode
import com.balloonvpn.core.model.Reach
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerFeature

/**
 * Balloon Smart: puts servers in order for a connection mode, from measurements only.
 *
 * A measurement that is missing never counts as a good one. It takes the worst score, so an
 * untested server cannot win against a tested one, and a server without a ping ranks last.
 */
object SmartConnect {
    private data class Weights(val ping: Double, val jitter: Double, val loss: Double, val speed: Double, val load: Double, val history: Double)

    private fun weights(mode: ConnectionMode) = when (mode) {
        ConnectionMode.GAMING -> Weights(ping = .38, jitter = .24, loss = .22, speed = .02, load = .07, history = .07)
        ConnectionMode.STREAMING -> Weights(ping = .08, jitter = .10, loss = .14, speed = .42, load = .14, history = .12)
        ConnectionMode.DOWNLOAD -> Weights(ping = .03, jitter = .05, loss = .14, speed = .48, load = .15, history = .15)
        ConnectionMode.BATTERY -> Weights(ping = .15, jitter = .10, loss = .20, speed = .05, load = .15, history = .35)
        else -> Weights(ping = .26, jitter = .12, loss = .18, speed = .16, load = .12, history = .16)
    }

    fun suits(server: Server, mode: ConnectionMode): Boolean = server.reach == Reach.ONLINE && when (mode) {
        ConnectionMode.GAMING -> ServerFeature.GAMING in server.features
        ConnectionMode.STREAMING -> ServerFeature.STREAMING in server.features
        else -> true
    }

    /** From 0 to 1. */
    fun score(server: Server, mode: ConnectionMode): Double {
        val w = weights(mode)
        fun falling(value: Double?, worst: Double) = if (value == null) 0.0 else (1 - value / worst).coerceIn(0.0, 1.0)
        return w.ping * falling(server.pingMs?.toDouble(), 320.0) +
            w.jitter * falling(server.jitterMs?.toDouble(), 60.0) +
            w.loss * falling(server.lossPercent, 8.0) +
            w.speed * ((server.throughputMbps ?: 0.0) / 120.0).coerceIn(0.0, 1.0) +
            w.load * falling(server.loadPercent?.toDouble(), 100.0) +
            w.history * (server.successRate ?: 0.0)
    }

    fun rank(servers: List<Server>, mode: ConnectionMode): List<Server> =
        servers.filter { suits(it, mode) }
            .sortedWith(compareBy<Server> { it.pingMs == null }.thenByDescending { score(it, mode) }.thenBy { it.id })

    fun best(servers: List<Server>, mode: ConnectionMode, except: Set<String> = emptySet()): Server? =
        rank(servers, mode).firstOrNull { it.id !in except }
}

/** When the traffic will run out at the pace of the last days. Null without enough history to say. */
object TrafficForecast {
    private const val MIN_DAYS = 3

    fun daysUntilEmpty(remainingBytes: Long, dailyBytes: List<Long>): Int? {
        val used = dailyBytes.dropWhile { it == 0L }
        if (used.size < MIN_DAYS || remainingBytes <= 0) return null
        val perDay = used.average()
        if (perDay <= 0) return null
        return (remainingBytes / perDay).toInt()
    }
}
