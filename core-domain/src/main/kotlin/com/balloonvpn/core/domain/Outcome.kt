package com.balloonvpn.core.domain

/** The answer to anything that can fail. Every failure has a sentence and a way forward in the interface. */
sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>
    data class Fail(val reason: Failure) : Outcome<Nothing>
}

enum class Failure {
    OFFLINE, TIMEOUT, SERVER, MAINTENANCE,
    INVALID_PHONE, INVALID_EMAIL, WRONG_CODE, INVALID_LINK, UNKNOWN_LINK, INVALID_CODE, USED_CODE,
    NOT_ENOUGH_COINS, NOT_ENOUGH_BALANCE, OUT_OF_STOCK, ALREADY_CLAIMED, SIGN_IN_REQUIRED,
}

fun ok(): Outcome<Unit> = Outcome.Ok(Unit)

inline fun <T, R> Outcome<T>.map(change: (T) -> R): Outcome<R> = when (this) {
    is Outcome.Ok -> Outcome.Ok(change(value))
    is Outcome.Fail -> this
}

/** Something that is fetched: nothing yet, the last known value, or a failure to get any. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ready<T>(val value: T, val stale: Boolean = false) : Load<T>
    data class Failed(val reason: Failure) : Load<Nothing>
}

val <T> Load<T>.valueOrNull: T? get() = (this as? Load.Ready)?.value

/** The current time, so tests can move it. */
fun interface Clock {
    fun now(): Long
}
