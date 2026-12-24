package com.balloonvpn.feature.widgets

import android.graphics.drawable.Icon
import com.balloonvpn.core.ui.Format
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.StringRes
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.domain.DemoControls
import com.balloonvpn.core.domain.NoticeRepository
import com.balloonvpn.core.domain.SettingsRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.VpnProblem
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.WardrobeRepository
import com.balloonvpn.core.domain.busyOrOn
import com.balloonvpn.core.domain.server
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AppLanguage
import com.balloonvpn.core.model.BuddyLook
import com.balloonvpn.core.model.NoticeKind
import com.balloonvpn.core.model.Subscription
import com.balloonvpn.core.ui.icon
import com.balloonvpn.core.ui.inLanguage
import com.balloonvpn.core.ui.words
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.balloonvpn.core.designsystem.R as Art

/** What the outside of the app shows. Widgets, the tile and the notification all read the same one. */
data class OutsideState(
    val vpn: VpnState = VpnState.Idle, val subscription: Subscription? = null, val language: AppLanguage = AppLanguage.PERSIAN, val look: BuddyLook = BuddyLook(), val showSpeed: Boolean = true,
)

@Singleton
class Outside @Inject constructor(
    @ApplicationContext private val context: Context, val engine: VpnEngine, private val demo: DemoControls, private val notices: NoticeRepository, private val settings: SettingsRepository, wardrobe: WardrobeRepository, subscriptions: SubscriptionRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val active = combine(subscriptions.subscriptions, subscriptions.activeId) { load, id -> load.valueOrNull.orEmpty().let { list -> list.firstOrNull { it.id == id } ?: list.firstOrNull() } }
    val state: StateFlow<OutsideState> = combine(engine.state, active, settings.settings, wardrobe.look) { vpn, sub, s, look -> OutsideState(vpn, sub, s.language, look, s.showSpeed) }
        .stateIn(scope, SharingStarted.Eagerly, OutsideState())
    val isDemo: Boolean get() = demo.enabled

    /** The app in the user's language, also where Android has no idea of it. */
    fun words(): Context = context.inLanguage(state.value.language)

    /** Keeps widgets and the tile up to date for as long as the process lives. [visible] is true while the app is on screen. */
    fun start(visible: StateFlow<Boolean>) {
        scope.launch {
            state.collectLatest {
                delay(60) // several changes at once are drawn once
                updateWidgets(context)
                TileService.requestListeningState(context, ComponentName(context, BalloonTile::class.java))
            }
        }
        scope.launch {
            // the speed on the large widget; five seconds is often enough for a home screen
            while (true) {
                delay(5_000)
                if (state.value.showSpeed && state.value.vpn is VpnState.Connected && !visible.value) updateSpeed(context)
            }
        }
        scope.launch {
            createChannels(words())
            var known: Set<String>? = null
            notices.notices.collect { list ->
                val seen = known
                known = list.map { it.id }.toSet()
                if (seen == null || seen.isEmpty() || visible.value) return@collect
                list.filter { it.id !in seen && !it.read && wanted(it.kind) }.forEach { post(words(), it, state.value.language) }
            }
        }
    }

    private fun wanted(kind: NoticeKind): Boolean = settings.settings.value.let { s ->
        when (kind.channel) {
            Channel.OFFERS -> s.notifyOffers
            Channel.CLUB -> s.notifyClub
            Channel.SUPPORT -> s.notifySupport
            else -> s.notifyService
        }
    }

    /** One tap outside the app: stops what runs, starts when nothing does, and opens the app when it needs an answer first. */
    fun toggle(): Boolean = when {
        engine.state.value.busyOrOn -> { engine.disconnect(); true }
        !engine.permitted.value || state.value.subscription?.usable != true -> false
        else -> { engine.connect(); true }
    }

    companion object {
        /** The extra that names what the app should open: [CONNECT] or [SERVERS]. */
        const val OPEN = "com.balloonvpn.OPEN"
        const val CONNECT = "connect"
        const val SERVERS = "servers"

        fun of(context: Context): Outside = EntryPointAccessors.fromApplication(context.applicationContext, OutsideEntry::class.java).outside()

        fun appIntent(context: Context, open: String? = null): Intent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP).apply { if (open != null) putExtra(OPEN, open) }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface OutsideEntry {
    fun outside(): Outside
    fun notice(): ConnectionNotice
}

/** One or two words for the current state. */
@get:StringRes
internal val OutsideState.words: Int
    get() = when (val v = vpn) {
        is VpnState.Connected -> R.string.out_on
        VpnState.Preparing, is VpnState.Connecting -> R.string.out_connecting
        is VpnState.Reconnecting -> R.string.out_reconnecting
        VpnState.Disconnecting -> R.string.out_stopping
        is VpnState.Error -> when (v.problem) {
            VpnProblem.EXPIRED -> R.string.out_expired
            VpnProblem.TRAFFIC_FINISHED -> R.string.out_empty
            VpnProblem.NO_SUBSCRIPTION -> R.string.out_no_plan
            VpnProblem.NO_INTERNET -> R.string.out_offline
            else -> R.string.out_problem
        }
        VpnState.Idle, VpnState.Disconnected -> if (subscription == null) R.string.out_no_plan else R.string.out_ready
    }

internal val OutsideState.mood: BuddyMood
    get() = when (val v = vpn) {
        is VpnState.Connected -> BuddyMood.FLOATING
        VpnState.Preparing, is VpnState.Connecting -> BuddyMood.RISING
        is VpnState.Reconnecting -> BuddyMood.SEARCHING
        is VpnState.Error -> when (v.problem) {
            VpnProblem.EXPIRED -> BuddyMood.OUT_OF_TIME
            VpnProblem.TRAFFIC_FINISHED -> BuddyMood.OUT_OF_AIR
            VpnProblem.NO_INTERNET -> BuddyMood.RAINED_ON
            else -> BuddyMood.WORRIED
        }
        else -> BuddyMood.WAITING
    }

/** Buttons in the notification. */
class OutsideActions : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val outside = Outside.of(context)
        when (intent.action) {
            DISCONNECT -> outside.engine.disconnect()
            RECONNECT -> outside.engine.connect()
        }
    }

    internal companion object {
        const val DISCONNECT = "com.balloonvpn.DISCONNECT"
        const val RECONNECT = "com.balloonvpn.RECONNECT"
    }
}

class BalloonTile : TileService() {
    private var scope: CoroutineScope? = null

    override fun onStartListening() {
        val outside = Outside.of(this)
        scope?.cancel()
        scope = MainScope().also { s -> s.launch { outside.state.collect { show(outside, it) } } }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
    }

    private fun show(outside: Outside, s: OutsideState) {
        val tile = qsTile ?: return
        val words = outside.words()
        tile.icon = Icon.createWithResource(this, Art.drawable.ic_balloon_mark)
        tile.label = words.getString(R.string.tile_name)
        tile.state = if (s.vpn.busyOrOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        val now = words.getString(s.words)
        val place = (s.vpn as? VpnState.Connected)?.server?.let { Format(words.resources, s.language == AppLanguage.PERSIAN).text(it.country.name) }
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = place ?: now
        tile.contentDescription = tile.label.toString() + ", " + now + (place?.let { ", $it" } ?: "")
        tile.updateTile()
    }

    override fun onClick() {
        if (isLocked) unlockAndRun(::press) else press()
    }

    private fun press() {
        if (Outside.of(this).toggle()) return
        val open = Outside.appIntent(this, Outside.CONNECT)
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        else @SuppressLint("StartActivityAndCollapseDeprecated") @Suppress("DEPRECATION") startActivityAndCollapse(open)
    }
}
