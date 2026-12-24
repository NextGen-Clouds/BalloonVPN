package com.balloonvpn.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.balloonvpn.core.designsystem.component.Backdrop
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Overlay
import com.balloonvpn.core.designsystem.component.OverlayLayer
import com.balloonvpn.core.designsystem.component.behindGlass
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Accent
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.BalloonTheme
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.SettingsRepository
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccentChoice
import com.balloonvpn.core.model.AppLanguage
import com.balloonvpn.core.model.ThemeChoice
import com.balloonvpn.core.ui.AppLocale
import com.balloonvpn.core.ui.ConnectGate
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalConnector
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.LocalScreenScope
import com.balloonvpn.core.ui.LocalSharedScope
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.Navigator
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.style
import com.balloonvpn.feature.auth.LoginScreen
import com.balloonvpn.feature.club.ReferralScreen
import com.balloonvpn.feature.club.WardrobeScreen
import com.balloonvpn.feature.home.NoticesScreen
import com.balloonvpn.feature.onboarding.OnboardingScreen
import com.balloonvpn.feature.onboarding.SplashScreen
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
import com.balloonvpn.feature.store.GatewayScreen
import com.balloonvpn.feature.store.OrderResultScreen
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
import com.balloonvpn.feature.widgets.Outside
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.balloonvpn.core.ui.R as Ui

/** Language, colours, the connection gate, and the layers of the window: screens, the lock, then sheets and toasts. */
@Composable
fun BalloonRoot(model: AppViewModel, onBars: (dark: Boolean) -> Unit = {}) {
    val settings by model.settings.collectAsStateWithLifecycle()
    val session by model.session.collectAsStateWithLifecycle()
    val look by model.look.collectAsStateWithLifecycle()
    val locked by model.locked.collectAsStateWithLifecycle()
    var opening by rememberSaveable { mutableStateOf(true) }
    val dark = when (settings.theme) {
        ThemeChoice.DARK -> true
        ThemeChoice.LIGHT -> false
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
    }
    LaunchedEffect(dark, opening) { onBars(dark || opening) }
    AppLocale(settings.language) {
        BalloonTheme(dark, if (settings.accent == AccentChoice.BLUE) Accent.BLUE else Accent.VIOLET, settings.language == AppLanguage.PERSIAN, settings.animations, settings.haptics) {
            val overlay = remember { Overlay() }
            val backdrop = remember { Backdrop() }
            CompositionLocalProvider(LocalOverlay provides overlay, LocalBuddyStyle provides remember(look) { look.style() }) {
                ConnectGate(model.engine, model.demo) {
                    Box(Modifier.fillMaxSize().background(Balloon.colors.background)) {
                        Box(Modifier.fillMaxSize().behindGlass(backdrop).then(if (locked) Modifier.clearAndSetSemantics { } else Modifier)) {
                            if (opening) SplashScreen(ready = session !is Load.Loading) { opening = false; model.connectOnLaunch() }
                            else Screens(model, start = if (!settings.onboarded) Route.Onboarding else if (session.valueOrNull == null) Route.Login() else Route.Main)
                        }
                        OverlayLayer(overlay, backdrop, stringResource(Ui.string.close))
                        // over the sheets of the screens below, and with a layer of its own
                        if (locked && !opening) Locked()
                    }
                }
            }
        }
    }
}

@Composable
private fun Locked() {
    val overlay = remember { Overlay() }
    val backdrop = remember { Backdrop() }
    CompositionLocalProvider(LocalOverlay provides overlay) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().behindGlass(backdrop)) { LockScreen(onForgotten = {}) }
            OverlayLayer(overlay, backdrop, stringResource(Ui.string.close))
        }
    }
}

private class AppNavigator(private val nav: NavHostController, private val tab: MutableState<MainTab>) : Navigator {
    override fun go(route: Route) = nav.navigate(route) { launchSingleTop = true }

    override fun back() {
        // a second tap during the animation must not close one more screen
        if (nav.currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) nav.popBackStack()
    }

    override fun tab(tab: MainTab) {
        this.tab.value = tab
        if (!nav.popBackStack<Route.Main>(inclusive = false)) reset(Route.Main)
    }

    override fun reset(route: Route) {
        if (route != Route.Main) tab.value = MainTab.HOME
        nav.navigate(route) { popUpTo(nav.graph.id) { inclusive = true } }
    }

    override fun replace(route: Route) {
        val here = nav.currentBackStackEntry?.destination?.id
        nav.navigate(route) { if (here != null) popUpTo(here) { inclusive = true } }
    }
}

