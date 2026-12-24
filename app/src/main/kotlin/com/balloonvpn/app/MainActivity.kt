package com.balloonvpn.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import com.balloonvpn.core.domain.AppLock
import com.balloonvpn.core.domain.DemoControls
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.SettingsRepository
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.WardrobeRepository
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.BuddyLook
import com.balloonvpn.core.model.Session
import com.balloonvpn.core.model.Settings
import com.balloonvpn.feature.widgets.Outside
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val model: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) model.open(intent.getStringExtra(Outside.OPEN))
        setContent { BalloonRoot(model) { dark -> bars(dark) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        model.open(intent.getStringExtra(Outside.OPEN))
    }

    private fun bars(dark: Boolean) {
        val clear = android.graphics.Color.TRANSPARENT
        val style = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, android.graphics.Color.BLACK)
        enableEdgeToEdge(style, style)
    }
}

@HiltViewModel
class AppViewModel @Inject constructor(val engine: VpnEngine, val demo: DemoControls, settings: SettingsRepository, session: SessionRepository, wardrobe: WardrobeRepository, private val lock: AppLock) : ViewModel() {
    val settings: StateFlow<Settings> = settings.settings
    val session: StateFlow<Load<Session?>> = session.session
    val look: StateFlow<BuddyLook> = wardrobe.look
    val locked: StateFlow<Boolean> = lock.locked
    private val _asked = MutableStateFlow<String?>(null)

    /** What a widget, the tile or a notification asked the app to open. */
    val asked: StateFlow<String?> = _asked

    fun open(what: String?) { if (what != null) _asked.value = what }
    fun opened() { _asked.value = null }

    /** Once per start of the app, when the user chose so in the settings. */
    fun connectOnLaunch() {
        val s = settings.value
        if (s.connectOnLaunch && engine.permitted.value && engine.state.value == VpnState.Idle && session.value.valueOrNull != null) engine.connect()
    }
}
