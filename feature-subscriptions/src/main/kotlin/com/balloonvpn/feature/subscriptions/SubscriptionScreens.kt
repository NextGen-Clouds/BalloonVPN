package com.balloonvpn.feature.subscriptions

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Chip
import com.balloonvpn.core.designsystem.component.ConfirmSheet
import com.balloonvpn.core.designsystem.component.Field
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconTap
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.ProgressBar
import com.balloonvpn.core.designsystem.component.SheetFor
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.StatePanel
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.Load
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.Bytes
import com.balloonvpn.core.model.Device
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.QrCode
import com.balloonvpn.core.ui.RetryPanel
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.SubscriptionCard
import com.balloonvpn.core.ui.color
import com.balloonvpn.core.ui.copySecret
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.rememberNow
import com.balloonvpn.core.ui.travels
import com.balloonvpn.core.ui.words
import com.balloonvpn.core.ui.R as Ui

@Composable
fun SubscriptionsScreen(model: SubscriptionsViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val refreshed = stringResource(R.string.subs_refreshed)
    Listen(model) { if (it == SubEvent.REFRESHED) overlay.show(refreshed, ToastKind.GOOD) }
    Page(stringResource(R.string.subs_title), nav::back, stringResource(Ui.string.back), actions = { IconTap(BalloonIcons.Refresh, stringResource(R.string.subs_refresh), model::refresh, enabled = busy == null) }) {
        when (val load = state.load) {
            Load.Loading -> SkeletonList(3, 190.dp)
            is Load.Failed -> RetryPanel(stringResource(load.reason.words), model::refresh)
            is Load.Ready -> {
                if (load.value.isEmpty()) return@Page StatePanel(
                    BuddyMood.CURIOUS, stringResource(R.string.subs_empty), stringResource(R.string.subs_empty_text), action = stringResource(R.string.subs_see_plans), onAction = { nav.tab(MainTab.STORE) },
                    second = if (state.access != AccessLevel.FULL) stringResource(R.string.subs_restore) else null, onSecond = { nav.go(Route.Login(restore = true)) }, style = LocalBuddyStyle.current,
                )
                if (load.stale) Note(stringResource(R.string.subs_stale), icon = BalloonIcons.WifiOff, color = Balloon.colors.gold)
                if (state.access == AccessLevel.SUBSCRIPTION_ONLY) Note(stringResource(R.string.sub_only_link), icon = BalloonIcons.Lock, action = stringResource(R.string.sub_sign_in), onAction = { nav.go(Route.Login()) })
                val now = rememberNow()
                load.value.forEach { sub ->
                    SubscriptionCard(
                        sub, now, Modifier.travels("sub-${sub.id}"), active = sub.id == state.activeId, showId = true, onClick = { nav.go(Route.SubscriptionDetails(sub.id)) }, onRenew = { nav.go(Route.Renew(sub.id)) },
                    )
                }
                BalloonButton(stringResource(R.string.subs_new), { nav.tab(MainTab.STORE) }, Modifier.fillMaxWidth(), kind = ButtonKind.OUTLINE, icon = BalloonIcons.Plus)
            }
        }
    }
}

private enum class Ask { RENAME, QR, ROTATE }

