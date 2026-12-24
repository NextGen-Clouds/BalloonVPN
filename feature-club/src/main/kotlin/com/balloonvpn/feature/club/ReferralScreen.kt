package com.balloonvpn.feature.club

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balloonvpn.core.designsystem.buddy.Buddy
import com.balloonvpn.core.designsystem.buddy.BuddyMood
import com.balloonvpn.core.designsystem.buddy.BuddyStyle
import com.balloonvpn.core.designsystem.buddy.rememberSeconds
import com.balloonvpn.core.designsystem.component.BalloonButton
import com.balloonvpn.core.designsystem.component.BalloonSheet
import com.balloonvpn.core.designsystem.component.CoinPicture
import com.balloonvpn.core.designsystem.component.Hairline
import com.balloonvpn.core.designsystem.component.IconTap
import com.balloonvpn.core.designsystem.component.Line
import com.balloonvpn.core.designsystem.component.LineGroup
import com.balloonvpn.core.designsystem.component.LocalOverlay
import com.balloonvpn.core.designsystem.component.Note
import com.balloonvpn.core.designsystem.component.Page
import com.balloonvpn.core.designsystem.component.Panel
import com.balloonvpn.core.designsystem.component.Picture
import com.balloonvpn.core.designsystem.component.SectionTitle
import com.balloonvpn.core.designsystem.component.SkeletonList
import com.balloonvpn.core.designsystem.component.ToastKind
import com.balloonvpn.core.designsystem.icon.BalloonIcons
import com.balloonvpn.core.designsystem.theme.Balloon
import com.balloonvpn.core.designsystem.theme.Dimens
import com.balloonvpn.core.domain.valueOrNull
import com.balloonvpn.core.ui.DemoTag
import com.balloonvpn.core.ui.LocalBuddyStyle
import com.balloonvpn.core.ui.LocalNavigator
import com.balloonvpn.core.ui.QrCode
import com.balloonvpn.core.ui.Route
import com.balloonvpn.core.ui.copyText
import com.balloonvpn.core.ui.fmt
import com.balloonvpn.core.ui.here
import com.balloonvpn.core.ui.shareText
import kotlin.math.sin
import com.balloonvpn.core.designsystem.R as Art
import com.balloonvpn.core.ui.R as Ui

