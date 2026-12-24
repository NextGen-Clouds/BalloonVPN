package com.balloonvpn.feature.support

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.buddy.rememberSeconds
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BuddyAvatar
import com.balloonvpn.core.designsystem.component.ButtonKind
import com.balloonvpn.core.designsystem.component.Chip
import com.balloonvpn.core.designsystem.component.Field
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconBubble
import com.balloonvpn.core.designsystem.component.IconTap
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Pill
import com.balloonvpn.core.designsystem.component.SectionTitle
import com.balloonvpn.core.designsystem.component.Segments
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.StatePanel
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.model.Message
import com.balloonvpn.core.model.TicketState
import com.balloonvpn.core.model.TicketTopic
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.Listen
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.color
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.words
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.launch
import com.balloonvpn.core.ui.R as Ui

@Composable
fun SupportScreen(model: SupportViewModel = hiltViewModel()) {
    val tickets by model.tickets.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val c = Balloon.colors
    val soon = stringResource(R.string.support_telegram_demo)
    Page(stringResource(R.string.support_title), nav::back, stringResource(Ui.string.back)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.support_hello), Modifier.semantics { heading() }, style = Balloon.type.title)
                Text(stringResource(R.string.support_hours), Modifier.padding(top = 4.dp), style = Balloon.type.secondary, color = c.text2)
            }
            Buddy(BuddyMood.WAVING, Modifier.size(136.dp), LocalBuddyStyle.current)
        }
        Big(BalloonIcons.Headset, R.string.support_chat, R.string.support_chat_text, true) { nav.go(Route.Chat) }
        Big(BalloonIcons.Pulse, R.string.support_doctor, R.string.support_doctor_text, false) { nav.go(Route.Doctor) }
        SectionTitle(stringResource(R.string.support_tickets), action = stringResource(R.string.support_ticket), onAction = { nav.go(Route.NewTicket()) })
        if (tickets.isEmpty()) Text(stringResource(R.string.support_no_tickets), style = Balloon.type.secondary, color = c.text2)
        else LineGroup {
            tickets.forEachIndexed { i, t ->
                if (i > 0) Hairline()
                Line(t.title.here(), detail = t.id + " · " + stringResource(t.topic.words), icon = BalloonIcons.Chat, onClick = { nav.go(Route.TicketDetails(t.id)) }, arrow = false, trailing = { Pill(stringResource(t.state.words), t.state.color) })
            }
        }
        LineGroup {
            Line(stringResource(R.string.support_faq), icon = BalloonIcons.Question, onClick = { nav.go(Route.Guides("FAQ")) }); Hairline()
            Line(stringResource(R.string.support_guides), icon = BalloonIcons.Book, onClick = { nav.go(Route.Guides("GUIDE")) }); Hairline()
            Line(stringResource(R.string.support_status), icon = BalloonIcons.Rack, onClick = { nav.go(Route.NetworkStatus) }); Hairline()
            val outage = stringResource(R.string.support_outage)
            Line(outage, icon = BalloonIcons.Warning, onClick = { nav.go(Route.NewTicket("CONNECTION", outage)) }); Hairline()
            Line(stringResource(R.string.support_telegram), icon = BalloonIcons.Telegram, onClick = { overlay.show(soon) })
        }
        DemoTag()
    }
}

@Composable
private fun Big(icon: ImageVector, title: Int, text: Int, strong: Boolean, onClick: () -> Unit) = Panel(Modifier.fillMaxWidth(), onClick = onClick, glow = if (strong) Balloon.colors.primary else null) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBubble(icon, size = 48.dp)
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = Balloon.type.section)
            Text(stringResource(text), style = Balloon.type.secondary, color = Balloon.colors.text2)
        }
        Icon(BalloonIcons.Forward, null, Modifier.size(18.dp), tint = Balloon.colors.text3)
    }
}

@get:StringRes
internal val TicketTopic.words: Int
    get() = when (this) {
        TicketTopic.CONNECTION -> R.string.topic_connection
        TicketTopic.PAYMENT -> R.string.topic_payment
        TicketTopic.SUBSCRIPTION -> R.string.topic_subscription
        TicketTopic.DEVICES -> R.string.topic_devices
        TicketTopic.OTHER -> R.string.topic_other
    }

@get:StringRes
internal val TicketState.words: Int
    get() = when (this) {
        TicketState.OPEN -> R.string.state_open
        TicketState.IN_PROGRESS -> R.string.state_progress
        TicketState.WAITING_FOR_USER -> R.string.state_waiting
        TicketState.RESOLVED -> R.string.state_resolved
        TicketState.CLOSED -> R.string.state_closed
    }