@Composable
fun SubscriptionDetailsScreen(id: String, model: SubscriptionsViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val devices by model.devices.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val context = LocalContext.current
    val f = fmt
    var ask by rememberSaveable { mutableStateOf<Ask?>(null) }
    LaunchedEffect(id) { model.open(id) }
    Listen(model) {
        ask = null
        overlay.show(f.resources.getString(when (it) { SubEvent.RENAMED -> R.string.sub_renamed; SubEvent.ROTATED -> R.string.sub_rotated; else -> R.string.subs_refreshed }), ToastKind.GOOD)
    }
    val sub = state.load.valueOrNull?.firstOrNull { it.id == id }
    Page(
        sub?.name.orEmpty(), nav::back, stringResource(Ui.string.back),
        actions = { if (sub != null) IconTap(BalloonIcons.Edit, stringResource(R.string.sub_rename), { ask = Ask.RENAME }) },
    ) {
        if (sub == null) return@Page SkeletonList(3, 150.dp)
        val now = rememberNow()
        val used = sub.id == state.activeId
        SubscriptionCard(sub, now, Modifier.travels("sub-${sub.id}"), active = used, onRenew = { nav.go(Route.Renew(id)) })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BalloonButton(
                stringResource(if (used) R.string.sub_using else R.string.sub_use), { model.activate(id); overlay.show(f.resources.getString(R.string.sub_activated, sub.name), ToastKind.GOOD) },
                Modifier.weight(1f), kind = ButtonKind.SOFT, compact = true, enabled = !used, icon = BalloonIcons.Check,
            )
            BalloonButton(stringResource(R.string.sub_extra), { nav.go(Route.ExtraTraffic(id)) }, Modifier.weight(1f), kind = ButtonKind.SOFT, compact = true, icon = BalloonIcons.Plus)
        }
        LineGroup {
            Line(stringResource(R.string.sub_usage), icon = BalloonIcons.Chart, value = f.size(sub.used), onClick = { nav.go(Route.Usage(id)) }); Hairline()
            Line(stringResource(R.string.sub_devices), icon = BalloonIcons.Phone, value = stringResource(R.string.sub_devices_count, f.n(devices?.size ?: 0), f.n(sub.deviceLimit)), onClick = { nav.go(Route.Devices(id)) })
            if (state.access == AccessLevel.FULL) { Hairline(); Line(stringResource(R.string.sub_orders), icon = BalloonIcons.Receipt, onClick = { nav.go(Route.Orders) }) }
        }
        LineGroup {
            Line(
                stringResource(R.string.sub_copy), icon = BalloonIcons.Copy, arrow = false,
                onClick = {
                    context.copySecret(sub.link)
                    overlay.show(f.resources.getString(R.string.sub_copied), ToastKind.GOOD)
                },
            )
            Hairline()
            Line(stringResource(R.string.sub_qr), icon = BalloonIcons.Qr, onClick = { ask = Ask.QR })
            if (sub.canRotateLink && state.access == AccessLevel.FULL) { Hairline(); Line(stringResource(R.string.sub_rotate), icon = BalloonIcons.Refresh, onClick = { ask = Ask.ROTATE }) }
        }
        LineGroup {
            Line(stringResource(R.string.sub_state), trailing = { Pill(stringResource(sub.state.words), sub.state.color) }); Hairline()
            Line(stringResource(R.string.sub_id), trailing = { Text(sub.id.uppercase(), style = Balloon.type.tech) }); Hairline()
            Line(stringResource(R.string.sub_total), value = f.size(sub.total)); Hairline()
            Line(stringResource(R.string.sub_used), value = f.size(sub.used)); Hairline()
            Line(stringResource(R.string.sub_left), value = f.size(sub.remaining)); Hairline()
            Line(stringResource(R.string.sub_starts), value = f.date(sub.startsAt)); Hairline()
            Line(stringResource(R.string.sub_expires), value = f.date(sub.expiresAt)); Hairline()
            Line(stringResource(R.string.sub_limit), value = f.plural(Ui.plurals.devices, sub.deviceLimit))
        }
        DemoTag()
    }
    BalloonSheet(ask == Ask.RENAME, { ask = null }, stringResource(R.string.sub_rename)) {
        NameForm(sub?.name.orEmpty(), stringResource(R.string.sub_name), stringResource(R.string.sub_rename_text), true, busy == "rename") { model.rename(id, it) }
    }
    BalloonSheet(ask == Ask.QR, { ask = null }, sub?.name) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            QrCode(sub?.link.orEmpty(), Modifier.size(260.dp))
            Text(stringResource(R.string.sub_qr_text), style = Balloon.type.secondary, color = Balloon.colors.text2, textAlign = TextAlign.Center)
            DemoTag()
        }
    }
    ConfirmSheet(
        ask == Ask.ROTATE, stringResource(R.string.sub_rotate_title), stringResource(R.string.sub_rotate_text), stringResource(R.string.sub_rotate_go), stringResource(Ui.string.cancel), { model.rotate(id) }, { ask = null },
        danger = true, busy = busy == "rotate",
    )
}

