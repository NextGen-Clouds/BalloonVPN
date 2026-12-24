package com.balloonvpn.core.model

import kotlinx.serialization.Serializable

/** Text the backend supplies in both languages of the app. */
@Serializable
data class LocalText(val fa: String, val en: String)

@Serializable
@JvmInline
value class Bytes(val value: Long) : Comparable<Bytes> {
    val gigabytes: Double get() = value / GB.toDouble()
    override fun compareTo(other: Bytes) = value.compareTo(other.value)
    operator fun plus(other: Bytes) = Bytes(value + other.value)
    operator fun minus(other: Bytes) = Bytes((value - other.value).coerceAtLeast(0))

    companion object {
        const val GB = 1_073_741_824L
        fun gb(amount: Double) = Bytes((amount * GB).toLong())
        fun gb(amount: Int) = Bytes(amount * GB)
    }
}

@Serializable
@JvmInline
value class Toman(val amount: Long) : Comparable<Toman> {
    override fun compareTo(other: Toman) = amount.compareTo(other.amount)
    operator fun plus(other: Toman) = Toman(amount + other.amount)
    operator fun minus(other: Toman) = Toman(amount - other.amount)
}

const val HOUR = 3_600_000L
const val DAY = 24 * HOUR
const val MINUTE = 60_000L