internal val TicketState.color: Color
    @Composable get() = when (this) {
        TicketState.OPEN, TicketState.IN_PROGRESS -> Balloon.colors.primary2
        TicketState.WAITING_FOR_USER -> Balloon.colors.gold
        TicketState.RESOLVED -> Balloon.colors.success
        TicketState.CLOSED -> Balloon.colors.text2
    }

@Composable
fun ChatScreen(model: SupportViewModel = hiltViewModel()) {
    val chat by model.chat.collectAsStateWithLifecycle()
    val typing by model.typing.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val list = rememberLazyListState()
    Listen(model)
    LaunchedEffect(chat.size, typing) { if (chat.isNotEmpty()) list.animateScrollToItem(chat.size - if (typing) 0 else 1) }
    Page(stringResource(R.string.chat_title), nav::back, stringResource(Ui.string.back), scrolls = false, bottom = { Composer(stringResource(R.string.chat_hint)) { model.say(it) } }) {
        DemoTag(text = stringResource(R.string.chat_demo))
        LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(chat, key = { it.id }) { Bubble(it, Modifier.animateItem()) }
            if (typing) item("typing") { Typing() }
        }
    }
}

@Composable
private fun Composer(hint: String, onSend: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val go = { if (text.isNotBlank()) { onSend(text.trim()); text = "" } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Field(text, { text = it }, hint, Modifier.weight(1f), hint = hint, showLabel = false, ime = ImeAction.Send, onIme = go)
        IconTap(BalloonIcons.Send, stringResource(R.string.chat_send), go, tint = if (text.isBlank()) Balloon.colors.text3 else Balloon.colors.primary2, size = 54.dp)
    }
}

@Composable
private fun Bubble(m: Message, modifier: Modifier = Modifier) {
    val c = Balloon.colors
    val agent = stringResource(R.string.chat_agent)
    Row(modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
        if (!m.fromUser) BuddyAvatar(34.dp, Modifier.padding(end = 8.dp))
        val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = if (m.fromUser) 20.dp else 6.dp, bottomEnd = if (m.fromUser) 6.dp else 20.dp)
        Column(
            Modifier.widthIn(max = 290.dp).clip(shape).background(if (m.fromUser) Brush.verticalGradient(listOf(c.primary2, c.primary)) else Brush.verticalGradient(listOf(c.elevated, c.card)))
                .then(if (m.fromUser) Modifier else Modifier.border(1.dp, c.border, shape)).padding(horizontal = 14.dp, vertical = 10.dp).semantics(mergeDescendants = true) { if (!m.fromUser) contentDescription = agent },
        ) {
            Text(m.text.here(), style = Balloon.type.body, color = if (m.fromUser) c.onPrimary else c.text)
            Text(fmt.time(m.at), Modifier.align(Alignment.End), style = Balloon.type.caption, color = (if (m.fromUser) c.onPrimary else c.text2).copy(alpha = .75f))
        }
    }
}

