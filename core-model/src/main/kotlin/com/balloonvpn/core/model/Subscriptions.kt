package com.balloonvpn.core.model

import kotlinx.serialization.Serializable

enum class SubscriptionState { ACTIVE, EXPIRED, LIMITED, DISABLED, PENDING_ACTIVATION, TRAFFIC_FINISHED }

@Serializable
data class Subscription(
    val id: String,
    val name: String,
    val tier: Tier,
    val total: Bytes,
    val used: Bytes,
    val startsAt: Long,
    val expiresAt: Long,
    val state: SubscriptionState,
    val deviceLimit: Int,
    val link: String,
    val canRotateLink: Boolean = true,
    val trial: Boolean = false,
) {
    val remaining: Bytes get() = total - used
    val remainingFraction: Float get() = if (total.value == 0L) 0f else (remaining.value.toFloat() / total.value).coerceIn(0f, 1f)

    /** Whole days left, counting a part of a day as one. */
    fun daysLeft(now: Long): Int = if (expiresAt <= now) 0 else ((expiresAt - now + DAY - 1) / DAY).toInt()

    val usable: Boolean get() = state == SubscriptionState.ACTIVE || state == SubscriptionState.LIMITED
}

@Serializable
data class Device(
    val id: String,
    val subscriptionId: String,
    val name: String,
    val platform: String,
    val lastSeen: Long,
    val current: Boolean = false,
    val online: Boolean = false,
)

enum class UsageRange { TODAY, WEEK, MONTH, PERIOD }

/** One bar of the usage chart. */
@Serializable
data class UsagePoint(val at: Long, val down: Bytes, val up: Bytes, val connectedMinutes: Int) {
    val total: Bytes get() = down + up
}

data class UsageReport(
    val range: UsageRange,
    /** From the server. This is what counts against the subscription. */
    val points: List<UsagePoint>,
    val topServer: Server?,
    val averageSpeedBps: Long?,
    /** Measured by this phone, shown under its own label. */
    val deviceDown: Bytes,
    val deviceUp: Bytes,
    val daysUntilEmpty: Int?,
) {
    val down get() = Bytes(points.sumOf { it.down.value })
    val up get() = Bytes(points.sumOf { it.up.value })
    val connectedMinutes get() = points.sumOf { it.connectedMinutes }
}
