package com.balloonvpn.app

import android.app.Application
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.balloonvpn.core.domain.DemoConnection
import com.balloonvpn.core.domain.DemoSubscription
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AppLanguage
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.Route
import com.balloonvpn.feature.auth.LoginScreen
import com.balloonvpn.feature.club.ReferralScreen
import com.balloonvpn.feature.club.WardrobeScreen
import com.balloonvpn.feature.home.NoticesScreen
import com.balloonvpn.feature.onboarding.OnboardingScreen
import com.balloonvpn.feature.profile.EditProfileScreen
import com.balloonvpn.feature.servers.ServerDetailsScreen
import com.balloonvpn.feature.settings.AboutScreen
import com.balloonvpn.feature.settings.DemoPanelScreen
import com.balloonvpn.feature.settings.LegalScreen
import com.balloonvpn.feature.settings.LockScreen
import com.balloonvpn.feature.settings.PinSetupScreen
import com.balloonvpn.feature.settings.SessionsScreen
import com.balloonvpn.feature.settings.SettingsScreen
import com.balloonvpn.feature.settings.SplitTunnelScreen
import com.balloonvpn.feature.settings.SystemVpnScreen
import com.balloonvpn.feature.store.CheckoutScreen
import com.balloonvpn.feature.store.OrdersScreen
import com.balloonvpn.feature.store.PlanDetailsScreen
import com.balloonvpn.feature.store.RenewScreen
import com.balloonvpn.feature.subscriptions.DevicesScreen
import com.balloonvpn.feature.subscriptions.ExtraTrafficScreen
import com.balloonvpn.feature.subscriptions.SubscriptionDetailsScreen
import com.balloonvpn.feature.subscriptions.SubscriptionsScreen
import com.balloonvpn.feature.subscriptions.UsageScreen
import com.balloonvpn.feature.support.ChatScreen
import com.balloonvpn.feature.support.DoctorScreen
import com.balloonvpn.feature.support.GuidesScreen
import com.balloonvpn.feature.support.NewTicketScreen
import com.balloonvpn.feature.support.StatusScreen
import com.balloonvpn.feature.support.SupportScreen
import com.balloonvpn.feature.support.TicketScreen
import com.balloonvpn.feature.wallet.WalletScreen
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

private const val PHONE = "w393dp-h852dp-xhdpi"

/** Every screen, drawn with the demo's data. The pictures are for people; a crash or an endless wait fails the test. */
abstract class Screens {
    @get:Rule(order = 0) val hilt by lazy { HiltAndroidRule(this) }
    @get:Rule(order = 1) val still = object : ExternalResource() { override fun before() = stillLife() }
    @get:Rule(order = 2) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var demo: Demo

    @Before fun ready() = hilt.inject()

    protected fun stage(folder: String, language: AppLanguage = AppLanguage.PERSIAN, dark: Boolean = true): Stage {
        demo.signIn(language)
        return Stage(compose, demo, folder).also { it.language = language; it.dark = dark; it.open() }
    }

    @Composable protected fun tabs(tab: MainTab) = MainTabs(remember { mutableStateOf(tab) })

    protected fun Stage.main() {
        shot("home-off", { tabs(MainTab.HOME) })
        demo.connect()
        shot("home-on", { tabs(MainTab.HOME) })
        shot("servers", { tabs(MainTab.SERVERS) })
        shot("store", { tabs(MainTab.STORE) })
        shot("club", { tabs(MainTab.CLUB) })
        shot("profile", { tabs(MainTab.PROFILE) })
    }

    protected fun Stage.places() {
        val sub = demo.subscriptions.activeId.value!!
        val plan = runBlocking { demo.store.plans.first { it.valueOrNull != null }.valueOrNull!![1].id }
        val server = "de-01"
        shot("server", { ServerDetailsScreen(server) })
        shot("plan", { PlanDetailsScreen(plan, null) })
        shot("renew", { RenewScreen(sub) })
        shot("checkout", { CheckoutScreen(Route.Checkout(planId = plan)) }, wait = 2_000)
        shot("orders", { OrdersScreen() })
        shot("subscriptions", { SubscriptionsScreen() })
        shot("subscription", { SubscriptionDetailsScreen(sub) })
        shot("devices", { DevicesScreen(sub) })
        shot("traffic", { ExtraTrafficScreen(sub) })
        shot("usage", { UsageScreen(sub) }, wait = 2_000)
        shot("wallet", { WalletScreen() })
        shot("wardrobe", { WardrobeScreen() })
        shot("referral", { ReferralScreen() })
    }

