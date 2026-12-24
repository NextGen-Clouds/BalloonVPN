package com.balloonvpn.feature.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.BalloonSwitch
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Choice
import com.balloonvpn.core.designsystem.component.ConfirmSheet
import com.balloonvpn.core.designsystem.component.Field
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.SectionTitle
import com.balloonvpn.core.designsystem.component.Spinner
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.component.latinDigits
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.model.AccentChoice
import com.balloonvpn.core.model.AppLanguage
import com.balloonvpn.core.model.DnsChoice
import com.balloonvpn.core.model.Ipv6Choice
import com.balloonvpn.core.model.Protocol
import com.balloonvpn.core.model.Settings
import com.balloonvpn.core.model.SplitMode
import com.balloonvpn.core.model.ThemeChoice
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalDemo
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.icon
import com.balloonvpn.core.ui.openSystem
import com.balloonvpn.core.ui.words
import kotlinx.coroutines.launch
import com.balloonvpn.core.ui.R as Ui

private enum class Ask { LANGUAGE, THEME, ACCENT, NOTICES, PROTOCOL, DNS, IPV6, RETRIES, TIMEOUT, DELETE, PIN_OFF }

@Composable
fun SettingsScreen(model: SettingsViewModel = hiltViewModel()) {
    val s by model.settings.collectAsStateWithLifecycle()
    val signedIn by model.signedIn.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val plan by model.activePlan.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val context = LocalContext.current
    val f = fmt
    var ask by rememberSaveable { mutableStateOf<Ask?>(null) }
    val close = { ask = null }
    val tell = { id: Int -> overlay.show(f.resources.getString(id), ToastKind.INFO) }
    Listen(model) {
        when (it) {
            SettingsEvent.Refreshed -> overlay.show(f.resources.getString(R.string.refreshed), ToastKind.GOOD)
            SettingsEvent.SignedOut -> { ask = null; nav.reset(Route.Login()) }
            else -> Unit
        }
    }
    Page(stringResource(R.string.settings_title), nav::back, stringResource(Ui.string.back)) {
        SectionTitle(stringResource(R.string.group_general))
        LineGroup {
            Line(stringResource(R.string.language), icon = BalloonIcons.Language, value = stringResource(s.language.words), onClick = { ask = Ask.LANGUAGE }); Hairline()
            Line(stringResource(R.string.theme), icon = BalloonIcons.Moon, value = stringResource(s.theme.words), onClick = { ask = Ask.THEME }); Hairline()
            Line(stringResource(R.string.accent), icon = BalloonIcons.Sparkle, value = stringResource(s.accent.words), onClick = { ask = Ask.ACCENT }); Hairline()
            Line(stringResource(R.string.character), icon = BalloonIcons.Shirt, onClick = { nav.go(Route.Wardrobe) }); Hairline()
            Line(stringResource(R.string.notifications), icon = BalloonIcons.Bell, detail = stringResource(R.string.notifications_text), onClick = { ask = Ask.NOTICES }); Hairline()
            Switch(R.string.animations, BalloonIcons.Play, s.animations, R.string.animations_text) { on -> model.change { it.copy(animations = on) } }; Hairline()
            Switch(R.string.haptics, BalloonIcons.Vibration, s.haptics) { on -> model.change { it.copy(haptics = on) } }; Hairline()
            Line(stringResource(R.string.battery), icon = BalloonIcons.Battery, detail = stringResource(R.string.battery_text), onClick = { context.openSystem(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) })
        }
        SectionTitle(stringResource(R.string.group_connection))
        LineGroup {
            Line(stringResource(R.string.mode), icon = s.mode.icon, value = stringResource(s.mode.words), detail = stringResource(R.string.mode_open), onClick = { nav.tab(MainTab.HOME) }); Hairline()
            Switch(R.string.connect_launch, BalloonIcons.Rocket, s.connectOnLaunch) { on -> model.change { it.copy(connectOnLaunch = on) } }; Hairline()
            Switch(R.string.connect_boot, BalloonIcons.Power, s.connectOnBoot, R.string.connect_boot_text) { on -> model.change { it.copy(connectOnBoot = on) } }; Hairline()
            Switch(R.string.reconnect, BalloonIcons.Refresh, s.autoReconnect) { on -> model.change { it.copy(autoReconnect = on) } }; Hairline()
            Switch(R.string.switch_server, BalloonIcons.Globe, s.switchServerOnFailure) { on -> model.change { it.copy(switchServerOnFailure = on) } }; Hairline()
            Switch(R.string.show_speed, BalloonIcons.Gauge, s.showSpeed) { on -> model.change { it.copy(showSpeed = on) } }
        }
        SectionTitle(stringResource(R.string.group_network))
        LineGroup {
            Line(stringResource(R.string.protocol), icon = BalloonIcons.Route, value = s.protocol.title(), onClick = { ask = Ask.PROTOCOL }); Hairline()
            Line(stringResource(R.string.dns), icon = BalloonIcons.Rack, value = if (s.dns == DnsChoice.CUSTOM) s.customDns else s.dns.title(), onClick = { ask = Ask.DNS }); Hairline()
            Line(stringResource(R.string.ipv6), icon = BalloonIcons.Globe, value = stringResource(s.ipv6.words), onClick = { ask = Ask.IPV6 }); Hairline()
            Line(
                stringResource(R.string.split), icon = BalloonIcons.Apps, onClick = { nav.go(Route.SplitTunnel) },
                value = when (s.splitMode) { SplitMode.OFF -> stringResource(R.string.split_off); SplitMode.INCLUDE -> stringResource(R.string.split_count_in, f.n(s.splitApps.size)); SplitMode.EXCLUDE -> stringResource(R.string.split_count_out, f.n(s.splitApps.size)) },
            ); Hairline()
            Switch(R.string.proxy, BalloonIcons.Link, s.localProxy, R.string.proxy_text) { on -> model.change { it.copy(localProxy = on) } }; Hairline()
            Switch(R.string.log, BalloonIcons.Document, s.connectionLog, R.string.log_text) { on -> model.change { it.copy(connectionLog = on) } }; Hairline()
            Line(stringResource(R.string.retries), icon = BalloonIcons.Refresh, value = f.n(s.maxRetries), onClick = { ask = Ask.RETRIES }); Hairline()
            Line(stringResource(R.string.timeout), icon = BalloonIcons.Clock, value = stringResource(R.string.seconds, f.n(s.timeoutSeconds)), onClick = { ask = Ask.TIMEOUT }); Hairline()
            Line(stringResource(R.string.speed_test), icon = BalloonIcons.Gauge, onClick = { nav.tab(MainTab.SERVERS) }); Hairline()
            Line(stringResource(R.string.refresh_all), icon = BalloonIcons.Download, onClick = model::refresh, arrow = false, trailing = if (busy == "refresh") ({ Spinner(size = 20.dp) }) else null)
        }
        SectionTitle(stringResource(R.string.group_security))
        val canScan = remember { context.canUseBiometrics() }
        LineGroup {
            Line(stringResource(R.string.pin), icon = BalloonIcons.Lock, value = stringResource(if (s.pinSet) R.string.pin_on else R.string.pin_off), onClick = { if (s.pinSet) ask = Ask.PIN_OFF else nav.go(Route.PinSetup) }); Hairline()
            Switch(R.string.biometric, BalloonIcons.Fingerprint, s.biometric) { on -> if (!on) model.change { it.copy(biometric = false) } else if (!s.pinSet) tell(R.string.biometric_pin) else if (!canScan) tell(R.string.biometric_none) else model.change { it.copy(biometric = true) } }
            Hairline()
            if (signedIn) { Line(stringResource(R.string.sessions), icon = BalloonIcons.Users, onClick = { nav.go(Route.Sessions) }); Hairline() }
            plan?.let { Line(stringResource(R.string.devices), icon = BalloonIcons.Laptop, onClick = { nav.go(Route.Devices(it)) }); Hairline() }
            Line(stringResource(R.string.system_vpn), icon = BalloonIcons.ShieldCheck, onClick = { nav.go(Route.SystemVpn) }); Hairline()
            Switch(R.string.crash, BalloonIcons.Bug, s.crashReports, R.string.crash_text) { on -> model.change { it.copy(crashReports = on) } }
            if (signedIn) { Hairline(); Line(stringResource(R.string.delete), icon = BalloonIcons.Trash, tint = Balloon.colors.error, onClick = { ask = Ask.DELETE }, arrow = false) }
        }
        SectionTitle(stringResource(R.string.group_about))
        LineGroup {
            Line(stringResource(R.string.about), icon = BalloonIcons.Info, value = model.version, onClick = { nav.go(Route.About) }); Hairline()
            Line(stringResource(R.string.support), icon = BalloonIcons.Headset, onClick = { nav.go(Route.Support) })
            if (LocalDemo.current.enabled) { Hairline(); Line(stringResource(R.string.demo_title), icon = BalloonIcons.Sliders, tint = Balloon.colors.gold, onClick = { nav.go(Route.DemoPanel) }) }
        }
    }

    Pick(ask == Ask.LANGUAGE, R.string.language, AppLanguage.entries, s.language, { stringResource(it.words) }, { v -> model.change { it.copy(language = v) } }, close)
    Pick(ask == Ask.THEME, R.string.theme, ThemeChoice.entries, s.theme, { stringResource(it.words) }, { v -> model.change { it.copy(theme = v) } }, close)
    Pick(ask == Ask.ACCENT, R.string.accent, AccentChoice.entries, s.accent, { stringResource(it.words) }, { v -> model.change { it.copy(accent = v) } }, close) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(if (it == AccentChoice.BLUE) Color(0xFF2979FF) else Color(0xFF7C4DFF)))
    }
    Pick(ask == Ask.PROTOCOL, R.string.protocol, Protocol.entries, s.protocol, { it.title() }, { v -> model.change { it.copy(protocol = v) }; tell(R.string.applies_next) }, close)
    Pick(ask == Ask.IPV6, R.string.ipv6, Ipv6Choice.entries, s.ipv6, { stringResource(it.words) }, { v -> model.change { it.copy(ipv6 = v) }; tell(R.string.applies_next) }, close)
    Pick(ask == Ask.RETRIES, R.string.retries, listOf(2, 4, 6, 8), s.maxRetries, { f.n(it) }, { v -> model.change { it.copy(maxRetries = v) } }, close)
    Pick(ask == Ask.TIMEOUT, R.string.timeout, listOf(8, 12, 20, 30), s.timeoutSeconds, { stringResource(R.string.seconds, f.n(it)) }, { v -> model.change { it.copy(timeoutSeconds = v) } }, close)
    BalloonSheet(ask == Ask.DNS, close, stringResource(R.string.dns)) { DnsForm(s) { dns, custom -> model.change { it.copy(dns = dns, customDns = custom) }; ask = null; tell(R.string.applies_next) } }
    BalloonSheet(ask == Ask.NOTICES, close, stringResource(R.string.notifications)) { NoticeForm(s, model) }
    ConfirmSheet(ask == Ask.PIN_OFF, stringResource(R.string.pin_remove_title), stringResource(R.string.pin_remove_text), stringResource(R.string.pin_remove_go), stringResource(Ui.string.cancel), { model.removePin(); ask = null }, close, danger = true)
    BalloonSheet(ask == Ask.DELETE, close, stringResource(R.string.delete_title)) {
        var typed by rememberSaveable { mutableStateOf("") }
        val word = stringResource(R.string.delete_word)
        Text(stringResource(R.string.delete_text), style = Balloon.type.secondary, color = Balloon.colors.text2)
        Field(typed, { typed = it }, stringResource(R.string.delete_type, word))
        BalloonButton(stringResource(R.string.delete_go), model::deleteAccount, Modifier.fillMaxWidth(), kind = ButtonKind.DANGER, enabled = typed.trim().equals(word, true), loading = busy == "delete")
        BalloonButton(stringResource(Ui.string.cancel), close, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    }
}

