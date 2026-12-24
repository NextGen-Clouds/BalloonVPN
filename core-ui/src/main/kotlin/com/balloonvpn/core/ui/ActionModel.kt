package com.balloonvpn.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Outcome
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * A view model that does things. One action runs at a time, so a second press of a button does
 * nothing while the first is on its way, and every failure is told once.
 */
abstract class ActionModel<E : Any> : ViewModel() {
    private val running = MutableStateFlow<String?>(null)

    /** The key of the action on its way. */
    val busy: StateFlow<String?> = running

    private val eventChannel = Channel<E>(Channel.BUFFERED)
    private val failureChannel = Channel<Failure>(Channel.BUFFERED)
    internal val events: Flow<E> = eventChannel.receiveAsFlow()
    internal val failures: Flow<Failure> = failureChannel.receiveAsFlow()

    protected fun send(event: E) {
        eventChannel.trySend(event)
    }

    protected fun <T> act(key: String, action: suspend () -> Outcome<T>, onFail: ((Failure) -> Boolean)? = null, done: suspend (T) -> Unit = {}) {
        if (!running.compareAndSet(null, key)) return
        viewModelScope.launch {
            try {
                when (val result = action()) {
                    is Outcome.Ok -> done(result.value)
                    // a screen that shows the failure in place answers true
                    is Outcome.Fail -> if (onFail?.invoke(result.reason) != true) failureChannel.trySend(result.reason)
                }
            } finally {
                running.value = null
            }
        }
    }

    protected fun <T> Flow<T>.held(first: T): StateFlow<T> = stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), first)
}

/** Shows the failures of [model] as messages and hands its events to [on]. */
@Composable
fun <E : Any> Listen(model: ActionModel<E>, on: (E) -> Unit = {}) {
    val overlay = LocalOverlay.current
    val format = LocalFormat.current
    val current by rememberUpdatedState(on)
    LaunchedEffect(model, format) { model.failures.collect { overlay.show(format.resources.getString(it.words), ToastKind.BAD) } }
    LaunchedEffect(model) { model.events.collect { current(it) } }
}