@Composable
fun ReferralScreen(model: ClubViewModel = hiltViewModel()) {
    val load by model.referral.collectAsStateWithLifecycle()
    val signedIn by model.signedIn.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val overlay = LocalOverlay.current
    val context = LocalContext.current
    val f = fmt
    val c = Balloon.colors
    var qr by rememberSaveable { mutableStateOf(false) }
    val r = load.valueOrNull
    Page(stringResource(R.string.club_referral), nav::back, stringResource(Ui.string.back)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            TwoFriends()
            Text(stringResource(R.string.ref_title), Modifier.semantics { heading() }, style = Balloon.type.title, textAlign = TextAlign.Center)
            Text(stringResource(R.string.ref_text), Modifier.padding(top = 4.dp), style = Balloon.type.secondary, color = c.text2, textAlign = TextAlign.Center)
        }
        if (!signedIn) return@Page Note(stringResource(R.string.ref_sign_in), icon = BalloonIcons.Lock, action = stringResource(R.string.club_sign_in_go), onAction = { nav.go(Route.Login()) })
        if (r == null) return@Page SkeletonList(3)
        val share = stringResource(R.string.ref_share_text, r.code, r.link)
        Panel(Modifier.fillMaxWidth(), glow = c.primary, spacing = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ref_code), style = Balloon.type.caption, color = c.text2)
                    Text(r.code, style = Balloon.type.tech.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold))
                }
                IconTap(BalloonIcons.Copy, stringResource(Ui.string.copy), { context.copyText(r.code); overlay.show(f.resources.getString(R.string.ref_copied), ToastKind.GOOD) })
                IconTap(BalloonIcons.Qr, stringResource(R.string.ref_qr), { qr = true }, Modifier.padding(start = 8.dp))
            }
            BalloonButton(stringResource(R.string.ref_share), { context.shareText(share) }, Modifier.fillMaxWidth(), icon = BalloonIcons.Share, compact = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { CoinPicture(18.dp); Text(stringResource(R.string.ref_each, f.n(r.coinsPerFriend)), style = Balloon.type.caption, color = c.gold) }
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Count(R.string.ref_invited, r.invited, Modifier.weight(1f).fillMaxHeight()); Count(R.string.ref_joined, r.joined, Modifier.weight(1f).fillMaxHeight()); Count(R.string.ref_bought, r.purchases, Modifier.weight(1f).fillMaxHeight()); Count(R.string.ref_earned, r.earned, Modifier.weight(1f).fillMaxHeight(), c.gold)
        }
        SectionTitle(stringResource(R.string.ref_history))
        if (r.entries.isEmpty()) Text(stringResource(R.string.ref_empty), style = Balloon.type.secondary, color = c.text2)
        else LineGroup {
            r.entries.forEachIndexed { i, e ->
                if (i > 0) Hairline()
                Line(e.name, icon = BalloonIcons.Person, detail = f.date(e.joinedAt) + if (e.bought) "" else " · " + stringResource(R.string.ref_waiting), trailing = { if (e.bought) Text("+ " + f.n(e.coins), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold), color = c.gold) })
            }
        }
        SectionTitle(stringResource(R.string.ref_rules))
        Panel(Modifier.fillMaxWidth(), spacing = 10.dp) {
            r.rules.forEachIndexed { i, rule -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text(f.n(i + 1), style = Balloon.type.body.copy(fontWeight = FontWeight.Bold), color = c.primary2); Text(rule.here(), style = Balloon.type.secondary, color = c.text2) } }
        }
        DemoTag()
    }
    BalloonSheet(qr, { qr = false }, r?.code) { QrCode(r?.link.orEmpty(), Modifier.size(260.dp).align(Alignment.CenterHorizontally)) }
}

/** Two Buddies shaking hands. The second one is a mirror image, in white. */
@Composable
private fun TwoFriends() {
    val c = Balloon.colors
    val seconds = rememberSeconds(!Balloon.motion.reduced)
    Box(Modifier.size(320.dp, 206.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = .34f), Color.Transparent), center, size.height * .7f)) }
        Buddy(BuddyMood.CURIOUS, Modifier.size(182.dp).offset(x = (-66).dp), LocalBuddyStyle.current)
        Buddy(BuddyMood.CURIOUS, Modifier.size(182.dp).offset(x = 66.dp).graphicsLayer { scaleX = -1f }, BuddyStyle(outfit = "white"))
        // the hands meet in the middle and go up and down a little
        Picture(Art.drawable.prop_hand, Modifier.size(46.dp).offset(x = (-10).dp, y = 52.dp).graphicsLayer { translationY = sin(seconds.value * 5f) * 3.dp.toPx(); rotationZ = 8f })
        Picture(Art.drawable.prop_hand, Modifier.size(46.dp).offset(x = 10.dp, y = 52.dp).graphicsLayer { translationY = sin(seconds.value * 5f) * 3.dp.toPx(); scaleX = -1f; rotationZ = -8f })
    }
}

@Composable
private fun Count(name: Int, value: Int, modifier: Modifier, color: Color = Balloon.colors.text) = Panel(modifier, shape = Dimens.cardSmall, padding = PaddingValues(vertical = 12.dp, horizontal = 4.dp)) {
    Text(fmt.n(value), Modifier.fillMaxWidth(), style = Balloon.type.subtitle, color = color, textAlign = TextAlign.Center)
    Text(stringResource(name), Modifier.fillMaxWidth(), style = Balloon.type.caption, color = Balloon.colors.text2, textAlign = TextAlign.Center, maxLines = 2)
}