@Composable
internal fun Switch(title: Int, icon: ImageVector, on: Boolean, detail: Int? = null, change: (Boolean) -> Unit) = Line(
    stringResource(title), icon = icon, detail = detail?.let { stringResource(it) }, onClick = { change(!on) }, arrow = false, trailing = { BalloonSwitch(on, null, label = stringResource(title)) },
)

@Composable
private fun <T> Pick(visible: Boolean, title: Int, options: List<T>, selected: T, name: @Composable (T) -> String, onPick: (T) -> Unit, onClose: () -> Unit, picture: (@Composable (T) -> Unit)? = null) =
    BalloonSheet(visible, onClose, stringResource(title)) { options.forEach { o -> Choice(name(o), o == selected, { onPick(o); onClose() }, trailing = picture?.let { { it(o) } }) } }

@Composable
private fun DnsForm(s: Settings, onSave: (DnsChoice, String) -> Unit) {
    var custom by rememberSaveable { mutableStateOf(s.dns == DnsChoice.CUSTOM) }
    var address by rememberSaveable { mutableStateOf(s.customDns) }
    var wrong by remember { mutableStateOf(false) }
    DnsChoice.entries.forEach { dns ->
        Choice(dns.title(), if (custom) dns == DnsChoice.CUSTOM else dns == s.dns, { if (dns == DnsChoice.CUSTOM) custom = true else onSave(dns, s.customDns) }, detail = dns.address)
    }
    if (custom) {
        Field(address, { address = it.latinDigits(); wrong = false }, stringResource(R.string.dns_custom_label), hint = "1.1.1.1", technical = true, error = if (wrong) stringResource(R.string.dns_wrong) else null, keyboard = KeyboardType.Uri)
        BalloonButton(stringResource(Ui.string.save), { if (address.trim().isIpAddress()) onSave(DnsChoice.CUSTOM, address.trim()) else wrong = true }, Modifier.fillMaxWidth())
    }
}

