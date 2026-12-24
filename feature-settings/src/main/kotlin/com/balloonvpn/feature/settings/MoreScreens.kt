package com.balloonvpn.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSwitch
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Chip
import com.balloonvpn.core.designsystem.component.Choice
import com.balloonvpn.core.designsystem.component.ConfirmSheet
import com.balloonvpn.core.designsystem.component.Field
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.IconTap
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.SheetFor
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.Spinner
import com.balloonvpn.core.designsystem.component.Tick
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.component.Wordmark
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.DemoConnection
import com.balloonvpn.core.domain.DemoMoment
import com.balloonvpn.core.domain.DemoSubscription
import com.balloonvpn.core.model.AppRelease
import com.balloonvpn.core.model.InstalledApp
import com.balloonvpn.core.model.SplitMode
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalConnector
import com.balloonvpn.core.ui.LocalDemo
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.openSystem
import com.balloonvpn.core.ui.rememberNow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.balloonvpn.core.ui.R as Ui

@Composable
fun SplitTunnelScreen(model: SettingsViewModel = hiltViewModel()) {
    val s by model.settings.collectAsStateWithLifecycle()
    val apps by model.phoneApps.collectAsStateWithLifecycle()
    val connected by model.connected.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val connector = LocalConnector.current
    val f = fmt
    val c = Balloon.colors
    val saved = stringResource(R.string.split_saved)
    // nothing is applied before "save"
    var mode by rememberSaveable { mutableStateOf(s.splitMode) }
    var chosen by rememberSaveable { mutableStateOf(s.splitApps.toList()) }
    var query by rememberSaveable { mutableStateOf("") }
    var system by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { model.loadApps() }
    val shown = apps.orEmpty().filter { (system || !it.system || it.packageName in chosen) && (query.isBlank() || query.trim().lowercase() in it.label.lowercase() || query.trim().lowercase() in it.packageName) }
    val changed = mode != s.splitMode || chosen.toSet() != s.splitApps
    Page(
        stringResource(R.string.split_title), nav::back, stringResource(Ui.string.back), scrolls = false, spacing = 12.dp,
        bottom = {
            BalloonButton(
                stringResource(R.string.split_save), { model.change { it.copy(splitMode = mode, splitApps = chosen.toSet()) }; overlay.show(saved, ToastKind.GOOD); if (connected) connector.connect(); nav.back() },
                Modifier.fillMaxWidth(), enabled = changed,
            )
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item("modes") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice(stringResource(R.string.split_off), mode == SplitMode.OFF, { mode = SplitMode.OFF }, detail = stringResource(R.string.split_off_text))
                    Choice(stringResource(R.string.split_include), mode == SplitMode.INCLUDE, { mode = SplitMode.INCLUDE }, detail = stringResource(R.string.split_include_text))
                    Choice(stringResource(R.string.split_exclude), mode == SplitMode.EXCLUDE, { mode = SplitMode.EXCLUDE }, detail = stringResource(R.string.split_exclude_text))
                    Note(stringResource(R.string.split_note))
                }
            }
            if (mode != SplitMode.OFF) {
                item("tools") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Field(query, { query = it }, stringResource(R.string.split_search), hint = stringResource(R.string.split_search), icon = BalloonIcons.Search, showLabel = false, ime = ImeAction.Search)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.split_selected, f.n(chosen.size)), Modifier.weight(1f), style = Balloon.type.secondary, color = c.text2)
                            BalloonButton(stringResource(R.string.split_all), { chosen = (chosen + shown.map { it.packageName }).distinct() }, kind = ButtonKind.QUIET, compact = true)
                            BalloonButton(stringResource(R.string.split_clear), { chosen = emptyList() }, kind = ButtonKind.QUIET, compact = true, enabled = chosen.isNotEmpty())
                        }
                        Line(stringResource(R.string.split_system), onClick = { system = !system }, arrow = false, trailing = { BalloonSwitch(system, null, label = stringResource(R.string.split_system)) })
                    }
                }
                if (apps == null) item("loading") { SkeletonList(5, 60.dp) }
                else if (shown.isEmpty()) item("none") { Text(stringResource(R.string.split_none), Modifier.fillMaxWidth().padding(24.dp), style = Balloon.type.body, color = c.text2, textAlign = TextAlign.Center) }
                items(shown, key = { it.packageName }) { app -> AppRow(app, app.packageName in chosen, Modifier.animateItem()) { chosen = if (app.packageName in chosen) chosen - app.packageName else chosen + app.packageName } }
            }
        }
    }
}

