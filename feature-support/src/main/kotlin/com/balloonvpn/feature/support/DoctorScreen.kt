package com.balloonvpn.feature.support

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Flag
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.ProgressBar
import com.balloonvpn.core.designsystem.component.Spinner
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.CheckResult
import com.balloonvpn.core.domain.CheckStep
import com.balloonvpn.core.domain.DoctorReport
import com.balloonvpn.core.domain.Remedy
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalConnector
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.openSystem
import com.balloonvpn.core.ui.words
import com.balloonvpn.core.ui.R as Ui

@Composable
fun DoctorScreen(model: DoctorViewModel = hiltViewModel()) {
    val report by model.report.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val sent = stringResource(R.string.report_sent)
    val f = fmt
    var reading by rememberSaveable { mutableStateOf(false) }
    Listen(model) { reading = false; overlay.show(sent, ToastKind.GOOD) }
    val r = report
    val running = r != null && !r.finished
    val checked = r?.steps?.values?.count { it != CheckResult.WAITING && it != CheckResult.RUNNING } ?: 0
    val style = LocalBuddyStyle.current.copy(accessory = "stethoscope")
    Page(
        stringResource(R.string.doctor_title), nav::back, stringResource(Ui.string.back),
        bottom = if (r == null || r.finished) ({ BalloonButton(stringResource(if (r == null) R.string.doctor_start else R.string.doctor_again), model::start, Modifier.fillMaxWidth(), kind = if (r == null) ButtonKind.PRIMARY else ButtonKind.SOFT, icon = BalloonIcons.Pulse) }) else null,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val bad = r?.steps?.values?.any { it == CheckResult.BAD } == true
            Buddy(if (running) BuddyMood.SEARCHING else if (r == null) BuddyMood.WAVING else if (bad) BuddyMood.WORRIED else BuddyMood.CHEERING, Modifier.size(178.dp), style)
            Text(stringResource(if (r == null) R.string.doctor_intro else if (running) R.string.doctor_running else if (bad) R.string.doctor_done else R.string.doctor_ok), Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }, style = Balloon.type.subtitle)
            if (r == null) Text(stringResource(R.string.doctor_intro_text), Modifier.padding(top = 4.dp).widthIn(max = 320.dp), style = Balloon.type.secondary, color = Balloon.colors.text2, textAlign = TextAlign.Center)
        }
        if (r != null) ProgressBar(checked / CheckStep.entries.size.toFloat())
        if (r?.finished == true) Advice(r, model)
        LineGroup {
            CheckStep.entries.forEachIndexed { i, step ->
                if (i > 0) Hairline()
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val result = r?.steps?.get(step) ?: CheckResult.WAITING
                    Text(f.n(i + 1), Modifier.width(22.dp), style = Balloon.type.secondary, color = Balloon.colors.text3, textAlign = TextAlign.Center)
                    Text(stringResource(step.words), Modifier.weight(1f), style = Balloon.type.body, color = if (result == CheckResult.WAITING) Balloon.colors.text2 else Balloon.colors.text)
                    AnimatedContent(result, label = "result") { Mark(it) }
                }
            }
        }
        if (r?.finished == true) BalloonButton(stringResource(R.string.report_open), { reading = true }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
        DemoTag(text = stringResource(Ui.string.demo_simulated))
    }
    BalloonSheet(reading, { reading = false }, stringResource(R.string.report_title)) {
        Text(stringResource(R.string.report_text), style = Balloon.type.secondary, color = Balloon.colors.text2)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(model.text(), Modifier.fillMaxWidth().clip(Dimens.cardSmall).background(Balloon.colors.background).padding(14.dp), style = Balloon.type.tech.copy(fontSize = 12.sp), color = Balloon.colors.text2)
        }
        BalloonButton(stringResource(R.string.report_send), model::send, Modifier.fillMaxWidth(), loading = busy == "send")
        BalloonButton(stringResource(Ui.string.cancel), { reading = false }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    }
}