/** True for a literal IPv4 or IPv6 address. It never asks the network. */
internal fun String.isIpAddress(): Boolean {
    val v4 = split('.')
    if (v4.size == 4 && v4.all { p -> p.length in 1..3 && p.all(Char::isDigit) && p.toInt() <= 255 }) return true
    if (':' !in this || any { it !in "0123456789abcdefABCDEF:" } || ":::" in this || indexOf("::") != lastIndexOf("::")) return false
    val groups = split(':').filter { it.isNotEmpty() }
    return groups.all { it.length <= 4 } && if ("::" in this) groups.size < 8 else groups.size == 8 && split(':').size == 8
}

@Composable
private fun NoticeForm(s: Settings, model: SettingsViewModel) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> allowed = granted; if (!granted) context.openNotificationSettings() }
    LifecycleResumeEffect(Unit) { allowed = NotificationManagerCompat.from(context).areNotificationsEnabled(); onPauseOrDispose {} }
    if (!allowed) Note(
        stringResource(R.string.notify_blocked), icon = BalloonIcons.Bell, color = Balloon.colors.gold, action = stringResource(R.string.notify_allow),
        onAction = { if (Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else context.openNotificationSettings() },
    )
    LineGroup {
        Switch(R.string.notify_service, BalloonIcons.Shield, s.notifyService, R.string.notify_service_text) { on -> model.change { it.copy(notifyService = on) } }; Hairline()
        Switch(R.string.notify_support, BalloonIcons.Headset, s.notifySupport) { on -> model.change { it.copy(notifySupport = on) } }; Hairline()
        Switch(R.string.notify_club, BalloonIcons.Trophy, s.notifyClub) { on -> model.change { it.copy(notifyClub = on) } }; Hairline()
        Switch(R.string.notify_offers, BalloonIcons.Ticket, s.notifyOffers) { on -> model.change { it.copy(notifyOffers = on) } }
    }
}

