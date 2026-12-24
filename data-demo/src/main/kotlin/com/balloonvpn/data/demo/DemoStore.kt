package com.balloonvpn.data.demo

import com.balloonvpn.core.domain.Clock
import com.balloonvpn.core.domain.DemoScenario
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.Outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

interface DemoStorage {
    suspend fun load(): DemoState?
    suspend fun save(state: DemoState)
}

/** The demo's single source of data. Every demo repository is a view of it. */
class DemoStore(
    private val storage: DemoStorage,
    val content: DemoContent,
    val clock: Clock,
    val scope: CoroutineScope,
    phoneOnline: StateFlow<Boolean>,
) {
    private val _state = MutableStateFlow(DemoState())
    val state: StateFlow<DemoState> = _state
    val loaded = MutableStateFlow(false)
    val scenario = MutableStateFlow(DemoScenario())
    val online: StateFlow<Boolean> = combine(phoneOnline, scenario) { phone, demo -> phone && !demo.offline }
        .stateIn(scope, SharingStarted.Eagerly, phoneOnline.value)

    init {
        scope.launch {
            storage.load()?.let { _state.value = it }
            loaded.value = true
            @OptIn(kotlinx.coroutines.FlowPreview::class)
            _state.drop(1).debounce(250).collect { storage.save(it) }
        }
    }

    fun update(change: (DemoState) -> DemoState) = _state.update(change)

    suspend fun reset() {
        val kept = _state.value.settings
        scenario.value = DemoScenario()
        _state.value = DemoState(settings = DemoState().settings.copy(language = kept.language, theme = kept.theme, accent = kept.accent))
        storage.save(_state.value)
    }

    fun <T> view(pick: (DemoState) -> T): StateFlow<T> =
        state.map(pick).stateIn(scope, SharingStarted.Eagerly, pick(state.value))

    fun newId(prefix: String): String {
        var id = 0
        update { id = it.nextId; it.copy(nextId = it.nextId + 1) }
        return "$prefix-${1000 + id}"
    }

    /** A request to the pretend backend: it takes a moment, and it fails without a network. */
    suspend fun <T> request(ms: Long = 450, answer: suspend () -> Outcome<T>): Outcome<T> {
        delay(ms)
        return when {
            !online.value -> Outcome.Fail(Failure.OFFLINE)
            scenario.value.backendDown -> Outcome.Fail(Failure.SERVER)
            else -> answer()
        }
    }
}
