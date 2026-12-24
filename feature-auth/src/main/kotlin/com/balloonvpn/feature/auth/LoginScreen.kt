package com.balloonvpn.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Choice
import com.balloonvpn.core.designsystem.component.CodeField
import com.balloonvpn.core.designsystem.component.ConfirmSheet
import com.balloonvpn.core.designsystem.component.Field
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Spinner
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.component.Wordmark
import com.balloonvpn.core.designsystem.component.rememberTyped
import com.balloonvpn.core.designsystem.component.sky
import com.balloonvpn.core.designsystem.component.tap
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.Failure
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalDemo
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.rememberNow
import com.balloonvpn.core.ui.words
import com.balloonvpn.core.ui.R as Ui

private enum class Ask { RESTORE, LINK, TELEGRAM, GUEST }

@Composable
fun LoginScreen(restore: Boolean, onSignedIn: () -> Unit, model: LoginViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val trial by model.trial.collectAsStateWithLifecycle()
    val overlay = LocalOverlay.current
    val haptics = Balloon.haptics
    var ask by rememberSaveable { mutableStateOf(if (restore) Ask.RESTORE else null) }
    val sent = stringResource(R.string.code_sent)
    Listen(model) {
        when (it) {
            LoginEvent.SIGNED_IN -> { haptics.success(); ask = null; onSignedIn() }
            LoginEvent.CODE_SENT -> overlay.show(sent, ToastKind.GOOD)
        }
    }
    LaunchedEffect(state.problem) { if (state.problem != null) haptics.reject() }
    LoginContent(state, busy, trial, model::type, model::useEmail, { model.send(it) }, model::change, model::typeCode, model::confirm, model::startTrial) { ask = it }

    BalloonSheet(ask == Ask.RESTORE, { ask = null }, stringResource(R.string.restore_title)) {
        Text(stringResource(R.string.restore_text), Modifier.padding(bottom = 6.dp), style = Balloon.type.secondary, color = Balloon.colors.text2)
        Choice(stringResource(R.string.restore_phone), false, { model.useEmail(false); ask = null }, detail = stringResource(R.string.restore_phone_text), icon = BalloonIcons.Phone)
        Choice(stringResource(R.string.restore_telegram), false, { ask = Ask.TELEGRAM }, detail = stringResource(R.string.restore_telegram_text), icon = BalloonIcons.Telegram)
        Choice(stringResource(R.string.restore_link), false, { ask = Ask.LINK }, detail = stringResource(R.string.restore_link_text), icon = BalloonIcons.Link)
        if (LocalDemo.current.enabled) Note(stringResource(R.string.demo_customer))
    }
    BalloonSheet(ask == Ask.LINK, { ask = null; model.clearProblem() }, stringResource(R.string.link_title)) { LinkForm(state.problem, busy == "link", model::link, model::clearProblem) }
    ConfirmSheet(
        ask == Ask.TELEGRAM, stringResource(R.string.telegram_title), stringResource(R.string.telegram_text), stringResource(R.string.telegram_go), stringResource(Ui.string.cancel),
        model::telegram, { ask = null }, busy = busy == "telegram",
    )
    ConfirmSheet(
        ask == Ask.GUEST, stringResource(R.string.guest_title), stringResource(R.string.guest_text), stringResource(R.string.guest_go), stringResource(Ui.string.cancel),
        model::guest, { ask = null }, busy = busy == "guest",
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoginContent(
    state: LoginState, busy: String?, trial: Boolean, onType: (String) -> Unit, onEmail: (Boolean) -> Unit, onSend: (Boolean) -> Unit, onChange: () -> Unit,
    onCode: (String) -> Unit, onConfirm: () -> Unit, onTrial: () -> Unit, onAsk: (Ask) -> Unit,
) {
    val nav = LocalNavigator.current
    val inCode = state.step == LoginStep.CODE
    BackHandler(inCode, onChange)
    // on a short phone the keyboard leaves little room: Buddy makes himself small, so the button stays in sight
    val tight = WindowInsets.isImeVisible && LocalWindowInfo.current.containerDpSize.height < 720.dp
    val buddy by animateDpAsState(if (tight) 104.dp else 210.dp, Balloon.motion.card(), label = "buddy")
    Column(Modifier.fillMaxSize().sky(strength = 1.3f).systemBarsPadding().imePadding().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = Dimens.maxWidth).fillMaxWidth().padding(horizontal = Dimens.margin), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(!tight) { Wordmark(Modifier.padding(top = 18.dp), size = 22.sp, mark = true) }
            // he looks over the edge of the card
            Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.TopCenter) {
                Buddy(
                    if (state.problem != null) BuddyMood.WORRIED else if (inCode) BuddyMood.SEARCHING else BuddyMood.WAITING, Modifier.size(buddy), LocalBuddyStyle.current, shadow = false,
                )
                Panel(Modifier.fillMaxWidth().padding(top = buddy * .648f), padding = PaddingValues(20.dp), spacing = 14.dp) {
                    AnimatedContent(
                        state.step, label = "step",
                        transitionSpec = { val way = if (targetState == LoginStep.CODE) -1 else 1; (slideInHorizontally { -way * it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { way * it / 4 } + fadeOut()) },
                    ) { step -> if (step == LoginStep.START) Start(state, busy, onType, onSend) else Code(state, busy, onCode, onConfirm, onSend, onChange) }
                }
            }
            AnimatedVisibility(!inCode) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Hairline(Modifier.weight(1f))
                        Text(stringResource(R.string.login_or), style = Balloon.type.caption, color = Balloon.colors.text3)
                        Hairline(Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BalloonButton(stringResource(R.string.login_telegram), { onAsk(Ask.TELEGRAM) }, Modifier.weight(1f), kind = ButtonKind.SOFT, icon = BalloonIcons.Telegram, compact = true)
                        BalloonButton(
                            stringResource(if (state.byEmail) R.string.login_with_phone else R.string.login_with_email), { onEmail(!state.byEmail) }, Modifier.weight(1f), kind = ButtonKind.SOFT,
                            icon = if (state.byEmail) BalloonIcons.Phone else BalloonIcons.Mail, compact = true,
                        )
                    }
                    Panel(Modifier.fillMaxWidth().padding(top = 14.dp), padding = PaddingValues(16.dp), glow = Balloon.colors.primary) {
                        Text(stringResource(R.string.login_restore_question), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold))
                        BalloonButton(stringResource(R.string.login_restore), { onAsk(Ask.RESTORE) }, Modifier.fillMaxWidth().padding(top = 10.dp), icon = BalloonIcons.Refresh, compact = true, kind = ButtonKind.OUTLINE)
                    }
                    LineGroup(Modifier.padding(top = 14.dp)) {
                        Line(stringResource(R.string.login_link), icon = BalloonIcons.Link, onClick = { onAsk(Ask.LINK) })
                        if (trial) {
                            Hairline()
                            Line(stringResource(R.string.login_trial), icon = BalloonIcons.Rocket, onClick = onTrial, trailing = if (busy == "trial") ({ Spinner(size = 20.dp) }) else null)
                        }
                        Hairline()
                        Line(stringResource(R.string.login_guest), icon = BalloonIcons.Person, onClick = { onAsk(Ask.GUEST) })
                    }
                    if (LocalDemo.current.enabled) Note(stringResource(R.string.demo_customer), Modifier.padding(top = 14.dp))
                    Text(
                        stringResource(R.string.login_terms) + " " + stringResource(R.string.login_terms_open), Modifier.padding(top = 14.dp, bottom = 26.dp).tap(shrink = 1f) { nav.go(Route.Legal("terms")) }.padding(8.dp),
                        style = Balloon.type.caption, color = Balloon.colors.text2, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun Start(state: LoginState, busy: String?, onType: (String) -> Unit, onSend: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.login_title), Modifier.semantics { heading() }, style = Balloon.type.title, textAlign = TextAlign.Center)
            Text(stringResource(R.string.login_text), Modifier.padding(top = 4.dp), style = Balloon.type.secondary, color = Balloon.colors.text2, textAlign = TextAlign.Center)
        }
        val (address, type) = rememberTyped(state.address, onType)
        Field(
            address, type, stringResource(if (state.byEmail) R.string.login_email else R.string.login_phone), hint = if (state.byEmail) "name@example.com" else stringResource(R.string.login_phone_hint),
            icon = if (state.byEmail) BalloonIcons.Mail else BalloonIcons.Phone, error = state.problem?.let { stringResource(it.words) }, technical = true,
            keyboard = if (state.byEmail) KeyboardType.Email else KeyboardType.Phone, onIme = { onSend(false) },
        )
        BalloonButton(stringResource(R.string.login_send), { onSend(false) }, Modifier.fillMaxWidth(), enabled = state.address.isNotBlank(), loading = busy == "code")
    }
}

