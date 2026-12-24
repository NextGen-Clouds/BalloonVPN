package com.balloonvpn.feature.subscriptions

import androidx.compose.ui.draw.rotate
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.Outcome
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.Device
import com.balloonvpn.core.model.Subscription
import com.balloonvpn.core.model.UsageRange
import com.balloonvpn.core.model.UsageReport
import com.balloonvpn.core.ui.ActionModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SubEvent { REFRESHED, RENAMED, ROTATED, REMOVED, DEVICE_RENAMED }

data class SubsState(val load: Load<List<Subscription>> = Load.Loading, val activeId: String? = null, val access: AccessLevel = AccessLevel.FULL) {
    val stale get() = (load as? Load.Ready)?.stale == true
}

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(private val repository: SubscriptionRepository, session: SessionRepository) : ActionModel<SubEvent>() {
    private val id = MutableStateFlow<String?>(null)

    val state: StateFlow<SubsState> = combine(repository.subscriptions, repository.activeId, session.session) { load, active, s ->
        SubsState(load, active, s.valueOrNull?.access ?: AccessLevel.GUEST)
    }.held(SubsState())

    @OptIn(ExperimentalCoroutinesApi::class)
    val devices: StateFlow<List<Device>?> = id.filterNotNull().flatMapLatest { repository.devices(it) }.held<List<Device>?>(null)

    fun open(subscription: String) { id.value = subscription }
    fun activate(subscription: String) = repository.activate(subscription)
    fun refresh() = act("refresh", repository::refresh) { send(SubEvent.REFRESHED) }
    fun rename(subscription: String, name: String) = act("rename", { repository.rename(subscription, name) }) { send(SubEvent.RENAMED) }
    fun rotate(subscription: String) = act("rotate", { repository.rotateLink(subscription) }) { send(SubEvent.ROTATED) }
    fun removeDevice(device: String) = act("remove", { repository.removeDevice(device) }) { send(SubEvent.REMOVED) }
    fun renameDevice(device: String, name: String) = act("rename", { repository.renameDevice(device, name) }) { send(SubEvent.DEVICE_RENAMED) }
}

data class UsageState(val range: UsageRange = UsageRange.WEEK, val report: Load<UsageReport> = Load.Loading)

@HiltViewModel
class UsageViewModel @Inject constructor(private val repository: SubscriptionRepository) : ViewModel() {
    private val inner = MutableStateFlow(UsageState())
    val state: StateFlow<UsageState> = inner
    val subscriptions: StateFlow<Load<List<Subscription>>> = repository.subscriptions
    private var loading: Job? = null

    fun load(subscription: String, range: UsageRange = inner.value.range) {
        // the last chart stays until the next one is here
        inner.update { it.copy(range = range, report = if (it.report is Load.Ready) it.report else Load.Loading) }
        loading?.cancel()
        loading = viewModelScope.launch {
            val answer = repository.usage(subscription, range)
            inner.update { it.copy(report = when (answer) { is Outcome.Ok -> Load.Ready(answer.value); is Outcome.Fail -> Load.Failed(answer.reason) }) }
        }
    }
}
