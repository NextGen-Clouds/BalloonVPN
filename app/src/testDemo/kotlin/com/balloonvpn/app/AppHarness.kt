package com.balloonvpn.app

import java.util.concurrent.TimeUnit
import org.robolectric.shadows.ShadowLooper
import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings.Global
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.balloonvpn.core.designsystem.buddy.BuddyImages
import com.balloonvpn.core.designsystem.component.Backdrop
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Overlay
import com.balloonvpn.core.designsystem.component.OverlayLayer
import com.balloonvpn.core.designsystem.component.behindGlass
import com.balloonvpn.core.designsystem.theme.Accent
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.BalloonTheme
import com.balloonvpn.core.domain.ClubRepository
import com.balloonvpn.core.domain.DemoControls
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.SettingsRepository
import com.balloonvpn.core.domain.StoreRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.WardrobeRepository
import com.balloonvpn.core.model.AppLanguage
import com.balloonvpn.core.ui.AppLocale
import com.balloonvpn.core.ui.ConnectGate
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.style
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.io.File
import javax.inject.Inject

typealias AppRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

/** The demo's real objects, ready for a test to put the app in any situation. */
class Demo @Inject constructor(
    val engine: VpnEngine, val controls: DemoControls, val settings: SettingsRepository, val session: SessionRepository, val subscriptions: SubscriptionRepository, val store: StoreRepository, val club: ClubRepository, val wardrobe: WardrobeRepository,
) {
    fun signIn(language: AppLanguage = AppLanguage.PERSIAN) = runBlocking {
        withTimeout(20_000) {
            session.session.first { it !is Load.Loading }
            settings.update { it.copy(language = language, onboarded = true, animations = false) }
            session.requestPhoneCode("09120000000")
            session.confirmPhone("09120000000", "12345")
            subscriptions.activeId.first { it != null }
        }
    }

    fun connect() = runBlocking {
        engine.onPermissionResult(true)
        withTimeout(20_000) { engine.state.first { it is VpnState.Connected }; engine.traffic.first { it.history.size > 1 } }
    }
}

/** Pictures and texts must not depend on a running animation or a background thread. The phone is online. */
fun stillLife() {
    BuddyImages.immediate = true
    val network = ApplicationProvider.getApplicationContext<Application>().getSystemService(ConnectivityManager::class.java)
    val abilities = ShadowNetworkCapabilities.newInstance()
    shadowOf(abilities).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    shadowOf(network).setNetworkCapabilities(network.activeNetwork, abilities)
    Global.putFloat(ApplicationProvider.getApplicationContext<Application>().contentResolver, Global.ANIMATOR_DURATION_SCALE, 0f)
}

/** Shows single screens of the app with the real demo data behind them. */
class Stage(private val rule: AppRule, private val demo: Demo, private val folder: String) {
    var language by mutableStateOf(AppLanguage.PERSIAN)
    var dark by mutableStateOf(true)
    private var shown by mutableStateOf<Pair<Int, @Composable () -> Unit>>(0 to {})
    val pictures = mutableListOf<String>()

    fun open() = rule.activity.runOnUiThread {
        rule.activity.setContent {
            AppLocale(language) {
                BalloonTheme(dark, Accent.BLUE, language == AppLanguage.PERSIAN, animations = false) {
                    val overlay = remember { Overlay() }
                    val backdrop = remember { Backdrop() }
                    val look by demo.wardrobe.look.collectAsState()
                    CompositionLocalProvider(LocalOverlay provides overlay, LocalBuddyStyle provides look.style()) {
                        ConnectGate(demo.engine, demo.controls) {
                            Box(Modifier.fillMaxSize().background(Balloon.colors.background)) {
                                Box(Modifier.fillMaxSize().behindGlass(backdrop)) { key(shown.first) { shown.second() } }
                                OverlayLayer(overlay, backdrop, "close")
                            }
                        }
                    }
                }
            }
        }
    }

    /** Shows [content], lets [act] use it and takes its picture. */
    fun shot(name: String, content: (@Composable () -> Unit)? = null, wait: Long = 0, act: () -> Unit = {}) {
        if (content != null) rule.runOnUiThread { shown = shown.first + 1 to content }
        rule.waitForIdle()
        if (wait > 0) {
            Thread.sleep(wait)
            letTimePass(wait)
            rule.waitForIdle()
        }
        act()
        rule.waitForIdle()
        val file = File(System.getProperty("pictures")!!, "$folder/${"%02d".format(pictures.size)}-$name.png")
        rule.onNode(isRoot()).captureRoboImage(file.path)
        assertTrue(file.length() > 4_000)
        pictures += name
    }
}

/** The clock of the test phone stands still. What waits on the main thread needs it to move. */
fun letTimePass(ms: Long) = ShadowLooper.idleMainLooper(ms, TimeUnit.MILLISECONDS)
