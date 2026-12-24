package com.balloonvpn.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    val firstName: String,
    val lastName: String,
    val phone: String?,
    val email: String?,
    val telegram: String?,
    val joinedAt: Long,
    val vip: Boolean,
    val birthday: String? = null,
) {
    val fullName get() = "$firstName $lastName".trim()
}

/** How much of an account the person has proved is theirs. */
enum class AccessLevel {
    /** Signed in to the whole account. */
    FULL,

    /** Came in with a subscription link. It opens that one subscription and nothing else. */
    SUBSCRIPTION_ONLY,
    GUEST,
}

@Serializable
data class Session(val access: AccessLevel, val subscriptionId: String? = null)

@Serializable
data class LoginSession(val id: String, val device: String, val place: LocalText, val lastSeen: Long, val current: Boolean = false)

enum class NoticeKind { TRAFFIC, EXPIRY, PAYMENT, REWARD, DAILY, SUPPORT, UPDATE, OUTAGE, OFFER, CONNECTION }

@Serializable
data class Notice(
    val id: String,
    val kind: NoticeKind,
    val title: LocalText,
    val body: LocalText,
    val at: Long,
    val read: Boolean = false,
)

enum class TicketState { OPEN, IN_PROGRESS, WAITING_FOR_USER, RESOLVED, CLOSED }

enum class TicketTopic { CONNECTION, PAYMENT, SUBSCRIPTION, DEVICES, OTHER }

@Serializable
data class Message(val id: String, val fromUser: Boolean, val text: LocalText, val at: Long)

@Serializable
data class Ticket(
    val id: String,
    val title: LocalText,
    val topic: TicketTopic,
    val state: TicketState,
    val createdAt: Long,
    val subscriptionName: String? = null,
    val hasImage: Boolean = false,
    val messages: List<Message>,
)

@Serializable
data class Article(val id: String, val title: LocalText, val body: LocalText, val group: String)

enum class Health { OPERATIONAL, DEGRADED, PARTIAL_OUTAGE, MAJOR_OUTAGE, MAINTENANCE, UNKNOWN }

enum class ComponentKind { CORE, API, COUNTRY, PAYMENT, SUBSCRIPTION, SUPPORT }

@Serializable
data class StatusComponent(val kind: ComponentKind, val countryCode: String? = null, val name: LocalText, val health: Health)

@Serializable
data class Incident(
    val id: String,
    val title: LocalText,
    val body: LocalText,
    val startedAt: Long,
    val resolvedAt: Long? = null,
    val estimatedEnd: Long? = null,
    val planned: Boolean = false,
)

data class NetworkStatus(val components: List<StatusComponent>, val incidents: List<Incident>, val updatedAt: Long, val live: Boolean) {
    val overall: Health
        get() = when {
            !live -> Health.UNKNOWN
            components.any { it.health == Health.MAJOR_OUTAGE } -> Health.MAJOR_OUTAGE
            components.any { it.health == Health.PARTIAL_OUTAGE } -> Health.PARTIAL_OUTAGE
            components.any { it.health == Health.DEGRADED } -> Health.DEGRADED
            else -> Health.OPERATIONAL
        }
}