@Composable
private fun Screens(model: AppViewModel, start: Route) {
    val first = remember { start }
    val nav = rememberNavController()
    val tab = rememberSaveable { mutableStateOf(MainTab.HOME) }
    val navigator = remember(nav) { AppNavigator(nav, tab) }
    val session by model.session.collectAsStateWithLifecycle()
    val asked by model.asked.collectAsStateWithLifecycle()
    val connector = LocalConnector.current
    LaunchedEffect(asked, session) {
        if (asked == null || session.valueOrNull == null) return@LaunchedEffect
        navigator.tab(if (asked == Outside.SERVERS) MainTab.SERVERS else MainTab.HOME)
        if (asked == Outside.CONNECT) connector.connect()
        model.opened()
    }
    // the session ended elsewhere: forgotten PIN, account deleted, signed out on another phone
    LaunchedEffect(session) {
        val signedOut = session is Load.Ready && session.valueOrNull == null
        val entry = nav.currentBackStackEntry?.destination
        if (signedOut && entry != null && !entry.hasRoute<Route.Onboarding>() && !entry.hasRoute<Route.Login>()) navigator.reset(Route.Login())
    }
    AskForNotifications(model)
    val motion = Balloon.motion
    // forward goes towards the reading direction, back returns from there
    val towards = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    CompositionLocalProvider(LocalNavigator provides navigator) {
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedScope provides this) {
                NavHost(
                    nav, first, Modifier.fillMaxSize(),
                    enterTransition = { fadeIn(motion.screen()) + slideInHorizontally(motion.screen()) { it / 6 * towards } },
                    exitTransition = { fadeOut(motion.screen()) + slideOutHorizontally(motion.screen()) { -it / 10 * towards } },
                    popEnterTransition = { fadeIn(motion.screen()) + slideInHorizontally(motion.screen()) { -it / 10 * towards } },
                    popExitTransition = { fadeOut(motion.screen()) + slideOutHorizontally(motion.screen()) { it / 6 * towards } },
                ) { screens(navigator, tab) }
            }
        }
    }
}

private inline fun <reified T : Route> NavGraphBuilder.screen(crossinline content: @Composable (T) -> Unit) =
    composable<T> { entry -> CompositionLocalProvider(LocalScreenScope provides this) { content(remember(entry) { entry.toRoute<T>() }) } }

private fun NavGraphBuilder.screens(navigator: Navigator, tab: MutableState<MainTab>) {
    screen<Route.Onboarding> { Onboarding(navigator) }
    screen<Route.Login> { LoginScreen(it.restore, onSignedIn = { navigator.reset(Route.Main) }) }
    screen<Route.Main> { MainTabs(tab) }

    screen<Route.ServerDetails> { ServerDetailsScreen(it.id) }
    screen<Route.PlanDetails> { PlanDetailsScreen(it.id, it.renew) }
    screen<Route.Renew> { RenewScreen(it.subscriptionId) }
    screen<Route.Checkout> { CheckoutScreen(it) }
    screen<Route.Gateway> { GatewayScreen(it.orderId) }
    screen<Route.OrderResult> { OrderResultScreen(it.orderId) }
    screen<Route.Orders> { OrdersScreen() }

    screen<Route.Subscriptions> { SubscriptionsScreen() }
    screen<Route.SubscriptionDetails> { SubscriptionDetailsScreen(it.id) }
    screen<Route.Devices> { DevicesScreen(it.id) }
    screen<Route.ExtraTraffic> { ExtraTrafficScreen(it.id) }
    screen<Route.Usage> { UsageScreen(it.id) }

    screen<Route.Wallet> { WalletScreen() }
    screen<Route.Wardrobe> { WardrobeScreen() }
    screen<Route.Referral> { ReferralScreen() }

    screen<Route.Support> { SupportScreen() }
    screen<Route.Chat> { ChatScreen() }
    screen<Route.NewTicket> { NewTicketScreen(it.topic, it.text) }
    screen<Route.TicketDetails> { TicketScreen(it.id) }
    screen<Route.Guides> { GuidesScreen(it.group) }
    screen<Route.Doctor> { DoctorScreen() }
    screen<Route.NetworkStatus> { StatusScreen() }
    screen<Route.Notices> { NoticesScreen() }

    screen<Route.EditProfile> { EditProfileScreen() }
    screen<Route.Settings> { SettingsScreen() }
    screen<Route.SplitTunnel> { SplitTunnelScreen() }
    screen<Route.Sessions> { SessionsScreen() }
    screen<Route.PinSetup> { PinSetupScreen() }
    screen<Route.SystemVpn> { SystemVpnScreen() }
    screen<Route.About> { AboutScreen() }
    screen<Route.Legal> { LegalScreen(it.page) }
    screen<Route.DemoPanel> { DemoPanelScreen() }
}

@Composable
private fun Onboarding(navigator: Navigator, model: OnboardedViewModel = hiltViewModel()) = OnboardingScreen {
    model.done()
    navigator.reset(if (model.signedIn) Route.Main else Route.Login())
}

@HiltViewModel
class OnboardedViewModel @Inject constructor(private val settings: SettingsRepository, private val session: SessionRepository) : ViewModel() {
    val signedIn: Boolean get() = session.session.value.valueOrNull != null
    fun done() = settings.update { it.copy(onboarded = true) }
}

/** Asked after the first connection, when it is clear what notifications are for. */
@Composable
private fun AskForNotifications(model: AppViewModel) {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    val state by model.engine.state.collectAsStateWithLifecycle()
    val memory = remember { context.getSharedPreferences("asked", Context.MODE_PRIVATE) }
    var asking by rememberSaveable { mutableStateOf(false) }
    val system = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val on = state is VpnState.Connected
    LaunchedEffect(on) {
        if (!on || memory.getBoolean("notifications", false) || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return@LaunchedEffect
        delay(1_800)
        memory.edit { putBoolean("notifications", true) }
        asking = true
    }
    BalloonSheet(asking, { asking = false }, stringResource(R.string.notify_title)) {
        Text(stringResource(R.string.notify_text), style = Balloon.type.secondary, color = Balloon.colors.text2)
        BalloonButton(stringResource(R.string.notify_yes), { asking = false; system.launch(Manifest.permission.POST_NOTIFICATIONS) }, Modifier.fillMaxWidth(), icon = BalloonIcons.Bell)
        BalloonButton(stringResource(R.string.notify_no), { asking = false }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    }
}