@Composable
private fun Code(state: LoginState, busy: String?, onCode: (String) -> Unit, onConfirm: () -> Unit, onSend: (Boolean) -> Unit, onChange: () -> Unit) {
    val left = ((state.nextCodeAt - rememberNow(1_000)) / 1000).toInt()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.code_title), Modifier.semantics { heading() }, style = Balloon.type.title, textAlign = TextAlign.Center)
        // the address is written left to right inside a Persian sentence
        Text(stringResource(R.string.code_text, "\u2066${state.address}\u2069"), style = Balloon.type.secondary, color = Balloon.colors.text2, textAlign = TextAlign.Center)
        val (code, type) = rememberTyped(state.code, onCode)
        CodeField(code, type, stringResource(R.string.code_label), wrong = state.problem != null)
        if (state.problem != null) Text(stringResource(state.problem.words), style = Balloon.type.secondary, color = Balloon.colors.error)
        if (LocalDemo.current.enabled) Note(stringResource(R.string.demo_code), color = Balloon.colors.gold)
        BalloonButton(stringResource(R.string.code_check), onConfirm, Modifier.fillMaxWidth(), enabled = state.code.length == 5, loading = busy == "confirm")
        Row {
            BalloonButton(
                if (left > 0) stringResource(R.string.code_wait, fmt.n(left)) else stringResource(R.string.code_again), { onSend(true) }, kind = ButtonKind.QUIET, enabled = left <= 0, compact = true, loading = busy == "code",
            )
            BalloonButton(stringResource(R.string.code_change, stringResource(if (state.byEmail) R.string.login_email else R.string.login_phone)), onChange, kind = ButtonKind.QUIET, compact = true)
        }
    }
}

