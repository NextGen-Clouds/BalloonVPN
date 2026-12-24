package com.balloonvpn.core.model

import kotlinx.serialization.Serializable

enum class Tier { VIP, ECONOMIC, DEDICATED }

enum class ServerFeature { GAMING, STREAMING }

enum class Reach { ONLINE, MAINTENANCE, OFFLINE, UNKNOWN }

enum class Quality { EXCELLENT, GOOD, FAIR, POOR, UNKNOWN }

@Serializable
data class Country(val code: String, val name: LocalText, val lat: Double, val lon: Double)

/** Measurements are null until they have really been taken. The interface shows "—" for them. */
@Serializable
data class Server(
    val id: String,
    val name: String,
    val country: Country,
    val city: LocalText,
    val lat: Double,
    val lon: Double,
    val tier: Tier,
    val features: Set<ServerFeature> = emptySet(),
    val recommended: Boolean = false,
    val reach: Reach = Reach.UNKNOWN,
    val loadPercent: Int? = null,
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val lossPercent: Double? = null,
    val throughputMbps: Double? = null,
    val successRate: Double? = null,
    val checkedAt: Long? = null,
    val favorite: Boolean = false,
) {
    val quality: Quality
        get() {
            val ping = pingMs ?: return Quality.UNKNOWN
            val loss = lossPercent ?: 0.0
            return when {
                reach != Reach.ONLINE -> Quality.UNKNOWN
                loss >= 5 || ping >= 260 -> Quality.POOR
                loss >= 2 || ping >= 160 -> Quality.FAIR
                ping >= 90 -> Quality.GOOD
                else -> Quality.EXCELLENT
            }
        }
}

/** What the user asked for: the best server, or one they picked. */
@Serializable
sealed interface ServerChoice {
    @Serializable
    data object Auto : ServerChoice

    @Serializable
    data class Fixed(val serverId: String) : ServerChoice
}

enum class ConnectionMode { SMART, GAMING, STREAMING, DOWNLOAD, BATTERY, ROUTING, MANUAL }
