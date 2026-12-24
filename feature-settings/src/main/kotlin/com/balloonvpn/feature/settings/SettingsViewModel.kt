package com.balloonvpn.feature.settings

import androidx.lifecycle.viewModelScope
import com.balloonvpn.core.domain.AppLock
import com.balloonvpn.core.domain.DemoControls
import com.balloonvpn.core.domain.DemoScenario
import com.balloonvpn.core.domain.Outcome
import com.balloonvpn.core.domain.PhoneApps
import com.balloonvpn.core.domain.ReleaseRepository
import com.balloonvpn.core.domain.ServerRepository
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.SettingsRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.ok
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.AppRelease
import com.balloonvpn.core.model.InstalledApp
import com.balloonvpn.core.model.LoginSession
import com.balloonvpn.core.model.Settings
import com.balloonvpn.core.ui.ActionModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SettingsEvent {
    data object Refreshed : SettingsEvent
    data class Update(val release: AppRelease?) : SettingsEvent
    data object SessionEnded : SettingsEvent
    data object SignedOut : SettingsEvent
    data object PinSaved : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository, private val session: SessionRepository, private val servers: ServerRepository, private val subscriptions: SubscriptionRepository, private val releases: ReleaseRepository,
    private val lock: AppLock, private val apps: PhoneApps, private val engine: VpnEngine, private val demo: DemoControls,
) : ActionModel<SettingsEvent>() {
    val settings: StateFlow<Settings> = repository.settings
    val version: String get() = releases.currentVersion
    val signedIn: StateFlow<Boolean> = session.session.map { it.valueOrNull?.access == AccessLevel.FULL }.held(false)
    val sessions: StateFlow<List<LoginSession>?> = session.loginSessions.held<List<LoginSession>?>(null)
    val connected: StateFlow<Boolean> = engine.state.map { it is VpnState.Connected }.held(false)
    val activePlan: StateFlow<String?> = subscriptions.activeId
    val scenario: StateFlow<DemoScenario> = demo.scenario
    private val installed = MutableStateFlow<List<InstalledApp>?>(null)
    val phoneApps: StateFlow<List<InstalledApp>?> = installed

    fun change(change: (Settings) -> Settings) = repository.update(change)
    fun refresh() = act("refresh", { when (val s = servers.refresh()) { is Outcome.Ok -> subscriptions.refresh(); is Outcome.Fail -> s } }) { send(SettingsEvent.Refreshed) }
    fun checkUpdate() = act("update", releases::check) { send(SettingsEvent.Update(it)) }
    fun end(id: String) = act(id, { session.endLoginSession(id) }) { send(SettingsEvent.SessionEnded) }
    fun endOthers() = act("others", session::endAllOtherSessions) { send(SettingsEvent.SessionEnded) }
    fun signOutEverywhere() = act("everywhere", { engine.disconnect(); session.signOut(everywhere = true) }) { send(SettingsEvent.SignedOut) }
    fun deleteAccount() = act("delete", { engine.disconnect(); session.deleteAccount() }) { send(SettingsEvent.SignedOut) }
    fun setPin(pin: String) = act("pin", { lock.setPin(pin); ok() }) { send(SettingsEvent.PinSaved) }
    fun removePin() { viewModelScope.launch { lock.clearPin() } }
    fun loadApps() { if (installed.value == null) viewModelScope.launch { installed.value = apps.installed() } }
    fun demo(change: (DemoScenario) -> DemoScenario) = demo.set(change)
    fun drop() = demo.dropConnection()
    fun resetDemo() = act("reset", { demo.reset(); ok() }) { send(SettingsEvent.SignedOut) }
}

@HiltViewModel
class LockViewModel @Inject constructor(private val lock: AppLock, private val session: SessionRepository, private val engine: VpnEngine, settings: SettingsRepository) : ActionModel<Unit>() {
    val locked: StateFlow<Boolean> = lock.locked
    val retryAt: StateFlow<Long> = lock.retryAt
    val settings: StateFlow<Settings> = settings.settings
    private val misses = MutableStateFlow(0)
    val wrong: StateFlow<Int> = misses

    fun unlock(pin: String) { viewModelScope.launch { if (!lock.unlock(pin)) misses.update { it + 1 } else misses.value = 0 } }
    fun unlockWithBiometric() = lock.unlockWithBiometric()
    fun forget() = act("forget", { engine.disconnect(); session.signOut() }) { lock.clearPin(); send(Unit) }
}