    protected fun Stage.help() {
        shot("support", { SupportScreen() })
        shot("chat", { ChatScreen() })
        shot("new-ticket", { NewTicketScreen(null, null) })
        shot("ticket", { TicketScreen("T-2841") })
        shot("guides", { GuidesScreen("FAQ") })
        shot("doctor", { DoctorScreen() })
        shot("status", { StatusScreen() })
        shot("notices", { NoticesScreen() })
    }

    protected fun Stage.settings() {
        shot("edit-profile", { EditProfileScreen() })
        shot("settings", { SettingsScreen() })
        shot("split", { SplitTunnelScreen() }, wait = 300)
        shot("sessions", { SessionsScreen() })
        shot("pin", { PinSetupScreen() })
        shot("lock", { LockScreen({}) })
        shot("system-vpn", { SystemVpnScreen() })
        shot("about", { AboutScreen() })
        shot("legal", { LegalScreen("privacy") })
        shot("demo", { DemoPanelScreen() })
        shot("onboarding", { OnboardingScreen {} })
        shot("login", { LoginScreen(false, {}) })
    }
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = PHONE)
class PersianScreensTest : Screens() {
    @Test fun persianMain() = stage("fa-main").main()
    @Test fun persianPlaces() = stage("fa-places").places()
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = PHONE)
class PersianHelpTest : Screens() {
    @Test fun persianHelp() = stage("fa-help").help()
    @Test fun persianSettings() = stage("fa-settings").settings()
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = PHONE)
class EnglishScreensTest : Screens() {
    @Test fun englishMain() = stage("en-main", AppLanguage.ENGLISH).main()
    @Test fun englishPlaces() = stage("en-places", AppLanguage.ENGLISH).places()
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = PHONE)
class EnglishHelpTest : Screens() {
    @Test fun englishHelp() = stage("en-help", AppLanguage.ENGLISH).help()
    @Test fun englishSettings() = stage("en-settings", AppLanguage.ENGLISH).settings()
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = PHONE)
class LightScreensTest : Screens() {
    @Test fun lightMain() = stage("light-main", dark = false).main()
    @Test fun lightPlaces() = stage("light-places", dark = false).places()
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = "w320dp-h568dp-xhdpi")
class SmallScreensTest : Screens() {
    @Test fun smallMain() = stage("small-main").main()
    @Test fun smallPlaces() = stage("small-places").places()
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = PHONE)
class SituationsTest : Screens() {
    @Test
    fun situations() = stage("fa-states").run {
        fun state(name: String, change: () -> Unit) { change(); shot(name, { tabs(MainTab.HOME) }, wait = 3_200) }
        state("offline") { demo.controls.set { it.copy(offline = true) }; demo.engine.connect() }
        state("fails") { demo.engine.onPermissionResult(true); demo.controls.set { it.copy(offline = false, connection = DemoConnection.FAILS) }; demo.engine.connect() }
        state("expired") { demo.controls.set { it.copy(connection = DemoConnection.WORKS, subscription = DemoSubscription.EXPIRED) }; demo.engine.connect() }
        state("no-traffic") { demo.controls.set { it.copy(subscription = DemoSubscription.TRAFFIC_FINISHED) }; demo.engine.connect() }
        state("no-plan") { demo.controls.set { it.copy(subscription = DemoSubscription.NONE) }; demo.engine.connect() }
        demo.controls.set { it.copy(subscription = DemoSubscription.HEALTHY) }
        demo.connect()
        demo.controls.dropConnection()
        runBlocking { demo.engine.state.first { it is VpnState.Reconnecting } }
        shot("reconnecting", { tabs(MainTab.HOME) })
    }
}
