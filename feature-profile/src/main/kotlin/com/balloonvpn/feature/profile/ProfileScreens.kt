package com.balloonvpn.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.BuddyAvatar
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.CodeField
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
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.component.narrow
import com.balloonvpn.core.designsystem.component.sky
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.AccountRepository
import com.balloonvpn.core.domain.ClubRepository
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.domain.SessionRepository
import com.balloonvpn.core.domain.SubscriptionRepository
import com.balloonvpn.core.domain.VpnEngine
import com.balloonvpn.core.domain.WalletRepository
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.model.AccessLevel
import com.balloonvpn.core.model.Level
import com.balloonvpn.core.model.Profile
import com.balloonvpn.core.model.Toman
import com.balloonvpn.core.ui.ActionModel
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalDemo
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.MainTab
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.words
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import com.balloonvpn.core.ui.R as Ui

enum class ProfileEvent { SAVED, CODE_SENT, PHONE_CHANGED, LINKED, SIGNED_OUT }

data class ProfileState(
    val profile: Profile? = null, val access: AccessLevel = AccessLevel.GUEST, val coins: Int = 0, val balance: Toman = Toman(0), val activePlans: Int = 0, val activeId: String? = null, val level: Level? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val account: AccountRepository, private val session: SessionRepository, private val engine: VpnEngine, wallet: WalletRepository, club: ClubRepository, subscriptions: SubscriptionRepository,
) : ActionModel<ProfileEvent>() {
    private val money = combine(wallet.wallet, club.coins, club.club) { w, coins, c -> Triple(w.valueOrNull?.balance ?: Toman(0), coins, c.valueOrNull?.progress?.level) }
    val state: StateFlow<ProfileState> = combine(account.profile, session.session, money, subscriptions.subscriptions, subscriptions.activeId) { p, s, (balance, coins, level), subs, active ->
        ProfileState(p, s.valueOrNull?.access ?: AccessLevel.GUEST, coins, balance, subs.valueOrNull.orEmpty().count { it.usable }, active, level)
    }.held(ProfileState())
    private val wrong = MutableStateFlow<Failure?>(null)
    val problem: StateFlow<Failure?> = wrong

    fun save(first: String, last: String, email: String, birthday: String) = act("save", { account.save(first, last, email, birthday) }, ::inPlace) { send(ProfileEvent.SAVED) }
    fun sendCode(phone: String) = act("code", { account.requestPhoneChange(phone) }, ::inPlace) { clear(); send(ProfileEvent.CODE_SENT) }
    fun confirm(phone: String, code: String) = act("confirm", { account.confirmPhoneChange(phone, code) }, ::inPlace) { send(ProfileEvent.PHONE_CHANGED) }
    fun linkTelegram() = act("telegram", account::linkTelegram) { send(ProfileEvent.LINKED) }
    fun signOut() = act("out", { engine.disconnect(); session.signOut() }) { send(ProfileEvent.SIGNED_OUT) }
    fun clear() { wrong.value = null }

    private fun inPlace(failure: Failure): Boolean {
        val here = failure in setOf(Failure.INVALID_EMAIL, Failure.INVALID_PHONE, Failure.WRONG_CODE)
        if (here) wrong.value = failure
        return here
    }
}