@Composable
private fun AppRow(app: InstalledApp, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val packages = LocalContext.current.packageManager
    val icon by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.IO) { runCatching { packages.getApplicationIcon(app.packageName).toBitmap(96, 96).asImageBitmap() }.getOrNull() }
    }
    Row(
        modifier.fillMaxWidth().tap(role = Role.Checkbox, shrink = .985f, onClick = onClick).clip(Dimens.cardSmall).background(if (on) Balloon.colors.primary.copy(alpha = .12f) else Balloon.colors.card)
            .border(1.dp, if (on) Balloon.colors.primary2.copy(alpha = .5f) else Balloon.colors.border, Dimens.cardSmall).heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Balloon.colors.text.copy(alpha = .06f))) { icon?.let { Image(it, null, Modifier.fillMaxSize()) } }
        Text(app.label, Modifier.weight(1f), style = Balloon.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Tick(on)
    }
}

@Composable
fun SessionsScreen(model: SettingsViewModel = hiltViewModel()) {
    val sessions by model.sessions.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val f = fmt
    val now = rememberNow()
    val ended = stringResource(R.string.sessions_ended)
    var leaving by rememberSaveable { mutableStateOf(false) }
    Listen(model) { if (it == SettingsEvent.SessionEnded) overlay.show(ended, ToastKind.GOOD) else if (it == SettingsEvent.SignedOut) nav.reset(Route.Login()) }
    Page(stringResource(R.string.sessions), nav::back, stringResource(Ui.string.back)) {
        Text(stringResource(R.string.sessions_text), style = Balloon.type.secondary, color = Balloon.colors.text2)
        val list = sessions ?: return@Page SkeletonList(3)
        LineGroup {
            list.forEachIndexed { i, s ->
                if (i > 0) Hairline()
                Line(
                    s.device, icon = if ("Telegram" in s.device) BalloonIcons.Telegram else BalloonIcons.Phone, detail = s.place.here() + " · " + f.ago(s.lastSeen, now),
                    trailing = {
                        if (s.current) Pill(stringResource(R.string.sessions_this), Balloon.colors.success)
                        else if (busy == s.id) Spinner(size = 20.dp)
                        else IconTap(BalloonIcons.Close, stringResource(R.string.sessions_end), { model.end(s.id) }, tint = Balloon.colors.error, filled = false, size = 40.dp)
                    },
                )
            }
        }
        if (list.any { !it.current }) BalloonButton(stringResource(R.string.sessions_all), model::endOthers, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, loading = busy == "others")
        BalloonButton(stringResource(R.string.sessions_everywhere), { leaving = true }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
        DemoTag()
    }
    ConfirmSheet(
        leaving, stringResource(R.string.sessions_everywhere_title), stringResource(R.string.sessions_everywhere_text), stringResource(R.string.sessions_everywhere), stringResource(Ui.string.cancel), model::signOutEverywhere, { leaving = false },
        danger = true, busy = busy == "everywhere",
    )
}

@Composable
fun SystemVpnScreen() {
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val f = fmt
    val c = Balloon.colors
    Page(
        stringResource(R.string.system_vpn), nav::back, stringResource(Ui.string.back),
        bottom = { BalloonButton(stringResource(R.string.system_open), { context.openSystem(android.provider.Settings.ACTION_VPN_SETTINGS) }, Modifier.fillMaxWidth(), icon = BalloonIcons.Settings) },
    ) {
        Text(stringResource(R.string.system_text), style = Balloon.type.body, color = c.text2)
        if (LocalDemo.current.enabled) Note(stringResource(R.string.system_demo), color = c.gold)
        listOf(Triple(BalloonIcons.Refresh, R.string.system_always, R.string.system_always_text), Triple(BalloonIcons.Lock, R.string.system_kill, R.string.system_kill_text)).forEach { (icon, title, text) ->
            Panel(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBubble(icon)
                    Column { Text(stringResource(title), style = Balloon.type.section); Text(stringResource(text), Modifier.padding(top = 4.dp), style = Balloon.type.secondary, color = c.text2) }
                }
            }
        }
        Panel(Modifier.fillMaxWidth(), spacing = 14.dp) {
            listOf(R.string.system_step_1, R.string.system_step_2, R.string.system_step_3, R.string.system_step_4).forEachIndexed { i, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(c.primary.copy(alpha = .2f)), contentAlignment = Alignment.Center) { Text(f.n(i + 1), style = Balloon.type.secondary.copy(fontWeight = FontWeight.Bold), color = c.primary2) }
                    Text(stringResource(step), Modifier.weight(1f), style = Balloon.type.body)
                }
            }
        }
    }
}

