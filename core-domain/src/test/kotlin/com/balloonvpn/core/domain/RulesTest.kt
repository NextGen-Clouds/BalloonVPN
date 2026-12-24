package com.balloonvpn.core.domain

import com.balloonvpn.core.model.ConnectionMode
import com.balloonvpn.core.model.Country
import com.balloonvpn.core.model.LocalText
import com.balloonvpn.core.model.Reach
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerFeature
import com.balloonvpn.core.model.Tier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private val text = LocalText("متن", "text")

    private fun server(id: String, ping: Int? = 50, reach: Reach = Reach.ONLINE, features: Set<ServerFeature> = emptySet(), speed: Double? = 80.0, loss: Double? = .1, load: Int? = 40) =
        Server(id = id, name = id, country = Country("DE", text, 0.0, 0.0), city = text, lat = 0.0, lon = 0.0, tier = Tier.VIP, reach = reach, features = features, pingMs = ping, jitterMs = 4, lossPercent = loss, throughputMbps = speed, loadPercent = load, successRate = .98)

    @Test
    fun `retries wait longer and longer, up to a limit, and then stop`() {
        val policy = RetryPolicy(maxAttempts = 6, firstDelayMs = 1_000, factor = 2.0, maxDelayMs = 9_000)
        assertEquals(listOf(1_000L, 2_000L, 4_000L, 8_000L, 9_000L, 9_000L, null), (1..7).map(policy::delayBefore))
        assertNull(policy.delayBefore(0))
    }

    @Test
    fun `an untested server never wins against a tested one`() {
        val list = listOf(server("untested", ping = null, speed = 900.0), server("slow", ping = 290, speed = 5.0))
        assertEquals("slow", SmartConnect.best(list, ConnectionMode.SMART)?.id)
    }

    @Test
    fun `a server that is off is never chosen`() {
        assertNull(SmartConnect.best(Reach.entries.filter { it != Reach.ONLINE }.map { server(it.name, reach = it) }, ConnectionMode.SMART))
    }

    @Test
    fun `gaming looks at ping, download at speed`() {
        val near = server("near", ping = 30, speed = 12.0, features = setOf(ServerFeature.GAMING))
        val fast = server("fast", ping = 170, speed = 120.0, features = setOf(ServerFeature.GAMING))
        assertEquals("near", SmartConnect.best(listOf(fast, near), ConnectionMode.GAMING)?.id)
        assertEquals("fast", SmartConnect.best(listOf(near, fast), ConnectionMode.DOWNLOAD)?.id)
    }

    @Test
    fun `gaming needs a gaming server`() = assertNull(SmartConnect.best(listOf(server("plain")), ConnectionMode.GAMING))

    @Test
    fun `a server that just failed is skipped`() {
        val list = listOf(server("a", ping = 20), server("b", ping = 200))
        assertEquals("b", SmartConnect.best(list, ConnectionMode.SMART, except = setOf("a"))?.id)
    }

    @Test
    fun `scores stay between zero and one`() {
        val extremes = listOf(server("best", 0, speed = 9_999.0, loss = 0.0, load = 0), server("worst", 5_000, speed = 0.0, loss = 100.0, load = 100), server("unknown", null, speed = null, loss = null, load = null))
        for (mode in ConnectionMode.entries) for (s in extremes) assertTrue("$mode ${s.id}", SmartConnect.score(s, mode) in 0.0..1.0)
    }

    @Test
    fun `the forecast says nothing without enough days`() {
        assertNull(TrafficForecast.daysUntilEmpty(10, listOf(0, 0, 5, 5)))
        assertEquals(4, TrafficForecast.daysUntilEmpty(40, listOf(0, 10, 10, 10)))
        assertNull(TrafficForecast.daysUntilEmpty(0, listOf(1, 1, 1)))
    }
}