@get:StringRes
private val CheckStep.words: Int
    get() = when (this) {
        CheckStep.INTERNET -> R.string.check_internet
        CheckStep.SUBSCRIPTION -> R.string.check_subscription
        CheckStep.TRAFFIC -> R.string.check_traffic
        CheckStep.SERVERS -> R.string.check_servers
        CheckStep.DNS -> R.string.check_dns
        CheckStep.PERMISSION -> R.string.check_permission
        CheckStep.TUNNEL -> R.string.check_tunnel
        CheckStep.BACKGROUND -> R.string.check_background
        CheckStep.PROFILE -> R.string.check_profile
        CheckStep.ADVICE -> R.string.check_advice
    }

@Composable
private fun Mark(result: CheckResult) {
    val c = Balloon.colors
    when (result) {
        CheckResult.WAITING -> Text(stringResource(R.string.result_waiting), style = Balloon.type.caption, color = c.text3)
        CheckResult.RUNNING -> Spinner(size = 20.dp)
        CheckResult.GOOD -> Pill(stringResource(R.string.result_good), c.success, icon = BalloonIcons.Check)
        CheckResult.WARNING -> Pill(stringResource(R.string.result_warning), c.gold, icon = BalloonIcons.Info)
        CheckResult.BAD -> Pill(stringResource(R.string.result_bad), c.error, icon = BalloonIcons.Warning)
        CheckResult.SKIPPED -> Pill(stringResource(R.string.result_skipped), c.text2)
    }
}

/** One suggestion with the button that carries it out. */
@Composable
private fun Advice(r: DoctorReport, model: DoctorViewModel) {
    val nav = LocalNavigator.current
    val connector = LocalConnector.current
    val context = LocalContext.current
    val server = r.suggested
    val country = r.problemCountry?.name?.here().orEmpty()
    val plan = model.activePlan
    val (text, button, act) = when (r.remedy) {
        Remedy.CONNECT_SUGGESTED ->
            if (server != null) Triple(stringResource(R.string.fix_connect, country, server.country.name.here()), R.string.fix_connect_go) { model.choose(server); nav.tab(MainTab.HOME); connector.connect() }
            else Triple(stringResource(R.string.fix_connect_none, country), null) {}
        Remedy.RENEW -> Triple(stringResource(R.string.fix_renew), R.string.fix_renew_go) { if (plan != null) nav.go(Route.Renew(plan)) else nav.tab(MainTab.STORE) }
        Remedy.BUY_TRAFFIC -> Triple(stringResource(R.string.fix_traffic), R.string.fix_traffic_go) { if (plan != null) nav.go(Route.ExtraTraffic(plan)) else nav.tab(MainTab.STORE) }
        Remedy.OPEN_NETWORK -> Triple(stringResource(R.string.fix_network), R.string.fix_network_go) { context.openSystem(android.provider.Settings.ACTION_WIRELESS_SETTINGS) }
        Remedy.ALLOW_VPN -> Triple(stringResource(R.string.fix_permission), R.string.fix_permission_go) { nav.tab(MainTab.HOME); connector.connect() }
        Remedy.ALLOW_BACKGROUND -> Triple(stringResource(R.string.fix_background), R.string.fix_background_go) { context.openSystem(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) }
        Remedy.CHOOSE_PLAN -> Triple(stringResource(R.string.fix_plan), R.string.fix_plan_go) { nav.tab(MainTab.STORE) }
        Remedy.CONTACT_SUPPORT, Remedy.NONE -> Triple(stringResource(R.string.fix_support), R.string.guides_ask) { nav.go(Route.Chat) }
    }
    Panel(Modifier.fillMaxWidth(), glow = Balloon.colors.primary, spacing = 12.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (server != null) Flag(server.country.code, 40.dp) else IconBubble(BalloonIcons.Sparkle)
            Text(text, Modifier.weight(1f), style = Balloon.type.body)
        }
        if (button != null) BalloonButton(stringResource(button), act, Modifier.fillMaxWidth(), compact = true)
    }
}
