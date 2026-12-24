package com.balloonvpn.feature.support

import androidx.lifecycle.viewModelScope
import com.balloonvpn.core.domain.ConnectionDoctor
import com.balloonvpn.core.domain.DoctorReport
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.ServerRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.SupportRepository
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.Article
import com.balloonvpn.core.model.Message
import com.balloonvpn.core.model.NetworkStatus
import com.balloonvpn.core.model.Server
import com.balloonvpn.core.model.ServerChoice
import com.balloonvpn.core.model.Ticket
import com.balloonvpn.core.model.TicketTopic
import com.balloonvpn.core.ui.ActionModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class SupportEvent { SENT, REPLIED, CLOSED, REPORTED }

@HiltViewModel
class SupportViewModel @Inject constructor(private val repository: SupportRepository, subscriptions: SubscriptionRepository) : ActionModel<SupportEvent>() {
    val articles: StateFlow<List<Article>> = repository.articles
    val tickets: StateFlow<List<Ticket>> = repository.tickets
    val chat: StateFlow<List<Message>> = repository.chat
    val typing: StateFlow<Boolean> = repository.agentTyping
    val status: StateFlow<Load<NetworkStatus>> = repository.status
    val plans: StateFlow<List<String>> = subscriptions.subscriptions.map { load -> load.valueOrNull.orEmpty().map { it.name } }.held(emptyList())
    private val created = MutableStateFlow<String?>(null)
    val newTicket: StateFlow<String?> = created

    fun say(text: String) = act("say", { repository.say(text) })
    fun open(title: String, topic: TicketTopic, text: String, plan: String?, image: Boolean) =
        act("open", { repository.openTicket(title.trim(), topic, text.trim(), plan, image) }) { created.value = it.id; send(SupportEvent.SENT) }
    fun reply(id: String, text: String) = act("reply", { repository.reply(id, text.trim()) }) { send(SupportEvent.REPLIED) }
    fun close(id: String) = act("close", { repository.closeTicket(id) }) { send(SupportEvent.CLOSED) }
    fun refreshStatus() = act("status", repository::refreshStatus)
}

@HiltViewModel
class DoctorViewModel @Inject constructor(private val doctor: ConnectionDoctor, private val servers: ServerRepository, private val subscriptions: SubscriptionRepository) : ActionModel<SupportEvent>() {
    private val inner = MutableStateFlow<DoctorReport?>(null)
    val report: StateFlow<DoctorReport?> = inner
    val activePlan: String? get() = subscriptions.activeId.value
    private var visit: Job? = null

    fun start() {
        visit?.cancel()
        visit = viewModelScope.launch { doctor.examine().collect { inner.value = it } }
    }

    fun text(): String = inner.value?.let(doctor::report).orEmpty()
    fun send() = act("send", { doctor.send(text()) }) { send(SupportEvent.REPORTED) }
    fun choose(server: Server) = servers.choose(ServerChoice.Fixed(server.id))
}