private fun Context.openNotificationSettings() = startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName))

@get:StringRes
private val AppLanguage.words: Int get() = if (this == AppLanguage.PERSIAN) R.string.language_fa else R.string.language_en

@get:StringRes
private val ThemeChoice.words: Int get() = when (this) { ThemeChoice.DARK -> R.string.theme_dark; ThemeChoice.LIGHT -> R.string.theme_light; ThemeChoice.SYSTEM -> R.string.theme_system }

@get:StringRes
private val AccentChoice.words: Int get() = if (this == AccentChoice.BLUE) R.string.accent_blue else R.string.accent_violet

@get:StringRes
private val Ipv6Choice.words: Int get() = when (this) { Ipv6Choice.AUTO -> R.string.auto; Ipv6Choice.ON -> R.string.ipv6_on; Ipv6Choice.OFF -> R.string.ipv6_off }

@Composable
private fun Protocol.title() = when (this) { Protocol.AUTO -> stringResource(R.string.auto); Protocol.VLESS -> "VLESS"; Protocol.VMESS -> "VMess"; Protocol.TROJAN -> "Trojan"; Protocol.SHADOWSOCKS -> "Shadowsocks" }

@Composable
private fun DnsChoice.title() = when (this) { DnsChoice.AUTO -> stringResource(R.string.auto); DnsChoice.CLOUDFLARE -> "Cloudflare"; DnsChoice.GOOGLE -> "Google"; DnsChoice.QUAD9 -> "Quad9"; DnsChoice.CUSTOM -> stringResource(R.string.dns_custom) }

private val DnsChoice.address: String? get() = when (this) { DnsChoice.CLOUDFLARE -> "1.1.1.1"; DnsChoice.GOOGLE -> "8.8.8.8"; DnsChoice.QUAD9 -> "9.9.9.9"; else -> null }