@Composable
private fun Typing() {
    val s = rememberSeconds(!Balloon.motion.reduced)
    val said = stringResource(R.string.chat_typing)
    Row(verticalAlignment = Alignment.Bottom) {
        BuddyAvatar(34.dp, Modifier.padding(end = 8.dp))
        Row(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Balloon.colors.elevated).padding(horizontal = 16.dp, vertical = 15.dp).semantics { contentDescription = said; liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) { repeat(3) { i -> Box(Modifier.size(7.dp).graphicsLayer { translationY = -abs(sin(s.value * 4f - i * .6f)) * 5.dp.toPx() }.clip(CircleShape).background(Balloon.colors.text2)) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewTicketScreen(topic: String?, text: String?, model: SupportViewModel = hiltViewModel()) {
    val plans by model.plans.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val id by model.newTicket.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val sent = stringResource(R.string.ticket_sent)
    var title by rememberSaveable { mutableStateOf(text.orEmpty()) }
    var kind by rememberSaveable { mutableStateOf(TicketTopic.entries.firstOrNull { it.name == topic } ?: TicketTopic.CONNECTION) }
    var body by rememberSaveable { mutableStateOf("") }
    var plan by rememberSaveable { mutableStateOf<String?>(null) }
    var image by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) image = it.toString() }
    Listen(model) { if (it == SupportEvent.SENT) overlay.show(sent, ToastKind.GOOD) }
    LaunchedEffect(id) { id?.let { nav.replace(Route.TicketDetails(it)) } }
    Page(
        stringResource(R.string.ticket_new), nav::back, stringResource(Ui.string.back),
        bottom = { BalloonButton(stringResource(R.string.ticket_send), { model.open(title, kind, body, plan, image != null) }, Modifier.fillMaxWidth(), enabled = title.isNotBlank() && body.isNotBlank(), loading = busy == "open") },
    ) {
        Field(title, { title = it.take(80) }, stringResource(R.string.ticket_subject), hint = stringResource(R.string.ticket_subject_hint), ime = ImeAction.Next)
        Text(stringResource(R.string.ticket_topic), style = Balloon.type.secondary, color = Balloon.colors.text2)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { TicketTopic.entries.forEach { Chip(stringResource(it.words), kind == it, { kind = it }) } }
        Field(body, { body = it.take(2_000) }, stringResource(R.string.ticket_text), hint = stringResource(R.string.ticket_text_hint), lines = 5)
        if (plans.isNotEmpty()) {
            Text(stringResource(R.string.ticket_plan), style = Balloon.type.secondary, color = Balloon.colors.text2)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(stringResource(R.string.ticket_no_plan), plan == null, { plan = null })
                plans.forEach { Chip(it, plan == it, { plan = it }) }
            }
        }
        LineGroup {
            Line(
                stringResource(if (image == null) R.string.ticket_image else R.string.ticket_image_added), icon = BalloonIcons.Image, detail = stringResource(R.string.ticket_image_text), arrow = false,
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                trailing = if (image != null) ({ IconTap(BalloonIcons.Trash, stringResource(R.string.ticket_image_remove), { image = null }, filled = false, size = 40.dp) }) else null,
            )
        }
    }
}

@Composable
fun TicketScreen(id: String, model: SupportViewModel = hiltViewModel()) {
    val tickets by model.tickets.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val closed = stringResource(R.string.ticket_closed)
    val f = fmt
    Listen(model) { if (it == SupportEvent.CLOSED) overlay.show(closed, ToastKind.GOOD) }
    val t = tickets.firstOrNull { it.id == id }
    val open = t != null && t.state != TicketState.CLOSED
    Page(
        t?.id.orEmpty(), nav::back, stringResource(Ui.string.back), scrolls = false, bottom = if (open) ({ Composer(stringResource(R.string.ticket_reply)) { model.reply(id, it) } }) else null,
        actions = { if (open) BalloonButton(stringResource(R.string.ticket_close), { model.close(id) }, kind = ButtonKind.QUIET, compact = true, loading = busy == "close") },
    ) {
        if (t == null) return@Page SkeletonList(3)
        Panel(Modifier.fillMaxWidth(), spacing = 8.dp) {
            Text(t.title.here(), style = Balloon.type.section)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(stringResource(t.state.words), t.state.color)
                Pill(stringResource(t.topic.words), Balloon.colors.text2)
                if (t.hasImage) Pill(stringResource(R.string.ticket_image_added), Balloon.colors.text2, icon = BalloonIcons.Image)
            }
            Text(listOfNotNull(stringResource(R.string.ticket_date, f.dateTime(t.createdAt)), t.subscriptionName).joinToString(" · "), style = Balloon.type.caption, color = Balloon.colors.text2)
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(t.messages, key = { it.id }) { Bubble(it, Modifier.animateItem()) } }
    }
}

@Composable
fun GuidesScreen(group: String?, model: SupportViewModel = hiltViewModel()) {
    val articles by model.articles.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    var kind by rememberSaveable { mutableStateOf(group ?: "FAQ") }
    var query by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val q = query.trim().lowercase()
    val shown = articles.filter { a -> if (q.isEmpty()) a.group == kind else listOf(a.title.fa, a.title.en, a.body.fa, a.body.en).any { q in it.lowercase() } }
    Page(stringResource(R.string.guides_title), nav::back, stringResource(Ui.string.back)) {
        Field(query, { query = it }, stringResource(R.string.guides_search), hint = stringResource(R.string.guides_search), icon = BalloonIcons.Search, showLabel = false, ime = ImeAction.Search)
        if (q.isEmpty()) Segments(listOf("FAQ" to stringResource(R.string.support_faq), "GUIDE" to stringResource(R.string.support_guides)), kind, { kind = it; open = null })
        if (shown.isEmpty()) return@Page StatePanel(
            BuddyMood.CURIOUS, stringResource(R.string.guides_none), stringResource(R.string.guides_none_text), action = stringResource(R.string.guides_ask), onAction = { nav.go(Route.Chat) }, style = LocalBuddyStyle.current, buddySize = 160.dp,
        )
        shown.forEach { a ->
            val on = open == a.id
            val turn by animateFloatAsState(if (on) 180f else 0f, Balloon.motion.card(), label = "turn")
            Panel(Modifier.fillMaxWidth().animateContentSize(Balloon.motion.card()), onClick = { open = if (on) null else a.id }, shape = Dimens.cardSmall) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a.title.here(), Modifier.weight(1f), style = Balloon.type.body.copy(fontWeight = FontWeight.SemiBold))
                    Icon(BalloonIcons.Down, null, Modifier.size(17.dp).rotate(turn), tint = Balloon.colors.text2)
                }
                if (on) Text(a.body.here(), Modifier.padding(top = 10.dp), style = Balloon.type.secondary, color = Balloon.colors.text2)
            }
        }
    }
}
