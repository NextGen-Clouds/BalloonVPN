package com.balloonvpn.app

import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.balloonvpn.core.domain.VpnState
import com.balloonvpn.core.domain.busyOrOn
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.ActivationState
import com.balloonvpn.core.model.AppLanguage
import com.balloonvpn.core.model.PaymentState
import com.balloonvpn.core.ui.inLanguage
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.balloonvpn.core.ui.R as Ui
import com.balloonvpn.feature.auth.R as Auth
import com.balloonvpn.feature.home.R as Home
import com.balloonvpn.feature.onboarding.R as Intro
import com.balloonvpn.feature.settings.R as Prefs
import com.balloonvpn.feature.store.R as Store

/** The app as a person uses it: the real window, the real navigation, one tap after another. */
abstract class Flows {
    @get:Rule(order = 0) val hilt by lazy { HiltAndroidRule(this) }
    @get:Rule(order = 1) val still = object : ExternalResource() { override fun before() = stillLife() }
    @get:Rule(order = 2) val compose = createAndroidComposeRule<MainActivity>()
    @Inject lateinit var demo: Demo
    protected var language = AppLanguage.PERSIAN

    @Before fun ready() = hilt.inject()

    protected fun say(@StringRes id: Int, vararg with: Any): String = compose.activity.inLanguage(language).getString(id, *with)

    /** A thing to tap: a visible text or the name of an icon. */
    private fun thing(text: String): SemanticsMatcher = hasText(text) or hasContentDescription(text)
    protected fun see(text: String, ms: Long = 15_000) = see(thing(text), text, ms)

    protected fun see(what: SemanticsMatcher, name: String, ms: Long = 15_000) = try {
        until(name, ms) { compose.onAllNodes(what).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: ComposeTimeoutException) {
        val seen = compose.onAllNodes(isRoot()).fetchSemanticsNodes().flatMap { words(it) }
        throw AssertionError("\"$name\" did not appear. On the screen: $seen", e)
    }

    private fun words(node: SemanticsNode): List<String> =
        node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text } + node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() } + node.children.flatMap(::words)

    protected fun gone(text: String, ms: Long = 15_000) = until("no $text", ms) { compose.onAllNodes(thing(text)).fetchSemanticsNodes().isEmpty() }

    protected fun tap(text: String) {
        see(text)
        tap(compose.onAllNodes(thing(text)).onFirst())
    }

    /** Like a finger: what is still behind the tab bar is pulled up before it is tapped. */
    protected fun tap(node: SemanticsNodeInteraction) {
        runCatching { node.performScrollTo() }
        val page = compose.onAllNodes(isRoot()).onFirst()
        val height = page.fetchSemanticsNode().size.height
        val tabs = compose.onAllNodes(thing(say(R.string.tab_store))).fetchSemanticsNodes().isNotEmpty()
        if (tabs && SemanticsProperties.Selected !in node.fetchSemanticsNode().config && node.fetchSemanticsNode().boundsInRoot.center.y > height * .86f) page.performTouchInput { swipeUp(startY = height * .7f, endY = height * .45f, durationMillis = 400) }
        compose.waitForIdle()
        node.performClick()
        compose.waitForIdle()
    }

    protected fun until(what: String, ms: Long = 20_000, check: () -> Boolean) = compose.waitUntil(what, ms) { letTimePass(20); check() }

    /** From the first start to Home, as the existing customer of the demo. */
    protected fun arrive() {
        tap(say(Intro.string.intro_skip))
        see(say(Auth.string.login_title))
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("09120000000")
        tap(say(Auth.string.login_send))
        see(say(Auth.string.code_title))
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("12345")
        see(say(Home.string.off_title))
    }
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = "w393dp-h852dp-xhdpi")
class ConnectionFlowTest : Flows() {
    @Test
    fun `first start, sign in, allow, connect, disconnect`() {
        arrive()
        assertEquals(AccessLevel.FULL, demo.session.session.value.valueOrNull?.access)

        tap(say(Home.string.orb_label))
        see(say(Ui.string.perm_title))
        assertFalse("nothing starts before the permission", demo.engine.state.value.busyOrOn)
        tap(say(Ui.string.perm_allow))
        see(say(Home.string.on_title))
        assertTrue(demo.engine.state.value is VpnState.Connected)

        tap(say(Home.string.orb_label))
        see(say(Home.string.off_title))
        assertEquals(VpnState.Disconnected, demo.engine.state.value)
    }