@Composable
fun AboutScreen(model: SettingsViewModel = hiltViewModel()) {
    val busy by model.busy.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val demo = LocalDemo.current.enabled
    val none = stringResource(R.string.update_none)
    val later = stringResource(R.string.link_later)
    val noFile = stringResource(R.string.update_demo)
    var release by remember { mutableStateOf<AppRelease?>(null) }
    Listen(model) { if (it is SettingsEvent.Update) { if (it.release == null) overlay.show(none, ToastKind.GOOD) else release = it.release } }
    Page(stringResource(R.string.about), nav::back, stringResource(Ui.string.back)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Buddy(if (busy == "update") BuddyMood.WORKING else BuddyMood.HOLDING_BALLOON, Modifier.size(190.dp), LocalBuddyStyle.current)
            Wordmark(size = 30.sp)
            Text("Freedom Feels Lighter", style = Balloon.type.secondary, color = Balloon.colors.text2)
            Text(stringResource(R.string.about_text), Modifier.padding(top = 14.dp).widthIn(max = 340.dp), style = Balloon.type.body, color = Balloon.colors.text2, textAlign = TextAlign.Center)
        }
        LineGroup {
            Line(stringResource(R.string.version), icon = BalloonIcons.Info, value = if (demo) stringResource(R.string.version_demo, model.version) else model.version); Hairline()
            Line(stringResource(R.string.update_check), icon = BalloonIcons.Refresh, onClick = model::checkUpdate, arrow = false, trailing = if (busy == "update") ({ Spinner(size = 20.dp) }) else null)
        }
        LineGroup {
            Line(stringResource(R.string.website), icon = BalloonIcons.Globe, onClick = { overlay.show(later) }); Hairline()
            Line(stringResource(R.string.channel), icon = BalloonIcons.Telegram, onClick = { overlay.show(later) }); Hairline()
            Line(stringResource(R.string.support), icon = BalloonIcons.Headset, onClick = { nav.go(Route.Support) })
        }
        LineGroup {
            Line(stringResource(R.string.terms), icon = BalloonIcons.Document, onClick = { nav.go(Route.Legal("terms")) }); Hairline()
            Line(stringResource(R.string.privacy), icon = BalloonIcons.Shield, onClick = { nav.go(Route.Legal("privacy")) }); Hairline()
            Line(stringResource(R.string.licences), icon = BalloonIcons.Book, onClick = { nav.go(Route.Legal("licences")) })
        }
    }
    SheetFor(release, { release = null }, { stringResource(R.string.update_title, fmt.digits(it.version)) }) { r ->
        Buddy(BuddyMood.WORKING, Modifier.size(140.dp).align(Alignment.CenterHorizontally), LocalBuddyStyle.current)
        r.notes.forEach { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Icon(BalloonIcons.Check, null, Modifier.size(16.dp), tint = Balloon.colors.success); Text(it.here(), style = Balloon.type.body) } }
        BalloonButton(stringResource(R.string.update_go), { release = null; overlay.show(noFile) }, Modifier.fillMaxWidth(), icon = BalloonIcons.Rocket)
        if (!r.required) BalloonButton(stringResource(R.string.update_later), { release = null }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    }
}