@Composable
private fun LinkForm(problem: Failure?, busy: Boolean, onOpen: (String) -> Unit, onEdit: () -> Unit) {
    var link by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val overlay = LocalOverlay.current
    val empty = stringResource(R.string.link_empty)
    Text(stringResource(R.string.link_text), style = Balloon.type.secondary, color = Balloon.colors.text2)
    Field(
        link, { link = it; onEdit() }, stringResource(R.string.link_label), hint = "https://…", icon = BalloonIcons.Link, technical = true, keyboard = KeyboardType.Uri, error = problem?.let { stringResource(it.words) },
        trailing = {
            Text(
                stringResource(R.string.link_paste),
                Modifier.tap {
                    // the clipboard is read only when this is pressed
                    val text = context.getSystemService(android.content.ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                    if (text.isEmpty()) overlay.show(empty) else { link = text; onEdit() }
                }.padding(8.dp),
                style = Balloon.type.secondary.copy(fontWeight = FontWeight.Bold), color = Balloon.colors.primary2,
            )
        },
    )
    if (LocalDemo.current.enabled) Note(stringResource(R.string.link_demo), color = Balloon.colors.gold)
    BalloonButton(stringResource(R.string.link_open), { onOpen(link) }, Modifier.fillMaxWidth(), enabled = link.isNotBlank(), loading = busy)
}