/** One name with a few suggestions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameForm(now: String, label: String, about: String?, suggest: Boolean, busy: Boolean, onSave: (String) -> Unit) {
    var name by rememberSaveable(now) { mutableStateOf(now) }
    if (about != null) Text(about, style = Balloon.type.secondary, color = Balloon.colors.text2)
    Field(name, { name = it.take(24) }, label, icon = BalloonIcons.Edit, onIme = { if (name.isNotBlank()) onSave(name) })
    if (suggest) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(R.string.name_phone, R.string.name_laptop, R.string.name_family, R.string.name_work).forEach { val text = stringResource(it); Chip(text, name == text, { name = text }) }
    }
    BalloonButton(stringResource(Ui.string.save), { onSave(name) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank() && name.trim() != now, loading = busy)
}

@Composable
fun DevicesScreen(id: String, model: SubscriptionsViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val devices by model.devices.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val f = fmt
    var removing by remember { mutableStateOf<Device?>(null) }
    var naming by remember { mutableStateOf<Device?>(null) }
    LaunchedEffect(id) { model.open(id) }
    Listen(model) {
        if (it == SubEvent.REMOVED) overlay.show(f.resources.getString(R.string.devices_removed), ToastKind.GOOD)
        removing = null
        naming = null
    }
    val sub = state.load.valueOrNull?.firstOrNull { it.id == id }
    Page(stringResource(R.string.devices_title), nav::back, stringResource(Ui.string.back)) {
        val list = devices
        if (list == null || sub == null) return@Page SkeletonList(3)
        Panel(Modifier.fillMaxWidth(), spacing = 10.dp) {
            Text(stringResource(R.string.devices_text, f.n(list.size), f.n(sub.deviceLimit)), style = Balloon.type.body)
            ProgressBar(list.size.toFloat() / sub.deviceLimit.coerceAtLeast(1))
        }
        if (list.isEmpty()) return@Page StatePanel(BuddyMood.CURIOUS, stringResource(R.string.devices_empty), stringResource(R.string.devices_empty_text), style = LocalBuddyStyle.current)
        val now = rememberNow()
        LineGroup {
            list.forEachIndexed { i, device ->
                if (i > 0) Hairline()
                Line(
                    device.name, icon = if (device.platform.lowercase().let { "windows" in it || "mac" in it || "linux" in it }) BalloonIcons.Laptop else BalloonIcons.Phone,
                    detail = device.platform + " · " + if (device.online) stringResource(R.string.devices_online) else stringResource(R.string.devices_seen, f.ago(device.lastSeen, now)),
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (device.current) Pill(stringResource(R.string.devices_this), Balloon.colors.success)
                            IconTap(BalloonIcons.Edit, stringResource(R.string.devices_rename), { naming = device }, tint = Balloon.colors.text2, filled = false, size = 40.dp)
                            if (!device.current) IconTap(BalloonIcons.Trash, stringResource(R.string.devices_remove), { removing = device }, tint = Balloon.colors.error, filled = false, size = 40.dp)
                        }
                    },
                )
            }
        }
    }
    SheetFor(naming, { naming = null }, { stringResource(R.string.devices_rename) }) { d -> NameForm(d.name, stringResource(R.string.devices_rename), null, false, busy == "rename") { model.renameDevice(d.id, it) } }
    SheetFor(removing, { removing = null }, { stringResource(R.string.devices_remove_title, it.name) }) { d ->
        Text(stringResource(R.string.devices_remove_text), Modifier.fillMaxWidth(), style = Balloon.type.secondary, color = Balloon.colors.text2, textAlign = TextAlign.Center)
        BalloonButton(stringResource(R.string.devices_remove), { model.removeDevice(d.id) }, Modifier.fillMaxWidth(), kind = ButtonKind.DANGER, loading = busy == "remove")
        BalloonButton(stringResource(Ui.string.cancel), { removing = null }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    }
}

@Composable
fun ExtraTrafficScreen(id: String, model: SubscriptionsViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val f = fmt
    var amount by rememberSaveable { mutableIntStateOf(10) }
    val sub = state.load.valueOrNull?.firstOrNull { it.id == id }
    Page(
        stringResource(R.string.extra_title), nav::back, stringResource(Ui.string.back),
        bottom = { BalloonButton(stringResource(R.string.extra_continue), { nav.go(Route.Checkout(subscriptionId = id, bytes = Bytes.gb(amount).value)) }, Modifier.fillMaxWidth(), enabled = sub != null) },
    ) {
        if (sub == null) return@Page SkeletonList(3)
        val after by animateFloatAsState((sub.remaining + Bytes.gb(amount)).gigabytes.toFloat(), Balloon.motion.slow(450), label = "after")
        Panel(Modifier.fillMaxWidth(), padding = PaddingValues(22.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Buddy(BuddyMood.HOLDING_BALLOON, Modifier.size(170.dp), LocalBuddyStyle.current)
                Text(stringResource(R.string.extra_left, f.size(sub.remaining)), style = Balloon.type.secondary, color = Balloon.colors.text2)
                Text(stringResource(R.string.extra_after, stringResource(Ui.string.gb, f.decimal(after.toDouble()))), style = Balloon.type.subtitle)
            }
        }
        listOf(listOf(5, 10, 20), listOf(30, 50, 100)).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { gb ->
                    val on = gb == amount
                    Panel(Modifier.weight(1f).semantics { selected = on }, onClick = { amount = gb }, glow = if (on) Balloon.colors.primary else null, shape = Dimens.cardSmall, padding = PaddingValues(vertical = 16.dp)) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(f.n(gb), style = Balloon.type.title)
                            Text(stringResource(Ui.string.unit_gb), style = Balloon.type.caption, color = Balloon.colors.text2)
                        }
                    }
                }
            }
        }
        Note(stringResource(R.string.extra_text))
    }
}