    @Test
    fun `refusing the permission explains itself and can be tried again`() {
        arrive()
        tap(say(Home.string.orb_label))
        tap(say(Ui.string.perm_deny))
        see(say(Home.string.error_permission))
        tap(say(Home.string.error_retry))
        tap(say(Ui.string.perm_allow))
        see(say(Home.string.on_title))
    }

    @Test
    fun `the part of the power button below the circle answers too`() {
        arrive()
        compose.onNodeWithContentDescription(say(Home.string.orb_label)).performTouchInput { click(bottomCenter + Offset(0f, 14.dp.toPx())) }
        see(say(Ui.string.perm_title))
    }

    @Test
    fun `cancelling while connecting stays cancelled`() {
        arrive()
        demo.engine.onPermissionResult(true)
        see(say(Home.string.connecting_title))
        tap(say(Home.string.orb_label))
        see(say(Home.string.off_title))
        Thread.sleep(3_000)
        compose.waitForIdle()
        assertEquals(VpnState.Disconnected, demo.engine.state.value)
        compose.onAllNodesWithText(say(Home.string.off_title)).onFirst().assertIsDisplayed()
    }

    @Test
    fun `offline is said on Home and ends when the network is back`() {
        arrive()
        demo.controls.set { it.copy(offline = true) }
        see(say(Home.string.offline_note))
        demo.controls.set { it.copy(offline = false) }
        gone(say(Home.string.offline_note))
    }
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = "w393dp-h852dp-xhdpi")
class PurchaseFlowTest : Flows() {
    private fun orders() = runBlocking { demo.store.orders.first() }

    private fun toBank() {
        tap(say(R.string.tab_store))
        tap(say(Store.string.plan_buy))
        tap(say(Store.string.plan_continue))
        see(say(Store.string.checkout_total))
        val pay = say(Store.string.checkout_pay, "").trim()
        val button = hasText(pay, substring = true)
        see(button, pay)
        tap(compose.onAllNodes(button).onLast())
        see(say(Store.string.gateway_question))
    }

    @Test
    fun `a failed payment gives nothing and says so, a second one works`() {
        arrive()
        val before = demo.subscriptions.subscriptions.value.valueOrNull!!.size
        val known = orders().size
        toBank()
        tap(say(Store.string.gateway_fail))
        until("the order fails") { orders().size == known + 1 && orders().any { it.payment == PaymentState.FAILED } }
        see(say(Store.string.result_failed))
        assertEquals(before, demo.subscriptions.subscriptions.value.valueOrNull!!.size)

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        toBank()
        tap(say(Store.string.gateway_success))
        see(say(Store.string.result_success))
        until("the plan is active") { orders().any { it.activation == ActivationState.ACTIVE && it.payment == PaymentState.SUCCESSFUL } && demo.subscriptions.subscriptions.value.valueOrNull!!.size == before + 1 }
    }
}

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class, qualifiers = "w393dp-h852dp-xhdpi")
class SettingsFlowTest : Flows() {
    @Test
    fun `the language changes at once, and signing out returns to the start`() {
        arrive()
        tap(say(R.string.tab_profile))
        tap(say(Prefs.string.settings_title))
        tap(say(Prefs.string.language))
        tap(say(Prefs.string.language_en))
        language = AppLanguage.ENGLISH
        see(say(Prefs.string.theme))
        assertEquals(AppLanguage.ENGLISH, demo.settings.settings.value.language)

        runBlocking { demo.session.signOut() }
        see(say(Auth.string.login_title))
    }
}
