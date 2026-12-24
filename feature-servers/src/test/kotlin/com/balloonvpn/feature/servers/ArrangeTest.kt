package com.balloonvpn.feature.servers

import com.balloonvpn.core.model.Country
import com.balloonvpn.core.model.LocalText
import com.balloonvpn.core.model.Reach
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerFeature
import com.balloonvpn.core.model.Tier
import org.junit.Assert.assertEquals
import org.junit.Test

class ArrangeTest {
    private val germany = Country("DE", LocalText("آلمان", "Germany"), 51.0, 10.0)
    private val turkey = Country("TR", LocalText("ترکیه", "Türkiye"), 39.0, 35.0)
    private fun server(id: String, country: Country, ping: Int?, load: Int? = 50, reach: Reach = Reach.ONLINE, features: Set<ServerFeature> = emptySet()) =
        Server(id, id, country, LocalText("شهر", "City"), 0.0, 0.0, Tier.VIP, features, reach = reach, pingMs = ping, loadPercent = load)

    private val all = listOf(
        server("de-far", germany, 140, load = 5), server("tr-near", turkey, 40, load = 90), server("de-near", germany, 60, features = setOf(ServerFeature.GAMING)), server("tr-new", turkey, null, load = null), server("de-off", germany, 10, reach = Reach.OFFLINE),
    )

    private fun ids(query: String = "", filter: ServerFilter = ServerFilter.ALL, sort: ServerSort = ServerSort.PING) = arrange(all, query, filter, sort).flatMap { c -> c.servers.map { it.id } }

    @Test
    fun `the best ping comes first, and what is off or not measured last`() = assertEquals(listOf("tr-near", "tr-new", "de-near", "de-far", "de-off"), ids())

    @Test
    fun `both languages can be searched`() {
        assertEquals(setOf("de-far", "de-near", "de-off"), ids("آلم").toSet())
        assertEquals(setOf("de-far", "de-near", "de-off"), ids(" GERM ").toSet())
        assertEquals(emptyList<String>(), ids("atlantis"))
    }

    @Test
    fun `filters`() {
        assertEquals(listOf("de-near"), ids(filter = ServerFilter.GAMING))
        assertEquals(listOf("tr-near", "de-near"), ids(filter = ServerFilter.LOW_PING))
    }

    @Test
    fun `the emptiest server first`() = assertEquals("de-far", ids(sort = ServerSort.LOAD).first())
}