@Composable
fun LegalScreen(page: String) {
    val nav = LocalNavigator.current
    val f = fmt
    val licences = page == "licences"
    val title = when (page) { "privacy" -> R.string.privacy; "licences" -> R.string.licences; else -> R.string.terms }
    val raw = when (page) { "privacy" -> R.raw.privacy; "licences" -> R.raw.licences; else -> R.raw.terms }
    val text = remember(page, f) { f.resources.openRawResource(raw).bufferedReader().use { it.readText() } }
    Page(stringResource(title), nav::back, stringResource(Ui.string.back), spacing = 10.dp) {
        if (!licences) Note(stringResource(R.string.legal_draft), color = Balloon.colors.gold)
        val body: @Composable () -> Unit = {
            text.trim().split("\n\n").forEach { block ->
                if (block.startsWith("# ")) Text(block.removePrefix("# "), Modifier.padding(top = 10.dp).semantics { heading() }, style = Balloon.type.section)
                else Text(block, style = if (licences) Balloon.type.caption else Balloon.type.body, color = Balloon.colors.text2)
            }
        }
        if (licences) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { body() } } else body()
    }
}

@Composable
fun DemoPanelScreen(model: SettingsViewModel = hiltViewModel()) {
    val s by model.scenario.collectAsStateWithLifecycle()
    val connected by model.connected.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    var resetting by rememberSaveable { mutableStateOf(false) }
    Listen(model) { if (it == SettingsEvent.SignedOut) nav.reset(Route.Onboarding) }
    Page(stringResource(R.string.demo_title), nav::back, stringResource(Ui.string.back), glow = Balloon.colors.gold) {
        Text(stringResource(R.string.demo_text), style = Balloon.type.secondary, color = Balloon.colors.text2)
        Note(stringResource(R.string.demo_accounts), icon = BalloonIcons.Key, color = Balloon.colors.gold)
        Group(R.string.demo_connection, listOf(DemoConnection.WORKS to R.string.demo_works, DemoConnection.FAILS to R.string.demo_fails, DemoConnection.DROPS to R.string.demo_drops), s.connection) { v -> model.demo { it.copy(connection = v) } }
        if (connected) BalloonButton(stringResource(R.string.demo_drop_now), { model.drop(); nav.tab(MainTab.HOME) }, Modifier.fillMaxWidth(), kind = ButtonKind.SOFT, compact = true, icon = BalloonIcons.WifiOff)
        Group(R.string.demo_subscription, listOf(DemoSubscription.HEALTHY to R.string.demo_healthy, DemoSubscription.EXPIRED to R.string.demo_expired, DemoSubscription.TRAFFIC_FINISHED to R.string.demo_empty, DemoSubscription.NONE to R.string.demo_none), s.subscription) { v -> model.demo { it.copy(subscription = v) } }
        Group(R.string.demo_moment, listOf(DemoMoment.NORMAL to R.string.demo_normal, DemoMoment.NIGHT to R.string.demo_night, DemoMoment.BIRTHDAY to R.string.demo_birthday, DemoMoment.UPDATING to R.string.demo_updating), s.moment) { v -> model.demo { it.copy(moment = v) } }
        LineGroup {
            Switch(R.string.demo_offline, BalloonIcons.WifiOff, s.offline) { on -> model.demo { it.copy(offline = on) } }; Hairline()
            Switch(R.string.demo_backend, BalloonIcons.Rack, s.backendDown) { on -> model.demo { it.copy(backendDown = on) } }
        }
        LineGroup {
            Line(stringResource(R.string.demo_onboarding), icon = BalloonIcons.Play, onClick = { model.change { it.copy(onboarded = false) }; nav.reset(Route.Onboarding) }); Hairline()
            Line(stringResource(R.string.demo_reset), icon = BalloonIcons.Trash, tint = Balloon.colors.error, onClick = { resetting = true }, arrow = false)
        }
    }
    ConfirmSheet(resetting, stringResource(R.string.demo_reset_title), stringResource(R.string.demo_reset_text), stringResource(R.string.demo_reset), stringResource(Ui.string.cancel), model::resetDemo, { resetting = false }, danger = true, busy = busy == "reset")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Group(title: Int, options: List<Pair<T, Int>>, selected: T, onPick: (T) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(stringResource(title), style = Balloon.type.secondary, color = Balloon.colors.text2)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { options.forEach { (v, name) -> Chip(stringResource(name), v == selected, { onPick(v) }) } }
}
