package com.balloonvpn.feature.auth

import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.ui.ActionModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

enum class LoginStep { START, CODE }

enum class LoginEvent { SIGNED_IN, CODE_SENT }

data class LoginState(
    val step: LoginStep = LoginStep.START,
    val byEmail: Boolean = false,
    val address: String = "",
    val code: String = "",
    val problem: Failure? = null,
    /** When another code may be asked for. */
    val nextCodeAt: Long = 0,
)

@HiltViewModel
class LoginViewModel @Inject constructor(private val session: SessionRepository) : ActionModel<LoginEvent>() {
    private val inner = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = inner
    val trial: StateFlow<Boolean> = session.trialAvailable

    fun type(address: String) = inner.update { it.copy(address = address, problem = null) }
    fun useEmail(email: Boolean) = inner.update { LoginState(byEmail = email) }
    fun change() = inner.update { it.copy(step = LoginStep.START, code = "", problem = null) }

    fun send(again: Boolean = false) {
        val s = inner.value
        act("code", { if (s.byEmail) session.requestEmailCode(s.address) else session.requestPhoneCode(s.address) }, ::inPlace) {
            inner.update { it.copy(step = LoginStep.CODE, code = "", problem = null, nextCodeAt = System.currentTimeMillis() + 60_000) }
            if (again) send(LoginEvent.CODE_SENT)
        }
    }

    fun typeCode(code: String) {
        inner.update { it.copy(code = code, problem = null) }
        if (code.length == 5) confirm()
    }

    fun confirm() {
        val s = inner.value
        act("confirm", { if (s.byEmail) session.confirmEmail(s.address, s.code) else session.confirmPhone(s.address, s.code) }, ::inPlace) { send(LoginEvent.SIGNED_IN) }
    }

    fun telegram() = act("telegram", session::signInWithTelegram) { send(LoginEvent.SIGNED_IN) }
    fun link(link: String) = act("link", { session.openSubscriptionLink(link) }, ::inPlace) { send(LoginEvent.SIGNED_IN) }
    fun guest() = act("guest", session::continueAsGuest) { send(LoginEvent.SIGNED_IN) }
    fun startTrial() = act("trial", session::startTrial) { send(LoginEvent.SIGNED_IN) }
    fun clearProblem() = inner.update { it.copy(problem = null) }

    /** A wrong number or code is shown at the field, anything else as a message. */
    private fun inPlace(failure: Failure): Boolean {
        val here = failure in setOf(Failure.INVALID_PHONE, Failure.INVALID_EMAIL, Failure.WRONG_CODE, Failure.INVALID_LINK, Failure.UNKNOWN_LINK)
        if (here) inner.update { it.copy(problem = failure, code = if (failure == Failure.WRONG_CODE) "" else it.code) }
        return here
    }
}