@Composable
fun ProfileScreen(bottom: PaddingValues, model: ProfileViewModel = hiltViewModel()) {
    val s by model.state.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val f = fmt
    val c = Balloon.colors
    var leaving by rememberSaveable { mutableStateOf(false) }
    Listen(model) { if (it == ProfileEvent.SIGNED_OUT) { leaving = false; nav.reset(Route.Login()) } }
    val full = s.access == AccessLevel.FULL
    Column(Modifier.fillMaxSize().sky().verticalScroll(rememberScrollState()).statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = Dimens.maxWidth).fillMaxWidth().padding(horizontal = Dimens.margin).padding(bottom), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.me_title), Modifier.padding(top = 14.dp).semantics { heading() }, style = Balloon.type.title)
            val p = s.profile
            Panel(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp), spacing = 14.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    val look = stringResource(R.string.edit_look)
                    BuddyAvatar(if (narrow) 60.dp else 76.dp, Modifier.semantics { contentDescription = look }.tap { nav.go(Route.Wardrobe) }, LocalBuddyStyle.current, animate = true)
                    Column(Modifier.weight(1f)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                            Text(p?.fullName?.ifEmpty { null } ?: p?.phone ?: stringResource(R.string.me_guest), style = Balloon.type.subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (p?.vip == true) Pill(stringResource(Ui.string.tier_vip), c.gold, icon = BalloonIcons.StarFilled)
                        }
                        if (p != null) {
                            Text(stringResource(R.string.me_id, "\u2066${p.id}\u2069"), style = Balloon.type.caption, color = c.text2)
                            Text(stringResource(R.string.me_joined, f.date(p.joinedAt)), style = Balloon.type.caption, color = c.text3)
                        } else if (s.access == AccessLevel.SUBSCRIPTION_ONLY) Text(stringResource(R.string.me_link_only), style = Balloon.type.caption, color = c.text2)
                    }
                    if (full) IconTap(BalloonIcons.Edit, stringResource(R.string.me_edit), { nav.go(Route.EditProfile) })
                }
                if (!full) {
                    Text(stringResource(R.string.me_guest_text), style = Balloon.type.secondary, color = c.text2)
                    BalloonButton(stringResource(R.string.me_sign_in), { nav.go(Route.Login()) }, Modifier.fillMaxWidth(), compact = true)
                    BalloonButton(stringResource(R.string.me_restore), { nav.go(Route.Login(restore = true)) }, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET, compact = true)
                } else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    p?.phone?.let { Contact(BalloonIcons.Phone, it) }
                    p?.email?.let { Contact(BalloonIcons.Mail, it) }
                    p?.telegram?.let { Contact(BalloonIcons.Telegram, it) }
                }
            }
            if (full) Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val each = Modifier.weight(1f).fillMaxHeight()
                Fact(R.string.me_coins, f.n(s.coins), each, c.gold) { nav.tab(MainTab.CLUB) }
                Fact(R.string.me_wallet, f.n(s.balance.amount), each) { nav.go(Route.Wallet) }
                Fact(R.string.me_plans, f.n(s.activePlans), each) { nav.go(Route.Subscriptions) }
            }
            LineGroup {
                Line(stringResource(R.string.me_services), icon = BalloonIcons.Shield, onClick = { nav.go(Route.Subscriptions) })
                if (full) {
                    Hairline(); Line(stringResource(R.string.me_wallet), icon = BalloonIcons.Wallet, detail = stringResource(R.string.me_transactions), onClick = { nav.go(Route.Wallet) })
                    Hairline(); Line(stringResource(R.string.me_orders), icon = BalloonIcons.Receipt, onClick = { nav.go(Route.Orders) })
                }
                s.activeId?.let { id -> Hairline(); Line(stringResource(R.string.me_devices), icon = BalloonIcons.Laptop, onClick = { nav.go(Route.Devices(id)) }) }
            }
            LineGroup {
                Line(stringResource(R.string.me_club), icon = BalloonIcons.Trophy, onClick = { nav.tab(MainTab.CLUB) }); Hairline()
                Line(stringResource(R.string.me_referral), icon = BalloonIcons.Users, onClick = { nav.go(Route.Referral) }); Hairline()
                Line(stringResource(R.string.me_wardrobe), icon = BalloonIcons.Shirt, onClick = { nav.go(Route.Wardrobe) })
            }
            LineGroup {
                Line(stringResource(R.string.me_support), icon = BalloonIcons.Headset, onClick = { nav.go(Route.Support) }); Hairline()
                Line(stringResource(R.string.me_settings), icon = BalloonIcons.Settings, onClick = { nav.go(Route.Settings) }); Hairline()
                Line(stringResource(R.string.me_about), icon = BalloonIcons.Info, onClick = { nav.go(Route.About) })
                if (LocalDemo.current.enabled) { Hairline(); Line(stringResource(R.string.me_demo), icon = BalloonIcons.Sliders, detail = stringResource(R.string.me_demo_text), tint = c.gold, onClick = { nav.go(Route.DemoPanel) }) }
            }
            if (s.access != AccessLevel.GUEST) LineGroup { Line(stringResource(R.string.me_sign_out), icon = BalloonIcons.Logout, tint = c.error, onClick = { leaving = true }, arrow = false) }
        }
    }
    ConfirmSheet(leaving, stringResource(R.string.me_sign_out_title), stringResource(R.string.me_sign_out_text), stringResource(R.string.me_sign_out_go), stringResource(Ui.string.cancel), model::signOut, { leaving = false }, danger = true, busy = busy == "out")
}

@Composable
private fun Contact(icon: ImageVector, text: String) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
    Icon(icon, null, Modifier.size(16.dp), tint = Balloon.colors.text2)
    Text(text, style = Balloon.type.tech.copy(fontSize = 13.sp), color = Balloon.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Fact(name: Int, value: String, modifier: Modifier, color: Color = Balloon.colors.text, onClick: () -> Unit) = Panel(modifier, onClick = onClick, shape = Dimens.cardSmall, padding = PaddingValues(vertical = 14.dp, horizontal = 6.dp)) {
    Text(value, Modifier.fillMaxWidth(), style = Balloon.type.section.copy(fontWeight = FontWeight.Bold), color = color, textAlign = TextAlign.Center, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 18.sp))
    Text(stringResource(name), Modifier.fillMaxWidth(), style = Balloon.type.caption, color = Balloon.colors.text2, textAlign = TextAlign.Center)
}

@Composable
fun EditProfileScreen(model: ProfileViewModel = hiltViewModel()) {
    val s by model.state.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val problem by model.problem.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val f = fmt
    val c = Balloon.colors
    val p = s.profile
    var first by rememberSaveable(p?.id) { mutableStateOf(p?.firstName.orEmpty()) }
    var last by rememberSaveable(p?.id) { mutableStateOf(p?.lastName.orEmpty()) }
    var email by rememberSaveable(p?.id) { mutableStateOf(p?.email.orEmpty()) }
    var birthday by rememberSaveable(p?.id) { mutableStateOf(p?.birthday.orEmpty()) }
    var changing by rememberSaveable { mutableStateOf(false) }
    var waiting by rememberSaveable { mutableStateOf(false) }
    Listen(model) {
        val said = when (it) {
            ProfileEvent.SAVED -> { nav.back(); R.string.edit_saved }
            ProfileEvent.CODE_SENT -> { waiting = true; null }
            ProfileEvent.PHONE_CHANGED -> { changing = false; waiting = false; R.string.edit_phone_done }
            ProfileEvent.LINKED -> R.string.edit_telegram_done
            ProfileEvent.SIGNED_OUT -> null
        }
        if (said != null) overlay.show(f.resources.getString(said), ToastKind.GOOD)
    }
    Page(
        stringResource(R.string.me_edit), nav::back, stringResource(Ui.string.back),
        bottom = { BalloonButton(stringResource(Ui.string.save), { model.save(first, last, email, birthday) }, Modifier.fillMaxWidth(), loading = busy == "save", enabled = first.isNotBlank()) },
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BuddyAvatar(104.dp, style = LocalBuddyStyle.current, animate = true)
                BalloonButton(stringResource(R.string.me_wardrobe), { nav.go(Route.Wardrobe) }, kind = ButtonKind.QUIET, compact = true, icon = BalloonIcons.Shirt)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(first, { first = it.take(30) }, stringResource(R.string.edit_first), Modifier.weight(1f), ime = ImeAction.Next)
            Field(last, { last = it.take(30) }, stringResource(R.string.edit_last), Modifier.weight(1f), ime = ImeAction.Next)
        }
        Field(email, { email = it; model.clear() }, stringResource(R.string.edit_email), hint = "name@example.com", icon = BalloonIcons.Mail, technical = true, keyboard = KeyboardType.Email, error = problem?.takeIf { it == Failure.INVALID_EMAIL }?.let { stringResource(it.words) })
        Field(birthday, { birthday = it.take(20) }, stringResource(R.string.edit_birthday), hint = stringResource(R.string.edit_birthday_hint), icon = BalloonIcons.Gift)
        Text(stringResource(R.string.edit_birthday_text), style = Balloon.type.caption, color = c.text2)
        LineGroup {
            Line(
                stringResource(R.string.edit_phone), icon = BalloonIcons.Phone, detail = if (p?.phone == null) stringResource(R.string.edit_phone_none) else null,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        p?.phone?.let { Text(it, style = Balloon.type.tech.copy(fontSize = 13.sp), color = c.text2) }
                        BalloonButton(stringResource(R.string.edit_phone_change), { changing = true }, kind = ButtonKind.QUIET, compact = true)
                    }
                },
            )
            Hairline()
            Line(
                stringResource(R.string.edit_telegram), icon = BalloonIcons.Telegram,
                trailing = {
                    val name = p?.telegram
                    if (name != null) Text(name, style = Balloon.type.tech.copy(fontSize = 13.sp), color = c.text2)
                    else BalloonButton(stringResource(R.string.edit_telegram_link), model::linkTelegram, kind = ButtonKind.QUIET, compact = true, loading = busy == "telegram")
                },
            )
        }
    }
    BalloonSheet(changing, { changing = false; waiting = false; model.clear() }, stringResource(R.string.edit_phone_title)) {
        var phone by rememberSaveable { mutableStateOf("") }
        var code by rememberSaveable { mutableStateOf("") }
        val wrong = problem?.takeIf { it != Failure.INVALID_EMAIL }?.let { stringResource(it.words) }
        if (!waiting) {
            Text(stringResource(R.string.edit_phone_text), style = Balloon.type.secondary, color = c.text2)
            Field(phone, { phone = it; model.clear() }, stringResource(R.string.edit_phone), hint = "0912…", icon = BalloonIcons.Phone, technical = true, keyboard = KeyboardType.Phone, error = wrong)
            BalloonButton(stringResource(R.string.edit_phone_send), { model.sendCode(phone) }, Modifier.fillMaxWidth(), enabled = phone.isNotBlank(), loading = busy == "code")
        } else {
            CodeField(code, { code = it; model.clear() }, stringResource(R.string.edit_phone_code), wrong = wrong != null)
            if (wrong != null) Text(wrong, style = Balloon.type.secondary, color = c.error)
            if (LocalDemo.current.enabled) Note(stringResource(R.string.edit_phone_demo), color = c.gold)
            BalloonButton(stringResource(R.string.edit_phone_confirm), { model.confirm(phone, code) }, Modifier.fillMaxWidth(), enabled = code.length == 5, loading = busy == "confirm")
        }
    }
}
